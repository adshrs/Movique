package org.example.movique.viewmodel

import org.example.movique.util.lastingAtLeast
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.example.movique.data.local.MediaSummary
import org.example.movique.data.repository.ListSource
import org.example.movique.data.repository.FeedRepository
import org.example.movique.util.NetworkError
import org.example.movique.util.Result

/** Paged grid of one [ListSource] ("View more"). One instance per source (keyed by the screen). */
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

	/** The list's own title, for personal rows ("Because You Liked Dune"); null = the feed's. */
	private val _title = MutableStateFlow<String?>(null)
	val title: StateFlow<String?> get() = _title

	private var nextPage = 1
	private var totalPages = Int.MAX_VALUE

	private val _isRefreshing = MutableStateFlow(false)
	val isRefreshing: StateFlow<Boolean> get() = _isRefreshing

	/** Bumped by [refresh], so a page request that started before it can't land on the new list. */
	private var generation = 0

	/**
	 * Pull-to-refresh: page 1 again, replacing the list once it arrives (the old one stays on
	 * screen until then). On failure the old list stays; only an empty screen shows the error.
	 */
	fun refresh(source: ListSource) {
		if (_isRefreshing.value) return
		_isRefreshing.value = true
		val gen = ++generation
		viewModelScope.launch {
			val result = lastingAtLeast { feedRepository.refresh(source) }
			if (gen == generation) {
				when (result) {
					is Result.Success -> {
						_items.value = Result.Success(result.data.items.distinctBy { it.mediaType to it.id })
						result.data.screenTitle?.let { _title.value = it }
						totalPages = result.data.totalPages
						nextPage = 2
						_loadMoreError.value = false
					}
					is Result.Error -> if (_items.value !is Result.Success) _items.value = result
					Result.Loading -> Unit
				}
			}
			_isLoading.value = false // a page request cut short by the refresh
			_isRefreshing.value = false
		}
	}

	fun fetch(source: ListSource, append: Boolean) {
		if (_isLoading.value) return
		if (!append) {
			nextPage = 1
			totalPages = Int.MAX_VALUE
			_items.value = null
		}
		if (nextPage > totalPages) return
		val gen = generation
		viewModelScope.launch {
			_isLoading.value = true
			_loadMoreError.value = false
			val result = feedRepository.getList(source, nextPage)
			if (gen != generation) return@launch // a refresh replaced the list meanwhile
			when (result) {
				is Result.Success -> {
					val old = (_items.value as? Result.Success)?.data.orEmpty()
					// TMDB pages can overlap while a list re-ranks; keep each title once.
					val merged = (old + result.data.items).distinctBy { it.mediaType to it.id }
					_items.value = Result.Success(merged)
					result.data.screenTitle?.let { _title.value = it }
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
