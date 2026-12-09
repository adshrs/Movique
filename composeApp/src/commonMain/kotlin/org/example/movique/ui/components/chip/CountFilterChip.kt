package org.example.movique.ui.components.chip

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * A filter pill with an optional coloured [dot] before the label and a [count] badge after it;
 * filled with the primary colour when [selected]. Used by the drawer screens' filter rows.
 */
@Composable
fun CountFilterChip(label: String, count: Int?, dot: Color?, selected: Boolean, onClick: () -> Unit) {
	val colors = MaterialTheme.colorScheme
	val content = if (selected) colors.onPrimary else colors.onSurface
	Row(
		modifier = Modifier
			.height(IntrinsicSize.Min)
			.clip(CircleShape)
			.background(if (selected) colors.primary else colors.surfaceContainer)
			.clickable(onClick = onClick)
			.padding(
				start = if (dot != null) 12.dp else 14.dp,
				end = if (count != null) 5.dp else 14.dp,
				top = 5.dp,
				bottom = 5.dp
			),
		verticalAlignment = Alignment.CenterVertically
	) {
		if (dot != null) {
			Box(Modifier.size(7.dp).background(dot, CircleShape))
			Spacer(Modifier.width(6.dp))
		}
		// Same height with or without a count, so the chips line up.
		Text(label, style = MaterialTheme.typography.labelLarge, color = content)
		if (count != null) {
			Spacer(Modifier.width(6.dp))
			Box(
				Modifier
					.background(content.copy(alpha = 0.12f), CircleShape)
					.padding(horizontal = 8.dp, vertical = 2.dp),
				contentAlignment = Alignment.Center
			) {
				Text("$count", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = content)
			}
		}
	}
}
