package org.example.movique.ui.components.button

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable

/**
 * A top bar's filter button: a badge with the number of filters set, or a plain dot when only
 * something without a count is changed (the Library's sort).
 */
@Composable
fun FilterButton(count: Int, onClick: () -> Unit, dot: Boolean = false, contentDescription: String = "Filter") {
	IconButton(onClick = onClick) {
		BadgedBox(badge = {
			if (count > 0) Badge(containerColor = MaterialTheme.colorScheme.primary) { Text("$count") }
			else if (dot) Badge(containerColor = MaterialTheme.colorScheme.primary)
		}) {
			Icon(Icons.Rounded.Tune, contentDescription = contentDescription, tint = MaterialTheme.colorScheme.onSurface)
		}
	}
}
