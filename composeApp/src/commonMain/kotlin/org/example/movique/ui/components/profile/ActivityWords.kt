package org.example.movique.ui.components.profile

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MoreTime
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WatchLater
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.example.movique.data.local.Activity
import org.example.movique.data.local.ActivityKind
import kotlin.time.Instant

/** How an entry reads: "Rated 4.5★", "Watched", "Added to favorites". */
fun Activity.phrase(): String = when (activityKind) {
	ActivityKind.WATCHED -> "Watched"
	ActivityKind.UNWATCHED -> "Marked as not watched"
	ActivityKind.RATED -> rating?.let { "Rated ${stars(it)}★" } ?: "Rated"
	ActivityKind.UNRATED -> "Removed rating"
	ActivityKind.FAVORITED -> "Added to favorites"
	ActivityKind.UNFAVORITED -> "Removed from favorites"
	ActivityKind.WATCHLISTED -> "Added to watchlist"
	ActivityKind.UNWATCHLISTED -> "Removed from watchlist"
	null -> ""
}

/** The same, short enough for under a poster (its icon sits beside it): "Rated 4.5", "Watched", "Favorite". */
fun Activity.shortPhrase(): String = when (activityKind) {
	ActivityKind.WATCHED -> "Watched"
	ActivityKind.UNWATCHED -> "Unwatched"
	ActivityKind.RATED -> rating?.let { "Rated ${stars(it)}" } ?: "Rated"
	ActivityKind.UNRATED -> "Unrated"
	ActivityKind.FAVORITED -> "Favorite"
	ActivityKind.UNFAVORITED -> "Unfavorited"
	ActivityKind.WATCHLISTED -> "Watchlist"
	ActivityKind.UNWATCHLISTED -> "Off watchlist"
	null -> ""
}

/** Half-star ratings as "4.5", whole ones as "4". */
private fun stars(rating: Float): String {
	val halves = kotlin.math.round(rating * 2).toInt()
	return if (halves % 2 == 0) "${halves / 2}" else "${halves / 2}.5"
}

/** The library's own icons for each kind; the "un-" kinds get the outlined one. */
fun Activity.icon(): ImageVector = when (activityKind) {
	ActivityKind.WATCHED -> Icons.Rounded.Visibility
	ActivityKind.UNWATCHED -> Icons.Outlined.VisibilityOff
	ActivityKind.RATED -> Icons.Rounded.Star
	ActivityKind.UNRATED -> Icons.Outlined.StarOutline
	ActivityKind.FAVORITED -> Icons.Rounded.Favorite
	ActivityKind.UNFAVORITED -> Icons.Outlined.FavoriteBorder
	ActivityKind.WATCHLISTED -> Icons.Rounded.WatchLater
	ActivityKind.UNWATCHLISTED, null -> Icons.Rounded.MoreTime
}

private val HeartRed = Color(0xFFE5484D)

/** Colour for [icon]: gold stars, red hearts, teal eyes; removals stay quiet. */
@Composable
fun Activity.tint(): Color = when (activityKind) {
	ActivityKind.RATED -> org.example.movique.theme.Accent.gold
	ActivityKind.FAVORITED -> HeartRed
	ActivityKind.WATCHED -> org.example.movique.theme.Accent.teal
	ActivityKind.WATCHLISTED -> MaterialTheme.colorScheme.onSurface
	else -> MaterialTheme.colorScheme.onSurfaceVariant
}

fun Activity.localTime(zone: TimeZone = TimeZone.currentSystemDefault()): LocalDateTime =
	Instant.fromEpochMilliseconds(at).toLocalDateTime(zone)

/** "21:04". */
fun LocalDateTime.clock(): String = "${hour.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')}"

private val Months = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
private val Weekdays = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")

/** "Today", "Yesterday", "Monday" (this week), "12 Dec", "12 Dec 2025". */
fun dayName(date: LocalDate, today: LocalDate): String {
	val days = today.toEpochDays() - date.toEpochDays()
	return when {
		days == 0L -> "Today"
		days == 1L -> "Yesterday"
		days in 2..6 -> Weekdays[date.dayOfWeek.ordinal]
		date.year == today.year -> "${date.day} ${Months[date.month.ordinal]}"
		else -> "${date.day} ${Months[date.month.ordinal]} ${date.year}"
	}
}

/** "now", "5m", "3h", "2d", "1w", "1y". */
fun timeAgo(millis: Long): String {
	val minutes = millis / 60_000
	return when {
		minutes < 1 -> "now"
		minutes < 60 -> "${minutes}m"
		minutes < 60 * 24 -> "${minutes / 60}h"
		minutes < 60 * 24 * 7 -> "${minutes / (60 * 24)}d"
		minutes < 60 * 24 * 365 -> "${minutes / (60 * 24 * 7)}w"
		else -> "${minutes / (60 * 24 * 365)}y"
	}
}
