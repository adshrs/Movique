package org.example.movique.ui.components.sheet

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.example.movique.util.tools.cinematicGradientAlpha

private val SheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

// Same smoothstep curve as the backdrop overlay, but never transparent enough to hurt
// readability: see-through only around the handle, solid before the sheet's own text starts.
// (Text on the page behind would otherwise ghost through the header.)
private const val SHEET_TOP_ALPHA = 0.86f
private const val SHEET_MID_ALPHA = 1f
private const val SHEET_BOTTOM_ALPHA = 1f
private const val SHEET_MID_POSITION = 0.16f

/** The sheet background: the page colour in the app's cinematic gradient. */
@Composable
fun sheetGradientBrush(baseColor: Color = MaterialTheme.colorScheme.background, steps: Int = 64): Brush =
	Brush.verticalGradient(
		colors = List(steps) { i ->
			val t = i / (steps - 1f)
			baseColor.copy(
				alpha = cinematicGradientAlpha(t, SHEET_TOP_ALPHA, SHEET_MID_ALPHA, SHEET_BOTTOM_ALPHA, SHEET_MID_POSITION)
			)
		}
	)

/**
 * The app's bottom sheet: cinematic gradient background, a hairline edge like the cards, and the
 * film-strip drag handle. Use it instead of a bare ModalBottomSheet so every sheet matches.
 *
 * The gradient is drawn by the content column (M3 applies the sheet's own modifier before it moves
 * the sheet into place, so a background there is drawn in the wrong spot). That is also why the
 * handle lives in the column and the column handles the navigation-bar inset itself: the gradient
 * then runs to the bottom edge of the screen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoviqueBottomSheet(
	onDismissRequest: () -> Unit,
	sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
	content: @Composable ColumnScope.() -> Unit
) {
	val scope = rememberCoroutineScope()
	ModalBottomSheet(
		onDismissRequest = onDismissRequest,
		sheetState = sheetState,
		shape = SheetShape,
		containerColor = Color.Transparent, // the column below draws the background
		// Set explicitly: with a transparent container Material can't work it out, and on Android
		// it also picks the status bar icons from it (left unset, they turned dark in dark mode).
		contentColor = MaterialTheme.colorScheme.onSurface,
		tonalElevation = 0.dp,
		dragHandle = null,
		contentWindowInsets = { WindowInsets(0) }
	) {
		Column(
			modifier = Modifier
				.fillMaxWidth()
				.clip(SheetShape)
				.background(sheetGradientBrush())
				.border(BorderStroke(0.5.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)), SheetShape)
				.navigationBarsPadding()
		) {
			FilmStripDragHandle(
				sheetState = sheetState,
				modifier = Modifier.semantics {
					// What M3's own handle slot would offer screen-reader users.
					customActions = listOf(
						CustomAccessibilityAction("Close sheet") {
							scope.launch { sheetState.hide() }.invokeOnCompletion { onDismissRequest() }
							true
						}
					)
				}
			)
			content()
		}
	}
}
