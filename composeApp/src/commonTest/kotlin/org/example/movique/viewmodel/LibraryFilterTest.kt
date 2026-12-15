package org.example.movique.viewmodel

import org.example.movique.data.local.MediaType
import org.example.movique.data.local.SavedMedia
import org.example.movique.data.repository.AnimeMode
import org.example.movique.data.repository.DiscoverKind
import org.example.movique.data.repository.Mood
import org.example.movique.data.repository.RuntimeBand
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The Library's filters and chip counts, on titles already on the phone. */
class LibraryFilterTest {
	private fun saved(id: Int, type: String = MediaType.MOVIE, title: String = "T$id", date: String? = "2010-01-01", rating: Double? = 7.0, watched: Boolean = true) =
		SavedMedia(id, type, title, null, null, null, date, rating, isFavorite = true, isWatched = watched, updatedAt = 0L)

	// Spirited Away-ish, a Naruto-ish show, a crime drama, a comedy
	private val ghibli = saved(1, date = "2001-07-20", rating = 8.5)
	private val naruto = saved(2, MediaType.TV, date = "2002-10-03", rating = 8.4)
	private val heist = saved(3, date = "2010-05-01", rating = 7.5)
	private val comedy = saved(4, date = "1995-01-01", rating = 6.0, watched = false)
	private val noFacts = saved(5, date = "2020-01-01", rating = 9.0)
	private val items = listOf(ghibli, naruto, heist, comedy, noFacts)

	private val facts = mapOf(
		ghibli.key to TitleFacts(listOf(16, 10751, 14), runtime = 125, language = "ja", anime = true, rating = 8.5),
		naruto.key to TitleFacts(listOf(16, 28, 12), runtime = 24, language = "ja", anime = true, rating = 8.4),
		heist.key to TitleFacts(listOf(80, 53), keywords = listOf(10051), runtime = 130, language = "en", rating = 7.5),
		// Saved at 6.0, re-fetched since at 7.1: the fresh rating counts.
		comedy.key to TitleFacts(listOf(35), runtime = 90, language = "en", rating = 7.1)
	)

	private fun ids(filter: LibraryFilter, mine: Map<TitleKey, Boolean> = emptyMap(), hideWatched: Boolean = true) =
		filterLibrary(items, filter, facts, mine, hideWatched).map { it.id }

	@Test
	fun no_filter_keeps_everything_in_order() = assertEquals(listOf(1, 2, 3, 4, 5), ids(LibraryFilter()))

	@Test
	fun kind() = assertEquals(listOf(2), ids(LibraryFilter(kind = DiscoverKind.TV)))

	@Test
	fun anime_modes() {
		assertEquals(listOf(1, 2), ids(LibraryFilter(anime = AnimeMode.ONLY)))
		assertEquals(listOf(3, 4, 5), ids(LibraryFilter(anime = AnimeMode.HIDE)))
	}

	@Test
	fun genres_must_all_match() {
		assertEquals(listOf(1, 2), ids(LibraryFilter(genres = setOf(16))))
		assertEquals(listOf(1), ids(LibraryFilter(genres = setOf(16, 14))))
	}

	@Test
	fun decade() = assertEquals(listOf(1, 2), ids(LibraryFilter(decade = 2000)))

	@Test
	fun rating_uses_the_fresh_rating() {
		assertEquals(listOf(1, 2, 3, 4, 5), ids(LibraryFilter(minRating = 7)))
		assertEquals(listOf(1, 2, 5), ids(LibraryFilter(minRating = 8)))
	}

	@Test
	fun length_uses_episode_length_for_tv() {
		assertEquals(listOf(2, 4), ids(LibraryFilter(runtime = RuntimeBand.SHORT)))
		assertEquals(listOf(1, 3), ids(LibraryFilter(runtime = RuntimeBand.STANDARD)))
		assertEquals(emptyList(), ids(LibraryFilter(runtime = RuntimeBand.LONG)))
	}

	@Test
	fun language() = assertEquals(listOf(1, 2), ids(LibraryFilter(language = "ja")))

	@Test
	fun moods() {
		assertEquals(listOf(3), ids(LibraryFilter(mood = Mood.HEISTS)))
		assertEquals(listOf(1, 2), ids(LibraryFilter(mood = Mood.ANIME)))
		assertEquals(listOf(1, 2, 4), ids(LibraryFilter(mood = Mood.COSY))) // any Animation without horror or crime, as in Search
	}

	@Test
	fun services_keep_only_known_yes() {
		val mine = mapOf(ghibli.key to true, naruto.key to false) // the rest unknown (unchecked or failed)
		assertEquals(listOf(1), ids(LibraryFilter(onMyServices = true), mine))
	}

	@Test
	fun hide_watched_except_on_the_watched_tab() {
		assertEquals(listOf(4), ids(LibraryFilter(hideWatched = true)))
		assertEquals(listOf(1, 2, 3, 4, 5), ids(LibraryFilter(hideWatched = true), hideWatched = false))
	}

	@Test
	fun sorts() {
		assertEquals(listOf(5, 1, 2, 3, 4), ids(LibraryFilter(sort = LibrarySort.RATING)))
		assertEquals(listOf(5, 3, 2, 1, 4), ids(LibraryFilter(sort = LibrarySort.NEWEST)))
		assertEquals(listOf(4, 1, 2, 3, 5), ids(LibraryFilter(sort = LibrarySort.OLDEST)))
	}

	@Test
	fun clearing_filters_keeps_the_sort() {
		val filter = LibraryFilter(sort = LibrarySort.TITLE, genres = setOf(16), hideWatched = true)
		val cleared = LibraryFilter(sort = filter.sort)
		assertEquals(0, cleared.count)
		assertEquals(LibrarySort.TITLE, cleared.sort)
		assertEquals(2, filter.count)
	}

	@Test
	fun facets_count_what_the_titles_have() {
		val f = libraryFacets(items, facts)
		assertEquals(2, f.anime)
		assertEquals(2 to 2, f.genres.first().let { (id, n) -> (if (id == 16) 2 else 0) to n }) // Animation leads
		assertEquals(listOf("ja" to 2, "en" to 2), f.languages)
		assertEquals(mapOf(RuntimeBand.SHORT to 2, RuntimeBand.STANDARD to 2, RuntimeBand.LONG to 0), f.runtimes)
		assertEquals(mapOf(6 to 5, 7 to 5, 8 to 3), f.ratings)
		assertTrue(f.moods.none { it.second == 0 })
		assertEquals(1, f.moods.first { it.first == Mood.HEISTS }.second)
	}

	@Test
	fun facets_are_per_tab() {
		val watchlistOnly = libraryFacets(listOf(comedy), facts)
		assertEquals(0, watchlistOnly.anime)
		assertEquals(listOf(35 to 1), watchlistOnly.genres)
	}
}
