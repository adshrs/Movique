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
		repo = UserLibraryRepository(db.savedMediaDao(), now = { clock++ })
	}

	@AfterTest
	fun tearDown() = db.close()

	@Test
	fun togglesAreIndependentAndReturnNewState() = runTest {
		assertTrue(repo.toggleFavorite(dune))
		assertTrue(repo.toggleWatched(dune))
		val saved = repo.observeSavedMedia(dune.id, dune.mediaType).first()!!
		assertTrue(saved.isFavorite && saved.isWatched && !saved.isWatchlist)
		assertFalse(repo.toggleFavorite(dune))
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
		repo.toggleWatched(dune)
		val stats = repo.observeStats().first()
		assertEquals(2, stats.ratedCount)
		assertEquals(4.0, stats.averageRating)
		assertEquals(1, stats.watchedCount)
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
}
