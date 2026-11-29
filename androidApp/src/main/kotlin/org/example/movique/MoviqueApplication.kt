package org.example.movique

import android.app.Application
import org.example.movique.di.initKoin
import org.koin.android.ext.koin.androidContext

class MoviqueApplication : Application() {
	override fun onCreate() {
		super.onCreate()

		initKoin {
			androidContext(this@MoviqueApplication)
		}
	}
}
