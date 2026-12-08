package org.example.movique.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.example.movique.data.local.MediaSummary
import org.example.movique.data.repository.MediaFeed
import org.example.movique.data.repository.FeedRepository
import org.example.movique.util.NetworkError
import org.example.movique.util.Result

/** Paged grid of one [MediaFeed] ("View more"). One instance per feed (keyed by the screen). */
class MediaListViewModel(
	private val feedRepository: FeedRepository
) : ViewModel() {
	private val _isLoading = MutableStateFlow(false)
	val isLoading: StateFlow<Boolean> get() = _isLoading

	// A later page failed: the pages already loaded stay, and the list shows a "Couldn't load more" footer.
	private val _loadMoreError = MutableStateFlow(false)
	val loadMoreError: StateFlow<Boolean> get() = _loadMoreError

	/** All pages loaded so far; null while the first page loads; an Error if the first page failed. */
	private val _items = MutableStateFlow<Result<List<MediaSummary>, NetworkError>?>(null)
	val items: StateFlow<Result<List<MediaSummary>, NetworkError>?> get() = _items

	private var nextPage = 1
	private var totalPages = Int.MAX_VALUE

	fun fetch(feed: MediaFeed, append: Boolean) {
		if (_isLoading.value) return
		if (!append) {
			nextPage = 1
			totalPages = Int.MAX_VALUE
			_items.value = null
		}
		if (nextPage > totalPages) return
		viewModelScope.launch {
			_isLoading.value = true
			_loadMoreError.value = false
			when (val result = feedRepository.getFeed(feed, nextPage)) {
				is Result.Success -> {
					val old = (_items.value as? Result.Success)?.data.orEmpty()
					// TMDB pages can overlap while a list re-ranks; keep each title once.
					val merged = (old + result.data.items).distinctBy { it.mediaType to it.id }
					_items.value = Result.Success(merged)
					totalPages = result.data.totalPages
					nextPage++
				}
				is Result.Error -> {
					if (append) _loadMoreError.value = true else _items.value = result
				}
				Result.Loading -> Unit
			}
			_isLoading.value = false
		}
	}
}
