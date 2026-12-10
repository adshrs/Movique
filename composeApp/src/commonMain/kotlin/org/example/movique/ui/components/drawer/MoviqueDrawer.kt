package org.example.movique.ui.components.drawer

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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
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
import androidx.compose.material.icons.rounded.ThumbDown
import org.example.movique.RandomPickScreen
import org.example.movique.SettingsScreen
import org.example.movique.YourTasteScreen
import org.example.movique.theme.logoBrush
import org.example.movique.theme.topBarTitle

/**
 * One drawer entry. [route] null = not built yet: shown greyed out with a "Soon" tag, so the
 * drawer's layout is visible without anything that looks tappable but does nothing.
 */
private class DrawerEntry(val label: String, val icon: ImageVector, val route: Any?)

// Only things not reachable from the bottom bar, Home's tabs or the Library's tabs.
private val DiscoverEntries = listOf(
	DrawerEntry("Random Pick", Icons.Rounded.Shuffle, RandomPickScreen),
	DrawerEntry("Coming Soon", Icons.Rounded.CalendarMonth, ComingSoonScreen),
	DrawerEntry("Franchises", Icons.Rounded.VideoLibrary, FranchisesScreen)
)
private val YouEntries = listOf(
	DrawerEntry("Your Taste", Icons.Rounded.AutoAwesome, YourTasteScreen),
	DrawerEntry("Not Interested", Icons.Rounded.ThumbDown, NotInterestedScreen)
)
private val AppEntries = listOf(
	DrawerEntry("Settings", Icons.Rounded.Settings, SettingsScreen),
	DrawerEntry("About", Icons.Rounded.Info, AboutScreen)
)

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

	ModalDrawerSheet(modifier = Modifier.width(300.dp)) {
		Column(Modifier.fillMaxHeight().navigationBarsPadding()) {
			// Header: close button and the logo
			Row(
				modifier = Modifier.padding(top = 4.dp, bottom = 8.dp).padding(horizontal = 12.dp),
				verticalAlignment = Alignment.CenterVertically,
				horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp)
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

			HorizontalDivider(Modifier.padding(horizontal = 24.dp, vertical = 8.dp))
			AppEntries.forEach { DrawerRow(it, currentRoute, open) }
			Spacer(Modifier.height(12.dp))
		}
	}
}

@Composable
private fun DrawerSection(title: String, entries: List<DrawerEntry>, currentRoute: String?, open: (Any) -> Unit) {
	Text(
		text = title,
		style = MaterialTheme.typography.titleSmall,
		color = MaterialTheme.colorScheme.primary,
		modifier = Modifier.padding(start = 28.dp, top = 12.dp, bottom = 4.dp)
	)
	entries.forEach { DrawerRow(it, currentRoute, open) }
}

@Composable
private fun DrawerRow(entry: DrawerEntry, currentRoute: String?, open: (Any) -> Unit) {
	val route = entry.route
	val modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp).height(48.dp)
	val icon: @Composable () -> Unit = {
		Icon(entry.icon, contentDescription = null, modifier = Modifier.padding(end = 4.dp).size(20.dp))
	}
	val label: @Composable () -> Unit = { Text(entry.label, style = MaterialTheme.typography.titleMedium) }
	if (route != null) {
		NavigationDrawerItem(
			icon = icon,
			label = label,
			selected = currentRoute == route::class.qualifiedName,
			onClick = { open(route) },
			modifier = modifier
		)
	} else {
		// Not built yet: same layout as a drawer item, but greyed out and not clickable.
		Row(
			modifier = modifier.fillMaxWidth().padding(start = 16.dp, end = 24.dp),
			verticalAlignment = Alignment.CenterVertically
		) {
			Row(Modifier.weight(1f).alpha(0.45f), verticalAlignment = Alignment.CenterVertically) {
				icon()
				Spacer(Modifier.width(12.dp))
				label()
			}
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
