package org.example.movique.recommendation

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FranchiseProgressTest {
	private val today = LocalDate(2026, 6, 1)
	private fun film(id: Int, date: String?) = FranchiseFilm(id, "Film $id", null, null, null, date?.let { LocalDate.parse(it) }, 7.0)
	private val franchise = Franchise(
		1, "Saga", null, null, null,
		listOf(film(1, "2001-01-01"), film(2, "2004-01-01"), film(3, "2010-01-01"), film(4, "2027-05-01"), film(5, null))
	)

	@Test
	fun countsOnlyReleasedFilms() {
		val p = FranchiseProgress(franchise, setOf(1), today)
		assertEquals(3, p.total)
		assertEquals(1, p.watchedCount)
		assertEquals(2, p.upcoming.size)
		assertTrue(p.started)
		assertFalse(p.complete)
	}

	@Test
	fun upNextIsFirstUnwatchedReleaseEvenOutOfOrder() {
		assertEquals(2, FranchiseProgress(franchise, setOf(1, 3), today).upNext?.id)
		assertEquals(1, FranchiseProgress(franchise, emptySet(), today).upNext?.id)
	}

	@Test
	fun completeWhenEveryReleasedFilmIsWatched() {
		val p = FranchiseProgress(franchise, setOf(1, 2, 3), today)
		assertTrue(p.complete)
		assertNull(p.upNext)
		assertEquals(1f, p.fraction)
	}

	@Test
	fun collectionSuffixIsDropped() {
		assertEquals("Harry Potter", Franchises.displayName("Harry Potter Collection"))
		assertEquals("Ocean's", Franchises.displayName("Ocean's Collection"))
	}
}
