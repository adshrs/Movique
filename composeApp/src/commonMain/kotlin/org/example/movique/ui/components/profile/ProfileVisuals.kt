@file:OptIn(ExperimentalLayoutApi::class)

package org.example.movique.ui.components.profile

import androidx.compose.animation.core.Easing
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.WindowInsets
import kotlin.math.exp
import androidx.compose.foundation.layout.Spacer
import kotlinx.coroutines.delay
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.Canvas
import kotlin.math.floor
import org.example.movique.theme.LocalIsDarkTheme
import org.example.movique.util.tools.rememberStepHaptics
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.Job
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.animation.core.animate
import kotlin.math.round
import kotlinx.coroutines.launch
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.animation.core.spring
import org.example.movique.data.local.TopFive
import androidx.compose.material.icons.rounded.Add
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.Icons
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Icon
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil3.compose.AsyncImage
import org.example.movique.theme.Accent
import org.example.movique.theme.lightCardShadow
import kotlin.math.abs

/*
 * The Profile's own pieces: a wall of your posters, a fanned hand of favorites, and your latest
 * activity along a timeline.
 */

internal fun poster(path: String, size: String = "w342") = "https://image.tmdb.org/t/p/$size$path"

/** Slow out, no bounce: how things settle on this screen. */
private val Settle = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)

/**
 * Ease-out cubic: still slows to a stop, but without the very long tail of [Settle], which left
 * the poster wall creeping less than a pixel a frame near the end, so it moved in visible steps.
 */
private val SettleShort = CubicBezierEasing(0.33f, 1f, 0.68f, 1f)

/** Plays each time the screen is shown (coming back to the tab plays it again), as 0 → 1. */
@Composable
private fun rememberEntrance(key: Any?, ready: Boolean, durationMs: Int, easing: Easing = Settle): Animatable<Float, *> {
	val progress = remember(key) { Animatable(0f) }
	LaunchedEffect(key, ready) {
		if (!ready || progress.value >= 1f) return@LaunchedEffect
		progress.animateTo(1f, tween(durationMs, easing = easing))
	}
	return progress
}

/* ---------------------------------------------------------------- the poster wall */

/**
 * Your posters tiled on a tilt behind the status bar, fading into the page. The rows slide into
 * place from opposite sides once, then rest. With too few posters, a soft gold and teal wash.
 */
@Composable
fun PosterWall(posters: List<String>, height: Dp, parallax: () -> Float) {
	val background = MaterialTheme.colorScheme.background
	val enough = posters.size >= 4
	val posterWidth = 96.dp
	// A thin line in the page colour round each poster keeps the overlapping ones apart.
	val edge = background.copy(alpha = 0.85f)
	val style = with(LocalDensity.current) {
		val width = posterWidth.roundToPx()
		TileStyle(width, width * 3 / 2, corner = 8.dp.toPx(), stroke = 1.5.dp.toPx(), edge = edge)
	}
	val tiles = rememberWallTiles(if (enough) posters else emptyList(), style)
	val entrance = rememberEntrance("wall", ready = enough && tiles.ready, durationMs = 1300, easing = SettleShort)
	BoxWithConstraints(Modifier.fillMaxWidth().height(height).clipToBounds()) {
		if (enough) {
			// Posters overlap their neighbours by the same amount: each sits this far along from the last.
			val step = posterWidth * 0.7f
			val perRow = ((maxWidth * 1.9f) / step).toInt() + 2
			// Three rows across the wall, each a third of its height below the last, so they overlap
			// by the same amount everywhere; one extra row above and below covers the tilt's corners.
			val rowPitch = height / 3
			val rows = 5
			// One drawing of finished tiles, so a frame of the slide is only pictures being moved.
			Canvas(
				Modifier
					.fillMaxSize()
					.graphicsLayer {
						rotationZ = -9f
						scaleX = 1.12f
						scaleY = 1.12f
						translationY = parallax()
					}
			) {
				val stepPx = step.toPx()
				val rowWidth = stepPx * (perRow - 1) + style.width
				val slide = (1f - entrance.value) * 90.dp.toPx()
				repeat(rows) { row ->
					// Each row starts an even step further through the posters (so even a short
					// list doesn't repeat a row), and sits half a step across from the last.
					val start = row * posters.size / rows
					val direction = if (row % 2 == 0) -1f else 1f
					val left = (size.width - rowWidth) / 2 + (if (row % 2 == 0) 0f else 0.5f) * stepPx + direction * slide
					val top = (size.height - style.height) / 2 + (row - (rows - 1) / 2f) * rowPitch.toPx()
					repeat(perRow) { i ->
						val at = Offset(left + stepPx * i, top)
						val tile = tiles.images[posters[(start + i) % posters.size]]
						if (tile != null) drawImage(tile, at - Offset(TileMargin.toFloat(), TileMargin.toFloat()))
						else drawRoundRect(edge, at, Size(style.width.toFloat(), style.height.toFloat()), CornerRadius(style.corner))
					}
				}
			}
		} else {
			val gold = Accent.gold
			val teal = Accent.teal
			Box(
				Modifier.fillMaxSize().drawBehind {
					drawRect(Brush.radialGradient(listOf(gold.copy(alpha = 0.22f), Color.Transparent), Offset(size.width, 0f), size.width * 0.9f))
					drawRect(Brush.radialGradient(listOf(teal.copy(alpha = 0.22f), Color.Transparent), Offset(0f, size.height * 0.7f), size.width * 0.8f))
				}
			)
		}
		// The wall fades in from under the page colour, so overlapping posters never show
		// through each other while it does (and no offscreen layer is needed, which snapped to
		// whole pixels while the wall moved).
		if (enough) Box(Modifier.fillMaxSize().drawBehind { drawRect(background, alpha = 1f - entrance.value) })
		// Clear in the middle, fading into the page at the bottom, and shaded in the page colour
		// behind the status bar so its icons read.
		val dark = LocalIsDarkTheme.current
		// How much of the wall is behind the status bar: the band holds over all of it.
		val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
		val bar = (statusBar / height).coerceIn(0.04f, 0.2f)
		Box(
			Modifier.fillMaxSize().background(
				// A touch more shade in dark mode, so bright posters don't glare against the dark page.
				Brush.verticalGradient(*wallFade(bar, background, floor = if (dark) 0.1f else 0.04f))
			)
		)
	}
}

/**
 * The wash over the poster wall, as many small steps of two eased curves so it has no visible
 * edges: the page colour behind the status bar, easing away to [floor] in the middle, then gently
 * into the page at the bottom. [bar] is the share of the wall behind the status bar.
 */
private fun wallFade(bar: Float, page: Color, floor: Float): Array<Pair<Float, Color>> {
	fun ease(from: Float, to: Float, t: Float): Float {
		val x = ((t - from) / (to - from)).coerceIn(0f, 1f)
		return x * x * x * (x * (x * 6f - 15f) + 10f) // smootherstep: flat at both ends
	}
	return Array(41) { i ->
		val t = i / 40f
		val top = 0.74f * (1f - ease(bar, bar + 0.3f, t))
		val bottom = ease(0.42f, 1f, t)
		t to page.copy(alpha = maxOf(top, bottom, floor))
	}
}

/** A small spaced-out uppercase label: how this screen names things. */
@Composable
fun Label(text: String, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
	Text(
		text.uppercase(),
		style = MaterialTheme.typography.labelSmall,
		fontWeight = FontWeight.SemiBold,
		letterSpacing = 1.6.sp,
		color = color,
		modifier = modifier
	)
}

/**
 * A section's title, with an optional link on the right ("See all ›") that takes you to the
 * whole of it.
 */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier, trailing: String? = null, onTrailing: (() -> Unit)? = null) {
	Row(
		modifier.fillMaxWidth().heightIn(min = 40.dp).padding(start = 20.dp, end = 10.dp),
		verticalAlignment = Alignment.CenterVertically
	) {
		Text(
			text,
			style = MaterialTheme.typography.titleLarge,
			fontSize = 17.sp,
			lineHeight = 22.sp,
			fontWeight = FontWeight.SemiBold,
			color = MaterialTheme.colorScheme.onSurface,
			maxLines = 1,
			overflow = TextOverflow.Ellipsis,
			modifier = Modifier.weight(1f).semantics { heading() }
		)
		if (trailing != null && onTrailing != null) {
			Row(
				Modifier
					.clip(RoundedCornerShape(50))
					.clickable(onClick = onTrailing)
					.heightIn(min = 40.dp)
					.padding(start = 10.dp, end = 4.dp),
				verticalAlignment = Alignment.CenterVertically
			) {
				Text(trailing, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, maxLines = 1)
				Icon(
					Icons.Rounded.ChevronRight,
					contentDescription = null,
					tint = MaterialTheme.colorScheme.primary,
					modifier = Modifier.size(20.dp)
				)
			}
		}
	}
}

/* ---------------------------------------------------------------- the fanned favorites */

/** One poster in the fan or the strip. */
data class ProfilePoster(val key: String, val posterPath: String?, val title: String)

/**
 * Your top 5 as an endless wheel of cards in a straight row: the one in front is in the middle,
 * largest and on top, the others step back to each side in rank order round the wheel (#2 to the
 * right of #1, #5 to its left). Drag sideways to turn it, as far as you like: a card leaving one
 * end fades out and comes back in at the other, and each card passing the middle ticks (haptics).
 * Letting go settles the nearest card in front. Tapping a side card turns it to the front;
 * tapping the front one opens it (or, for a place not yet chosen, starts choosing). Each card
 * wears its rank in a small badge (gold for #1) that glides to its outer edge as it moves aside.
 */
@Composable
fun TopFiveFan(
	picks: List<ProfilePoster>,
	onOpen: (ProfilePoster) -> Unit,
	onAdd: () -> Unit,
	modifier: Modifier = Modifier
) {
	val slots: List<ProfilePoster?> = List(TopFive.Size) { picks.getOrNull(it) }
	val entrance = rememberEntrance("fan", ready = true, durationMs = 1100)
	val haptics = rememberStepHaptics()
	val scope = rememberCoroutineScope()
	// How far the wheel has turned, in cards: 0 has #1 in front, 1 has #2, and so on, endlessly.
	// Read only while drawing (and by the few derived values below), so turning never recomposes.
	val turn = remember { mutableFloatStateOf(0f) }
	var settling by remember { mutableStateOf<Job?>(null) }

	// A tick each time a new card reaches the middle, whether dragged, flung or tapped there.
	LaunchedEffect(Unit) {
		snapshotFlow { round(turn.floatValue).toInt() }.drop(1).collect { haptics.tick() }
	}

	fun turnTo(target: Float, velocity: Float = 0f) {
		settling?.cancel()
		settling = scope.launch {
			animate(turn.floatValue, target, initialVelocity = velocity, animationSpec = spring(dampingRatio = 0.86f, stiffness = 220f)) { value, _ ->
				turn.floatValue = value
			}
		}
	}

	// Once per launch, after the cards fan in: a small turn and back, to show the wheel moves.
	LaunchedEffect(Unit) {
		if (wheelNudged) return@LaunchedEffect
		delay(1250)
		if (turn.floatValue != 0f || settling?.isActive == true) return@LaunchedEffect
		wheelNudged = true
		settling = launch {
			animate(0f, 0.3f, animationSpec = tween(420, easing = FastOutSlowInEasing)) { v, _ -> turn.floatValue = v }
			animate(0.3f, 0f, animationSpec = spring(dampingRatio = 0.6f, stiffness = 200f)) { v, _ -> turn.floatValue = v }
		}
	}

	Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
	BoxWithConstraints(Modifier.fillMaxWidth().height(210.dp), contentAlignment = Alignment.Center) {
		val posterWidth = 132.dp
		// Shrinks the arc on narrow screens so the outer cards stay on screen.
		val fit = ((maxWidth / 2 - 16.dp - posterWidth / 2 * wheelScale(2f)) / wheelOffset(2f).dp).coerceIn(0.6f, 1f)
		val density = LocalDensity.current
		// A comfortable drag per card.
		val cardDragPx = with(density) { 84.dp.toPx() }

		Box(
			Modifier
				.matchParentSize()
				.pointerInput(cardDragPx) {
					val tracker = VelocityTracker()
					detectHorizontalDragGestures(
						onDragStart = { tracker.resetTracking(); settling?.cancel() },
						onDragEnd = {
							// Carry on in the direction of the fling a little, then land on a whole card.
							val velocity = -tracker.calculateVelocity().x / cardDragPx
							turnTo(round(turn.floatValue + velocity * 0.2f), velocity)
						},
						onDragCancel = { turnTo(round(turn.floatValue)) },
						onHorizontalDrag = { change, dx ->
							tracker.addPosition(change.uptimeMillis, change.position)
							change.consume()
							turn.floatValue -= dx / cardDragPx
						}
					)
				}
		) {
			val shape = RoundedCornerShape(12.dp)
			// Each card on a ring, turned to face outwards: in front it's largest and flat on; to the
			// sides it shrinks, angles away and swings behind. Cards only trade places in the stacking
			// where they don't overlap (far apart, or behind the wheel and faded), so it's never seen.
			slots.forEachIndexed { index, item ->
				val rank = index + 1
				val depth by remember { derivedStateOf { wheelDepthOrder(wheelPosition(index, turn.floatValue, TopFive.Size)) } }
				val front by remember { derivedStateOf { abs(wheelPosition(index, turn.floatValue, TopFive.Size)) < 0.5f } }
				WheelCard(
					item = item,
					rank = rank,
					shape = shape,
					modifier = Modifier
						.align(Alignment.Center)
						.zIndex(depth)
						.graphicsLayer {
							val d = wheelPosition(index, turn.floatValue, TopFive.Size)
							val u = abs(d)
							val side = if (d < 0) -1f else 1f
							val open = entrance.value
							translationX = side * wheelOffset(u).dp.toPx() * fit * open
							translationY = 6.dp.toPx()
							val s = wheelScale(u)
							scaleX = s
							scaleY = s
							// Fades out just before swapping ends, so the jump is never seen.
							alpha = ((2.5f - u) / 0.4f).coerceIn(0f, 1f)
						}
						.width(posterWidth)
						.aspectRatio(2f / 3f)
						.clickable(
							onClickLabel = when {
								!front -> "Turn to number $rank"
								item != null -> "Open ${item.title}, number $rank"
								else -> "Choose your number $rank"
							}
						) {
							when {
								// Turn the short way round to this card.
								!front -> turnTo(round(turn.floatValue + wheelPosition(index, turn.floatValue, TopFive.Size)))
								item != null -> onOpen(item)
								else -> onAdd()
							}
						},
					badgeShift = { wheelPosition(index, turn.floatValue, TopFive.Size).coerceIn(-1f, 1f) }
				)
			}
		}
	}
	// Where you are on the wheel: five dots, the front card's drawn long; it glides as you turn.
	val dotColor = MaterialTheme.colorScheme.onSurface
	Spacer(Modifier.height(10.dp))
	Canvas(Modifier.size(width = 76.dp, height = 6.dp)) {
		val gap = 8.dp.toPx()
		val dot = 6.dp.toPx()
		val long = 18.dp.toPx()
		val widths = (0 until TopFive.Size).map { i ->
			val near = (1f - abs(wheelPosition(i, turn.floatValue, TopFive.Size))).coerceIn(0f, 1f)
			dot + (long - dot) * near
		}
		var x = (size.width - widths.sum() - gap * (TopFive.Size - 1)) / 2
		widths.forEachIndexed { i, w ->
			val near = (w - dot) / (long - dot)
			drawRoundRect(
				color = dotColor.copy(alpha = 0.18f + 0.52f * near),
				topLeft = Offset(x, 0f),
				size = androidx.compose.ui.geometry.Size(w, dot),
				cornerRadius = androidx.compose.ui.geometry.CornerRadius(dot / 2)
			)
			x += w + gap
		}
	}
	}
}

/** One card's face: the poster (or a dashed place to fill) and its rank badge. */
@Composable
private fun WheelCard(
	item: ProfilePoster?,
	rank: Int,
	shape: androidx.compose.ui.graphics.Shape,
	modifier: Modifier,
	opaque: Boolean = false,
	badgeShift: () -> Float = { 0f }
) {
	Box(
		modifier.then(
			if (item != null) Modifier
				.clip(shape)
				.background(MaterialTheme.colorScheme.surfaceContainer)
				.border(0.5.dp, Color.White.copy(alpha = 0.12f), shape)
			else Modifier
				.clip(shape)
				.background(MaterialTheme.colorScheme.background)
				.dashedBorder(MaterialTheme.colorScheme.onSurface.copy(alpha = if (opaque) 0.34f else 0.28f), 12.dp)
		)
	) {
		if (item != null) {
			AsyncImage(
				model = item.posterPath?.let { poster(it) },
				contentDescription = item.title,
				contentScale = ContentScale.Crop,
				modifier = Modifier.fillMaxSize()
			)
		} else {
			Icon(
				Icons.Rounded.Add,
				contentDescription = null,
				tint = MaterialTheme.colorScheme.onSurfaceVariant,
				modifier = Modifier.align(Alignment.Center).size(28.dp)
			)
		}
		// Glides from the middle (in front) to the outer edge as the card moves aside, where the
		// cards overlapping it can't cover it.
		RankBadge(
			rank,
			filled = item != null,
			modifier = Modifier
				.align(Alignment.TopCenter)
				.padding(top = 8.dp)
				.graphicsLayer { translationX = badgeShift() * BadgeTravel.toPx() }
		)
	}
}

/**
 * How far (dp) from the middle a card [u] places from the front sits: wide near the middle, so a
 * card leaving the front has cleared its neighbour by the time they change places on top, then
 * closer together towards the ends.
 */
private fun wheelOffset(u: Float): Float = 58f * (1f - exp(-5f * u)) + 30f * u

/** Size: full in front, a little smaller each place out (92% beside it, 84% at the ends). */
private fun wheelScale(u: Float): Float = 1f - 0.08f * u


/**
 * Stacking for a card [d] cards from the front: nearer the front is higher. In whole steps that
 * change only where two cards are level (side by side, apart), never while one covers the other.
 */
private fun wheelDepthOrder(d: Float): Float = 10f - floor(abs(d) + 0.5f)

/** From the middle of a 132dp card to its edge, less the badge's half (13dp) and margin (8dp). */
private val BadgeTravel = 45.dp

private fun floorMod(x: Int, m: Int) = ((x % m) + m) % m

/** The wheel has shown it turns (once per launch). */
private var wheelNudged = false


/**
 * Where card [index] sits on a wheel of [size] cards turned by [turn] cards: 0 is in front,
 * negative to the left, positive to the right, always in [-size/2, size/2).
 */
internal fun wheelPosition(index: Int, turn: Float, size: Int): Float {
	val half = size / 2f
	val raw = (index - turn + half) % size
	return (if (raw < 0) raw + size else raw) - half
}

/** "1" in a small disc in a card's corner: gold for the top spot, smoked glass for the rest. */
@Composable
internal fun RankBadge(rank: Int, filled: Boolean, modifier: Modifier) {
	val top = rank == 1
	val background = when {
		top -> Accent.gold
		filled -> Color.Black.copy(alpha = 0.55f)
		else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
	}
	val ink = when {
		top -> RankInk
		filled -> Color.White
		else -> MaterialTheme.colorScheme.onSurfaceVariant
	}
	Box(
		modifier
			.size(26.dp)
			.clip(CircleShape)
			.background(background)
			.then(if (filled && !top) Modifier.border(0.5.dp, Color.White.copy(alpha = 0.25f), CircleShape) else Modifier),
		contentAlignment = Alignment.Center
	) {
		Text("$rank", fontSize = 13.sp, lineHeight = 13.sp, fontWeight = FontWeight.Bold, color = ink)
	}
}

/** The app's navy, for the number on the gold badge. */
private val RankInk = Color(0xFF1C252C)

/** A dashed rounded outline, for a place still to fill. */
private fun Modifier.dashedBorder(color: Color, radius: androidx.compose.ui.unit.Dp) = drawBehind {
	val stroke = 1.5.dp.toPx()
	drawRoundRect(
		color = color,
		topLeft = Offset(stroke / 2, stroke / 2),
		size = androidx.compose.ui.geometry.Size(size.width - stroke, size.height - stroke),
		cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius.toPx()),
		style = androidx.compose.ui.graphics.drawscope.Stroke(
			width = stroke,
			pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx()))
		)
	)
}

/* ---------------------------------------------------------------- the activity timeline */

/** One stop on the timeline: the poster, what happened ("★ 4.5") and when ("2d"). */
data class TimelineStop(
	val poster: ProfilePoster,
	val what: String,
	val icon: ImageVector,
	val tint: Color,
	val ago: String
)

private val StopWidth = 88.dp
private val StopGap = 12.dp

/**
 * Your latest activity, newest on the left, along a thin line: each poster sits above a dot
 * (coloured for what you did) and a short caption. Plain posters, no frames.
 */
@Composable
fun ActivityTimeline(stops: List<TimelineStop>, onOpen: (ProfilePoster) -> Unit, modifier: Modifier = Modifier) {
	val line = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)
	LazyRow(modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 20.dp - StopGap / 2)) {
		itemsIndexed(stops, key = { _, stop -> stop.poster.key }) { index, stop ->
			Column(
				Modifier
					.width(StopWidth + StopGap)
					.clip(RoundedCornerShape(12.dp))
					.clickable(onClickLabel = "Open ${stop.poster.title}") { onOpen(stop.poster) }
					.padding(horizontal = StopGap / 2),
				horizontalAlignment = Alignment.CenterHorizontally
			) {
				AsyncImage(
					model = stop.poster.posterPath?.let { poster(it, "w185") },
					contentDescription = stop.poster.title,
					contentScale = ContentScale.Crop,
					modifier = Modifier
						.fillMaxWidth()
						.aspectRatio(2f / 3f)
						.clip(RoundedCornerShape(10.dp))
						.background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
				)
				// The line runs through every stop (from the first dot to the last) with this one's dot on it.
				Box(
					Modifier
						.fillMaxWidth()
						.height(26.dp)
						.drawBehind {
							val y = size.height / 2
							val pad = (StopGap / 2).toPx()
							val start = if (index == 0) size.width / 2 else -pad
							val end = if (index == stops.lastIndex) size.width / 2 else size.width + pad
							drawLine(line, Offset(start, y), Offset(end, y), 1.dp.toPx())
						},
					contentAlignment = Alignment.Center
				) {
					Box(
						Modifier
							.size(20.dp)
							.clip(CircleShape)
							.background(MaterialTheme.colorScheme.background)
							.border(1.dp, line, CircleShape),
						contentAlignment = Alignment.Center
					) {
						Icon(stop.icon, contentDescription = null, tint = stop.tint, modifier = Modifier.size(11.dp))
					}
				}
				Text(stop.what, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
				Text(stop.ago, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
			}
		}
	}
}
