package org.example.movique.data.local

import androidx.room3.ConstructedBy
import androidx.room3.Database
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO

const val DATABASE_FILE_NAME = "movique.db"

@Database(entities = [SavedMedia::class], version = 1, exportSchema = true)
@ConstructedBy(MoviqueDatabaseConstructor::class)
abstract class MoviqueDatabase : RoomDatabase() {
	abstract fun savedMediaDao(): SavedMediaDao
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
