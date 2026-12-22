package org.example.movique.ui

import org.example.movique.util.tools.goBack

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import org.example.movique.AboutScreen
import org.example.movique.FollowingScreen
import org.example.movique.NotInterestedScreen
import org.example.movique.YourTasteScreen
import org.example.movique.data.repository.StreamingServices
import org.example.movique.networking.APP_VERSION
import org.example.movique.theme.Accent
import org.example.movique.ui.components.bottombar.noBarBottomSpace
import org.example.movique.ui.components.discover.ServiceLogoStack
import org.example.movique.ui.components.discover.ServicesSheet
import org.example.movique.ui.components.drawer.aboutTint
import org.example.movique.ui.components.drawer.followingTint
import org.example.movique.ui.components.drawer.notInterestedTint
import org.example.movique.ui.components.drawer.yourTasteTint
import org.example.movique.ui.components.settingsoption.SettingsLabel
import org.example.movique.ui.components.settingsoption.SettingsRow
import org.example.movique.ui.components.settingsoption.ThemeChoice
import org.example.movique.ui.components.topbar.BackTopBar
import org.koin.compose.koinInject
import org.koin.core.qualifier.named

/**
 * Settings: how the app looks, where you watch, the controls behind your recommendations, and
 * About. The places listed here keep the colours they have in the drawer.
 */
@Composable
fun SettingsScreen(
	navController: NavHostController,
	innerPadding: PaddingValues
) {
	val version = koinInject<String>(named(APP_VERSION))
	val go: (Any) -> Unit = { navController.navigate(it) { launchSingleTop = true } }

	Box(modifier = Modifier.fillMaxSize()) {
		Scaffold {
			Column(
				modifier = Modifier
					.fillMaxSize()
					.verticalScroll(rememberScrollState())
			) {
				Spacer(modifier = Modifier.padding(WindowInsets.statusBars.asPaddingValues()))
				Spacer(modifier = Modifier.height(TopAppBarDefaults.TopAppBarExpandedHeight - 8.dp))

				SettingsLabel("Appearance")
				ThemeChoice()

				SettingsLabel("Where you watch")
				StreamingServicesRow()

				SettingsLabel("Recommendations")
				SettingsRow(Icons.Rounded.AutoAwesome, yourTasteTint(), "Your Taste", "What it's learned, and your genre settings", onClick = { go(YourTasteScreen) })
				SettingsRow(Icons.Rounded.ThumbDown, notInterestedTint(), "Not Interested", "Titles you've hidden, to bring back", onClick = { go(NotInterestedScreen) })
				SettingsRow(Icons.Rounded.Group, followingTint(), "Following", "People whose new work you keep up with", divider = false, onClick = { go(FollowingScreen) })

				SettingsLabel("Scenedot")
				SettingsRow(Icons.Rounded.Info, aboutTint(), "About", divider = false, onClick = { go(AboutScreen) }) {
					if (version.isNotBlank()) {
						Text("v$version", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
					}
					Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp))
				}

				Spacer(modifier = Modifier.height(noBarBottomSpace()))
			}
		}

		BackTopBar(title = "Settings", onBack = { navController.goBack() })
	}
}

/** Your country and streaming services, used by Search's and the Library's filters. */
@Composable
private fun StreamingServicesRow() {
	val services = koinInject<StreamingServices>()
	val chosen by services.selected.collectAsState()
	val region by services.region.collectAsState()
	var open by remember { mutableStateOf(false) }
	if (open) ServicesSheet(onDismiss = { open = false })
	SettingsRow(
		Icons.Rounded.LiveTv,
		Accent.teal,
		"Streaming services",
		if (chosen.isEmpty()) "None chosen yet · $region" else "${chosen.size} chosen · $region",
		divider = false,
		onClick = { open = true }
	) {
		if (chosen.isNotEmpty()) ServiceLogoStack(chosen, size = 22)
		Icon(
			Icons.Rounded.ChevronRight,
			contentDescription = null,
			tint = MaterialTheme.colorScheme.onSurfaceVariant,
			modifier = Modifier.padding(start = 4.dp)
		)
	}
}
