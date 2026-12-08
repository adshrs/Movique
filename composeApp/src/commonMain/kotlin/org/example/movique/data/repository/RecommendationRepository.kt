package org.example.movique.data.repository

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.example.movique.data.local.MediaSummary
import org.example.movique.data.local.SavedMedia
import org.example.movique.networking.TmdbClient
import org.example.movique.util.NetworkError
import org.example.movique.util.Result
import org.example.movique.util.map

/**
 * "Recommended for you": TMDB's recommendations for the titles the user cares about most,
 * merged and ranked on the device. Nothing about the user leaves the phone except which
 * titles to fetch recommendations for.
 *
 * Seeds are library titles weighted by how strongly they signal taste (favourite > high rating >
 * watchlist > watched; a low rating rules a title out). A candidate scores more the more seeds
 * recommend it, the stronger those seeds, and the higher it sits in each seed's list. Anything
 * already in the library is left out.
 */
class RecommendationRepository(
	private val client: TmdbClient,
	private val library: UserLibraryRepository
) {
	private val mutex = Mutex()
	private var cache: Pair<String, List<MediaSummary>>? = null

	/** True when the library has changed in a way that would change the result since the last fetch. */
	suspend fun isStale(): Boolean = cache?.first != signature(library.observeAll().first())

	/** The ranked list; empty when the library has nothing to go on yet. Cached until the library changes. */
	suspend fun get(): Result<List<MediaSummary>, NetworkError> = mutex.withLock {
		val saved = library.observeAll().first()
		val signature = signature(saved)
		cache?.let { (key, items) -> if (key == signature) return@withLock Result.Success(items) }

		val seeds = seedsOf(saved)
		if (seeds.isEmpty()) {
			cache = signature to emptyList()
			return@withLock Result.Success(emptyList())
		}

		val responses = coroutineScope {
			seeds.map { seed ->
				async { seed to client.getList("${seed.media.mediaType}/${seed.media.id}/recommendations", page = 1) }
			}.awaitAll()
		}
		val successes = responses.mapNotNull { (seed, result) -> (result as? Result.Success)?.let { seed to it.data } }
		if (successes.isEmpty()) {
			return@withLock responses.first().second as Result.Error
		}

		val inLibrary = saved.mapTo(HashSet()) { it.mediaType to it.id }
		val scores = HashMap<Pair<String, Int>, Double>()
		val summaries = HashMap<Pair<String, Int>, MediaSummary>()
		successes.forEach { (seed, response) ->
			// Recommendations of a movie can be TV and vice versa; each result says which.
			val page = response.toFeedPage(MediaFeed.RECOMMENDED)
			page.items.forEachIndexed { index, item ->
				val key = item.mediaType to item.id
				if (key in inLibrary || item.posterPath == null) return@forEachIndexed
				val positionFactor = 1.0 - index / (page.items.size + 10.0)
				scores[key] = (scores[key] ?: 0.0) + seed.weight * positionFactor
				summaries.getOrPut(key) { item }
			}
		}
		val ranked = scores.entries
			.sortedByDescending { it.value }
			.mapNotNull { summaries[it.key] }
		cache = signature to ranked
		Result.Success(ranked)
	}

	private data class Seed(val media: SavedMedia, val weight: Double)

	private fun seedsOf(saved: List<SavedMedia>): List<Seed> = saved
		.mapNotNull { media ->
			val rating = media.userRating
			if (rating != null && rating <= 2f) return@mapNotNull null // disliked: not a taste signal to follow
			var weight = 0.0
			if (media.isFavorite) weight += 3.0
			if (rating != null && rating >= 4f) weight += if (rating >= 4.5f) 3.0 else 2.0
			if (media.isWatchlist) weight += 1.5
			if (media.isWatched) weight += 1.0
			if (weight > 0) Seed(media, weight) else null
		}
		// Strongest first; among equals, the most recent, so taste can drift over time.
		.sortedWith(compareByDescending<Seed> { it.weight }.thenByDescending { it.media.updatedAt })
		.take(MaxSeeds)

	/** Changes whenever the seeds or the set of library titles change. */
	private fun signature(saved: List<SavedMedia>): String =
		seedsOf(saved).joinToString { "${it.media.mediaType}${it.media.id}:${it.weight}" } +
			"|" + saved.map { it.mediaType + it.id }.sorted().hashCode()

	private companion object {
		/** How many library titles to ask TMDB about: one request each. */
		const val MaxSeeds = 6
	}
}

/** Where every [MediaFeed] comes from: TMDB lists, or the on-device recommendations. */
class FeedRepository(
	private val tmdb: TmdbRepository,
	private val recommendations: RecommendationRepository
) {
	suspend fun getFeed(feed: MediaFeed, page: Int = 1): Result<FeedPage, NetworkError> = when {
		feed != MediaFeed.RECOMMENDED -> tmdb.getFeed(feed, page)
		page > 1 -> Result.Success(FeedPage(emptyList(), totalPages = 1)) // one ranked list, no paging
		else -> recommendations.get().map { FeedPage(it, totalPages = 1) }
	}

	suspend fun isStale(feed: MediaFeed): Boolean = feed == MediaFeed.RECOMMENDED && recommendations.isStale()
}
