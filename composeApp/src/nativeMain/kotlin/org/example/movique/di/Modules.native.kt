package org.example.movique.di

import io.ktor.client.engine.darwin.Darwin
import org.example.movique.data.local.moviqueDatabaseBuilder
import org.example.movique.networking.TmdbClient
import org.example.movique.networking.createHttpClient
import org.example.movique.networking.DEBUG_BUILD
import org.koin.core.qualifier.named
import kotlin.experimental.ExperimentalNativeApi
import kotlin.native.Platform
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformModule = module {
	single { Darwin.create() } // Provides the Darwin engine
	@OptIn(ExperimentalNativeApi::class)
	single(named(DEBUG_BUILD)) { Platform.isDebugBinary }
	single { createHttpClient(get(), logRequests = get(named(DEBUG_BUILD))) } // Provides the HttpClient using the Darwin engine
	single { TmdbClient(get()) }
	single { moviqueDatabaseBuilder() }
}