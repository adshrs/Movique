package org.example.movique.di

import io.ktor.client.engine.okhttp.OkHttp
import org.example.movique.data.local.moviqueDatabaseBuilder
import org.example.movique.data.repository.PROFILE_PHOTO_PATH
import org.example.movique.networking.TmdbClient
import org.example.movique.networking.createHttpClient
import org.example.movique.networking.DEBUG_BUILD
import org.example.movique.networking.APP_VERSION
import org.koin.core.qualifier.named
import android.content.pm.ApplicationInfo
import org.koin.core.module.Module
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

actual val platformModule = module {
	single { OkHttp.create() } // Provides the OkHttp engine
	// Debuggable builds only (debug, not release or smooth).
	single(named(DEBUG_BUILD)) { (androidContext().applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0 }
	single(named(APP_VERSION)) {
		androidContext().run { packageManager.getPackageInfo(packageName, 0).versionName.orEmpty() }
	}
	single { createHttpClient(get(), logRequests = get(named(DEBUG_BUILD))) } // Provides the HttpClient using the OkHttp engine
	single { TmdbClient(get()) }
	single { moviqueDatabaseBuilder(androidContext()) }
	single(named(PROFILE_PHOTO_PATH)) { androidContext().filesDir.resolve("profile-photo.jpg").absolutePath }
}