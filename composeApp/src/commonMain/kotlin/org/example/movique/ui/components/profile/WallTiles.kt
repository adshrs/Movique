package org.example.movique.ui.components.profile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PaintingStyle
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import coil3.Bitmap
import coil3.BitmapImage
import coil3.SingletonImageLoader
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.transformations
import coil3.size.Size
import coil3.transform.Transformation
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.example.movique.util.tools.toCoilBitmap
import org.example.movique.util.tools.toComposeImage
import kotlin.math.max
import kotlin.math.roundToInt

/** How a tile on the poster wall looks, in pixels. */
internal data class TileStyle(val width: Int, val height: Int, val corner: Float, val stroke: Float, val edge: Color)

/** The poster wall's finished tiles, by poster path. [ready] once they're in, or have had long enough. */
internal class WallTiles {
	val images = mutableStateMapOf<String, ImageBitmap>()
	var ready by mutableStateOf(false)
}

/**
 * Loads [posters] as finished tiles. Rounding and edging each poster while the tilted wall moves
 * costs the GPU two refreshes a frame (measured on an S22), so it's done once, off the main thread;
 * Coil keeps the results in memory, so coming back to the screen has them at once.
 */
@Composable
internal fun rememberWallTiles(posters: List<String>, style: TileStyle): WallTiles {
	val tiles = remember { WallTiles() }
	val context = LocalPlatformContext.current
	LaunchedEffect(posters, style) {
		val loader = SingletonImageLoader.get(context)
		val loads = posters.distinct().map { path ->
			launch {
				val request = ImageRequest.Builder(context)
					.data(poster(path, "w185"))
					.size(style.width, style.height)
					.transformations(WallTile(style))
					.build()
				val image = (loader.execute(request) as? SuccessResult)?.image as? BitmapImage
				if (image != null) tiles.images[path] = image.bitmap.toComposeImage()
			}
		}
		withTimeoutOrNull(LongestWaitMs) { loads.joinAll() }
		tiles.ready = true
	}
	return tiles
}

/** Longest the wall waits for its posters before sliding in; later ones appear where they belong. */
private const val LongestWaitMs = 700L

/** Clear pixels round a tile, so its edges stay smooth when it's drawn on a tilt. */
internal const val TileMargin = 2

/** Crops a poster to fill the tile, rounds its corners and draws the edge that sets it apart. */
private class WallTile(private val look: TileStyle) : Transformation() {
	override val cacheKey = "wall-tile-${look.width}x${look.height}-${look.corner}-${look.stroke}-${look.edge.toArgb()}"

	override suspend fun transform(input: Bitmap, size: Size): Bitmap {
		val source = input.toComposeImage()
		val tile = ImageBitmap(look.width + 2 * TileMargin, look.height + 2 * TileMargin)
		val canvas = Canvas(tile)
		val bounds = Rect(
			TileMargin.toFloat(), TileMargin.toFloat(),
			(TileMargin + look.width).toFloat(), (TileMargin + look.height).toFloat()
		)

		val scale = max(look.width / source.width.toFloat(), look.height / source.height.toFloat())
		val cropWidth = (look.width / scale).roundToInt().coerceIn(1, source.width)
		val cropHeight = (look.height / scale).roundToInt().coerceIn(1, source.height)
		canvas.save()
		canvas.clipPath(Path().apply { addRoundRect(RoundRect(bounds, CornerRadius(look.corner))) })
		canvas.drawImageRect(
			image = source,
			srcOffset = IntOffset((source.width - cropWidth) / 2, (source.height - cropHeight) / 2),
			srcSize = IntSize(cropWidth, cropHeight),
			dstOffset = IntOffset(TileMargin, TileMargin),
			dstSize = IntSize(look.width, look.height),
			paint = Paint().apply { filterQuality = FilterQuality.Medium }
		)
		canvas.restore()

		val inset = look.stroke / 2
		canvas.drawRoundRect(
			bounds.left + inset, bounds.top + inset, bounds.right - inset, bounds.bottom - inset,
			look.corner - inset, look.corner - inset,
			Paint().apply {
				color = look.edge
				style = PaintingStyle.Stroke
				strokeWidth = look.stroke
			}
		)
		return tile.toCoilBitmap()
	}
}
