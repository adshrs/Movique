package org.example.movique.util.tools

import androidx.compose.ui.graphics.ImageBitmap
import coil3.Bitmap

/** This Coil bitmap for drawing with Compose; the pixels are shared, not copied. */
expect fun Bitmap.toComposeImage(): ImageBitmap

/** This image as a bitmap Coil can cache, ready for the GPU where the platform allows it. */
expect fun ImageBitmap.toCoilBitmap(): Bitmap
