package org.example.movique.ui.components.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.group
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/*
 * "My Library" icon: a media shelf. A slim case, a wide case with a small play mark (so it reads
 * as films and shows, not books) and a third case leaning against them, standing on a shelf.
 * Spans x 2..22 and y 4..21.2, the same footprint as the Material Home/Search/Person icons beside it.
 */

private class Case(val x: Float, val y: Float, val w: Float, val h: Float, val r: Float)

private val SlimCase = Case(4f, 6f, 3.4f, 12f, 1f)
private val WideCase = Case(8.6f, 4f, 5.2f, 14f, 1.2f)
private val LeaningCase = Case(15.6f, 5.5f, 3.4f, 12.5f, 1f)

/** The leaning case tips right around its bottom-centre corner. */
private const val LeanDegrees = 16f
private val LeanPivotX = LeaningCase.x + LeaningCase.w / 2
private val LeanPivotY = LeaningCase.y + LeaningCase.h

private const val OutlineWidth = 1.6f

/** A rounded rectangle; [inset] shrinks it by that much on every side (for stroked outlines). */
private fun PathBuilder.roundRect(c: Case, inset: Float = 0f) {
	val x = c.x + inset
	val y = c.y + inset
	val w = c.w - 2 * inset
	val h = c.h - 2 * inset
	val r = (c.r - inset).coerceAtLeast(0.3f)
	moveTo(x + r, y)
	horizontalLineTo(x + w - r)
	arcTo(r, r, 0f, false, true, x + w, y + r)
	verticalLineTo(y + h - r)
	arcTo(r, r, 0f, false, true, x + w - r, y + h)
	horizontalLineTo(x + r)
	arcTo(r, r, 0f, false, true, x, y + h - r)
	verticalLineTo(y + r)
	arcTo(r, r, 0f, false, true, x + r, y)
	close()
}

/** The play mark on the wide case's spine. */
private fun PathBuilder.play() {
	moveTo(10f, 9.3f)
	verticalLineToRelative(3.4f)
	lineToRelative(2.6f, -1.7f)
	close()
}

/** The shelf the cases stand on: a rounded bar, the same in both styles. */
private fun ImageVector.Builder.shelf() {
	path(fill = SolidColor(Color.Black)) {
		roundRect(Case(2f, 19.4f, 20f, 1.8f, 0.9f))
	}
}

/** Selected: solid cases, the play mark punched out of the wide one. */
val LibraryFilled: ImageVector by lazy {
	ImageVector.Builder("LibraryFilled", 24.dp, 24.dp, 24f, 24f).apply {
		path(fill = SolidColor(Color.Black), pathFillType = PathFillType.EvenOdd) {
			roundRect(SlimCase)
			roundRect(WideCase)
			play()
		}
		group(rotate = LeanDegrees, pivotX = LeanPivotX, pivotY = LeanPivotY) {
			path(fill = SolidColor(Color.Black)) { roundRect(LeaningCase) }
		}
		shelf()
	}.build()
}

/** Unselected: outlined cases with a small solid play mark. */
val LibraryOutlined: ImageVector by lazy {
	ImageVector.Builder("LibraryOutlined", 24.dp, 24.dp, 24f, 24f).apply {
		val inset = OutlineWidth / 2
		path(stroke = SolidColor(Color.Black), strokeLineWidth = OutlineWidth) {
			roundRect(SlimCase, inset)
			roundRect(WideCase, inset)
		}
		group(rotate = LeanDegrees, pivotX = LeanPivotX, pivotY = LeanPivotY) {
			path(stroke = SolidColor(Color.Black), strokeLineWidth = OutlineWidth) { roundRect(LeaningCase, inset) }
		}
		path(fill = SolidColor(Color.Black)) { play() }
		shelf()
	}.build()
}
