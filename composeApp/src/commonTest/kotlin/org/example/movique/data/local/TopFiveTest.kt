package org.example.movique.data.local

import kotlin.test.Test
import kotlin.test.assertEquals

class TopFiveTest {
	private fun pick(id: Int, type: String = MediaType.MOVIE) = TopPick(rank = 99, id = id, mediaType = type, title = "T$id", posterPath = null, backdropPath = null)
	private fun List<TopPick>.ids() = sortedBy { it.rank }.map { it.id }
	private fun build(vararg ids: Int) = ids.fold(emptyList<TopPick>()) { acc, id -> TopFive.add(acc, pick(id)) }

	@Test
	fun addsInOrderUpToFive() {
		val five = build(1, 2, 3, 4, 5)
		assertEquals(listOf(1, 2, 3, 4, 5), five.ids())
		assertEquals(listOf(1, 2, 3, 4, 5), five.map { it.rank })
		assertEquals(five, TopFive.add(five, pick(6)))
	}

	@Test
	fun sameTitleOnlyOnceButAShowWithTheSameIdIsDifferent() {
		val one = build(1)
		assertEquals(one, TopFive.add(one, pick(1)))
		assertEquals(2, TopFive.add(one, pick(1, MediaType.TV)).size)
	}

	@Test
	fun removingClosesTheGap() {
		val after = TopFive.remove(build(1, 2, 3), rank = 2)
		assertEquals(listOf(1, 3), after.ids())
		assertEquals(listOf(1, 2), after.map { it.rank })
		assertEquals(listOf(1, 2, 3), TopFive.remove(build(1, 2, 3), rank = 9).ids())
	}

	@Test
	fun movingSwapsNeighboursAndStopsAtTheEnds() {
		val three = build(1, 2, 3)
		assertEquals(listOf(2, 1, 3), TopFive.move(three, rank = 2, by = -1).ids())
		assertEquals(listOf(1, 3, 2), TopFive.move(three, rank = 2, by = 1).ids())
		assertEquals(three, TopFive.move(three, rank = 1, by = -1))
		assertEquals(three, TopFive.move(three, rank = 3, by = 1))
	}

	@Test
	fun arrangingFollowsTheGivenOrder() {
		val four = build(1, 2, 3, 4)
		val key = { id: Int -> "${MediaType.MOVIE}:$id" }
		val after = TopFive.arrange(four, listOf(key(3), key(1), key(4), key(2)))
		assertEquals(listOf(3, 1, 4, 2), after.ids())
		assertEquals(listOf(1, 2, 3, 4), after.sortedBy { it.rank }.map { it.rank })
		// Unmentioned picks keep their order at the end; unknown keys do nothing.
		assertEquals(listOf(4, 1, 2, 3), TopFive.arrange(four, listOf(key(4), key(9))).ids())
		assertEquals(four.ids(), TopFive.arrange(four, emptyList()).ids())
	}
}
