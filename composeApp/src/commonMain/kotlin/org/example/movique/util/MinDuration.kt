package org.example.movique.util

import kotlinx.coroutines.delay
import kotlin.time.TimeSource

/** How long a pull-to-refresh spinner stays up at least, so a fast refresh reads as one and doesn't flicker. */
const val MinRefreshMs = 700L

/** Runs [block], then waits until at least [ms] have passed since it started. */
suspend fun <T> lastingAtLeast(ms: Long = MinRefreshMs, block: suspend () -> T): T {
	val started = TimeSource.Monotonic.markNow()
	val result = block()
	val elapsed = started.elapsedNow().inWholeMilliseconds
	if (elapsed < ms) delay(ms - elapsed)
	return result
}
