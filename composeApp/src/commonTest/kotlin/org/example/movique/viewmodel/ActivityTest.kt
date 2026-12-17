package org.example.movique.viewmodel

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import org.example.movique.data.local.Activity
import org.example.movique.data.local.ActivityKind
import org.example.movique.data.local.LibraryChange
import org.example.movique.data.local.MediaType
import org.example.movique.data.local.SavedMedia
import org.example.movique.data.local.activityFor
import org.example.movique.data.local.derivedActivity
import org.example.movique.ui.components.profile.dayName
import kotlin.test.Test
import kotlin.test.assertEquals

class ActivityTest {
	private fun row(watched: Boolean = false, watchlist: Boolean = false, favorite: Boolean = false, rating: Float? = null) = SavedMedia(
		id = 1, mediaType = MediaType.MOVIE, title = "Dune", posterPath = null, backdropPath = null, overview = null,
		releaseDate = null, voteAverage = null, isFavorite = favorite, isWatched = watched, isWatchlist = watchlist,
		userRating = rating, updatedAt = 5
	)

	private fun kinds(before: SavedMedia?, after: SavedMedia) = activityFor(LibraryChange(before, after)).map { it.first }

	@Test
	fun ratingAnUnwatchedTitleIsOneEntry() {
		// Rating marks it watched and takes it off the watchlist: those are knock-ons, not entries.
		assertEquals(listOf(ActivityKind.RATED), kinds(row(watchlist = true), row(watched = true, rating = 4.5f)))
		assertEquals(4.5f, activityFor(LibraryChange(null, row(watched = true, rating = 4.5f))).single().second)
	}

	@Test
	fun watchingFromTheWatchlistIsJustWatched() {
		assertEquals(listOf(ActivityKind.WATCHED), kinds(row(watchlist = true), row(watched = true)))
	}

	@Test
	fun unwatchingARatedTitleIsJustUnwatched() {
		assertEquals(listOf(ActivityKind.UNWATCHED), kinds(row(watched = true, rating = 3f), row()))
	}

	@Test
	fun removingOnlyTheRatingIsUnrated() {
		assertEquals(listOf(ActivityKind.UNRATED), kinds(row(watched = true, rating = 3f), row(watched = true)))
	}

	@Test
	fun favoritesAndWatchlistBothWays() {
		assertEquals(listOf(ActivityKind.FAVORITED), kinds(null, row(favorite = true)))
		assertEquals(listOf(ActivityKind.UNFAVORITED), kinds(row(favorite = true), row()))
		assertEquals(listOf(ActivityKind.WATCHLISTED), kinds(row(), row(watchlist = true)))
		assertEquals(listOf(ActivityKind.UNWATCHLISTED), kinds(row(watchlist = true), row()))
	}

	@Test
	fun historyStartsFromWhereTitlesStand() {
		val derived = derivedActivity(row(watched = true, rating = 5f, favorite = true))
		assertEquals(listOf(ActivityKind.RATED, ActivityKind.FAVORITED), derived.map { it.activityKind })
		assertEquals(true, derived.all { it.derived && it.at == 5L })
	}

	private fun entry(id: Int, kind: ActivityKind, at: Long) =
		Activity(id = id, mediaType = MediaType.MOVIE, title = "T$id", posterPath = null, backdropPath = null, kind = kind.code, at = at)

	@Test
	fun latestPerTitleKeepsTheMostTellingEntryOfAChange() {
		val log = listOf(entry(1, ActivityKind.FAVORITED, 10), entry(1, ActivityKind.RATED, 10), entry(2, ActivityKind.WATCHED, 8), entry(1, ActivityKind.WATCHLISTED, 3))
		val latest = latestPerTitle(log, 10)
		assertEquals(listOf(1 to ActivityKind.RATED, 2 to ActivityKind.WATCHED), latest.map { it.id to it.activityKind })
	}

	@Test
	fun groupsByDayInOrder() {
		val day = 86_400_000L
		val days = groupByDay(listOf(entry(1, ActivityKind.WATCHED, 2 * day + 5), entry(2, ActivityKind.WATCHED, 2 * day + 1), entry(3, ActivityKind.WATCHED, day)), TimeZone.UTC)
		assertEquals(listOf(listOf(1, 2), listOf(3)), days.map { d -> d.entries.map { it.id } })
	}

	@Test
	fun dayNames() {
		val today = LocalDate(2026, 12, 15)
		assertEquals("Today", dayName(today, today))
		assertEquals("Yesterday", dayName(LocalDate(2026, 12, 14), today))
		assertEquals("Saturday", dayName(LocalDate(2026, 12, 12), today))
		assertEquals("2 Dec", dayName(LocalDate(2026, 12, 2), today))
		assertEquals("2 Dec 2025", dayName(LocalDate(2025, 12, 2), today))
	}
}
