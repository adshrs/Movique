package org.example.movique.data.repository

import org.example.movique.data.local.MediaSummary
import org.example.movique.data.local.MediaType
import org.example.movique.data.local.mediaSummaryOf
import org.example.movique.data.models.search.MultiSearchResponseModel
import org.example.movique.recommendation.FeedRows
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days

/**
 * Every TMDB list the app can show as a Home row or a full "View more" grid.
 * [id] is what the MediaListScreen route carries, so keep existing ids stable.
 */
enum class MediaFeed(
	val id: String,
	val path: String,
	/** Fixed media type of the list, or null when it mixes movies and TV (trending/all). */
	val mediaType: String?,
	/** Home section title, in the "Group - Detail" style of the existing rows. */
	val sectionTitle: String,
	/** Top bar title of the full list. */
	val screenTitle: String,
	/** For the personal rows: which row of the engine's feed this is (see FeedRows). */
	val personalRow: String? = null,
	/** Built on the device from the library rather than fetched as a TMDB list (but not by the engine). */
	private val local: Boolean = false
) {
	TRENDING_ALL("trending_this_week", "trending/all/week", null, "Trending - This Week", "Trending This Week"),
	TRENDING_MOVIES("trending_movies", "trending/movie/week", MediaType.MOVIE, "Trending - This Week", "Trending Movies"),
	TRENDING_TV("trending_tv", "trending/tv/week", MediaType.TV, "Trending - This Week", "Trending TV Series"),
	POPULAR_MOVIES("popular_movies", "movie/popular", MediaType.MOVIE, "Popular - Movies", "Popular Movies"),
	POPULAR_TV("popular_tv", "tv/popular", MediaType.TV, "Popular - TV Series", "Popular TV Series"),
	NOW_PLAYING("now_playing", "movie/now_playing", MediaType.MOVIE, "In Theaters - Now", "In Theaters Now"),
	// TMDB's movie/upcoming mixes in old re-releases, so this uses Discover from today on (see [requestParams]).
	UPCOMING("upcoming", "discover/movie", MediaType.MOVIE, "Coming Soon - Movies", "Coming Soon"),
	TOP_RATED_MOVIES("top_rated_movies", "movie/top_rated", MediaType.MOVIE, "Top Rated - Movies", "Top Rated Movies"),
	ON_THE_AIR("on_the_air", "tv/on_the_air", MediaType.TV, "On TV - This Week", "On TV This Week"),
	TOP_RATED_TV("top_rated_tv", "tv/top_rated", MediaType.TV, "Top Rated - TV Series", "Top Rated TV Series"),
	// Anime: TMDB has no anime list, so these are Discover queries for Japanese animation (see [requestParams]).
	ANIME_AIRING("anime_airing", "discover/tv", MediaType.TV, "Anime - Airing Now", "Anime Airing Now"),
	ANIME_POPULAR_TV("anime_popular_tv", "discover/tv", MediaType.TV, "Anime - Popular Series", "Popular Anime Series"),
	ANIME_POPULAR_MOVIES("anime_popular_movies", "discover/movie", MediaType.MOVIE, "Anime - Popular Movies", "Popular Anime Movies"),
	ANIME_TOP_RATED_TV("anime_top_rated_tv", "discover/tv", MediaType.TV, "Anime - Top Rated Series", "Top Rated Anime Series"),
	ANIME_TOP_RATED_MOVIES("anime_top_rated_movies", "discover/movie", MediaType.MOVIE, "Anime - Top Rated Movies", "Top Rated Anime Movies"),
	// Personal rows, built on the device by the recommendation engine, not TMDB lists. The titles
	// here are fallbacks; each build names its rows ("Because You Liked - Dune").
	RECOMMENDED("recommended", "", null, "Recommended - For You", "Recommended For You", FeedRows.TopPicks),
	BECAUSE_1("because_1", "", null, "Because You Liked", "Because You Liked", FeedRows.Because1),
	BECAUSE_2("because_2", "", null, "Because You Liked", "Because You Liked", FeedRows.Because2),
	MORE_GENRE("more_genre", "", null, "More - For You", "More For You", FeedRows.MoreGenre),
	SOMETHING_DIFFERENT("something_different", "", null, "Something Different", "Something Different", FeedRows.Different),
	// The next film of each franchise the user has started (see Franchises.upNext).
	CONTINUE_FRANCHISE("continue_franchise", "", MediaType.MOVIE, "Continue - Your Franchises", "Continue Your Franchises", local = true);

	val isMixed: Boolean get() = mediaType == null
	val isPersonal: Boolean get() = personalRow != null
	/** Made for this user on the device (engine rows and the franchise row): shown only once it has cards. */
	val isForUser: Boolean get() = isPersonal || local

	/** Extra query parameters, worked out at request time. */
	fun requestParams(): Map<String, String> = when (this) {
		UPCOMING -> mapOf(
			"primary_release_date.gte" to daysFromToday(0),
			"with_release_type" to "2|3", // theatrical releases
			"sort_by" to "popularity.desc"
		)
		ANIME_AIRING -> AnimeParams + mapOf(
			// An episode aired in the past week or airs in the next one.
			"air_date.gte" to daysFromToday(-7),
			"air_date.lte" to daysFromToday(7),
			"sort_by" to "popularity.desc"
		)
		ANIME_POPULAR_TV, ANIME_POPULAR_MOVIES -> AnimeParams + mapOf("sort_by" to "popularity.desc")
		ANIME_TOP_RATED_TV, ANIME_TOP_RATED_MOVIES -> AnimeParams + mapOf(
			"sort_by" to "vote_average.desc",
			"vote_count.gte" to "200" // enough votes that the rating means something
		)
		else -> emptyMap()
	}

	companion object {
		fun fromId(id: String): MediaFeed? = entries.firstOrNull { it.id == id }

		/** Animation (genre 16) originally in Japanese. */
		private val AnimeParams = mapOf("with_genres" to "16", "with_original_language" to "ja")

		/** The date [days] from today, yyyy-MM-dd (UTC), as TMDB's date filters take it. */
		private fun daysFromToday(days: Int): String = (Clock.System.now() + days.days).toString().take(10)
	}
}

/** The Home switch: which kind of titles the rows show. */
enum class HomeMode(val label: String, val feeds: List<MediaFeed>) {
	HOME(
		"Home",
		// Personal rows woven between the general ones, so Home isn't five personal rows and then the rest.
		listOf(
			MediaFeed.RECOMMENDED,
			MediaFeed.BECAUSE_1,
			MediaFeed.TRENDING_ALL,
			MediaFeed.MORE_GENRE,
			MediaFeed.CONTINUE_FRANCHISE,
			MediaFeed.POPULAR_MOVIES,
			MediaFeed.BECAUSE_2,
			MediaFeed.POPULAR_TV,
			MediaFeed.SOMETHING_DIFFERENT,
			MediaFeed.NOW_PLAYING,
			MediaFeed.ON_THE_AIR
		)
	),
	MOVIES(
		"Movies",
		listOf(MediaFeed.TRENDING_MOVIES, MediaFeed.POPULAR_MOVIES, MediaFeed.NOW_PLAYING, MediaFeed.TOP_RATED_MOVIES, MediaFeed.UPCOMING)
	),
	TV(
		"TV",
		listOf(MediaFeed.TRENDING_TV, MediaFeed.POPULAR_TV, MediaFeed.ON_THE_AIR, MediaFeed.TOP_RATED_TV)
	),
	ANIME(
		"Anime",
		listOf(
			MediaFeed.ANIME_AIRING,
			MediaFeed.ANIME_POPULAR_TV,
			MediaFeed.ANIME_POPULAR_MOVIES,
			MediaFeed.ANIME_TOP_RATED_TV,
			MediaFeed.ANIME_TOP_RATED_MOVIES
		)
	)
}

/**
 * One page of a feed, already turned into card-ready summaries. Personal rows carry their own
 * titles ([title] for Home, [screenTitle] for "View more"); null = the feed's fixed ones.
 */
data class FeedPage(
	val items: List<MediaSummary>,
	val totalPages: Int,
	val title: String? = null,
	val screenTitle: String? = null
)

internal fun MultiSearchResponseModel.toFeedPage(feed: MediaFeed) = toFeedPage(feed.mediaType)

/** [mediaType] is the list's fixed type, or null when it mixes movies and TV (each result says which). */
internal fun MultiSearchResponseModel.toFeedPage(mediaType: String?) = FeedPage(
	items = results
		.filter { mediaType != null || it.mediaType == MediaType.MOVIE || it.mediaType == MediaType.TV } // no people
		.mapNotNull {
			mediaSummaryOf(
				id = it.id,
				mediaType = mediaType ?: it.mediaType,
				title = it.title ?: it.name,
				posterPath = it.posterPath,
				backdropPath = it.backdropPath,
				overview = it.overview,
				releaseDate = it.releaseDate ?: it.firstAirDate,
				voteAverage = it.voteAverage,
				genreIds = it.genreIds,
				originalLanguage = it.originalLanguage
			)
		},
	totalPages = totalPages
)
