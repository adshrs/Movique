package org.example.movique

import kotlinx.serialization.Serializable

/**
 * [posterPath], [backdropPath] and [heroKey] come from the card that was tapped: they let the details
 * screen draw its header immediately (before the full details load) so the poster can fly in.
 */
@Serializable
data class MediaDetailsScreen(
	val mediaId: Int,
	val mediaType: String,
	val posterPath: String? = null,
	val backdropPath: String? = null,
	val heroKey: String? = null
)

/**
 * A "View more" grid: the feed [category], or, when [similarId] is set, the titles similar to
 * that one ([similarType] "movie" or "tv", [similarTitle] for the top bar, [similarList] the
 * TMDB list the details row showed: "recommendations" or "similar").
 */
@Serializable
data class MediaListScreen(
	val category: String,
	val similarId: Int = 0,
	val similarType: String = "",
	val similarTitle: String = "",
	val similarList: String = "recommendations",
	/** A Discover search ([DiscoverFilters] as JSON) to list instead; [category] is then ignored. */
	val discover: String = "",
	val discoverTitle: String = ""
)

@Serializable
object SplashScreen

@Serializable
object HomeScreen

@Serializable
object SearchScreen

@Serializable
object FavoritesScreen

@Serializable
object ProfileScreen

@Serializable
object SettingsScreen
@Serializable
object AboutScreen
/** Random Pick; [filters] ([DiscoverFilters] as JSON) when opened by "Surprise me" on Search. */
@Serializable
data class RandomPickScreen(val filters: String = "")
@Serializable
object YourTasteScreen
@Serializable
object ComingSoonScreen

@Serializable
object NotInterestedScreen

@Serializable
object FranchisesScreen

/** One franchise; [name] and [posterPath] let the page draw its header before it loads. */
@Serializable
data class FranchiseScreen(
	val id: Int,
	val name: String,
	val posterPath: String? = null,
	val heroKey: String? = null
)

/** Recent activity: the history of what the user did to titles. */
@Serializable
object ActivityScreen

/** Actors and directors the user follows: their new releases, and the people themselves. */
@Serializable
object FollowingScreen

/** One person; [name] and [profilePath] let the page draw its header before it loads. */
@Serializable
data class PersonScreen(
	val id: Int,
	val name: String,
	val profilePath: String? = null
)
