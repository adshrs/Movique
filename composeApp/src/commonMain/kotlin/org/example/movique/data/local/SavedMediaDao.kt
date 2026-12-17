package org.example.movique.data.local

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import kotlinx.coroutines.flow.Flow

/** "Active" = at least one flag set or rated; cleared rows are kept for sync but never shown. */
private const val ACTIVE = "(isFavorite = 1 OR isWatched = 1 OR isWatchlist = 1 OR userRating IS NOT NULL)"

@Dao
interface SavedMediaDao {
	@Upsert
	suspend fun upsert(media: SavedMedia)

	@Query("SELECT * FROM saved_media WHERE id = :id AND mediaType = :mediaType")
	suspend fun get(id: Int, mediaType: String): SavedMedia?

	@Query("SELECT * FROM saved_media WHERE id = :id AND mediaType = :mediaType")
	fun observe(id: Int, mediaType: String): Flow<SavedMedia?>

	@Query("SELECT * FROM saved_media WHERE isFavorite = 1 ORDER BY updatedAt DESC")
	fun observeFavorites(): Flow<List<SavedMedia>>

	@Query("SELECT * FROM saved_media WHERE isWatched = 1 ORDER BY updatedAt DESC")
	fun observeWatched(): Flow<List<SavedMedia>>

	@Query("SELECT * FROM saved_media WHERE isWatchlist = 1 ORDER BY updatedAt DESC")
	fun observeWatchlist(): Flow<List<SavedMedia>>

	@Query("SELECT * FROM saved_media WHERE $ACTIVE ORDER BY updatedAt DESC")
	fun observeAll(): Flow<List<SavedMedia>>

	/** Every title in the library (not cleared rows). */
	@Query("SELECT * FROM saved_media WHERE $ACTIVE")
	suspend fun getActive(): List<SavedMedia>

	@Query("SELECT * FROM saved_media WHERE $ACTIVE ORDER BY updatedAt DESC LIMIT :limit")
	fun observeRecent(limit: Int): Flow<List<SavedMedia>>

	@Query(
		"""
		SELECT
			COALESCE(SUM(isFavorite), 0) AS favoriteCount,
			COALESCE(SUM(isWatched), 0) AS watchedCount,
			COALESCE(SUM(isWatchlist), 0) AS watchlistCount,
			COUNT(userRating) AS ratedCount,
			AVG(userRating) AS averageRating
		FROM saved_media
		"""
	)
	fun observeStats(): Flow<LibraryStats>

	@Query("DELETE FROM saved_media")
	suspend fun deleteAll()
}
