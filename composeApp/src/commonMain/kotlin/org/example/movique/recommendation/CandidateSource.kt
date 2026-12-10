package org.example.movique.recommendation

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.example.movique.data.local.CachedResponse
import org.example.movique.data.local.MediaKey
import org.example.movique.data.local.MediaType
import org.example.movique.data.local.ResponseCacheDao
import org.example.movique.data.models.search.MultiSearchResponseModel
import org.example.movique.util.NetworkError
import org.example.movique.util.Result
import kotlin.time.Clock
import kotlin.time.Duration

/** A title the engine might recommend, with the fields ranking needs. Compact, so caching it is cheap. */
@Serializable
internal data class Candidate(
	val id: Int,
	val mediaType: String,
	val title: String,
	val posterPath: String?,
	val backdropPath: String?,
	val overview: String?,
	val releaseDate: String?,
	val voteAverage: Double?,
	val voteCount: Int,
	val popularity: Double,
	val genreIds: List<Int>,
	val originalLanguage: String?,
	val adult: Boolean = false
) {
	val key get() = MediaKey(id, mediaType)
}

@Serializable
private data class CandidateList(val items: List<Candidate>)

/**
 * One TMDB list as candidates, from the [ResponseCacheDao] while it's fresh, else from TMDB
 * through [BackgroundTmdb]. If TMDB fails, an expired copy is better than nothing and is used.
 */
internal class CandidateSource(
	private val tmdb: BackgroundTmdb,
	private val cache: ResponseCacheDao,
	private val now: () -> Long = { Clock.System.now().toEpochMilliseconds() }
) {
	private val json = Json { ignoreUnknownKeys = true }

	/** The cached list if it's younger than [maxAge], without touching the network; null otherwise. */
	suspend fun cached(key: String, maxAge: Duration): List<Candidate>? =
		cache.get(key)?.takeIf { now() - it.fetchedAt <= maxAge.inWholeMilliseconds }?.decode()

	suspend fun get(
		key: String,
		maxAge: Duration,
		path: String,
		/** Fixed kind for lists that don't say (Discover); null when each result says (recommendations, trending). */
		mediaType: String?,
		params: Map<String, String> = emptyMap(),
		/** TMDB page; [key] must already tell pages apart. */
		page: Int = 1
	): Result<List<Candidate>, NetworkError> {
		val stored = cache.get(key)
		if (stored != null && now() - stored.fetchedAt <= maxAge.inWholeMilliseconds) {
			stored.decode()?.let { return Result.Success(it) }
		}
		return when (val result = tmdb.call { getList(path, page = page, params) }) {
			is Result.Success -> {
				val items = result.data.toCandidates(mediaType)
				cache.upsert(CachedResponse(key, json.encodeToString(CandidateList.serializer(), CandidateList(items)), now()))
				Result.Success(items)
			}
			is Result.Error -> stored?.decode()?.let { Result.Success(it) } ?: result
			Result.Loading -> Result.Error(NetworkError.UNKNOWN)
		}
	}

	private fun CachedResponse.decode(): List<Candidate>? =
		runCatching { json.decodeFromString(CandidateList.serializer(), body).items }.getOrNull()

	private fun MultiSearchResponseModel.toCandidates(fixedType: String?): List<Candidate> =
		results.mapNotNull { r ->
			val type = fixedType ?: r.mediaType
			if (type != MediaType.MOVIE && type != MediaType.TV) return@mapNotNull null // people
			val title = (r.title ?: r.name)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
			if (r.id <= 0) return@mapNotNull null
			Candidate(
				id = r.id,
				mediaType = type,
				title = title,
				posterPath = r.posterPath?.takeIf { it.isNotBlank() },
				backdropPath = r.backdropPath?.takeIf { it.isNotBlank() },
				overview = r.overview?.takeIf { it.isNotBlank() },
				releaseDate = (r.releaseDate ?: r.firstAirDate)?.takeIf { it.isNotBlank() },
				voteAverage = r.voteAverage,
				voteCount = r.voteCount ?: 0,
				popularity = r.popularity ?: 0.0,
				genreIds = r.genreIds.orEmpty(),
				originalLanguage = r.originalLanguage?.takeIf { it.isNotBlank() },
				adult = r.adult == true
			)
		}
}
