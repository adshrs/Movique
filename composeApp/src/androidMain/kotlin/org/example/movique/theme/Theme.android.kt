package org.example.movique.theme

import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import android.content.res.Configuration
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowInsetsControllerCompat
import org.example.movique.theme.thememode.ThemeMode

@Composable
actual fun isSystemInDarkTheme(): Boolean {
	val uiMode = LocalConfiguration.current.uiMode
	return (uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
}

@Composable
actual fun SetSystemBarsAppearance(darkStatusBarIcons: Boolean, darkNavigationBarIcons: Boolean) {
	val view = LocalView.current
	if (!view.isInEditMode) {
		SideEffect {
			// Bars are transparent via enableEdgeToEdge() in MainActivity; only icon contrast is controlled here.
			val window = (view.context as Activity).window
			val controller = WindowInsetsControllerCompat(window, view)
			controller.isAppearanceLightStatusBars = darkStatusBarIcons
			controller.isAppearanceLightNavigationBars = darkNavigationBarIcons
		}
	}
}