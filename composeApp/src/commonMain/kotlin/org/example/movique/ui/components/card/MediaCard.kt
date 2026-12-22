package org.example.movique.ui.components.card

import org.example.movique.theme.mediaCardTitle
import org.example.movique.ui.components.badge.savedStatusOf

import org.example.movique.ui.components.badge.LibraryStatusBadges

import org.example.movique.util.tools.rememberFullyVisibleRequest

import androidx.compose.runtime.setValue

import androidx.compose.runtime.getValue

import androidx.compose.runtime.remember

import androidx.compose.runtime.mutableStateOf

import androidx.compose.ui.layout.boundsInWindow

import androidx.compose.ui.layout.onGloballyPositioned

import androidx.compose.ui.geometry.Rect

import org.example.movique.ui.components.quickactions.QuickActionTarget

import org.example.movique.ui.components.quickactions.LocalQuickActions

import org.example.movique.data.local.MediaSummary

import org.example.movique.ui.components.hero.heroPoster

import org.example.movique.ui.components.cardshimmer.shimmer
import org.example.movique.theme.lightCardShadow

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.ArrowCircleRight
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Badge
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.size.Precision
import kotlinx.coroutines.NonCancellable.isActive
import org.example.movique.theme.extraColors
import org.example.movique.ui.components.badge.MediaTypeBadge
import org.example.movique.util.tools.Constants.NA
import kotlin.math.round

@Composable
fun MediaCard(
	cardId: Int,
	modifier: Modifier = Modifier,
	quickActionMedia: MediaSummary? = null,
	fixedWidth: Boolean = false,
	mediaTypeEnabled: Boolean = false,
	titleEnabled: Boolean = true,
	mediaType: String?,
	posterPath: String?,
	title: String?,
	voteAverage: Double?,
	releaseDate: String?,
	isActive: Boolean = false,
	heroKey: String? = null,
	onCardClick: (Int?) -> Unit = {},
	onAddActionClick: () -> Unit = {},
	onDetailActionClick: () -> Unit = {},
	/** Long-press; null = none (debug builds use it for "Why this?" on personal rows). */
	onLongPress: (() -> Unit)? = null,
	/**
	 * Tapping the card opens the quick-actions popup (with View in it) when it can; false for the copy
	 * of the card drawn inside that popup.
	 */
	tapOpensQuickActions: Boolean = true
) {
	// Where this card is on screen, so the quick-actions popup can lift it in place.
	var boundsInWindow by remember { mutableStateOf(Rect.Zero) }
	// A tapped card that is cut off scrolls its list until it is fully visible.
	val fullyVisible = rememberFullyVisibleRequest()
	val quickActions = LocalQuickActions.current
	// Shows the popup around the card where it is now (read when called, after any scroll into view).
	val showQuickActions: (MediaSummary) -> Unit = { media ->
		quickActions?.show(
			QuickActionTarget(media, boundsInWindow, onView = onDetailActionClick) {
				MediaCard(
					cardId = cardId, fixedWidth = fixedWidth, mediaTypeEnabled = mediaTypeEnabled,
					titleEnabled = titleEnabled, mediaType = mediaType, posterPath = posterPath,
					title = title, voteAverage = voteAverage, releaseDate = releaseDate,
					quickActionMedia = media, // its badges update live while the popup is open
					tapOpensQuickActions = false,
					// Tapping the lifted card opens its details too.
					onCardClick = { quickActions.dismissForNavigation(); onDetailActionClick() },
					modifier = Modifier.fillMaxSize()
				)
			}
		)
	}
	val popupOnTap = tapOpensQuickActions && quickActions != null && quickActionMedia != null
	val onTap: () -> Unit = {
		val media = quickActionMedia
		if (popupOnTap && media != null) {
			// Scroll a cut-off card fully into view first, so the popup opens around where it ends up.
			fullyVisible.revealThen { showQuickActions(media) }
		} else {
			fullyVisible.reveal()
			onCardClick(cardId)
		}
	}
	// The older +/View overlay (only where the popup isn't available).
	val openQuickActions: () -> Unit = {
		val media = quickActionMedia
		if (quickActions != null && media != null) {
			onCardClick(cardId) // closes the overlay
			showQuickActions(media)
		} else onAddActionClick()
	}
	Box(
		modifier = modifier.then(fullyVisible.modifier).onGloballyPositioned { boundsInWindow = it.boundsInWindow() }.then(if (fixedWidth)
			Modifier
				.width(120.dp)
				.lightCardShadow(RoundedCornerShape(12.dp))
				.clip(RoundedCornerShape(12.dp))
				.border(
					border = BorderStroke(
						0.5.dp,
						MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
					),
					shape = RoundedCornerShape(12.dp)
				)
		else
			Modifier
				.lightCardShadow(RoundedCornerShape(12.dp))
				.clip(RoundedCornerShape(12.dp))
				.border(
					border = BorderStroke(
						0.5.dp,
						MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
					),
					shape = RoundedCornerShape(12.dp)
				))
	) {
		OutlinedCard(
			modifier = if (fixedWidth)
				Modifier
					.width(120.dp)
					.combinedClickable(
						indication = null,
						interactionSource = null,
						onLongClick = onLongPress,
						onClick = onTap
					)
			else
				Modifier
					.combinedClickable(
						indication = null,
						interactionSource = null,
						onLongClick = onLongPress,
						onClick = onTap
					),
			colors = CardDefaults.cardColors(
				containerColor = MaterialTheme.colorScheme.surfaceContainer,
				contentColor = MaterialTheme.colorScheme.onSurface
			),
			border = BorderStroke(
				0.5.dp,
				MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
			)
		) {
			Column {
				// Shimmer until the poster arrives (or fails), then the plain tone behind it.
				var posterPending by remember(posterPath) { mutableStateOf(posterPath != null) }
				Box(
					modifier = Modifier
						.heroPoster(heroKey)
						.fillMaxWidth()
						.aspectRatio(2f / 3f)
						.then(if (posterPending) Modifier.shimmer() else Modifier.background(MaterialTheme.colorScheme.surfaceVariant)),
					contentAlignment = Alignment.Center
				) {
					AsyncImage(
						model = ImageRequest.Builder(LocalPlatformContext.current)
							.data("https://image.tmdb.org/t/p/w500${posterPath}")
							.crossfade(true)
							.precision(Precision.INEXACT)
							.build(),
						contentDescription = title,
						modifier = Modifier
							.fillMaxSize(),
						contentScale = ContentScale.Crop,
						onSuccess = { posterPending = false },
						onError = { posterPending = false },
					)
					if (mediaTypeEnabled) {
						MediaTypeBadge(
							modifier = Modifier.align(Alignment.TopStart).padding(6.dp),
							mediaType = mediaType
						)
					}
					// Favorite / Watchlist / Watched, when saved.
					LibraryStatusBadges(
						saved = savedStatusOf(quickActionMedia),
						modifier = Modifier.align(Alignment.BottomStart).padding(6.dp)
					)
				}

				Column(
					modifier = Modifier
						.fillMaxWidth()
						.padding(horizontal = 8.dp, vertical = 8.dp),
					verticalArrangement = Arrangement.spacedBy(10.dp)
				) {
					if (titleEnabled) {
						Text(
							text = title ?: "No Title",
							style = MaterialTheme.typography.mediaCardTitle,
							color = MaterialTheme.colorScheme.onSurface,
							minLines = 2,
							maxLines = 2,
							overflow = TextOverflow.Ellipsis
						)
					}
					Row(
						modifier = Modifier
							.fillMaxWidth(),
						verticalAlignment = Alignment.CenterVertically
					) {
						Icon(
							imageVector = Icons.Default.Star,
							contentDescription = "Rating",
							modifier = Modifier.size(16.dp),
							tint = MaterialTheme.extraColors.ratingGold
						)
						Spacer(modifier = Modifier.width(4.dp))
						Text(
							modifier = Modifier.weight(1f),
							text = if (voteAverage != null) "${round(voteAverage * 10) / 10}" else NA,
							style = MaterialTheme.typography.labelMedium
						)
						Text(
							text = releaseDate?.take(4) ?: NA,
							style = MaterialTheme.typography.labelMedium,
							color = MaterialTheme.colorScheme.onSurfaceVariant
						)
					}
				}
			}
		}

		// Card action overlay
		Box(
			modifier = Modifier
				.matchParentSize()
				.background(
					color = Color.Black.copy(if (isActive && !popupOnTap) 0.3f else 0f),
					shape = RoundedCornerShape(12.dp)
				)
				.clip(RoundedCornerShape(12.dp))
				.combinedClickable(
					indication = null,
					interactionSource = null,
					onLongClick = onLongPress,
					onClick = onTap
				)
				.animateContentSize()
		)
		AnimatedVisibility(
			visible = isActive && !popupOnTap,
			enter = expandVertically(),
			exit = shrinkVertically()
		) {
			Box(
				modifier = Modifier
					.align(Alignment.TopCenter)
					.fillMaxWidth()
					.padding(8.dp)
					.background(
						color = MaterialTheme.colorScheme.surfaceContainer.copy(0.90f),
						shape = RoundedCornerShape(12.dp)
					)
					.clip(RoundedCornerShape(12.dp)),
				contentAlignment = Alignment.Center
			) {
				Row {
					Box(
						modifier = Modifier
							.weight(1f)
							.clickable(
								onClick = openQuickActions
							),
					) {
						CardActionButton(
							icon = Icons.Rounded.Add,
							label = "Add",
							description = "Quick actions",
							color = MaterialTheme.colorScheme.tertiary, // the accent: quick actions are the "special" button
							modifier = Modifier.padding(vertical = 8.dp).align(Alignment.Center)
						)
					}
					// View: the main action, in the strongest text colour and semibold (Add uses the teal accent).
					Box(
						modifier = Modifier
							.weight(1f)
							.clickable(
								onClick = { onDetailActionClick() }
							),
					) {
						CardActionButton(
							icon = Icons.Rounded.ChevronRight,
							label = "View",
							description = "View details",
							color = MaterialTheme.colorScheme.onSurface,
							emphasized = true,
							modifier = Modifier.padding(vertical = 8.dp).align(Alignment.Center)
						)
					}
				}
			}
		}
	}
}