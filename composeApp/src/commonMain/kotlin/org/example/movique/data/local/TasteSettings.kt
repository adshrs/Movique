package org.example.movique.data.local

import androidx.room3.Dao
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import androidx.room3.Query
import androidx.room3.Upsert
import kotlinx.coroutines.flow.Flow

/** How much of a genre the user wants in recommendations, set on the Your Taste screen. */
enum class GenreDial(val code: Int, val label: String) {
	MORE(1, "More"), NORMAL(0, "Normal"), LESS(-1, "Less"), NEVER(-2, "Never");

	companion object {
		fun of(code: Int): GenreDial = entries.firstOrNull { it.code == code } ?: NORMAL
	}
}

/**
 * One genre the user turned up or down. Only non-Normal dials are stored; setting a genre back
 * to Normal deletes its row. [genreId] is the engine's canonical (movie) genre id.
 */
@Entity(tableName = "genre_preference")
data class GenrePreference(
	@PrimaryKey val genreId: Int,
	/** A [GenreDial.code]. */
	val dial: Int,
	val updatedAt: Long
)

/** A TMDB keyword's name ("time travel"), kept so the Your Taste screen can name the user's themes offline. */
@Entity(tableName = "keyword_name")
data class KeywordName(
	@PrimaryKey val id: Int,
	val name: String
)

@Dao
interface TasteSettingsDao {
	@Query("SELECT * FROM genre_preference")
	fun observeGenrePreferences(): Flow<List<GenrePreference>>

	@Query("SELECT * FROM genre_preference")
	suspend fun getGenrePreferences(): List<GenrePreference>

	@Upsert
	suspend fun upsertGenrePreference(preference: GenrePreference)

	@Query("DELETE FROM genre_preference WHERE genreId = :genreId")
	suspend fun deleteGenrePreference(genreId: Int)

	@Upsert
	suspend fun upsertKeywordNames(names: List<KeywordName>)

	@Query("SELECT * FROM keyword_name WHERE id IN (:ids)")
	suspend fun keywordNames(ids: List<Int>): List<KeywordName>
}

/** Dials as a map; Normal genres are absent. */
fun List<GenrePreference>.toDials(): Map<Int, GenreDial> =
	associate { it.genreId to GenreDial.of(it.dial) }.filterValues { it != GenreDial.NORMAL }
