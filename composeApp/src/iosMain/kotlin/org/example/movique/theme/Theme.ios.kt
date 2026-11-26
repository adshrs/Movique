package org.example.movique.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.uikit.LocalUIViewController
import org.example.movique.StatusBarHostViewController
import platform.UIKit.UITraitCollection
import platform.UIKit.UIUserInterfaceStyle
import platform.UIKit.currentTraitCollection

@Composable
actual fun isSystemInDarkTheme(): Boolean {
	return UITraitCollection.currentTraitCollection.userInterfaceStyle == UIUserInterfaceStyle.UIUserInterfaceStyleDark
}

@Composable
actual fun SetSystemBarsAppearance(darkStatusBarIcons: Boolean, darkNavigationBarIcons: Boolean) {
	// iOS has no navigation bar icons; the status bar style is owned by the root StatusBarHostViewController.
	val host = LocalUIViewController.current.parentViewController as? StatusBarHostViewController
	SideEffect {
		host?.darkStatusBarIcons = darkStatusBarIcons
	}
}
