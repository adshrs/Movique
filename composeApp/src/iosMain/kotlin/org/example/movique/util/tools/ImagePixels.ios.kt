package org.example.movique.util.tools

import coil3.BitmapImage
import coil3.Image

actual fun Image.toScaledArgbPixels(width: Int, height: Int): IntArray? {
	val bitmap = (this as? BitmapImage)?.bitmap ?: return null
	if (bitmap.width <= 0 || bitmap.height <= 0) return null
	// Nearest-neighbour sampling at each cell centre; callers average many cells, so this is accurate enough.
	return IntArray(width * height) { i ->
		val x = ((i % width + 0.5f) * bitmap.width / width).toInt().coerceIn(0, bitmap.width - 1)
		val y = ((i / width + 0.5f) * bitmap.height / height).toInt().coerceIn(0, bitmap.height - 1)
		bitmap.getColor(x, y)
	}
}
