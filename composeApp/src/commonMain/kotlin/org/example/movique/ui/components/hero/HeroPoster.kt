package org.example.movique.ui.components.hero

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.drawWithContent
import org.example.movique.getPlatform
import androidx.compose.runtime.remember
import androidx.compose.runtime.State
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Animatable
import androidx.compose.ui.platform.LocalDensity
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
 * Drives the details page's reveal once [revealed] turns true (details loaded and the opening
 * animation has landed): 0 → 1 over [REVEAL_DURATION_MS]. Read it only through [revealStep], which
 * applies it in the draw phase, so the cascade never rebuilds the page.
 */
@Composable
fun rememberRevealProgress(revealed: Boolean): State<Float> {
	val progress = remember { Animatable(if (revealed) 1f else 0f) }
	LaunchedEffect(revealed) {
		if (revealed) progress.animateTo(1f, tween(durationMillis = REVEAL_DURATION_MS, easing = LinearEasing))
		else progress.snapTo(0f)
	}
	return progress.asState()
}

private const val REVEAL_DURATION_MS = 560
private const val STEP_DELAY = 0.10f   // fraction of the reveal between two steps
private const val STEP_LENGTH = 0.55f  // fraction of the reveal one step takes

/**
 * One step of the details reveal cascade: fades in and slides up [slide], starting [step] steps
 * after the first. Uses graphicsLayer (draw phase only), so it is cheap per frame.
 */
@Composable
fun Modifier.revealStep(progress: State<Float>, step: Int, slide: Dp = 16.dp): Modifier {
	val slidePx = with(LocalDensity.current) { slide.toPx() }
	return this
		// A step that hasn't started isn't drawn at all (placeholders like "n/a" never show through).
		.drawWithContent { if (stepFraction(progress.value, step) > 0f) drawContent() }
		.graphicsLayer {
			// Fade by tinting each draw instead of rendering the section into an extra offscreen layer:
			// much less GPU work for big sections like the cast list (where the platform supports it).
			val eased = HeroEasing.transform(stepFraction(progress.value, step))
			compositingStrategy = if (CheapFades || eased >= 1f) CompositingStrategy.ModulateAlpha else CompositingStrategy.Offscreen
			alpha = eased
			translationY = (1f - eased) * slidePx
		}
}

private fun stepFraction(progress: Float, step: Int) = ((progress - step * STEP_DELAY) / STEP_LENGTH).coerceIn(0f, 1f)

private val CheapFades = getPlatform().cheapFades

/** Order of the reveal cascade. */
object RevealStep {
	const val CHIPS = 0
	const val TITLE_BLOCK = 1
	const val TRAILER = 2
	const val OVERVIEW = 3
	const val TABS = 4
	const val SIMILAR = 5
}

/** The backdrop: fades in and settles from slightly enlarged, like a camera easing back. */
@Composable
fun Modifier.backdropEnter(): Modifier {
	val scope = LocalNavAnimatedVisibilityScope.current ?: return this
	return with(scope) {
		this@backdropEnter.animateEnterExit(
			enter = fadeIn(tween(durationMillis = 320, easing = LinearOutSlowInEasing)) +
				scaleIn(tween(durationMillis = HERO_DURATION_MS, easing = HeroEasing), initialScale = 1.06f),
			exit = fadeOut(tween(durationMillis = 220, easing = FastOutLinearInEasing))
		)
	}
}
