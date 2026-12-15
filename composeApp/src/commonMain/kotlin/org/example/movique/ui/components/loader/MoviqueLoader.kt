package org.example.movique.ui.components.loader

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.example.movique.theme.Accent
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * The app's loading indicator: projector reels in the two-tone accent, a big gold reel and a
 * small teal one joined by a loop of film, turning at their own speeds. All motion happens in
 * the draw phase (no recomposition per frame). The reel holes are cut out, so whatever is behind
 * shows through them.
 *
 * @param size the height; the loader is 4:3, so a little wider.
 * @param progress null turns continuously; a value draws the reels turned by that much, for
 *   pull-to-refresh where the reels follow the finger.
 */
@Composable
fun MoviqueLoader(
	modifier: Modifier = Modifier,
	size: Dp = 24.dp,
	progress: (() -> Float)? = null
) {
	val gold = Accent.gold
	val teal = Accent.teal
	// The spin exists only while spinning. Following a finger (pull-to-refresh, whose indicator
	// sits hidden on every screen that has it) it must not run: an endless animation asks for a
	// new frame forever, so the screen never went idle even with nothing moving.
	if (progress == null) {
		val transition = rememberInfiniteTransition(label = "loader")
		val big = transition.animateFloat(0f, 1f, infiniteRepeatable(tween(1600, easing = LinearEasing)), label = "bigReel")
		val small = transition.animateFloat(0f, 1f, infiniteRepeatable(tween(900, easing = LinearEasing)), label = "smallReel")
		ProjectorReels(modifier, size, gold, teal, { big.value }, { small.value })
	} else {
		ProjectorReels(modifier, size, gold, teal, { progress() * 0.35f }, { progress() * 0.6f })
	}
}

@Composable
private fun ProjectorReels(modifier: Modifier, size: Dp, gold: Color, teal: Color, bigTurns: () -> Float, smallTurns: () -> Float) {
	Canvas(modifier.size(size * 4f / 3f, size).graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) {
		drawProjectorReels(gold, teal, bigTurns(), smallTurns())
	}
}

/** Drawn on a 64×48 design grid, scaled to the canvas. */
private fun DrawScope.drawProjectorReels(gold: Color, teal: Color, bigTurns: Float, smallTurns: Float) {
	val u = size.height / 48f
	val film = Path().apply {
		moveTo(20f * u, 34f * u)
		quadraticTo(30f * u, 44f * u, 46f * u, 33f * u)
	}
	drawPath(film, teal.copy(alpha = .6f), style = Stroke(width = 1.5f * u))
	drawReel(Offset(20f * u, 20f * u), 14f * u, holes = 5, holeRadius = 3.4f * u, holeDistance = 9f * u, hub = 2.2f * u, color = gold, turns = bigTurns)
	drawReel(Offset(46f * u, 24f * u), 9f * u, holes = 3, holeRadius = 2.2f * u, holeDistance = 5.5f * u, hub = 0f, color = teal, turns = smallTurns)
}

private fun DrawScope.drawReel(
	center: Offset, radius: Float, holes: Int, holeRadius: Float, holeDistance: Float, hub: Float, color: Color, turns: Float
) {
	drawCircle(color, radius, center)
	val base = turns * 2f * PI.toFloat()
	for (i in 0 until holes) {
		val a = base + i * 2f * PI.toFloat() / holes - PI.toFloat() / 2f
		drawCircle(Color.Black, holeRadius, Offset(center.x + holeDistance * cos(a), center.y + holeDistance * sin(a)), blendMode = BlendMode.Clear)
	}
	if (hub > 0f) drawCircle(Color.Black, hub, center, blendMode = BlendMode.Clear)
}
