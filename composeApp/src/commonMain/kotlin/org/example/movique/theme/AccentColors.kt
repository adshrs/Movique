package org.example.movique.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color

/**
 * The two-tone accent: gold (amber in light mode) + teal. Used by the My Library tab indicator
 * and the loaders, so the app's "moving" bits share one look.
 */
object Accent {
	private val DarkGold = Color(0xFFE8C060)
	private val DarkTeal = Color(0xFF6FA5A0)
	private val LightGold = Color(0xFFE08A1E)
	private val LightTeal = Color(0xFF2E6F6A)

	val gold: Color @Composable @ReadOnlyComposable get() = if (LocalIsDarkTheme.current) DarkGold else LightGold
	val teal: Color @Composable @ReadOnlyComposable get() = if (LocalIsDarkTheme.current) DarkTeal else LightTeal
}
