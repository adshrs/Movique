package org.example.movique.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Lets a screen temporarily decide the status bar icon color (e.g. when an image is drawn behind the status bar).
 * When several screens request an override at once (e.g. during a navigation transition), the most recent wins.
 */
@Stable
class StatusBarIconsController {
	private val requests = mutableStateListOf<Pair<Any, Boolean>>()

	/** `true` = dark icons, `false` = light icons, `null` = follow the theme. */
	val darkIconsOverride: Boolean?
		get() = requests.lastOrNull()?.second

	internal fun request(owner: Any, darkIcons: Boolean?) {
		val index = requests.indexOfFirst { it.first === owner }
		when {
			darkIcons == null -> if (index >= 0) requests.removeAt(index)
			index >= 0 -> requests[index] = owner to darkIcons
			else -> requests.add(owner to darkIcons)
		}
	}
}

val LocalStatusBarIconsController = staticCompositionLocalOf { StatusBarIconsController() }

/** Same mechanism for the navigation bar (gesture handle / buttons) at the bottom of the screen. */
val LocalNavigationBarIconsController = staticCompositionLocalOf { StatusBarIconsController() }

/**
 * Overrides the status bar icon color while this composable is in the composition.
 * Pass `null` to fall back to the theme's default.
 */
@Composable
fun OverrideStatusBarIcons(darkIcons: Boolean?) = OverrideIcons(LocalStatusBarIconsController.current, darkIcons)

/** Overrides the navigation bar icon color while this composable is in the composition. */
@Composable
fun OverrideNavigationBarIcons(darkIcons: Boolean?) = OverrideIcons(LocalNavigationBarIconsController.current, darkIcons)

@Composable
private fun OverrideIcons(controller: StatusBarIconsController, darkIcons: Boolean?) {
	val owner = remember { Any() }
	LaunchedEffect(controller, darkIcons) { controller.request(owner, darkIcons) }
	DisposableEffect(controller) {
		onDispose { controller.request(owner, null) }
	}
}
