package org.example.movique.util.tools

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.window.DialogProperties

actual fun fullScreenDialogProperties() =
	DialogProperties(usePlatformDefaultWidth = false, usePlatformInsets = false, scrimColor = Color.Transparent)
