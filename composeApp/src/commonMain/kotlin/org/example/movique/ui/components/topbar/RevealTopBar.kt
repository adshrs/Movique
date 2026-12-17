@file:OptIn(ExperimentalMaterial3Api::class)

package org.example.movique.ui.components.topbar

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import org.example.movique.ui.components.text.MarqueeText
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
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
import androidx.compose.ui.unit.sp
import org.example.movique.theme.TopBarHeight
import org.example.movique.theme.TopBarShape
import org.example.movique.theme.barColor
import org.example.movique.theme.titleRegular

/*
 * The top bars of a page with a backdrop hero (a title's details, a franchise): while the hero
 * shows, just a floating Back button over the image ([FloatingBackBar]); once the page's title
 * scrolls up under the bar, the full bar with the title slides in over it ([RevealTitleBar]).
 */

/** Back (and [actions]) on translucent discs, over the backdrop. No bar behind them. No Back when [onBack] is null (a tab). */
@Composable
fun FloatingBackBar(onBack: (() -> Unit)?, actions: @Composable () -> Unit = {}) {
	TopAppBar(
		expandedHeight = TopBarHeight,
		modifier = Modifier.background(Color.Transparent),
		title = { },
		navigationIcon = {
			if (onBack != null) Box(modifier = Modifier.fillMaxHeight(), contentAlignment = Alignment.Center) {
				IconButton(
					onClick = onBack,
					colors = IconButtonDefaults.iconButtonColors(
						containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(0.4f),
					)
				) {
					Icon(
						imageVector = Icons.Rounded.ChevronLeft,
						contentDescription = "Back",
						tint = MaterialTheme.colorScheme.onSurface,
						modifier = Modifier.size(30.dp)
					)
				}
			}
		},
		actions = {
			Box(modifier = Modifier.fillMaxHeight(), contentAlignment = Alignment.Center) { actions() }
		},
		colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
	)
}

/**
 * The full bar with Back, the page's [title] (scrolling if long) and [actions]; slides in when
 * [visible]. No Back when [onBack] is null (a tab).
 */
@Composable
fun RevealTitleBar(
	visible: Boolean,
	title: String,
	onBack: (() -> Unit)?,
	actions: @Composable RowScope.() -> Unit = {}
) {
	AnimatedVisibility(
		visible = visible,
		enter = fadeIn(animationSpec = tween(durationMillis = 400, easing = LinearOutSlowInEasing)) +
			slideInVertically(
				initialOffsetY = { -80 }, // start slightly above the screen
				animationSpec = tween(durationMillis = 500, easing = LinearOutSlowInEasing)
			),
		exit = fadeOut(animationSpec = tween(durationMillis = 300, easing = FastOutLinearInEasing)) +
			slideOutVertically(
				targetOffsetY = { -80 }, // slide smoothly upward when disappearing
				animationSpec = tween(durationMillis = 400, easing = FastOutLinearInEasing)
			)
	) {
		TopAppBar(
			expandedHeight = TopBarHeight,
			modifier = Modifier
				.clip(TopBarShape)
				.background(Brush.verticalGradient(listOf(MaterialTheme.barColor, MaterialTheme.barColor.copy(0.9f))))
				.topBarRim(),
			title = {
				Box(contentAlignment = Alignment.Center) {
					MarqueeText(
						modifier = Modifier.fillMaxWidth(),
						text = title,
						style = MaterialTheme.typography.titleRegular.copy(fontSize = 17.sp, lineHeight = 22.sp),
						color = MaterialTheme.colorScheme.onSurface
					)
				}
			},
			navigationIcon = {
				if (onBack != null) Box(modifier = Modifier.fillMaxHeight(), contentAlignment = Alignment.Center) {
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
			actions = actions,
			colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
		)
	}
}
