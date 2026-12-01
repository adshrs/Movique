package org.example.movique.ui.components.library

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.StarHalf
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.example.movique.viewmodel.formatRating

private const val STAR_COUNT = 5
private val StarSize = 44.dp

/**
 * 0.5–5 stars in half steps: tap the left half of a star for a half star, or drag across.
 * [onSave] gets the new rating, or null for "Remove rating".
 */
@Composable
fun RatingDialog(
	title: String,
	currentRating: Float?,
	onSave: (Float?) -> Unit,
	onDismiss: () -> Unit
) {
	var rating by remember { mutableStateOf(currentRating ?: 0f) }

	AlertDialog(
		onDismissRequest = onDismiss,
		title = {
			Text(
				text = "Rate $title",
				maxLines = 2,
				overflow = TextOverflow.Ellipsis
			)
		},
		text = {
			Column(
				modifier = Modifier.fillMaxWidth(),
				horizontalAlignment = Alignment.CenterHorizontally
			) {
				StarPicker(rating = rating, onRatingChange = { rating = it })
				Spacer(Modifier.height(12.dp))
				Text(
					text = if (rating == 0f) "Tap a star" else "${formatRating(rating)} / 5",
					style = MaterialTheme.typography.titleMedium,
					fontWeight = FontWeight.Bold,
					color = if (rating == 0f) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
					textAlign = TextAlign.Center
				)
			}
		},
		confirmButton = {
			TextButton(
				onClick = { onSave(rating) },
				enabled = rating > 0f && rating != currentRating
			) { Text("Save") }
		},
		dismissButton = {
			Row {
				if (currentRating != null) {
					TextButton(onClick = { onSave(null) }) { Text("Remove rating") }
				}
				TextButton(onClick = onDismiss) { Text("Cancel") }
			}
		}
	)
}

@Composable
private fun StarPicker(rating: Float, onRatingChange: (Float) -> Unit) {
	// Width of the whole row, in px, captured by the gesture handlers for x -> rating.
	fun ratingAt(x: Float, width: Int): Float {
		val raw = (x / width * STAR_COUNT).coerceIn(0f, STAR_COUNT.toFloat())
		// Round up to the next half star so touching any part of a half counts.
		return (kotlin.math.ceil(raw * 2) / 2).coerceIn(0.5f, STAR_COUNT.toFloat())
	}

	Row(
		modifier = Modifier
			.semantics {
				contentDescription = "Rating: ${formatRating(rating)} of 5"
				// Lets screen-reader users adjust the rating with swipe up/down.
				progressBarRangeInfo = ProgressBarRangeInfo(rating, 0f..STAR_COUNT.toFloat(), steps = STAR_COUNT * 2 - 1)
				setProgress { value ->
					onRatingChange((kotlin.math.round(value * 2) / 2).coerceIn(0.5f, STAR_COUNT.toFloat()))
					true
				}
			}
			.pointerInput(Unit) {
				detectTapGestures { onRatingChange(ratingAt(it.x, size.width)) }
			}
			.pointerInput(Unit) {
				detectHorizontalDragGestures { change, _ ->
					onRatingChange(ratingAt(change.position.x, size.width))
				}
			},
		horizontalArrangement = Arrangement.Center
	) {
		for (i in 1..STAR_COUNT) {
			val icon = when {
				rating >= i -> Icons.Rounded.Star
				rating >= i - 0.5f -> Icons.AutoMirrored.Rounded.StarHalf
				else -> Icons.Rounded.StarOutline
			}
			Icon(
				imageVector = icon,
				contentDescription = null,
				modifier = Modifier.size(StarSize),
				tint = MaterialTheme.colorScheme.primary
			)
		}
	}
}
