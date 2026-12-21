package org.example.movique.ui.components.drawer

import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Visibility
import org.example.movique.data.repository.UserLibraryRepository
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.foundation.border
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Person
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.runtime.remember
import com.russhwolf.settings.ObservableSettings
import org.koin.compose.koinInject
import org.example.movique.ProfileScreen
import org.example.movique.ui.AvatarInk
import org.example.movique.ui.initials
import org.example.movique.ui.components.profile.Label
import org.example.movique.ui.components.profile.UserAvatar
import org.example.movique.ui.components.profile.rememberProfileName
import org.example.movique.viewmodel.ProfileNameKey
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
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.DrawerState
import androidx.compose.material3.Icon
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

/**
 * One drawer entry, with its icon's [tint]. [route] null = not built yet: shown greyed out
 * with a "Soon" tag.
 */
private class DrawerEntry(val label: String, val icon: ImageVector, val route: Any?, val tint: @Composable () -> Color)

/*
 * Each entry's icon has its own colour, picked for what it is (soft in dark mode, deeper in light):
 * gold for the luck of a random pick, teal for what's ahead, blue for film series, violet for
 * the "magic" of your taste, pink for the people you follow, red for what you turned down, green for About, grey for Settings.
 */
@Composable
internal fun drawerTint(dark: Color, light: Color): Color = if (LocalIsDarkTheme.current) dark else light

/* Each place's colour, shared with Settings so a place looks the same wherever it's listed. */
@Composable internal fun franchisesTint() = drawerTint(Color(0xFF7FA8E8), Color(0xFF2F62B0))
@Composable internal fun yourTasteTint() = drawerTint(Color(0xFFB59AE6), Color(0xFF6A47B8))
@Composable internal fun followingTint() = drawerTint(FollowPinkDark, FollowPinkLight)
@Composable internal fun notInterestedTint() = drawerTint(Color(0xFFE88080), Color(0xFFC0392B))
@Composable internal fun aboutTint() = drawerTint(Color(0xFF8CC99A), Color(0xFF2E7D4A))

// Only things not reachable from the bottom bar, Home's tabs or the Library's tabs.
private val DiscoverEntries = listOf(
	DrawerEntry("Coming Soon", Icons.Rounded.CalendarMonth, ComingSoonScreen) { Accent.teal },
	DrawerEntry("Franchises", Icons.Rounded.VideoLibrary, FranchisesScreen) { franchisesTint() },
	DrawerEntry("Random Pick", Icons.Rounded.Shuffle, RandomPickScreen()) { Accent.gold }
)
private val YouEntries = listOf(
	DrawerEntry("Your Taste", Icons.Rounded.AutoAwesome, YourTasteScreen) { yourTasteTint() },
	DrawerEntry("Following", Icons.Rounded.Group, FollowingScreen) { followingTint() },
	DrawerEntry("Not Interested", Icons.Rounded.ThumbDown, NotInterestedScreen) { notInterestedTint() }
)
private val AppEntries = listOf(
	DrawerEntry("Settings", Icons.Rounded.Settings, SettingsScreen) { MaterialTheme.colorScheme.onSurfaceVariant },
	DrawerEntry("About", Icons.Rounded.Info, AboutScreen) { aboutTint() }
)

private val DrawerCorner = 16.dp
private val DrawerShape = RoundedCornerShape(topEnd = DrawerCorner, bottomEnd = DrawerCorner)
private val DrawerWidth = 260.dp

/** The Profile's card: a faint wash of the text colour, softly rounded. */
private val CardShape = RoundedCornerShape(16.dp)
private val RowHeight = 42.dp

/**
 * The drawer: you at the top (opening your Profile), the places as a plain list in their own
 * colours, and Settings and About as two round icon buttons at the foot.
 */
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
	val openProfile: () -> Unit = {
		scope.launch { drawerState.close() }
		// As the bottom bar's Profile tab does.
		navController.navigate(ProfileScreen) {
			popUpTo(navController.graph.startDestinationId) { saveState = true }
			launchSingleTop = true
			restoreState = true
		}
	}
	val name = rememberProfileName()
	val library = koinInject<UserLibraryRepository>()
	val stats by remember(library) { library.observeStats() }.collectAsState(null)

	val rim = BarRimColor
	Surface(
		modifier = Modifier
			.width(DrawerWidth)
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
		color = MaterialTheme.colorScheme.background,
		tonalElevation = DrawerDefaults.ModalDrawerElevation
	) {
		Column(Modifier.fillMaxHeight().statusBarsPadding().navigationBarsPadding()) {
			YouRow(
				name = name,
				watched = stats?.watchedCount,
				favorites = stats?.favoriteCount,
				selected = currentRoute == ProfileScreen::class.qualifiedName,
				onClick = openProfile
			)

			// The places scroll if the screen is short; Settings and About stay at the foot.
			Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 8.dp)) {
				DrawerGroup("Discover", DiscoverEntries, currentRoute, open)
				DrawerGroup("You", YouEntries, currentRoute, open)
			}

			// Settings and About: two round icon buttons at the foot.
			Row(
				modifier = Modifier.padding(horizontal = 16.dp).padding(top = 6.dp, bottom = 10.dp),
				horizontalArrangement = Arrangement.spacedBy(8.dp)
			) {
				AppEntries.forEach { entry ->
					val selected = entry.route != null && currentRoute == entry.route::class.qualifiedName
					Box(
						modifier = Modifier
							.size(40.dp)
							.clip(CircleShape)
							.background(MaterialTheme.colorScheme.onSurface.copy(alpha = if (selected) 0.1f else 0.05f))
							.semantics { this.selected = selected }
							.clickable(role = Role.Button, onClickLabel = entry.label) { entry.route?.let(open) },
						contentAlignment = Alignment.Center
					) {
						Icon(entry.icon, contentDescription = entry.label, tint = entry.tint(), modifier = Modifier.size(20.dp))
					}
				}
			}
		}
	}
}

/**
 * You, at the top of the drawer: the Profile's avatar (small), your name and two of your
 * numbers. Opens your Profile.
 */
@Composable
private fun YouRow(name: String?, watched: Int?, favorites: Int?, selected: Boolean, onClick: () -> Unit) {
	Row(
		Modifier
			.padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 0.dp)
			.fillMaxWidth()
			.clip(CardShape)
			.then(if (selected) Modifier.background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)) else Modifier)
			.clickable(role = Role.Button, onClickLabel = "Open your profile", onClick = onClick)
			.semantics(mergeDescendants = true) { this.selected = selected }
			.padding(horizontal = 8.dp, vertical = 6.dp),
		verticalAlignment = Alignment.CenterVertically
	) {
		MiniAvatar(name)
		Spacer(Modifier.width(12.dp))
		Column(Modifier.weight(1f)) {
			Text(
				name ?: "Your profile",
				style = MaterialTheme.typography.titleMedium,
				fontWeight = FontWeight.Bold,
				color = MaterialTheme.colorScheme.onSurface,
				maxLines = 1,
				overflow = TextOverflow.Ellipsis
			)
			val muted = MaterialTheme.colorScheme.onSurfaceVariant
			if (watched != null && favorites != null && watched + favorites > 0) {
				// The Profile's marks: an eye for watched, a heart for favourites.
				Row(verticalAlignment = Alignment.CenterVertically) {
					Icon(Icons.Rounded.Visibility, contentDescription = "Watched", tint = Accent.teal, modifier = Modifier.size(14.dp))
					Spacer(Modifier.width(4.dp))
					Text("$watched", style = MaterialTheme.typography.bodySmall, color = muted)
					Spacer(Modifier.width(12.dp))
					Icon(Icons.Rounded.Favorite, contentDescription = "Favourites", tint = Color(0xFFE5484D), modifier = Modifier.size(13.dp))
					Spacer(Modifier.width(4.dp))
					Text("$favorites", style = MaterialTheme.typography.bodySmall, color = muted)
				}
			} else {
				Text(if (name == null) "Tap to add your name" else "Your profile", style = MaterialTheme.typography.bodySmall, color = muted, maxLines = 1)
			}
		}
		Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
	}
}

/** The Profile's avatar, small, ringed in the page colour. */
@Composable
private fun MiniAvatar(name: String?) {
	UserAvatar(
		name, size = 42.dp, fontSize = 16.sp,
		modifier = Modifier.border(3.dp, MaterialTheme.colorScheme.background, CircleShape).padding(3.dp)
	)
}

/** A labelled group of places: a plain list, no card. */
@Composable
private fun DrawerGroup(title: String, entries: List<DrawerEntry>, currentRoute: String?, open: (Any) -> Unit) {
	Label(title, Modifier.padding(start = 12.dp, top = 14.dp, bottom = 2.dp))
	entries.forEach { DrawerRow(it, currentRoute, open) }
}

/** The place's own-coloured icon and its name; the open one sits on a soft pill of its colour. */
@Composable
private fun DrawerRow(entry: DrawerEntry, currentRoute: String?, open: (Any) -> Unit) {
	val route = entry.route
	val selected = route != null && currentRoute == route::class.qualifiedName
	val tint = entry.tint()
	Row(
		modifier = Modifier
			.fillMaxWidth()
			.height(RowHeight)
			.clip(CircleShape)
			.then(if (selected) Modifier.background(tint.copy(alpha = 0.14f)) else Modifier)
			.then(
				if (route != null) Modifier.semantics { this.selected = selected }.clickable(role = Role.Button) { open(route) }
				else Modifier
			)
			.padding(horizontal = 12.dp),
		verticalAlignment = Alignment.CenterVertically
	) {
		Row(Modifier.weight(1f).alpha(if (route != null) 1f else 0.45f), verticalAlignment = Alignment.CenterVertically) {
			Icon(entry.icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
			Spacer(Modifier.width(14.dp))
			Text(
				entry.label,
				style = MaterialTheme.typography.bodyLarge,
				fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
				color = MaterialTheme.colorScheme.onSurface,
				maxLines = 1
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
