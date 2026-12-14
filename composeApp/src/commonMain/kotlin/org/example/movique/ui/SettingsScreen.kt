package org.example.movique.ui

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
				}
				Spacer(modifier = Modifier.height(noBarBottomSpace()))
			}
		}

		BackTopBar(title = "Settings", onBack = { navController.popBackStack() })
	}
}
