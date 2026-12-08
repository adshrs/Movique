package org.example.movique.recommendation

import org.example.movique.data.local.MediaKey
import org.example.movique.data.local.MediaType
import org.example.movique.recommendation.TestData.Action
import org.example.movique.recommendation.TestData.Comedy
import org.example.movique.recommendation.TestData.Crime
import org.example.movique.recommendation.TestData.Drama
import org.example.movique.recommendation.TestData.Horror
import org.example.movique.recommendation.TestData.candidate
import org.example.movique.recommendation.TestData.dates
import org.example.movique.recommendation.TestData.dramaProfile
import org.example.movique.recommendation.TestData.liked
import org.example.movique.recommendation.TestData.seedList
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RankerTest {
	private fun rank(
		lists: List<SourcedList>,
		exclude: Set<MediaKey> = emptySet(),
		limit: Int = 60,
		penalties: Map<MediaKey, Double> = emptyMap(),
		varyGenres: Boolean = true
	) = Ranker.rank(lists, dramaProfile, exclude, dates, limit, penalties, varyGenres)

	private fun ids(ranked: List<Ranked>) = ranked.map { it.candidate.id }

	@Test
	fun nothingInNothingOut() {
		assertTrue(rank(emptyList()).isEmpty())
		assertTrue(rank(listOf(seedList(liked(1), emptyList()))).isEmpty())
	}

	@Test
	fun leavesOutWhatCantOrShouldntBeShown() {
		val items = listOf(
			candidate(1),                                       // fine
			candidate(2),                                       // already in the library
			candidate(3, poster = null),                        // nothing to show on the card
			candidate(4, adult = true),
			candidate(5, releaseDate = "2026-09-01"),           // not out yet
			candidate(6, releaseDate = null),
			candidate(7, votes = 3, releaseDate = "2019-01-01"), // old and almost unrated
			candidate(8, votes = 3, releaseDate = "2026-05-20") // brand new: few votes is fine
		)
		val ranked = rank(listOf(seedList(liked(100), items)), exclude = setOf(MediaKey(2, MediaType.MOVIE)))
		assertEquals(setOf(1, 8), ids(ranked).toSet())
	}

	@Test
	fun recommendedByMoreLikedTitlesRanksHigher() {
		val shared = candidate(1)
		val single = candidate(2)
		val lists = listOf(
			seedList(liked(100), listOf(single, shared)),
			seedList(liked(101), listOf(shared)),
			seedList(liked(102), listOf(shared))
		)
		assertEquals(listOf(1, 2), ids(rank(lists)))
	}

	@Test
	fun genresTheUserDislikesRankLower() {
		val drama = candidate(1, genres = listOf(Drama))
		val horror = candidate(2, genres = listOf(Horror))
		// Horror first in the source list, still ranked below the drama.
		assertEquals(listOf(1, 2), ids(rank(listOf(seedList(liked(100), listOf(horror, drama))))))
	}

	@Test
	fun reasonNamesTheTitleBehindThePick() {
		val reasonFor = { seed: WeightedTitle ->
			rank(listOf(seedList(seed, listOf(candidate(1))))).single().reason
		}
		assertEquals("Because you liked Dune", reasonFor(liked(100, title = "Dune")))
		assertEquals("Similar to Dune", reasonFor(liked(100, title = "Dune").copy(liked = false)))
		assertEquals("Because you looked at Dune", reasonFor(liked(100, title = "Dune").copy(liked = false, fromLibrary = false)))
	}

	@Test
	fun penaltiesMoveTitlesBack() {
		val items = (1..10).map { candidate(it) }
		val plain = ids(rank(listOf(seedList(liked(100), items))))
		val top = plain.first()
		val faded = ids(rank(listOf(seedList(liked(100), items)), penalties = mapOf(MediaKey(top, MediaType.MOVIE) to 0.2)))
		assertTrue(faded.indexOf(top) > 0, "was first, now ${faded.indexOf(top)}")
		assertEquals(plain.toSet(), faded.toSet(), "moved back, not removed")
	}

	@Test
	fun atMostTwoFromOneFranchise() {
		val sequels = listOf("Saw", "Saw II", "Saw III", "Saw IV").mapIndexed { i, t -> candidate(i + 1, title = t) }
		val others = (10..20).map { candidate(it) }
		val ranked = rank(listOf(seedList(liked(100), sequels + others)))
		assertEquals(2, ranked.count { it.candidate.title.startsWith("Saw") })
	}

	@Test
	fun franchiseStemsMatchSequels() {
		assertEquals("iron man", Ranker.franchiseOf("Iron Man 3"))
		assertEquals("dune", Ranker.franchiseOf("Dune: Part Two"))
		assertEquals("rocky", Ranker.franchiseOf("Rocky IV"))
		assertEquals("the matrix", Ranker.franchiseOf("The Matrix"))
	}

	@Test
	fun noGenreTakesOverTheRow() {
		val dramas = (1..30).map { candidate(it, genres = listOf(Drama)) }
		val crime = (31..40).map { candidate(it, genres = listOf(Crime)) }
		val comedies = (41..50).map { candidate(it, genres = listOf(Comedy)) }
		val ranked = rank(listOf(seedList(liked(100), dramas + crime + comedies)), limit = 20)
		val dramaInFirst10 = ranked.take(10).count { it.candidate.genreIds.first() == Drama }
		assertTrue(dramaInFirst10 <= 4, "$dramaInFirst10 of the first 10 are drama")
		assertEquals(20, ranked.size)
	}

	@Test
	fun whenEveryGenreIsFullTheLeastShownGoesNext() {
		// Only two genres: both reach the cap quickly. The row must keep alternating, not fall
		// back to the top-scoring genre for the rest (a bug these tests found).
		val dramas = (1..30).map { candidate(it, genres = listOf(Drama)) }
		val comedies = (31..40).map { candidate(it, genres = listOf(Comedy)) }
		val ranked = rank(listOf(seedList(liked(100), dramas + comedies)), limit = 20)
		val comediesIn = { from: Int, to: Int -> ranked.subList(from, to).count { it.candidate.genreIds.first() == Comedy } }
		assertTrue(comediesIn(0, 10) >= 4, "first 10: ${comediesIn(0, 10)} comedies")
		assertTrue(comediesIn(10, 20) >= 3, "next 10: ${comediesIn(10, 20)} comedies")
		assertEquals(20, ranked.size, "out of variety, the rest still fill the row")
	}

	@Test
	fun oneGenreRowSkipsTheGenreCap() {
		val dramas = (1..30).map { candidate(it, genres = listOf(Drama)) }
		val ranked = rank(listOf(seedList(liked(100), dramas)), limit = 10, varyGenres = false)
		assertEquals(10, ranked.size)
	}

	@Test
	fun explorationPicksGoInFixedSlots() {
		val main = (1..30).map { candidate(it, genres = listOf(Crime)) } +
			(31..60).map { candidate(it, genres = listOf(Drama)) }
		val explore = (100..110).map { candidate(it, genres = listOf(Action), popularity = 400.0) }
		val ranked = rank(listOf(seedList(liked(1), main), SourcedList(Origin.Explore(), explore)), limit = 24)
		val slots = ranked.withIndex().filter { it.value.isExploration }.map { it.index }
		assertEquals(listOf(5, 13, 21), slots, "never the first cards; one in every 8 after that")
		assertFalse(ranked.take(5).any { it.isExploration })
	}

	@Test
	fun explorationSkipsGenresTheUserDislikes() {
		val explore = listOf(candidate(1, genres = listOf(Horror)), candidate(2, genres = listOf(Action)))
		val ranked = rank(listOf(SourcedList(Origin.Explore(), explore)))
		assertEquals(listOf(2), ids(ranked))
	}
}
