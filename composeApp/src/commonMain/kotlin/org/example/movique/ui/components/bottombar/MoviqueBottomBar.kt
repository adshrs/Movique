package org.example.movique.ui.components.bottombar

import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.runtime.compositionLocalOf
import org.example.movique.ui.components.topbar.BarGlowAlpha
import org.example.movique.ui.components.topbar.BarGlowColor
import org.example.movique.ui.components.topbar.BarGlowRadius
import org.example.movique.ui.components.topbar.BarRimColor
import org.example.movique.ui.components.topbar.BarRimWidth
import org.example.movique.ui.components.topbar.drawRim
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs
import org.example.movique.theme.BarCornerRadius
import org.example.movique.theme.barColor

/** One tab of the bottom bar. */
class BottomBarTab(
	val label: String,
	val icon: ImageVector,
	val selectedIcon: ImageVector,
	/** Drawn in place of the icon when set (the Profile tab's avatar); told whether it's selected. */
	val content: (@Composable (selected: Boolean) -> Unit)? = null,
	val onClick: () -> Unit
)

/** Height of the bar itself, below the bump. */
val BottomBarContentHeight = 52.dp

/** Whether the app's bottom bar is showing: only on the four tab screens (see App). */
val LocalBottomBarVisible = compositionLocalOf { true }

/** Space to leave under scrolling content on screens without the bottom bar: the system's bottom strip plus a little room. */
@Composable
fun noBarBottomSpace(): Dp =
	WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom).asPaddingValues().calculateBottomPadding() + 24.dp

/** How far the bump rises above the bar's top edge. */
private val BumpHeight = 13.dp
private val BumpWidth = 84.dp
/** How far the selected icon floats up, into the bump. */
private val SelectedLift = 7.dp
/** The end tabs' bumps stop at least this far short of the bar's rounded corners. */
private val CornerClearance = 1.dp
/** How far in from the screen edges the tab slots start. */
private val SidePadding = 14.dp

/**
 * The app's bottom bar: rounded top corners, and a smooth bump above the selected tab that the
 * selected icon floats up into. Switching tabs slides the bump across on a soft spring while it
 * dips and springs back up, so it travels like a wave; the icons rise and settle with it.
 * [selected] is -1 on screens that aren't a tab (the bump sinks away).
 */
@Composable
fun MoviqueBottomBar(
	tabs: List<BottomBarTab>,
	selected: Int,
	bottomInset: Dp,
	modifier: Modifier = Modifier
) {
	val density = LocalDensity.current
	BoxWithConstraints(modifier.fillMaxWidth().height(BumpHeight + BottomBarContentHeight + bottomInset)) {
		val widthPx = with(density) { maxWidth.toPx() }
		val sidePx = with(density) { SidePadding.toPx() }
		val slotPx = (widthPx - 2 * sidePx) / tabs.size
		/** Where tab [i]'s icon sits. */
		fun iconCenterOf(i: Int) = sidePx + slotPx * (i + 0.5f)
		// Where its bump sits: over the icon, except that an end tab's bump stops short of the bar's
		// rounded corner (so it keeps its full shape) and sits a few dp inward of the icon instead.
		val bumpLimit = with(density) { BumpWidth.toPx() / 2 + BarCornerRadius.toPx() + CornerClearance.toPx() }
		fun centerOf(i: Int) = iconCenterOf(i).coerceIn(bumpLimit, (widthPx - bumpLimit).coerceAtLeast(bumpLimit))

		// Where the bump is: slides with a little overshoot, so it sways into place.
		val center = remember { Animatable(centerOf(selected.coerceAtLeast(0))) }
		// How tall it is (0..1): dips as it leaves a tab and springs back up at the next one.
		val rise = remember { Animatable(if (selected >= 0) 1f else 0f) }
		LaunchedEffect(selected, widthPx) {
			if (selected < 0) {
				rise.animateTo(0f, tween(220))
				return@LaunchedEffect
			}
			val target = centerOf(selected)
			if (rise.value < 0.05f) {
				// Coming back from a non-tab screen: appear in place rather than sliding in.
				center.snapTo(target)
				rise.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessLow))
				return@LaunchedEffect
			}
			coroutineScope {
				launch { center.animateTo(target, spring(dampingRatio = 0.68f, stiffness = 240f)) }
				if (abs(center.value - target) > 1f) {
					rise.animateTo(0.35f, tween(140))
					rise.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = 260f))
				}
			}
		}

		val shape = remember(center.value, rise.value, density) {
			BumpBarShape(
				centerX = center.value,
				bumpHeight = with(density) { BumpHeight.toPx() },
				rise = rise.value,
				bumpWidth = with(density) { BumpWidth.toPx() },
				corner = with(density) { BarCornerRadius.toPx() }
			)
		}

		val top = MaterialTheme.barColor.copy(0.7f)
		val bottom = MaterialTheme.barColor
		// A faint rim traces the top edge, so the bump reads even over busy posters.
		val rim = BarRimColor
		// The rim glows where it runs over the tip of the bump; the glow fades as the bump dips.
		val glow = BarGlowColor
		Canvas(Modifier.fillMaxWidth().fillMaxHeight()) {
			val outline = shape.createOutline(size, layoutDirection, this) as Outline.Generic
			drawPath(outline.path, Brush.verticalGradient(0f to top, 1f to bottom))
			val tip = Offset(center.value, BumpHeight.toPx() * (1f - rise.value) + 2.dp.toPx())
			val r = rise.value.coerceIn(0f, 1f)
			// The rim brightens where it runs over the tip.
			drawRim(
				shape.topEdge(size),
				Brush.radialGradient(
					0f to glow.copy(alpha = BarGlowAlpha * r), 1f to rim,
					center = tip, radius = BarGlowRadius.toPx()
				)
			)
		}

		Row(
			Modifier
				.fillMaxWidth()
				.padding(top = BumpHeight, bottom = bottomInset)
				.padding(horizontal = SidePadding)
				.height(BottomBarContentHeight)
		) {
			tabs.forEachIndexed { i, tab ->
				// End tabs' bumps sit a little inward of the icon; the icon slides that far as it lifts.
				val shift = with(density) { (centerOf(i) - iconCenterOf(i)).toDp() }
				TabIcon(tab, isSelected = i == selected, shift = shift, modifier = Modifier.weight(1f).fillMaxHeight())
			}
		}
	}
}

@Composable
private fun TabIcon(tab: BottomBarTab, isSelected: Boolean, shift: Dp, modifier: Modifier) {
	val lift by animateDpAsState(
		if (isSelected) SelectedLift else 0.dp,
		spring(dampingRatio = 0.45f, stiffness = 300f),
		label = "lift"
	)
	val scale by animateFloatAsState(
		if (isSelected) 1.1f else 1f,
		spring(dampingRatio = 0.5f, stiffness = 300f),
		label = "scale"
	)
	val tint by animateColorAsState(
		if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary,
		tween(220),
		label = "tint"
	)
	Box(
		modifier.clickable(
			interactionSource = remember { MutableInteractionSource() },
			indication = null, // no press highlight: the bump and lift are the feedback
			onClick = tab.onClick
		),
		contentAlignment = Alignment.Center
	) {
		val place = Modifier.offset(x = shift * (lift / SelectedLift), y = -lift).scale(scale).size(28.dp)
		val content = tab.content
		if (content != null) {
			Box(place.semantics { contentDescription = tab.label }, contentAlignment = Alignment.Center) { content(isSelected) }
		} else {
			Icon(
				imageVector = if (isSelected) tab.selectedIcon else tab.icon,
				contentDescription = tab.label,
				modifier = place,
				tint = tint
			)
		}
	}
}

/**
 * The bar's outline: rounded top corners, and a bell-shaped bump centred on [centerX] whose feet
 * meet the top edge flat, so it flows out of the bar with no corners. The bar's top edge sits
 * [bumpHeight] below the top of the bounds; the bump fills that space at [rise] = 1.
 */
private class BumpBarShape(
	private val centerX: Float,
	private val bumpHeight: Float,
	private val rise: Float,
	private val bumpWidth: Float,
	private val corner: Float
) : Shape {
	override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
		Outline.Generic(topEdge(size).apply {
			lineTo(size.width, size.height)
			lineTo(0f, size.height)
			close()
		})

	/** Just the top edge, corner to corner over the bump: what the rim traces (not the screen's sides). */
	fun topEdge(size: Size): Path {
		val top = bumpHeight
		val w = size.width
		return Path().apply {
			moveTo(0f, top + corner)
			arcTo(Rect(0f, top, 2 * corner, top + 2 * corner), 180f, 90f, false)
			if (rise > 0.01f) {
				val half = bumpWidth / 2
				// Feet stay clear of the rounded corners; long handles at the feet flow out of the bar, short ones at the peak curve the tip.
				val left = (centerX - half).coerceAtLeast(corner)
				val right = (centerX + half).coerceAtMost(w - corner)
				val peak = top - bumpHeight * rise
				val lw = centerX - left
				val rw = right - centerX
				lineTo(left, top)
				cubicTo(left + lw * 0.55f, top, centerX - lw * 0.42f, peak, centerX, peak)
				cubicTo(centerX + rw * 0.42f, peak, right - rw * 0.55f, top, right, top)
			}
			lineTo(w - corner, top)
			arcTo(Rect(w - 2 * corner, top, w, top + 2 * corner), 270f, 90f, false)
		}
	}
}
