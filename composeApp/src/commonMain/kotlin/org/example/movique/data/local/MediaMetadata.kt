package org.example.movique.data.local

import androidx.room3.Dao
import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.Query
import androidx.room3.Upsert

/**
 * What the recommendation engine knows about a title beyond its card: genres, keywords, franchise,
 * language, year. Fetched once per library title (one small TMDB call) and kept, so building the
 * taste profile never needs the network.
 *
 * Id lists are stored as comma-separated text ("18,80"): compact, no type converters, and only
 * ever read whole.
 */
@Entity(tableName = "media_metadata", primaryKeys = ["id", "mediaType"])
data class MediaMetadata(
	val id: Int,
	val mediaType: String,
	val genreIds: String,
	val keywordIds: String,
	/** TMDB collection (franchise) for movies, e.g. all Iron Man films; null for TV and standalone films. */
	val collectionId: Int?,
	val originalLanguage: String?,
	val year: Int?,
	/** A movie's runtime; for TV, one episode's. */
	val runtimeMinutes: Int?,
	val voteAverage: Double?,
	val voteCount: Int?,
	val popularity: Double?,
	/** Epoch millis of the fetch; old rows are refetched now and then (ratings and keywords drift). */
	val fetchedAt: Long,
	/**
	 * TV: episodes TMDB lists for the show (0 when it gives none). Null for movies, and for shows
	 * fetched before this was kept (refetched to fill it in).
	 */
	@ColumnInfo(defaultValue = "NULL")
	val episodeCount: Int? = null
) {
	val genres: List<Int> get() = genreIds.toIdList()
	val keywords: List<Int> get() = keywordIds.toIdList()
}

fun List<Int>.toIdText(): String = joinToString(",")
fun String.toIdList(): List<Int> = if (isEmpty()) emptyList() else split(',').mapNotNull { it.toIntOrNull() }

/** Primary key of a title, as Room returns it from key-only queries. */
data class MediaKey(val id: Int, val mediaType: String)

@Dao
interface MediaMetadataDao {
	@Upsert
	suspend fun upsert(metadata: MediaMetadata)

	/** One transaction for a whole batch: one change notification instead of one per title. */
	@Upsert
	suspend fun upsertAll(metadata: List<MediaMetadata>)

	@Query("SELECT * FROM media_metadata WHERE id = :id AND mediaType = :mediaType")
	suspend fun get(id: Int, mediaType: String): MediaMetadata?

	@Query("SELECT * FROM media_metadata")
	suspend fun getAll(): List<MediaMetadata>

	/** Every row, again on each change (the Library's filters follow new metadata in). */
	@Query("SELECT * FROM media_metadata")
	fun observeAll(): kotlinx.coroutines.flow.Flow<List<MediaMetadata>>

	/** Titles whose metadata is fresh enough to keep; everything else needs a fetch. */
	// A show from before episode counts were kept isn't fresh: fetched again to get its count.
	@Query("SELECT id, mediaType FROM media_metadata WHERE fetchedAt >= :freshSince AND NOT (mediaType = 'tv' AND episodeCount IS NULL)")
	suspend fun freshKeys(freshSince: Long): List<MediaKey>

	@Query("SELECT COUNT(*) FROM media_metadata")
	suspend fun count(): Int
}
