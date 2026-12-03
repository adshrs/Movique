package org.example.movique.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import org.example.movique.data.local.SavedMedia
import org.example.movique.data.repository.UserLibraryRepository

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

/** Saved titles for the Library screen, newest change first, live from Room (null while loading). */
class LibraryViewModel(
	userLibrary: UserLibraryRepository,
	val tabRequest: LibraryTabRequest
) : ViewModel() {
	val favorites: StateFlow<List<SavedMedia>?> = userLibrary.observeFavorites().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
	val watched: StateFlow<List<SavedMedia>?> = userLibrary.observeWatched().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
	val watchlist: StateFlow<List<SavedMedia>?> = userLibrary.observeWatchlist().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}
