package org.example.movique.ui.components.button

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

/**
 * The app's small outlined pill (the details page's "See more" style): hairline border, primary
 * text, optional leading icon. For a secondary action next to a setting, not a main button.
 */
@Composable
fun PillButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null) {
	OutlinedButton(
		modifier = modifier.height(28.dp),
		onClick = onClick,
		contentPadding = PaddingValues(start = if (icon != null) 8.dp else 12.dp, end = 12.dp),
		colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
		border = BorderStroke(0.5.dp, DividerDefaults.color)
	) {
		if (icon != null) {
			Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
			Spacer(Modifier.width(4.dp))
		}
		Text(text, style = MaterialTheme.typography.labelMedium)
	}
}
