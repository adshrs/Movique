package org.example.movique.ui.components.library

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MoreTime
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WatchLater
import androidx.compose.material3.BottomAppBarDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.example.movique.data.local.SavedMedia
import org.example.movique.theme.extraColors
import org.example.movique.viewmodel.formatRating

/**
 * The floating bar on the details screen: Favorite, Watched, Rate, Watchlist.
 * Outlined icon = not saved, filled icon = saved. State comes from Room via [saved].
 */
@Composable
fun LibraryActionBar(
	saved: SavedMedia?,
	onToggleFavorite: () -> Unit,
	onToggleWatched: () -> Unit,
	onRateClick: () -> Unit,
	onToggleWatchlist: () -> Unit,
	modifier: Modifier = Modifier
) {
	val isFavorite = saved?.isFavorite == true
	val isWatched = saved?.isWatched == true
	val isWatchlist = saved?.isWatchlist == true
	val rating = saved?.userRating

	Card(
		modifier = modifier.padding(vertical = 4.dp),
		border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)),
		shape = MaterialTheme.shapes.extraLarge,
		colors = CardDefaults.cardColors(
			containerColor = BottomAppBarDefaults.containerColor.copy(0.9f)
		)
	) {
		Row(
			// Less padding on top than bottom on purpose: the icons' built-in transparent margin adds
			// space above, so this makes the visible gap above the icons equal the gap below the labels.
			modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 10.dp),
			verticalAlignment = Alignment.CenterVertically,
			horizontalArrangement = Arrangement.spacedBy(12.dp)
		) {
			// Icon sizes differ on purpose: they balance the glyphs' different visual weights.
			LibraryAction(
				active = isFavorite,
				activeIcon = Icons.Rounded.Favorite,
				inactiveIcon = Icons.Rounded.FavoriteBorder,
				iconSize = 28.dp,
				activeColor = MaterialTheme.extraColors.heartRed,
				label = "Favorite",
				description = if (isFavorite) "Remove from favorites" else "Add to favorites",
				onClick = onToggleFavorite
			)
			LibraryAction(
				active = isWatched,
				activeIcon = Icons.Rounded.Visibility,
				inactiveIcon = Icons.Outlined.Visibility,
				iconSize = 30.dp,
				label = "Watched",
				description = if (isWatched) "Mark as not watched" else "Mark as watched",
				onClick = onToggleWatched
			)
			LibraryAction(
				active = rating != null,
				activeIcon = Icons.Rounded.Star,
				inactiveIcon = Icons.Rounded.StarOutline,
				iconSize = 32.dp,
				activeColor = MaterialTheme.extraColors.ratingGold, // matches the ★ ratings on cards
				label = rating?.let { "${formatRating(it)} / 5" } ?: "Rate",
				description = rating?.let { "Your rating: ${formatRating(it)} of 5. Change rating" } ?: "Rate",
				toggles = false,
				onClick = onRateClick
			)
			LibraryAction(
				active = isWatchlist,
				activeIcon = Icons.Rounded.WatchLater,
				inactiveIcon = Icons.Rounded.MoreTime,
				iconSize = 28.dp,
				label = "Watchlist",
				description = if (isWatchlist) "Remove from watchlist" else "Add to watchlist",
				onClick = onToggleWatchlist
			)
		}
	}
}

@Composable
private fun LibraryAction(
	active: Boolean,
	activeIcon: ImageVector,
	inactiveIcon: ImageVector,
	iconSize: Dp,
	label: String,
	description: String,
	onClick: () -> Unit,
	toggles: Boolean = true,
	activeColor: Color = MaterialTheme.colorScheme.primary
) {
	val haptics = LocalHapticFeedback.current
	Column(
		modifier = Modifier
			.width(64.dp)
			.clickable(
				interactionSource = remember { MutableInteractionSource() },
				indication = null,
				role = if (toggles) Role.Switch else Role.Button,
				onClickLabel = description,
				onClick = {
					if (toggles) {
						haptics.performHapticFeedback(
							if (active) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn
						)
					}
					onClick()
				}
			),
		horizontalAlignment = Alignment.CenterHorizontally
	) {
		Box(modifier = Modifier.size(34.dp), contentAlignment = Alignment.Center) {
			// Pops in when switched on, fades back to the outline when switched off.
			AnimatedContent(
				targetState = active,
				transitionSpec = {
					if (targetState) {
						(scaleIn(spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium), initialScale = 0.6f) + fadeIn())
							.togetherWith(fadeOut())
					} else {
						fadeIn().togetherWith(fadeOut())
					}
				},
				label = label
			) { isActive ->
				Icon(
					imageVector = if (isActive) activeIcon else inactiveIcon,
					contentDescription = description,
					modifier = Modifier.size(iconSize),
					tint = if (isActive) activeColor else MaterialTheme.colorScheme.primary
				)
			}
		}
		Spacer(Modifier.height(2.dp))
		Text(
			text = label,
			style = MaterialTheme.typography.labelSmall,
			fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
			color = if (active) activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
			maxLines = 1
		)
	}
}
