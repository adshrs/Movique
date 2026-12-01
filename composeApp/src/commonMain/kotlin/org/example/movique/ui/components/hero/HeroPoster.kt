package org.example.movique.ui.components.hero

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.scaleIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Duration of the card ↔ details transition (the poster flight and the page fade). */
const val HERO_DURATION_MS = 450

/** Provided around the NavHost by SharedTransitionLayout. */
val LocalSharedTransitionScope = staticCompositionLocalOf<SharedTransitionScope?> { null }

/** Provided by each NavHost destination: the scope of its enter/exit animation. */
val LocalNavAnimatedVisibilityScope = staticCompositionLocalOf<AnimatedVisibilityScope?> { null }

/**
 * Key that links a card's poster to the details poster. [origin] names the row or screen the card
 * is in, so the same title shown in two rows (e.g. Popular and Trending) gets two separate keys.
 */
fun heroPosterKey(origin: String, mediaType: String?, id: Int?): String =
	"poster-$origin-${mediaType ?: "movie"}-${id ?: 0}"

/** Material 3 "emphasized" curve: quick start, long gentle settle. */
val HeroEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

private val HeroBoundsTransform = BoundsTransform { _, _ ->
	tween(durationMillis = HERO_DURATION_MS, easing = HeroEasing)
}

/**
 * Hero poster: when a card opens the details screen (and on back, including the predictive back
 * swipe), the poster flies between the card and the details poster with the same [key].
 * A no-op when [key] is null or outside the NavHost.
 */
@Composable
fun Modifier.heroPoster(key: String?, cornerRadius: Dp = 12.dp): Modifier {
	val sharedScope = LocalSharedTransitionScope.current
	val visibilityScope = LocalNavAnimatedVisibilityScope.current
	if (key == null || sharedScope == null || visibilityScope == null) return this
	return with(sharedScope) {
		this@heroPoster.sharedElement(
			sharedContentState = rememberSharedContentState(key),
			animatedVisibilityScope = visibilityScope,
			boundsTransform = HeroBoundsTransform,
			clipInOverlayDuringTransition = OverlayClip(RoundedCornerShape(cornerRadius))
		)
	}
}

/**
 * Staggered entrance for the details page's own elements, tied to the navigation transition: the
 * element slides up [slide] and fades in, starting [delayMillis] after the page opens, so the page
 * builds up in steps around the hero poster instead of fading in as one layer. On the way back it
 * fades out quickly. Position and alpha only, so it runs on the GPU without rebuilding the page.
 * Never apply it to an ancestor of the hero poster: it would move the poster's landing spot.
 */
@Composable
fun Modifier.staggeredEnter(delayMillis: Int, slide: Dp = 20.dp): Modifier {
	val scope = LocalNavAnimatedVisibilityScope.current ?: return this
	val slidePx = with(LocalDensity.current) { slide.roundToPx() }
	return with(scope) {
		this@staggeredEnter.animateEnterExit(
			enter = fadeIn(tween(durationMillis = 280, delayMillis = delayMillis, easing = LinearOutSlowInEasing)) +
				slideInVertically(tween(durationMillis = 420, delayMillis = delayMillis, easing = HeroEasing)) { slidePx },
			exit = fadeOut(tween(durationMillis = 140, easing = FastOutLinearInEasing))
		)
	}
}

/** The backdrop: fades in and settles from slightly enlarged, like a camera easing back. */
@Composable
fun Modifier.backdropEnter(): Modifier {
	val scope = LocalNavAnimatedVisibilityScope.current ?: return this
	return with(scope) {
		this@backdropEnter.animateEnterExit(
			enter = fadeIn(tween(durationMillis = 320, easing = LinearOutSlowInEasing)) +
				scaleIn(tween(durationMillis = 700, easing = HeroEasing), initialScale = 1.08f),
			exit = fadeOut(tween(durationMillis = 220, easing = FastOutLinearInEasing))
		)
	}
}

/** Delays of the cascade, in milliseconds after the details page starts opening. */
object DetailsStagger {
	const val CHIPS = 60
	const val TITLE_BLOCK = 120
	const val TRAILER = 170
	const val OVERVIEW = 210
	const val TABS = 270
	const val SIMILAR = 330
}
