package org.example.movique.util.tools

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// helper
private fun lerp(start: Float, end: Float, fraction: Float): Float =
	start + (end - start) * fraction

/**
 * Alpha of [smoothCinematicVerticalGradientBrush] at [t] (0 = top, 1 = bottom): smoothstep from [topAlpha]
 * down to [midAlpha] at [midPosition] (the cinematic "valley"), then smoothstep up to [bottomAlpha].
 */
fun cinematicGradientAlpha(
	t: Float,
	topAlpha: Float,
	midAlpha: Float,
	bottomAlpha: Float,
	midPosition: Float
): Float {
	val clampedT = t.coerceIn(0f, 1f)
	return if (clampedT < midPosition) {
		val localT = clampedT / midPosition
		lerp(topAlpha, midAlpha, localT * localT * (3 - 2 * localT))
	} else {
		val localT = (clampedT - midPosition) / (1 - midPosition)
		lerp(midAlpha, bottomAlpha, localT * localT * (3 - 2 * localT))
	}
}

@Composable
fun smoothCinematicVerticalGradientBrush(
	baseColor: Color = MaterialTheme.colorScheme.background,
	topAlpha: Float = 0.2f,
	midAlpha: Float = 0.05f,
	bottomAlpha: Float = 1f,
	midPosition: Float = 0.3f,
	steps: Int = 120
): Brush {
	val colors = buildList {
		for (i in 0 until steps) {
			val t = i / (steps - 1f)
			add(baseColor.copy(alpha = cinematicGradientAlpha(t, topAlpha, midAlpha, bottomAlpha, midPosition)))
		}

		// Ensure solid bottom
		add(baseColor.copy(alpha = bottomAlpha))
	}

	return Brush.verticalGradient(
		colors = colors,
		startY = 0f,
		endY = Float.POSITIVE_INFINITY
	)
}