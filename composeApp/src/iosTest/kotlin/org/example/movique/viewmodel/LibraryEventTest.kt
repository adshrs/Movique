package org.example.movique.viewmodel

import org.example.movique.data.local.LibraryChange
import org.example.movique.data.local.SavedMedia
import kotlin.test.Test
import kotlin.test.assertEquals

class LibraryEventTest {
	private val base = SavedMedia(1, "movie", "Dune", null, null, null, null, null, updatedAt = 0)

	@Test
	fun ratingMessageNamesTheSideEffects() {
		val change = LibraryChange(
			before = base.copy(isWatchlist = true),
			after = base.copy(isWatched = true, userRating = 4f)
		)
		assertEquals("Rated 4 ★, marked as watched, removed from Watchlist", change.describe(Action.RATING))
	}

	@Test
	fun simpleToggleMessage() {
		val change = LibraryChange(before = null, after = base.copy(isFavorite = true))
		assertEquals("Added to Favorites", change.describe(Action.FAVORITE))
	}

	@Test
	fun unwatchingRatedTitle() {
		val change = LibraryChange(
			before = base.copy(isWatched = true, userRating = 3.5f),
			after = base
		)
		assertEquals("Removed from Watched, rating removed", change.describe(Action.WATCHED))
	}
}
