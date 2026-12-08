package org.example.movique.recommendation

import org.example.movique.data.local.MediaKey
import org.example.movique.data.local.MediaType
import org.example.movique.recommendation.TestData.Now
import org.example.movique.recommendation.TestData.interest
import org.example.movique.recommendation.TestData.liked
import org.example.movique.recommendation.TestData.saved
import kotlin.math.abs
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SignalsTest {
	private fun weight(media: org.example.movique.data.local.SavedMedia) = Signals.weightOf(media, Now)

	@Test
	fun strongerSignalsWeighMore() {
		val favourite = weight(saved(1, favorite = true))
		val topRated = weight(saved(2, rating = 5f))
		val watchlist = weight(saved(3, watchlist = true))
		val watchedOnly = weight(saved(4, watched = true))
		assertTrue(favourite > topRated && topRated > watchlist && watchlist > watchedOnly && watchedOnly > 0)
	}

	@Test
	fun lowRatingCountsAgainst() {
		assertTrue(weight(saved(1, watched = true, rating = 2f)) < 0)
		// A rating says more than "watched": the watched bonus doesn't apply once rated.
		assertEquals(weight(saved(1, rating = 2f)), weight(saved(1, watched = true, rating = 2f)))
	}

	@Test
	fun nothingSetMeansNoSignal() {
		assertEquals(0.0, weight(saved(1)))
		assertTrue(Signals.weigh(listOf(saved(1)), Now).isEmpty())
	}

	@Test
	fun weightHalvesEvery120Days() {
		val fresh = weight(saved(1, rating = 5f))
		val old = weight(saved(1, rating = 5f, daysAgo = 120))
		assertTrue(abs(old - fresh / 2) < 1e-9, "fresh $fresh, 120 days $old")
	}

	@Test
	fun favouritesNeverFadeBelowTheirFloor() {
		val ancient = weight(saved(1, favorite = true, daysAgo = 3650))
		assertEquals(3.0 * 0.4, ancient, 1e-9)
		val ancientWatched = weight(saved(2, watched = true, daysAgo = 3650))
		assertEquals(0.8 * 0.15, ancientWatched, 1e-9)
	}

	@Test
	fun likedMeansFavouriteOrFourStars() {
		val titles = Signals.weigh(
			listOf(saved(1, favorite = true), saved(2, rating = 4f), saved(3, rating = 3.5f), saved(4, watchlist = true)),
			Now
		).associate { it.key.id to it.liked }
		assertEquals(mapOf(1 to true, 2 to true, 3 to false, 4 to false), titles)
	}

	// Looked-at titles (opened, not saved)

	@Test
	fun lookedAtTitlesNeedAnOpen() {
		val titles = Signals.weighInterest(listOf(interest(1, impressions = 5)), emptySet(), Now)
		assertTrue(titles.isEmpty(), "only seen in a row: no taste signal")
	}

	@Test
	fun libraryTitlesAreNotCountedTwice() {
		val key = MediaKey(1, MediaType.MOVIE)
		assertTrue(Signals.weighInterest(listOf(interest(1, opens = 2)), setOf(key), Now).isEmpty())
	}

	@Test
	fun moreOpensAndTimeCountMoreUpToACap() {
		fun w(opens: Int, dwellMs: Long) =
			Signals.weighInterest(listOf(interest(1, opens = opens, dwellMs = dwellMs, openedDaysAgo = 0.0)), emptySet(), Now).single().weight
		assertEquals(0.4, w(1, 0), 1e-9)
		assertEquals(0.8, w(1, 20_000), 1e-9)
		assertEquals(1.2, w(1, 60_000), 1e-9)
		assertEquals(1.5, w(10, 600_000), 1e-9) // capped: looking is never as strong as liking
		val title = Signals.weighInterest(listOf(interest(1, opens = 1)), emptySet(), Now).single()
		assertFalse(title.fromLibrary)
		assertFalse(title.liked)
	}

	@Test
	fun lookedAtFadesFastAndThenDrops() {
		fun w(days: Double) = Signals.weighInterest(listOf(interest(1, opens = 1, openedDaysAgo = days)), emptySet(), Now)
		assertEquals(0.2, w(30.0).single().weight, 1e-9) // half-life 30 days
		assertTrue(w(200.0).isEmpty(), "too faint to keep")
	}

	// Fatigue

	@Test
	fun seenNeverOpenedStepsBackMoreEachTime() {
		val once = Signals.fatigue(listOf(interest(1, impressions = 1)), Now).values.single()
		val thrice = Signals.fatigue(listOf(interest(1, impressions = 3)), Now).values.single()
		val many = Signals.fatigue(listOf(interest(1, impressions = 50)), Now).values.single()
		val sixTimes = Signals.fatigue(listOf(interest(1, impressions = 6)), Now).values.single()
		assertTrue(thrice > once)
		assertEquals(sixTimes, many, "capped")
	}

	@Test
	fun seenTodayStepsBackFurther() {
		val today = Signals.fatigue(listOf(interest(1, impressions = 1, seenDaysAgo = 0.1)), Now).values.single()
		val lastWeek = Signals.fatigue(listOf(interest(1, impressions = 1, seenDaysAgo = 7.0)), Now).values.single()
		assertTrue(today > lastWeek)
	}

	@Test
	fun openedTitlesStepBackOnlyALittle() {
		val opened = Signals.fatigue(listOf(interest(1, impressions = 6, opens = 1, seenDaysAgo = 0.1)), Now).values.single()
		val ignored = Signals.fatigue(listOf(interest(2, impressions = 6, seenDaysAgo = 0.1)), Now).values.single()
		assertTrue(opened < ignored)
	}

	// Sampling

	@Test
	fun sampleSkipsDislikesAndNeverRepeats() {
		val titles = (1..50).map { liked(it, weight = 1.0) } + liked(99, weight = -2.0)
		val picked = Signals.sample(titles, 30, Random(7))
		assertEquals(30, picked.size)
		assertEquals(30, picked.distinctBy { it.key }.size)
		assertTrue(picked.none { it.weight <= 0 })
		assertEquals(50, Signals.sample(titles, 1000, Random(7)).size, "asks for more than there are: all positives")
	}

	@Test
	fun sampleFavoursHeavierTitlesButReachesTheRest() {
		val heavy = liked(1, weight = 9.0)
		val light = (2..21).map { liked(it, weight = 1.0) }
		var heavyFirst = 0
		val everPicked = HashSet<Int>()
		val random = Random(42)
		repeat(2_000) {
			val pick = Signals.sample(listOf(heavy) + light, 3, random)
			if (pick.first() == heavy) heavyFirst++
			pick.forEach { everPicked += it.key.id }
		}
		// Weight 9 of a total 29: first about 31% of the time; uniform would be 1 in 21 (5%).
		assertTrue(heavyFirst in 500..800, "heavy picked first $heavyFirst / 2000")
		assertEquals(21, everPicked.size, "every title gets its turn")
	}
}
