package org.example.movique.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color

/**
 * Light theme, "ink & paper": content sits on warm paper (like a printed poster or a ticket stub),
 * framed by the dark theme's navy chrome (see [ChromeTheme]). Accents are the dark theme's steel
 * blue, deepened for contrast on paper; filled pills (Trailer, Save, the Movie chip) are navy.
 * As in the dark theme, raised surfaces (cards, sheets) are lighter than the page.
 */
@Composable
fun moviqueLightColorScheme(): ColorScheme = remember {
	lightColorScheme(
		primary = hexToColor("#3E525C"), // Deep steel blue
		onPrimary = hexToColor("#FFFFFF"),
		primaryContainer = hexToColor("#2E3B42"), // Navy pill, matches the chrome
		onPrimaryContainer = hexToColor("#E2E8F0"), // Light gray-blue

		inversePrimary = hexToColor("#D32F2F"), // Muted red for highlights

		secondary = hexToColor("#A38C21"), // Subtle gold
		onSecondary = hexToColor("#1A1500"), // Near-black
		secondaryContainer = hexToColor("#E6D98C"), // Soft golden beige
		onSecondaryContainer = hexToColor("#2C2400"), // Dark gold

		tertiary = hexToColor("#3F6E6A"), // Muted teal
		onTertiary = hexToColor("#FFFFFF"), // White
		tertiaryContainer = hexToColor("#B7D4D1"), // Soft pastel teal
		onTertiaryContainer = hexToColor("#1B3634"), // Deep teal

		background = hexToColor("#E9E3D9"), // Warm paper: the page
		onBackground = hexToColor("#1C252C"), // Deep navy ink
		surface = hexToColor("#EEE9E1"),
		onSurface = hexToColor("#1C252C"), // Deep navy ink

		surfaceVariant = hexToColor("#DDD5C9"), // Warm gray
		onSurfaceVariant = hexToColor("#525C63"), // Slate ink (5.6:1 on the page)

		surfaceTint = hexToColor("#3E525C"),
		inverseSurface = hexToColor("#2C3338"),
		inverseOnSurface = hexToColor("#EEE9E1"),

		error = hexToColor("#B3261E"), // Muted cinematic red
		onError = hexToColor("#FFFFFF"), // White
		errorContainer = hexToColor("#F2B8B5"), // Soft pink-red
		onErrorContainer = hexToColor("#410002"), // Dark red

		outline = hexToColor("#837C72"), // Warm gray
		outlineVariant = hexToColor("#C9C0B3"), // Light warm gray

		scrim = hexToColor("#000000"), // Black overlay

		// Raised surfaces step lighter than the page, mirroring the dark theme's ladder.
		surfaceDim = hexToColor("#DED7CC"),
		surfaceContainerLowest = hexToColor("#E1DACF"),
		surfaceContainerLow = hexToColor("#EEE9E1"),
		surfaceContainer = hexToColor("#F4F0EA"), // Cards
		surfaceContainerHigh = hexToColor("#F8F5F0"),
		surfaceContainerHighest = hexToColor("#FBF9F5"),
		surfaceBright = hexToColor("#FBF9F5"),
	)
}

@Composable
fun moviqueDarkColorScheme(): ColorScheme = remember {
	darkColorScheme(
		primary = hexToColor("#90A4AE"), // Muted steel blue
		onPrimary = hexToColor("#1C252C"), // Deep navy
		primaryContainer = hexToColor("#39414A"), // Charcoal blue
		onPrimaryContainer = hexToColor("#E2E8F0"), // Light gray-blue

		inversePrimary = hexToColor("#D32F2F"), // Muted red highlight

		secondary = hexToColor("#C5AC3D"), // Antique gold
		onSecondary = hexToColor("#1C1C00"), // Deep near-black
		secondaryContainer = hexToColor("#6B5E16"), // Earthy gold
		onSecondaryContainer = hexToColor("#F8ECB0"), // Pale gold

		tertiary = hexToColor("#6FA5A0"), // Soft teal
		onTertiary = hexToColor("#0B2423"), // Deep teal
		tertiaryContainer = hexToColor("#2D4A48"), // Dark teal container
		onTertiaryContainer = hexToColor("#DDEDEA"), // Soft pastel teal

		background = hexToColor("#121212"), // Cinematic deep black
		onBackground = hexToColor("#E0E0E0"), // Light gray
		surface = hexToColor("#1C252C"), // Navy-gray surface
		onSurface = hexToColor("#E0E0E0"), // Light gray

		surfaceVariant = hexToColor("#2E3B42"), // Muted steel gray
		onSurfaceVariant = hexToColor("#A7B1B7"), // Soft gray-blue

		surfaceTint = hexToColor("#90A4AE"),
		inverseSurface = hexToColor("#E0E0E0"),
		inverseOnSurface = hexToColor("#2C3338"),

		error = hexToColor("#CF6679"), // Soft muted red
		onError = hexToColor("#1C0A0A"),
		errorContainer = hexToColor("#8C1D18"),
		onErrorContainer = hexToColor("#FFDAD4"),

		outline = hexToColor("#78909C"), // Light steel-gray
		outlineVariant = hexToColor("#546E7A"), // Darker steel-gray

		scrim = hexToColor("#000000"),

		surfaceBright = hexToColor("#2A2E32"),
		surfaceDim = hexToColor("#14191A"),
		surfaceContainer = hexToColor("#1E2327"),
		surfaceContainerHigh = hexToColor("#252B30"),
		surfaceContainerHighest = hexToColor("#2E343A"),
		surfaceContainerLow = hexToColor("#181C20"),
		surfaceContainerLowest = hexToColor("#0E1114"),
	)
}

fun hexToColor(hex: String): Color {
	val cleanHex = hex.removePrefix("#")
	require(cleanHex.length in 6..8) { "Invalid hex color: $hex" }
	val colorLong = cleanHex.toLong(16)
	return if (cleanHex.length == 8) {
		Color(
			red = ((colorLong shr 16) and 0xFF).toInt(),
			green = ((colorLong shr 8) and 0xFF).toInt(),
			blue = (colorLong and 0xFF).toInt(),
			alpha = ((colorLong shr 24) and 0xFF).toInt()
		)
	} else {
		Color(((colorLong shr 16) and 0xFF).toInt(), ((colorLong shr 8) and 0xFF).toInt(), (colorLong and 0xFF).toInt())
	}
}