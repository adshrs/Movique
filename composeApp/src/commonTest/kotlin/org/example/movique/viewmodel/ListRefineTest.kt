package org.example.movique.viewmodel

import org.example.movique.data.local.MediaSummary
import org.example.movique.data.local.MediaType
import org.example.movique.data.repository.AnimeMode
import org.example.movique.data.repository.DiscoverKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** "View more" filters for lists TMDB can't filter, applied to the titles as they load. */
class ListRefineTest {
	private fun item(id: Int, type: String = MediaType.MOVIE, genres: List<Int> = emptyList(), lang: String? = "en", rating: Double? = 7.0, date: String? = "2015-01-01") =
		MediaSummary(id, type, "T$id", null, null, null, date, rating, genres, lang)

	private val actionMovie = item(1, genres = listOf(28, 12), rating = 7.8, date = "2019-04-26")
	private val animeShow = item(2, MediaType.TV, genres = listOf(16, 10759), lang = "ja", rating = 8.6, date = "2013-04-07") // TV Action & Adventure
	private val westernCartoon = item(3, genres = listOf(16, 35, 10751), rating = 6.5, date = "2004-11-05")
	private val koreanThriller = item(4, genres = listOf(53, 18), lang = "ko", rating = 8.5, date = "2019-05-30")
	private val noDetails = item(5, genres = emptyList(), lang = null, rating = 7.0, date = "2023-01-01") // e.g. a franchise "up next"
	private val items = listOf(actionMovie, animeShow, westernCartoon, koreanThriller, noDetails)

	private fun ids(refine: ListRefine, watched: Set<Pair<String, Int>> = emptySet()) = refineItems(items, refine, watched).map { it.id }

	@Test
	fun nothing_set_keeps_all() = assertEquals(listOf(1, 2, 3, 4, 5), ids(ListRefine()))

	@Test
	fun tv_genres_count_as_their_film_genres() {
		// The anime show is TV "Action & Adventure" (10759): it counts as Action.
		assertEquals(listOf(1, 2), ids(ListRefine(genres = setOf(28))))
	}

	@Test
	fun anime_modes() {
		assertEquals(listOf(2), ids(ListRefine(anime = AnimeMode.ONLY)))
		assertEquals(listOf(1, 3, 4, 5), ids(ListRefine(anime = AnimeMode.HIDE)))
	}

	@Test
	fun kind_rating_decade_language() {
		assertEquals(listOf(2), ids(ListRefine(kind = DiscoverKind.TV)))
		assertEquals(listOf(2, 4), ids(ListRefine(minRating = 8)))
		assertEquals(listOf(1, 2, 4), ids(ListRefine(decade = 2010, minRating = 7)))
		assertEquals(listOf(4), ids(ListRefine(language = "ko")))
	}

	@Test
	fun hide_watched() = assertEquals(listOf(2, 3, 4, 5), ids(ListRefine(hideWatched = true), watched = setOf(MediaType.MOVIE to 1)))

	@Test
	fun counts_what_is_set() {
		assertEquals(0, ListRefine().count)
		assertEquals(3, ListRefine(genres = setOf(28, 12), minRating = 7, hideWatched = true).count)
	}

	@Test
	fun options_offer_only_what_the_titles_have() {
		val options = refineOptions(items)
		assertTrue(options.hasDetails)
		assertTrue(options.hasAnime)
		// Action, Adventure and Animation are on two titles each, so they lead.
		assertEquals(setOf(28, 12, 16), options.genres.take(3).toSet())
		assertEquals(listOf(2020, 2010, 2000), options.decades)
		assertEquals("en", options.languages.first())
	}

	@Test
	fun lists_without_genres_offer_no_genre_chips() {
		val options = refineOptions(listOf(noDetails))
		assertFalse(options.hasDetails)
		assertEquals(emptyList(), options.genres)
		assertFalse(options.hasAnime)
	}

	@Test
	fun sorts_without_counting_as_a_filter() {
		val list = listOf(
			item(1, rating = 6.0, date = "2010-05-01").copy(title = "Bravo"),
			item(2, rating = 8.5, date = null).copy(title = "alpha"),
			item(3, rating = 7.0, date = "2020-01-01").copy(title = "Charlie")
		)
		fun sorted(sort: ListSort) = refineItems(list, ListRefine(sort = sort), emptySet()).map { it.id }
		assertEquals(listOf(1, 2, 3), sorted(ListSort.DEFAULT))
		assertEquals(listOf(2, 3, 1), sorted(ListSort.RATING))
		assertEquals(listOf(3, 1, 2), sorted(ListSort.NEWEST))
		assertEquals(listOf(1, 3, 2), sorted(ListSort.OLDEST))
		assertEquals(listOf(2, 1, 3), sorted(ListSort.TITLE))
		assertEquals(0, ListRefine(sort = ListSort.RATING).count)
		assertFalse(ListRefine(sort = ListSort.RATING).isDefault)
	}
}
