package org.example.movique.ui.components.settingsoption

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.example.movique.theme.thememode.ThemeMode
import org.example.movique.theme.thememode.ThemeRepository
import org.example.movique.ui.components.profile.Label
import org.koin.compose.koinInject

/*
 * Settings and About in the Profile's style: small spaced labels over plain rows, each with the
 * place's own-coloured icon, hairlines between them. No cards.
 */

/** A group's small spaced label. */
@Composable
fun SettingsLabel(text: String) {
	Label(text, Modifier.padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 4.dp))
}

/**
 * One row: the [icon] in its [tint], a [title] and an optional [subtitle], and on the right either
 * [trailing] or (when it opens something) a chevron. [divider] draws the hairline under it.
 */
@Composable
fun SettingsRow(
	icon: ImageVector,
	tint: Color,
	title: String,
	subtitle: String? = null,
	divider: Boolean = true,
	onClick: (() -> Unit)? = null,
	trailing: (@Composable RowScope.() -> Unit)? = null
) {
	Column(Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)) {
		Row(
			Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = 20.dp, vertical = 10.dp),
			verticalAlignment = Alignment.CenterVertically
		) {
			Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
			Spacer(Modifier.width(16.dp))
			Column(Modifier.weight(1f)) {
				Text(title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
				if (subtitle != null) {
					Text(
						subtitle,
						style = MaterialTheme.typography.bodySmall,
						color = MaterialTheme.colorScheme.onSurfaceVariant,
						maxLines = 2,
						overflow = TextOverflow.Ellipsis
					)
				}
			}
			if (trailing != null) {
				Spacer(Modifier.width(8.dp))
				trailing()
			} else if (onClick != null) {
				Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
			}
		}
		if (divider) HorizontalDivider(Modifier.padding(start = 58.dp), thickness = 0.5.dp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
	}
}

/** Theme as three side-by-side choices (System, Light, Dark) instead of a menu. */
@Composable
fun ThemeChoice() {
	val repo: ThemeRepository = koinInject()
	val current by remember { repo.observeTheme() }.collectAsState(initial = ThemeMode.SYSTEM)
	val scope = rememberCoroutineScope()
	Row(
		Modifier
			.padding(horizontal = 20.dp, vertical = 8.dp)
			.fillMaxWidth()
			.clip(RoundedCornerShape(16.dp))
			.background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
			.padding(4.dp)
			.selectableGroup(),
		horizontalArrangement = Arrangement.spacedBy(4.dp)
	) {
		listOf(
			Triple(ThemeMode.SYSTEM, "System", Icons.Rounded.BrightnessAuto),
			Triple(ThemeMode.LIGHT, "Light", Icons.Rounded.LightMode),
			Triple(ThemeMode.DARK, "Dark", Icons.Rounded.DarkMode)
		).forEach { (mode, label, icon) ->
			val selected = current == mode
			val fill by animateColorAsState(
				if (selected) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f) else Color.Transparent,
				label = "themeChoice"
			)
			Column(
				Modifier
					.weight(1f)
					.clip(RoundedCornerShape(12.dp))
					.background(fill)
					.selectable(selected = selected, role = Role.RadioButton) { scope.launch { repo.setTheme(mode) } }
					.padding(vertical = 10.dp),
				horizontalAlignment = Alignment.CenterHorizontally
			) {
				Icon(
					icon,
					contentDescription = null,
					tint = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
					modifier = Modifier.size(22.dp)
				)
				Spacer(Modifier.height(4.dp))
				Text(
					label,
					style = MaterialTheme.typography.labelLarge,
					fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
					color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
				)
			}
		}
	}
}
