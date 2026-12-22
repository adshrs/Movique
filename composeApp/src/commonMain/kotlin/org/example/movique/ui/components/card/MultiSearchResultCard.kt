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

import org.example.movique.theme.lightCardShadow

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandIn
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.ArrowCircleRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowCircleRight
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
import org.example.movique.data.models.search.MultiSearchResponseModel
import org.example.movique.theme.extraColors
import org.example.movique.ui.components.badge.MediaTypeBadge
import org.example.movique.util.tools.Constants.NA
import kotlin.math.round

@Composable
fun MultiSearchResultCard(
	cardId: Int,
	modifier: Modifier = Modifier,
	quickActionMedia: MediaSummary? = null,
	result: MultiSearchResponseModel.MultiResult,
	heroKey: String? = null,
	isActive: Boolean = false,
	onCardClick: (Int?) -> Unit = {},
	onAddActionClick: () -> Unit = {},
	onDetailActionClick: () -> Unit = {}
) {
	// Where this card is on screen, so the quick-actions popup can lift it in place.
	var boundsInWindow by remember { mutableStateOf(Rect.Zero) }
	// A tapped card that is cut off scrolls the list until it is fully visible.
	val fullyVisible = rememberFullyVisibleRequest()
	val quickActions = LocalQuickActions.current
	val openQuickActions: () -> Unit = {
		val media = quickActionMedia
		if (quickActions != null && media != null) {
			onCardClick(cardId) // closes the card's own +/chevron overlay
			quickActions.show(
				QuickActionTarget(media, boundsInWindow) {
					MultiSearchResultCard(cardId = cardId, result = result, quickActionMedia = media, modifier = Modifier.fillMaxSize())
				}
			)
		} else onAddActionClick()
	}
	Row(
		modifier = modifier
			.then(fullyVisible.modifier)
			// Measured outside the padding: the popup redraws the card at exactly this size,
			// padding included, so it looks identical.
			.onGloballyPositioned { boundsInWindow = it.boundsInWindow() }
			.fillMaxWidth()
			.height(IntrinsicSize.Min)
			.padding(vertical = 4.dp)
	) {
		OutlinedCard(
			modifier = Modifier
				.weight(1f)
				.lightCardShadow(CardDefaults.outlinedShape)
				.clickable(
					indication = null,
					interactionSource = null,
					onClick = { fullyVisible.reveal(); onCardClick(cardId) }
				),
			colors = CardDefaults.cardColors(
				containerColor = MaterialTheme.colorScheme.surfaceContainer,
				contentColor = MaterialTheme.colorScheme.onSurface
			),
			border = BorderStroke(
				0.5.dp,
				MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
			),
			shape = RoundedCornerShape(16.dp)
		) {
			Row(
				modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)
			) {
				// Poster on the left
				Box(
					modifier = Modifier
						.padding(6.dp)
						.heroPoster(heroKey)
						.width(64.dp)
						.aspectRatio(2f / 3f)
						.background(
							MaterialTheme.colorScheme.surfaceVariant,
							shape = RoundedCornerShape(12.dp)
						)
						.clip(shape = RoundedCornerShape(12.dp)),
					contentAlignment = Alignment.Center
				) {
					AsyncImage(
						model = ImageRequest.Builder(LocalPlatformContext.current)
							.data("https://image.tmdb.org/t/p/w500${result.posterPath}")
							.crossfade(true)
							.precision(Precision.INEXACT)
							.build(),
						contentDescription = result.title ?: result.name,
						modifier = Modifier.fillMaxSize(),
						contentScale = ContentScale.Crop
					)
					LibraryStatusBadges(
						saved = savedStatusOf(quickActionMedia),
						modifier = Modifier.align(Alignment.BottomStart).padding(4.dp),
						compact = true
					)
				}
				// Information on the right
				Column(
					modifier = Modifier
						.fillMaxHeight()
						.padding(vertical = 10.dp)
						.padding(start = 8.dp, end = 10.dp)
				) {
					Text(
						text = (if (result.mediaType == "movie") result.title else result.name)
							?: "No Title",
						style = MaterialTheme.typography.mediaCardTitle,
						color = MaterialTheme.colorScheme.onSurface,
						minLines = 1,
						maxLines = 2,
						overflow = TextOverflow.Ellipsis
					)
					Spacer(modifier = Modifier.height(4.dp))
					Row(
						modifier = Modifier.fillMaxWidth(),
						verticalAlignment = Alignment.CenterVertically
					) {
						Text(
							modifier = Modifier,
							text = (if (result.mediaType == "movie") result.releaseDate else result.firstAirDate)?.take(
								4
							) ?: NA,
							style = MaterialTheme.typography.labelMedium,
							color = MaterialTheme.colorScheme.onSurfaceVariant
						)
					}
					Spacer(modifier = Modifier.weight(1f))
					Row(
						modifier = Modifier.fillMaxWidth(),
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
							text = if (result.voteAverage != null) "${round(result.voteAverage * 10) / 10}" else NA,
							style = MaterialTheme.typography.labelMedium
						)
						Spacer(modifier = Modifier.weight(1f))
						MediaTypeBadge(
							modifier = Modifier,
							mediaType = result.mediaType
						)
					}
				}
			}
		}
		AnimatedVisibility(
			visible = isActive,
			enter = expandHorizontally(),
			exit = shrinkHorizontally()
		) {
			Row(verticalAlignment = Alignment.CenterVertically) {
				Spacer(modifier = Modifier.width(8.dp))
				OutlinedCard(
					modifier = Modifier.fillMaxHeight().wrapContentWidth(),
					colors = CardDefaults.cardColors(
						containerColor = MaterialTheme.colorScheme.surfaceContainer,
						contentColor = MaterialTheme.colorScheme.onSurface
					),
					border = BorderStroke(
						0.5.dp,
						MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
					),
					shape = RoundedCornerShape(16.dp)
				) {
					// As wide as its widest button, so the View fill can span the full width.
					Column(Modifier.width(IntrinsicSize.Max)) {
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
								modifier = Modifier.padding(horizontal = 14.dp).align(Alignment.Center)
							)
						}
						// View: the main action, in the strongest text colour and semibold (Add uses the teal accent).
						Box(
							modifier = Modifier
								.weight(1f)
								.fillMaxWidth() // spans the column, whose width the widest button sets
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
								modifier = Modifier.padding(horizontal = 14.dp).align(Alignment.Center)
							)
						}
					}
				}
			}
		}
	}
}