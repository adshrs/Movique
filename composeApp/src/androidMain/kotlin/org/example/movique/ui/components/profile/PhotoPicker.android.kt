package org.example.movique.ui.components.profile

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.min

@Composable
actual fun rememberPhotoPicker(onPicked: (ByteArray) -> Unit): () -> Unit {
	val context = LocalContext.current.applicationContext
	val scope = rememberCoroutineScope()
	val latest by rememberUpdatedState(onPicked)
	// The system Photo Picker: no storage permission, and the user only shares the one photo.
	val launcher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
		if (uri != null) scope.launch {
			val jpeg = withContext(Dispatchers.IO) { squareJpeg(context, uri) }
			if (jpeg != null) latest(jpeg)
		}
	}
	return remember(launcher) {
		{ launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
	}
}

private fun squareJpeg(context: Context, uri: Uri): ByteArray? = runCatching {
	val decoded = decode(context, uri) ?: return null
	val side = min(decoded.width, decoded.height)
	val cropped = Bitmap.createBitmap(decoded, (decoded.width - side) / 2, (decoded.height - side) / 2, side, side)
	val target = min(side, ProfilePhotoSize)
	val scaled = if (target == side) cropped else Bitmap.createScaledBitmap(cropped, target, target, true)
	ByteArrayOutputStream().use { out ->
		scaled.compress(Bitmap.CompressFormat.JPEG, 90, out)
		out.toByteArray()
	}
}.getOrNull()

/** Decoded already near the size needed, so a 50-megapixel photo never sits in memory whole. */
private fun decode(context: Context, uri: Uri): Bitmap? =
	if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
		// ImageDecoder also turns the photo upright from its EXIF orientation.
		ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
			val scale = ProfilePhotoSize.toFloat() / min(info.size.width, info.size.height)
			if (scale < 1f) decoder.setTargetSize(max(1, (info.size.width * scale).toInt()), max(1, (info.size.height * scale).toInt()))
			decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
		}
	} else {
		val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
		context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
		var sample = 1
		while (min(bounds.outWidth, bounds.outHeight) / (sample * 2) >= ProfilePhotoSize) sample *= 2
		context.contentResolver.openInputStream(uri)?.use {
			BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
		}
	}
