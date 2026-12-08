package org.example.movique.util.tools

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/**
 * Lets a card scroll its list(s) so it is fully visible: [modifier] goes on the card, [reveal]
 * is called on tap. Works for any scrolling parent (rows, grids, columns, nested). Lists in this app
 * draw under the top bar, bottom bar, details action bar and keyboard, so the request includes room
 * for those: a card is only "visible" when it is clear of them too. Scrolls only as much as needed.
 */
class FullyVisibleRequest(
	val modifier: Modifier,
	/** Scrolls the card into view, then runs the given callback (e.g. to open a popup where the card now is). */
	val revealThen: (then: () -> Unit) -> Unit
) {
	fun reveal() = revealThen {}
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun rememberFullyVisibleRequest(): FullyVisibleRequest {
	val requester = remember { BringIntoViewRequester() }
	val scope = rememberCoroutineScope()
	val density = LocalDensity.current
	val top = WindowInsets.statusBars.getTop(density) + with(density) { 72.dp.toPx() }
	// The keyboard pushes the bottom bar up, so it counts as hidden too. Read when tapped, not
	// while composing, so cards don't recompose while the keyboard animates.
	val bottomInsets = WindowInsets.ime.union(WindowInsets.navigationBars)
	val bottomBars = with(density) { 96.dp.toPx() }
	val side = with(density) { 16.dp.toPx() }
	var size by remember { mutableStateOf(IntSize.Zero) }
	return remember(requester, top, bottomInsets, side) {
		FullyVisibleRequest(
			modifier = Modifier.onSizeChanged { size = it }.bringIntoViewRequester(requester),
			revealThen = { then ->
				scope.launch {
					requester.bringIntoView(
						Rect(-side, -top, size.width + side, size.height + bottomInsets.getBottom(density) + bottomBars)
					)
					then()
				}
			}
		)
	}
}
