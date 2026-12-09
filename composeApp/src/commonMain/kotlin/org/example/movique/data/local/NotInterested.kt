package org.example.movique.data.local

import androidx.room3.Dao
import androidx.room3.Entity
import androidx.room3.Query
import androidx.room3.Upsert
import kotlinx.coroutines.flow.Flow

/**
 * A title the user said they're not interested in. It's left out of their personal places
 * (recommendation rows, Coming Soon "For you", Random Pick Discover) and counts as a small dislike
 * in the taste profile. Search and general lists still show it. Enough is kept to list it on the
 * Not Interested screen offline.
 */
@Entity(tableName = "not_interested", primaryKeys = ["id", "mediaType"])
data class NotInterested(
	val id: Int,
	val mediaType: String,
	val title: String,
	val posterPath: String?,
	val backdropPath: String?,
	val releaseDate: String?,
	val markedAt: Long
) {
	val key: MediaKey get() = MediaKey(id, mediaType)
}

@Dao
interface NotInterestedDao {
	@Query("SELECT * FROM not_interested ORDER BY markedAt DESC")
	fun observeAll(): Flow<List<NotInterested>>

	@Query("SELECT * FROM not_interested")
	suspend fun getAll(): List<NotInterested>

	@Query("SELECT EXISTS(SELECT 1 FROM not_interested WHERE id = :id AND mediaType = :mediaType)")
	fun observeIsHidden(id: Int, mediaType: String): Flow<Boolean>

	@Upsert
	suspend fun upsert(row: NotInterested)

	@Query("DELETE FROM not_interested WHERE id = :id AND mediaType = :mediaType")
	suspend fun delete(id: Int, mediaType: String)
}
