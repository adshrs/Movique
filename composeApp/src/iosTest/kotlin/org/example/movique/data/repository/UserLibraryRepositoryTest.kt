package org.example.movique.data.repository

import androidx.room3.Room
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.example.movique.data.local.MediaSummary
import org.example.movique.data.local.MediaType
import org.example.movique.data.local.MoviqueDatabase
import org.example.movique.data.local.buildMoviqueDatabase
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class UserLibraryRepositoryTest {
	private lateinit var db: MoviqueDatabase
	private lateinit var repo: UserLibraryRepository
	private var clock = 1_000L

	private val dune = MediaSummary(438631, MediaType.MOVIE, "Dune", "/p.jpg", "/b.jpg", "o", "2021-09-15", 7.8)
	// Same TMDB id as Dune, but a TV show: must be stored separately.
	private val sameIdShow = dune.copy(mediaType = MediaType.TV, title = "Some Show")

	@BeforeTest
	fun setUp() {
		db = buildMoviqueDatabase(Room.inMemoryDatabaseBuilder<MoviqueDatabase>())
		repo = UserLibraryRepository(db.savedMediaDao(), db.activityDao(), now = { clock++ })
	}

	@AfterTest
	fun tearDown() = db.close()

	@Test
	fun togglesAreIndependentAndReturnNewState() = runTest {
		assertTrue(repo.toggleFavorite(dune).after.isFavorite)
		assertTrue(repo.toggleWatched(dune).after.isWatched)
		val saved = repo.observeSavedMedia(dune.id, dune.mediaType).first()!!
		assertTrue(saved.isFavorite && saved.isWatched && !saved.isWatchlist)
		assertFalse(repo.toggleFavorite(dune).after.isFavorite)
		assertEquals(listOf(dune.id), repo.observeWatched().first().map { it.id })
		assertTrue(repo.observeFavorites().first().isEmpty())
	}

	@Test
	fun movieAndShowWithSameIdDoNotCollide() = runTest {
		repo.toggleWatchlist(dune)
		repo.toggleWatchlist(sameIdShow)
		val titles = repo.observeWatchlist().first().map { it.title }.toSet()
		assertEquals(setOf("Dune", "Some Show"), titles)
	}

	@Test
	fun clearedRowsAreHiddenButKept() = runTest {
		repo.toggleFavorite(dune)
		repo.toggleFavorite(dune)
		assertTrue(repo.observeAll().first().isEmpty())
		val row = repo.observeSavedMedia(dune.id, dune.mediaType).first()
		assertFalse(row!!.isActive) // kept as a record of the removal, for future sync
	}

	@Test
	fun ratingsAndStats() = runTest {
		repo.setRating(dune, 4.5f)
		repo.setRating(sameIdShow, 3.5f)
		val stats = repo.observeStats().first()
		assertEquals(2, stats.ratedCount)
		assertEquals(4.0, stats.averageRating)
		assertEquals(2, stats.watchedCount) // rating marks watched
		assertEquals(0, stats.favoriteCount)
		repo.clearRating(dune)
		assertNull(repo.observeSavedMedia(dune.id, dune.mediaType).first()!!.userRating)
		assertFailsWith<IllegalArgumentException> { repo.setRating(dune, 4.2f) }
		assertFailsWith<IllegalArgumentException> { repo.setRating(dune, 0f) }
	}

	@Test
	fun mostRecentlyChangedComesFirstAndDetailsRefresh() = runTest {
		repo.toggleWatchlist(dune)
		repo.toggleWatchlist(sameIdShow)
		repo.toggleFavorite(dune.copy(posterPath = "/new.jpg"))
		val recent = repo.observeRecent().first()
		assertEquals("Dune", recent.first().title)
		assertEquals("/new.jpg", recent.first().posterPath)
	}

	@Test
	fun ratingMarksWatchedAndLeavesWatchlist() = runTest {
		repo.toggleWatchlist(dune)
		val change = repo.setRating(dune, 4f)
		assertTrue(change.after.isWatched)
		assertFalse(change.after.isWatchlist)
		assertTrue(change.watchedChanged && change.watchlistChanged && change.ratingChanged)
	}

	@Test
	fun removingRatingKeepsWatched() = runTest {
		repo.setRating(dune, 4f)
		val after = repo.clearRating(dune).after
		assertTrue(after.isWatched)
		assertNull(after.userRating)
	}

	@Test
	fun watchingRemovesFromWatchlist() = runTest {
		repo.toggleWatchlist(dune)
		val after = repo.toggleWatched(dune).after
		assertTrue(after.isWatched)
		assertFalse(after.isWatchlist)
	}

	@Test
	fun watchedTitleCanBeAddedBackToWatchlist() = runTest {
		repo.toggleWatched(dune)
		val after = repo.toggleWatchlist(dune).after
		assertTrue(after.isWatched && after.isWatchlist)
	}

	@Test
	fun unwatchingClearsRating() = runTest {
		repo.setRating(dune, 3.5f)
		val after = repo.toggleWatched(dune).after
		assertFalse(after.isWatched)
		assertNull(after.userRating)
	}

	@Test
	fun undoRestoresEverythingTheChangeTouched() = runTest {
		repo.toggleWatchlist(dune)
		val change = repo.setRating(dune, 5f)
		val restored = repo.restore(change).after
		assertTrue(restored.isWatchlist)
		assertFalse(restored.isWatched)
		assertNull(restored.userRating)
	}

	@Test
	fun undoOfFirstSaveLeavesNothingActive() = runTest {
		val change = repo.toggleFavorite(dune)
		assertFalse(repo.restore(change).after.isActive)
	}

	@Test
	fun emptyLibraryStats() = runTest {
		val stats = repo.observeStats().first()
		assertEquals(0, stats.watchedCount)
		assertNull(stats.averageRating)
	}

	@Test
	fun clearAllRemovesEverything() = runTest {
		repo.toggleFavorite(dune)
		repo.clearAll()
		assertNull(repo.observeSavedMedia(dune.id, dune.mediaType).first())
	}

	@Test
	fun changesAreWrittenToHistoryAndUndoTakesThemBack() = runTest {
		repo.toggleWatchlist(dune)
		val rated = repo.setRating(dune, 4f)
		assertEquals(listOf("rated", "watchlisted"), repo.observeActivity(10).first().map { it.kind })
		repo.restore(rated)
		assertEquals(listOf("watchlisted"), repo.observeActivity(10).first().map { it.kind })
	}

	@Test
	fun historyStartsOnceFromTheLibrary() = runTest {
		val plain = UserLibraryRepository(db.savedMediaDao(), now = { clock++ }) // no history yet
		plain.toggleFavorite(dune)
		plain.toggleWatched(sameIdShow)
		repo.startHistory()
		assertEquals(setOf("favorited", "watched"), repo.observeActivity(10).first().map { it.kind }.toSet())
		repo.startHistory()
		assertEquals(2, repo.observeActivity(10).first().size)
	}
}
