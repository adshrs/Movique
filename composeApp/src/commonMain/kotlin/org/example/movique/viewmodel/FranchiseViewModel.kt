package org.example.movique.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.example.movique.data.repository.UserLibraryRepository
import org.example.movique.recommendation.Franchise
import org.example.movique.recommendation.FranchiseProgress
import org.example.movique.recommendation.Franchises
import org.example.movique.recommendation.withProgress

sealed interface FranchiseState {
	data object Loading : FranchiseState
	data object Failed : FranchiseState
	data class Loaded(val progress: FranchiseProgress) : FranchiseState
}

/** One franchise page; watched ticks follow the library live. */
class FranchiseViewModel(
	private val franchises: Franchises,
	library: UserLibraryRepository
) : ViewModel() {
	private val franchise = MutableStateFlow<Franchise?>(null)
	private val failed = MutableStateFlow(false)
	private var loadedId: Int? = null

	val state: StateFlow<FranchiseState> = combine(franchise, failed, library.observeAll()) { f, failed, saved ->
		when {
			f != null -> FranchiseState.Loaded(listOf(f).withProgress(saved, franchises.today()).single())
			failed -> FranchiseState.Failed
			else -> FranchiseState.Loading
		}
	}.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FranchiseState.Loading)

	fun load(id: Int, retry: Boolean = false) {
		if (loadedId == id && !retry) return
		loadedId = id
		failed.value = false
		viewModelScope.launch {
			val f = franchises.get(id)
			if (f == null) failed.value = true else franchise.value = f
		}
	}
}
