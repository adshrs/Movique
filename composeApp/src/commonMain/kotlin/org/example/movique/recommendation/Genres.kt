package org.example.movique.recommendation

import org.example.movique.data.local.MediaType

/**
 * TMDB uses different genre ids for movies and TV ("Action & Adventure" is one TV genre, two
 * movie genres). The engine works in one "canonical" (movie) id space so a favourite series and
 * a favourite film add to the same taste, and maps back when it asks TMDB for TV.
 */
internal object Genres {
	private val tvToCanonical = mapOf(
		10759 to listOf(28, 12),   // Action & Adventure
		10765 to listOf(878, 14),  // Sci-Fi & Fantasy
		10768 to listOf(10752)     // War & Politics
	)
	private val canonicalToTv = mapOf(28 to 10759, 12 to 10759, 878 to 10765, 14 to 10765, 10752 to 10768)

	private val movieIds = setOf(28, 12, 16, 35, 80, 99, 18, 10751, 14, 36, 27, 10402, 9648, 10749, 878, 10770, 53, 10752, 37)
	private val tvIds = setOf(10759, 16, 35, 80, 99, 18, 10751, 10762, 9648, 10763, 10764, 10765, 10766, 10767, 10768, 37)

	fun canonical(genreIds: List<Int>): List<Int> = genreIds.flatMap { tvToCanonical[it] ?: listOf(it) }.distinct()

	/** The id to send to Discover for [mediaType], or null when that kind has no such genre. */
	fun forDiscover(canonicalId: Int, mediaType: String): Int? =
		if (mediaType == MediaType.TV) (canonicalToTv[canonicalId] ?: canonicalId).takeIf { it in tvIds }
		else canonicalId.takeIf { it in movieIds }

	/** Every canonical genre, for picking something outside the user's usual taste. */
	val all: Set<Int> = movieIds + (tvIds - tvToCanonical.keys)

	val names: Map<Int, String> = mapOf(
		28 to "Action", 12 to "Adventure", 16 to "Animation", 35 to "Comedy", 80 to "Crime",
		99 to "Documentary", 18 to "Drama", 10751 to "Family", 14 to "Fantasy", 36 to "History",
		27 to "Horror", 10402 to "Music", 9648 to "Mystery", 10749 to "Romance", 878 to "Sci-Fi",
		10770 to "TV Movie", 53 to "Thriller", 10752 to "War", 37 to "Western", 10762 to "Kids",
		10763 to "News", 10764 to "Reality", 10766 to "Soap", 10767 to "Talk"
	)
}
