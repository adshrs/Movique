package org.example.movique.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.example.movique.recommendation.FeedItem
import org.example.movique.recommendation.FeedRows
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
	private val franchises: Franchises,
	private val discover: DiscoverRepository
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

	/** One page of a "View more" list. */
	suspend fun getList(source: ListSource, page: Int = 1): Result<FeedPage, NetworkError> = when (source) {
		is ListSource.Feed -> getFeed(source.feed, page)
		is ListSource.Similar -> tmdb.getRelated(source.mediaType, source.id, source.list, page)
		is ListSource.Discover -> when (val r = discover.page(source.filters, page)) {
			is Result.Success -> Result.Success(r.data.page)
			is Result.Error -> r
			Result.Loading -> Result.Error(NetworkError.UNKNOWN)
		}
	}

	/** Pull-to-refresh for a "View more" list (see [refresh]). */
	suspend fun refresh(source: ListSource): Result<FeedPage, NetworkError> = when (source) {
		is ListSource.Feed -> refresh(source.feed)
		is ListSource.Similar, is ListSource.Discover -> getList(source)
	}

	suspend fun getFeed(feed: MediaFeed, page: Int = 1): Result<FeedPage, NetworkError> {
		if (feed == MediaFeed.CONTINUE_FRANCHISE) {
			if (page > 1) return Result.Success(FeedPage(emptyList(), totalPages = 1))
			val items = franchises.upNext().map {
				MediaSummary(it.id, MediaType.MOVIE, it.title, it.posterPath, it.backdropPath, it.overview, it.releaseDate?.toString(), it.voteAverage)
			}
			return Result.Success(FeedPage(items, 1))
		}
		val rowId = feed.personalRow ?: return tmdb.getFeed(feed, page)
		if (page > 1) {
			// Only "Recommended For You" goes on past its built list; the other personal rows are one list.
			return if (feed == MediaFeed.RECOMMENDED) morePicks(page) else Result.Success(FeedPage(emptyList(), totalPages = 1))
		}
		val snapshot = engine.awaitFeed()
			// Only the main row shows the error (with Retry); the others just stay hidden.
			?: return if (feed == MediaFeed.RECOMMENDED) Result.Error(NetworkError.NO_INTERNET) else Result.Success(FeedPage(emptyList(), 1))
		delivered[feed] = snapshot
		val row = snapshot.row(rowId)
		val hidden = notInterested.keys()
		val items = row?.items.orEmpty().filter { MediaKey(it.id, it.mediaType) !in hidden }.map { it.toSummary() }
		val endless = feed == MediaFeed.RECOMMENDED && items.isNotEmpty()
		return Result.Success(FeedPage(items, if (endless) Int.MAX_VALUE else 1, row?.title, row?.screenTitle))
	}

	/** Where "Recommended For You" has got to past its built list; starts over with each new build. */
	private class More(val builtAt: Long, val shown: HashSet<MediaKey>, var nextSourcePage: Int = 2, val items: ArrayList<FeedItem> = ArrayList())
	private var more: More? = null
	private val moreLock = Mutex()

	private suspend fun morePicks(page: Int): Result<FeedPage, NetworkError> = moreLock.withLock {
		val snapshot = delivered[MediaFeed.RECOMMENDED] ?: engine.awaitFeed() ?: return Result.Error(NetworkError.NO_INTERNET)
		val state = more?.takeIf { it.builtAt == snapshot.builtAt }
			?: More(snapshot.builtAt, snapshot.row(FeedRows.TopPicks)?.items.orEmpty().mapTo(HashSet()) { MediaKey(it.id, it.mediaType) })
				.also { more = it }
		return when (val r = engine.morePicks(state.nextSourcePage, state.shown)) {
			is Result.Success -> {
				val picks = r.data
				state.nextSourcePage = picks.nextSourcePage
				picks.items.forEach { state.shown += MediaKey(it.id, it.mediaType) }
				state.items += picks.items
				// When every source is out, the page count ends here so the list stops asking.
				val total = if (picks.exhausted) (if (picks.items.isEmpty()) page - 1 else page) else Int.MAX_VALUE
				Result.Success(FeedPage(picks.items.map { it.toSummary() }, total))
			}
			is Result.Error -> r
			Result.Loading -> Result.Error(NetworkError.UNKNOWN)
		}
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
			?: more?.takeIf { feed == MediaFeed.RECOMMENDED }?.items?.firstOrNull { it.id == id && it.mediaType == mediaType }

	/** Emits whenever the engine's feed state changes (first build done, failed, rebuilt). */
	val recommendationUpdates: Flow<FeedState> = engine.state.map { it }.distinctUntilChanged()
}
