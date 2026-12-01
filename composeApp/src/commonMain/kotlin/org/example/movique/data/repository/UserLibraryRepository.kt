package org.example.movique.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.example.movique.data.local.LibraryChange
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

	/*
	 * Library rules, applied here so every screen follows them:
	 *  1. Rating a title marks it Watched.        (Removing a rating leaves Watched as is.)
	 *  2. Marking a title Watched removes it from the Watchlist.
	 *     (Adding a watched title to the Watchlist afterwards is allowed, e.g. to rewatch it.)
	 *  3. Unmarking Watched also clears the rating, so a rated title is always a watched one.
	 *
	 * Every change returns a [LibraryChange] with the state before and after, for the snackbar
	 * text and for Undo ([restore]).
	 */

	suspend fun toggleFavorite(media: MediaSummary): LibraryChange =
		update(media) { it.copy(isFavorite = !it.isFavorite) }

	suspend fun toggleWatched(media: MediaSummary): LibraryChange =
		update(media) { if (it.isWatched) it.markedUnwatched() else it.markedWatched() }

	suspend fun toggleWatchlist(media: MediaSummary): LibraryChange =
		update(media) { it.copy(isWatchlist = !it.isWatchlist) }

	/** [rating] must be 0.5–5.0 in 0.5 steps; null removes the rating. */
	suspend fun setRating(media: MediaSummary, rating: Float?): LibraryChange {
		require(rating == null || (rating in 0.5f..5f && (rating * 2) % 1f == 0f)) {
			"Rating must be between 0.5 and 5.0 in 0.5 steps, was $rating"
		}
		return update(media) {
			if (rating == null) it.copy(userRating = null) else it.markedWatched().copy(userRating = rating)
		}
	}

	suspend fun clearRating(media: MediaSummary): LibraryChange = setRating(media, null)

	/** Undo: puts back the flags and rating from before [change] (a title that wasn't saved becomes cleared). */
	suspend fun restore(change: LibraryChange): LibraryChange {
		val before = change.before
		return update(change.after.toSummary()) {
			it.copy(
				isFavorite = before?.isFavorite ?: false,
				isWatched = before?.isWatched ?: false,
				isWatchlist = before?.isWatchlist ?: false,
				userRating = before?.userRating
			)
		}
	}

	private fun SavedMedia.markedWatched() =
		if (isWatched) this else copy(isWatched = true, isWatchlist = false)

	private fun SavedMedia.markedUnwatched() = copy(isWatched = false, userRating = null)

	/** Settings → "Clear saved data". */
	suspend fun clearAll() = writeLock.withLock { dao.deleteAll() }

	private suspend fun update(media: MediaSummary, change: (SavedMedia) -> SavedMedia): LibraryChange =
		writeLock.withLock {
			val existing = dao.get(media.id, media.mediaType)
			val current = existing ?: media.toNewRow()
			val updated = change(current.withDetailsFrom(media)).copy(updatedAt = now())
			dao.upsert(updated)
			LibraryChange(before = existing, after = updated)
		}

	private fun SavedMedia.toSummary() = MediaSummary(
		id = id, mediaType = mediaType, title = title, posterPath = posterPath,
		backdropPath = backdropPath, overview = overview, releaseDate = releaseDate, voteAverage = voteAverage
	)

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
