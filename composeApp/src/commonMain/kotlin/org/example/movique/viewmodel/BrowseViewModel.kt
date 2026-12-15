package org.example.movique.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.example.movique.data.local.MediaSummary
import org.example.movique.data.repository.BrowseRequest
import org.example.movique.data.repository.AnimeMode
import org.example.movique.data.repository.DiscoverFilters
import org.example.movique.data.repository.DiscoverKind
import org.example.movique.data.repository.DiscoverLanguages
import org.example.movique.data.repository.DiscoverRepository
import org.example.movique.data.repository.DiscoverSort
import org.example.movique.data.repository.FeedPage
import org.example.movique.data.repository.FollowingRepository
import org.example.movique.data.repository.RuntimeBand
import org.example.movique.data.repository.StreamingServices
import org.example.movique.util.NetworkError
import org.example.movique.util.Result
import org.example.movique.util.lastingAtLeast
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/** One row of the Search tab's landing page: a ready-made Discover search with "View more". */
data class BrowseRow(val id: String, val title: String, val filters: DiscoverFilters)

/**
 * The Search tab with nothing typed: a landing page (moods and ready-made rows) until filters are
 * set, then a paged grid of what matches. The filters survive leaving the tab.
 */
class BrowseViewModel(
	private val discover: DiscoverRepository,
	val services: StreamingServices,
	following: FollowingRepository,
	val browseRequest: BrowseRequest
) : ViewModel() {
	private val _filters = MutableStateFlow(DiscoverFilters())
	val filters: StateFlow<DiscoverFilters> = _filters.asStateFlow()

	/** How many people the user follows; the "From people you follow" filter needs at least one. */
	val followingCount: StateFlow<Int> = following.observeAll().map { it.size }
		.stateIn(viewModelScope, SharingStarted.Eagerly, 0)

	// ---- Results for the current filters ----

	/** null while the first page loads; an Error if it failed. */
	private val _items = MutableStateFlow<Result<List<MediaSummary>, NetworkError>?>(null)
	val items: StateFlow<Result<List<MediaSummary>, NetworkError>?> = _items.asStateFlow()

	private val _total = MutableStateFlow<Int?>(null)
	val total: StateFlow<Int?> = _total.asStateFlow()

	private val _isLoading = MutableStateFlow(false)
	val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

	private val _loadMoreError = MutableStateFlow(false)
	val loadMoreError: StateFlow<Boolean> = _loadMoreError.asStateFlow()

	private val _isRefreshing = MutableStateFlow(false)
	val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

	private var nextPage = 1
	private var totalPages = Int.MAX_VALUE
	private var generation = 0
	private var pageJob: Job? = null

	fun setFilters(filters: DiscoverFilters) {
		if (filters == _filters.value && _items.value != null) return
		_filters.value = filters
		restart()
	}

	fun reset() = setFilters(DiscoverFilters())

	/** The first page failed: ask again. */
	fun retry() = restart()

	private fun restart() {
		generation++
		pageJob?.cancel()
		nextPage = 1
		totalPages = Int.MAX_VALUE
		_items.value = null
		_total.value = null
		_loadMoreError.value = false
		_isLoading.value = false
		if (!_filters.value.isDefault) loadMore()
	}

	/** Thin pages fetched in a row (see [loadMore]). */
	private var thinPages = 0

	fun loadMore() {
		if (_isLoading.value || nextPage > totalPages || _filters.value.isDefault) return
		val gen = generation
		val filters = _filters.value
		_isLoading.value = true
		_loadMoreError.value = false
		pageJob = viewModelScope.launch {
			var added = -1
			val result = discover.page(filters, nextPage)
			if (gen != generation) return@launch
			when (result) {
				is Result.Success -> {
					val old = (_items.value as? Result.Success)?.data.orEmpty()
					val merged = (old + result.data.page.items).distinctBy { it.mediaType to it.id }
					_items.value = Result.Success(merged)
					_total.value = result.data.totalResults
					totalPages = result.data.page.totalPages
					nextPage++
					added = merged.size - old.size
				}
				is Result.Error -> if (nextPage > 1) _loadMoreError.value = true else _items.value = result
				Result.Loading -> Unit
			}
			_isLoading.value = false
			// Titles dropped after loading (anime, watched, a mood's genres) can leave a page nearly
			// empty, and an empty page never scrolls into the next one: fetch on (a few at most).
			if (added in 0 until ThinPage && thinPages++ < MaxThinPages) loadMore() else if (added >= ThinPage) thinPages = 0
		}
	}

	fun refresh() {
		if (_isRefreshing.value) return
		_isRefreshing.value = true
		val gen = ++generation
		val filters = _filters.value
		viewModelScope.launch {
			val result = lastingAtLeast { discover.page(filters, 1) }
			if (gen == generation && result is Result.Success) {
				_items.value = Result.Success(result.data.page.items)
				_total.value = result.data.totalResults
				totalPages = result.data.page.totalPages
				nextPage = 2
				_loadMoreError.value = false
			}
			_isLoading.value = false
			_isRefreshing.value = false
		}
	}

	// ---- The filter sheet's live count ----

	private val _previewCount = MutableStateFlow<Int?>(null)
	/** Matches for the filters being edited in the sheet; null while counting (or offline). */
	val previewCount: StateFlow<Int?> = _previewCount.asStateFlow()
	private var previewJob: Job? = null

	fun preview(draft: DiscoverFilters) {
		previewJob?.cancel()
		_previewCount.value = null
		if (draft.isDefault) return
		previewJob = viewModelScope.launch {
			delay(350) // wait for the user to stop tapping
			(discover.count(draft) as? Result.Success)?.let { _previewCount.value = it.data }
		}
	}

	// ---- Landing page rows ----

	private val _rowStates = MutableStateFlow<Map<String, Result<FeedPage, NetworkError>>>(emptyMap())
	val rowStates: StateFlow<Map<String, Result<FeedPage, NetworkError>>> = _rowStates.asStateFlow()

	/** The landing rows; the personal ones only once they can have something in them. */
	fun rows(hasServices: Boolean, hasFollowing: Boolean): List<BrowseRow> {
		val year = currentYear()
		val decade = year / 10 * 10
		// One language a day, so the world row changes without the user doing anything.
		val world = WorldLanguages[(dayOfEra() % WorldLanguages.size).toInt()]
		return buildList {
			if (hasServices) add(BrowseRow("services", "Streaming On Your Services", DiscoverFilters(onMyServices = true)))
			add(BrowseRow("gems", "Hidden Gems", DiscoverFilters(sort = DiscoverSort.HIDDEN_GEMS)))
			add(BrowseRow("this_year", "Big This Year", DiscoverFilters(fromYear = year, toYear = year)))
			add(BrowseRow("anime", "Anime Everyone's Watching", DiscoverFilters(anime = AnimeMode.ONLY, fromYear = year - 1)))
			if (hasFollowing) add(BrowseRow("following", "From People You Follow", DiscoverFilters(kind = DiscoverKind.MOVIES, byFollowed = true)))
			add(BrowseRow("decade", "Best Of The ${decade}s", DiscoverFilters(sort = DiscoverSort.TOP_RATED, fromYear = decade, toYear = decade + 9)))
			add(BrowseRow("world_${world.first}", "Around The World - ${world.second}", DiscoverFilters(sort = DiscoverSort.TOP_RATED, language = world.first)))
			add(BrowseRow("short", "Short & Sweet", DiscoverFilters(kind = DiscoverKind.MOVIES, runtime = RuntimeBand.SHORT, minRating = 7)))
		}
	}

	fun loadRow(row: BrowseRow, force: Boolean = false) {
		if (!force && _rowStates.value[row.id] is Result.Success) return
		viewModelScope.launch {
			val result = when (val r = discover.page(row.filters, 1)) {
				is Result.Success -> Result.Success(r.data.page)
				is Result.Error -> r
				Result.Loading -> return@launch
			}
			_rowStates.value = _rowStates.value + (row.id to result)
		}
	}

	private companion object {
		val WorldLanguages = DiscoverLanguages.filter { it.first != "en" }.take(12)

		@OptIn(ExperimentalTime::class)
		fun dayOfEra(): Long = Clock.System.now().toEpochMilliseconds() / 86_400_000L

		fun currentYear(): Int = Clock.System.now().toString().take(4).toInt()
	}
}

/** A page adding fewer new titles than this is "thin": the next one is fetched straight away. */
internal const val ThinPage = 10
/** Thin pages fetched in a row before waiting for the user to scroll. */
internal const val MaxThinPages = 4
