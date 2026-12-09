package org.example.movique.data.repository

import kotlinx.coroutines.flow.Flow
import org.example.movique.data.local.MediaKey
import org.example.movique.data.local.MediaSummary
import org.example.movique.data.local.NotInterested
import org.example.movique.data.local.NotInterestedDao
import kotlin.time.Clock

/** Marking titles "Not interested" and taking it back. Local only (Room). */
class NotInterestedRepository(private val dao: NotInterestedDao) {
	fun observeAll(): Flow<List<NotInterested>> = dao.observeAll()

	fun observeIsHidden(id: Int, mediaType: String): Flow<Boolean> = dao.observeIsHidden(id, mediaType)

	suspend fun keys(): Set<MediaKey> = dao.getAll().mapTo(HashSet()) { it.key }

	/** Marks [media]; returns the row so it can be put back exactly (undo after a restore). */
	suspend fun hide(media: MediaSummary): NotInterested {
		val row = NotInterested(
			id = media.id, mediaType = media.mediaType, title = media.title,
			posterPath = media.posterPath, backdropPath = media.backdropPath,
			releaseDate = media.releaseDate, markedAt = Clock.System.now().toEpochMilliseconds()
		)
		dao.upsert(row)
		return row
	}

	suspend fun put(row: NotInterested) = dao.upsert(row)

	suspend fun restore(id: Int, mediaType: String) = dao.delete(id, mediaType)
}
