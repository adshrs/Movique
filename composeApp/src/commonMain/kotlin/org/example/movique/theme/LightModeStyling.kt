package org.example.movique.theme

import androidx.compose.material3.BottomAppBarDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf

/** Whether the app is currently in its dark theme (after applying the System / Light / Dark setting). */
val LocalIsDarkTheme = staticCompositionLocalOf { true }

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

/**
 * Background of the top bars and the bottom navigation bar. Dark mode: the surface container, as
 * before. Light mode: a steel tint a little darker than the page, so the bars frame the content.
 */
val MaterialTheme.barColor: Color
	@Composable get() = if (LocalIsDarkTheme.current) BottomAppBarDefaults.containerColor else LightBarColor

/** The Search screen's top bar fades from the page colour in dark mode (unchanged); light uses [barColor]. */
val MaterialTheme.searchBarColor: Color
	@Composable get() = if (LocalIsDarkTheme.current) colorScheme.background else LightBarColor

private val LightBarColor = Color(0xFFBDC8D0)
