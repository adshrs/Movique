package org.example.movique.networking

import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logging
import io.ktor.serialization.kotlinx.json.json
import io.ktor.client.plugins.logging.Logger
import kotlinx.serialization.json.Json

/** Koin name of the platform's "is this a debug build" flag (see the platform modules). */
const val DEBUG_BUILD = "debugBuild"

/** Koin name of the app's version name, e.g. "1.0" (see the platform modules). */
const val APP_VERSION = "appVersion"

/**
 * @param logRequests one line per request and response (method, URL, status), API key masked.
 *   Debug builds only: full body logging cost real CPU and memory on every call.
 */
fun createHttpClient(engine: HttpClientEngine, logRequests: Boolean): HttpClient {
	 return HttpClient(engine) {
		 // Without this, a stalled connection can hang a screen indefinitely.
		 install(HttpTimeout) {
			 connectTimeoutMillis = 15_000
			 requestTimeoutMillis = 30_000
			 socketTimeoutMillis = 20_000
		 }
		 if (logRequests) {
			 install(Logging) {
				 level = LogLevel.INFO
				 logger = object : Logger {
					 override fun log(message: String) = println(message.replace(ApiKeyParam, "api_key=***"))
				 }
			 }
		 }
		 install(ContentNegotiation) {
			 json(
				 json = Json {
					 prettyPrint = true
					 isLenient = true
					 ignoreUnknownKeys = true
				 }
			 )
		 }
	 }
}

private val ApiKeyParam = Regex("api_key=[^&\\s]+")
