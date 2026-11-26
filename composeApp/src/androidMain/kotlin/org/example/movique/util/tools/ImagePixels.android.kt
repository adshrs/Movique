package org.example.movique.util.tools

import android.graphics.Bitmap
import android.os.Build
import androidx.core.graphics.scale
import coil3.BitmapImage
import coil3.Image

actual fun Image.toScaledArgbPixels(width: Int, height: Int): IntArray? {
	val source = (this as? BitmapImage)?.bitmap ?: return null
	// Coil decodes to hardware bitmaps by default, whose pixels can't be read directly.
	val readable = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && source.config == Bitmap.Config.HARDWARE) {
		source.copy(Bitmap.Config.ARGB_8888, false) ?: return null
	} else {
		source
	}
	val scaled = readable.scale(width, height)
	val pixels = IntArray(width * height)
	scaled.getPixels(pixels, 0, width, 0, 0, width, height)
	// Recycle only the copies made here, never Coil's cached bitmap.
	if (scaled !== readable) scaled.recycle()
	if (readable !== source) readable.recycle()
	return pixels
}
