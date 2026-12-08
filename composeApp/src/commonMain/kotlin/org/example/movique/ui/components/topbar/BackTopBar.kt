@file:OptIn(ExperimentalMaterial3Api::class)

package org.example.movique.ui.components.topbar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.example.movique.theme.TopBarHeight
import org.example.movique.theme.TopBarShape
import org.example.movique.theme.barColor
import org.example.movique.theme.topBarTitle

/** Top bar of a screen opened from the drawer (Settings, About, Random Pick): Back, a title, optional actions. */
@Composable
fun BackTopBar(
	title: String,
	onBack: () -> Unit,
	modifier: Modifier = Modifier,
	actions: @Composable RowScope.() -> Unit = {}
) {
	TopAppBar(
		expandedHeight = TopBarHeight,
		actions = actions,
		modifier = modifier
			.clip(TopBarShape)
			.background(
				Brush.verticalGradient(
					colors = listOf(MaterialTheme.barColor, MaterialTheme.barColor.copy(0.9f))
				)
			),
		title = {
			Text(
				text = title,
				style = MaterialTheme.typography.topBarTitle,
				color = MaterialTheme.colorScheme.onSurface
			)
		},
		navigationIcon = {
			Box(modifier = Modifier.fillMaxHeight(), contentAlignment = Alignment.Center) {
				IconButton(onClick = onBack) {
					Icon(
						imageVector = Icons.Rounded.ChevronLeft,
						contentDescription = "Back",
						tint = MaterialTheme.colorScheme.onSurface,
						modifier = Modifier.size(30.dp)
					)
				}
			}
		},
		colors = TopAppBarDefaults.topAppBarColors(
			containerColor = Color.Transparent,
			titleContentColor = MaterialTheme.colorScheme.onSurface,
			actionIconContentColor = MaterialTheme.colorScheme.onSurface
		)
	)
}
