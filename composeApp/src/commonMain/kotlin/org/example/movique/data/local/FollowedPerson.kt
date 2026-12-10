package org.example.movique.data.local

import androidx.room3.Dao
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import androidx.room3.Query
import androidx.room3.Upsert
import kotlinx.coroutines.flow.Flow

/**
 * An actor or director the user follows. Their new and upcoming titles show on the Following
 * screen and in Coming Soon, and their films get a small boost in recommendations. Enough is kept
 * to list them offline.
 */
@Entity(tableName = "followed_person")
data class FollowedPerson(
	@PrimaryKey val id: Int,
	val name: String,
	val profilePath: String?,
	/** TMDB's known-for department: "Acting" or "Directing". */
	val department: String,
	val followedAt: Long
)

@Dao
interface FollowedPersonDao {
	@Query("SELECT * FROM followed_person ORDER BY followedAt DESC")
	fun observeAll(): Flow<List<FollowedPerson>>

	@Query("SELECT * FROM followed_person ORDER BY followedAt DESC")
	suspend fun getAll(): List<FollowedPerson>

	@Query("SELECT EXISTS(SELECT 1 FROM followed_person WHERE id = :id)")
	fun observeIsFollowed(id: Int): Flow<Boolean>

	@Upsert
	suspend fun upsert(row: FollowedPerson)

	@Query("DELETE FROM followed_person WHERE id = :id")
	suspend fun delete(id: Int)
}
