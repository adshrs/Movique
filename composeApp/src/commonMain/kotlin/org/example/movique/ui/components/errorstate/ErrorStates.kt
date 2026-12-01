package org.example.movique.ui.components.errorstate

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.example.movique.util.NetworkError

/** What the user sees for a [NetworkError]: no enum names, no status codes. */
data class ErrorUi(
	val icon: ImageVector,
	val title: String,
	val message: String
)

fun NetworkError.toErrorUi(): ErrorUi = when (this) {
	NetworkError.NO_INTERNET -> ErrorUi(
		Icons.Rounded.WifiOff,
		"You're offline",
		"Check your connection and try again."
	)
	NetworkError.REQUEST_TIMEOUT -> ErrorUi(
		Icons.Rounded.HourglassBottom,
		"That took too long",
		"TMDB is slow to respond right now. Try again."
	)
	NetworkError.TOO_MANY_REQUESTS -> ErrorUi(
		Icons.Rounded.Speed,
		"Slow down a little",
		"Too many requests at once. Try again in a moment."
	)
	// An invalid API key is deliberately shown the same way as a server problem.
	NetworkError.UNAUTHORIZED,
	NetworkError.SERVER_ERROR,
	NetworkError.CONFLICT,
	NetworkError.PAYLOAD_TOO_LARGE -> ErrorUi(
		Icons.Rounded.CloudOff,
		"Couldn't reach TMDB",
		"The movie service isn't responding. Try again in a bit."
	)
	NetworkError.SERIALIZATION,
	NetworkError.UNKNOWN -> ErrorUi(
		Icons.Rounded.ErrorOutline,
		"Something went wrong",
		"We couldn't load this. Try again."
	)
}

/** Retry button styled like the "See more" pill on the details screen. */
@Composable
fun RetryPill(onRetry: () -> Unit, modifier: Modifier = Modifier) {
	OutlinedButton(
		modifier = modifier.height(24.dp),
		onClick = onRetry,
		contentPadding = PaddingValues(top = 0.dp, bottom = 0.dp, start = 8.dp, end = 12.dp),
		colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
		border = BorderStroke(0.5.dp, DividerDefaults.color)
	) {
		Icon(
			imageVector = Icons.Rounded.Refresh,
			contentDescription = null,
			modifier = Modifier.size(14.dp)
		)
		Spacer(Modifier.width(4.dp))
		Text(text = "Retry", style = MaterialTheme.typography.labelMedium)
	}
}

/**
 * Error for a horizontal row of media cards (Home sections). Same height as a row of [MediaCard]s,
 * so the layout doesn't jump between shimmer, error and content.
 */
@Composable
fun SectionErrorRow(
	error: NetworkError,
	onRetry: () -> Unit,
	modifier: Modifier = Modifier
) {
	val ui = error.toErrorUi()
	val shape = RoundedCornerShape(12.dp)
	Box(modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
		MediaCardSizer()
		Column(
			modifier = Modifier
				.matchParentSize()
				.background(MaterialTheme.colorScheme.surfaceContainer, shape)
				.border(BorderStroke(0.5.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)), shape)
				.padding(horizontal = 24.dp),
			horizontalAlignment = Alignment.CenterHorizontally,
			verticalArrangement = Arrangement.Center
		) {
			Icon(
				imageVector = ui.icon,
				contentDescription = null,
				modifier = Modifier.size(28.dp),
				tint = MaterialTheme.colorScheme.onSurfaceVariant
			)
			Spacer(Modifier.height(10.dp))
			Text(
				text = ui.title,
				style = MaterialTheme.typography.titleSmall,
				fontWeight = FontWeight.Bold,
				color = MaterialTheme.colorScheme.onSurface,
				textAlign = TextAlign.Center
			)
			Spacer(Modifier.height(4.dp))
			Text(
				text = ui.message,
				style = MaterialTheme.typography.bodySmall,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
				textAlign = TextAlign.Center
			)
			Spacer(Modifier.height(14.dp))
			RetryPill(onRetry = onRetry)
		}
	}
}

/** Full-screen error: details, media list, search, random generator. */
@Composable
fun ErrorState(
	error: NetworkError,
	onRetry: () -> Unit,
	modifier: Modifier = Modifier
) {
	val ui = error.toErrorUi()
	Column(
		modifier = modifier.fillMaxSize().padding(horizontal = 40.dp),
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.Center
	) {
		Box(
			modifier = Modifier
				.size(72.dp)
				.background(MaterialTheme.colorScheme.surfaceContainer, CircleShape)
				.border(BorderStroke(0.5.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)), CircleShape),
			contentAlignment = Alignment.Center
		) {
			Icon(
				imageVector = ui.icon,
				contentDescription = null,
				modifier = Modifier.size(32.dp),
				tint = MaterialTheme.colorScheme.onSurfaceVariant
			)
		}
		Spacer(Modifier.height(16.dp))
		Text(
			text = ui.title,
			style = MaterialTheme.typography.titleMedium,
			fontWeight = FontWeight.Bold,
			color = MaterialTheme.colorScheme.onSurface,
			textAlign = TextAlign.Center
		)
		Spacer(Modifier.height(6.dp))
		Text(
			text = ui.message,
			style = MaterialTheme.typography.bodyMedium,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
			textAlign = TextAlign.Center
		)
		Spacer(Modifier.height(20.dp))
		RetryPill(onRetry = onRetry)
	}
}

/** Footer for a paginated list when the next page fails; replaces the loading spinner (same 32dp height). */
@Composable
fun LoadMoreError(onRetry: () -> Unit, modifier: Modifier = Modifier) {
	Row(
		modifier = modifier.fillMaxWidth().height(32.dp),
		horizontalArrangement = Arrangement.Center,
		verticalAlignment = Alignment.CenterVertically
	) {
		Text(
			text = "Couldn't load more",
			style = MaterialTheme.typography.labelMedium,
			color = MaterialTheme.colorScheme.onSurfaceVariant
		)
		Spacer(Modifier.width(10.dp))
		RetryPill(onRetry = onRetry)
	}
}

/** Invisible copy of MediaCard's layout (poster 2:3 + two title lines + rating row), used only for its height. */
@Composable
private fun MediaCardSizer() {
	Column(modifier = Modifier.width(120.dp).alpha(0f)) {
		Box(Modifier.fillMaxWidth().aspectRatio(2f / 3f))
		Column(
			modifier = Modifier.fillMaxWidth().padding(8.dp),
			verticalArrangement = Arrangement.spacedBy(10.dp)
		) {
			Text(text = "", style = MaterialTheme.typography.titleSmall, minLines = 2, maxLines = 2)
			Row(verticalAlignment = Alignment.CenterVertically) {
				Spacer(Modifier.size(16.dp))
				Text(text = "", style = MaterialTheme.typography.labelMedium)
			}
		}
	}
}
