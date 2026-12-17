package org.example.movique.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.todayIn
import org.example.movique.data.local.Activity
import org.example.movique.data.local.ActivityKind
import org.example.movique.data.repository.UserLibraryRepository
import kotlin.time.Clock
import kotlin.time.Instant

/** The kinds of history the screen can show on their own. */
enum class ActivityFilter(val label: String, val kinds: Set<ActivityKind>) {
	ALL("All", ActivityKind.entries.toSet()),
	WATCHED("Watched", setOf(ActivityKind.WATCHED, ActivityKind.UNWATCHED)),
	RATED("Ratings", setOf(ActivityKind.RATED, ActivityKind.UNRATED)),
	FAVORITES("Favorites", setOf(ActivityKind.FAVORITED, ActivityKind.UNFAVORITED)),
	WATCHLIST("Watchlist", setOf(ActivityKind.WATCHLISTED, ActivityKind.UNWATCHLISTED))
}

/**
 * One day of history, newest first within it. [changes] are the entries one tap made together
 * (rated and favorited at once), the most telling first.
 */
data class ActivityDay(val date: LocalDate, val entries: List<Activity>) {
	val changes: List<List<Activity>>
		get() = entries
			.groupBy { Triple(it.mediaType, it.id, it.at) }
			.values
			.map { change -> change.sortedBy { Telling.indexOf(it.activityKind) } }
}

data class ActivityState(
	val filter: ActivityFilter = ActivityFilter.ALL,
	val days: List<ActivityDay> = emptyList(),
	val counts: Map<ActivityFilter, Int> = emptyMap(),
	/** Some history was made from the library as it stood when history began. */
	val hasDerived: Boolean = false,
	val loaded: Boolean = false
)

/** Recent activity: everything you did to titles, by day, newest first; filterable by kind. */
class ActivityViewModel(private val library: UserLibraryRepository) : ViewModel() {
	private val filter = MutableStateFlow(ActivityFilter.ALL)

	init {
		viewModelScope.launch { library.startHistory() }
	}

	val state: StateFlow<ActivityState> = combine(filter, library.observeActivity(HistoryLimit)) { filter, all ->
		val zone = TimeZone.currentSystemDefault()
		ActivityState(
			filter = filter,
			days = groupByDay(all.filter { it.activityKind in filter.kinds }, zone),
			counts = ActivityFilter.entries.associateWith { f -> all.count { it.activityKind in f.kinds } },
			hasDerived = all.any { it.derived },
			loaded = true
		)
	}.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ActivityState())

	fun setFilter(value: ActivityFilter) {
		filter.value = value
	}

	fun today(): LocalDate = Clock.System.todayIn(TimeZone.currentSystemDefault())

	private companion object {
		const val HistoryLimit = 2000
	}
}

/** [activity] (newest first) split into days in [zone], keeping the order. */
internal fun groupByDay(activity: List<Activity>, zone: TimeZone): List<ActivityDay> =
	activity
		.groupBy { Instant.fromEpochMilliseconds(it.at).toLocalDateTime(zone).date }
		.map { (date, entries) -> ActivityDay(date, entries) }
