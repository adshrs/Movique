package org.example.movique.recommendation

import org.example.movique.recommendation.TestData.Crime
import org.example.movique.recommendation.TestData.Drama
import org.example.movique.recommendation.TestData.SciFi
import org.example.movique.recommendation.TestData.candidate
import org.example.movique.recommendation.TestData.dates
import org.example.movique.recommendation.TestData.dramaProfile
import org.example.movique.recommendation.TestData.liked
import org.example.movique.recommendation.TestData.seedList
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PersonalRowsTest {
	/** Three liked titles with 30 recommendations each (overlapping), plus a "something different" list. */
	private val lists = listOf(
		seedList(liked(1, title = "Heat"), (100..129).map { candidate(it, genres = listOf(Crime, Drama)) }),
		seedList(liked(2, title = "Zodiac"), (115..144).map { candidate(it, genres = listOf(Crime)) }),
		seedList(liked(3, title = "Arrival"), (200..229).map { candidate(it, genres = listOf(Drama, SciFi)) }),
		SourcedList(Origin.Explore(differentGenre = SciFi), (300..319).map { candidate(it, genres = listOf(SciFi)) })
	)

	private fun build(lists: List<SourcedList>, seed: Int = 1): List<FeedRow> {
		val top = Ranker.rank(lists, dramaProfile, emptySet(), dates, 60)
		return PersonalRows.build(top, lists, dramaProfile, emptySet(), dates, emptyMap(), Random(seed))
	}

	@Test
	fun buildsEveryKindOfRow() {
		val rows = build(lists).associateBy { it.id }
		assertNotNull(rows[FeedRows.TopPicks])
		assertNotNull(rows[FeedRows.Because1])
		assertNotNull(rows[FeedRows.Because2])
		assertNotNull(rows[FeedRows.MoreGenre])
		assertEquals("Something Different - Sci-Fi", rows[FeedRows.Different]?.title)
	}

	@Test
	fun rowsNeverShowTheSameCardOnHome() {
		repeat(20) { seed ->
			val previews = build(lists, seed).map { row -> row.items.take(PersonalRows.Preview).map { it.mediaType to it.id } }
			val all = previews.flatten()
			assertEquals(all.size, all.toSet().size, "seed $seed: a title shows in two rows")
		}
	}

	@Test
	fun becauseRowsComeOnlyFromLikedTitles() {
		val notLiked = listOf(seedList(liked(1).copy(liked = false), (100..140).map { candidate(it) }))
		val rows = build(notLiked).map { it.id }
		assertTrue(FeedRows.Because1 !in rows && FeedRows.Because2 !in rows)
	}

	@Test
	fun becauseRowsAreNamedAfterTheirTitle() {
		val titles = build(lists).filter { it.id == FeedRows.Because1 || it.id == FeedRows.Because2 }.map { it.title }
		assertEquals(2, titles.size)
		assertTrue(titles.all { it.removePrefix("Because You Liked - ") in setOf("Heat", "Zodiac", "Arrival") }, "$titles")
	}

	@Test
	fun thinRowsAreLeftOut() {
		// Only five titles to go on: the main row shows them, no other row has enough.
		val small = listOf(seedList(liked(1), (100..104).map { candidate(it) }))
		val rows = build(small)
		assertEquals(listOf(FeedRows.TopPicks), rows.map { it.id })
		assertNull(rows.firstOrNull { it.items.size < 1 })
	}

	@Test
	fun moreGenreRowIsAllThatGenre() {
		val row = build(lists).first { it.id == FeedRows.MoreGenre }
		val genre = if (row.title.startsWith("More Drama")) Drama else Crime
		val candidatesById = lists.flatMap { it.items }.associateBy { it.id }
		assertTrue(row.items.all { genre in candidatesById.getValue(it.id).genreIds }, row.title)
	}
}
