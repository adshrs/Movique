package org.example.movique.data.local

import androidx.room3.Entity

/**
 * One title in the user's library. The flags and rating are independent: a title can be
 * Watched and Favorite at the same time.
 *
 * Keyed by (id, mediaType) because TMDB ids are only unique per media type.
 *
 * Rows are never deleted when everything is switched off; they stay as "cleared" rows with a fresh
 * [updatedAt]. That keeps a record of removals for a future cloud sync. Queries skip cleared rows.
 */
@Entity(tableName = "saved_media", primaryKeys = ["id", "mediaType"])
data class SavedMedia(
	val id: Int,                       // TMDB id
	val mediaType: String,             // MediaType.MOVIE or MediaType.TV
	val title: String,
	val posterPath: String?,
	val backdropPath: String?,
	val overview: String?,
	val releaseDate: String?,          // yyyy-MM-dd or null
	val voteAverage: Double?,          // TMDB average, for display
	val isFavorite: Boolean = false,
	val isWatched: Boolean = false,
	val isWatchlist: Boolean = false,
	val userRating: Float? = null,     // 0.5 – 5.0 in 0.5 steps, null = not rated
	val updatedAt: Long                // epoch millis, set by UserLibraryRepository
) {
	val isActive: Boolean get() = isFavorite || isWatched || isWatchlist || userRating != null
}

object MediaType {
	const val MOVIE = "movie"
	const val TV = "tv"
}

/** The TMDB fields copied into [SavedMedia] when a title is first saved (and refreshed on every change). */
data class MediaSummary(
	val id: Int,
	val mediaType: String,
	val title: String,
	val posterPath: String?,
	val backdropPath: String?,
	val overview: String?,
	val releaseDate: String?,
	val voteAverage: Double?,
	/** TMDB genre ids as the list gave them (TV ids for shows); empty when the source has none. */
	val genreIds: List<Int> = emptyList(),
	/** Original language (ISO 639-1), when the source gives it. */
	val originalLanguage: String? = null
)

/** Numbers for the Profile screen. */
data class LibraryStats(
	val favoriteCount: Int,
	val watchedCount: Int,
	val watchlistCount: Int,
	val ratedCount: Int,
	val averageRating: Double?         // null when nothing is rated
)

/** Result of one library action: the row before (null if the title was never saved) and after. */
data class LibraryChange(val before: SavedMedia?, val after: SavedMedia) {
	val favoriteChanged get() = (before?.isFavorite == true) != after.isFavorite
	val watchedChanged get() = (before?.isWatched == true) != after.isWatched
	val watchlistChanged get() = (before?.isWatchlist == true) != after.isWatchlist
	val ratingChanged get() = before?.userRating != after.userRating
	val hasChanges get() = favoriteChanged || watchedChanged || watchlistChanged || ratingChanged
}
