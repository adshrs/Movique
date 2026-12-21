package org.example.movique.data.local

import androidx.room3.Room
import androidx.room3.RoomDatabase
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

/** Stored in Documents, which iOS includes in iCloud/device backups. */
fun moviqueDatabaseBuilder(): RoomDatabase.Builder<MoviqueDatabase> =
	Room.databaseBuilder<MoviqueDatabase>(name = documentsDirectory() + "/" + DATABASE_FILE_NAME)

@OptIn(ExperimentalForeignApi::class)
internal fun documentsDirectory(): String {
	val url = NSFileManager.defaultManager.URLForDirectory(
		directory = NSDocumentDirectory,
		inDomain = NSUserDomainMask,
		appropriateForURL = null,
		create = true,
		error = null
	)
	return requireNotNull(url?.path) { "Documents directory not available" }
}
