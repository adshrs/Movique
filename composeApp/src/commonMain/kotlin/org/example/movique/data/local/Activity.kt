package org.example.movique.data.local

import androidx.room3.Dao
import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.Insert
import androidx.room3.PrimaryKey
import androidx.room3.Query
import kotlinx.coroutines.flow.Flow

/**
 * One thing the user did to a title, kept as history: watched it, rated it 4.5★, added it to the
 * watchlist, took it off favorites... The title's name and images are copied in, so the history
 * still reads right after the title leaves the library.
 */
@Entity(tableName = "activity", indices = [Index("at"), Index("id", "mediaType")])
data class Activity(
	@PrimaryKey(autoGenerate = true) val rowId: Long = 0,
	val id: Int,
	val mediaType: String,
	val title: String,
	val posterPath: String?,
	val backdropPath: String?,
	/** One of [ActivityKind]'s codes. */
	val kind: String,
	/** The stars, for [ActivityKind.RATED]. */
	val rating: Float? = null,
	/** Epoch millis; the same as the library row's updatedAt for that change. */
	val at: Long,
	/** Made from the library as it was when history started, not seen happening. */
	val derived: Boolean = false
) {
	val activityKind: ActivityKind? get() = ActivityKind.entries.firstOrNull { it.code == kind }
}

enum class ActivityKind(val code: String) {
	WATCHED("watched"),
	UNWATCHED("unwatched"),
	RATED("rated"),
	UNRATED("unrated"),
	FAVORITED("favorited"),
	UNFAVORITED("unfavorited"),
	WATCHLISTED("watchlisted"),
	UNWATCHLISTED("unwatchlisted")
}

/** What a library change amounts to as history. The knock-on effects of the rules stay out of it. */
fun activityFor(change: LibraryChange): List<Pair<ActivityKind, Float?>> = buildList {
	val after = change.after
	val ratedNow = change.ratingChanged && after.userRating != null
	val watchedNow = change.watchedChanged && after.isWatched
	when {
		ratedNow -> add(ActivityKind.RATED to after.userRating)
		// Unwatching clears the rating too: that's one thing, "unwatched".
		change.ratingChanged && !change.watchedChanged -> add(ActivityKind.UNRATED to null)
	}
	if (change.watchedChanged) {
		// Rating marks a title watched: "rated" says it already.
		if (after.isWatched) { if (!ratedNow) add(ActivityKind.WATCHED to null) } else add(ActivityKind.UNWATCHED to null)
	}
	if (change.favoriteChanged) add((if (after.isFavorite) ActivityKind.FAVORITED else ActivityKind.UNFAVORITED) to null)
	if (change.watchlistChanged) {
		// Watching takes a title off the watchlist by itself.
		if (after.isWatchlist) add(ActivityKind.WATCHLISTED to null) else if (!watchedNow) add(ActivityKind.UNWATCHLISTED to null)
	}
}

/** Where a title in the library stands, as history: what [ActivityDao] starts from on first use. */
fun derivedActivity(row: SavedMedia): List<Activity> = buildList {
	fun add(kind: ActivityKind, rating: Float? = null) =
		add(Activity(id = row.id, mediaType = row.mediaType, title = row.title, posterPath = row.posterPath, backdropPath = row.backdropPath, kind = kind.code, rating = rating, at = row.updatedAt, derived = true))
	when {
		row.userRating != null -> add(ActivityKind.RATED, row.userRating)
		row.isWatched -> add(ActivityKind.WATCHED)
	}
	if (row.isFavorite) add(ActivityKind.FAVORITED)
	if (row.isWatchlist) add(ActivityKind.WATCHLISTED)
}

@Dao
interface ActivityDao {
	@Insert
	suspend fun insertAll(activity: List<Activity>)

	/** Newest first. */
	@Query("SELECT * FROM activity ORDER BY at DESC, rowId DESC LIMIT :limit")
	fun observeLatest(limit: Int): Flow<List<Activity>>

	@Query("SELECT COUNT(*) FROM activity")
	suspend fun count(): Int

	/** Undo: the entries one change made (they share its time). */
	@Query("DELETE FROM activity WHERE id = :id AND mediaType = :mediaType AND at = :at")
	suspend fun deleteChange(id: Int, mediaType: String, at: Long)

	@Query("DELETE FROM activity")
	suspend fun deleteAll()
}
