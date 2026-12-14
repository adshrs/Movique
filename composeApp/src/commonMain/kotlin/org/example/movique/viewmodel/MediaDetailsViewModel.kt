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
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.combine
import org.example.movique.recommendation.Franchise
import org.example.movique.recommendation.FranchiseProgress
import org.example.movique.recommendation.Franchises
import org.example.movique.recommendation.withProgress
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.example.movique.data.local.LibraryChange
import org.example.movique.data.local.MediaSummary
import org.example.movique.data.local.SavedMedia
import org.example.movique.data.models.media.MovieResponseModel
import org.example.movique.data.models.search.MultiSearchResponseModel
import org.example.movique.data.models.media.TvSeriesResponseModel
import org.example.movique.data.models.mediadetails.MovieDetailsResponseModel
import org.example.movique.data.models.mediadetails.TvSeriesDetailsResponseModel
import org.example.movique.data.repository.TmdbRepository
import org.example.movique.data.repository.UserLibraryRepository
import org.example.movique.data.repository.NotInterestedRepository
import org.example.movique.util.NetworkError
import org.example.movique.util.Result
import org.example.movique.util.map

class MediaDetailsViewModel(
	private val tmdbRepository: TmdbRepository,
	private val userLibrary: UserLibraryRepository,
	private val notInterested: NotInterestedRepository,
	private val franchises: Franchises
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
			val result = tmdbRepository.getTvSeriesDetails(id, "credits,videos,similar,recommendations")
			_getTvSeriesDetails.value = result
			_isLoading.value = false
		}
	}

	fun fetchMovieDetails(id: Int) {
		viewModelScope.launch {
			_isLoading.value = true
			_getMovieDetails.value = null // clear old data first
			val result = tmdbRepository.getMovieDetails(id, "credits,videos,similar,recommendations")
			_getMovieDetails.value = result
			_isLoading.value = false
			val collection = (result as? Result.Success)?.data?.belongsToCollection
			if (collection?.id != null && collection.id > 0) loadFranchise(collection.id, collection.name.orEmpty())
		}
	}

	// --- Franchise ("Part of ...") ---

	private val franchiseOnScreen = MutableStateFlow<Franchise?>(null)

	/** The franchise the movie on screen belongs to, with the user's progress; null when it has none. */
	val franchise: StateFlow<FranchiseProgress?> = combine(franchiseOnScreen, userLibrary.observeAll()) { f, saved ->
		f?.let { listOf(it).withProgress(saved, franchises.today()).single() }
	}.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

	private suspend fun loadFranchise(id: Int, name: String) {
		if (franchiseOnScreen.value?.id == id) return
		// Shown at once from what the details said; the film count fills in once the franchise loads.
		franchiseOnScreen.value = Franchise(id, Franchises.displayName(name), null, null, null, emptyList())
		franchises.get(id)?.let { franchiseOnScreen.value = it }
	}

	// --- User library (bottom action bar) ---

	private val libraryKey = MutableStateFlow<Pair<Int, String>?>(null)

	/** Saved state of the title on screen, straight from Room: updates when it changes anywhere. */
	@OptIn(ExperimentalCoroutinesApi::class)
	val savedMedia: StateFlow<SavedMedia?> = libraryKey
		.filterNotNull()
		.flatMapLatest { (id, type) -> userLibrary.observeSavedMedia(id, type) }
		.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

	/** Whether the title on screen is marked Not interested. */
	@OptIn(ExperimentalCoroutinesApi::class)
	val isNotInterested: StateFlow<Boolean> = libraryKey
		.filterNotNull()
		.flatMapLatest { (id, type) -> notInterested.observeIsHidden(id, type) }
		.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

	private val _libraryEvents = Channel<LibraryEvent>(Channel.BUFFERED)
	val libraryEvents: Flow<LibraryEvent> = _libraryEvents.receiveAsFlow()

	fun observeLibrary(id: Int, mediaType: String) {
		libraryKey.value = id to mediaType
	}

	fun toggleFavorite(media: MediaSummary) = runLibraryAction(Action.FAVORITE) { userLibrary.toggleFavorite(media) }
	fun toggleWatched(media: MediaSummary) = runLibraryAction(Action.WATCHED) { userLibrary.toggleWatched(media) }
	fun toggleWatchlist(media: MediaSummary) = runLibraryAction(Action.WATCHLIST) { userLibrary.toggleWatchlist(media) }
	fun setRating(media: MediaSummary, rating: Float?) = runLibraryAction(Action.RATING) { userLibrary.setRating(media, rating) }

	/** Marks or unmarks the title as Not interested, with Undo. */
	fun toggleNotInterested(media: MediaSummary) {
		viewModelScope.launch {
			if (isNotInterested.value) {
				notInterested.restore(media.id, media.mediaType)
				_libraryEvents.send(LibraryEvent("Back in your recommendations") { viewModelScope.launch { notInterested.hide(media) } })
			} else {
				notInterested.hide(media)
				_libraryEvents.send(LibraryEvent("Won't be recommended again") { viewModelScope.launch { notInterested.restore(media.id, media.mediaType) } })
			}
		}
	}

	private fun runLibraryAction(action: Action, block: suspend () -> LibraryChange) {
		viewModelScope.launch {
			val change = block()
			if (!change.hasChanges) return@launch
			_libraryEvents.send(LibraryEvent(change.describe(action)) {
				viewModelScope.launch { userLibrary.restore(change) }
			})
		}
	}
}
