package org.example.movique.viewmodel

import org.example.movique.data.repository.isAnime
import org.example.movique.data.repository.AnimeMode
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import org.example.movique.data.local.SavedMedia
import org.example.movique.data.repository.UserLibraryRepository
import kotlinx.coroutines.Job
import org.example.movique.recommendation.MetadataStore
import org.example.movique.data.local.MediaKey
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.delay
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import org.example.movique.data.local.MediaMetadataDao
import org.example.movique.data.repository.DiscoverKind
import org.example.movique.data.repository.Mood
import org.example.movique.data.repository.RuntimeBand
import org.example.movique.data.repository.fits
import org.example.movique.data.repository.matches
import org.example.movique.data.repository.StreamingServices
import org.example.movique.recommendation.Genres
import org.example.movique.util.Result

/** The tabs of the Library screen, in order. */
enum class LibraryTab { FAVORITES, WATCHED, WATCHLIST }

/**
 * Which Library tab to show next time the screen is opened from somewhere else (the drawer's
 * Watched / Watchlist items). One per app, so it survives the navigation in between.
 */
class LibraryTabRequest {
	private val _tab = MutableStateFlow<LibraryTab?>(null)
	val tab: StateFlow<LibraryTab?> = _tab.asStateFlow()

	fun request(tab: LibraryTab) {
		_tab.value = tab
	}

	fun consumed() {
		_tab.value = null
	}
}

/** How a Library tab is ordered. */
enum class LibrarySort(val label: String) {
	RECENT("Recently changed"), TITLE("Title A–Z"), NEWEST("Newest first"), OLDEST("Oldest first"),
	RATING("TMDB rating"), MY_RATING("My rating")
}

/** The Library's filters, shared by its three tabs. Genres are canonical ids, all of which must match. */
data class LibraryFilter(
	val kind: DiscoverKind = DiscoverKind.ALL,
	val sort: LibrarySort = LibrarySort.RECENT,
	val genres: Set<Int> = emptySet(),
	/** First year of a decade (1990), or null for any. */
	val decade: Int? = null,
	val anime: AnimeMode = AnimeMode.ANY,
	val mood: Mood? = null,
	/** TMDB rating floor (6 for "6+"). */
	val minRating: Int? = null,
	val runtime: RuntimeBand? = null,
	/** Original language (ISO 639-1). */
	val language: String? = null,
	val onMyServices: Boolean = false,
	/** Hides watched titles on Favorites and Watchlist (the Watched tab ignores it). */
	val hideWatched: Boolean = false
) {
	val isDefault: Boolean get() = this == LibraryFilter()
	/** Filters that hide titles (the sort aside), for the button's badge. */
	val count: Int get() = listOf(
		kind != DiscoverKind.ALL, genres.isNotEmpty(), decade != null, anime != AnimeMode.ANY, mood != null,
		minRating != null, runtime != null, language != null, onMyServices, hideWatched
	).count { it }
}

/** What the library's titles have, with how many: for the filter sheet's chips. */
data class LibraryFacets(
	val genres: List<Pair<Int, Int>> = emptyList(),
	val decades: List<Pair<Int, Int>> = emptyList(),
	val anime: Int = 0,
	/** Moods at least one title fits, in the moods' own order. */
	val moods: List<Pair<Mood, Int>> = emptyList(),
	/** Titles rated at least 6, 7 and 8. */
	val ratings: Map<Int, Int> = emptyMap(),
	val runtimes: Map<RuntimeBand, Int> = emptyMap(),
	/** Original languages, most common first. */
	val languages: List<Pair<String, Int>> = emptyList()
)

/** What the filters need to know about one library title, from the engine's metadata. */
internal data class TitleFacts(
	val genres: List<Int>,
	val keywords: List<Int> = emptyList(),
	val runtime: Int? = null,
	val language: String? = null,
	val anime: Boolean = false,
	/** TMDB rating as last fetched (refreshed with the metadata), newer than the saved one. */
	val rating: Double? = null
)

internal typealias TitleKey = Pair<String, Int>

internal val SavedMedia.key: TitleKey get() = mediaType to id

/** The rating the filters go by: the metadata's (kept fresh), else the one saved with the title. */
private fun SavedMedia.rating(facts: TitleFacts?): Double? = facts?.rating ?: voteAverage

private fun SavedMedia.year(): Int? = releaseDate?.take(4)?.toIntOrNull()

internal fun SavedMedia.fitsMood(mood: Mood, facts: TitleFacts?): Boolean =
	facts != null && mood.matches(mediaType, facts.genres, facts.keywords, facts.runtime, facts.language, rating(facts))

/** Whether this filter needs a title's metadata (genres, length...) to decide. */
internal val LibraryFilter.needsFacts: Boolean
	get() = genres.isNotEmpty() || anime != AnimeMode.ANY || mood != null || runtime != null || language != null

/**
 * [items] as [filter] keeps and orders them. [mine]: per title, whether it streams on the user's
 * services (absent = not known yet). [applyHideWatched]: false on the Watched tab.
 */
internal fun filterLibrary(
	items: List<SavedMedia>,
	filter: LibraryFilter,
	facts: Map<TitleKey, TitleFacts>,
	mine: Map<TitleKey, Boolean>,
	applyHideWatched: Boolean
): List<SavedMedia> {
	val kept = items.filter { item ->
		val fact = facts[item.key]
		(filter.kind == DiscoverKind.ALL || item.mediaType in filter.kind.types) &&
			(filter.genres.isEmpty() || fact?.genres?.containsAll(filter.genres) == true) &&
			(filter.decade == null || item.year()?.let { it / 10 * 10 == filter.decade } == true) &&
			when (filter.anime) {
				AnimeMode.ANY -> true
				AnimeMode.ONLY -> fact?.anime == true
				AnimeMode.HIDE -> fact?.anime != true
			} &&
			(filter.mood == null || item.fitsMood(filter.mood, fact)) &&
			(filter.minRating == null || (item.rating(fact) ?: 0.0) >= filter.minRating) &&
			(filter.runtime == null || fact?.runtime?.let { filter.runtime.fits(it, item.mediaType) } == true) &&
			(filter.language == null || fact?.language == filter.language) &&
			(!filter.onMyServices || mine[item.key] == true) &&
			(!applyHideWatched || !filter.hideWatched || !item.isWatched)
	}
	return when (filter.sort) {
		LibrarySort.RECENT -> kept
		LibrarySort.TITLE -> kept.sortedBy { it.title.lowercase() }
		LibrarySort.NEWEST -> kept.sortedByDescending { it.releaseDate.orEmpty() }
		LibrarySort.OLDEST -> kept.sortedBy { it.releaseDate?.takeIf { d -> d.isNotBlank() } ?: "9999" }
		LibrarySort.RATING -> kept.sortedByDescending { it.rating(facts[it.key]) ?: 0.0 }
		LibrarySort.MY_RATING -> kept.sortedByDescending { it.userRating ?: 0f }
	}
}

/** What [items] (one tab) have, with counts, for the sheet's chips. */
internal fun libraryFacets(items: List<SavedMedia>, facts: Map<TitleKey, TitleFacts>): LibraryFacets {
	fun of(item: SavedMedia) = facts[item.key]
	return LibraryFacets(
		genres = items.flatMap { of(it)?.genres.orEmpty() }
			.filter { it in Genres.names }
			.groupingBy { it }.eachCount().toList().sortedByDescending { it.second },
		decades = items.mapNotNull { it.year()?.let { y -> y / 10 * 10 } }
			.groupingBy { it }.eachCount().toList().sortedByDescending { it.first },
		anime = items.count { of(it)?.anime == true },
		moods = Mood.entries.map { mood -> mood to items.count { it.fitsMood(mood, of(it)) } }.filter { it.second > 0 },
		ratings = listOf(6, 7, 8).associateWith { floor -> items.count { (it.rating(of(it)) ?: 0.0) >= floor } },
		runtimes = RuntimeBand.entries.associateWith { band -> items.count { item -> of(item)?.runtime?.let { band.fits(it, item.mediaType) } == true } },
		languages = items.mapNotNull { of(it)?.language }
			.groupingBy { it }.eachCount().toList().sortedByDescending { it.second }
	)
}

/**
 * Saved titles for the Library screen, live from Room (null while loading), each tab filtered and
 * sorted by [filter]. Genres, length and language come from the metadata the recommendation engine
 * keeps for library titles (fetched here too when a filter needs it and some is missing); "On my
 * services" asks TMDB where each title streams (cached for days).
 */
class LibraryViewModel(
	private val userLibrary: UserLibraryRepository,
	val tabRequest: LibraryTabRequest,
	metadataDao: MediaMetadataDao,
	private val metadataStore: MetadataStore,
	val services: StreamingServices
) : ViewModel() {
	private val _filter = MutableStateFlow(LibraryFilter())
	val filter: StateFlow<LibraryFilter> = _filter.asStateFlow()

	fun setFilter(filter: LibraryFilter) {
		_filter.value = filter
		if (filter.onMyServices) checkAvailability()
		if (filter.needsFacts) fetchMissingFacts()
	}

	private val all = userLibrary.observeAll().stateIn(viewModelScope, SharingStarted.Eagerly, null)

	/** Per title: genres, keywords, length, language; live, so titles fetched later join in. */
	private val facts: StateFlow<Map<TitleKey, TitleFacts>> = metadataDao.observeAll()
		.map { rows ->
			rows.associate {
				val genres = Genres.canonical(it.genres)
				(it.mediaType to it.id) to TitleFacts(genres, it.keywords, it.runtimeMinutes, it.originalLanguage, isAnime(genres, it.originalLanguage), it.voteAverage)
			}
		}
		.stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

	/** Per title: does it stream on one of the user's services? Absent until checked (or if the check failed). */
	private val onMine = MutableStateFlow<Map<TitleKey, Boolean>>(emptyMap())
	private val checkingServices = MutableStateFlow(false)
	private val fetchingFacts = MutableStateFlow(false)
	/** Still finding things out (where titles stream, or their genres and length): results may grow. */
	val checking: StateFlow<Boolean> = combine(checkingServices, fetchingFacts) { a, b -> a || b }
		.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

	init {
		viewModelScope.launch {
			all.collect { items ->
				if (items == null) return@collect
				if (_filter.value.onMyServices) checkAvailability()
				if (_filter.value.needsFacts) fetchMissingFacts()
			}
		}
		// A different set of services changes the answer.
		viewModelScope.launch {
			services.selected.collect {
				onMine.value = emptyMap()
				if (_filter.value.onMyServices) checkAvailability()
			}
		}
	}

	private var factsJob: Job? = null

	/** Titles added a moment ago may have no metadata yet: fetch it rather than leave them out. */
	private fun fetchMissingFacts() {
		if (factsJob?.isActive == true) return
		val missing = all.value.orEmpty().filter { it.isActive && it.key !in facts.value }.map { MediaKey(it.id, it.mediaType) }
		if (missing.isEmpty()) return
		factsJob = viewModelScope.launch {
			fetchingFacts.value = true
			metadataStore.backfill(missing)
			fetchingFacts.value = false
		}
	}

	private var availabilityJob: Job? = null

	private fun checkAvailability(attempt: Int = 0) {
		if (availabilityJob?.isActive == true) return
		val todo = all.value.orEmpty().map { it.key }.filter { it !in onMine.value }
		if (todo.isEmpty()) return
		availabilityJob = viewModelScope.launch {
			checkingServices.value = true
			var failed = 0
			// A few at a time: a big library shouldn't fire a hundred requests at once.
			todo.chunked(6).forEach { chunk ->
				val answers = chunk.map { key ->
					async { key to services.availability(key.first, key.second) }
				}.awaitAll()
				// Only real answers are kept: a failed lookup stays unknown, to be asked again.
				onMine.value = onMine.value + answers.mapNotNull { (key, r) -> (r as? Result.Success)?.let { key to it.data.onMine.isNotEmpty() } }
				failed += answers.count { it.second !is Result.Success }
			}
			if (failed > 0 && attempt < MaxAvailabilityRetries) {
				delay(AvailabilityRetryDelayMs * (attempt + 1))
				checkingServices.value = false
				availabilityJob = null
				checkAvailability(attempt + 1)
			} else {
				checkingServices.value = false
			}
		}
	}

	private fun Flow<List<SavedMedia>>.filtered(applyHideWatched: Boolean = true): StateFlow<List<SavedMedia>?> =
		combine(this, _filter, facts, onMine) { items, filter, facts, mine -> filterLibrary(items, filter, facts, mine, applyHideWatched) }
			.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

	val favorites: StateFlow<List<SavedMedia>?> = userLibrary.observeFavorites().filtered()
	val watched: StateFlow<List<SavedMedia>?> = userLibrary.observeWatched().filtered(applyHideWatched = false)
	val watchlist: StateFlow<List<SavedMedia>?> = userLibrary.observeWatchlist().filtered()

	/** Unfiltered size of each tab, for "12 of 40". */
	val totals: StateFlow<Map<LibraryTab, Int>> = combine(
		userLibrary.observeFavorites(), userLibrary.observeWatched(), userLibrary.observeWatchlist()
	) { f, w, l -> mapOf(LibraryTab.FAVORITES to f.size, LibraryTab.WATCHED to w.size, LibraryTab.WATCHLIST to l.size) }
		.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

	/** Chip counts per tab: the sheet shows the counts of the tab it was opened on. */
	val facets: StateFlow<Map<LibraryTab, LibraryFacets>> = combine(
		userLibrary.observeFavorites(), userLibrary.observeWatched(), userLibrary.observeWatchlist(), facts
	) { f, w, l, facts ->
		mapOf(
			LibraryTab.FAVORITES to libraryFacets(f, facts),
			LibraryTab.WATCHED to libraryFacets(w, facts),
			LibraryTab.WATCHLIST to libraryFacets(l, facts)
		)
	}.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

	private companion object {
		const val MaxAvailabilityRetries = 2
		const val AvailabilityRetryDelayMs = 4_000L
	}
}
