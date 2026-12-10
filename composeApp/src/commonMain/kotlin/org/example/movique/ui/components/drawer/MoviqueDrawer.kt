package org.example.movique.ui.components.drawer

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
import androidx.compose.material3.ModalDrawerSheet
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
	DrawerEntry("Random Pick", Icons.Rounded.Shuffle, RandomPickScreen) { Accent.gold },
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

	ModalDrawerSheet(modifier = Modifier.width(256.dp)) {
		Column(Modifier.fillMaxHeight().navigationBarsPadding()) {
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

			// Settings and About side by side, as two small tiles.
			Row(
				modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(top = 8.dp, bottom = 12.dp),
				horizontalArrangement = Arrangement.spacedBy(8.dp)
			) {
				AppEntries.forEach { entry ->
					val selected = entry.route != null && currentRoute == entry.route::class.qualifiedName
					Row(
						modifier = Modifier
							.weight(1f)
							.height(40.dp)
							.clip(RowShape)
							.background(
								if (selected) MaterialTheme.colorScheme.secondaryContainer
								else MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f)
							)
							.semantics { this.selected = selected }
							.clickable(role = Role.Button) { entry.route?.let(open) },
						horizontalArrangement = Arrangement.Center,
						verticalAlignment = Alignment.CenterVertically
					) {
						Icon(entry.icon, contentDescription = null, tint = entry.tint(), modifier = Modifier.size(18.dp))
						Spacer(Modifier.width(8.dp))
						Text(entry.label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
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
