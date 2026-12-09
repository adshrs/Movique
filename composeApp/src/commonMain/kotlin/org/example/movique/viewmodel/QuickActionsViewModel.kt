package org.example.movique.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.example.movique.data.local.LibraryChange
import org.example.movique.data.local.MediaSummary
import org.example.movique.data.local.SavedMedia
import org.example.movique.data.repository.UserLibraryRepository
import org.example.movique.data.repository.NotInterestedRepository

/** Library actions for the card quick-actions popup (same rules and messages as the details bar). */
class QuickActionsViewModel(
	private val userLibrary: UserLibraryRepository,
	private val notInterested: NotInterestedRepository
) : ViewModel() {
	private val selected = MutableStateFlow<MediaSummary?>(null)

	@OptIn(ExperimentalCoroutinesApi::class)
	val savedMedia: StateFlow<SavedMedia?> = selected
		.flatMapLatest { media -> media?.let { userLibrary.observeSavedMedia(it.id, it.mediaType) } ?: flowOf(null) }
		.stateIn(viewModelScope, SharingStarted.Eagerly, null)

	/** Whether the selected title is marked Not interested. */
	@OptIn(ExperimentalCoroutinesApi::class)
	val isNotInterested: StateFlow<Boolean> = selected
		.flatMapLatest { media -> media?.let { notInterested.observeIsHidden(it.id, it.mediaType) } ?: flowOf(false) }
		.stateIn(viewModelScope, SharingStarted.Eagerly, false)

	private val _events = Channel<LibraryEvent>(Channel.BUFFERED)
	val events: Flow<LibraryEvent> = _events.receiveAsFlow()

	fun select(media: MediaSummary?) {
		selected.value = media
	}

	fun toggleFavorite(media: MediaSummary) = run(Action.FAVORITE) { userLibrary.toggleFavorite(media) }
	fun toggleWatched(media: MediaSummary) = run(Action.WATCHED) { userLibrary.toggleWatched(media) }
	fun toggleWatchlist(media: MediaSummary) = run(Action.WATCHLIST) { userLibrary.toggleWatchlist(media) }
	fun setRating(media: MediaSummary, rating: Float?) = run(Action.RATING) { userLibrary.setRating(media, rating) }

	/** Marks or unmarks [media] as Not interested, with Undo. */
	fun toggleNotInterested(media: MediaSummary) {
		viewModelScope.launch {
			if (isNotInterested.value) {
				notInterested.restore(media.id, media.mediaType)
				_events.send(LibraryEvent("Back in your recommendations") {
					viewModelScope.launch { notInterested.hide(media) }
				})
			} else {
				notInterested.hide(media)
				_events.send(LibraryEvent("Won't be recommended again") {
					viewModelScope.launch { notInterested.restore(media.id, media.mediaType) }
				})
			}
		}
	}

	private fun run(action: Action, block: suspend () -> LibraryChange) {
		viewModelScope.launch {
			val change = block()
			if (!change.hasChanges) return@launch
			_events.send(LibraryEvent(change.describe(action)) {
				viewModelScope.launch { userLibrary.restore(change) }
			})
		}
	}
}
