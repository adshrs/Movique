package org.example.movique.ui.components.mediadetailssection

import androidx.compose.ui.draw.drawBehind

import androidx.compose.runtime.staticCompositionLocalOf

import org.example.movique.ui.components.hero.backdropExit
import org.example.movique.ui.components.hero.backdropReveal
import org.example.movique.ui.components.hero.rememberBackdropReveal

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import coil3.Image
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.size.Precision
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.example.movique.data.models.mediadetails.MovieDetailsResponseModel
import org.example.movique.data.models.mediadetails.TvSeriesDetailsResponseModel
import org.example.movique.theme.OverrideStatusBarIcons
import org.example.movique.util.tools.averageColorUnderStatusBar
import org.example.movique.util.tools.cinematicGradientAlpha
import org.example.movique.util.tools.prefersDarkIcons
import org.example.movique.util.tools.dominantHue
import org.example.movique.util.tools.smoothCinematicVerticalGradientBrush

// Shared by the fixed overlay here and the scrolling overlay in MediaDetailsScreen, so the status bar
// contrast calculation matches what is drawn.
private const val OVERLAY_TOP_ALPHA = 0.2f
private const val OVERLAY_MID_ALPHA = 0.1f
private const val OVERLAY_BOTTOM_ALPHA = 1f
private const val OVERLAY_MID_POSITION = 0.35f

// Faint scrim behind the status bar only, as a safety net for busy images. Tinted against the chosen icon color.
private const val STATUS_BAR_SCRIM_ALPHA = 0.25f
private const val STATUS_BAR_SCRIM_HEIGHT_FACTOR = 1.6f

@Composable
fun backdropOverlayBrush(): Brush = backdropOverlayBrush(MaterialTheme.colorScheme.background)

fun backdropOverlayBrush(baseColor: Color): Brush = Brush.verticalGradient(
	List(OVERLAY_STEPS) { i ->
		val t = i / (OVERLAY_STEPS - 1f)
		baseColor.copy(alpha = cinematicGradientAlpha(t, OVERLAY_TOP_ALPHA, OVERLAY_MID_ALPHA, OVERLAY_BOTTOM_ALPHA, OVERLAY_MID_POSITION))
	}
)

private const val OVERLAY_STEPS = 200

/**
 * The details page's background colour, read while drawing (not while composing), so the fade into
 * a movie's tint repaints the background without rebuilding the page. Null outside the details page.
 */
val LocalPageBackground = staticCompositionLocalOf<(() -> Color)?> { null }

/** Fills with the page background (draw phase, follows the tint fade). */
@Composable
fun Modifier.pageBackground(): Modifier {
	val color = LocalPageBackground.current
	val fallback = MaterialTheme.colorScheme.background
	return drawBehind { drawRect(color?.invoke() ?: fallback) }
}

/** The backdrop's cinematic gradient in the page background (draw phase, follows the tint fade). */
@Composable
fun Modifier.pageBackdropOverlay(): Modifier {
	val color = LocalPageBackground.current
	val fallback = MaterialTheme.colorScheme.background
	return drawBehind { drawRect(backdropOverlayBrush(color?.invoke() ?: fallback)) }
}

private fun backdropOverlayAlpha(t: Float): Float = cinematicGradientAlpha(
	t, OVERLAY_TOP_ALPHA, OVERLAY_MID_ALPHA, OVERLAY_BOTTOM_ALPHA, OVERLAY_MID_POSITION
)

/**
 * @param scrollOffset current scroll of the content drawn over the backdrop (it carries a second overlay).
 * @param topBarVisible when the opaque top bar is showing, the status bar goes back to the theme's icon color.
 */
@Composable
fun MediaBackdrop(
	mediaType: String,
	movie: MovieDetailsResponseModel?,
	tvSeries: TvSeriesDetailsResponseModel?,
	scrollOffset: () -> Int,
	topBarVisible: Boolean,
	onDominantHue: (Float?) -> Unit = {}
) {
	val backdropPath = when (mediaType) {
		"movie" -> movie?.backdropPath
		"tv" -> tvSeries?.backdropPath
		else -> null
	}
	val background = MaterialTheme.colorScheme.background
	val density = LocalDensity.current
	val statusBarPx = WindowInsets.statusBars.getTop(density)

	var containerSize by remember { mutableStateOf(IntSize.Zero) }
	var loadedImage by remember(backdropPath) { mutableStateOf<Image?>(null) }
	var colorUnderStatusBar by remember(backdropPath) { mutableStateOf<Color?>(null) }
	val reveal = rememberBackdropReveal(backdropPath) // plays when the image arrives

	// The backdrop's characteristic hue, for the light theme's tinted page.
	LaunchedEffect(loadedImage) {
		val image = loadedImage ?: return@LaunchedEffect
		onDominantHue(withContext(Dispatchers.Default) { dominantHue(image) })
	}

	LaunchedEffect(loadedImage, containerSize, statusBarPx) {
		val image = loadedImage ?: return@LaunchedEffect
		if (statusBarPx <= 0) return@LaunchedEffect
		colorUnderStatusBar = withContext(Dispatchers.Default) {
			averageColorUnderStatusBar(image, containerSize, statusBarPx)
		}
	}

	// What is actually behind the status bar: the image, under the fixed overlay, under the scrolling overlay.
	val darkIcons by remember(background, statusBarPx) {
		derivedStateOf {
			val imageColor = colorUnderStatusBar ?: return@derivedStateOf null
			val height = containerSize.height.takeIf { it > 0 }?.toFloat() ?: return@derivedStateOf null
			val statusBarCenter = statusBarPx / 2f
			val fixedOverlay = background.copy(alpha = backdropOverlayAlpha(statusBarCenter / height))
			val scrollingOverlay = background.copy(alpha = backdropOverlayAlpha((statusBarCenter + scrollOffset()) / height))
			prefersDarkIcons(scrollingOverlay.compositeOver(fixedOverlay.compositeOver(imageColor)))
		}
	}
	OverrideStatusBarIcons(if (topBarVisible) null else darkIcons)

	val scrimColor by animateColorAsState(
		when (darkIcons) {
			true -> Color.White.copy(alpha = STATUS_BAR_SCRIM_ALPHA)
			false -> Color.Black.copy(alpha = STATUS_BAR_SCRIM_ALPHA)
			null -> Color.Transparent
		}
	)

	Box(
		modifier = Modifier
			.backdropExit()
			.fillMaxWidth()
			.aspectRatio(16f / 9f)
			.onSizeChanged { containerSize = it },
		contentAlignment = Alignment.Center
	) {
		// Backdrop Image
		AsyncImage(
			model = ImageRequest.Builder(LocalPlatformContext.current)
				.data("https://image.tmdb.org/t/p/w1280$backdropPath") // full width on phones, far lighter than "original" (often 4K)
				.crossfade(false) // its own entrance below
				.precision(Precision.INEXACT)
				.build(),
			contentDescription = when (mediaType) {
				"movie" -> movie?.title
				"tv" -> tvSeries?.name
				else -> ""
			},
			modifier = Modifier.fillMaxSize().backdropReveal(reveal),
			contentScale = ContentScale.Crop,
			onSuccess = {
				loadedImage = it.result.image
				reveal.play()
			}
		)

		// Backdrop gradient overlay
		Column(modifier = Modifier.matchParentSize()) {
			Box(
				modifier = Modifier
					.fillMaxWidth()
					.aspectRatio(16f / 9f)
					.pageBackdropOverlay()
			)
			Box(
				modifier = Modifier
					.fillMaxWidth()
					.weight(1f)
					.pageBackground()
			)
		}

		// Status bar safety scrim
		Box(
			modifier = Modifier
				.align(Alignment.TopCenter)
				.fillMaxWidth()
				.height(with(density) { (statusBarPx * STATUS_BAR_SCRIM_HEIGHT_FACTOR).toDp() })
				.background(Brush.verticalGradient(listOf(scrimColor, scrimColor.copy(alpha = 0f))))
		)
	}
}
