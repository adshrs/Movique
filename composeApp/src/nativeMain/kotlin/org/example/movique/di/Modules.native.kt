package org.example.movique.di

import io.ktor.client.engine.darwin.Darwin
import org.example.movique.data.local.documentsDirectory
import org.example.movique.data.local.moviqueDatabaseBuilder
import org.example.movique.data.repository.PROFILE_PHOTO_PATH
import org.example.movique.networking.TmdbClient
import org.example.movique.networking.createHttpClient
import org.example.movique.networking.DEBUG_BUILD
import org.example.movique.networking.APP_VERSION
import platform.Foundation.NSBundle
import org.koin.core.qualifier.named
import kotlin.experimental.ExperimentalNativeApi
import kotlin.native.Platform
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformModule = module {
	single { Darwin.create() } // Provides the Darwin engine
	@OptIn(ExperimentalNativeApi::class)
	single(named(DEBUG_BUILD)) { Platform.isDebugBinary }
	single(named(APP_VERSION)) { NSBundle.mainBundle.objectForInfoDictionaryKey("CFBundleShortVersionString") as? String ?: "" }
	single { createHttpClient(get(), logRequests = get(named(DEBUG_BUILD))) } // Provides the HttpClient using the Darwin engine
	single { TmdbClient(get()) }
	single { moviqueDatabaseBuilder() }
	single(named(PROFILE_PHOTO_PATH)) { documentsDirectory() + "/profile-photo.jpg" }
}