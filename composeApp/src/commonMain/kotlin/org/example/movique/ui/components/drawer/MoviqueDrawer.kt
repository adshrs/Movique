package org.example.movique.ui.components.drawer

import org.example.movique.ui.components.topbar.drawRim
import org.example.movique.ui.components.topbar.BarRimWidth
import org.example.movique.ui.components.topbar.BarRimColor
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.material3.DrawerDefaults
import androidx.compose.material3.Surface
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import org.example.movique.theme.Accent
import org.example.movique.theme.LocalIsDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.DrawerState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.example.movique.AboutScreen
import org.example.movique.ComingSoonScreen
import org.example.movique.NotInterestedScreen
import org.example.movique.FranchisesScreen
import org.example.movique.FollowingScreen
import org.example.movique.ui.FollowPinkDark
import org.example.movique.ui.FollowPinkLight
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.ThumbDown
import org.example.movique.RandomPickScreen
import org.example.movique.SettingsScreen
import org.example.movique.YourTasteScreen
import org.example.movique.theme.logoBrush
import org.example.movique.theme.topBarTitle

/**
 * One drawer entry, with its icon's [tint]. [route] null = not built yet: shown greyed
 * out with a "Soon" tag, so the drawer's layout is visible without anything that looks tappable
 * but does nothing.
 */
private class DrawerEntry(val label: String, val icon: ImageVector, val route: Any?, val tint: @Composable () -> Color)

/*
 * Each entry's icon has its own colour, picked for what it is (soft in dark mode, deeper in light):
 * gold for the luck of a random pick, teal for what's ahead, blue for film series, violet for
 * the "magic" of your taste, pink for the people you follow, red for what you turned down, green for About, grey for Settings.
 */
@Composable
internal fun drawerTint(dark: Color, light: Color): Color = if (LocalIsDarkTheme.current) dark else light

// Only things not reachable from the bottom bar, Home's tabs or the Library's tabs.
private val DiscoverEntries = listOf(
	DrawerEntry("Random Pick", Icons.Rounded.Shuffle, RandomPickScreen()) { Accent.gold },
	DrawerEntry("Coming Soon", Icons.Rounded.CalendarMonth, ComingSoonScreen) { Accent.teal },
	DrawerEntry("Franchises", Icons.Rounded.VideoLibrary, FranchisesScreen) { drawerTint(Color(0xFF7FA8E8), Color(0xFF2F62B0)) }
)
private val YouEntries = listOf(
	DrawerEntry("Your Taste", Icons.Rounded.AutoAwesome, YourTasteScreen) { drawerTint(Color(0xFFB59AE6), Color(0xFF6A47B8)) },
	DrawerEntry("Following", Icons.Rounded.Group, FollowingScreen) { drawerTint(FollowPinkDark, FollowPinkLight) },
	DrawerEntry("Not Interested", Icons.Rounded.ThumbDown, NotInterestedScreen) { drawerTint(Color(0xFFE88080), Color(0xFFC0392B)) }
)
private val AppEntries = listOf(
	DrawerEntry("Settings", Icons.Rounded.Settings, SettingsScreen) { MaterialTheme.colorScheme.onSurfaceVariant },
	DrawerEntry("About", Icons.Rounded.Info, AboutScreen) { drawerTint(Color(0xFF8CC99A), Color(0xFF2E7D4A)) }
)

private val RowShape = RoundedCornerShape(12.dp)

private val DrawerCorner = 16.dp
private val DrawerShape = RoundedCornerShape(topEnd = DrawerCorner, bottomEnd = DrawerCorner)

@Composable
fun MoviqueDrawerSheet(
	scope: CoroutineScope,
	drawerState: DrawerState,
	navController: NavHostController,
	currentRoute: String?
) {
	val open: (Any) -> Unit = { route ->
		scope.launch { drawerState.close() }
		if (currentRoute != route::class.qualifiedName) navController.navigate(route) { launchSingleTop = true }
	}

	// Material's drawer sheet is at least 240dp wide; this one is only as wide as its longest row.
	val rim = BarRimColor
	Surface(
		modifier = Modifier
			.width(IntrinsicSize.Max)
			.fillMaxHeight()
			// The same faint rim as the bars, down the open edge and round its corners, fading out
			// towards the top and bottom of the screen.
			.drawWithContent {
				drawContent()
				val e = BarRimWidth.toPx() / 2
				val r = DrawerCorner.toPx()
				val x = size.width - e
				val path = Path().apply {
					moveTo(x - r, e)
					arcTo(Rect(x - 2 * r, e, x, e + 2 * r), 270f, 90f, false)
					lineTo(x, size.height - e - r)
					arcTo(Rect(x - 2 * r, size.height - e - 2 * r, x, size.height - e), 0f, 90f, false)
				}
				drawRim(path, SolidColor(rim), vertical = true)
			},
		shape = DrawerShape,
		color = DrawerDefaults.modalContainerColor,
		tonalElevation = DrawerDefaults.ModalDrawerElevation
	) {
		Column(Modifier.fillMaxHeight().statusBarsPadding().navigationBarsPadding().padding(end = 12.dp)) {
			// Header: close button (where the menu button was) and the logo
			Row(
				modifier = Modifier.padding(top = 4.dp, bottom = 4.dp).padding(horizontal = 12.dp),
				verticalAlignment = Alignment.CenterVertically,
				horizontalArrangement = Arrangement.spacedBy(4.dp)
			) {
				IconButton(onClick = { scope.launch { drawerState.close() } }) {
					Icon(Icons.Rounded.Menu, contentDescription = "Close menu", tint = MaterialTheme.colorScheme.onSurface)
				}
				Text(
					text = "Movique",
					style = MaterialTheme.typography.topBarTitle.copy(brush = MaterialTheme.logoBrush)
				)
			}

			// The sections scroll if the screen is short; Settings and About stay at the bottom.
			Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
				DrawerSection("Discover", DiscoverEntries, currentRoute, open)
				DrawerSection("You", YouEntries, currentRoute, open)
			}

			// Settings and About: two round icon buttons, bottom left.
			Row(
				modifier = Modifier.padding(horizontal = 16.dp).padding(top = 8.dp, bottom = 12.dp),
				horizontalArrangement = Arrangement.spacedBy(10.dp)
			) {
				AppEntries.forEach { entry ->
					val selected = entry.route != null && currentRoute == entry.route::class.qualifiedName
					Box(
						modifier = Modifier
							.size(44.dp)
							.clip(CircleShape)
							.background(
								if (selected) MaterialTheme.colorScheme.secondaryContainer
								else MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f)
							)
							.semantics { this.selected = selected }
							.clickable(role = Role.Button, onClickLabel = entry.label) { entry.route?.let(open) },
						contentAlignment = Alignment.Center
					) {
						Icon(entry.icon, contentDescription = entry.label, tint = entry.tint(), modifier = Modifier.size(22.dp))
					}
				}
			}
		}
	}
}

@Composable
private fun DrawerSection(title: String, entries: List<DrawerEntry>, currentRoute: String?, open: (Any) -> Unit) {
	Text(
		text = title.uppercase(),
		style = MaterialTheme.typography.labelSmall,
		color = MaterialTheme.colorScheme.onSurfaceVariant,
		modifier = Modifier.padding(start = 24.dp, top = 14.dp, bottom = 4.dp)
	)
	entries.forEach { DrawerRow(it, currentRoute, open) }
}

@Composable
private fun DrawerRow(entry: DrawerEntry, currentRoute: String?, open: (Any) -> Unit) {
	val route = entry.route
	val selected = route != null && currentRoute == route::class.qualifiedName
	val tint = entry.tint()
	Row(
		modifier = Modifier
			.fillMaxWidth()
			.padding(horizontal = 12.dp, vertical = 1.dp)
			.height(44.dp)
			.clip(RowShape)
			.then(if (selected) Modifier.background(MaterialTheme.colorScheme.secondaryContainer) else Modifier)
			.then(
				if (route != null) Modifier.semantics { this.selected = selected }.clickable(role = Role.Button) { open(route) }
				else Modifier
			)
			.padding(horizontal = 12.dp),
		verticalAlignment = Alignment.CenterVertically
	) {
		Row(Modifier.weight(1f).alpha(if (route != null) 1f else 0.45f), verticalAlignment = Alignment.CenterVertically) {
			Icon(entry.icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
			Spacer(Modifier.width(14.dp))
			Text(
				entry.label,
				style = MaterialTheme.typography.titleSmall,
				color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface
			)
		}
		if (route == null) {
			Text(
				text = "Soon",
				style = MaterialTheme.typography.labelSmall,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
				modifier = Modifier
					.background(MaterialTheme.colorScheme.surfaceContainerHighest, RoundedCornerShape(50))
					.padding(horizontal = 8.dp, vertical = 2.dp)
			)
		}
	}
}
