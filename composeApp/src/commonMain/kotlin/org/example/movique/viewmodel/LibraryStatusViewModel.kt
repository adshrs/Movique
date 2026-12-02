package org.example.movique.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import org.example.movique.data.local.SavedMedia
import org.example.movique.data.repository.UserLibraryRepository

/** Every saved title, keyed for card lookups, so cards can show their library badges. */
class LibraryStatusViewModel(userLibrary: UserLibraryRepository) : ViewModel() {
	val byKey: StateFlow<Map<String, SavedMedia>> = userLibrary.observeAll()
		.map { list -> list.associateBy { libraryKey(it.id, it.mediaType) } }
		.stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())
}

fun libraryKey(id: Int, mediaType: String): String = "$mediaType-$id"
