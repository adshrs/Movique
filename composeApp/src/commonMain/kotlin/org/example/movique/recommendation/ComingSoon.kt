package org.example.movique.recommendation

import org.example.movique.data.repository.NotInterestedRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.todayIn
import kotlinx.serialization.json.Json
import org.example.movique.data.local.CachedResponse
import org.example.movique.data.local.MediaType
import org.example.movique.data.local.ResponseCacheDao
import org.example.movique.data.local.SavedMedia
import org.example.movique.data.models.metadata.ScheduleResponseModel
import org.example.movique.data.repository.UserLibraryRepository
import org.example.movique.util.Result
import kotlin.math.ln
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours

/** One release on the Coming Soon screen. */
data class UpcomingItem(
	val id: Int,
	val mediaType: String,
	val title: String,
	val posterPath: String?,
	val backdropPath: String?,
	val date: LocalDate,
	/** "Movie", "New series", "Season 3 premiere", "S2 · E5 · The Long Night". */
	val detail: String,
	/** In the user's library (vs picked for their taste). */
	val fromLibrary: Boolean,
	/** Why a taste pick is here: "You like Sci-Fi". */
	val reason: String?,
	/** From an actor or director the user follows ("With …" / "By …" is the reason). */
	val fromFollowing: Boolean = false
)

data class ComingSoonResult(
	val items: List<UpcomingItem>,
	/** Some requests failed (offline): what's shown may be incomplete. */
	val incomplete: Boolean
)

/**
 * Coming Soon's data: upcoming movies in the library, the next episode of every library show,
 * and upcoming releases picked for the user's taste (Discover, ranked by the engine's profile).
 * Every TMDB answer is cached: a show's schedule for half a day (two weeks once it has ended),
 * the taste lists for a day, so opening the screen again costs nothing.
 */
class ComingSoon internal constructor(
	private val library: UserLibraryRepository,
	private val engine: RecommendationEngine,
	private val tmdb: BackgroundTmdb,
	private val cache: ResponseCacheDao,
	private val candidates: CandidateSource,
	private val notInterested: NotInterestedRepository,
	private val people: People,
	private val now: () -> Long = { Clock.System.now().toEpochMilliseconds() }
) {
	private val json = Json { ignoreUnknownKeys = true }

	/** [force] skips the cache (pull to refresh); otherwise cached answers are reused while fresh. */
	suspend fun load(force: Boolean = false): ComingSoonResult = withContext(Dispatchers.Default) {
		val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
		val saved = library.observeAll().first().filter { it.isActive }
		coroutineScope {
			val mine = async { fromLibrary(saved, today, force) }
			val forYou = async { forYou(saved, today, force) }
			val followed = async { fromFollowing(saved, today, force) }
			val (libraryItems, libraryFailed) = mine.await()
			val (tasteItems, tasteFailed) = forYou.await()
			val (followItems, followFailed) = followed.await()
			// A title shows once: from the library first, then from people followed, then taste.
			val items = (libraryItems + followItems + tasteItems)
				.distinctBy { it.mediaType to it.id }
				.sortedWith(compareBy({ it.date }, { !it.fromLibrary }, { it.title }))
			ComingSoonResult(items, incomplete = libraryFailed || tasteFailed || followFailed)
		}
	}

	/** Saved movies that aren't out yet (or have no date) and every saved show, checked for what's next. */
	private suspend fun fromLibrary(saved: List<SavedMedia>, today: LocalDate, force: Boolean): Pair<List<UpcomingItem>, Boolean> = coroutineScope {
		val todayText = today.toString()
		val toCheck = saved.filter {
			when (it.mediaType) {
				MediaType.MOVIE -> !it.isWatched && (it.releaseDate.isNullOrBlank() || it.releaseDate >= todayText)
				MediaType.TV -> true
				else -> false
			}
		}
		val results = toCheck.map { media -> async { media to schedule(media.mediaType, media.id, force) } }.awaitAll()
		val items = results.mapNotNull { (media, schedule) -> schedule?.toItem(media, today) }
		items to results.any { it.second == null }
	}

	private fun ScheduleResponseModel.toItem(media: SavedMedia, today: LocalDate): UpcomingItem? {
		val (dateText, detail) = when (media.mediaType) {
			MediaType.MOVIE -> releaseDate to "Movie"
			else -> {
				val next = nextEpisode ?: return null
				next.airDate to episodeLabel(next)
			}
		}
		val date = dateText?.takeIf { it.isNotBlank() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: return null
		if (date < today) return null
		return UpcomingItem(
			id = media.id, mediaType = media.mediaType, title = media.title,
			posterPath = posterPath ?: media.posterPath, backdropPath = backdropPath ?: media.backdropPath,
			date = date, detail = detail, fromLibrary = true, reason = null
		)
	}

	private fun episodeLabel(e: ScheduleResponseModel.Episode): String = when {
		e.episodeNumber == 1 && e.seasonNumber <= 1 -> "Series premiere"
		e.episodeNumber == 1 -> "Season ${e.seasonNumber} premiere"
		e.episodeType == "finale" -> "S${e.seasonNumber} · E${e.episodeNumber} · Season finale"
		else -> buildString {
			append("S${e.seasonNumber} · E${e.episodeNumber}")
			e.name?.takeIf { it.isNotBlank() && !it.startsWith("Episode ") }?.let { append(" · $it") }
		}
	}

	/** A title's schedule, cached; null when TMDB couldn't answer and nothing was cached. */
	private suspend fun schedule(mediaType: String, id: Int, force: Boolean): ScheduleResponseModel? {
		val key = "$SchedulePrefix$mediaType:$id"
		val stored = cache.get(key)
		val storedModel = stored?.let { runCatching { json.decodeFromString(ScheduleResponseModel.serializer(), it.body) }.getOrNull() }
		if (!force && stored != null && storedModel != null && now() - stored.fetchedAt <= ttlFor(storedModel).inWholeMilliseconds) return storedModel
		return when (val r = tmdb.call { getSchedule(mediaType, id) }) {
			is Result.Success -> {
				cache.upsert(CachedResponse(key, json.encodeToString(ScheduleResponseModel.serializer(), r.data), now()))
				r.data
			}
			else -> storedModel
		}
	}

	private fun ttlFor(model: ScheduleResponseModel): Duration =
		if (model.status in Finished) FinishedTtl else ScheduleTtl

	/** Upcoming titles from the actors and directors the user follows. */
	private suspend fun fromFollowing(saved: List<SavedMedia>, today: LocalDate, force: Boolean): Pair<List<UpcomingItem>, Boolean> {
		val feed = people.feed(force)
		val skip = saved.mapTo(HashSet()) { it.mediaType to it.id } + notInterested.keys().map { it.mediaType to it.id }
		val items = feed.releases.mapNotNull { r ->
			val c = r.credit
			val date = c.date ?: return@mapNotNull null
			if (date < today || (c.mediaType to c.id) in skip) return@mapNotNull null
			UpcomingItem(
				id = c.id, mediaType = c.mediaType, title = c.title,
				posterPath = c.posterPath, backdropPath = c.backdropPath, date = date,
				detail = if (c.mediaType == MediaType.TV) "New series" else "Movie",
				fromLibrary = false,
				// Short, so the chip fits: "With Chris Pine", "By Denis Villeneuve".
				reason = (if (r.people.all { it.department == Person.Directing }) "By " else "With ") + r.people.joinToString(" & ") { it.name },
				fromFollowing = true
			)
		}
		return items to feed.incomplete
	}

	/** Upcoming releases from Discover, ranked by the taste profile (dials included). */
	private suspend fun forYou(saved: List<SavedMedia>, today: LocalDate, force: Boolean): Pair<List<UpcomingItem>, Boolean> = coroutineScope {
		val profile = engine.currentProfile()
		val from = today.toString()
		val to = today.plus(DatePeriod(days = WindowDays)).toString()
		val topGenres = profile.topGenres(3).map { it.first }
		fun genresFor(kind: String) = topGenres.mapNotNull { Genres.forDiscover(it, kind) }.distinct().joinToString("|")

		val queries = buildList {
			val movieGenres = genresFor(MediaType.MOVIE)
			if (movieGenres.isNotEmpty()) add(MediaType.MOVIE to mapOf("with_genres" to movieGenres))
			add(MediaType.MOVIE to emptyMap())
			val tvGenres = genresFor(MediaType.TV)
			add(MediaType.TV to if (tvGenres.isNotEmpty()) mapOf("with_genres" to tvGenres) else emptyMap())
		}
		val lists = queries.map { (kind, extra) ->
			async {
				val dateKey = if (kind == MediaType.MOVIE) "primary_release_date" else "first_air_date"
				val params = extra + mapOf(
					"$dateKey.gte" to from, "$dateKey.lte" to to,
					"sort_by" to "popularity.desc", "include_adult" to "false"
				)
				val key = "list:upcoming/$kind?" + params.entries.sortedBy { it.key }.joinToString("&") { "${it.key}=${it.value}" }
				candidates.get(key, if (force) Duration.ZERO else TasteListTtl, "discover/$kind", kind, params)
			}
		}.awaitAll()

		// Library titles show in their own section; Not interested ones never come back here.
		val libraryKeys = saved.mapTo(HashSet()) { it.mediaType to it.id } + notInterested.keys().map { it.mediaType to it.id }
		val picks = lists.flatMap { (it as? Result.Success)?.data.orEmpty() }
			.distinctBy { it.mediaType to it.id }
			.filter { !it.adult && (it.mediaType to it.id) !in libraryKeys && it.posterPath != null }
			.mapNotNull { c ->
				val date = c.releaseDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: return@mapNotNull null
				if (date < today) return@mapNotNull null
				val genres = Genres.canonical(c.genreIds)
				if (profile.blocks(genres)) return@mapNotNull null
				val fit = profile.genreFit(genres)
				if (profile.learnedFrom > 0 && fit < MinFit) return@mapNotNull null
				val language = profile.languageFit(c.originalLanguage)
				// A small release in a language the user doesn't watch is noise; a big one may still interest them.
				if (profile.learnedFrom > 0 && language < MinLanguageFit && c.popularity < BigRelease) return@mapNotNull null
				val popularity = (ln(1 + c.popularity) / ln(501.0)).coerceIn(0.0, 1.0)
				val score = 0.45 * fit + 0.20 * language + 0.35 * popularity
				val liked = genres.filter { (profile.genres[it] ?: 0.0) > 0.3 }.maxByOrNull { profile.genres[it] ?: 0.0 }
				score to UpcomingItem(
					id = c.id, mediaType = c.mediaType, title = c.title,
					posterPath = c.posterPath, backdropPath = c.backdropPath, date = date,
					detail = if (c.mediaType == MediaType.TV) "New series" else "Movie",
					fromLibrary = false,
					reason = liked?.let { Genres.names[it] }?.let { "You like $it" } ?: "Popular upcoming"
				)
			}
			.sortedByDescending { it.first }
			.take(MaxPicks)
			.map { it.second }
		picks to lists.any { it !is Result.Success }
	}

	private companion object {
		const val SchedulePrefix = "schedule:"
		val ScheduleTtl = 12.hours
		val FinishedTtl = 14.days
		val TasteListTtl = 1.days
		val Finished = setOf("Ended", "Canceled", "Released")
		const val WindowDays = 120
		const val MaxPicks = 30
		const val MinLanguageFit = 0.05
		/** TMDB popularity above which a release is shown whatever its language. */
		const val BigRelease = 40.0
		/** Taste picks must at least not clash with the user's genres. */
		const val MinFit = -0.1
	}
}
