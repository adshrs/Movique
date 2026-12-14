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
import androidx.compose.material3.TopAppBarScrollBehavior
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

/**
 * Top bar of a screen opened from the drawer (Settings, About, Random Pick): Back, a title,
 * optional actions. [titleContent], when given, takes the title's place (e.g. a search field).
 */
@Composable
fun BackTopBar(
	title: String,
	onBack: () -> Unit,
	modifier: Modifier = Modifier,
	titleContent: (@Composable () -> Unit)? = null,
	actions: @Composable RowScope.() -> Unit = {}
) = BackTopBarImpl(title, onBack, modifier, titleContent, scrollBehavior = null, background = true, actions = actions)

/**
 * [BackTopBar] as the title row of a header with pinned tabs under it (as on My Library): it
 * collapses with [scrollBehavior] and draws no background, since the header draws one for both.
 */
@ExperimentalMaterial3Api
@Composable
fun TabbedBackTopBar(
	title: String,
	onBack: () -> Unit,
	scrollBehavior: TopAppBarScrollBehavior?,
	modifier: Modifier = Modifier,
	titleContent: (@Composable () -> Unit)? = null,
	actions: @Composable RowScope.() -> Unit = {}
) = BackTopBarImpl(title, onBack, modifier, titleContent, scrollBehavior, background = false, actions = actions)

@Composable
private fun BackTopBarImpl(
	title: String,
	onBack: () -> Unit,
	modifier: Modifier,
	titleContent: (@Composable () -> Unit)?,
	scrollBehavior: TopAppBarScrollBehavior?,
	background: Boolean,
	actions: @Composable RowScope.() -> Unit
) {
	TopAppBar(
		expandedHeight = TopBarHeight,
		actions = actions,
		scrollBehavior = scrollBehavior,
		modifier = if (!background) modifier else modifier
			.clip(TopBarShape)
			.background(
				Brush.verticalGradient(
					colors = listOf(MaterialTheme.barColor, MaterialTheme.barColor.copy(0.9f))
				)
			)
			.topBarRim(),
		title = {
			if (titleContent != null) titleContent() else Text(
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
			scrolledContainerColor = Color.Transparent,
			titleContentColor = MaterialTheme.colorScheme.onSurface,
			actionIconContentColor = MaterialTheme.colorScheme.onSurface
		)
	)
}
