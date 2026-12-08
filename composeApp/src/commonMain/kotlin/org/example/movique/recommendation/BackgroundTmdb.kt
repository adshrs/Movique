package org.example.movique.recommendation

import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import org.example.movique.networking.TmdbClient
import org.example.movique.util.NetworkError
import org.example.movique.util.Result

/**
 * The only way the recommendation engine talks to TMDB. Screens call [TmdbClient] directly and
 * never wait behind this: the engine gets at most [MaxConcurrent] requests in flight, so it can't
 * crowd out what the user is looking at, nor trip TMDB's rate limit.
 *
 * Throttling (429), server errors and timeouts are retried with backoff; every other failure
 * (no connection, bad response) returns at once so the caller can stop early.
 */
class BackgroundTmdb(private val client: TmdbClient) {
	private val permits = Semaphore(MaxConcurrent)

	suspend fun <T> call(request: suspend TmdbClient.() -> Result<T, NetworkError>): Result<T, NetworkError> {
		var attempt = 0
		while (true) {
			val result = permits.withPermit { client.request() }
			if (result !is Result.Error || result.error !in Retryable || attempt >= MaxRetries) return result
			delay(BaseBackoffMs shl attempt) // 1s, 2s
			attempt++
		}
	}

	private companion object {
		const val MaxConcurrent = 3
		const val MaxRetries = 2
		const val BaseBackoffMs = 1_000L
		val Retryable = setOf(NetworkError.TOO_MANY_REQUESTS, NetworkError.SERVER_ERROR, NetworkError.REQUEST_TIMEOUT)
	}
}
