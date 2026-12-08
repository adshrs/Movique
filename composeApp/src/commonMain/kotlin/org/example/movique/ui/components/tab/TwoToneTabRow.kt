package org.example.movique.ui.components.tab

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import org.example.movique.theme.LocalIsDarkTheme

/** One tab of a [TwoToneTabRow]: its label and its icon (pass the filled icon when selected). */
data class TwoToneTab(val title: String, val icon: ImageVector?)

// The indicator: a gold pill and a short teal one side by side, like a strip of film leader.
private val GoldWidth = 22.dp
private val TealWidth = 9.dp
private val PillGap = 2.dp
private val PillHeight = 4.dp

// Gold and teal from the app's palette; deeper in light mode so they hold up on the light bar.
private val DarkGold = Color(0xFFE8C060)
private val DarkTeal = Color(0xFF6FA5A0)
private val LightGold = Color(0xFFE08A1E)
private val LightTeal = Color(0xFF2E6F6A)

/**
 * The My Library tab row: icon + label tabs with no divider, and a two-tone (gold + teal) line
 * centred on the bar's bottom edge as the indicator. Put it last in a bar whose background is
 * shaped, not clipped, since the line hangs half below the edge. (Home uses [BarTabRow] instead.)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TwoToneTabRow(
	tabs: List<TwoToneTab>,
	selectedIndex: Int,
	onSelect: (Int) -> Unit,
	modifier: Modifier = Modifier,
	/**
	 * Where the indicator is, in tabs (1.5 = halfway between the 2nd and 3rd), when something else
	 * drives it, such as a pager: it then follows the page frame by frame, swipes included. Read in
	 * the draw phase. Null: it glides to [selectedIndex] on its own.
	 */
	position: (() -> Float)? = null
) {
	val glide = animateFloatAsState(
		targetValue = selectedIndex.toFloat(),
		animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
		label = "tabIndicator"
	)
	val indicatorPosition: () -> Float = position ?: { glide.value }
	val dark = LocalIsDarkTheme.current
	val gold = if (dark) DarkGold else LightGold
	val teal = if (dark) DarkTeal else LightTeal
	Box(
		// Drawn over the row in the draw phase, centred on its bottom edge: sliding never recomposes.
		modifier.drawWithContent {
			drawContent()
			val tabWidth = size.width / tabs.size
			val goldW = GoldWidth.toPx()
			val tealW = TealWidth.toPx()
			val gap = PillGap.toPx()
			val h = PillHeight.toPx()
			val radius = CornerRadius(h / 2)
			val left = (indicatorPosition() + 0.5f) * tabWidth - (goldW + gap + tealW) / 2
			val top = size.height - h / 2
			drawRoundRect(gold, Offset(left, top), Size(goldW, h), radius)
			drawRoundRect(teal, Offset(left + goldW + gap, top), Size(tealW, h), radius)
		}
	) {
		PrimaryTabRow(
			selectedTabIndex = selectedIndex,
			containerColor = Color.Transparent,
			indicator = {}, // drawn over the row above, so it can sit centred on the bar's edge
			divider = {} // the bar's curved edge is the divider
		) {
			tabs.forEachIndexed { index, tab ->
				NoRippleTab(
					icon = tab.icon,
					title = tab.title,
					index = index,
					selectedTabIndex = selectedIndex,
					onClick = onSelect
				)
			}
		}
	}
}
