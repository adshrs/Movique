package org.example.movique.ui.components.scroll

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest

/**
 * A thin thumb on the right edge that shows while [state] scrolls and fades out after. It also
 * shows once, briefly, when it first appears, so you can tell the area scrolls. Nothing is drawn
 * when everything fits.
 *
 * Put it before `verticalScroll(state)`, so it measures the visible area, not the content.
 */
@Composable
fun Modifier.subtleScrollbar(
	state: ScrollState,
	width: Dp = 3.dp,
	endPadding: Dp = 4.dp,
	verticalPadding: Dp = 6.dp
): Modifier {
	val color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.28f)
	val alpha = remember { Animatable(0f) }
	LaunchedEffect(state) {
		snapshotFlow { state.isScrollInProgress to (state.maxValue > 0) }.collectLatest { (scrolling, scrollable) ->
			if (!scrollable) {
				alpha.snapTo(0f)
				return@collectLatest
			}
			alpha.animateTo(1f, tween(150))
			if (!scrolling) {
				delay(900)
				alpha.animateTo(0f, tween(450))
			}
		}
	}
	return drawWithContent {
		drawContent()
		val max = state.maxValue
		if (max <= 0 || max == Int.MAX_VALUE || alpha.value == 0f) return@drawWithContent
		val pad = verticalPadding.toPx()
		val track = size.height - pad * 2
		val thumb = (track * size.height / (size.height + max)).coerceAtLeast(24.dp.toPx()).coerceAtMost(track)
		val top = pad + (track - thumb) * state.value / max
		val w = width.toPx()
		drawRoundRect(
			color = color,
			topLeft = Offset(size.width - endPadding.toPx() - w, top),
			size = Size(w, thumb),
			cornerRadius = CornerRadius(w / 2, w / 2),
			alpha = alpha.value
		)
	}
}

/** `verticalScroll` with the [subtleScrollbar]. */
@Composable
fun Modifier.verticalScrollWithScrollbar(state: ScrollState = rememberScrollState()): Modifier =
	subtleScrollbar(state).verticalScroll(state)
