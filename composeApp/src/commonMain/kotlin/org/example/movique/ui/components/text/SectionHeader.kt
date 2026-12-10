package org.example.movique.ui.components.text

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** A section's title on a franchise or person page, with an optional quieter [subtitle] beside it. */
@Composable
fun SectionHeader(title: String, subtitle: String?, top: Dp, modifier: Modifier = Modifier) {
	Row(
		modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = top, bottom = 12.dp),
		verticalAlignment = Alignment.Bottom
	) {
		Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
		if (subtitle != null) {
			Spacer(Modifier.width(8.dp))
			Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 2.dp))
		}
	}
}
