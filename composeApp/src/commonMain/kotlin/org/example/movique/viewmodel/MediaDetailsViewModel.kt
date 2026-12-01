package org.example.movique.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.example.movique.data.local.MediaSummary
import org.example.movique.data.local.SavedMedia
import org.example.movique.data.models.media.MovieResponseModel
import org.example.movique.data.models.search.MultiSearchResponseModel
import org.example.movique.data.models.media.TvSeriesResponseModel
import org.example.movique.data.models.mediadetails.MovieDetailsResponseModel
import org.example.movique.data.models.mediadetails.TvSeriesDetailsResponseModel
import org.example.movique.data.repository.TmdbRepository
import org.example.movique.data.repository.UserLibraryRepository
import org.example.movique.util.NetworkError
import org.example.movique.util.Result
import org.example.movique.util.map

class MediaDetailsViewModel(
	private val tmdbRepository: TmdbRepository,
	private val userLibrary: UserLibraryRepository
) : ViewModel() {
	private val _isLoading = MutableStateFlow(false)
	val isLoading: StateFlow<Boolean> get() = _isLoading

	private val _getTvSeriesDetails =
		MutableStateFlow<Result<TvSeriesDetailsResponseModel, NetworkError>?>(null)
	val getTvSeriesDetails: StateFlow<Result<TvSeriesDetailsResponseModel, NetworkError>?> =
		_getTvSeriesDetails

	private val _getMovieDetails =
		MutableStateFlow<Result<MovieDetailsResponseModel, NetworkError>?>(null)
	val getMovieDetails: StateFlow<Result<MovieDetailsResponseModel, NetworkError>?> =
		_getMovieDetails


	fun fetchTvSeriesDetails(id: Int) {
		viewModelScope.launch {
			_isLoading.value = true
			_getTvSeriesDetails.value = null // clear old data first
			val result = tmdbRepository.getTvSeriesDetails(id, "credits,videos,similar")
			_getTvSeriesDetails.value = result
			_isLoading.value = false
		}
	}

	fun fetchMovieDetails(id: Int) {
		viewModelScope.launch {
			_isLoading.value = true
			_getMovieDetails.value = null // clear old data first
			val result = tmdbRepository.getMovieDetails(id, "credits,videos,similar")
			_getMovieDetails.value = result
			_isLoading.value = false
		}
	}

	// --- User library (bottom action bar) ---

	private val libraryKey = MutableStateFlow<Pair<Int, String>?>(null)

	/** Saved state of the title on screen, straight from Room: updates when it changes anywhere. */
	@OptIn(ExperimentalCoroutinesApi::class)
	val savedMedia: StateFlow<SavedMedia?> = libraryKey
		.filterNotNull()
		.flatMapLatest { (id, type) -> userLibrary.observeSavedMedia(id, type) }
		.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

	private val _libraryEvents = Channel<LibraryEvent>(Channel.BUFFERED)
	val libraryEvents: Flow<LibraryEvent> = _libraryEvents.receiveAsFlow()

	fun observeLibrary(id: Int, mediaType: String) {
		libraryKey.value = id to mediaType
	}

	fun toggleFavorite(media: MediaSummary) = toggle(media, "Favorites", userLibrary::toggleFavorite)
	fun toggleWatched(media: MediaSummary) = toggle(media, "Watched", userLibrary::toggleWatched)
	fun toggleWatchlist(media: MediaSummary) = toggle(media, "Watchlist", userLibrary::toggleWatchlist)

	fun setRating(media: MediaSummary, rating: Float?) {
		viewModelScope.launch {
			val previous = userLibrary.observeSavedMedia(media.id, media.mediaType).first()?.userRating
			if (previous == rating) return@launch
			userLibrary.setRating(media, rating)
			val message = if (rating == null) "Rating removed" else "Rated ${formatRating(rating)} ★"
			_libraryEvents.send(LibraryEvent(message) {
				viewModelScope.launch { userLibrary.setRating(media, previous) }
			})
		}
	}

	private fun toggle(media: MediaSummary, listName: String, action: suspend (MediaSummary) -> Boolean) {
		viewModelScope.launch {
			val added = action(media)
			val message = if (added) "Added to $listName" else "Removed from $listName"
			_libraryEvents.send(LibraryEvent(message) {
				viewModelScope.launch { action(media) }
			})
		}
	}
}
