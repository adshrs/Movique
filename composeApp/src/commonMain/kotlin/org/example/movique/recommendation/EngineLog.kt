package org.example.movique.recommendation

import kotlin.time.TimeSource

/**
 * One-line timing logs for the recommendation engine ("MoviqueEngine: ..."), visible in Logcat and
 * the Xcode console. Used to check the engine stays within its performance budget.
 */
internal object EngineLog {
	var enabled = true

	fun log(message: String) {
		if (enabled) println("MoviqueEngine: $message")
	}

	/** Runs [block] and logs how long it took. */
	inline fun <T> timed(label: String, block: () -> T): T {
		val mark = TimeSource.Monotonic.markNow()
		val result = block()
		log("$label in ${mark.elapsedNow().inWholeMilliseconds}ms")
		return result
	}
}
