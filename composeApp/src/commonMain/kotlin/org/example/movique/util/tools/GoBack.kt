package org.example.movique.util.tools

import androidx.lifecycle.Lifecycle
import androidx.navigation.NavController

/**
 * Back, from a screen's own back button. Does nothing unless the screen on top has fully arrived
 * (RESUMED) and there is a screen under it. Without this, a second tap on a screen that is already
 * animating away pops the one beneath it too, and tapping fast enough could pop Home itself and
 * leave the app with nothing to show.
 */
fun NavController.goBack() {
	val current = currentBackStackEntry ?: return
	if (previousBackStackEntry == null) return
	if (current.lifecycle.currentState != Lifecycle.State.RESUMED) return
	popBackStack()
}
