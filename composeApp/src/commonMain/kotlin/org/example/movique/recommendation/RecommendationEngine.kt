package org.example.movique.recommendation

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.withContext
import org.example.movique.data.repository.UserLibraryRepository

/**
 * Runs the recommendation engine's background work while the app is in the foreground:
 * started by the app's lifecycle (see MoviqueApp), cancelled the moment it goes to the background,
 * so it never runs while the app is closed.
 *
 * All of it runs on [Dispatchers.Default] (the database on its own IO threads), never on the main
 * thread, and only after the first screen has had time to draw.
 */
class RecommendationEngine(
	private val library: UserLibraryRepository,
	private val metadata: MetadataStore
) {
	@OptIn(FlowPreview::class)
	suspend fun runWhileForeground() = withContext(Dispatchers.Default) {
		delay(StartDelayMs)
		library.observeAll()
			.debounce(LibraryQuietMs) // a burst of taps becomes one run
			.collectLatest { saved ->
				// A newer library state cancels this run; finished batches are already saved.
				val result = EngineLog.timed("metadata backfill (${saved.size} titles in library)") {
					metadata.backfill(saved)
				}
				EngineLog.log(
					"metadata: fetched ${result.fetched}, still missing ${result.remaining}" +
						(result.stoppedBy?.let { ", stopped by $it" } ?: "")
				)
			}
	}

	private companion object {
		/** Lets the first screen and its images load before the engine asks for anything. */
		const val StartDelayMs = 2_000L
		const val LibraryQuietMs = 1_500L
	}
}
