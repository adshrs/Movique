package org.example.movique.recommendation

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import org.example.movique.data.local.CachedResponse
import org.example.movique.data.local.MediaKey
import org.example.movique.data.local.ResponseCacheDao
import org.example.movique.data.local.MediaMetadata
import org.example.movique.data.local.MediaMetadataDao
import org.example.movique.data.local.SavedMedia
import org.example.movique.data.local.toIdText
import org.example.movique.data.models.metadata.MetadataResponseModel
import org.example.movique.util.NetworkError
import org.example.movique.util.Result
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days

/**
 * Keeps [MediaMetadata] for every library title: fetches what's missing or old, strongest titles
 * first, in small batches through [BackgroundTmdb]. Each batch is saved as it lands, so an
 * interrupted run (app backgrounded, library changed, no signal) just resumes next time.
 */
class MetadataStore(
	private val tmdb: BackgroundTmdb,
	private val dao: MediaMetadataDao,
	private val cache: ResponseCacheDao,
	private val now: () -> Long = { Clock.System.now().toEpochMilliseconds() }
) {
	suspend fun getAll(): List<MediaMetadata> = dao.getAll()

	/**
	 * Fetches metadata for the titles in [library] that need it. Stops early when the network is
	 * down or the key is rejected (trying every title would just fail every time).
	 */
	suspend fun backfill(library: List<SavedMedia>): BackfillResult {
		val fresh = dao.freshKeys(freshSince = now() - RefreshAfter.inWholeMilliseconds).toHashSet()
		// Titles TMDB couldn't return lately (removed, broken): not worth a request every run.
		val failedLately = cache.keysWithPrefix(FailedPrefix, since = now() - RetryFailedAfter.inWholeMilliseconds).toHashSet()
		val missing = library
			.filter { MediaKey(it.id, it.mediaType) !in fresh && failedKey(it.mediaType, it.id) !in failedLately }
			.sortedWith(compareByDescending<SavedMedia> { it.signalStrength() }.thenByDescending { it.updatedAt })
		if (missing.isEmpty()) return BackfillResult(fetched = 0, remaining = 0, stoppedBy = null)

		var fetched = 0
		missing.chunked(BatchSize).forEach { batch ->
			val results = coroutineScope {
				batch.map { media ->
					async { media to tmdb.call { getMetadata(media.mediaType, media.id) } }
				}.awaitAll()
			}
			val rows = results.mapNotNull { (media, result) ->
				(result as? Result.Success)?.data?.toMetadata(media.mediaType, now())
			}
			if (rows.isNotEmpty()) dao.upsertAll(rows)
			fetched += rows.size
			results.forEach { (media, result) ->
				if (result is Result.Error && result.error in TitleProblems) {
					cache.upsert(CachedResponse(failedKey(media.mediaType, media.id), body = "", fetchedAt = now()))
				}
			}

			val fatal = results.firstNotNullOfOrNull { (_, result) -> (result as? Result.Error)?.error?.takeIf { it in Fatal } }
			if (fatal != null) return BackfillResult(fetched, remaining = missing.size - fetched, stoppedBy = fatal)
		}
		return BackfillResult(fetched, remaining = missing.size - fetched, stoppedBy = null)
	}

	data class BackfillResult(val fetched: Int, val remaining: Int, val stoppedBy: NetworkError?)

	private companion object {
		/** Titles fetched together; [BackgroundTmdb] still caps how many run at once. */
		const val BatchSize = 12
		/** Ratings, popularity and keywords drift; refetch rows older than this. */
		val RefreshAfter = 60.days
		val Fatal = setOf(NetworkError.NO_INTERNET, NetworkError.UNAUTHORIZED)
		/** Errors about the title itself (gone from TMDB, unreadable), not the connection. */
		val TitleProblems = setOf(NetworkError.UNKNOWN, NetworkError.SERIALIZATION)
		val RetryFailedAfter = 7.days
		const val FailedPrefix = "metafail:"
		fun failedKey(mediaType: String, id: Int) = "$FailedPrefix$mediaType:$id"
	}
}

/** Rough order for fetching: titles that say the most about the user's taste go first. */
private fun SavedMedia.signalStrength(): Int =
	(if (isFavorite) 3 else 0) + (if ((userRating ?: 0f) >= 4f) 2 else 0) + (if (isWatchlist) 1 else 0) + (if (isWatched) 1 else 0)

private fun MetadataResponseModel.toMetadata(mediaType: String, fetchedAt: Long) = MediaMetadata(
	id = id,
	mediaType = mediaType,
	genreIds = genres.map { it.id }.toIdText(),
	keywordIds = (keywords?.keywords.orEmpty() + keywords?.results.orEmpty()).map { it.id }.distinct().take(MaxKeywords).toIdText(),
	collectionId = collection?.id?.takeIf { it > 0 },
	originalLanguage = originalLanguage?.takeIf { it.isNotBlank() },
	year = (releaseDate ?: firstAirDate)?.take(4)?.toIntOrNull(),
	runtimeMinutes = runtime ?: episodeRunTime.firstOrNull(),
	voteAverage = voteAverage,
	voteCount = voteCount,
	popularity = popularity,
	fetchedAt = fetchedAt
)

/** TMDB lists keywords most-relevant first; the tail is mostly noise. */
private const val MaxKeywords = 20
