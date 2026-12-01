package org.example.movique.ui.components.library

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import kotlinx.coroutines.launch
import org.example.movique.data.local.MediaSummary
import org.example.movique.data.local.MediaType
import org.example.movique.data.local.SavedMedia
import org.example.movique.theme.extraColors
import org.example.movique.ui.components.sheet.FilmStripDragHandle
import org.example.movique.util.tools.rememberStepHaptics
import org.example.movique.viewmodel.formatRating
import kotlin.math.ceil
import kotlin.math.round

private const val STAR_COUNT = 5
private val StarSize = 48.dp           // also the touch target: meets the 48dp minimum
private val StarGap = 4.dp

/** One word per half step, shown under the score. */
private fun ratingWord(rating: Float): String = when (rating) {
	0.5f -> "Unwatchable"
	1f -> "Awful"
	1.5f -> "Bad"
	2f -> "Poor"
	2.5f -> "Mixed"
	3f -> "Decent"
	3.5f -> "Good"
	4f -> "Great"
	4.5f -> "Excellent"
	5f -> "Masterpiece"
	else -> ""
}

/**
 * Bottom sheet for rating a title 0.5–5 in half steps. Tap the left or right half of a star,
 * or slide a finger across the stars. [onSave] gets the new rating, or null for "Remove".
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RatingSheet(
	media: MediaSummary,
	saved: SavedMedia?,
	onSave: (Float?) -> Unit,
	onDismiss: () -> Unit
) {
	val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
	val haptics = rememberStepHaptics()
	val scope = rememberCoroutineScope()
	val currentRating = saved?.userRating
	var rating by remember { mutableFloatStateOf(currentRating ?: 0f) }

	// Animate the sheet away first, then report the result.
	fun close(result: (() -> Unit)?) {
		scope.launch { sheetState.hide() }.invokeOnCompletion {
			if (result != null) result() else onDismiss()
		}
	}

	ModalBottomSheet(
		onDismissRequest = onDismiss,
		sheetState = sheetState,
		containerColor = MaterialTheme.colorScheme.surfaceContainer,
		shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
		dragHandle = { FilmStripDragHandle(sheetState) }
	) {
		Column(
			modifier = Modifier
				.fillMaxWidth()
				.padding(horizontal = 24.dp)
				.padding(bottom = 16.dp),
			horizontalAlignment = Alignment.CenterHorizontally
		) {
			MediaHeader(media)

			Spacer(Modifier.height(28.dp))
			ScoreReadout(rating)
			Spacer(Modifier.height(20.dp))

			StarPicker(rating = rating, onRatingChange = { rating = it })

			// The hint can only appear for an unrated, unwatched title; reserve its line only then,
			// so the layout doesn't jump when it appears and doesn't leave a gap when it can't.
			if (currentRating == null && saved?.isWatched != true) {
				Spacer(Modifier.height(16.dp))
				RulesHint(saved = saved, rating = rating, currentRating = currentRating)
				Spacer(Modifier.height(20.dp))
			} else {
				Spacer(Modifier.height(28.dp))
			}

			Row(
				modifier = Modifier.fillMaxWidth(),
				horizontalArrangement = Arrangement.spacedBy(12.dp)
			) {
				if (currentRating != null) {
					OutlinedButton(
						onClick = { close { onSave(null) } },
						modifier = Modifier.weight(1f).height(48.dp),
						border = BorderStroke(0.5.dp, DividerDefaults.color),
						colors = ButtonDefaults.outlinedButtonColors(
							contentColor = MaterialTheme.colorScheme.onSurfaceVariant
						)
					) { Text("Remove", style = MaterialTheme.typography.labelLarge) }
				}
				Button(
					onClick = { haptics.confirm(); close { onSave(rating) } },
					enabled = rating > 0f && rating != currentRating,
					modifier = Modifier.weight(if (currentRating != null) 2f else 1f).height(48.dp),
					contentPadding = PaddingValues(horizontal = 16.dp),
					colors = ButtonDefaults.buttonColors(
						containerColor = MaterialTheme.colorScheme.primaryContainer,
						contentColor = MaterialTheme.colorScheme.onPrimaryContainer
					)
				) {
					Text(
						text = if (currentRating == null) "Save rating" else "Update rating",
						style = MaterialTheme.typography.labelLarge,
						fontWeight = FontWeight.SemiBold
					)
				}
			}
		}
	}
}

/** Poster thumbnail + title + "Movie · 2008": confirms what is being rated. */
@Composable
private fun MediaHeader(media: MediaSummary) {
	val posterShape = RoundedCornerShape(8.dp)
	Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
		Box(
			modifier = Modifier
				.size(width = 48.dp, height = 72.dp)
				.clip(posterShape)
				.background(MaterialTheme.colorScheme.surfaceContainerHigh)
				.border(BorderStroke(0.5.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)), posterShape)
		) {
			if (media.posterPath != null) {
				// Same URL as the details poster, so Coil serves it from cache instantly.
				AsyncImage(
					model = ImageRequest.Builder(LocalPlatformContext.current)
						.data("https://image.tmdb.org/t/p/w500${media.posterPath}")
						.crossfade(true)
						.build(),
					contentDescription = null,
					contentScale = ContentScale.Crop,
					modifier = Modifier.matchParentSize()
				)
			}
		}
		Spacer(Modifier.width(14.dp))
		Column(modifier = Modifier.weight(1f)) {
			Text(
				text = "Rate",
				style = MaterialTheme.typography.labelMedium,
				color = MaterialTheme.colorScheme.onSurfaceVariant
			)
			Text(
				text = media.title,
				style = MaterialTheme.typography.titleMedium,
				fontWeight = FontWeight.Bold,
				color = MaterialTheme.colorScheme.onSurface,
				maxLines = 2,
				overflow = TextOverflow.Ellipsis
			)
			val type = if (media.mediaType == MediaType.TV) "TV Series" else "Movie"
			val year = media.releaseDate?.take(4)
			Text(
				text = listOfNotNull(type, year).joinToString(" · "),
				style = MaterialTheme.typography.labelMedium,
				color = MaterialTheme.colorScheme.onSurfaceVariant
			)
		}
	}
}

/**
 * Big gold score that slides up/down as it changes, with a word under it.
 * Before the first tap it shows a prompt in the same space, so nothing jumps when the score appears.
 */
@Composable
private fun ScoreReadout(rating: Float) {
	val wordStyle = MaterialTheme.typography.titleSmall
	Column(horizontalAlignment = Alignment.CenterHorizontally) {
		Box(modifier = Modifier.height(56.dp), contentAlignment = Alignment.BottomCenter) {
			if (rating == 0f) {
				Text(
					text = "Tap or slide across the stars",
					style = MaterialTheme.typography.titleMedium,
					color = MaterialTheme.colorScheme.onSurfaceVariant,
					modifier = Modifier.padding(bottom = 8.dp)
				)
			} else {
				Row(verticalAlignment = Alignment.Bottom) {
					AnimatedContent(
						targetState = rating,
						transitionSpec = {
							val up = targetState > initialState
							(slideInVertically(tween(180)) { if (up) it / 2 else -it / 2 } + fadeIn(tween(180)))
								.togetherWith(slideOutVertically(tween(140)) { if (up) -it / 2 else it / 2 } + fadeOut(tween(140)))
						},
						label = "score"
					) { value ->
						Text(
							text = formatRating(value),
							style = MaterialTheme.typography.titleLarge.copy(fontSize = 48.sp, lineHeight = 52.sp),
							fontWeight = FontWeight.Bold,
							color = MaterialTheme.extraColors.ratingGold
						)
					}
					Text(
						text = " / 5",
						style = MaterialTheme.typography.titleMedium,
						color = MaterialTheme.colorScheme.onSurfaceVariant,
						modifier = Modifier.padding(bottom = 8.dp)
					)
				}
			}
		}
		Text(
			text = if (rating == 0f) " " else ratingWord(rating),
			style = wordStyle,
			fontWeight = FontWeight.SemiBold,
			color = MaterialTheme.colorScheme.onSurface
		)
	}
}

/** Explains the library rules before they happen (rating marks watched, leaves the watchlist). */
@Composable
private fun RulesHint(saved: SavedMedia?, rating: Float, currentRating: Float?) {
	val marksWatched = rating > 0f && currentRating == null && saved?.isWatched != true
	val leavesWatchlist = marksWatched && saved?.isWatchlist == true
	Box(modifier = Modifier.fillMaxWidth().heightIn(min = 20.dp), contentAlignment = Alignment.Center) {
		if (marksWatched) {
			Row(verticalAlignment = Alignment.CenterVertically) {
				Icon(
					imageVector = Icons.Outlined.Visibility,
					contentDescription = null,
					modifier = Modifier.size(16.dp),
					tint = MaterialTheme.colorScheme.onSurfaceVariant
				)
				Spacer(Modifier.width(6.dp))
				Text(
					text = if (leavesWatchlist) "Saving marks it as watched and removes it from your Watchlist"
					else "Saving marks it as watched",
					style = MaterialTheme.typography.bodySmall,
					color = MaterialTheme.colorScheme.onSurfaceVariant,
					textAlign = TextAlign.Center
				)
			}
		}
	}
}

@Composable
private fun StarPicker(rating: Float, onRatingChange: (Float) -> Unit) {
	val haptics = rememberStepHaptics()
	val gold = MaterialTheme.extraColors.ratingGold
	val empty = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
	// The gesture handlers below are created once, so they read these instead of stale captures.
	val currentRating by rememberUpdatedState(rating)
	val currentOnChange by rememberUpdatedState(onRatingChange)

	// x position across the whole row -> rating, rounded up to the next half star.
	fun ratingAt(x: Float, width: Int): Float {
		val raw = (x / width * STAR_COUNT).coerceIn(0f, STAR_COUNT.toFloat())
		return (ceil(raw * 2) / 2).coerceIn(0.5f, STAR_COUNT.toFloat())
	}

	Row(
		modifier = Modifier
			.semantics {
				contentDescription = if (rating == 0f) "Not rated" else "Rating: ${formatRating(rating)} of 5"
				// Screen-reader users adjust the rating with swipe up/down.
				progressBarRangeInfo = ProgressBarRangeInfo(rating, 0f..STAR_COUNT.toFloat(), steps = STAR_COUNT * 2 - 1)
				setProgress { value ->
					val new = (round(value * 2) / 2).coerceIn(0.5f, STAR_COUNT.toFloat())
					if (new != currentRating) { haptics.tick(); currentOnChange(new) }
					true
				}
			}
			// Tap: one firm click, even when re-tapping the same value (confirms the touch landed).
			.pointerInput(Unit) {
				detectTapGestures {
					haptics.click()
					currentOnChange(ratingAt(it.x, size.width))
				}
			}
			// Slide: a light tick each time the rating crosses a half star, like a picker's detents.
			.pointerInput(Unit) {
				detectHorizontalDragGestures(
					onDragStart = { offset ->
						val new = ratingAt(offset.x, size.width)
						if (new != currentRating) { haptics.tick(); currentOnChange(new) }
					}
				) { change, _ ->
					val new = ratingAt(change.position.x, size.width)
					if (new != currentRating) { haptics.tick(); currentOnChange(new) }
				}
			},
		horizontalArrangement = Arrangement.spacedBy(StarGap)
	) {
		for (i in 1..STAR_COUNT) {
			// 0, 0.5 or 1 of this star filled; animated so the fill sweeps in.
			val target = (rating - (i - 1)).coerceIn(0f, 1f).let { if (it in 0.01f..0.99f) 0.5f else it }
			val fill by animateFloatAsState(target, spring(stiffness = Spring.StiffnessMediumLow), label = "fill$i")
			val bump = remember { Animatable(1f) }
			val isEdge = rating > 0f && ceil(rating).toInt() == i
			LaunchedEffect(rating) {
				if (isEdge) {
					bump.snapTo(1.18f)
					bump.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium))
				}
			}
			Box(modifier = Modifier.size(StarSize).scale(bump.value), contentAlignment = Alignment.Center) {
				Icon(Icons.Rounded.StarOutline, contentDescription = null, tint = empty, modifier = Modifier.matchParentSize())
				Icon(
					Icons.Rounded.Star,
					contentDescription = null,
					tint = gold,
					modifier = Modifier
						.matchParentSize()
						.drawWithContent { clipRect(right = size.width * fill) { this@drawWithContent.drawContent() } }
				)
			}
		}
	}
}
