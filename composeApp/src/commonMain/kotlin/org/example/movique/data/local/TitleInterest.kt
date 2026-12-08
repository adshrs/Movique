package org.example.movique.data.local

import androidx.room3.Dao
import androidx.room3.Entity
import androidx.room3.Query
import androidx.room3.Upsert

/**
 * What the user did with a title outside the library: how often a recommended card was shown,
 * how often they opened its details, and for how long. Running totals per title (not an event
 * log), so the table stays small however long the app is used. Stays on the device.
 */
@Entity(tableName = "title_interest", primaryKeys = ["id", "mediaType"])
data class TitleInterest(
	val id: Int,
	val mediaType: String,
	/** For "because you looked at …"; titles don't change often enough to matter. */
	val title: String,
	/** Times a recommended card was on screen, counted at most once per few hours. */
	val impressions: Int = 0,
	val lastImpressionAt: Long = 0,
	val opens: Int = 0,
	val lastOpenAt: Long = 0,
	/** Total time on the details page, capped per visit. */
	val dwellMs: Long = 0
)

@Dao
interface TitleInterestDao {
	@Upsert
	suspend fun upsertAll(rows: List<TitleInterest>)

	@Query("SELECT * FROM title_interest WHERE id = :id AND mediaType = :mediaType")
	suspend fun get(id: Int, mediaType: String): TitleInterest?

	@Query("SELECT * FROM title_interest")
	suspend fun getAll(): List<TitleInterest>

	/** Housekeeping: forgets titles with no activity since [before]. */
	@Query("DELETE FROM title_interest WHERE lastImpressionAt < :before AND lastOpenAt < :before")
	suspend fun deleteInactiveSince(before: Long)
}
