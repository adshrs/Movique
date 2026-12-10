package org.example.movique.ui.components.cardshimmer

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import org.example.movique.theme.LocalIsDarkTheme

/** One sweep of the highlight, then a short rest before the next. */
private const val SweepMs = 1100
private const val RestMs = 450
private const val CycleMs = SweepMs + RestMs

/**
 * Paints this as a loading placeholder: a soft tone with a highlight sweeping across at a slight
 * angle, then a short rest. The app's way to show something is on its way.
 *
 * - Every placeholder's sweep is timed off the frame clock, so all on screen move in step,
 *   whichever screen or list item they're in, with no shared state to wire up.
 * - The sweep is read only while drawing: it redraws, never recomposes or re-lays-out.
 * - Tuned per theme: a dim tone with a faint glint on dark, a light grey with a bright sheen on
 *   light.
 * - Hidden from screen readers (it's decoration; the screen says what's loading).
 */
@Composable
fun Modifier.shimmer(shape: Shape = RectangleShape): Modifier {
	val phase = shimmerPhase()
	val dark = LocalIsDarkTheme.current
	val base = MaterialTheme.colorScheme.onSurface.copy(alpha = if (dark) 0.07f else 0.075f)
	val highlight = if (dark) Color.White.copy(alpha = 0.075f) else Color.White.copy(alpha = 0.7f)
	return this
		.clearAndSetSemantics {}
		.clip(shape)
		.drawWithCache {
			// A band about as wide as the element, within sensible limits, tilted ~20°.
			val band = (size.width * 0.75f).coerceIn(90.dp.toPx(), 320.dp.toPx())
			val tilt = band * 0.36f
			val colors = listOf(Color.Transparent, highlight, Color.Transparent)
			val from = -band - tilt
			val to = size.width + tilt
			onDrawBehind {
				drawRect(base)
				val t = phase.value * CycleMs
				if (t < SweepMs) {
					val x = from + (to - from) * FastOutSlowInEasing.transform(t / SweepMs)
					drawRect(Brush.linearGradient(colors, start = Offset(x, 0f), end = Offset(x + band, tilt)))
				}
			}
		}
}

/** Where in the shimmer cycle we are (0..1), from the frame clock: the same for every placeholder. */
@Composable
private fun shimmerPhase(): State<Float> {
	val phase = remember { mutableFloatStateOf(0f) }
	LaunchedEffect(Unit) {
		while (true) withFrameMillis { now -> phase.floatValue = (now % CycleMs).toFloat() / CycleMs }
	}
	return phase
}

/**
 * A placeholder for one line of text in [style]: exactly that line's height (so swapping in the
 * real text doesn't move anything), with a rounded bar [fraction] of the width.
 */
@Composable
fun ShimmerLine(style: TextStyle, modifier: Modifier = Modifier, fraction: Float = 1f) {
	val barInset = with(LocalDensity.current) { (style.lineHeight.takeIf { it.isSp } ?: style.fontSize).toDp() * 0.22f }
	Box(modifier.fillMaxWidth(fraction)) {
		// Invisible text sizes the line to the style's real height.
		Text(" ", style = style, color = Color.Transparent, maxLines = 1)
		Box(Modifier.matchParentSize().padding(vertical = barInset).shimmer(CircleShape))
	}
}
