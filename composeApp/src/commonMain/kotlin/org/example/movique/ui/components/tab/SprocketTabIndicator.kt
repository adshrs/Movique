package org.example.movique.ui.components.tab

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp

/** Size of one hole; also used to centre the indicator on the tab row's divider. */
val SprocketHoleHeight = 3.5.dp
private val HoleWidth = 7.dp
private val HoleGap = 3.dp
private const val HOLES = 3

/**
 * Selected-tab indicator drawn as three film sprocket holes (the app's film-strip motif, as on the
 * sheet drag handle). Static: the tab row moves it with its standard indicator animation.
 */
@Composable
fun SprocketTabIndicator(modifier: Modifier = Modifier) {
	val color = MaterialTheme.colorScheme.primary
	Canvas(modifier.size(width = HoleWidth * HOLES + HoleGap * (HOLES - 1), height = SprocketHoleHeight)) {
		val holeW = HoleWidth.toPx()
		val gap = HoleGap.toPx()
		val radius = CornerRadius(1.5.dp.toPx())
		for (i in 0 until HOLES) {
			drawRoundRect(
				color = color,
				topLeft = Offset(i * (holeW + gap), 0f),
				size = Size(holeW, size.height),
				cornerRadius = radius
			)
		}
	}
}
