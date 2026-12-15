package org.example.movique.viewmodel

import org.example.movique.util.lastingAtLeast
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.example.movique.data.repository.DiscoverFilters
import org.example.movique.data.repository.DiscoverRepository
import org.example.movique.data.repository.FollowingRepository
import org.example.movique.data.repository.StreamingServices
import org.example.movique.data.repository.UserLibraryRepository
import org.example.movique.data.local.MediaSummary
import org.example.movique.data.repository.ListSource
import org.example.movique.data.repository.FeedRepository
import org.example.movique.util.NetworkError
import org.example.movique.util.Result

/**
 * Paged grid of one [ListSource] ("View more"). One instance per source (keyed by the screen).
 * A list TMDB can't filter can be narrowed with [refine]; a Discover list is filtered by changing
 * the source itself (the screen does that), with [preview] counting the matches in its sheet.
 */
class MediaListViewModel(
	private val feedRepository: FeedRepository,
	private val discover: DiscoverRepository,
	userLibrary: UserLibraryRepository,
	following: FollowingRepository,
	val services: StreamingServices
) : ViewModel() {
	private val _isLoading = MutableStateFlow(false)
	val isLoading: StateFlow<Boolean> get() = _isLoading

	// A later page failed: the pages already loaded stay, and the list shows a "Couldn't load more" footer.
	private val _loadMoreError = MutableStateFlow(false)
	val loadMoreError: StateFlow<Boolean> get() = _loadMoreError

	/** All pages loaded so far; null while the first page loads; an Error if the first page failed. */
	private val _items = MutableStateFlow<Result<List<MediaSummary>, NetworkError>?>(null)
	val items: StateFlow<Result<List<MediaSummary>, NetworkError>?> get() = _items

	/** The list's own title, for personal rows ("Because You Liked Dune"); null = the feed's. */
	private val _title = MutableStateFlow<String?>(null)
	val title: StateFlow<String?> get() = _title

	private var nextPage = 1
	/** Thin pages fetched in a row (see [fetch]). */
	private var thinPages = 0

	private var totalPages = Int.MAX_VALUE
	/** The source being paged, so [setRefine] can load on. */
	private var source: ListSource? = null

	// ---- Refine (lists TMDB can't filter) ----

	private val _refine = MutableStateFlow(ListRefine())
	val refine: StateFlow<ListRefine> = _refine.asStateFlow()

	private val watchedKeys: StateFlow<Set<Pair<String, Int>>> = userLibrary.observeWatched()
		.map { list -> list.mapTo(HashSet()) { it.mediaType to it.id } }
		.stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

	/** [items] as the list shows them, narrowed by [refine]. */
	val visible: StateFlow<Result<List<MediaSummary>, NetworkError>?> = combine(_items, _refine, watchedKeys) { items, refine, watched ->
		if (items is Result.Success) Result.Success(refineItems(items.data, refine, watched)) else items
	}.stateIn(viewModelScope, SharingStarted.Eagerly, null)

	/** What the loaded titles offer, for the refine sheet. */
	val refineOptions: StateFlow<RefineOptions> = _items
		.map { refineOptions((it as? Result.Success)?.data.orEmpty()) }
		.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RefineOptions())

	private val _endReached = MutableStateFlow(false)
	/** Every page is in: an empty refined list is final, not still loading. */
	val endReached: StateFlow<Boolean> = _endReached.asStateFlow()

	fun setRefine(refine: ListRefine) {
		_refine.value = refine
		thinPages = 0
		_paused.value = false
		// Too few match among what's loaded: look further.
		val src = source ?: return
		if (shownCount((_items.value as? Result.Success)?.data.orEmpty()) < ThinPage * 2) fetch(src, append = true)
	}

	private val _paused = MutableStateFlow(false)
	/** A few thin pages in a row: the list waits for "Look further" rather than loading on and on. */
	val paused: StateFlow<Boolean> = _paused.asStateFlow()

	/** After a few thin pages the list waits; this looks on (the "Look further" button). */
	fun lookFurther() {
		thinPages = 0
		_paused.value = false
		source?.let { fetch(it, append = true) }
	}

	private fun shownCount(items: List<MediaSummary>): Int = refineItems(items, _refine.value, watchedKeys.value).size

	// ---- The Discover filter sheet (Discover lists) ----

	val followingCount: StateFlow<Int> = following.observeAll().map { it.size }
		.stateIn(viewModelScope, SharingStarted.Eagerly, 0)

	private val _previewCount = MutableStateFlow<Int?>(null)
	/** Matches for the filters being edited; null while counting (or offline). */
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

	private val _isRefreshing = MutableStateFlow(false)
	val isRefreshing: StateFlow<Boolean> get() = _isRefreshing

	/** Bumped by [refresh], so a page request that started before it can't land on the new list. */
	private var generation = 0

	/**
	 * Pull-to-refresh: page 1 again, replacing the list once it arrives (the old one stays on
	 * screen until then). On failure the old list stays; only an empty screen shows the error.
	 */
	fun refresh(source: ListSource) {
		if (_isRefreshing.value) return
		_isRefreshing.value = true
		val gen = ++generation
		viewModelScope.launch {
			val result = lastingAtLeast { feedRepository.refresh(source) }
			if (gen == generation) {
				when (result) {
					is Result.Success -> {
						_items.value = Result.Success(result.data.items.distinctBy { it.mediaType to it.id })
						result.data.screenTitle?.let { _title.value = it }
						totalPages = result.data.totalPages
						nextPage = 2
						_endReached.value = nextPage > totalPages
						_loadMoreError.value = false
					}
					is Result.Error -> if (_items.value !is Result.Success) _items.value = result
					Result.Loading -> Unit
				}
			}
			_isLoading.value = false // a page request cut short by the refresh
			_isRefreshing.value = false
		}
	}

	fun fetch(source: ListSource, append: Boolean) {
		this.source = source
		if (_isLoading.value) return
		if (!append) {
			nextPage = 1
			totalPages = Int.MAX_VALUE
			_items.value = null
			_endReached.value = false
		}
		if (nextPage > totalPages) return
		if (!append) {
			thinPages = 0
			_paused.value = false
		}
		val gen = generation
		viewModelScope.launch {
			var added = -1
			_isLoading.value = true
			_loadMoreError.value = false
			val result = feedRepository.getList(source, nextPage)
			if (gen != generation) return@launch // a refresh replaced the list meanwhile
			when (result) {
				is Result.Success -> {
					val old = (_items.value as? Result.Success)?.data.orEmpty()
					// TMDB pages can overlap while a list re-ranks; keep each title once.
					val merged = (old + result.data.items).distinctBy { it.mediaType to it.id }
					_items.value = Result.Success(merged)
					result.data.screenTitle?.let { _title.value = it }
					totalPages = result.data.totalPages
					nextPage++
					_endReached.value = nextPage > totalPages
					added = shownCount(merged) - shownCount(old)
				}
				is Result.Error -> {
					if (append) _loadMoreError.value = true else _items.value = result
				}
				Result.Loading -> Unit
			}
			_isLoading.value = false
			// A page that adds few visible titles (overlap, or the list's filters) can't be scrolled
			// into the next one: fetch on, a few pages at most.
			when {
				added in 0 until ThinPage && thinPages++ < MaxThinPages -> fetch(source, append = true)
				added in 0 until ThinPage -> _paused.value = true
				added >= ThinPage -> thinPages = 0
			}
		}
	}
}
