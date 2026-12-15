package org.example.movique.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material3.Icon
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import org.example.movique.data.repository.StreamingServices
import org.example.movique.ui.components.discover.ServiceLogoStack
import org.example.movique.ui.components.discover.ServicesSheet
import org.koin.compose.koinInject
import org.example.movique.ui.components.bottombar.noBarBottomSpace
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import org.example.movique.ui.components.settingsoption.ThemeSelector
import org.example.movique.ui.components.topbar.BackTopBar

@Composable
fun SettingsScreen(
	navController: NavHostController,
	innerPadding: PaddingValues
) {
	Box(modifier = Modifier.fillMaxSize()) {
		Scaffold {
			Column(
				modifier = Modifier
					.fillMaxSize()
					.verticalScroll(rememberScrollState())
			) {
				Spacer(modifier = Modifier.padding(WindowInsets.statusBars.asPaddingValues()))
				Spacer(modifier = Modifier.height(TopAppBarDefaults.TopAppBarExpandedHeight + 16.dp))

				// General Section
				Column(
					modifier = Modifier
						.fillMaxWidth()
						.padding(horizontal = 16.dp),
				) {
					Text(
						text = "General",
						style = MaterialTheme.typography.titleSmall,
						color = MaterialTheme.colorScheme.primary
					)
					Spacer(modifier = Modifier.height(8.dp))
					ThemeSelector()
					Spacer(modifier = Modifier.height(16.dp))
					StreamingServicesRow()
				}
				Spacer(modifier = Modifier.height(noBarBottomSpace()))
			}
		}

		BackTopBar(title = "Settings", onBack = { navController.popBackStack() })
	}
}

/** "Streaming services": the user's country and services, used by Search and Library filters. */
@Composable
private fun StreamingServicesRow() {
	val services = koinInject<StreamingServices>()
	val chosen by services.selected.collectAsState()
	val region by services.region.collectAsState()
	var open by remember { mutableStateOf(false) }
	if (open) ServicesSheet(onDismiss = { open = false })
	Row(
		modifier = Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).clickable { open = true }.padding(vertical = 6.dp),
		verticalAlignment = Alignment.CenterVertically
	) {
		Icon(Icons.Rounded.LiveTv, contentDescription = null, modifier = Modifier.size(18.dp))
		Spacer(modifier = Modifier.width(8.dp))
		Column(Modifier.weight(1f)) {
			Text("Streaming services", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
			Text(
				if (chosen.isEmpty()) "None chosen · $region" else "${chosen.joinToString { it.name }} · $region",
				style = MaterialTheme.typography.bodySmall,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
				maxLines = 1,
				overflow = TextOverflow.Ellipsis
			)
		}
		if (chosen.isNotEmpty()) ServiceLogoStack(chosen, size = 22)
		Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
	}
}
