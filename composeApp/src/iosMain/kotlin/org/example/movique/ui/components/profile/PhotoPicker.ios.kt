package org.example.movique.ui.components.profile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.useContents
import kotlinx.cinterop.usePinned
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.CGSizeMake
import platform.Foundation.NSData
import platform.PhotosUI.PHPickerConfiguration
import platform.PhotosUI.PHPickerFilter
import platform.PhotosUI.PHPickerResult
import platform.PhotosUI.PHPickerViewController
import platform.PhotosUI.PHPickerViewControllerDelegateProtocol
import platform.UIKit.UIApplication
import platform.UIKit.UIGraphicsImageRenderer
import platform.UIKit.UIGraphicsImageRendererFormat
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation
import platform.UIKit.UIViewController
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import platform.posix.memcpy
import kotlin.math.min

@Composable
actual fun rememberPhotoPicker(onPicked: (ByteArray) -> Unit): () -> Unit {
	val latest by rememberUpdatedState(onPicked)
	// The picker holds its delegate weakly, so it's kept here for as long as the screen is.
	val delegate = remember { PickerDelegate { latest(it) } }
	return remember {
		{
			val config = PHPickerConfiguration().apply {
				filter = PHPickerFilter.imagesFilter
				selectionLimit = 1
			}
			val picker = PHPickerViewController(configuration = config)
			picker.delegate = delegate
			topViewController()?.presentViewController(picker, animated = true, completion = null)
		}
	}
}

private class PickerDelegate(private val onPicked: (ByteArray) -> Unit) : NSObject(), PHPickerViewControllerDelegateProtocol {
	override fun picker(picker: PHPickerViewController, didFinishPicking: List<*>) {
		picker.dismissViewControllerAnimated(true, completion = null)
		val result = didFinishPicking.firstOrNull() as? PHPickerResult ?: return
		result.itemProvider.loadDataRepresentationForTypeIdentifier("public.image") { data, _ ->
			// Called off the main thread: the resize happens here, the hand-over on main.
			val jpeg = data?.let { UIImage(data = it) }?.let(::squareJpeg) ?: return@loadDataRepresentationForTypeIdentifier
			dispatch_async(dispatch_get_main_queue()) { onPicked(jpeg) }
		}
	}
}

/** Centre-cropped to a square, drawn upright (UIImage applies the EXIF orientation), as JPEG. */
@OptIn(ExperimentalForeignApi::class)
private fun squareJpeg(image: UIImage): ByteArray? {
	val (w, h) = image.size.useContents { width to height }
	if (w <= 0 || h <= 0) return null
	val side = min(w, h)
	val target = min(side, ProfilePhotoSize.toDouble())
	val scale = target / side
	val format = UIGraphicsImageRendererFormat.defaultFormat().apply { this.scale = 1.0 }
	val renderer = UIGraphicsImageRenderer(size = CGSizeMake(target, target), format = format)
	val square = renderer.imageWithActions { _ ->
		image.drawInRect(CGRectMake(-(w - side) / 2 * scale, -(h - side) / 2 * scale, w * scale, h * scale))
	}
	return UIImageJPEGRepresentation(square, 0.9)?.toByteArray()
}

@OptIn(ExperimentalForeignApi::class)
private fun NSData.toByteArray(): ByteArray {
	val size = length.toInt()
	if (size == 0) return ByteArray(0)
	return ByteArray(size).apply { usePinned { memcpy(it.addressOf(0), bytes, length) } }
}

/** The screen on top, so the picker opens over any sheet that's showing. */
@Suppress("DEPRECATION")
private fun topViewController(): UIViewController? {
	var top = UIApplication.sharedApplication.keyWindow?.rootViewController
	while (top?.presentedViewController != null) top = top.presentedViewController
	return top
}
