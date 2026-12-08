package org.example.movique.ui.components.tracking

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.example.movique.recommendation.InteractionTracker
import org.koin.compose.koinInject
import kotlin.time.TimeSource

/**
 * Tells the recommendation engine a details page was opened and how long it was looked at.
 * Time counts only while the page is in front (not under another page, not with the app in the
 * background). Coming back to the page from one opened on top of it isn't a new open, only
 * more time. Does nothing until [title] is known.
 */
@Composable
fun TrackDetailsVisit(id: Int, mediaType: String, title: String?) {
	if (title == null) return
	val tracker = koinInject<InteractionTracker>()
	val lifecycle = LocalLifecycleOwner.current.lifecycle
	var openCounted by rememberSaveable(id, mediaType) { mutableStateOf(false) }
	DisposableEffect(id, mediaType, lifecycle) {
		if (!openCounted) {
			tracker.opened(id, mediaType, title)
			openCounted = true
		}
		var shownSince = if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) TimeSource.Monotonic.markNow() else null
		var totalMs = 0L
		fun pause() {
			shownSince?.let { totalMs += it.elapsedNow().inWholeMilliseconds }
			shownSince = null
		}
		val observer = LifecycleEventObserver { _, event ->
			when (event) {
				Lifecycle.Event.ON_RESUME -> if (shownSince == null) shownSince = TimeSource.Monotonic.markNow()
				Lifecycle.Event.ON_PAUSE -> pause()
				else -> Unit
			}
		}
		lifecycle.addObserver(observer)
		onDispose {
			lifecycle.removeObserver(observer)
			pause()
			if (totalMs > 0) tracker.dwelled(id, mediaType, title, totalMs)
		}
	}
}
