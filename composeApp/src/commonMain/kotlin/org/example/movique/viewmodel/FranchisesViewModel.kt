package org.example.movique.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.ExperimentalCoroutinesApi
import org.example.movique.data.local.MediaType
import org.example.movique.data.repository.UserLibraryRepository
import org.example.movique.recommendation.Franchise
import org.example.movique.recommendation.FranchiseHit
import org.example.movique.recommendation.FranchiseProgress
import org.example.movique.recommendation.Franchises
import org.example.movique.recommendation.withProgress
import org.example.movique.util.Result
import org.example.movique.util.lastingAtLeast

data class FranchisesState(
	val loading: Boolean = true,
	val refreshing: Boolean = false,
	/** Franchises with a library movie: in progress first, then not started, then finished. */
	val mine: List<FranchiseProgress> = emptyList(),
	/** Some franchises couldn't be loaded (offline). */
	val incomplete: Boolean = false
)

sealed interface FranchiseSearch {
	data object Idle : FranchiseSearch
	data object Loading : FranchiseSearch
	data class Results(val hits: List<FranchiseHit>) : FranchiseSearch
	data object Failed : FranchiseSearch
}

class FranchisesViewModel(
	private val franchises: Franchises,
	library: UserLibraryRepository
) : ViewModel() {
	/** Shelf franchises loaded so far (films for their poster stacks), with the user's progress. */
	private val shelf = MutableStateFlow<Map<Int, Franchise>>(emptyMap())
	private val requested = HashSet<Int>()

	val shelfProgress: StateFlow<Map<Int, FranchiseProgress>> = combine(shelf, library.observeAll()) { loaded, saved ->
		val today = franchises.today()
		loaded.values.toList().withProgress(saved, today).associateBy { it.franchise.id }
	}.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

	/** A shelf card came into view: load its films (cached on the device after the first time). */
	fun needShelf(id: Int) {
		if (!requested.add(id)) return
		viewModelScope.launch {
			val f = franchises.get(id)
			if (f == null) requested.remove(id) else shelf.update { it + (id to f) }
		}
	}

	private val loaded = MutableStateFlow<List<Franchise>?>(null)
	private val refreshing = MutableStateFlow(false)
	private val incomplete = MutableStateFlow(false)

	val state: StateFlow<FranchisesState> = combine(loaded, library.observeAll(), refreshing, incomplete) { list, saved, refreshing, incomplete ->
		if (list == null) return@combine FranchisesState(loading = true)
		val today = franchises.today()
		val lastActive = saved.filter { it.mediaType == MediaType.MOVIE }.associate { it.id to it.updatedAt }
		val recency = { p: FranchiseProgress -> p.franchise.films.maxOf { lastActive[it.id] ?: 0L } }
		val mine = list.withProgress(saved, today)
			.sortedWith(compareBy<FranchiseProgress> {
				when {
					it.started && !it.complete -> 0
					!it.started -> 1
					else -> 2
				}
			}.thenByDescending(recency))
		FranchisesState(loading = false, refreshing = refreshing, mine = mine, incomplete = incomplete)
	}.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FranchisesState())

	private val _query = MutableStateFlow("")
	val query: StateFlow<String> = _query.asStateFlow()

	@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
	val search: StateFlow<FranchiseSearch> = _query
		.map { it.trim() }
		.distinctUntilChanged()
		.debounce { if (it.isEmpty()) 0 else 350 }
		.flatMapLatest { q ->
			flow {
				if (q.length < 2) { emit(FranchiseSearch.Idle); return@flow }
				emit(FranchiseSearch.Loading)
				emit(
					when (val r = franchises.search(q)) {
						is Result.Success -> FranchiseSearch.Results(r.data)
						else -> FranchiseSearch.Failed
					}
				)
			}
		}
		.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FranchiseSearch.Idle)

	init { load() }

	fun setQuery(q: String) { _query.value = q }

	fun load(refresh: Boolean = false) {
		if (refresh) refreshing.value = true
		viewModelScope.launch {
			val result = if (refresh) lastingAtLeast { franchises.mine(force = true) } else franchises.mine()
			loaded.value = result.franchises
			incomplete.value = result.incomplete
			refreshing.value = false
		}
	}
}
