package org.example.movique.recommendation

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import org.example.movique.data.local.CachedResponse
import org.example.movique.data.local.MediaKey
import org.example.movique.data.local.ResponseCacheDao
import org.example.movique.data.local.MediaMetadata
import org.example.movique.data.local.MediaMetadataDao
import org.example.movique.data.local.MediaType
import org.example.movique.data.local.KeywordName
import org.example.movique.data.local.TasteSettingsDao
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
	private val tasteSettings: TasteSettingsDao,
	private val now: () -> Long = { Clock.System.now().toEpochMilliseconds() }
) {
	suspend fun getAll(): List<MediaMetadata> = dao.getAll()

	/**
	 * Fetches metadata for the [titles] that need it, in the order given (most telling first).
	 * Stops early when the network is down or the key is rejected (trying every title would just
	 * fail every time).
	 */
	suspend fun backfill(titles: List<MediaKey>): BackfillResult {
		val fresh = dao.freshKeys(freshSince = now() - RefreshAfter.inWholeMilliseconds).toHashSet()
		// Titles TMDB couldn't return lately (removed, broken): not worth a request every run.
		val failedLately = cache.keysWithPrefix(FailedPrefix, since = now() - RetryFailedAfter.inWholeMilliseconds).toHashSet()
		val missing = titles.filter { it !in fresh && failedKey(it.mediaType, it.id) !in failedLately }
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
			// Keyword names come in the same response: kept for the Your Taste screen.
			val names = results.flatMap { (_, result) -> (result as? Result.Success)?.data?.keywordList().orEmpty() }
				.filter { it.name.isNotBlank() }.distinctBy { it.id }.map { KeywordName(it.id, it.name) }
			if (names.isNotEmpty()) tasteSettings.upsertKeywordNames(names)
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

	/**
	 * Names for [ids], from the device when known (saved during backfill), else asked of TMDB
	 * once and kept. Ids TMDB can't name are left out.
	 */
	suspend fun keywordNames(ids: List<Int>): Map<Int, String> {
		if (ids.isEmpty()) return emptyMap()
		val known = tasteSettings.keywordNames(ids).associate { it.id to it.name }
		val missing = ids.filter { it !in known }
		if (missing.isEmpty()) return known
		val fetched = coroutineScope {
			missing.map { id -> async { tmdb.call { getKeyword(id) } } }.awaitAll()
		}.mapNotNull { (it as? Result.Success)?.data?.takeIf { k -> k.id > 0 && k.name.isNotBlank() } }
			.map { KeywordName(it.id, it.name) }
		if (fetched.isNotEmpty()) tasteSettings.upsertKeywordNames(fetched)
		return known + fetched.associate { it.id to it.name }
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

private fun MetadataResponseModel.toMetadata(mediaType: String, fetchedAt: Long) = MediaMetadata(
	id = id,
	mediaType = mediaType,
	genreIds = genres.map { it.id }.toIdText(),
	keywordIds = keywordList().map { it.id }.distinct().take(MaxKeywords).toIdText(),
	collectionId = collection?.id?.takeIf { it > 0 },
	originalLanguage = originalLanguage?.takeIf { it.isNotBlank() },
	year = (releaseDate ?: firstAirDate)?.take(4)?.toIntOrNull(),
	// TMDB has stopped filling episode_run_time for many shows: the latest episode's runtime stands in.
	runtimeMinutes = (runtime ?: episodeRunTime.firstOrNull() ?: lastEpisode?.runtime)?.takeIf { it > 0 },
	episodeCount = if (mediaType == MediaType.TV) (numberOfEpisodes ?: 0).coerceAtLeast(0) else null,
	voteAverage = voteAverage,
	voteCount = voteCount,
	popularity = popularity,
	fetchedAt = fetchedAt
)

private fun MetadataResponseModel.keywordList() = keywords?.keywords.orEmpty() + keywords?.results.orEmpty()

/** TMDB lists keywords most-relevant first; the tail is mostly noise. */
private const val MaxKeywords = 20
