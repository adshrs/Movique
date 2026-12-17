package org.example.movique.viewmodel

import org.example.movique.data.local.MediaMetadata
import org.example.movique.data.local.MediaType
import org.example.movique.data.local.SavedMedia
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ProfileStatsTest {
	private fun title(
		id: Int, type: String = MediaType.MOVIE, watched: Boolean = false, watchlist: Boolean = false,
		favorite: Boolean = false, rating: Float? = null, date: String? = null, updatedAt: Long = id.toLong()
	) = SavedMedia(
		id = id, mediaType = type, title = "T$id", posterPath = null, backdropPath = null, overview = null,
		releaseDate = date, voteAverage = null, isFavorite = favorite, isWatched = watched, isWatchlist = watchlist,
		userRating = rating, updatedAt = updatedAt
	)

	private fun meta(id: Int, type: String = MediaType.MOVIE, genres: String = "", year: Int? = null, runtime: Int? = null) =
		MediaMetadata(id, type, genres, "", null, null, year, runtime, null, null, null, 0)

	@Test
	fun emptyLibraryHasNoNumbers() {
		val p = buildProfile(null, emptyList(), emptyList(), 0)
		assertEquals(0, p.stats.watched)
		assertNull(p.stats.averageRating)
		assertTrue(p.taste.isEmpty)
		assertTrue(p.recent.isEmpty())
		assertTrue(p.loaded)
	}

	@Test
	fun clearedRowsAreLeftOut() {
		val cleared = title(1) // nothing set: a sync tombstone
		val p = buildProfile(null, listOf(cleared, title(2, watchlist = true)), emptyList(), 0)
		assertEquals(1, p.stats.watchlist)
		assertEquals(listOf(2), p.recent.map { it.id })
	}

	@Test
	fun countsHoursGenresDecadesAndStars() {
		val all = listOf(
			title(1, watched = true, rating = 4.5f),
			title(2, watched = true, rating = 3f, favorite = true),
			title(3, type = MediaType.TV, watched = true, date = "2015-03-01"),
			title(4, watchlist = true)
		)
		val meta = listOf(
			meta(1, genres = "28,18", year = 1999, runtime = 136),
			meta(2, genres = "18", year = 2008, runtime = 152),
			// TV runtime is one episode's: not counted in the hours. 10759 (Action & Adventure) maps to Action.
			meta(3, MediaType.TV, genres = "10759", runtime = 45)
		)
		val p = buildProfile("Ada", all, meta, 2)
		assertEquals(3, p.stats.watched)
		assertEquals(1, p.stats.watchlist)
		assertEquals(1, p.stats.favorites)
		assertEquals(2, p.stats.rated)
		assertEquals(3.75, p.stats.averageRating)
		assertEquals(136 + 152, p.stats.movieMinutes)
		assertEquals(2, p.taste.movies)
		assertEquals(1, p.taste.shows)
		assertEquals("Action" to 2, p.taste.genres.first { it.first == "Action" })
		assertEquals("Drama" to 2, p.taste.genres.first { it.first == "Drama" })
		// The show has no metadata year: its release date is used.
		assertEquals(listOf(1990 to 1, 2000 to 1, 2010 to 1), p.taste.decades)
		// 4.5 rounds up to 5 stars; 3 stays 3.
		assertEquals(listOf(0, 0, 1, 0, 1), p.taste.ratings)
		assertEquals(listOf(4, 3, 2, 1), p.recent.map { it.id })
		// 4.5★ counts as a favorite even unhearted; highest rated first.
		assertEquals(listOf(1, 2), p.favorites.map { it.id })
		assertEquals(2, p.followingCount)
	}
}
