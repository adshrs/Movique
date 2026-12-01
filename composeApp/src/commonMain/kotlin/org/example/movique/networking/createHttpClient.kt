package org.example.movique.networking

import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logging
import io.ktor.serialization.kotlinx.json.json
import io.ktor.util.logging.Logger
import kotlinx.serialization.json.Json

fun createHttpClient(engine: HttpClientEngine): HttpClient {
	 return HttpClient(engine) {
		 // Without this, a stalled connection can hang a screen indefinitely.
		 install(HttpTimeout) {
			 connectTimeoutMillis = 15_000
			 requestTimeoutMillis = 30_000
			 socketTimeoutMillis = 20_000
		 }
		 install(Logging) {
			 level = LogLevel.ALL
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