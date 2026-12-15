package org.example.movique.data.repository

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.example.movique.data.local.MediaType
import org.example.movique.data.local.mediaSummaryOf
import org.example.movique.networking.TmdbClient
import org.example.movique.recommendation.Genres
import org.example.movique.util.NetworkError
import org.example.movique.util.Result
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days

/** Which kinds of title a Discover search returns. */
@Serializable
enum class DiscoverKind(val label: String, val types: List<String>) {
	ALL("All", listOf(MediaType.MOVIE, MediaType.TV)),
	MOVIES("Movies", listOf(MediaType.MOVIE)),
	TV("TV", listOf(MediaType.TV))
}

@Serializable
enum class DiscoverSort(val label: String, val hint: String) {
	POPULAR("Popular", "What everyone's watching"),
	TOP_RATED("Top rated", "Highest rated, with plenty of votes"),
	NEWEST("Newest", "Latest releases first"),
	HIDDEN_GEMS("Hidden gems", "Loved by the few who found them")
}

/** Length bands. A film's runtime and an episode's differ, so each band has both. */
@Serializable
enum class RuntimeBand(val label: String, val hint: String, val movie: IntRange, val tv: IntRange) {
	// No overlap: each length belongs to one band (a 95-minute film is Standard, not both).
	SHORT("Short", "Under 1h 35m · episodes under 30m", 1..94, 1..29),
	STANDARD("Standard", "1h 35m to 2h 20m · episodes 30m to 1h", 95..139, 30..59),
	LONG("Long", "2h 20m or more · episodes 1h or more", 140..600, 60..600)
}

/**
 * A ready-made mix of filters for a feeling rather than a genre. [genresAny] are canonical genre
 * ids, any of which may match; [without] rules genres out; [keywordsAny] are TMDB keyword ids.
 */
@Serializable
enum class Mood(
	val label: String,
	val blurb: String,
	val genresAny: List<Int> = emptyList(),
	val without: List<Int> = emptyList(),
	val keywordsAny: List<Int> = emptyList(),
	val minRating: Double? = null,
	val runtime: RuntimeBand? = null,
	val language: String? = null
) {
	FEEL_GOOD("Feel-good", "Warm, light and easy to love", genresAny = listOf(35, 10751, 10749, 10402), without = listOf(27, 53, 10752, 80), minRating = 6.8),
	MIND_BENDING("Mind-bending", "Twists, loops and puzzles", genresAny = listOf(878, 9648, 53), without = listOf(16, 10751), keywordsAny = listOf(326438, 4379, 4565), minRating = 6.5),
	EDGE_OF_SEAT("Edge of your seat", "Tense from start to finish", genresAny = listOf(53, 80, 9648), without = listOf(35, 10751, 16), minRating = 6.8),
	COSY("Cosy night in", "Gentle, funny, nothing scary", genresAny = listOf(10751, 16, 35), without = listOf(27, 53, 80, 10752), minRating = 6.5),
	GOOD_CRY("A good cry", "Bring tissues", genresAny = listOf(18, 10749), keywordsAny = listOf(156924, 346048, 6564), minRating = 6.5),
	LAUGH("Laugh out loud", "Comedy, and only comedy", genresAny = listOf(35), without = listOf(18, 27, 53), minRating = 6.3),
	EPIC("Epic worlds", "Big, long and far away", genresAny = listOf(14, 878, 12), runtime = RuntimeBand.LONG, minRating = 6.8),
	AFTER_DARK("After dark", "Horror and things that creep", genresAny = listOf(27, 9648), without = listOf(35, 10751), minRating = 6.0),
	TRUE_STORIES("True stories", "It really happened", keywordsAny = listOf(9672, 5565), minRating = 6.5),
	HEISTS("Heists & capers", "One last job", keywordsAny = listOf(10051), minRating = 6.3),
	COMING_OF_AGE("Coming of age", "Growing up, all at once", keywordsAny = listOf(10683), minRating = 6.5),
	ROAD_TRIP("On the road", "Road trips and long drives", keywordsAny = listOf(7312), minRating = 6.3),
	ANIME("Anime nights", "Japanese animation", genresAny = listOf(16), language = "ja", minRating = 7.0)
}

/**
 * Whether a title already on the phone fits this mood, by the same rules Discover is asked with:
 * any of [Mood.genresAny], none of [Mood.without], any of [Mood.keywordsAny], and the mood's
 * length, language and rating floor. [genres] are canonical ids.
 */
fun Mood.matches(mediaType: String, genres: List<Int>, keywords: List<Int>, runtimeMinutes: Int?, language: String?, rating: Double?): Boolean {
	if (genresAny.isNotEmpty() && genresAny.none { it in genres }) return false
	if (without.any { it in genres }) return false
	if (keywordsAny.isNotEmpty() && keywordsAny.none { it in keywords }) return false
	runtime?.let { band -> if (runtimeMinutes == null || !band.fits(runtimeMinutes, mediaType)) return false }
	this.language?.let { if (language != it) return false }
	minRating?.let { if (rating == null || rating < it) return false }
	return true
}

/** Whether [minutes] (a film's length, or a show's episode length) is in this band. */
fun RuntimeBand.fits(minutes: Int, mediaType: String): Boolean = minutes in (if (mediaType == MediaType.TV) tv else movie)

/** A named TMDB thing a filter points at (a studio). */
@Serializable
data class NamedId(val id: Int, val name: String)

/**
 * Everything a Discover search can be narrowed by. Defaults mean "no filter"; [isDefault] tells the
 * Search tab to show its landing page instead of results.
 */
/** Anime in the results: as normal, nothing else, or none at all. */
enum class AnimeMode(val label: String) { ANY("Include"), ONLY("Only anime"), HIDE("Hide anime") }

/** TMDB's "anime" keyword; it tags nearly every Japanese animated title. */
const val AnimeKeyword = 210024

/** Japanese animation, the same test the Home tab's Anime feeds use. */
fun isAnime(genreIds: Collection<Int>?, originalLanguage: String?): Boolean =
	originalLanguage == "ja" && genreIds.orEmpty().contains(16)

@Serializable
data class DiscoverFilters(
	val kind: DiscoverKind = DiscoverKind.ALL,
	val sort: DiscoverSort = DiscoverSort.POPULAR,
	/** Canonical genre ids; a title must have all of them. */
	val genres: List<Int> = emptyList(),
	val fromYear: Int? = null,
	val toYear: Int? = null,
	/** TMDB rating floor out of 10. */
	val minRating: Int? = null,
	val runtime: RuntimeBand? = null,
	/** Original language (ISO 639-1). */
	val language: String? = null,
	val company: NamedId? = null,
	val onMyServices: Boolean = false,
	val byFollowed: Boolean = false,
	val hideWatched: Boolean = false,
	val mood: Mood? = null,
	val anime: AnimeMode = AnimeMode.ANY
) {
	val isDefault: Boolean get() = this == DiscoverFilters()

	/** How many filters are set (kind and sort aside), for the Filters button's badge. */
	val count: Int
		get() = listOf(
			genres.isNotEmpty(), fromYear != null || toYear != null, minRating != null, runtime != null,
			language != null, company != null, onMyServices, byFollowed, hideWatched, mood != null,
			anime != AnimeMode.ANY
		).count { it }

	/** A short name for these filters, for a list's title ("Sci-Fi & Mystery"). */
	fun title(): String {
		val parts = buildList {
			mood?.let { add(it.label) }
			if (anime == AnimeMode.ONLY && mood != Mood.ANIME) add("Anime")
			if (genres.isNotEmpty()) add(genres.mapNotNull { Genres.names[it] }.joinToString(" & "))
			company?.let { add(it.name) }
			language?.let { add(languageName(it)) }
			years()?.let { add(it) }
			if (onMyServices) add("On Your Services")
			if (byFollowed) add("From People You Follow")
		}
		val kindPart = when (kind) {
			DiscoverKind.ALL -> ""
			DiscoverKind.MOVIES -> " Movies"
			DiscoverKind.TV -> " TV"
		}
		return when {
			parts.isEmpty() && sort == DiscoverSort.POPULAR -> "Popular$kindPart".trim()
			parts.isEmpty() -> "${sort.label.replaceFirstChar { it.uppercase() }}$kindPart"
			else -> parts.take(2).joinToString(" · ") + kindPart
		}
	}

	fun years(): String? = when {
		fromYear != null && toYear != null && fromYear == toYear -> "$fromYear"
		fromYear != null && toYear != null && toYear - fromYear == 9 && fromYear % 10 == 0 -> "${fromYear}s"
		fromYear != null && toYear != null -> "$fromYear–$toYear"
		fromYear != null -> "$fromYear onwards"
		toYear != null -> "Before ${toYear + 1}"
		else -> null
	}

	fun encode(): String = FiltersJson.encodeToString(this)

	companion object {
		fun decode(text: String): DiscoverFilters = runCatching { FiltersJson.decodeFromString<DiscoverFilters>(text) }.getOrDefault(DiscoverFilters())
	}
}

private val FiltersJson = Json { ignoreUnknownKeys = true }

/** Original languages offered in the filters, most asked for first. */
val DiscoverLanguages: List<Pair<String, String>> = listOf(
	"en" to "English", "ja" to "Japanese", "ko" to "Korean", "hi" to "Hindi", "fr" to "French",
	"es" to "Spanish", "it" to "Italian", "de" to "German", "zh" to "Chinese", "ta" to "Tamil",
	"te" to "Telugu", "ml" to "Malayalam", "pt" to "Portuguese", "tr" to "Turkish", "sv" to "Swedish",
	"da" to "Danish", "th" to "Thai", "ru" to "Russian"
)

fun languageName(code: String): String =
	DiscoverLanguages.firstOrNull { it.first == code }?.second ?: OtherLanguages[code] ?: code.uppercase()

/** Names for languages a library title can have that the filter's own list leaves out. */
private val OtherLanguages = mapOf(
	"cn" to "Cantonese", "ru" to "Russian", "th" to "Thai", "id" to "Indonesian", "pl" to "Polish",
	"nl" to "Dutch", "da" to "Danish", "no" to "Norwegian", "fi" to "Finnish", "fa" to "Persian",
	"ar" to "Arabic", "he" to "Hebrew", "el" to "Greek", "hu" to "Hungarian", "cs" to "Czech",
	"ro" to "Romanian", "uk" to "Ukrainian", "vi" to "Vietnamese", "tl" to "Tagalog", "bn" to "Bengali",
	"mr" to "Marathi", "kn" to "Kannada", "pa" to "Punjabi", "ur" to "Urdu", "ne" to "Nepali", "is" to "Icelandic", "af" to "Afrikaans",
	"ms" to "Malay", "sr" to "Serbian", "hr" to "Croatian", "sk" to "Slovak", "bg" to "Bulgarian", "ca" to "Catalan"
)

/** What the filters need from the user's own data (their services and the people they follow). */
internal class DiscoverContext(val region: String, val providers: List<Int>, val people: List<Int>)

/** One page of a Discover search, with how many titles match in all. */
data class DiscoverPage(val page: FeedPage, val totalResults: Int)

/**
 * Discover searches built from [DiscoverFilters]. "All" asks TMDB for movies and TV at once and
 * interleaves the two pages, so a mixed list reads movie, show, movie, show.
 */
class DiscoverRepository(
	private val client: TmdbClient,
	private val library: UserLibraryRepository,
	private val following: FollowingRepository,
	private val services: StreamingServices
) {
	/**
	 * One page. [ascending] reads a popularity search from its least popular end, and [minVotes]
	 * overrides the vote floor: Random Pick uses both to reach every page of a big search.
	 */
	suspend fun page(filters: DiscoverFilters, page: Int, ascending: Boolean = false, minVotes: Int? = null): Result<DiscoverPage, NetworkError> = coroutineScope {
		val context = DiscoverContext(
			services.region.value,
			services.selected.value.map { it.id },
			if (filters.byFollowed) following.getAll().map { it.id } else emptyList()
		)
		val requests = filters.kind.types.mapNotNull { type -> filters.params(type, context, ascending, minVotes)?.let { type to it } }
		if (requests.isEmpty()) return@coroutineScope Result.Success(DiscoverPage(FeedPage(emptyList(), 1), 0))
		val results = requests.map { (type, params) ->
			async { type to client.getList("discover/$type", page, params) }
		}.awaitAll()
		val ok = results.mapNotNull { (type, r) -> (r as? Result.Success)?.let { type to it.data } }
		if (ok.isEmpty()) {
			@Suppress("UNCHECKED_CAST")
			return@coroutineScope (results.first().second as? Result.Error) ?: Result.Error(NetworkError.UNKNOWN)
		}
		// The user's genres (or "only anime") take Discover's genre slot, so a mood's any-of genres
		// can't be sent too: they're checked here instead.
		val moodGenres = filters.mood?.genresAny?.takeIf { it.isNotEmpty() && (filters.genres.isNotEmpty() || filters.anime == AnimeMode.ONLY) }
		val watched = if (filters.hideWatched) library.observeWatched().first().mapTo(HashSet()) { it.mediaType to it.id } else emptySet()
		val lists = ok.map { (type, data) ->
			data.results
				.filter { !it.posterPath.isNullOrBlank() && (type to it.id) !in watched }
				// The keyword misses the odd untagged title: drop Japanese animation here too.
				.filter { filters.anime != AnimeMode.HIDE || !isAnime(it.genreIds, it.originalLanguage) }
				.filter { moodGenres == null || Genres.canonical(it.genreIds.orEmpty()).any { g -> g in moodGenres } }
				.mapNotNull {
					mediaSummaryOf(it.id, type, it.title ?: it.name, it.posterPath, it.backdropPath, it.overview, it.releaseDate ?: it.firstAirDate, it.voteAverage, it.genreIds, it.originalLanguage)
				}
		}
		val items = buildList {
			val longest = lists.maxOf { it.size }
			for (i in 0 until longest) lists.forEach { list -> list.getOrNull(i)?.let(::add) }
		}
		// Discover serves 500 pages of any one search at most.
		val totalPages = ok.maxOf { it.second.totalPages.coerceAtMost(500) }.coerceAtLeast(1)
		Result.Success(DiscoverPage(FeedPage(items, totalPages), ok.sumOf { it.second.totalResults }))
	}

	/** How many titles match, for the filter sheet's "Show 1,248 titles". */
	suspend fun count(filters: DiscoverFilters): Result<Int, NetworkError> = when (val r = page(filters.copy(hideWatched = false), 1)) {
		is Result.Success -> Result.Success(r.data.totalResults)
		is Result.Error -> r
		Result.Loading -> Result.Error(NetworkError.UNKNOWN)
	}
}

/**
 * The Discover query for [type], or null when no title of that type can match (TV has no Horror
 * genre, people filters are films only).
 */
internal fun DiscoverFilters.params(type: String, context: DiscoverContext, ascending: Boolean, minVotes: Int?): Map<String, String>? {
	val movie = type == MediaType.MOVIE
	if (byFollowed && (!movie || context.people.isEmpty())) return null
	val onlyAnime = anime == AnimeMode.ONLY
	// Anime is Japanese: only anime in another language, or no anime but the anime mood, can't match.
	if (onlyAnime && language != null && language != "ja") return null
	if (anime == AnimeMode.HIDE && mood == Mood.ANIME) return null
	return buildMap {
		put("include_adult", "false") // (getList already asks for en-US; a second "language" is rejected)
		if (!movie) put("include_null_first_air_dates", "false")

		// Genres: the user's picks must all match; otherwise a mood's may match any.
		if (genres.isNotEmpty() || onlyAnime) {
			// Only anime: Animation is required too (a mood's any-of genres can't be combined with it).
			val required = if (onlyAnime) (genres + 16).distinct() else genres
			val mapped = required.map { Genres.forDiscover(it, type) ?: return null }.distinct()
			put("with_genres", mapped.joinToString(","))
		} else if (mood != null && mood.genresAny.isNotEmpty()) {
			val mapped = mood.genresAny.mapNotNull { Genres.forDiscover(it, type) }.distinct()
			if (mapped.isEmpty()) return null
			put("with_genres", mapped.joinToString("|"))
		}
		// Hidden gems leaves out concert films, news and talk shows, which game the ratings.
		val gemsWithout = if (sort == DiscoverSort.HIDDEN_GEMS) listOf(99, 10402, 10763, 10764, 10767) else emptyList()
		(mood?.without.orEmpty() + gemsWithout).filter { !(onlyAnime && it == 16) }.mapNotNull { Genres.forDiscover(it, type) }.distinct().takeIf { it.isNotEmpty() }
			?.let { put("without_genres", it.joinToString(",")) }
		mood?.keywordsAny?.takeIf { it.isNotEmpty() }?.let { put("with_keywords", it.joinToString("|")) }
		if (anime == AnimeMode.HIDE) put("without_keywords", "$AnimeKeyword")

		val dateKey = if (movie) "primary_release_date" else "first_air_date"
		fromYear?.let { put("$dateKey.gte", "$it-01-01") }
		// Hidden gems are overlooked, not merely new: a fresh release's first few votes run high.
		val today = (if (sort == DiscoverSort.HIDDEN_GEMS) Clock.System.now() - 365.days else Clock.System.now()).toString().take(10)
		val until = toYear?.let { "$it-12-31" }
		put("$dateKey.lte", if (until != null && until < today) until else today)

		(runtime ?: mood?.runtime)?.let { band ->
			val range = if (movie) band.movie else band.tv
			put("with_runtime.gte", "${range.first}")
			put("with_runtime.lte", "${range.last}")
		}
		(language ?: if (onlyAnime) "ja" else mood?.language)?.let { put("with_original_language", it) }
		company?.let { put("with_companies", "${it.id}") }
		if (onMyServices && context.providers.isNotEmpty()) {
			put("with_watch_providers", context.providers.joinToString("|"))
			put("watch_region", context.region)
			put("with_watch_monetization_types", "flatrate|free|ads")
		}
		if (byFollowed) put("with_people", context.people.joinToString("|"))

		val floor = listOfNotNull(minRating?.toDouble(), mood?.minRating).maxOrNull()
		when (sort) {
			DiscoverSort.POPULAR -> {
				put("sort_by", if (ascending) "popularity.asc" else "popularity.desc")
				put("vote_count.gte", "${minVotes ?: if (movie) 20 else 10}")
			}
			DiscoverSort.TOP_RATED -> {
				put("sort_by", "vote_average.desc")
				put("vote_count.gte", if (movie) "300" else "150")
			}
			DiscoverSort.NEWEST -> {
				put("sort_by", "$dateKey.desc")
				put("vote_count.gte", "5")
			}
			DiscoverSort.HIDDEN_GEMS -> {
				put("sort_by", "vote_average.desc")
				put("vote_count.gte", if (movie) "300" else "100")
				put("vote_count.lte", if (movie) "2500" else "900")
			}
		}
		val gemFloor = if (sort == DiscoverSort.HIDDEN_GEMS) (if (movie) 7.2 else 7.4) else null
		listOfNotNull(floor, gemFloor).maxOrNull()?.let { put("vote_average.gte", "$it") }
	}
}
