package org.example.movique.viewmodel

import org.example.movique.data.local.LibraryChange

/** A one-off message after a library change, shown as a snackbar. [undo] reverts the change. */
data class LibraryEvent(
	val message: String,
	val undo: (() -> Unit)? = null
)

/** Formats a 0.5-step rating without a trailing ".0" (4.0 -> "4", 4.5 -> "4.5"). */
fun formatRating(rating: Float): String =
	if (rating % 1f == 0f) rating.toInt().toString() else rating.toString()

/** Which button the user pressed: its result is named first in the message. */
enum class Action { FAVORITE, WATCHED, RATING, WATCHLIST }

/**
 * Snackbar text naming everything that changed, the pressed action first:
 * "Rated 4 ★, marked as watched, removed from Watchlist".
 */
fun LibraryChange.describe(action: Action): String {
	val parts = buildList {
		fun part(a: Action) {
			when (a) {
				Action.FAVORITE -> if (favoriteChanged) add(if (after.isFavorite) "Added to Favorites" else "Removed from Favorites")
				Action.WATCHED -> if (watchedChanged) add(if (after.isWatched) "Marked as watched" else "Removed from Watched")
				Action.RATING -> if (ratingChanged) add(after.userRating?.let { "Rated ${formatRating(it)} ★" } ?: "Rating removed")
				Action.WATCHLIST -> if (watchlistChanged) add(if (after.isWatchlist) "Added to Watchlist" else "Removed from Watchlist")
			}
		}
		part(action)
		Action.entries.filter { it != action }.forEach(::part)
	}
	return parts.mapIndexed { i, p -> if (i == 0) p else p.replaceFirstChar { it.lowercase() } }
		.joinToString(", ")
}
