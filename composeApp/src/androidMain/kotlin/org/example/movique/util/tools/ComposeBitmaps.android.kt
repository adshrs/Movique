package org.example.movique.util.tools

import android.graphics.Bitmap
import android.os.Build
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap

actual fun Bitmap.toComposeImage(): ImageBitmap = asImageBitmap()

actual fun ImageBitmap.toCoilBitmap(): Bitmap {
	val drawn = asAndroidBitmap()
	// Uploads to the GPU here, off the main thread, rather than in the middle of an animation.
	// From Android 9, as Coil does: hardware bitmaps are unreliable before that.
	if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return drawn
	return drawn.copy(Bitmap.Config.HARDWARE, false) ?: drawn
}
