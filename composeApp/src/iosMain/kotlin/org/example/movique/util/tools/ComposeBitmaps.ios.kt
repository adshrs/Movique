package org.example.movique.util.tools

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asComposeImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import coil3.Bitmap

actual fun Bitmap.toComposeImage(): ImageBitmap = asComposeImageBitmap()

actual fun ImageBitmap.toCoilBitmap(): Bitmap = asSkiaBitmap()
