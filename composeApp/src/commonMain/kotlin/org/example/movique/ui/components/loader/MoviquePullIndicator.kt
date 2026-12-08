package org.example.movique.ui.components.loader

import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.pulltorefresh.pullToRefresh
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlin.math.min

/**
 * Pull-to-refresh for a screen's content, with the [MoviquePullIndicator]. Same feel everywhere.
 *
 * @param topPx where the content area starts below the screen's top bar, in px.
 * @param enabled false turns pulling off (e.g. Search with nothing searched).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoviquePullToRefresh(
	isRefreshing: Boolean,
	onRefresh: () -> Unit,
	topPx: () -> Float,
	modifier: Modifier = Modifier,
	enabled: Boolean = true,
	content: @Composable BoxScope.() -> Unit
) {
	val state = rememberPullToRefreshState()
	Box(modifier.fillMaxSize().pullToRefresh(isRefreshing = isRefreshing, state = state, enabled = enabled, onRefresh = onRefresh)) {
		content()
		MoviquePullIndicator(state, isRefreshing, topPx, Modifier.align(Alignment.TopCenter))
	}
}

/**
 * Pull-to-refresh indicator: a small disc holding the [MoviqueLoader], sliding down from under
 * the top bar as you pull; past the refresh point it keeps following with growing resistance.
 * Released, the reels spin until the refresh finishes. All movement is in the draw/layer phase.
 *
 * @param topPx where the content area starts (bottom of the top bar), in px.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoviquePullIndicator(
	state: PullToRefreshState,
	isRefreshing: Boolean,
	topPx: () -> Float,
	modifier: Modifier = Modifier
) {
	val travel = with(LocalDensity.current) { 64.dp.toPx() }
	Box(
		modifier = modifier
			.graphicsLayer {
				val pull = if (isRefreshing) 1f else rubberBand(state.distanceFraction)
				translationY = topPx() - size.height + pull * (travel + size.height * 0.5f)
				alpha = min(1f, pull * 2f)
				val scale = 0.7f + 0.3f * min(pull, 1f)
				scaleX = scale
				scaleY = scale
			}
			.size(48.dp)
			.shadow(6.dp, CircleShape)
			.background(MaterialTheme.colorScheme.surfaceContainerHigh, CircleShape),
		contentAlignment = Alignment.Center
	) {
		// While pulling, the reels turn with the finger; released, they spin on their own.
		MoviqueLoader(
			size = 24.dp,
			progress = if (isRefreshing) null else ({ state.distanceFraction })
		)
	}
}

/**
 * Follows the finger up to the refresh point, then keeps going with growing resistance, up to
 * about [MaxPull]× the refresh distance: it can be pulled well past the point, but not forever.
 */
private fun rubberBand(fraction: Float): Float {
	if (fraction <= 1f) return fraction.coerceAtLeast(0f)
	val extra = fraction - 1f
	return 1f + (MaxPull - 1f) * (extra / (extra + 1.2f))
}

private const val MaxPull = 3f
