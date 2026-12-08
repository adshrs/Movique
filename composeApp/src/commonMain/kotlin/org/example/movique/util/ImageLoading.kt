package org.example.movique.util

import coil3.ImageLoader
import coil3.PlatformContext
import coil3.disk.DiskCache
import coil3.intercept.Interceptor
import coil3.request.ErrorResult
import coil3.request.ImageResult
import coil3.util.DebugLogger
import coil3.util.Logger
import kotlinx.coroutines.delay

/**
 * The app's image loader: Coil's defaults plus [SelfHealingImages]. Debug builds log failed
 * loads.
 */
fun moviqueImageLoader(context: PlatformContext, debugBuild: Boolean): ImageLoader {
	lateinit var loader: ImageLoader
	loader = ImageLoader.Builder(context)
		.components { add(SelfHealingImages { loader.diskCache }) }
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
