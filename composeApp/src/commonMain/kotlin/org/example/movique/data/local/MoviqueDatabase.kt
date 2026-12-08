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

// Version history: 1 library only · 2 adds the recommendation engine's metadata and response cache.
// Only ever add AutoMigrations (or hand-written ones): a destructive fallback would wipe libraries.
@Database(
	entities = [SavedMedia::class, MediaMetadata::class, CachedResponse::class],
	version = 2,
	exportSchema = true,
	autoMigrations = [AutoMigration(from = 1, to = 2)]
)
@ConstructedBy(MoviqueDatabaseConstructor::class)
abstract class MoviqueDatabase : RoomDatabase() {
	abstract fun savedMediaDao(): SavedMediaDao
	abstract fun mediaMetadataDao(): MediaMetadataDao
	abstract fun responseCacheDao(): ResponseCacheDao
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
