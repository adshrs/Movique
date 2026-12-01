package org.example.movique.data.local

import android.content.Context
import androidx.room3.Room
import androidx.room3.RoomDatabase

fun moviqueDatabaseBuilder(context: Context): RoomDatabase.Builder<MoviqueDatabase> {
	val appContext = context.applicationContext
	return Room.databaseBuilder<MoviqueDatabase>(
		context = appContext,
		name = appContext.getDatabasePath(DATABASE_FILE_NAME).absolutePath
	)
}
