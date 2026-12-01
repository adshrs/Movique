package org.example.movique.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.example.movique.data.local.LibraryStats
import org.example.movique.data.local.MediaSummary
import org.example.movique.data.local.SavedMedia
import org.example.movique.data.local.SavedMediaDao
import kotlin.time.Clock

/**
 * The user's library (favorites, watched, watchlist, ratings). ViewModels use this, never the DAO.
 * Every change refreshes the stored TMDB fields and bumps updatedAt.
 */
class UserLibraryRepository(
	private val dao: SavedMediaDao,
	private val now: () -> Long = { Clock.System.now().toEpochMilliseconds() }
) {
	// Read-modify-write must not interleave (e.g. two quick taps on different buttons).
	private val writeLock = Mutex()

	fun observeSavedMedia(id: Int, mediaType: String): Flow<SavedMedia?> = dao.observe(id, mediaType)
	fun observeFavorites(): Flow<List<SavedMedia>> = dao.observeFavorites()
	fun observeWatched(): Flow<List<SavedMedia>> = dao.observeWatched()
	fun observeWatchlist(): Flow<List<SavedMedia>> = dao.observeWatchlist()
	fun observeAll(): Flow<List<SavedMedia>> = dao.observeAll()
	fun observeRecent(limit: Int = 5): Flow<List<SavedMedia>> = dao.observeRecent(limit)
	fun observeStats(): Flow<LibraryStats> = dao.observeStats()

	/** Each toggle returns the new state of that flag, e.g. for "Added to Watchlist" / "Removed…". */
	suspend fun toggleFavorite(media: MediaSummary): Boolean =
		update(media) { it.copy(isFavorite = !it.isFavorite) }.isFavorite

	suspend fun toggleWatched(media: MediaSummary): Boolean =
		update(media) { it.copy(isWatched = !it.isWatched) }.isWatched

	suspend fun toggleWatchlist(media: MediaSummary): Boolean =
		update(media) { it.copy(isWatchlist = !it.isWatchlist) }.isWatchlist

	/** [rating] must be 0.5–5.0 in 0.5 steps; null removes the rating. */
	suspend fun setRating(media: MediaSummary, rating: Float?) {
		require(rating == null || (rating in 0.5f..5f && (rating * 2) % 1f == 0f)) {
			"Rating must be between 0.5 and 5.0 in 0.5 steps, was $rating"
		}
		update(media) { it.copy(userRating = rating) }
	}

	suspend fun clearRating(media: MediaSummary) = setRating(media, null)

	/** Settings → "Clear saved data". */
	suspend fun clearAll() = writeLock.withLock { dao.deleteAll() }

	private suspend fun update(media: MediaSummary, change: (SavedMedia) -> SavedMedia): SavedMedia =
		writeLock.withLock {
			val current = dao.get(media.id, media.mediaType) ?: media.toNewRow()
			val updated = change(current.withDetailsFrom(media)).copy(updatedAt = now())
			dao.upsert(updated)
			updated
		}

	private fun MediaSummary.toNewRow() = SavedMedia(
		id = id, mediaType = mediaType, title = title, posterPath = posterPath,
		backdropPath = backdropPath, overview = overview, releaseDate = releaseDate,
		voteAverage = voteAverage, updatedAt = 0L
	)

	private fun SavedMedia.withDetailsFrom(media: MediaSummary) = copy(
		title = media.title, posterPath = media.posterPath, backdropPath = media.backdropPath,
		overview = media.overview, releaseDate = media.releaseDate, voteAverage = media.voteAverage
	)
}
