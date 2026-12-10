package org.example.movique.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.example.movique.data.repository.FollowingRepository
import org.example.movique.recommendation.People
import org.example.movique.recommendation.Person

sealed interface PersonState {
	data object Loading : PersonState
	data object Failed : PersonState
	data class Loaded(val person: Person) : PersonState
}

/** One person's page, and following them. */
@OptIn(ExperimentalCoroutinesApi::class)
class PersonViewModel(
	private val people: People,
	private val following: FollowingRepository
) : ViewModel() {
	private val person = MutableStateFlow<Person?>(null)
	private val failed = MutableStateFlow(false)
	private val personId = MutableStateFlow<Int?>(null)

	val state: StateFlow<PersonState> = combine(person, failed) { p, failed ->
		when {
			p != null -> PersonState.Loaded(p)
			failed -> PersonState.Failed
			else -> PersonState.Loading
		}
	}.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PersonState.Loading)

	val isFollowed: StateFlow<Boolean> = personId.filterNotNull()
		.flatMapLatest { following.observeIsFollowed(it) }
		.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

	fun load(id: Int, retry: Boolean = false) {
		if (personId.value == id && !retry) return
		personId.value = id
		failed.value = false
		viewModelScope.launch {
			val p = people.get(id)
			if (p == null) failed.value = true else person.value = p
		}
	}

	fun toggleFollow() {
		val p = person.value ?: return
		if (!p.canFollow) return
		viewModelScope.launch {
			if (isFollowed.value) following.unfollow(p.id)
			else following.follow(p.id, p.name, p.profilePath, p.followDepartment)
		}
	}
}
