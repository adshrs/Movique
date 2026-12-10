package org.example.movique.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.example.movique.recommendation.FeedItem
import org.example.movique.data.local.MediaKey
import org.example.movique.data.local.MediaSummary
import org.example.movique.data.local.MediaType
import org.example.movique.recommendation.Franchises
import org.example.movique.recommendation.FeedSnapshot
import org.example.movique.recommendation.FeedState
import org.example.movique.recommendation.RecommendationEngine
import org.example.movique.util.NetworkError
import org.example.movique.util.Result

/** Where every [MediaFeed] comes from: TMDB lists, or the recommendation engine's saved feed. */
class FeedRepository(
	private val tmdb: TmdbRepository,
	private val engine: RecommendationEngine,
	private val notInterested: NotInterestedRepository,
	private val franchises: Franchises
) {
	/**
	 * Titles marked Not interested, as (mediaType, id). Personal rows drop them at once, without
	 * waiting for the engine's next build (which leaves them out for good).
	 */
	val hiddenKeys: Flow<Set<Pair<String, Int>>> = notInterested.observeAll()
		.map { rows -> rows.mapTo(HashSet()) { it.mediaType to it.id } }
		.distinctUntilChanged()

	/** The personal feed last handed out per row: to tell when a newer one is ready, and for "Why this?". */
	private val delivered = HashMap<MediaFeed, FeedSnapshot>()

	private val rebuildLock = Mutex()
	private var rebuildsDone = 0

	suspend fun getFeed(feed: MediaFeed, page: Int = 1): Result<FeedPage, NetworkError> {
		if (feed == MediaFeed.CONTINUE_FRANCHISE) {
			if (page > 1) return Result.Success(FeedPage(emptyList(), totalPages = 1))
			val items = franchises.upNext().map {
				MediaSummary(it.id, MediaType.MOVIE, it.title, it.posterPath, it.backdropPath, it.overview, it.releaseDate?.toString(), it.voteAverage)
			}
			return Result.Success(FeedPage(items, 1))
		}
		val rowId = feed.personalRow ?: return tmdb.getFeed(feed, page)
		if (page > 1) return Result.Success(FeedPage(emptyList(), totalPages = 1)) // one ranked list, no paging
		val snapshot = engine.awaitFeed()
			// Only the main row shows the error (with Retry); the others just stay hidden.
			?: return if (feed == MediaFeed.RECOMMENDED) Result.Error(NetworkError.NO_INTERNET) else Result.Success(FeedPage(emptyList(), 1))
		delivered[feed] = snapshot
		val row = snapshot.row(rowId)
		val hidden = notInterested.keys()
		val items = row?.items.orEmpty().filter { MediaKey(it.id, it.mediaType) !in hidden }.map { it.toSummary() }
		return Result.Success(FeedPage(items, 1, row?.title, row?.screenTitle))
	}

	/** Pull-to-refresh: personal rows are rebuilt from scratch first; TMDB lists are just fetched again. */
	suspend fun refresh(feed: MediaFeed): Result<FeedPage, NetworkError> {
		if (feed.isPersonal) rebuildOnce()
		return getFeed(feed)
	}

	/**
	 * Home refreshes all its personal rows at once; they share one rebuild. A caller that arrives
	 * while a rebuild runs waits for that one instead of starting another.
	 */
	private suspend fun rebuildOnce() {
		val before = rebuildsDone
		rebuildLock.withLock {
			if (rebuildsDone != before) return
			engine.refreshNow()
			rebuildsDone++
		}
	}

	/** True when the engine has finished a newer personal feed than the one last shown in [feed]. */
	fun isStale(feed: MediaFeed): Boolean {
		if (feed == MediaFeed.CONTINUE_FRANCHISE) return true // cheap (cached) and follows the library
		if (!feed.isPersonal) return false
		val ready = engine.state.value as? FeedState.Ready ?: return false
		return ready.snapshot.builtAt != delivered[feed]?.builtAt
	}

	/** The engine's notes on a card in a personal row, from the build that row is showing. */
	fun why(feed: MediaFeed, id: Int, mediaType: String): FeedItem? =
		feed.personalRow?.let { delivered[feed]?.row(it) }?.items?.firstOrNull { it.id == id && it.mediaType == mediaType }

	/** Emits whenever the engine's feed state changes (first build done, failed, rebuilt). */
	val recommendationUpdates: Flow<FeedState> = engine.state.map { it }.distinctUntilChanged()
}
