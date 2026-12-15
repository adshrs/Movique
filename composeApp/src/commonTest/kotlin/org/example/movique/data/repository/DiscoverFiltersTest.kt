package org.example.movique.data.repository

import org.example.movique.data.local.MediaType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The Discover queries the Search filters turn into, and the mood rules used on the phone. */
class DiscoverFiltersTest {
	private val context = DiscoverContext(region = "AU", providers = listOf(8, 337), people = listOf(500))

	private fun DiscoverFilters.movie() = params(MediaType.MOVIE, context, ascending = false, minVotes = null)
	private fun DiscoverFilters.tv() = params(MediaType.TV, context, ascending = false, minVotes = null)

	@Test
	fun picked_genres_must_all_match() {
		assertEquals("28,35", DiscoverFilters(genres = listOf(28, 35)).movie()!!["with_genres"])
	}

	@Test
	fun a_mood_alone_sends_its_genres_as_any_of() {
		val params = DiscoverFilters(mood = Mood.FEEL_GOOD).movie()!!
		assertEquals("35|10751|10749|10402", params["with_genres"])
		assertEquals("27,53,10752,80", params["without_genres"])
	}

	@Test
	fun only_anime_requires_animation_and_japanese() {
		val params = DiscoverFilters(anime = AnimeMode.ONLY).tv()!!
		assertEquals("16", params["with_genres"])
		assertEquals("ja", params["with_original_language"])
	}

	@Test
	fun only_anime_in_another_language_cannot_match() {
		assertNull(DiscoverFilters(anime = AnimeMode.ONLY, language = "ko").movie())
	}

	@Test
	fun hide_anime_drops_the_anime_keyword() {
		assertEquals("$AnimeKeyword", DiscoverFilters(anime = AnimeMode.HIDE).movie()!!["without_keywords"])
	}

	@Test
	fun hide_anime_with_the_anime_mood_cannot_match() {
		assertNull(DiscoverFilters(anime = AnimeMode.HIDE, mood = Mood.ANIME).movie())
	}

	@Test
	fun a_genre_tv_does_not_have_rules_tv_out() {
		assertNull(DiscoverFilters(genres = listOf(27)).tv()) // no Horror genre on TV
	}

	@Test
	fun people_filters_are_films_only() {
		assertNull(DiscoverFilters(byFollowed = true).tv())
		assertEquals("500", DiscoverFilters(byFollowed = true).movie()!!["with_people"])
	}

	@Test
	fun services_send_region_and_providers() {
		val params = DiscoverFilters(onMyServices = true).movie()!!
		assertEquals("8|337", params["with_watch_providers"])
		assertEquals("AU", params["watch_region"])
	}

	@Test
	fun length_bands_are_sent_without_overlap() {
		val short = DiscoverFilters(runtime = RuntimeBand.SHORT).movie()!!
		val standard = DiscoverFilters(runtime = RuntimeBand.STANDARD).movie()!!
		assertEquals("94", short["with_runtime.lte"])
		assertEquals("95", standard["with_runtime.gte"])
	}

	@Test
	fun every_length_belongs_to_exactly_one_band() {
		for (type in listOf(MediaType.MOVIE, MediaType.TV)) {
			for (minutes in 1..600) {
				assertEquals(1, RuntimeBand.entries.count { it.fits(minutes, type) }, "$minutes min ($type)")
			}
		}
	}

	@Test
	fun the_strictest_rating_floor_wins() {
		// Feel-good's own floor is 6.8; asking for 8+ raises it.
		assertEquals("8.0", DiscoverFilters(mood = Mood.FEEL_GOOD, minRating = 8).movie()!!["vote_average.gte"])
		assertEquals("6.8", DiscoverFilters(mood = Mood.FEEL_GOOD, minRating = 6).movie()!!["vote_average.gte"])
	}

	@Test
	fun mood_matches_like_discover() {
		val cosyComedy = Mood.COSY.matches(MediaType.MOVIE, genres = listOf(35), keywords = emptyList(), runtimeMinutes = 100, language = "en", rating = 7.0)
		val scaryComedy = Mood.COSY.matches(MediaType.MOVIE, genres = listOf(35, 27), keywords = emptyList(), runtimeMinutes = 100, language = "en", rating = 7.0)
		val lowRated = Mood.COSY.matches(MediaType.MOVIE, genres = listOf(35), keywords = emptyList(), runtimeMinutes = 100, language = "en", rating = 5.0)
		assertTrue(cosyComedy)
		assertFalse(scaryComedy) // Horror is ruled out
		assertFalse(lowRated)
	}

	@Test
	fun keyword_moods_need_the_keyword() {
		assertTrue(Mood.HEISTS.matches(MediaType.MOVIE, listOf(80), listOf(10051), 120, "en", 7.5))
		assertFalse(Mood.HEISTS.matches(MediaType.MOVIE, listOf(80), emptyList(), 120, "en", 7.5))
	}

	@Test
	fun the_epic_mood_needs_a_long_film() {
		assertTrue(Mood.EPIC.matches(MediaType.MOVIE, listOf(14), emptyList(), 150, "en", 7.5))
		assertFalse(Mood.EPIC.matches(MediaType.MOVIE, listOf(14), emptyList(), 139, "en", 7.5))
		assertFalse(Mood.EPIC.matches(MediaType.MOVIE, listOf(14), emptyList(), null, "en", 7.5))
	}

	@Test
	fun anime_is_japanese_animation() {
		assertTrue(isAnime(listOf(16, 10759), "ja"))
		assertFalse(isAnime(listOf(16), "en"))
		assertFalse(isAnime(listOf(18), "ja"))
	}

	@Test
	fun languages_have_names() {
		assertEquals("Japanese", languageName("ja"))
		assertEquals("Cantonese", languageName("cn"))
		assertEquals("XX", languageName("xx"))
	}

	@Test
	fun filters_survive_the_trip_through_navigation() {
		val filters = DiscoverFilters(
			kind = DiscoverKind.TV, genres = listOf(18, 80), fromYear = 2000, minRating = 7,
			runtime = RuntimeBand.LONG, language = "ko", mood = Mood.EDGE_OF_SEAT, anime = AnimeMode.HIDE, hideWatched = true
		)
		assertEquals(filters, DiscoverFilters.decode(filters.encode()))
	}
}
