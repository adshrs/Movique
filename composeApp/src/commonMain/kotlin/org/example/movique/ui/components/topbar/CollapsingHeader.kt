package org.example.movique.ui.components.topbar

import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/*
 * Shared by the screens whose header is a collapsing title row over pinned tabs (Home, My Library):
 * the title row slides away with the finger (enterAlways scroll behavior), the tabs stay.
 */

/** Room that grows in above the pinned tabs as the title row collapses, so they don't sit cramped under the status bar. */
val CollapsedTabsTopGap = 10.dp

/** Goes right above the tab row inside the header. Measured at layout time: no recomposition per frame. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CollapsedTabsGap(state: TopAppBarState) {
	Spacer(
		Modifier.layout { _, constraints ->
			layout(constraints.maxWidth, (state.collapsedFraction * CollapsedTabsTopGap.toPx()).roundToInt()) {}
		}
	)
}

/**
 * Height of the space a list leaves for the floating header: the header's full height ([expandedHeaderPx],
 * measured while expanded) minus how far the title row has collapsed, plus [extra]. The list moves up
 * with the bar instead of leaving a gap under the tabs.
 */
@OptIn(ExperimentalMaterial3Api::class)
fun Modifier.collapsingHeaderSpace(
	state: TopAppBarState,
	expandedHeaderPx: () -> Float,
	extra: Dp = 0.dp
): Modifier = layout { _, constraints ->
	val height = expandedHeaderPx() + state.heightOffset + extra.toPx() +
		state.collapsedFraction * CollapsedTabsTopGap.toPx()
	layout(constraints.maxWidth, height.roundToInt().coerceAtLeast(0)) {}
}
