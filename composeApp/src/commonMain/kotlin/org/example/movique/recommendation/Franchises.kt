package org.example.movique.recommendation

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlinx.serialization.json.Json
import org.example.movique.data.local.CachedResponse
import org.example.movique.data.local.MediaKey
import org.example.movique.data.local.MediaType
import org.example.movique.data.local.ResponseCacheDao
import org.example.movique.data.local.SavedMedia
import org.example.movique.data.models.collection.CollectionResponseModel
import org.example.movique.data.repository.NotInterestedRepository
import org.example.movique.data.repository.UserLibraryRepository
import org.example.movique.networking.TmdbClient
import org.example.movique.util.NetworkError
import org.example.movique.util.Result
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days

/** A franchise (TMDB collection): its films in release order. */
data class Franchise(
	val id: Int,
	val name: String,
	val overview: String?,
	val posterPath: String?,
	val backdropPath: String?,
	val films: List<FranchiseFilm>
)

data class FranchiseFilm(
	val id: Int,
	val title: String,
	val posterPath: String?,
	val backdropPath: String?,
	val overview: String?,
	/** Null when TMDB has no date yet (announced). */
	val releaseDate: LocalDate?,
	val voteAverage: Double?
) {
	fun isOut(today: LocalDate) = releaseDate != null && releaseDate <= today
}

/** Where the user is in a franchise: which films are watched and what's next. */
data class FranchiseProgress(val franchise: Franchise, val watchedIds: Set<Int>, val today: LocalDate) {
	val released: List<FranchiseFilm> = franchise.films.filter { it.isOut(today) }
	val upcoming: List<FranchiseFilm> = franchise.films.filter { !it.isOut(today) }
	val watchedCount: Int = released.count { it.id in watchedIds }
	val total: Int get() = released.size
	val started: Boolean get() = watchedCount > 0
	val complete: Boolean get() = total > 0 && watchedCount >= total
	/** The first released film not yet watched, in release order. */
	val upNext: FranchiseFilm? = released.firstOrNull { it.id !in watchedIds }
	val fraction: Float get() = if (total == 0) 0f else watchedCount.toFloat() / total
}

/**
 * A franchise card on the explore shelf: a hand-picked one (shown without a request) or one
 * found while exploring.
 */
data class CuratedFranchise(val id: Int, val name: String, val posterPath: String?)

/** A franchise found by search. */
data class FranchiseHit(val id: Int, val name: String, val posterPath: String?, val backdropPath: String?)

/**
 * Franchises: the ones the user has started (movies in their library that belong to a TMDB
 * collection), any franchise by search, and a hand-picked shelf. Collections are cached for a few
 * days (they only change when a new film is announced), so reopening the screen costs nothing.
 */
class Franchises(
	private val client: TmdbClient,
	private val cache: ResponseCacheDao,
	private val library: UserLibraryRepository,
	private val metadata: MetadataStore,
	private val notInterested: NotInterestedRepository,
	private val now: () -> Long = { Clock.System.now().toEpochMilliseconds() }
) {
	private val json = Json { ignoreUnknownKeys = true }
	private val permits = Semaphore(MaxConcurrent)

	fun today(): LocalDate = Clock.System.todayIn(TimeZone.currentSystemDefault())

	/** One franchise, from the cache while fresh; null when TMDB can't answer and nothing is cached. */
	suspend fun get(id: Int, force: Boolean = false): Franchise? {
		val key = "$Prefix$id"
		val stored = cache.get(key)
		val storedModel = stored?.let { runCatching { json.decodeFromString(CollectionResponseModel.serializer(), it.body) }.getOrNull() }
		if (!force && storedModel != null && now() - stored.fetchedAt <= Fresh.inWholeMilliseconds) return storedModel.toFranchise()
		return when (val r = permits.withPermit { client.getCollection(id) }) {
			is Result.Success -> {
				cache.upsert(CachedResponse(key, json.encodeToString(CollectionResponseModel.serializer(), r.data), now()))
				r.data.toFranchise()
			}
			else -> storedModel?.toFranchise()
		}
	}

	data class Mine(val franchises: List<Franchise>, val incomplete: Boolean)

	/**
	 * Franchises with at least one movie in the library. Library movies the engine hasn't looked
	 * up yet are looked up first (once; the answer is kept).
	 */
	suspend fun mine(force: Boolean = false): Mine = withContext(Dispatchers.Default) {
		val saved = library.observeAll().first().filter { it.isActive && it.mediaType == MediaType.MOVIE }
		val known = metadata.getAll().associateBy { MediaKey(it.id, it.mediaType) }
		val missing = saved.map { MediaKey(it.id, it.mediaType) }.filter { it !in known }
		val lookedUp = if (missing.isEmpty()) known else {
			metadata.backfill(missing)
			metadata.getAll().associateBy { MediaKey(it.id, it.mediaType) }
		}
		val ids = saved.mapNotNull { lookedUp[MediaKey(it.id, it.mediaType)]?.collectionId }.distinct()
		val loaded = coroutineScope { ids.map { async { get(it, force) } }.awaitAll() }
		Mine(loaded.filterNotNull(), incomplete = loaded.any { it == null })
	}

	/**
	 * Franchises whose name matches [query]. Left out: ones without a poster (almost always obscure
	 * or mislabelled), and ones with no films once adult films are dropped. TMDB rarely flags a
	 * collection itself as adult, but it does flag its films. Each hit's films are loaded (cached,
	 * in parallel) to check; one that can't be loaded (offline) is kept.
	 */
	suspend fun search(query: String): Result<List<FranchiseHit>, NetworkError> =
		when (val r = client.searchCollections(query.trim())) {
			is Result.Success -> {
				val hits = r.data.results.filter { it.adult != true && it.name != null && it.posterPath != null }
				val keep = coroutineScope { hits.map { async { get(it.id)?.films?.isNotEmpty() ?: true } }.awaitAll() }
				Result.Success(
					hits.filterIndexed { i, _ -> keep[i] }
						.map { FranchiseHit(it.id, displayName(it.name!!), it.posterPath, it.backdropPath) }
				)
			}
			is Result.Error -> Result.Error(r.error)
			else -> Result.Error(NetworkError.UNKNOWN)
		}

	/** One step of exploring: the franchises found, and the next page to read (null: no more). */
	data class Explored(val found: List<Franchise>, val nextPage: Int?)

	/**
	 * Explores franchises beyond the curated shelf. TMDB can't list collections, so this walks
	 * the most-voted movies (in [genre], if given) a page at a time and collects the franchises
	 * they belong to: the big, well-known ones come first. Franchises in [skip] (already shown)
	 * and those with fewer than two films out (a film plus an announced sequel) are left out. A movie's franchise is kept on the device, so
	 * exploring again is nearly free. Errors when the movie page itself can't be read.
	 */
	suspend fun explore(genre: Int?, page: Int, skip: Set<Int>): Result<Explored, NetworkError> = withContext(Dispatchers.Default) {
		val params = buildMap {
			put("sort_by", "vote_count.desc")
			put("include_adult", "false")
			if (genre != null) put("with_genres", "$genre")
		}
		val movies = when (val r = permits.withPermit { client.getList("discover/movie", page, params) }) {
			is Result.Success -> r.data
			is Result.Error -> return@withContext Result.Error(r.error)
			else -> return@withContext Result.Error(NetworkError.UNKNOWN)
		}
		val today = today()
		val refs = coroutineScope { movies.results.map { async { collectionOf(it.id) } }.awaitAll() }
		val ids = refs.filterNotNull().distinct().filter { it !in skip }
		val found = coroutineScope { ids.map { async { get(it) } }.awaitAll() }
			.filterNotNull()
			.filter { f -> f.films.count { it.isOut(today) } >= 2 }
		val last = minOf(movies.totalPages, MaxExplorePage)
		Result.Success(Explored(found, nextPage = (page + 1).takeIf { it <= last }))
	}

	/** The id of the franchise [movieId] belongs to, or null (none, or TMDB can't answer). Kept for a month. */
	private suspend fun collectionOf(movieId: Int): Int? {
		val key = "$MoviePrefix$movieId"
		val stored = cache.get(key)
		if (stored != null && now() - stored.fetchedAt <= MovieFresh.inWholeMilliseconds) return stored.body.toIntOrNull()
		return when (val r = permits.withPermit { client.getMovieCollection(movieId) }) {
			is Result.Success -> {
				val id = r.data.collection?.id?.takeIf { it > 0 }
				cache.upsert(CachedResponse(key, id?.toString() ?: "none", now()))
				id
			}
			else -> stored?.body?.toIntOrNull()
		}
	}

	/**
	 * "Continue the franchise" for Home: the next film of every franchise the user has started
	 * and not finished, most recently active first. Hidden titles and franchises are skipped.
	 */
	suspend fun upNext(): List<FranchiseFilm> {
		val saved = library.observeAll().first()
		val watched = saved.filter { it.isWatched && it.mediaType == MediaType.MOVIE }.mapTo(HashSet()) { it.id }
		val hidden = notInterested.keys()
		val lastActive = saved.filter { it.mediaType == MediaType.MOVIE }.associate { it.id to it.updatedAt }
		val today = today()
		return mine().franchises
			.map { FranchiseProgress(it, watched, today) }
			.filter { it.started && !it.complete }
			.sortedByDescending { p -> p.franchise.films.maxOf { lastActive[it.id] ?: 0L } }
			.mapNotNull { p -> p.released.firstOrNull { it.id !in watched && MediaKey(it.id, MediaType.MOVIE) !in hidden } }
	}

	private fun CollectionResponseModel.toFranchise() = Franchise(
		id = id,
		name = displayName(name.orEmpty()),
		overview = overview?.takeIf { it.isNotBlank() },
		posterPath = posterPath,
		backdropPath = backdropPath,
		films = parts.filter { it.adult != true && !it.title.isNullOrBlank() }
			.map {
				FranchiseFilm(
					id = it.id, title = it.title!!, posterPath = it.posterPath, backdropPath = it.backdropPath,
					overview = it.overview, voteAverage = it.voteAverage,
					releaseDate = it.releaseDate?.takeIf { d -> d.isNotBlank() }?.let { d -> runCatching { LocalDate.parse(d) }.getOrNull() }
				)
			}
			// Release order; films without a date yet go last.
			.sortedWith(compareBy(nullsLast()) { it.releaseDate })
	)

	companion object {
		private const val Prefix = "collection:"
		private const val MoviePrefix = "movie-collection:"
		private val MovieFresh = 30.days
		/** TMDB's discover stops at page 500. */
		private const val MaxExplorePage = 500
		private const val MaxConcurrent = 6
		private val Fresh = 3.days

		/** "Harry Potter Collection" → "Harry Potter". */
		fun displayName(name: String) = name.removeSuffix(" Collection").trim()

		/** Big franchises to browse, picked by hand (ids checked against TMDB). */
		val Curated = listOf(
			CuratedFranchise(86311, "The Avengers", "/yFSIUVTCvgYrpalUktulvk3Gi5Y.jpg"),
			CuratedFranchise(10, "Star Wars", "/aSrMJYmQX8kpF26LijkCsYhBMvm.jpg"),
			CuratedFranchise(1241, "Harry Potter", "/eVPs2Y0LyvTLZn6AP5Z6O2rtiGB.jpg"),
			CuratedFranchise(119, "The Lord of the Rings", "/oENY593nKRVL2PnxXsMtlh8izb4.jpg"),
			CuratedFranchise(121938, "The Hobbit", "/hQghXOjSS2xfzx9XnMyZqt8brCF.jpg"),
			CuratedFranchise(645, "James Bond", "/ofwSiqOFShhunAIYYdSMHMJQSx2.jpg"),
			CuratedFranchise(87359, "Mission: Impossible", "/geEjCGfdmRAA1skBPwojcdvnZ8A.jpg"),
			CuratedFranchise(9485, "The Fast and the Furious", "/zOCnMPoUxgJK1RFPfN4PcnT16gr.jpg"),
			CuratedFranchise(328, "Jurassic Park", "/2EmqHqoAbAIIls50CT4wHSMtV2Q.jpg"),
			CuratedFranchise(263, "The Dark Knight", "/l4T8JVwircGZlZuSl29U3TS9mpl.jpg"),
			CuratedFranchise(2344, "The Matrix", "/bV9qTVHTVf0gkW0j7p7M0ILD4pG.jpg"),
			CuratedFranchise(84, "Indiana Jones", "/lpxDrACKJhbbGOlwVMNz5YCj6SI.jpg"),
			CuratedFranchise(264, "Back to the Future", "/5Xsu2o5IsZRuuxCEVZ9nVve21FP.jpg"),
			CuratedFranchise(8091, "Alien", "/gWFHIY77cRVoBRGERwMHqpD27gc.jpg"),
			CuratedFranchise(528, "The Terminator", "/kpZxdNsAV7qTdTLwKM5NLqa7GEo.jpg"),
			CuratedFranchise(404609, "John Wick", "/sm7rZZivZm2NhJDucFf3gpfFdVt.jpg"),
			CuratedFranchise(230, "The Godfather", "/kKjIYmvpBUIxcYJ0LL9YZwv4nrZ.jpg"),
			CuratedFranchise(87096, "Avatar", "/3C5brXxnBxfkeKWwA1Fh4xvy4wr.jpg"),
			CuratedFranchise(726871, "Dune", "/lxIGYkpvYjLtYtZH684AQft0FhD.jpg"),
			CuratedFranchise(295, "Pirates of the Caribbean", "/zRBaZxS5YauLvRYjAdL4AUCwlht.jpg"),
			CuratedFranchise(131635, "The Hunger Games", "/cEBNDEMGqvSvU0knEv9Wl3dk5kv.jpg"),
			CuratedFranchise(10194, "Toy Story", "/rki5qLuwb0xnnE9seehxO9TlLhW.jpg"),
			CuratedFranchise(2150, "Shrek", "/g1Kcbi5zSelArzR5UYkxKvG6K2a.jpg"),
			CuratedFranchise(86066, "Despicable Me", "/xIXhIlZDRmSSfNbpN7kBCm5hg39.jpg"),
			CuratedFranchise(77816, "Kung Fu Panda", "/xoYc0RYKSc3xC4S9OpPZxKocKtj.jpg"),
			CuratedFranchise(89137, "How to Train Your Dragon", "/jkC6nE9Wzqxt77oSxlYtgIAOzhu.jpg"),
			CuratedFranchise(8354, "Ice Age", "/stQoHvo0q6ZcEkji2Z1wlAxKnDq.jpg"),
			CuratedFranchise(9888, "Home Alone", "/zYPsleQJo1n1rBPlecJBRb3iwSO.jpg"),
			CuratedFranchise(131292, "Iron Man", "/fbeJ7f0aD4A112Bc1tnpzyn82xO.jpg"),
			CuratedFranchise(284433, "Guardians of the Galaxy", "/kFWLxUwcSpiLzszZbxUIZT9g6WR.jpg"),
			CuratedFranchise(531241, "Spider-Man (MCU)", "/nogV4th2P5QWYvQIMiWHj4CFLU9.jpg"),
			CuratedFranchise(556, "Spider-Man", "/bp5PqLa06QA1LsELA1SsKZ008H7.jpg"),
			CuratedFranchise(448150, "Deadpool", "/30c5jO7YEXuF8KiWXLg9m28GWDA.jpg"),
			CuratedFranchise(748, "X-Men", "/31rqs6ZxFdi5nWZZaFPIr17q8jt.jpg"),
			CuratedFranchise(31562, "Bourne", "/r74T5OOHEtpxpIHmRY3zI6wh5eW.jpg"),
			CuratedFranchise(8945, "Mad Max", "/tRxkZboyyXnFgCthoViWBwISZ0r.jpg"),
			CuratedFranchise(173710, "Planet of the Apes (Reboot)", "/afGkMC4HF0YtXYNkyfCgTDLFe6m.jpg"),
			CuratedFranchise(1570, "Die Hard", "/xhnb5lVfwE7NHycdPNdIxHx7kZi.jpg"),
			CuratedFranchise(86055, "Men in Black", "/rWcgZaoJ0nxTFRn0H6w9bdtoDUI.jpg"),
			CuratedFranchise(8650, "Transformers", "/nnFgBA6nR0pHorxdFaDvdY4nVHL.jpg"),
			CuratedFranchise(304, "Ocean's", "/oHUHccvraYF8lYp6BxRoujRtH8Q.jpg"),
			CuratedFranchise(1575, "Rocky", "/fKe9y1AJHEzoiHwSrjfwyinuCE8.jpg"),
			CuratedFranchise(313086, "The Conjuring", "/z5VKhNSQKQyxm0co68HAkCqHnmX.jpg"),
			CuratedFranchise(2602, "Scream", "/p3EjClFy20jjT0u06dzBs4lvvhi.jpg"),
			CuratedFranchise(33514, "Twilight", "/3PlBwwizkPDZITeIPUlXQCejeQD.jpg"),
		)
	}
}

/** The franchises the user has any library movie in, with progress. */
fun List<Franchise>.withProgress(saved: List<SavedMedia>, today: LocalDate): List<FranchiseProgress> {
	val watched = saved.filter { it.isWatched && it.mediaType == MediaType.MOVIE }.mapTo(HashSet()) { it.id }
	return map { FranchiseProgress(it, watched, today) }
}
