package org.example.movique.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.example.movique.recommendation.FeedRows
import org.example.movique.recommendation.FeedState
import org.example.movique.recommendation.RecommendationEngine
import org.example.movique.util.NetworkError
import org.example.movique.util.Result

/** Where every [MediaFeed] comes from: TMDB lists, or the recommendation engine's saved feed. */
class FeedRepository(
	private val tmdb: TmdbRepository,
	private val engine: RecommendationEngine
) {
	/** builtAt of the personal feed last handed out, to tell when a newer one is ready. */
	private var deliveredBuild = 0L

	suspend fun getFeed(feed: MediaFeed, page: Int = 1): Result<FeedPage, NetworkError> = when {
		feed != MediaFeed.RECOMMENDED -> tmdb.getFeed(feed, page)
		page > 1 -> Result.Success(FeedPage(emptyList(), totalPages = 1)) // one ranked list, no paging
		else -> {
			val snapshot = engine.awaitFeed()
			if (snapshot == null) Result.Error(NetworkError.NO_INTERNET)
			else {
				deliveredBuild = snapshot.builtAt
				val items = snapshot.row(FeedRows.TopPicks)?.items.orEmpty().map { it.toSummary() }
				Result.Success(FeedPage(items, totalPages = 1))
			}
		}
	}

	/** Pull-to-refresh: personal rows are rebuilt from scratch first; TMDB lists are just fetched again. */
	suspend fun refresh(feed: MediaFeed): Result<FeedPage, NetworkError> {
		if (feed == MediaFeed.RECOMMENDED) engine.refreshNow()
		return getFeed(feed)
	}

	/** True when the engine has finished a newer personal feed than the one last shown. */
	fun isStale(feed: MediaFeed): Boolean {
		if (feed != MediaFeed.RECOMMENDED) return false
		val ready = engine.state.value as? FeedState.Ready ?: return false
		return ready.snapshot.builtAt != deliveredBuild
	}

	/** Emits whenever the engine's feed state changes (first build done, failed, rebuilt). */
	val recommendationUpdates: Flow<FeedState> = engine.state.map { it }.distinctUntilChanged()
}
