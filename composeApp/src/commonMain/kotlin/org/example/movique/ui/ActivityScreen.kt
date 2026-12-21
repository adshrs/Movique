package org.example.movique.ui

import org.example.movique.util.tools.goBack

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import coil3.compose.AsyncImage
import org.example.movique.MediaDetailsScreen
import org.example.movique.data.local.Activity
import org.example.movique.theme.TopBarHeight
import org.example.movique.ui.components.bottombar.noBarBottomSpace
import org.example.movique.ui.components.chip.CountFilterChip
import org.example.movique.ui.components.profile.Label
import org.example.movique.ui.components.profile.clock
import org.example.movique.ui.components.profile.dayName
import org.example.movique.ui.components.profile.icon
import org.example.movique.ui.components.profile.localTime
import org.example.movique.ui.components.profile.phrase
import org.example.movique.ui.components.profile.tint
import org.example.movique.ui.components.scrolltotop.ScrollToTopButton
import org.example.movique.ui.components.scrolltotop.rememberScrollToTop
import org.example.movique.ui.components.scrolltotop.rememberScrolledFar
import org.example.movique.ui.components.scrolltotop.scrollToTop
import org.example.movique.ui.components.topbar.BackTopBar
import org.example.movique.viewmodel.ActivityFilter
import org.example.movique.viewmodel.ActivityViewModel
import org.koin.compose.viewmodel.koinViewModel

private val ScreenPadding = 20.dp

/** Recent activity: everything you've done to titles, by day, newest first, with filters by kind. */
@Composable
fun ActivityScreen(navController: NavHostController) {
	val viewModel = koinViewModel<ActivityViewModel>()
	val state by viewModel.state.collectAsStateWithLifecycle()
	val today = remember { viewModel.today() }
	val contentTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + TopBarHeight
	val listState = rememberLazyListState()

	Box(Modifier.fillMaxSize()) {
		Scaffold {
			LazyColumn(
				state = listState,
				modifier = Modifier.fillMaxSize(),
				contentPadding = PaddingValues(top = contentTop + 12.dp, bottom = noBarBottomSpace())
			) {
				item(key = "filters", contentType = "filters") {
					Row(
						Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
						horizontalArrangement = Arrangement.spacedBy(8.dp)
					) {
						ActivityFilter.entries.forEach { f ->
							CountFilterChip(f.label, state.counts[f], dot = null, selected = f == state.filter) { viewModel.setFilter(f) }
						}
					}
				}
				if (state.loaded && state.days.isEmpty()) {
					item(key = "empty", contentType = "empty") {
						Text(
							if (state.filter == ActivityFilter.ALL) "Nothing yet. What you watch, rate and save shows up here."
							else "Nothing here yet.",
							style = MaterialTheme.typography.bodyMedium,
							color = MaterialTheme.colorScheme.onSurfaceVariant,
							textAlign = TextAlign.Center,
							modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 48.dp)
						)
					}
				}
				state.days.forEach { day ->
					item(key = "day:${day.date}", contentType = "day") {
						Label(dayName(day.date, today), Modifier.padding(horizontal = ScreenPadding).padding(top = 26.dp, bottom = 6.dp))
					}
					items(day.changes, key = { "a:${it.first().rowId}" }, contentType = { "entry" }) { change ->
						val entry = change.first()
						ActivityRow(change) {
							navController.navigate(MediaDetailsScreen(entry.id, entry.mediaType, entry.posterPath, entry.backdropPath))
						}
					}
				}
				if (state.hasDerived && state.filter == ActivityFilter.ALL && state.days.isNotEmpty()) {
					item(key = "note", contentType = "note") {
						Text(
							"History starts from when this page arrived: earlier titles show where they stood then.",
							style = MaterialTheme.typography.bodySmall,
							color = MaterialTheme.colorScheme.onSurfaceVariant,
							textAlign = TextAlign.Center,
							modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 24.dp)
						)
					}
				}
			}
		}
		ScrollToTopButton(
			visible = rememberScrolledFar(listState, threshold = 12),
			onClick = rememberScrollToTop { listState.scrollToTop() }
		)
		BackTopBar(title = "Recent activity", onBack = { navController.goBack() })
	}
}

/** Poster, title, what happened (with the library's icon for each part) and the time. */
@Composable
private fun ActivityRow(change: List<Activity>, onClick: () -> Unit) {
	val entry = change.first()
	Row(
		Modifier
			.fillMaxWidth()
			.clickable(onClick = onClick)
			.padding(horizontal = ScreenPadding, vertical = 8.dp),
		verticalAlignment = Alignment.CenterVertically
	) {
		AsyncImage(
			model = entry.posterPath?.let { "https://image.tmdb.org/t/p/w154$it" },
			contentDescription = null,
			contentScale = ContentScale.Crop,
			modifier = Modifier
				.width(44.dp)
				.aspectRatio(2f / 3f)
				.clip(RoundedCornerShape(8.dp))
				.background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
		)
		Spacer(Modifier.width(14.dp))
		Column(Modifier.weight(1f)) {
			Text(
				entry.title,
				style = MaterialTheme.typography.bodyLarge,
				color = MaterialTheme.colorScheme.onSurface,
				maxLines = 1,
				overflow = TextOverflow.Ellipsis
			)
			Spacer(Modifier.height(2.dp))
			Row(verticalAlignment = Alignment.CenterVertically) {
				change.forEach { part ->
					Icon(part.icon(), contentDescription = null, tint = part.tint(), modifier = Modifier.size(14.dp))
					Spacer(Modifier.width(3.dp))
				}
				Spacer(Modifier.width(3.dp))
				Text(
					change.joinToString(" · ") { it.phrase() },
					style = MaterialTheme.typography.bodySmall,
					color = MaterialTheme.colorScheme.onSurfaceVariant,
					maxLines = 1,
					overflow = TextOverflow.Ellipsis
				)
			}
		}
		Spacer(Modifier.width(12.dp))
		Text(
			entry.localTime().clock(),
			style = MaterialTheme.typography.labelMedium,
			color = MaterialTheme.colorScheme.onSurfaceVariant
		)
	}
}
