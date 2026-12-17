package org.example.movique.data.local

import androidx.room3.AutoMigration
import androidx.room3.ConstructedBy
import androidx.room3.Database
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO

const val DATABASE_FILE_NAME = "movique.db"

// Version history: 1 library only · 2 adds the recommendation engine's metadata and response cache
// · 3 adds title_interest (cards seen, details opened) · 4 adds genre_preference (Your Taste dials)
// and keyword_name · 5 adds not_interested · 6 adds followed_person · 7 adds activity (history) · 8 adds media_metadata.episodeCount · 9 adds top_pick (Profile's top 5).
// Only ever add AutoMigrations (or hand-written ones): a destructive fallback would wipe libraries.
@Database(
	entities = [
		SavedMedia::class, MediaMetadata::class, CachedResponse::class, TitleInterest::class,
		GenrePreference::class, KeywordName::class, NotInterested::class, FollowedPerson::class, Activity::class, TopPick::class
	],
	version = 9,
	exportSchema = true,
	autoMigrations = [AutoMigration(from = 1, to = 2), AutoMigration(from = 2, to = 3), AutoMigration(from = 3, to = 4), AutoMigration(from = 4, to = 5), AutoMigration(from = 5, to = 6), AutoMigration(from = 6, to = 7), AutoMigration(from = 7, to = 8), AutoMigration(from = 8, to = 9)]
)
@ConstructedBy(MoviqueDatabaseConstructor::class)
abstract class MoviqueDatabase : RoomDatabase() {
	abstract fun savedMediaDao(): SavedMediaDao
	abstract fun mediaMetadataDao(): MediaMetadataDao
	abstract fun responseCacheDao(): ResponseCacheDao
	abstract fun titleInterestDao(): TitleInterestDao
	abstract fun tasteSettingsDao(): TasteSettingsDao
	abstract fun notInterestedDao(): NotInterestedDao
	abstract fun followedPersonDao(): FollowedPersonDao
	abstract fun topPickDao(): TopPickDao
	abstract fun activityDao(): ActivityDao
}

// Room's code generator writes the actual implementations for each platform.
@Suppress("KotlinNoActualForExpect")
expect object MoviqueDatabaseConstructor : RoomDatabaseConstructor<MoviqueDatabase> {
	override fun initialize(): MoviqueDatabase
}

/** Finishes a platform builder: the same bundled SQLite on Android and iOS, queries off the main thread. */
fun buildMoviqueDatabase(builder: RoomDatabase.Builder<MoviqueDatabase>): MoviqueDatabase =
	builder
		.setDriver(BundledSQLiteDriver())
		.setQueryCoroutineContext(Dispatchers.IO)
		.build()
