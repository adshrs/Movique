package org.example.movique.util.tools

import androidx.compose.material3.ColorScheme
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

/**
 * The hue (0–360°) that best characterises [image]: colourful pixels are sorted into hue buckets,
 * weighted towards saturated, mid-bright ones, and the strongest bucket wins. Picking a bucket
 * instead of averaging keeps a red suit red next to a blue sky (an average would be grey-purple).
 * Returns null for images with no real colour (black-and-white stills, very dark scenes).
 */
fun dominantHue(image: Image): Float? {
	if (image.width <= 0 || image.height <= 0) return null
	val sampleHeight = (SAMPLE_WIDTH * image.height / image.width).coerceAtLeast(1)
	val pixels = image.toScaledArgbPixels(SAMPLE_WIDTH, sampleHeight) ?: return null
	val bucketCount = 24
	val weights = DoubleArray(bucketCount)
	val hueSums = DoubleArray(bucketCount)
	for (argb in pixels) {
		val r = ((argb shr 16) and 0xFF) / 255f
		val g = ((argb shr 8) and 0xFF) / 255f
		val b = (argb and 0xFF) / 255f
		val max = maxOf(r, g, b)
		val min = minOf(r, g, b)
		val chroma = max - min
		if (max < 0.16f || chroma < 0.08f) continue // too dark or too grey to have a hue
		val saturation = chroma / max
		val weight = saturation * saturation * max * (1.15f - max)
		val hue = when (max) {
			r -> 60f * (((g - b) / chroma) % 6f)
			g -> 60f * ((b - r) / chroma + 2f)
			else -> 60f * ((r - g) / chroma + 4f)
		}.let { if (it < 0f) it + 360f else it }
		val bucket = (hue / 360f * bucketCount).toInt().coerceIn(0, bucketCount - 1)
		weights[bucket] += weight.toDouble()
		hueSums[bucket] += (hue * weight).toDouble()
	}
	val best = weights.indices.maxBy { weights[it] }
	if (weights[best] < pixels.size * 0.004) return null
	return (hueSums[best] / weights[best]).toFloat()
}

/**
 * The details page's surfaces in [hue]: the page and its cards take a clear tint of the movie's
 * colour, keeping each theme's lightness ladder (cards lighter than the page in both themes) so
 * text contrast is unchanged. Light: pale tints. Dark: deep, near-black tints.
 */
fun ColorScheme.tintedWith(hue: Float, isDark: Boolean): ColorScheme =
	// Dark: very dark colours carry little visible hue, so saturation is higher than in light.
	if (isDark) copy(
		background = Color.hsl(hue, 0.55f, 0.09f),
		surface = Color.hsl(hue, 0.40f, 0.15f),
		surfaceContainerLow = Color.hsl(hue, 0.45f, 0.12f),
		surfaceContainer = Color.hsl(hue, 0.40f, 0.145f),
		surfaceContainerHigh = Color.hsl(hue, 0.36f, 0.175f),
		surfaceContainerHighest = Color.hsl(hue, 0.32f, 0.205f),
		surfaceVariant = Color.hsl(hue, 0.30f, 0.23f)
	) else copy(
		background = Color.hsl(hue, 0.30f, 0.86f),
		surface = Color.hsl(hue, 0.28f, 0.89f),
		surfaceContainerLow = Color.hsl(hue, 0.28f, 0.89f),
		surfaceContainer = Color.hsl(hue, 0.26f, 0.93f),
		surfaceContainerHigh = Color.hsl(hue, 0.24f, 0.95f),
		surfaceContainerHighest = Color.hsl(hue, 0.22f, 0.97f),
		surfaceVariant = Color.hsl(hue, 0.20f, 0.82f)
	)

/** Dominant hue per backdrop path, remembered for the session so revisits are tinted from frame one. */
object PageHueCache {
	private val hues = mutableMapOf<String, Float>()
	operator fun get(backdropPath: String): Float? = hues[backdropPath]
	operator fun set(backdropPath: String, hue: Float) { hues[backdropPath] = hue }
}
