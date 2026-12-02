package org.example.movique.ui.components.card

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp

/** Icon with a short label under it, for the buttons a tapped card shows ("Add", "View"). */
@Composable
fun CardActionButton(icon: ImageVector, label: String, description: String, modifier: Modifier = Modifier) {
	Column(
		modifier = modifier.clearAndSetSemantics { contentDescription = description },
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.spacedBy(1.dp)
	) {
		Icon(
			imageVector = icon,
			contentDescription = null,
			modifier = Modifier.size(22.dp),
			tint = MaterialTheme.colorScheme.primary
		)
		Text(
			text = label,
			style = MaterialTheme.typography.labelSmall,
			color = MaterialTheme.colorScheme.primary,
			maxLines = 1
		)
	}
}
