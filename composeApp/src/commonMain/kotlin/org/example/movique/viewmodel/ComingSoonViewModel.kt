package org.example.movique.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import org.example.movique.recommendation.ComingSoon
import org.example.movique.recommendation.UpcomingItem
import kotlin.time.Clock

enum class ComingSoonFilter(val label: String) { ALL("All"), LIBRARY("Your library"), FOLLOWING("Following"), FOR_YOU("For you") }

data class ComingSoonState(
	val loading: Boolean = true,
	/** Pull to refresh in progress (the list stays on screen). */
	val refreshing: Boolean = false,
	val items: List<UpcomingItem> = emptyList(),
	/** Some requests failed: the list may be missing things. */
	val incomplete: Boolean = false,
	val filter: ComingSoonFilter = ComingSoonFilter.ALL,
	val today: LocalDate = Clock.System.todayIn(TimeZone.currentSystemDefault())
) {
	val shown: List<UpcomingItem>
		get() = when (filter) {
			ComingSoonFilter.ALL -> items
			ComingSoonFilter.LIBRARY -> items.filter { it.fromLibrary }
			ComingSoonFilter.FOLLOWING -> items.filter { it.fromFollowing }
			ComingSoonFilter.FOR_YOU -> items.filter { !it.fromLibrary && !it.fromFollowing }
		}
}

/** Coming Soon: upcoming releases from the library and picked for the user's taste. */
class ComingSoonViewModel(private val source: ComingSoon) : ViewModel() {
	private val _state = MutableStateFlow(ComingSoonState())
	val state: StateFlow<ComingSoonState> = _state.asStateFlow()

	init { load() }

	/** [refresh]: pulled to refresh, so skip the cache and keep the list showing meanwhile. */
	fun load(refresh: Boolean = false) {
		if (_state.value.refreshing) return
		_state.update { if (refresh) it.copy(refreshing = true) else it.copy(loading = true) }
		viewModelScope.launch {
			val result = source.load(force = refresh)
			_state.update {
				it.copy(
					loading = false, refreshing = false, items = result.items, incomplete = result.incomplete,
					today = Clock.System.todayIn(TimeZone.currentSystemDefault())
				)
			}
		}
	}

	fun setFilter(filter: ComingSoonFilter) = _state.update { it.copy(filter = filter) }
}
