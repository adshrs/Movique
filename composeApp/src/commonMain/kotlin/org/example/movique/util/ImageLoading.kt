package org.example.movique.util

import coil3.ImageLoader
import coil3.PlatformContext
import coil3.disk.DiskCache
import coil3.intercept.Interceptor
import coil3.request.ErrorResult
import coil3.request.ImageResult
import coil3.size.Dimension
import coil3.util.DebugLogger
import coil3.util.Logger
import kotlinx.coroutines.delay

/**
 * The app's image loader: Coil's defaults plus [TmdbSizing] (every TMDB image fetched at the size
 * its slot needs on this screen) and [SelfHealingImages]. Debug builds log failed loads.
 */
fun moviqueImageLoader(context: PlatformContext, debugBuild: Boolean): ImageLoader {
	lateinit var loader: ImageLoader
	loader = ImageLoader.Builder(context)
		.components {
			// Sizing first, so self-healing sees (and evicts) the URL actually fetched.
			add(TmdbSizing)
			add(SelfHealingImages { loader.diskCache })
		}
		.apply { if (debugBuild) logger(DebugLogger(minLevel = Logger.Level.Warn)) }
		.build()
	return loader
}

/**
 * A poster that fails to load gets one more try, fresh from the network.
 *
 * Why: now and then a download ends up in the disk cache as an empty file (seen on the S22: 7 of
 * ~3,100 posters, on different days). Coil then reads that file every time and fails every time,
 * so the same title stays blank for good. On any failure this drops the cached copy and fetches
 * again; a passing network blip gets a second chance the same way.
 */
private class SelfHealingImages(private val diskCache: () -> DiskCache?) : Interceptor {
	override suspend fun intercept(chain: Interceptor.Chain): ImageResult {
		val result = chain.proceed()
		val url = chain.request.data as? String ?: return result
		if (result !is ErrorResult || url.endsWith("/null")) return result // no image to get
		diskCache()?.remove(chain.request.diskCacheKey ?: url)
		delay(RetryAfterMs)
		return chain.proceed()
	}

	private companion object {
		const val RetryAfterMs = 500L
	}
}

/**
 * Fetches each TMDB image at the size its slot really needs, on this screen.
 *
 * Call sites write a TMDB URL with any size ("w500", "w1280"); that size is only a hint of the
 * image's shape (see [tmdbSizedUrl]). Coil resolves the slot's size in pixels from the layout,
 * so the same card gets a small file on a phone and a sharp, larger one on a tablet, a foldable
 * or in landscape, and never more than it can show. Coil still decodes to the slot's size, so
 * memory use follows what's on screen, not the file.
 */
private object TmdbSizing : Interceptor {
	override suspend fun intercept(chain: Interceptor.Chain): ImageResult {
		val url = chain.request.data as? String ?: return chain.proceed()
		val width = (chain.size.width as? Dimension.Pixels)?.px
		val height = (chain.size.height as? Dimension.Pixels)?.px
		val sized = tmdbSizedUrl(url, width, height)
		if (sized == null || sized == url) return chain.proceed()
		return chain.withRequest(chain.request.newBuilder().data(sized).build()).proceed()
	}
}

private val TmdbImage = Regex("""^(https://image\.tmdb\.org/t/p/)(w\d+|original)(/.+)$""")

/** The widths TMDB serves (any of them works for posters, backdrops, profiles and logos). */
private val TmdbWidths = intArrayOf(92, 154, 185, 300, 342, 500, 780, 1280)

/** Hints that mean a wide image (backdrop): its height, not its width, can be what limits it. */
private val LandscapeHints = setOf("w300", "w780", "w1280", "original")

/**
 * [url] re-sized for a slot of [width] x [height] pixels; null if it isn't a TMDB image, or the
 * slot's size is unknown (then the URL's own size stands).
 *
 * Cropped to fill, an image needs to be as wide as the slot, or wider if the slot is taller than
 * the image's shape: a poster (2:3) or, for [LandscapeHints], a backdrop (16:9). The smallest TMDB
 * width that covers it wins, with 5% slack (too little to see) so a slot a few pixels over a size doesn't double the
 * download; past the biggest fixed width, "original".
 */
internal fun tmdbSizedUrl(url: String, width: Int?, height: Int?): String? {
	val match = TmdbImage.matchEntire(url) ?: return null
	val (base, hint, path) = match.destructured
	if (path == "/null") return null
	if (width == null && height == null) return null
	val aspect = if (hint in LandscapeHints) 16f / 9f else 2f / 3f
	val need = maxOf(width ?: 0, ((height ?: 0) * aspect).toInt()) * 0.95f
	val size = TmdbWidths.firstOrNull { it >= need }?.let { "w$it" } ?: "original"
	return base + size + path
}
