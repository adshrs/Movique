package org.example.movique.ui.components.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/*
 * "My Library" icon: a stack of movie tickets. The front ticket has notched sides and a
 * perforated tear line; the two lines above it are the tickets piled up behind it.
 */

/**
 * The front ticket: rounded corners, a half-circle notch in each side. The whole stack spans
 * y 3..21 and x 2..22, the same footprint as the Material Home/Search/Person icons beside it.
 */
private fun PathBuilder.ticket() {
	moveTo(3f, 10.2f)
	arcToRelative(1f, 1f, 0f, false, true, 1f, -1f)
	horizontalLineToRelative(16f)
	arcToRelative(1f, 1f, 0f, false, true, 1f, 1f)
	verticalLineTo(12.4f)
	arcToRelative(2.25f, 2.25f, 0f, false, false, 0f, 4.5f)
	verticalLineTo(19.1f)
	arcToRelative(1f, 1f, 0f, false, true, -1f, 1f)
	horizontalLineTo(4f)
	arcToRelative(1f, 1f, 0f, false, true, -1f, -1f)
	verticalLineTo(16.9f)
	arcToRelative(2.25f, 2.25f, 0f, false, false, 0f, -4.5f)
	close()
}

private fun PathBuilder.rect(left: Float, top: Float, width: Float, height: Float) {
	moveTo(left, top)
	horizontalLineToRelative(width)
	verticalLineToRelative(height)
	horizontalLineToRelative(-width)
	close()
}

/** The tickets behind the front one, seen as two edges above it. */
private fun ImageVector.Builder.stackEdges(width: Float) {
	path(stroke = SolidColor(Color.Black), strokeLineWidth = width, strokeLineCap = StrokeCap.Round) {
		moveTo(5.5f, 6.2f); horizontalLineTo(18.5f)
		moveTo(8f, 3.8f); horizontalLineTo(16f)
	}
}

/** Selected: solid front ticket with the tear line punched out. */
val LibraryFilled: ImageVector by lazy {
	ImageVector.Builder("LibraryFilled", 24.dp, 24.dp, 24f, 24f).apply {
		path(fill = SolidColor(Color.Black), pathFillType = PathFillType.EvenOdd) {
			ticket()
			for (top in listOf(10.5f, 13.85f, 17.2f)) rect(14.3f, top, 1.4f, 1.6f)
		}
		stackEdges(1.8f)
	}.build()
}

/** Unselected: outlined ticket stack with a dashed tear line. */
val LibraryOutlined: ImageVector by lazy {
	ImageVector.Builder("LibraryOutlined", 24.dp, 24.dp, 24f, 24f).apply {
		path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f, strokeLineJoin = StrokeJoin.Round) {
			ticket()
		}
		path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.6f, strokeLineCap = StrokeCap.Round) {
			for (top in listOf(10.7f, 14.05f, 17.4f)) {
				moveTo(15f, top); verticalLineToRelative(1.2f)
			}
		}
		stackEdges(1.6f)
	}.build()
}
