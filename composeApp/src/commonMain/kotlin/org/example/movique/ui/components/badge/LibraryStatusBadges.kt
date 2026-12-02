package org.example.movique.ui.components.badge

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WatchLater
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.example.movique.data.local.MediaSummary
import org.example.movique.data.local.SavedMedia
import org.example.movique.viewmodel.LibraryStatusViewModel
import org.example.movique.viewmodel.libraryKey
import org.koin.compose.viewmodel.koinViewModel

/** All saved titles by key; empty outside [LibraryStatusProvider] (e.g. previews). */
val LocalLibraryStatus = staticCompositionLocalOf<Map<String, SavedMedia>> { emptyMap() }

/** Makes the user's library available to cards for their badges. Place once, around the app. */
@Composable
fun LibraryStatusProvider(content: @Composable () -> Unit) {
	val statuses by koinViewModel<LibraryStatusViewModel>().byKey.collectAsStateWithLifecycle()
	CompositionLocalProvider(LocalLibraryStatus provides statuses, content = content)
}

/** The saved state of [media], or null when it isn't in the library. */
@Composable
fun savedStatusOf(media: MediaSummary?): SavedMedia? =
	media?.let { LocalLibraryStatus.current[libraryKey(it.id, it.mediaType)] }

// The pill is always dark glass over a poster, so these colours are fixed (not themed).
private val PillColor = Color.Black.copy(alpha = 0.58f)
private val HeartColor = Color(0xFFFF4D6A)
private val IconColor = Color(0xFFE2E8F0)

/**
 * Small dark-glass pill on a poster showing Favorite / Watchlist / Watched, only for states that
 * are on. Draws nothing when none are. [compact] for small thumbnails (search results).
 */
@Composable
fun LibraryStatusBadges(saved: SavedMedia?, modifier: Modifier = Modifier, compact: Boolean = false) {
	if (saved == null || !(saved.isFavorite || saved.isWatchlist || saved.isWatched)) return
	val iconSize = if (compact) 11.dp else 13.dp
	val description = buildList {
		if (saved.isFavorite) add("In favorites")
		if (saved.isWatchlist) add("on watchlist")
		if (saved.isWatched) add("watched")
	}.joinToString(", ")
	Row(
		modifier = modifier
			.semantics { contentDescription = description }
			.background(PillColor, RoundedCornerShape(50))
			.padding(horizontal = if (compact) 4.dp else 5.dp, vertical = if (compact) 2.5.dp else 3.dp),
		horizontalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 3.dp),
		verticalAlignment = Alignment.CenterVertically
	) {
		if (saved.isFavorite) StatusIcon(Icons.Rounded.Favorite, HeartColor, iconSize)
		if (saved.isWatchlist) StatusIcon(Icons.Rounded.WatchLater, IconColor, iconSize)
		if (saved.isWatched) StatusIcon(Icons.Rounded.Visibility, IconColor, iconSize)
	}
}

@Composable
private fun StatusIcon(icon: ImageVector, tint: Color, size: androidx.compose.ui.unit.Dp) {
	Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(size))
}
