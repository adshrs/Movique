package org.example.movique.ui.components.text

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * A one-line title. One that fits just sits there; one that is cut off scrolls sideways a few
 * times, then rests ending in "…". Tapping a cut-off title plays the scroll again.
 *
 * It stops (Android's own marquee text also repeats 3 times) because an endless scroll redraws
 * the screen every frame forever: a resting screen with a long title never went idle, costing
 * battery and the headroom transitions need. Our own rather than `basicMarquee`, which can't say
 * when it has finished, so it couldn't swap to the "…" at rest.
 */
@Composable
fun MarqueeText(
	text: String,
	modifier: Modifier = Modifier,
	style: TextStyle = LocalTextStyle.current,
	color: Color = Color.Unspecified,
	fontWeight: FontWeight? = null
) {
	val fullStyle = style.merge(TextStyle(color = color, fontWeight = fontWeight))
	val measurer = rememberTextMeasurer()
	val density = LocalDensity.current
	var scrolling by remember(text) { mutableStateOf(false) }
	var plays by remember(text) { mutableIntStateOf(0) } // a tap bumps it to play again
	var boxWidth by remember { mutableIntStateOf(0) }
	// The whole title's width on one line, against the room it has: wider means it's cut off.
	val textWidth = remember(text, fullStyle) { measurer.measure(text, fullStyle, maxLines = 1, softWrap = false).size.width }
	val cutOff = boxWidth in 1..<textWidth
	val offset = remember(text) { Animatable(0f) }
	val gapPx = boxWidth / 3f // between the title and the copy that follows it round

	LaunchedEffect(text, cutOff, plays) {
		if (!cutOff) return@LaunchedEffect
		try {
			val distance = textWidth + gapPx
			val millis = (distance / with(density) { VelocityDpPerSecond.dp.toPx() } * 1000).toInt()
			repeat(PASSES) { pass ->
				// A pause before each pass (with the "…" before the first, so it can be read), except
				// right after a tap, which should answer at once.
				if (pass > 0 || plays == 0) delay(PAUSE_MS)
				scrolling = true
				offset.snapTo(0f)
				offset.animateTo(distance, tween(millis, easing = LinearEasing))
			}
		} finally {
			scrolling = false // back to the start, ending in "…"
		}
	}

	Box(
		modifier
			.clipToBounds()
			.onSizeChanged { boxWidth = it.width }
			.then(
				if (cutOff) Modifier.pointerInput(Unit) { detectTapGestures { if (!scrolling) plays++ } }
				else Modifier
			)
	) {
		if (!scrolling) {
			Text(
				text = text,
				style = fullStyle,
				maxLines = 1,
				softWrap = false,
				overflow = TextOverflow.Ellipsis
			)
		} else {
			// The title, a gap, then the title again, so each pass ends exactly where it started.
			Row(
				Modifier
					.wrapContentWidth(align = Alignment.Start, unbounded = true)
					.graphicsLayer { translationX = -offset.value }
			) {
				Text(text = text, style = fullStyle, maxLines = 1, softWrap = false)
				Spacer(Modifier.width(with(density) { gapPx.toDp() }))
				Text(text = text, style = fullStyle, maxLines = 1, softWrap = false, modifier = Modifier.clearAndSetSemantics { })
			}
		}
	}
}

private const val PASSES = 3
private const val PAUSE_MS = 1200L
private const val VelocityDpPerSecond = 50
