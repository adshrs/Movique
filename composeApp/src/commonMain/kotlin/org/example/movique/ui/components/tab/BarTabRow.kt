package org.example.movique.ui.components.tab

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import org.example.movique.theme.BarCornerRadius
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.floor

/** One tab of a [BarTabRow]: its label and its icon (pass the filled icon when selected), or no icon. */
data class BarTab(val title: String, val icon: ImageVector?)

// The chip sits this far above the bar's bottom edge, and its corners follow the bar's curve:
// concentric, radius = the bar's radius minus that gap.
private val ChipEdgeGap = 9.dp
private val BottomPadding = 6.dp
private val ChipInsetVertical = ChipEdgeGap - BottomPadding
private val ChipCornerRadius = BarCornerRadius - ChipEdgeGap
/** Room inside the chip on each side of the tab's label. */
private val ChipLabelPadding = 16.dp
/** A long label's chip still keeps at least this far from the bar's edge and from its neighbours. */
private val ChipMinSideGap = 6.dp

/**
 * Home's top-bar tab row (All / Movies / TV / Anime): equal-width tabs with no divider, the selected
 * one highlighted by a filled chip that hugs its label and glides (stretching or shrinking between
 * label widths) to the tab you pick.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BarTabRow(
	tabs: List<BarTab>,
	selectedIndex: Int,
	onSelect: (Int) -> Unit,
	modifier: Modifier = Modifier,
	/**
	 * Where the chip is, in tabs (1.5 = halfway between the 2nd and 3rd), when something else drives
	 * it, such as a pager: the chip then follows the page frame by frame, swipes included. Read in
	 * the draw phase. Null: the chip glides to [selectedIndex] on its own.
	 */
	position: (() -> Float)? = null
) {
	// No bounce, a little softer than the default spring, so the chip glides rather than snaps.
	val glide = animateFloatAsState(
		targetValue = selectedIndex.toFloat(),
		animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
		label = "tabChip"
	)
	val chipPosition: () -> Float = position ?: { glide.value }
	val chipColor = MaterialTheme.colorScheme.primaryContainer
	// Measured width of each tab's label (and icon), in px.
	val labelWidths = remember(tabs.size) { mutableStateListOf<Float>().apply { repeat(tabs.size) { add(0f) } } }
	Box(modifier.padding(bottom = BottomPadding)) {
		// The chip, drawn behind the tabs in the draw phase, so sliding never recomposes. Its width
		// blends between the two labels it is passing, and it stays centred on its position.
		Box(
			Modifier
				.matchParentSize()
				.drawBehind {
					val tabWidth = size.width / tabs.size
					val pos = chipPosition().coerceIn(0f, (tabs.size - 1).toFloat())
					val from = floor(pos).toInt()
					val to = minOf(from + 1, tabs.size - 1)
					val labelWidth = labelWidths[from] + (labelWidths[to] - labelWidths[from]) * (pos - from)
					if (labelWidth <= 0f) return@drawBehind // not measured yet
					val width = minOf(labelWidth + 2 * ChipLabelPadding.toPx(), tabWidth - 2 * ChipMinSideGap.toPx())
					val inset = ChipInsetVertical.toPx()
					drawRoundRect(
						color = chipColor,
						topLeft = Offset((pos + 0.5f) * tabWidth - width / 2, inset),
						size = Size(width, size.height - 2 * inset),
						cornerRadius = CornerRadius(ChipCornerRadius.toPx())
					)
				}
		)
		PrimaryTabRow(
			selectedTabIndex = selectedIndex,
			containerColor = Color.Transparent,
			indicator = {}, // the chip behind the tabs is the indicator
			divider = {} // the bar's curved edge is the divider
		) {
			tabs.forEachIndexed { index, tab ->
				// The label lightens as the chip slides under it and dims as it leaves, in step with it.
				val coverage = (1f - abs(chipPosition() - index)).coerceIn(0f, 1f)
				val contentColor = lerp(
					MaterialTheme.colorScheme.onSurfaceVariant,
					MaterialTheme.colorScheme.onPrimaryContainer,
					FastOutSlowInEasing.transform(coverage)
				)
				CompositionLocalProvider(LocalContentColor provides contentColor) {
					NoRippleTab(
						icon = tab.icon,
						title = tab.title,
						index = index,
						selectedTabIndex = selectedIndex,
						onClick = onSelect,
						onContentWidth = { labelWidths[index] = it.toFloat() }
					)
				}
			}
		}
	}
}
