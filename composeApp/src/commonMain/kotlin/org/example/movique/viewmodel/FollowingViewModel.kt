package org.example.movique.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.example.movique.data.local.FollowedPerson
import org.example.movique.data.repository.FollowingRepository
import org.example.movique.recommendation.FollowFeed
import org.example.movique.recommendation.People
import org.example.movique.util.lastingAtLeast

sealed interface FollowFeedState {
	data object Loading : FollowFeedState
	data class Loaded(val feed: FollowFeed) : FollowFeedState
}

/** The Following screen: the people followed, and what they have new and coming up. */
class FollowingViewModel(
	private val people: People,
	private val following: FollowingRepository
) : ViewModel() {
	/** Null until Room answers. */
	val followed: StateFlow<List<FollowedPerson>?> = following.observeAll()
		.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

	private val _feed = MutableStateFlow<FollowFeedState>(FollowFeedState.Loading)
	val feed: StateFlow<FollowFeedState> = _feed.asStateFlow()

	private val _refreshing = MutableStateFlow(false)
	val refreshing: StateFlow<Boolean> = _refreshing.asStateFlow()

	init {
		// The feed follows who is followed: following or unfollowing someone reloads it (from the cache).
		viewModelScope.launch {
			following.observeAll().map { list -> list.map { it.id }.toSet() }.distinctUntilChanged().collect {
				_feed.value = FollowFeedState.Loaded(people.feed())
			}
		}
	}

	fun refresh() {
		if (_refreshing.value) return
		_refreshing.value = true
		viewModelScope.launch {
			_feed.value = FollowFeedState.Loaded(lastingAtLeast { people.feed(force = true) })
			_refreshing.value = false
		}
	}

	fun unfollow(id: Int) {
		viewModelScope.launch { following.unfollow(id) }
	}
}
