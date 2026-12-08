package org.example.movique.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomAppBarDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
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

/**
 * Background of the top bars and the bottom navigation bar. Dark mode: the surface container, as
 * before. Light mode: a steel tint a little darker than the page, so the bars frame the content.
 */
val MaterialTheme.barColor: Color
	@Composable get() = if (LocalIsDarkTheme.current) BottomAppBarDefaults.containerColor else LightBarColor

private val LightBarColor = Color(0xFFB2BEC6)

val BarCornerRadius = 24.dp

/** Top bars round their bottom corners and the bottom bar its top corners, so content shows around them. */
val TopBarShape = RoundedCornerShape(bottomStart = BarCornerRadius, bottomEnd = BarCornerRadius)
val BottomBarShape = RoundedCornerShape(topStart = BarCornerRadius, topEnd = BarCornerRadius)

/** Height of the top bars' title row (Material's default is 64dp). */
val TopBarHeight = 56.dp

/**
 * The "Movique" wordmark: a diagonal sweep from the theme's steel blue into its teal, built only
 * from colours already in the palette. Light steel -> teal in dark mode; deep steel -> deep teal in
 * light mode so it reads on the light steel bar.
 */
val MaterialTheme.logoBrush: Brush
	@Composable get() = Brush.linearGradient(
		colors = if (LocalIsDarkTheme.current) DarkLogoSteelTeal else LightLogoSteelTeal,
		start = Offset.Zero,
		end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
	)

private val DarkLogoSteelTeal = listOf(Color(0xFFB7C8D0), Color(0xFF90A4AE), Color(0xFF6FA5A0))
private val LightLogoSteelTeal = listOf(Color(0xFF55707C), Color(0xFF3E525C), Color(0xFF3F6E6A))
