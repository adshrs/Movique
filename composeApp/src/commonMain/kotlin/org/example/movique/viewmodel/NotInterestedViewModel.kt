package org.example.movique.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.example.movique.data.local.MediaType
import org.example.movique.data.local.NotInterested
import org.example.movique.data.repository.NotInterestedRepository

enum class NotInterestedFilter(val label: String) {
	ALL("All"), MOVIES("Movies"), TV("TV");

	fun allows(row: NotInterested) = when (this) {
		ALL -> true
		MOVIES -> row.mediaType == MediaType.MOVIE
		TV -> row.mediaType == MediaType.TV
	}
}

data class NotInterestedState(
	val loading: Boolean = true,
	/** Everything hidden, newest first. */
	val all: List<NotInterested> = emptyList(),
	val filter: NotInterestedFilter = NotInterestedFilter.ALL
) {
	val shown: List<NotInterested> get() = all.filter(filter::allows)
	fun count(f: NotInterestedFilter) = all.count(f::allows)
}

/** The Not Interested screen: what's hidden from recommendations, and putting titles back. */
class NotInterestedViewModel(private val repository: NotInterestedRepository) : ViewModel() {
	private val filter = MutableStateFlow(NotInterestedFilter.ALL)

	val state: StateFlow<NotInterestedState> = combine(repository.observeAll(), filter) { rows, f ->
		NotInterestedState(loading = false, all = rows, filter = f)
	}.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NotInterestedState())

	private val _events = Channel<LibraryEvent>(Channel.BUFFERED)
	val events: Flow<LibraryEvent> = _events.receiveAsFlow()

	fun setFilter(value: NotInterestedFilter) {
		filter.value = value
	}

	/** Puts [row] back into recommendations; Undo hides it again with its original date. */
	fun restore(row: NotInterested) {
		viewModelScope.launch {
			repository.restore(row.id, row.mediaType)
			_events.send(LibraryEvent("${row.title} is back in your recommendations") {
				viewModelScope.launch { repository.put(row) }
			})
		}
	}
}
