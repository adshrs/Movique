package org.example.movique.viewmodel

import org.example.movique.data.local.MediaMetadata
import org.example.movique.ui.initials
import org.example.movique.ui.components.profile.wheelPosition
import kotlin.test.Test
import kotlin.test.assertEquals

class ProfileFormatTest {
	@Test
	fun countsStayShort() {
		assertEquals("0", compactCount(0))
		assertEquals("999", compactCount(999))
		assertEquals("1,000", compactCount(1_000))
		assertEquals("1,005", compactCount(1_005))
		assertEquals("9,999", compactCount(9_999))
		assertEquals("10k", compactCount(10_000))
		assertEquals("12.3k", compactCount(12_345))
		assertEquals("999.9k", compactCount(999_999))
		assertEquals("1.2M", compactCount(1_234_567))
	}

	@Test
	fun hoursOfFilm() {
		assertEquals("0", hoursText(0))
		assertEquals("<1", hoursText(45))
		assertEquals("1", hoursText(60))
		assertEquals("146", hoursText(146 * 60 + 59))
	}

	@Test
	fun averageRating() {
		assertEquals("4.6", ratingText(4.583))
		assertEquals("5.0", ratingText(5.0))
		assertEquals("0.5", ratingText(0.5))
		assertEquals("3.0", ratingText(2.96))
	}

	@Test
	fun initialsFromNames() {
		assertEquals("SR", initials("Sam Rivera"))
		assertEquals("A", initials("aditya"))
		assertEquals("JP", initials("Jean-Paul Sartre"))
		assertEquals("", initials(null))
		assertEquals("", initials("   "))
		assertEquals("🎬", initials("🎬 fan").take(2))
	}

	private fun show(episodes: Int?, runtime: Int?) = MediaMetadata(
		id = 1, mediaType = "tv", genreIds = "", keywordIds = "", collectionId = null, originalLanguage = null, year = null,
		runtimeMinutes = runtime, voteAverage = null, voteCount = null, popularity = null, fetchedAt = 0, episodeCount = episodes
	)

	@Test
	fun hoursOfTv() {
		assertEquals(0, tvMinutes(0, emptyList()))
		// Shows watched, none fetched with their episode counts yet: unknown, not zero.
		assertEquals(null, tvMinutes(2, listOf(show(null, 45))))
		assertEquals(null, tvMinutes(1, listOf(show(0, 45))))
		// The ones with numbers count; the rest wait.
		assertEquals(62 * 47 + 10 * 30, tvMinutes(3, listOf(show(62, 47), show(10, 30), show(8, null))))
	}

	@Test
	fun wheelGoesRoundEndlessly() {
		// Unturned: #1 in front, #2 and #3 to the right, #5 and #4 to the left.
		assertEquals(listOf(0f, 1f, 2f, -2f, -1f), (0..4).map { wheelPosition(it, 0f, 5) })
		// Turned one card: #2 in front, #1 just left of it.
		assertEquals(0f, wheelPosition(1, 1f, 5))
		assertEquals(-1f, wheelPosition(0, 1f, 5))
		// Any number of turns either way is the same wheel.
		assertEquals(wheelPosition(3, 2f, 5), wheelPosition(3, 2f + 5 * 40, 5))
		assertEquals(wheelPosition(3, 2f, 5), wheelPosition(3, 2f - 5 * 40, 5))
		// Halfway between cards everything stays within ±2.5.
		(0..4).forEach { i -> assertEquals(true, wheelPosition(i, 0.5f, 5) in -2.5f..2.5f) }
	}
}
