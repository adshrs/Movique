package org.example.movique.util.tools

import androidx.compose.ui.window.DialogProperties

/** A dialog that reaches every edge of the screen, under the status and navigation bars, with no scrim of its own. */
expect fun fullScreenDialogProperties(): DialogProperties
