package org.example.movique.viewmodel

/** A one-off message after a library change, shown as a snackbar. [undo] reverts the change. */
data class LibraryEvent(
	val message: String,
	val undo: (() -> Unit)? = null
)

/** Formats a 0.5-step rating without a trailing ".0" (4.0 -> "4", 4.5 -> "4.5"). */
fun formatRating(rating: Float): String =
	if (rating % 1f == 0f) rating.toInt().toString() else rating.toString()
