package org.example.movique.ui.components.topbar

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.unit.dp
import org.example.movique.theme.BarCornerRadius

/** The faint line along a bar's edge that faces the content, shared by the top and bottom bars. */
val BarRimColor: Color
	@Composable get() = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)

/** The glow the rim takes on at the selected tab. */
val BarGlowColor: Color
	@Composable get() = MaterialTheme.colorScheme.primary

val BarRimWidth = 1.5.dp
/** How far the glow spreads along the rim either side of the selected tab. */
val BarGlowRadius = 40.dp
const val BarGlowAlpha = 0.9f
/** How far in from each screen edge the rim takes to fade in, so it never just stops at the edge. */
val BarRimFade = 22.dp

/**
 * Strokes [path] with [brush], easing it out to nothing towards both ends of the bar: the left
 * and right edges, or the top and bottom ones when [vertical] (the drawer's side edge). The stroke
 * goes on its own layer, then an alpha ramp is masked over it.
 */
fun DrawScope.drawRim(path: Path, brush: Brush, vertical: Boolean = false) {
	val w = size.width
	val h = size.height
	val length = if (vertical) h else w
	val f = (BarRimFade.toPx() / length).coerceAtMost(0.5f)
	// The layer reaches well past the bounds across the rim: the bump's tip (and its spring
	// overshoot) and the stroke's half width stick out, and must not be clipped by the layer.
	val pad = 24.dp.toPx()
	val layer = if (vertical) Rect(-pad, 0f, w + pad, h) else Rect(0f, -pad, w, h + pad)
	drawIntoCanvas { it.saveLayer(layer, Paint()) }
	drawPath(path, brush, style = Stroke(BarRimWidth.toPx()))
	// Ease-in-out ramp at both ends (smoothstep-ish stops), solid across the middle.
	val ramp = listOf(0f to 0f, 0.3f to 0.15f, 0.6f to 0.55f, 0.85f to 0.9f, 1f to 1f)
	val stops = (ramp.map { (t, a) -> t * f to Color.Black.copy(alpha = a) } +
		ramp.reversed().map { (t, a) -> 1f - t * f to Color.Black.copy(alpha = a) }).toTypedArray()
	val mask = if (vertical) Brush.verticalGradient(*stops, startY = 0f, endY = h)
		else Brush.horizontalGradient(*stops, startX = 0f, endX = w)
	drawRect(mask, topLeft = layer.topLeft, size = layer.size, blendMode = BlendMode.DstIn)
	drawIntoCanvas { it.restore() }
}

/**
 * Draws the top bars' rim along their rounded bottom edge (see TopBarShape), so the bar reads
 * against the content under it. [glowAt], on bars with tabs, is where the selected tab is, as a
 * share of the bar's width (0.5 = the middle); the rim glows there. Read in the draw phase, so a
 * glow that follows a pager swipe never recomposes.
 */
@Composable
fun Modifier.topBarRim(glowAt: (() -> Float)? = null): Modifier {
	val rim = BarRimColor
	val glow = BarGlowColor.copy(alpha = BarGlowAlpha)
	return drawWithContent {
		// Rim first, then the bar's content on top, so tab indicators sit in front of it.
		val stroke = BarRimWidth.toPx()
		val r = BarCornerRadius.toPx()
		val w = size.width
		val y = size.height - stroke / 2 // inside the bounds, so a clipped bar still shows it
		val path = Path().apply {
			moveTo(0f, y - r)
			arcTo(Rect(0f, y - 2 * r, 2 * r, y), 180f, -90f, false)
			lineTo(w - r, y)
			arcTo(Rect(w - 2 * r, y - 2 * r, w, y), 90f, -90f, false)
		}
		val brush = glowAt?.let { at ->
			Brush.radialGradient(0f to glow, 1f to rim, center = Offset(at() * w, y), radius = BarGlowRadius.toPx())
		}
		drawRim(path, brush ?: SolidColor(rim))
		drawContent()
	}
}
