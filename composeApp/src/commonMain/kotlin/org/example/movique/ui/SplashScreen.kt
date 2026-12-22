package org.example.movique.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import kotlinx.coroutines.delay
import org.example.movique.HomeScreen
import org.example.movique.ui.components.logo.AppLogo

@Composable
fun SplashScreen(navController: NavHostController) {
	LaunchedEffect(Unit) {
		delay(3000)
		navController.navigate(HomeScreen) {
			popUpTo(navController.graph.startDestinationId) { inclusive = true }
		}
	}

	Box(
		modifier = Modifier
			.fillMaxSize()
			.background(MaterialTheme.colorScheme.background),
		contentAlignment = Alignment.Center
	) {
		AppLogo(height = 38.dp)
	}
}