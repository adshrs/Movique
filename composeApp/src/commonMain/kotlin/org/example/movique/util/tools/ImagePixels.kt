package org.example.movique.util.tools

import coil3.Image

/**
 * Returns the image scaled down to [width] x [height] as ARGB pixels (row-major), or `null` if it can't be read.
 * Meant for small sizes: callers use it to sample colors, not to render.
 */
expect fun Image.toScaledArgbPixels(width: Int, height: Int): IntArray?
