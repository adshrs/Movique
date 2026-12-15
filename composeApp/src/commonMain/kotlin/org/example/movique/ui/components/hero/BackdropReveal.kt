package org.example.movique.ui.components.hero

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer

/**
 * A page's backdrop coming in: when its image arrives (usually after the page has opened) it fades
 * in while settling from enlarged, like a camera slowly pulling back. Once per page: coming back to
 * it from a page opened there finds the backdrop already in place.
 *
 * Make one with [rememberBackdropReveal], put [backdropReveal] on the image and call [play] from the
 * image's onSuccess.
 */
@Stable
class BackdropReveal internal constructor(internal val progress: Animatable<Float, AnimationVector1D>) {
	internal var loaded by mutableStateOf(false)

	/** The image has arrived: play the entrance (once). */
	fun play() {
		loaded = true
	}
}

/** [key] is the image: a new one plays the entrance again. */
@Composable
fun rememberBackdropReveal(key: Any?): BackdropReveal {
	var revealed by rememberSaveable(key) { mutableStateOf(false) }
	val reveal = remember(key) { BackdropReveal(Animatable(if (revealed) 1f else 0f)) }
	LaunchedEffect(reveal, reveal.loaded) {
		if (!reveal.loaded || reveal.progress.value >= 1f) return@LaunchedEffect
		revealed = true
		reveal.progress.animateTo(1f, tween(REVEAL_MS, easing = LinearEasing)) // each part eased below
	}
	return reveal
}

/** On the backdrop image: its fade and zoom, drawn only (no relayout), kept inside its frame. */
fun Modifier.backdropReveal(reveal: BackdropReveal): Modifier = this
	.clipToBounds() // the enlarged start stays inside the backdrop's frame
	.graphicsLayer {
		val t = reveal.progress.value
		alpha = FastOutSlowInEasing.transform((t / FADE_SHARE).coerceAtMost(1f))
		val scale = 1f + START_ZOOM * (1f - ZoomEasing.transform(t))
		scaleX = scale
		scaleY = scale
	}

// How long, how enlarged it starts, and how much of it the fade takes (about 450 ms; the zoom keeps
// settling well after the image is fully in).
private const val REVEAL_MS = 1400
private const val START_ZOOM = 0.12f
private const val FADE_SHARE = 0.32f
private val ZoomEasing = CubicBezierEasing(0.33f, 1f, 0.68f, 1f) // ease-out: the pull-back stays visible to the end
