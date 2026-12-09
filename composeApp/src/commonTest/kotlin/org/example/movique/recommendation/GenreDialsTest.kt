package org.example.movique.recommendation

import org.example.movique.data.local.GenreDial
import org.example.movique.recommendation.TestData.Action
import org.example.movique.recommendation.TestData.Comedy
import org.example.movique.recommendation.TestData.Crime
import org.example.movique.recommendation.TestData.Drama
import org.example.movique.recommendation.TestData.candidate
import org.example.movique.recommendation.TestData.dates
import org.example.movique.recommendation.TestData.dramaProfile
import org.example.movique.recommendation.TestData.liked
import org.example.movique.recommendation.TestData.seedList
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue

class GenreDialsTest {
	@Test
	fun noDialsKeepsTheProfile() {
		assertSame(dramaProfile, dramaProfile.withDials(emptyMap()))
	}

	@Test
	fun moreLiftsAGenreIntoTheTop() {
		val tuned = dramaProfile.withDials(mapOf(Comedy to GenreDial.MORE))
		assertTrue(Comedy in tuned.topGenres(2).map { it.first })
	}

	@Test
	fun lessTurnsALikedGenreIntoADislike() {
		val tuned = dramaProfile.withDials(mapOf(Crime to GenreDial.LESS))
		assertTrue(tuned.genres.getValue(Crime) < 0)
		assertTrue(Crime !in tuned.topGenres(5).map { it.first })
	}

	@Test
	fun neverBlocksEveryTitleWithThatGenre() {
		val tuned = dramaProfile.withDials(mapOf(Crime to GenreDial.NEVER))
		val items = listOf(
			candidate(1, genres = listOf(Drama)),
			candidate(2, genres = listOf(Drama, Crime)),
			candidate(3, genres = listOf(Crime)),
			candidate(4, genres = listOf(Action))
		)
		val ranked = Ranker.rank(listOf(seedList(liked(100), items)), tuned, emptySet(), dates, 60)
		assertEquals(setOf(1, 4), ranked.map { it.candidate.id }.toSet())
	}

	@Test
	fun lessRanksAGenreBelowNormal() {
		val items = listOf(candidate(1, genres = listOf(Crime)), candidate(2, genres = listOf(Comedy)))
		val normal = Ranker.rank(listOf(seedList(liked(100), items)), dramaProfile, emptySet(), dates, 60)
		val less = Ranker.rank(listOf(seedList(liked(100), items)), dramaProfile.withDials(mapOf(Crime to GenreDial.LESS)), emptySet(), dates, 60)
		assertEquals(1, normal.first().candidate.id)
		assertEquals(2, less.first().candidate.id)
	}
}
