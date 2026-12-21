package org.example.movique.data.repository

import androidx.compose.ui.graphics.ImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.Path.Companion.toPath
import org.jetbrains.compose.resources.decodeToImageBitmap

/** Where the profile photo is kept; each platform supplies a path in the app's own storage. */
const val PROFILE_PHOTO_PATH = "profilePhotoPath"

/**
 * The user's own profile photo: one small square JPEG in the app's storage, nothing uploaded.
 * [image] is shared by the Profile, the drawer and the bottom bar, so all three change together.
 */
class ProfilePhoto(path: String, private val fs: FileSystem = FileSystem.SYSTEM) {
	private val file = path.toPath()
	private val temp = "$path.tmp".toPath()

	// Read once, straight away: it's small, and showing initials first would flash on launch.
	private val _image = MutableStateFlow(runCatching { fs.read(file) { readByteArray() }.decodeToImageBitmap() }.getOrNull())
	val image: StateFlow<ImageBitmap?> = _image.asStateFlow()

	/** Saves [jpeg] as the photo. Returns false (keeping the old photo) if it can't be read or written. */
	suspend fun set(jpeg: ByteArray): Boolean = withContext(Dispatchers.IO) {
		val bitmap = runCatching { jpeg.decodeToImageBitmap() }.getOrNull() ?: return@withContext false
		runCatching {
			file.parent?.let { fs.createDirectories(it) }
			// Written beside it, then swapped in, so a crash mid-write can't leave half a photo.
			fs.write(temp) { write(jpeg) }
			fs.atomicMove(temp, file)
		}.onFailure { return@withContext false }
		_image.value = bitmap
		true
	}

	suspend fun clear() = withContext(Dispatchers.IO) {
		runCatching { fs.delete(file) }
		_image.value = null
	}
}
