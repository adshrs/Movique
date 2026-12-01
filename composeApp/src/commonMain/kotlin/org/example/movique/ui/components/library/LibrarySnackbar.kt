package org.example.movique.ui.components.library

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Snackbar in the app's card style (surface container, 0.5dp border, 12dp corners) instead of M3's inverse colors. */
@Composable
fun LibrarySnackbar(data: SnackbarData) {
	val shape = RoundedCornerShape(12.dp)
	val actionLabel = data.visuals.actionLabel
	Snackbar(
		modifier = Modifier
			.padding(horizontal = 16.dp, vertical = 8.dp)
			.border(BorderStroke(0.5.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)), shape),
		shape = shape,
		containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
		contentColor = MaterialTheme.colorScheme.onSurface,
		action = actionLabel?.let {
			{
				TextButton(
					onClick = { data.performAction() },
					colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.primary)
				) { Text(it) }
			}
		}
	) {
		Text(data.visuals.message)
	}
}
