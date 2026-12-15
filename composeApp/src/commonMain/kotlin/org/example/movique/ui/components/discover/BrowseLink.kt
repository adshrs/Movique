package org.example.movique.ui.components.discover

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.example.movique.data.local.MediaType
import org.example.movique.data.repository.DiscoverFilters
import org.example.movique.data.repository.DiscoverKind
import org.example.movique.recommendation.Genres

/**
 * Opens the Search tab browsing [DiscoverFilters]: provided by the details page, so a genre chip,
 * a studio logo, the year or the language can show "more like this". Null where there's no such page.
 */
val LocalBrowse = staticCompositionLocalOf<((DiscoverFilters) -> Unit)?> { null }

/** The kind of list a details page's links open: the same kind as the title. */
fun kindOf(mediaType: String) = if (mediaType == MediaType.TV) DiscoverKind.TV else DiscoverKind.MOVIES

/** Filters for one of a title's genres ([tmdbId] is TMDB's id for [mediaType]). */
fun genreFilters(tmdbId: Int, mediaType: String) =
	DiscoverFilters(kind = kindOf(mediaType), genres = Genres.canonical(listOf(tmdbId)))

/** A details value ("2014", "English") that opens a browse when tapped, with a small chevron. */
@Composable
fun BrowseValue(text: String, filters: DiscoverFilters?) {
	val browse = LocalBrowse.current
	val enabled = browse != null && filters != null
	Row(
		Modifier.clip(MaterialTheme.shapes.small).clickable(enabled = enabled) { filters?.let { browse?.invoke(it) } },
		verticalAlignment = Alignment.CenterVertically
	) {
		Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface.copy(0.9f))
		if (enabled) Icon(Icons.Rounded.ChevronRight, contentDescription = "Browse more like this", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
	}
}
