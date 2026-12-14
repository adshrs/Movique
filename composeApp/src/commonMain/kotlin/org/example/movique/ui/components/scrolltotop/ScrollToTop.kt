package org.example.movique.ui.components.scrolltotop

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.example.movique.getPlatform
import org.example.movique.ui.components.bottombar.LocalBottomBarVisible

/** The app's bottom bar: 52dp plus the bottom inset it keeps clear (see App). */
private val BottomBarHeight = 52.dp
private val Gap = 16.dp
private val ButtonSize = 44.dp

/**
 * A small round "back to top" button, bottom-right, that pops in once the list is scrolled a
 * fair way down and out again near the top. Sits just above the bottom bar ([aboveBottomBar]),
 * or above the system bar on screens without one.
 *
 * Put it last in the screen's root Box; pair it with [rememberScrolledFar] and [scrollToTop].
 */
@Composable
fun BoxScope.ScrollToTopButton(
	visible: Boolean,
	onClick: () -> Unit,
	modifier: Modifier = Modifier,
	aboveBottomBar: Boolean = LocalBottomBarVisible.current
) {
	val haptics = LocalHapticFeedback.current
	val systemBottom = WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom).asPaddingValues().calculateBottomPadding()
	val bottom: Dp = if (aboveBottomBar) {
		val cap = remember { getPlatform().bottomBarInsetCap }
		(cap?.let { minOf(systemBottom, it) } ?: systemBottom) + BottomBarHeight + Gap
	} else systemBottom + Gap
	AnimatedVisibility(
		visible = visible,
		modifier = modifier.align(Alignment.BottomEnd).padding(end = Gap, bottom = bottom),
		enter = fadeIn() + scaleIn(spring(dampingRatio = 0.6f, stiffness = 500f), initialScale = 0.6f),
		exit = fadeOut() + scaleOut(targetScale = 0.6f)
	) {
		Surface(
			onClick = {
				haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
				onClick()
			},
			shape = CircleShape,
			color = MaterialTheme.colorScheme.surfaceContainerHighest,
			contentColor = MaterialTheme.colorScheme.onSurface,
			shadowElevation = 6.dp,
			modifier = Modifier
				.size(ButtonSize)
				.border(BorderStroke(0.5.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)), CircleShape)
		) {
			Icon(
				Icons.Rounded.KeyboardArrowUp,
				contentDescription = "Scroll to top",
				modifier = Modifier.padding(10.dp)
			)
		}
	}
}

/** True once the list is past its first [threshold] items: far enough that getting back is a chore. */
@Composable
fun rememberScrolledFar(state: LazyListState, threshold: Int = 4): Boolean {
	val far by remember(state, threshold) { derivedStateOf { state.firstVisibleItemIndex >= threshold } }
	return far
}

@Composable
fun rememberScrolledFar(state: LazyGridState, threshold: Int = 12): Boolean {
	val far by remember(state, threshold) { derivedStateOf { state.firstVisibleItemIndex >= threshold } }
	return far
}

/**
 * Back to the top, smoothly but never slowly: from far down it jumps to a few items above the
 * top first, so the animation is always short.
 */
suspend fun LazyListState.scrollToTop() {
	if (firstVisibleItemIndex > 6) scrollToItem(4)
	animateScrollToItem(0)
}

suspend fun LazyGridState.scrollToTop() {
	if (firstVisibleItemIndex > 18) scrollToItem(12)
	animateScrollToItem(0)
}

/** A click handler that runs [action] (e.g. `listState.scrollToTop()`) in this composition's scope. */
@Composable
fun rememberScrollToTop(action: suspend () -> Unit): () -> Unit {
	val scope = rememberCoroutineScope()
	return { scope.launch { action() } }
}
