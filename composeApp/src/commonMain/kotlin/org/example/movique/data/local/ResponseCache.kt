package org.example.movique.data.local

import androidx.room3.Dao
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import androidx.room3.Query
import androidx.room3.Upsert

/**
 * TMDB responses the recommendation engine reuses for days (a title's recommendations, a Discover
 * query), keyed by request, stored as the JSON body. Lets a big library contribute over several
 * sessions without asking TMDB for the same list twice.
 */
@Entity(tableName = "response_cache")
data class CachedResponse(
	@PrimaryKey val key: String,
	val body: String,
	val fetchedAt: Long
)

@Dao
interface ResponseCacheDao {
	@Upsert
	suspend fun upsert(response: CachedResponse)

	@Query("SELECT * FROM response_cache WHERE `key` = :key")
	suspend fun get(key: String): CachedResponse?

	/** Keys starting with [prefix] stored at or after [since]. */
	@Query("SELECT `key` FROM response_cache WHERE `key` LIKE :prefix || '%' AND fetchedAt >= :since")
	suspend fun keysWithPrefix(prefix: String, since: Long): List<String>

	/** Housekeeping: drops entries nothing will read again. */
	@Query("DELETE FROM response_cache WHERE fetchedAt < :before")
	suspend fun deleteOlderThan(before: Long)
}
