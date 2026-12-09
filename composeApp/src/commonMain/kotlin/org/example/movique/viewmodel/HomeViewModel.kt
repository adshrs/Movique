package org.example.movique.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.launch
import org.example.movique.util.lastingAtLeast
import kotlinx.coroutines.coroutineScope
import org.example.movique.data.repository.FeedPage
import org.example.movique.data.repository.HomeMode
import org.example.movique.data.repository.MediaFeed
import org.example.movique.data.repository.FeedRepository
import org.example.movique.util.NetworkError
import org.example.movique.util.Result

class HomeViewModel(
	private val feedRepository: FeedRepository
) : ViewModel() {
	private val _mode = MutableStateFlow(HomeMode.HOME)
	val mode: StateFlow<HomeMode> = _mode.asStateFlow()

	/** First page of every feed fetched so far; a missing key means loading. Kept across mode switches. */
	private val _feeds = MutableStateFlow<Map<MediaFeed, Result<FeedPage, NetworkError>>>(emptyMap())
	/** [_feeds] with titles marked Not interested taken out of the personal rows straight away. */
	val feeds: StateFlow<Map<MediaFeed, Result<FeedPage, NetworkError>>> =
		combine(_feeds, feedRepository.hiddenKeys) { feeds, hidden ->
			if (hidden.isEmpty()) feeds
			else feeds.mapValues { (feed, result) ->
				if (feed.isPersonal && result is Result.Success)
					Result.Success(result.data.copy(items = result.data.items.filter { (it.mediaType to it.id) !in hidden }))
				else result
			}
		}.stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

	private val inFlight = mutableSetOf<MediaFeed>()

	private val _isRefreshing = MutableStateFlow(false)
	val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

	/**
	 * Pull-to-refresh: fetches every row of the current mode again (and rebuilds the personal
	 * rows). Rows keep showing their cards until the new ones arrive; a row that fails keeps its
	 * old cards.
	 */
	fun refresh() {
		if (_isRefreshing.value) return
		_isRefreshing.value = true
		viewModelScope.launch {
			lastingAtLeast {
				coroutineScope {
					_mode.value.feeds.forEach { feed ->
						launch {
							val result = feedRepository.refresh(feed)
							if (result is Result.Success || _feeds.value[feed] !is Result.Success) _feeds.update { it + (feed to result) }
						}
					}
				}
			}
			_isRefreshing.value = false
		}
	}

	init {
		loadMode(HomeMode.HOME)
		// Personal rows appear as soon as the engine has something, and come back after a failure,
		// without waiting for Home to be reopened. A row already showing cards is left alone (no
		// reshuffle under the user's finger); it refreshes when Home is next shown.
		viewModelScope.launch {
			feedRepository.recommendationUpdates.collect {
				PersonalFeeds.forEach { feed ->
					val shown = (_feeds.value[feed] as? Result.Success)?.data?.items
					if (shown.isNullOrEmpty() && feed !in inFlight) load(feed)
				}
			}
		}
	}

	fun setMode(mode: HomeMode) {
		_mode.value = mode
		loadMode(mode)
		refreshRecommendations()
	}

	/** Loads the mode's rows that have not loaded yet (or failed). */
	private fun loadMode(mode: HomeMode) {
		mode.feeds.forEach { feed ->
			if (_feeds.value[feed] !is Result.Success) load(feed)
		}
	}

	/**
	 * Home came back into view: swaps in the personal rows of a newer build (library changed, or
	 * a scheduled rebuild). The old rows stay up until the new ones are ready, so nothing flashes.
	 */
	fun refreshRecommendations() {
		if (_mode.value != HomeMode.HOME) return
		PersonalFeeds.forEach { refreshPersonal(it) }
	}

	private fun refreshPersonal(feed: MediaFeed) {
		if (feed in inFlight) return
		viewModelScope.launch {
			if (!feedRepository.isStale(feed) || !inFlight.add(feed)) return@launch
			val result = feedRepository.getFeed(feed)
			// A failed refresh keeps the row that was there.
			if (result is Result.Success || _feeds.value[feed] !is Result.Success) _feeds.update { it + (feed to result) }
			inFlight.remove(feed)
		}
	}

	/** Fetches [feed] again, e.g. from a row's Retry. */
	fun load(feed: MediaFeed) {
		if (!inFlight.add(feed)) return
		_feeds.update { it - feed } // back to the shimmer
		viewModelScope.launch {
			val result = feedRepository.getFeed(feed)
			_feeds.update { it + (feed to result) }
			inFlight.remove(feed)
		}
	}

	/** Debug "Why this?": the engine's notes on a personal row's card. */
	fun why(feed: MediaFeed, id: Int, mediaType: String) = feedRepository.why(feed, id, mediaType)

	private companion object {
		val PersonalFeeds = HomeMode.HOME.feeds.filter { it.isPersonal }
	}
}
