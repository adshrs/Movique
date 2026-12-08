package org.example.movique.recommendation

import org.example.movique.data.local.MediaKey
import org.example.movique.data.local.MediaType
import org.example.movique.recommendation.TestData.Action
import org.example.movique.recommendation.TestData.Comedy
import org.example.movique.recommendation.TestData.Crime
import org.example.movique.recommendation.TestData.Drama
import org.example.movique.recommendation.TestData.Horror
import org.example.movique.recommendation.TestData.Now
import org.example.movique.recommendation.TestData.SciFi
import org.example.movique.recommendation.TestData.candidate
import org.example.movique.recommendation.TestData.dates
import org.example.movique.recommendation.TestData.meta
import org.example.movique.recommendation.TestData.saved
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.TimeSource

/**
 * The on-device work of one build (weigh the library, build the taste profile, rank, make the
 * rows) for libraries of 0, 5 and 2,000 titles. Checks the results make sense and prints how long
 * it took; the time limit is loose so a slow test machine doesn't fail it.
 */
class EngineScaleTest {
	private val genres = listOf(Action, Comedy, Crime, Drama, Horror, SciFi)

	private class Run(val titles: List<WeightedTitle>, val profile: TasteProfile, val rows: List<FeedRow>, val ms: Long)

	private fun run(librarySize: Int): Run {
		val random = Random(librarySize)
		val library = (1..librarySize).map { id ->
			saved(
				id,
				favorite = random.nextInt(10) == 0,
				watched = id == 1 || random.nextInt(3) > 0, // at least one title to go on
				watchlist = random.nextInt(8) == 0,
				rating = if (random.nextInt(5) == 0) (random.nextInt(1, 11) / 2f) else null,
				daysAgo = random.nextInt(0, 1500),
				mediaType = if (random.nextBoolean()) MediaType.MOVIE else MediaType.TV
			)
		}
		// Drama-heavy taste: half the library is drama.
		val metadata = library.associate {
			val genre = if (it.id % 2 == 0) Drama else genres[it.id % genres.size]
			MediaKey(it.id, it.mediaType) to meta(it.id, listOf(genre), it.mediaType)
		}
		val started = TimeSource.Monotonic.markNow()
		val titles = Signals.weigh(library, Now)
		val profile = TasteProfile.build(titles, metadata)
		// As in a real build: at most 40 seeds with 20 recommendations each, plus taste and explore lists.
		val seeds = Signals.sample(titles, 40, random)
		val lists = seeds.mapIndexed { i, seed ->
			SourcedList(Origin.Seed(seed), (0 until 20).map { j ->
				val id = 100_000 + (i * 7 + j * 13) % 600 // overlapping, as real recommendations are
				candidate(id, genres = listOf(genres[id % genres.size]), votes = 200 + id % 5000, rating = 5.5 + (id % 35) / 10.0)
			})
		} + SourcedList(Origin.Explore(differentGenre = Horror), (0 until 20).map { candidate(200_000 + it, genres = listOf(Horror)) })
		val libraryKeys = library.mapTo(HashSet()) { MediaKey(it.id, it.mediaType) }
		val top = Ranker.rank(lists, profile, libraryKeys, dates, 60)
		val rows = PersonalRows.build(top, lists, profile, libraryKeys, dates, emptyMap(), random)
		val ms = started.elapsedNow().inWholeMilliseconds
		println("EngineScaleTest: library $librarySize -> ${rows.size} rows (${rows.sumOf { it.items.size }} cards) in ${ms}ms")
		return Run(titles, profile, rows, ms)
	}

	@Test
	fun emptyLibraryHasNothingToGoOn() {
		// The engine stops here (no personal rows); only general lists could fill a feed.
		val run = run(0)
		assertTrue(run.titles.isEmpty())
		assertEquals(0, run.profile.learnedFrom)
		assertTrue(run.rows.none { it.id == FeedRows.Because1 || it.id == FeedRows.MoreGenre })
	}

	@Test
	fun smallLibraryStillGetsPicks() {
		val run = run(5)
		assertTrue(run.rows.first().items.isNotEmpty())
	}

	@Test
	fun bigLibraryIsQuickAndLearnsTheTaste() {
		val run = run(2_000)
		assertEquals(Drama, run.profile.topGenres(1).single().first)
		assertEquals(60, run.rows.first { it.id == FeedRows.TopPicks }.items.size)
		assertTrue(run.ms < 2_000, "took ${run.ms}ms")
	}
}
