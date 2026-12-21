package org.example.movique.ui.components.profile

import androidx.compose.runtime.Composable

/** The profile photo's side in pixels: sharp when opened full screen, still small on disk. */
internal const val ProfilePhotoSize = 1024

/**
 * Returns a function that opens the system's photo picker (no permission needed on either
 * platform). The chosen photo reaches [onPicked] centre-cropped to a square JPEG of at most
 * [ProfilePhotoSize] pixels. Nothing happens if the user cancels or the photo can't be read.
 */
@Composable
expect fun rememberPhotoPicker(onPicked: (ByteArray) -> Unit): () -> Unit
