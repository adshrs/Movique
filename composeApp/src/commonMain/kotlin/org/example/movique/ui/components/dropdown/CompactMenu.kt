package org.example.movique.ui.components.dropdown

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp

/*
 * The app's dropdown menus: one compact look everywhere (tight rows, small icons, 12dp corners,
 * a hairline border), instead of Material's roomy 48dp default rows.
 */

val MenuShape = RoundedCornerShape(12.dp)

@Composable
fun CompactDropdownMenu(
	expanded: Boolean,
	onDismissRequest: () -> Unit,
	modifier: Modifier = Modifier,
	offset: DpOffset = DpOffset(0.dp, 4.dp),
	content: @Composable ColumnScope.() -> Unit
) {
	DropdownMenu(
		expanded = expanded,
		onDismissRequest = onDismissRequest,
		modifier = modifier,
		offset = offset,
		shape = MenuShape,
		containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
		tonalElevation = 0.dp,
		shadowElevation = 6.dp,
		border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)),
		content = content
	)
}

/**
 * One row of a [CompactDropdownMenu]: optional [icon], the [text] (with an optional [supporting]
 * line under it) and a check when [selected].
 */
@Composable
fun CompactMenuItem(
	text: String,
	onClick: () -> Unit,
	modifier: Modifier = Modifier,
	icon: ImageVector? = null,
	iconTint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
	supporting: String? = null,
	selected: Boolean = false
) {
	Row(
		modifier = modifier
			.semantics { this.selected = selected }
			.clickable(role = Role.Button, onClick = onClick)
			.widthIn(min = 132.dp, max = 260.dp)
			.heightIn(min = 36.dp)
			.padding(horizontal = 12.dp, vertical = if (supporting != null) 7.dp else 6.dp),
		verticalAlignment = Alignment.CenterVertically
	) {
		if (icon != null) {
			Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(18.dp))
			Spacer(Modifier.width(10.dp))
		}
		Column(Modifier.weight(1f, fill = false)) {
			Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
			if (supporting != null) {
				Text(supporting, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
			}
		}
		Spacer(Modifier.weight(0.001f))
		if (selected) {
			Spacer(Modifier.width(12.dp))
			Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
		}
	}
}
