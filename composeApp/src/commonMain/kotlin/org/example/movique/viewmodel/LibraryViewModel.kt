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
private data class TitleFacts(
	val genres: List<Int>,
	val keywords: List<Int>,
	val runtime: Int?,
	val language: String?,
	val anime: Boolean
)

/**
 * Saved titles for the Library screen, live from Room (null while loading), each tab filtered and
 * sorted by [filter]. Genres come from the metadata the recommendation engine keeps for library
 * titles; "On my services" asks TMDB where each title streams (cached for days).
 */
class LibraryViewModel(
	userLibrary: UserLibraryRepository,
	val tabRequest: LibraryTabRequest,
	private val metadataDao: MediaMetadataDao,
	val services: StreamingServices
) : ViewModel() {
	private val _filter = MutableStateFlow(LibraryFilter())
	val filter: StateFlow<LibraryFilter> = _filter.asStateFlow()

	fun setFilter(filter: LibraryFilter) {
		_filter.value = filter
		if (filter.onMyServices) checkAvailability()
	}

	/** Per title: genres, keywords, length, language; from the engine's metadata. */
	private val facts = MutableStateFlow<Map<Pair<String, Int>, TitleFacts>>(emptyMap())

	/** Per title: does it stream on one of the user's services? Absent until checked. */
	private val onMine = MutableStateFlow<Map<Pair<String, Int>, Boolean>>(emptyMap())
	private val _checking = MutableStateFlow(false)
	/** Still asking TMDB where the library's titles stream. */
	val checking: StateFlow<Boolean> = _checking.asStateFlow()

	private val all = userLibrary.observeAll().stateIn(viewModelScope, SharingStarted.Eagerly, null)

	init {
		// New titles get metadata in the background; re-read it whenever the library changes.
		viewModelScope.launch {
			all.collect { items ->
				if (items == null) return@collect
				val metadata = metadataDao.getAll()
				facts.value = metadata.associate {
					val genres = Genres.canonical(it.genres)
					(it.mediaType to it.id) to TitleFacts(genres, it.keywords, it.runtimeMinutes, it.originalLanguage, isAnime(genres, it.originalLanguage))
				}
				if (_filter.value.onMyServices) checkAvailability()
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

	private var availabilityJob: Job? = null

	private fun checkAvailability() {
		if (availabilityJob?.isActive == true) return
		val todo = all.value.orEmpty().map { it.mediaType to it.id }.filter { it !in onMine.value }
		if (todo.isEmpty()) return
		availabilityJob = viewModelScope.launch {
			_checking.value = true
			// A few at a time: a big library shouldn't fire a hundred requests at once.
			todo.chunked(6).forEach { chunk ->
				val answers = chunk.map { key ->
					async { key to ((services.availability(key.first, key.second) as? Result.Success)?.data?.onMine?.isNotEmpty() ?: false) }
				}.awaitAll()
				onMine.value = onMine.value + answers
			}
			_checking.value = false
		}
	}

	private fun SavedMedia.fitsMood(mood: Mood, facts: TitleFacts?): Boolean =
		facts != null && mood.matches(mediaType, facts.genres, facts.keywords, facts.runtime, facts.language, voteAverage)

	private fun List<SavedMedia>.applying(
		filter: LibraryFilter,
		facts: Map<Pair<String, Int>, TitleFacts>,
		mine: Map<Pair<String, Int>, Boolean>,
		hideWatched: Boolean
	): List<SavedMedia> {
		val kept = filter { item ->
			val key = item.mediaType to item.id
			val fact = facts[key]
			(filter.kind == DiscoverKind.ALL || item.mediaType in filter.kind.types) &&
				(filter.genres.isEmpty() || fact?.genres?.containsAll(filter.genres) == true) &&
				(filter.decade == null || item.year()?.let { it / 10 * 10 == filter.decade } == true) &&
				when (filter.anime) {
					AnimeMode.ANY -> true
					AnimeMode.ONLY -> fact?.anime == true
					AnimeMode.HIDE -> fact?.anime != true
				} &&
				(filter.mood == null || item.fitsMood(filter.mood, fact)) &&
				(filter.minRating == null || (item.voteAverage ?: 0.0) >= filter.minRating) &&
				(filter.runtime == null || fact?.runtime?.let { filter.runtime.fits(it, item.mediaType) } == true) &&
				(filter.language == null || fact?.language == filter.language) &&
				(!filter.onMyServices || mine[key] == true) &&
				(!hideWatched || !filter.hideWatched || !item.isWatched)
		}
		return when (filter.sort) {
			LibrarySort.RECENT -> kept
			LibrarySort.TITLE -> kept.sortedBy { it.title.lowercase() }
			LibrarySort.NEWEST -> kept.sortedByDescending { it.releaseDate.orEmpty() }
			LibrarySort.OLDEST -> kept.sortedBy { it.releaseDate?.takeIf { d -> d.isNotBlank() } ?: "9999" }
			LibrarySort.RATING -> kept.sortedByDescending { it.voteAverage ?: 0.0 }
			LibrarySort.MY_RATING -> kept.sortedByDescending { it.userRating ?: 0f }
		}
	}

	private fun Flow<List<SavedMedia>>.filtered(hideWatched: Boolean = true): StateFlow<List<SavedMedia>?> =
		combine(this, _filter, facts, onMine) { items, filter, facts, mine -> items.applying(filter, facts, mine, hideWatched) }
			.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

	val favorites: StateFlow<List<SavedMedia>?> = userLibrary.observeFavorites().filtered()
	val watched: StateFlow<List<SavedMedia>?> = userLibrary.observeWatched().filtered(hideWatched = false)
	val watchlist: StateFlow<List<SavedMedia>?> = userLibrary.observeWatchlist().filtered()

	/** Unfiltered size of each tab, for "12 of 40". */
	val totals: StateFlow<Map<LibraryTab, Int>> = combine(
		userLibrary.observeFavorites(), userLibrary.observeWatched(), userLibrary.observeWatchlist()
	) { f, w, l -> mapOf(LibraryTab.FAVORITES to f.size, LibraryTab.WATCHED to w.size, LibraryTab.WATCHLIST to l.size) }
		.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

	/** What the whole library has, with counts, for the sheet's chips. */
	val facets: StateFlow<LibraryFacets> = combine(all, facts) { items, facts ->
		val list = items.orEmpty().filter { it.isActive }
		fun of(item: SavedMedia) = facts[item.mediaType to item.id]
		LibraryFacets(
			genres = list.flatMap { of(it)?.genres.orEmpty() }
				.filter { it in Genres.names }
				.groupingBy { it }.eachCount().toList().sortedByDescending { it.second },
			decades = list.mapNotNull { it.year()?.let { y -> y / 10 * 10 } }
				.groupingBy { it }.eachCount().toList().sortedByDescending { it.first },
			anime = list.count { of(it)?.anime == true },
			moods = Mood.entries.map { mood -> mood to list.count { it.fitsMood(mood, of(it)) } }.filter { it.second > 0 },
			ratings = listOf(6, 7, 8).associateWith { floor -> list.count { (it.voteAverage ?: 0.0) >= floor } },
			runtimes = RuntimeBand.entries.associateWith { band -> list.count { item -> of(item)?.runtime?.let { band.fits(it, item.mediaType) } == true } },
			languages = list.mapNotNull { of(it)?.language }
				.groupingBy { it }.eachCount().toList().sortedByDescending { it.second }
		)
	}.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LibraryFacets())

	private fun SavedMedia.year(): Int? = releaseDate?.take(4)?.toIntOrNull()
}
