package org.example.movique.viewmodel

import org.example.movique.util.lastingAtLeast
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.example.movique.data.models.search.MultiSearchResponseModel
import org.example.movique.data.repository.TmdbRepository
import org.example.movique.util.NetworkError
import org.example.movique.util.Result
import org.example.movique.util.map
import org.example.movique.util.mapSuccess

class SearchViewModel(
	private val tmdbRepository: TmdbRepository
) : ViewModel() {
	private val _isLoading = MutableStateFlow(false)
	val isLoading: StateFlow<Boolean> get() = _isLoading

	// A later page failed: the results already shown stay, with a "Couldn't load more" footer.
	private val _loadMoreError = MutableStateFlow(false)
	val loadMoreError: StateFlow<Boolean> get() = _loadMoreError

	private val _getMultiSearchResults = MutableStateFlow<Result<MultiSearchResponseModel, NetworkError>?>(null)
	val getMultiSearchResults: StateFlow<Result<MultiSearchResponseModel, NetworkError>?> = _getMultiSearchResults

	private val _searchResults = MutableStateFlow<List<MultiSearchResponseModel.MultiResult>>(emptyList())
	val searchResults: StateFlow<List<MultiSearchResponseModel.MultiResult>> = _searchResults.asStateFlow()

	private var currentPage = 1
	private var currentQuery = ""
	private var totalPages = Int.MAX_VALUE

	private val _isRefreshing = MutableStateFlow(false)
	val isRefreshing: StateFlow<Boolean> get() = _isRefreshing

	/** Bumped by [refresh], so an older page request can't land on the refreshed results. */
	private var generation = 0

	/**
	 * Pull-to-refresh: runs the current search again from page 1, replacing the results once they
	 * arrive (the old ones stay until then, and stay if it fails).
	 */
	fun refresh() {
		val query = currentQuery
		if (_isRefreshing.value || query.isBlank()) return
		_isRefreshing.value = true
		val gen = ++generation
		viewModelScope.launch {
			val result = lastingAtLeast { tmdbRepository.multiSearch(query, 1) }
			if (gen == generation && query == currentQuery && result is Result.Success) {
				val results = result.data.results
					.filter { it.mediaType == "movie" || it.mediaType == "tv" }
					.sortedByDescending { it.popularity ?: 0.0 }
				_getMultiSearchResults.value = Result.Success(result.data.copy(results = results))
				_searchResults.value = results
				currentPage = 2
				totalPages = result.data.totalPages
				_loadMoreError.value = false
			}
			_isLoading.value = false
			_isRefreshing.value = false
		}
	}

	fun fetchMultiSearchResults(query: String, page: Int = 1, append: Boolean = false) {
		if (query.isBlank()) {
			_getMultiSearchResults.value = Result.Success(MultiSearchResponseModel())
			_searchResults.value = emptyList()
			return
		}

		// Avoid unnecessary refetch when same query already loaded
		if (!append && query == currentQuery && _searchResults.value.isNotEmpty()) {
			return
		}

		if (page > totalPages) return

		generation++ // a new search or page supersedes a refresh in flight
		val gen = generation
		viewModelScope.launch {
			if (!append) {
				_isLoading.value = true
				_getMultiSearchResults.value = Result.Loading
				_searchResults.value = emptyList()
				currentPage = 1
				currentQuery = query
			} else if (query != currentQuery) {
				_isLoading.value = true
				_getMultiSearchResults.value = Result.Loading
				_searchResults.value = emptyList()
				currentPage = 1
				currentQuery = query
			}
			_loadMoreError.value = false
			val isNextPage = _searchResults.value.isNotEmpty()
			val result = tmdbRepository.multiSearch(query, currentPage)
			if (gen != generation) return@launch // a refresh (or newer search) replaced the results
			if (isNextPage && result is Result.Error) _loadMoreError.value = true
			else _getMultiSearchResults.value = result.map { response ->
				response.copy(
					results = response.results
						.filter { it.mediaType == "movie" || it.mediaType == "tv" }
						.sortedByDescending { it.popularity ?: 0.0 }
				)
			}
			if (result.isSuccess) {
				val data = result.getOrNull()
				if (data != null) {
					_searchResults.value = _searchResults.value + data.results
						.filter { it.mediaType == "movie" || it.mediaType == "tv" }
						.sortedByDescending { it.popularity ?: 0.0 }
					currentPage++
					totalPages = data.totalPages
				}
			}
			_isLoading.value = false
		}
	}

	fun resetSearch() {
		_searchResults.value = emptyList()
		_getMultiSearchResults.value = null
		currentPage = 1
		currentQuery = ""
		totalPages = Int.MAX_VALUE
		_isLoading.value = false
		_loadMoreError.value = false
	}
}