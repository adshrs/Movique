package org.example.movique.theme

import androidx.annotation.RequiresApi
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import org.example.movique.theme.thememode.ThemeMode

@Composable
fun MoviqueTheme(themeMode: ThemeMode, content: @Composable () -> Unit) {
	val isDarkTheme = when (themeMode) {
		ThemeMode.LIGHT -> false
		ThemeMode.DARK  -> true
		ThemeMode.SYSTEM -> isSystemInDarkTheme()
	}
	val colorScheme = if (isDarkTheme) moviqueDarkColorScheme() else moviqueLightColorScheme()
	val extraColors = if (isDarkTheme) DarkExtraColors else LightExtraColors
	val typography = moviqueTypography()

	val statusBarIcons = remember { StatusBarIconsController() }
	SystemBarsAppearance(statusBarIcons, defaultDarkIcons = !isDarkTheme)

	CompositionLocalProvider(
		LocalIsDarkTheme provides isDarkTheme,
		LocalExtraColors provides extraColors,
		LocalStatusBarIconsController provides statusBarIcons
	) {
		MaterialTheme(
			colorScheme = colorScheme,
			typography = typography,
			content = content
		)
	}
}

@Composable
expect fun isSystemInDarkTheme(): Boolean

// Separate scope so that a status bar override only recomposes this, not the whole theme.
@Composable
private fun SystemBarsAppearance(controller: StatusBarIconsController, defaultDarkIcons: Boolean) {
	SetSystemBarsAppearance(
		darkStatusBarIcons = controller.darkIconsOverride ?: defaultDarkIcons,
		darkNavigationBarIcons = defaultDarkIcons
	)
}

@Composable
expect fun SetSystemBarsAppearance(darkStatusBarIcons: Boolean, darkNavigationBarIcons: Boolean)