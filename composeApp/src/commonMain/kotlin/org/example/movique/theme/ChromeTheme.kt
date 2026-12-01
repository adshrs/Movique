package org.example.movique.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf

/** Whether the app is currently in its dark theme (after applying the System / Light / Dark setting). */
val LocalIsDarkTheme = staticCompositionLocalOf { true }

/**
 * The app's "chrome" (top bars, the bottom navigation bar, the floating action bar) is always drawn
 * in the dark theme. In dark mode this is a no-op; in light mode it gives the light content a dark
 * cinematic frame, with every colour inside the bar (icons, selection, gold, heart red) exactly as
 * in dark mode.
 *
 * @param ownsStatusBar set for a bar drawn behind the status bar: requests light status bar icons.
 * @param ownsNavigationBar set for a bar drawn behind the navigation bar: requests light icons there.
 */
@Composable
fun ChromeTheme(
	ownsStatusBar: Boolean = false,
	ownsNavigationBar: Boolean = false,
	content: @Composable () -> Unit
) {
	if (LocalIsDarkTheme.current) {
		content()
		return
	}
	if (ownsStatusBar) OverrideStatusBarIcons(darkIcons = false)
	if (ownsNavigationBar) OverrideNavigationBarIcons(darkIcons = false)
	CompositionLocalProvider(LocalExtraColors provides DarkExtraColors) {
		MaterialTheme(
			colorScheme = moviqueDarkColorScheme(),
			typography = MaterialTheme.typography,
			shapes = MaterialTheme.shapes,
			content = content
		)
	}
}

/**
 * Light theme only: a soft, navy-tinted shadow under cards. Dark themes show depth with lighter
 * surfaces; light themes need a shadow. Returns [Modifier] unchanged in dark mode.
 * Apply it before any `clip`, or the shadow is clipped away.
 */
@Composable
fun Modifier.lightCardShadow(shape: Shape): Modifier =
	if (LocalIsDarkTheme.current) this
	else this.shadow(
		elevation = 5.dp,
		shape = shape,
		clip = false,
		ambientColor = CardShadowColor.copy(alpha = 0.22f),
		spotColor = CardShadowColor.copy(alpha = 0.30f)
	)

private val CardShadowColor = Color(0xFF1C252C) // navy, the chrome colour

/** The little bar before section titles: steel blue in dark mode (unchanged), amber gold in light. */
val MaterialTheme.sectionMarkerColor: Color
	@Composable get() = if (LocalIsDarkTheme.current) colorScheme.primary else extraColors.ratingGold
