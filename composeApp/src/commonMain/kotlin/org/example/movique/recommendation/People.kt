package org.example.movique.recommendation

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.todayIn
import kotlinx.serialization.json.Json
import org.example.movique.data.local.CachedResponse
import org.example.movique.data.local.FollowedPerson
import org.example.movique.data.local.MediaType
import org.example.movique.data.local.ResponseCacheDao
import org.example.movique.data.models.person.PersonResponseModel
import org.example.movique.data.repository.FollowingRepository
import org.example.movique.networking.TmdbClient
import org.example.movique.util.Result
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days

/** One title on a person's page or in the Following feed. */
data class PersonCredit(
	val id: Int,
	val mediaType: String,
	val title: String,
	val posterPath: String?,
	val backdropPath: String?,
	val overview: String?,
	val date: LocalDate?,
	val voteAverage: Double?,
	val voteCount: Int,
	val popularity: Double,
	/** "as Tony Stark", "Director", "Director · as Himself". */
	val role: String?,
	val directed: Boolean
)

data class Person(
	val id: Int,
	val name: String,
	val biography: String?,
	val birthday: LocalDate?,
	val deathday: LocalDate?,
	val placeOfBirth: String?,
	val profilePath: String?,
	/** TMDB's known-for department ("Acting", "Directing", "Writing"...). */
	val department: String?,
	/** Acting and directing credits, newest first; talk shows, news and appearances as themselves left out. */
	val credits: List<PersonCredit>
) {
	/** Only actors and directors can be followed. */
	val canFollow: Boolean get() = department == Acting || department == Directing || credits.any { it.directed }

	/** What they're followed as: their directing work if that's what they're known for. */
	val followDepartment: String get() = if (department == Directing || (department != Acting && credits.any { it.directed })) Directing else Acting

	/** Their best-known titles: most voted, a few. */
	val knownFor: List<PersonCredit> get() = credits.filter { it.posterPath != null }.sortedByDescending { it.voteCount }.take(10)

	/** A backdrop for their page: from their best-known title that has one. */
	val backdropPath: String? get() = credits.filter { it.backdropPath != null }.maxByOrNull { it.voteCount }?.backdropPath

	companion object {
		const val Acting = "Acting"
		const val Directing = "Directing"
	}
}

/** A new or upcoming title from people the user follows. */
data class FollowRelease(val credit: PersonCredit, val people: List<FollowedPerson>)

data class FollowFeed(val releases: List<FollowRelease>, val incomplete: Boolean)

/**
 * People: a person and their credits (cached for a day; a page reopens instantly and offline),
 * and the feed of new and upcoming titles from the people the user follows, used by the Following
 * screen and Coming Soon.
 */
class People(
	private val client: TmdbClient,
	private val cache: ResponseCacheDao,
	private val following: FollowingRepository,
	private val now: () -> Long = { Clock.System.now().toEpochMilliseconds() }
) {
	private val json = Json { ignoreUnknownKeys = true }
	private val permits = Semaphore(MaxConcurrent)

	fun today(): LocalDate = Clock.System.todayIn(TimeZone.currentSystemDefault())

	/** One person, from the cache while fresh; null when TMDB can't answer and nothing is cached. */
	suspend fun get(id: Int, force: Boolean = false): Person? {
		val key = "$Prefix$id"
		val stored = cache.get(key)
		val storedModel = stored?.let { runCatching { json.decodeFromString(PersonResponseModel.serializer(), it.body) }.getOrNull() }
		if (!force && storedModel != null && now() - stored.fetchedAt <= Fresh.inWholeMilliseconds) return storedModel.toPerson()
		return when (val r = permits.withPermit { client.getPerson(id) }) {
			is Result.Success -> {
				cache.upsert(CachedResponse(key, json.encodeToString(PersonResponseModel.serializer(), r.data), now()))
				r.data.toPerson()
			}
			else -> storedModel?.toPerson()
		}
	}

	/**
	 * What the people the user follows have coming up (up to two years out) and released lately
	 * (the last six months), newest first; one entry per title even when several of them are in it.
	 */
	suspend fun feed(force: Boolean = false): FollowFeed = withContext(Dispatchers.Default) {
		val people = following.getAll()
		if (people.isEmpty()) return@withContext FollowFeed(emptyList(), incomplete = false)
		val today = today()
		val from = today.minus(DatePeriod(months = RecentMonths))
		val to = today.plus(DatePeriod(years = AheadYears))
		val loaded = coroutineScope { people.map { p -> async { p to get(p.id, force) } }.awaitAll() }
		val byTitle = LinkedHashMap<Pair<String, Int>, Pair<PersonCredit, MutableList<FollowedPerson>>>()
		for ((followed, person) in loaded) {
			person ?: continue
			for (c in person.credits) {
				val date = c.date ?: continue
				if (date < from || date > to || c.posterPath == null) continue
				byTitle.getOrPut(c.mediaType to c.id) { c to ArrayList() }.second += followed
			}
		}
		val releases = byTitle.values
			.map { (credit, who) -> FollowRelease(credit, who.distinctBy { it.id }) }
			.sortedByDescending { it.credit.date }
		FollowFeed(releases, incomplete = loaded.any { it.second == null })
	}

	private fun PersonResponseModel.toPerson(): Person {
		fun parse(text: String?) = text?.takeIf { it.isNotBlank() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
		val acting = credits.cast.filter { it.isWorkCredit() }
		val directing = credits.crew.filter { it.job == "Director" && it.adult != true && it.mediaType in Kinds }
		val merged = LinkedHashMap<Pair<String, Int>, PersonCredit>()
		for (c in directing + acting) {
			val kind = c.mediaType ?: continue
			val title = c.displayTitle?.takeIf { it.isNotBlank() } ?: continue
			val key = kind to c.id
			val directed = c.job == "Director"
			val role = if (directed) "Director" else c.character?.takeIf { it.isNotBlank() }?.let { "as $it" }
			val existing = merged[key]
			merged[key] = if (existing == null) PersonCredit(
				id = c.id, mediaType = kind, title = title, posterPath = c.posterPath, backdropPath = c.backdropPath,
				overview = c.overview, date = parse(c.date), voteAverage = c.voteAverage, voteCount = c.voteCount ?: 0,
				popularity = c.popularity ?: 0.0, role = role, directed = directed
			) else existing.copy(
				role = listOfNotNull(existing.role, role).distinct().joinToString(" · "),
				directed = existing.directed || directed
			)
		}
		return Person(
			id = id,
			name = name ?: "",
			biography = biography?.takeIf { it.isNotBlank() },
			birthday = parse(birthday),
			deathday = parse(deathday),
			placeOfBirth = placeOfBirth?.takeIf { it.isNotBlank() },
			profilePath = profilePath,
			department = knownForDepartment,
			credits = merged.values.sortedWith(compareByDescending<PersonCredit> { it.date != null }.thenByDescending { it.date })
		)
	}

	/** An acting credit worth listing: not adult, not a talk show / news / reality appearance, not "Self". */
	private fun PersonResponseModel.Credit.isWorkCredit(): Boolean {
		if (adult == true || mediaType !in Kinds) return false
		if (mediaType == MediaType.TV && genreIds.any { it in NotWorkGenres }) return false
		val role = character.orEmpty().lowercase()
		return SelfRoles.none { role == it || role.startsWith("$it ") || role.contains("($it)") }
	}

	private companion object {
		const val Prefix = "person:"
		val Fresh = 1.days
		const val MaxConcurrent = 4
		const val RecentMonths = 6
		const val AheadYears = 2
		val Kinds = setOf(MediaType.MOVIE, MediaType.TV)
		/** TMDB TV genres: Talk, News, Reality. */
		val NotWorkGenres = setOf(10767, 10763, 10764)
		val SelfRoles = listOf("self", "himself", "herself", "themselves")
	}
}
