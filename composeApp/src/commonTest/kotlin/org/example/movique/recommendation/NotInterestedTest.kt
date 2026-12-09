package org.example.movique.recommendation

import org.example.movique.data.local.MediaKey
import org.example.movique.data.local.MediaType
import org.example.movique.data.local.NotInterested
import org.example.movique.recommendation.TestData.Crime
import org.example.movique.recommendation.TestData.DayMs
import org.example.movique.recommendation.TestData.Drama
import org.example.movique.recommendation.TestData.Now
import org.example.movique.recommendation.TestData.candidate
import org.example.movique.recommendation.TestData.dates
import org.example.movique.recommendation.TestData.dramaProfile
import org.example.movique.recommendation.TestData.liked
import org.example.movique.recommendation.TestData.meta
import org.example.movique.recommendation.TestData.seedList
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class NotInterestedTest {
	private fun hidden(id: Int, daysAgo: Int = 0) = NotInterested(
		id = id, mediaType = MediaType.MOVIE, title = "Hidden $id", posterPath = null, backdropPath = null,
		releaseDate = null, markedAt = Now - daysAgo * DayMs
	)

	@Test
	fun aHiddenTitleIsAMildDislike() {
		val w = Signals.weighNotInterested(listOf(hidden(1)), emptySet(), Now).single().weight
		assertTrue(w < 0, "should count against")
		assertTrue(w > -2.5, "much milder than a low rating")
	}

	@Test
	fun itFadesButNeverToNothing() {
		val fresh = Signals.weighNotInterested(listOf(hidden(1)), emptySet(), Now).single().weight
		val old = Signals.weighNotInterested(listOf(hidden(1, daysAgo = 1000)), emptySet(), Now).single().weight
		assertTrue(old > fresh, "older counts less")
		assertTrue(old < 0, "still counts while it's on the list")
	}

	@Test
	fun libraryTitlesAreLeftToTheirLibraryState() {
		val rows = Signals.weighNotInterested(listOf(hidden(1)), setOf(MediaKey(1, MediaType.MOVIE)), Now)
		assertTrue(rows.isEmpty())
	}

	@Test
	fun hiddenTitlesAreNeverRanked() {
		val items = listOf(candidate(1), candidate(2), candidate(3))
		val ranked = Ranker.rank(listOf(seedList(liked(100), items)), dramaProfile, setOf(MediaKey(2, MediaType.MOVIE)), dates, 60)
		assertEquals(setOf(1, 3), ranked.map { it.candidate.id }.toSet())
	}

	@Test
	fun hidingTitlesOfAGenreLowersItALittle() {
		// Likes Drama and Crime equally; then hides three Crime titles.
		val likes = listOf(liked(10, 2.0), liked(11, 2.0))
		val meta = mapOf(
			MediaKey(10, MediaType.MOVIE) to meta(10, listOf(Drama)),
			MediaKey(11, MediaType.MOVIE) to meta(11, listOf(Crime)),
			MediaKey(20, MediaType.MOVIE) to meta(20, listOf(Crime)),
			MediaKey(21, MediaType.MOVIE) to meta(21, listOf(Crime)),
			MediaKey(22, MediaType.MOVIE) to meta(22, listOf(Crime))
		)
		val before = TasteProfile.build(likes, meta)
		val hiddenTitles = Signals.weighNotInterested(listOf(hidden(20), hidden(21), hidden(22)), emptySet(), Now)
		val after = TasteProfile.build(likes + hiddenTitles, meta)
		val crimeBefore = before.genres[Crime] ?: 0.0
		val crimeAfter = after.genres[Crime] ?: 0.0
		assertTrue(crimeAfter < (after.genres[Drama] ?: 0.0), "Crime now below Drama")
		assertTrue(crimeAfter < crimeBefore, "Crime went down")
	}
}
