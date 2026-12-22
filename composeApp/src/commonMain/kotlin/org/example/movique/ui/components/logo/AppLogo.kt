package org.example.movique.ui.components.logo

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import org.example.movique.theme.LocalIsDarkTheme

/**
 * The full-name logo: the app icon's three-stripe S, letters from the Righteous typeface, and the
 * icon's gold dot as the "o".
 *
 * [height] is the height of its tallest letter, the t; the width follows.
 */
@Composable
fun AppLogo(height: Dp, modifier: Modifier = Modifier) {
	val colors = if (LocalIsDarkTheme.current) DarkLogoColors else LightLogoColors
	val stripes = remember { List(3, ::stripeOfS) }
	val letters = remember { lettersPath() }
	Canvas(
		modifier
			.size(width = height * (LogoWidth / LogoHeight), height = height)
			.semantics { contentDescription = "Scenedot" }
	) {
		scale(size.height / LogoHeight, pivot = Offset.Zero) {
			stripes.forEachIndexed { index, stripe ->
				// A hair of overlap, so no background shows between the stripes.
				drawPath(stripe, colors.stripes[index], style = Stroke(Stripe + 0.5f))
			}
			drawPath(letters, colors.stripes.first())
			drawCircle(colors.dot, DotRadius, Offset(DotLeft + DotRadius, LogoHeight - DotRadius))
		}
	}
}

private class LogoColors(val stripes: List<Color>, val dot: Color)

// The icon's cream, gold and teal; the light theme's are brighter, over a deep teal, so they
// pop on its pale bars the way the icon's do on its dark background.
private val DarkLogoColors = LogoColors(listOf(Color(0xFFF6EBD6), Color(0xFFEDBE5A), Color(0xFF6FA5A0)), Color(0xFFEDBE5A))
private val LightLogoColors = LogoColors(listOf(Color(0xFF0F3B3D), Color(0xFFF5A800), Color(0xFF1E9C92)), Color(0xFFF5A800))

// The logo's own units; it's scaled to the size asked for.
private const val LogoWidth = 1906.7f
private const val LogoHeight = 320f
private const val DotLeft = 1473.6f
private const val DotRadius = 117f
private const val CapTop = 13.5f // the capitals stand a little below the t, as the typeface draws them
private const val Stripe = 24f

/** One stripe of the S, from the outer edge of its top bend (0) to the inner edge (2). */
private fun stripeOfS(index: Int): Path {
	val offset = (index - 1) * Stripe
	val top = CapTop + 1.5f * Stripe + offset
	val upper = 58.6f - offset // each stripe bends on its own radius, so all three keep their width
	val lower = 58.6f + offset
	val bendLeft = 94.6f
	val bendRight = 154.6f
	val arm = 14f
	return Path().apply {
		moveTo(bendRight + arm, top)
		lineTo(bendLeft, top)
		arcTo(Rect(Offset(bendLeft, top + upper), upper), -90f, -180f, forceMoveTo = false)
		lineTo(bendRight, top + 2 * upper)
		arcTo(Rect(Offset(bendRight, top + 2 * upper + lower), lower), -90f, 180f, forceMoveTo = false)
		lineTo(bendLeft - arm, top + 2 * upper + 2 * lower)
	}
}

private fun lettersPath() = Path().apply {
	val e = PathParser().parsePathString(LetterE).toPath()
	addPath(PathParser().parsePathString(LetterC).toPath(), Offset(269.3f, 0f))
	addPath(e, Offset(498f, 0f))
	addPath(PathParser().parsePathString(LetterN).toPath(), Offset(737.7f, 0f))
	addPath(e, Offset(969.3f, 0f))
	addPath(PathParser().parsePathString(LetterD).toPath(), Offset(1206f, 0f))
	addPath(PathParser().parsePathString(LetterT).toPath(), Offset(1731.6f, 0f))
}

// Outlines from Righteous (Copyright 2011 Astigmatic, SIL Open Font License 1.1), so the app doesn't
// carry a whole font for one word.
private const val LetterC =
	"M212.7 136.6L169.9 179.6Q166.7 170.6 161.2 163.4Q155.6 156.3 148.7 151.3Q141.7 146.4 133.6 143.9Q125.5 141.3 116.9 141.3Q105 141.3 94.4 146.2Q83.8 151.1 76 160Q68.2 168.9 63.7 181.1Q59.2 193.2 59.2 208Q59.2 220 63.7 230.4Q68.2 240.9 76 248.8Q83.8 256.7 94.4 261.2Q105 265.7 116.9 265.7Q125.5 265.7 133.4 263.4Q141.3 261 148.2 256.6Q155.2 252.2 160.6 245.9Q166.1 239.6 169.5 231.9L212.3 274.9Q204.1 286.4 193.6 295.6Q183 304.8 170.7 311.2Q158.4 317.6 144.8 321Q131.2 324.3 116.9 324.3Q92.8 324.3 71.5 315.2Q50.2 306.1 34.3 290.3Q18.4 274.5 9.2 253.3Q0 232.1 0 208Q0 181.7 9.2 158.8Q18.4 136 34.3 119Q50.2 102 71.5 92.1Q92.8 82.3 116.9 82.3Q131.2 82.3 145 85.9Q158.8 89.6 171.3 96.5Q183.8 103.5 194.4 113.5Q205 123.6 212.7 136.6Z"
private const val LetterE =
	"M103.2 264Q106.7 265.1 110.1 265.4Q113.5 265.7 116.9 265.7Q125.5 265.7 133.4 263.4Q141.3 261 148.2 256.6Q155.2 252.2 160.6 245.9Q166.1 239.6 169.5 231.9L212.3 274.9Q204.1 286.4 193.6 295.6Q183 304.8 170.7 311.2Q158.4 317.6 144.8 321Q131.2 324.3 116.9 324.3Q92.8 324.3 71.5 315.3Q50.2 306.3 34.3 290.3Q18.4 274.3 9.2 252.1Q0 230 0 203.5Q0 176.4 9.2 153.9Q18.4 131.5 34.3 115.6Q50.2 99.8 71.5 91.1Q92.8 82.3 116.9 82.3Q131.2 82.3 144.9 85.7Q158.6 89.1 170.9 95.6Q183.2 102 193.9 111.3Q204.6 120.6 212.7 132.1ZM133.2 143.6Q129.1 142.2 125.2 141.7Q121.2 141.3 116.9 141.3Q105 141.3 94.4 145.7Q83.8 150.1 76 158.2Q68.2 166.3 63.7 177.7Q59.2 189.2 59.2 203.5Q59.2 206.7 59.5 210.8Q59.9 214.8 60.6 219Q61.3 223.2 62.4 227Q63.5 230.9 65.2 233.9Z"
private const val LetterN =
	"M58.4 320L0 320L0 91.1L14.1 91.1L33.3 113.3Q47.5 100.5 65.3 93.5Q83.2 86.6 102.6 86.6Q123.6 86.6 142.2 94.6Q160.7 102.6 174.6 116.6Q188.5 130.6 196.6 149.3Q204.6 168 204.6 189.2L204.6 320L146.2 320L146.2 189.2Q146.2 180.2 142.8 172.2Q139.4 164.2 133.4 158.2Q127.4 152.2 119.5 148.8Q111.6 145.4 102.6 145.4Q93.4 145.4 85.3 148.8Q77.2 152.2 71.2 158.2Q65.2 164.2 61.8 172.2Q58.4 180.2 58.4 189.2Z"
private const val LetterD =
	"M245.6 166.7Q245.6 187.9 240.2 207.5Q234.7 227 224.7 244Q214.6 261 200.7 275Q186.8 289 169.7 299.1Q152.6 309.1 133.1 314.5Q113.5 320 92.3 320L0 320L0 13.5L92.3 13.5Q113.5 13.5 133.1 18.9Q152.6 24.4 169.7 34.4Q186.8 44.5 200.7 58.5Q214.6 72.5 224.7 89.5Q234.7 106.5 240.2 126Q245.6 145.6 245.6 166.7ZM184.3 166.7Q184.3 147.7 177.1 131Q169.9 114.4 157.4 101.9Q144.9 89.4 128.1 82.1Q111.4 74.8 92.3 74.8L61.8 74.8L61.8 258.7L92.3 258.7Q111.4 258.7 128.1 251.5Q144.9 244.3 157.4 231.8Q169.9 219.3 177.1 202.5Q184.3 185.8 184.3 166.7Z"
private const val LetterT =
	"M130.8 320Q109.7 320 91.1 312Q72.5 304 58.5 290Q44.5 276 36.4 257.4Q28.4 238.8 28.4 217.6L28.4 149.6L0 149.6L0 91.5L28.4 91.5L28.4 0L86.6 0L86.6 91.5L175.1 91.5L175.1 149.6L86.6 149.6L86.6 217.6Q86.6 226.8 90 234.8Q93.4 242.8 99.4 248.8Q105.4 254.8 113.5 258.3Q121.6 261.9 130.8 261.9L175.1 261.9L175.1 320Z"
