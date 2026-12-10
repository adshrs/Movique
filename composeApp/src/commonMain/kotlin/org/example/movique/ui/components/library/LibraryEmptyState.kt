package org.example.movique.ui.components.library

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/**
 * Empty Library tab, in the same style as the app's error states (round icon, bold title, short
 * message), with a pill button to go and find something to save.
 */
@Composable
fun LibraryEmptyState(
	icon: ImageVector,
	title: String,
	message: String,
	onBrowse: () -> Unit,
	modifier: Modifier = Modifier,
	browseLabel: String = "Browse movies",
	browseIcon: ImageVector = Icons.Rounded.Movie
) {
	Column(
		modifier = modifier.fillMaxSize().padding(horizontal = 40.dp),
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.Center
	) {
		Box(
			modifier = Modifier
				.size(72.dp)
				.background(MaterialTheme.colorScheme.surfaceContainer, CircleShape)
				.border(BorderStroke(0.5.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)), CircleShape),
			contentAlignment = Alignment.Center
		) {
			Icon(icon, contentDescription = null, modifier = Modifier.size(32.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
		}
		Spacer(Modifier.height(16.dp))
		Text(
			text = title,
			style = MaterialTheme.typography.titleMedium,
			fontWeight = FontWeight.Bold,
			color = MaterialTheme.colorScheme.onSurface,
			textAlign = TextAlign.Center
		)
		Spacer(Modifier.height(6.dp))
		Text(
			text = message,
			style = MaterialTheme.typography.bodyMedium,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
			textAlign = TextAlign.Center
		)
		Spacer(Modifier.height(20.dp))
		OutlinedButton(
			modifier = Modifier.height(32.dp),
			onClick = onBrowse,
			contentPadding = PaddingValues(start = 12.dp, end = 16.dp),
			colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
			border = BorderStroke(0.5.dp, DividerDefaults.color)
		) {
			Icon(browseIcon, contentDescription = null, modifier = Modifier.size(16.dp))
			Spacer(Modifier.width(6.dp))
			Text(text = browseLabel, style = MaterialTheme.typography.labelLarge)
		}
	}
}
