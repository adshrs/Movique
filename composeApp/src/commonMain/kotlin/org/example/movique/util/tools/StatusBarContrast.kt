package org.example.movique.util.tools

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.IntSize
import coil3.Image
import kotlin.math.max
import kotlin.math.roundToInt

private const val SAMPLE_WIDTH = 96

/**
 * Average color of the part of [image] that sits under the status bar, when the image is drawn with
 * `ContentScale.Crop` into a container of [containerSize] placed at the top of the screen.
 */
fun averageColorUnderStatusBar(image: Image, containerSize: IntSize, statusBarHeightPx: Int): Color? {
	if (image.width <= 0 || image.height <= 0 || containerSize.width <= 0 || containerSize.height <= 0) return null
	val sampleHeight = (SAMPLE_WIDTH * image.height / image.width).coerceAtLeast(1)
	val pixels = image.toScaledArgbPixels(SAMPLE_WIDTH, sampleHeight) ?: return null

	// ContentScale.Crop scales the image to cover the container, centred; work out which image rows/columns are visible.
	val scale = max(containerSize.width.toFloat() / image.width, containerSize.height.toFloat() / image.height)
	val visibleWidth = containerSize.width / scale
	val visibleHeight = containerSize.height / scale
	val left = (image.width - visibleWidth) / 2f
	val top = (image.height - visibleHeight) / 2f
	val toSample = SAMPLE_WIDTH.toFloat() / image.width

	val x0 = (left * toSample).toInt().coerceIn(0, SAMPLE_WIDTH - 1)
	val x1 = ((left + visibleWidth) * toSample).roundToInt().coerceIn(x0 + 1, SAMPLE_WIDTH)
	val y0 = (top * toSample).toInt().coerceIn(0, sampleHeight - 1)
	val y1 = ((top + statusBarHeightPx / scale) * toSample).roundToInt().coerceIn(y0 + 1, sampleHeight)

	var r = 0L
	var g = 0L
	var b = 0L
	for (y in y0 until y1) {
		for (x in x0 until x1) {
			val argb = pixels[y * SAMPLE_WIDTH + x]
			r += (argb shr 16) and 0xFF
			g += (argb shr 8) and 0xFF
			b += argb and 0xFF
		}
	}
	val count = (y1 - y0) * (x1 - x0)
	return Color((r / count).toInt(), (g / count).toInt(), (b / count).toInt())
}

/** Whether dark icons contrast better than light icons against [background] (WCAG contrast ratio). */
fun prefersDarkIcons(background: Color): Boolean {
	val luminance = background.luminance()
	val contrastWithBlack = (luminance + 0.05f) / 0.05f
	val contrastWithWhite = 1.05f / (luminance + 0.05f)
	return contrastWithBlack >= contrastWithWhite
}
