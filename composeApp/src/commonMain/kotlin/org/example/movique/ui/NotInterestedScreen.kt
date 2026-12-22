package org.example.movique.ui

import org.example.movique.theme.mediaCardTitle
import org.example.movique.util.tools.goBack

import org.example.movique.ui.components.bottombar.noBarBottomSpace
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import coil3.compose.AsyncImage
import kotlinx.coroutines.launch
import androidx.compose.foundation.lazy.rememberLazyListState
import org.example.movique.ui.components.scrolltotop.ScrollToTopButton
import org.example.movique.ui.components.scrolltotop.rememberScrollToTop
import org.example.movique.ui.components.scrolltotop.rememberScrolledFar
import org.example.movique.ui.components.scrolltotop.scrollToTop
import org.example.movique.MediaDetailsScreen
import org.example.movique.data.local.MediaType
import org.example.movique.data.local.NotInterested
import org.example.movique.ui.components.cardshimmer.shimmer
import org.example.movique.theme.TopBarHeight
import org.example.movique.theme.lightCardShadow
import org.example.movique.ui.components.chip.CountFilterChip
import org.example.movique.ui.components.hero.heroPoster
import org.example.movique.ui.components.hero.heroPosterKey
import org.example.movique.ui.components.library.LibrarySnackbar
import org.example.movique.ui.components.topbar.BackTopBar
import org.example.movique.viewmodel.NotInterestedFilter
import org.example.movique.viewmodel.NotInterestedViewModel
import org.koin.compose.viewmodel.koinViewModel
import kotlin.time.Clock

private val ScreenPadding = 16.dp
private val CardGap = 8.dp
private val CardShape = RoundedCornerShape(16.dp)
private val PosterShape = RoundedCornerShape(12.dp)
private val PosterWidth = 64.dp

/**
 * Not Interested: titles the user hid from their recommendations (thumbs-down in a card's quick
 * actions or on the details page), newest first. Restore puts one back; Undo in the snackbar
 * hides it again. Tapping a title opens its details.
 */
@Composable
fun NotInterestedScreen(navController: NavHostController) {
	val viewModel = koinViewModel<NotInterestedViewModel>()
	val state by viewModel.state.collectAsStateWithLifecycle()
	val snackbarHostState = remember { SnackbarHostState() }
	val contentTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + TopBarHeight

	LaunchedEffect(Unit) {
		viewModel.events.collect { event ->
			snackbarHostState.currentSnackbarData?.dismiss()
			launch {
				val result = snackbarHostState.showSnackbar(event.message, actionLabel = "Undo", duration = SnackbarDuration.Short)
				if (result == SnackbarResult.ActionPerformed) event.undo?.invoke()
			}
		}
	}

	val listState = rememberLazyListState()
	Box(Modifier.fillMaxSize()) {
		Scaffold {
			LazyColumn(
				state = listState,
				modifier = Modifier.fillMaxSize(),
				contentPadding = PaddingValues(top = contentTop + 12.dp, bottom = noBarBottomSpace())
			) {
				item(key = "intro", contentType = "intro") {
					Text(
						"Titles you've hidden. They stay out of your recommendations, Coming Soon and Random Pick, " +
							"but you can still find them in Search.",
						style = MaterialTheme.typography.bodyMedium,
						color = MaterialTheme.colorScheme.onSurfaceVariant,
						modifier = Modifier.padding(horizontal = ScreenPadding).padding(bottom = 14.dp)
					)
				}
				if (state.all.isNotEmpty()) {
					item(key = "filters", contentType = "filters") {
						Row(
							Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = ScreenPadding),
							horizontalArrangement = Arrangement.spacedBy(8.dp)
						) {
							NotInterestedFilter.entries.forEach { f ->
								CountFilterChip(f.label, state.count(f), dot = null, selected = f == state.filter) { viewModel.setFilter(f) }
							}
						}
					}
					item(key = "gap", contentType = "gap") { Spacer(Modifier.height(16.dp)) }
				}
				when {
					state.loading -> items(4, contentType = { "skeleton" }) { SkeletonRow() }
					state.all.isEmpty() -> item(key = "empty", contentType = "empty") { EmptyState() }
					state.shown.isEmpty() -> item(key = "empty-filter", contentType = "empty") {
						Text(
							if (state.filter == NotInterestedFilter.MOVIES) "No movies hidden." else "No TV shows hidden.",
							style = MaterialTheme.typography.bodyMedium,
							color = MaterialTheme.colorScheme.onSurfaceVariant,
							modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp),
							textAlign = TextAlign.Center
						)
					}
					else -> items(state.shown, key = { "${it.mediaType}:${it.id}" }, contentType = { "row" }) { row ->
						HiddenRow(
							row = row,
							modifier = Modifier.animateItem().padding(horizontal = ScreenPadding).padding(bottom = CardGap),
							onOpen = {
								navController.navigate(MediaDetailsScreen(row.id, row.mediaType, row.posterPath, row.backdropPath, heroKey = heroKeyOf(row)))
							},
							onRestore = { viewModel.restore(row) }
						)
					}
				}
			}
		}

		ScrollToTopButton(
			visible = rememberScrolledFar(listState),
			onClick = rememberScrollToTop { listState.scrollToTop() }
		)
		BackTopBar(title = "Not Interested", onBack = { navController.goBack() })

		SnackbarHost(
			hostState = snackbarHostState,
			modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 16.dp)
		) { LibrarySnackbar(it) }
	}
}

/** One hidden title, in the app's list-card style: poster, title, year and kind, when it was hidden, and Restore. */
@Composable
private fun HiddenRow(row: NotInterested, modifier: Modifier, onOpen: () -> Unit, onRestore: () -> Unit) {
	OutlinedCard(
		modifier = modifier
			.fillMaxWidth()
			.lightCardShadow(CardShape)
			.clickable(indication = null, interactionSource = null, onClick = onOpen),
		colors = CardDefaults.cardColors(
			containerColor = MaterialTheme.colorScheme.surfaceContainer,
			contentColor = MaterialTheme.colorScheme.onSurface
		),
		border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)),
		shape = CardShape
	) {
		Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
			Box(
				Modifier
					.padding(6.dp)
					.heroPoster(heroKeyOf(row))
					.width(PosterWidth)
					.aspectRatio(2f / 3f)
					.background(MaterialTheme.colorScheme.surfaceVariant, PosterShape)
					.clip(PosterShape)
			) {
				AsyncImage(
					model = row.posterPath?.let { "https://image.tmdb.org/t/p/w500$it" },
					contentDescription = row.title,
					contentScale = ContentScale.Crop,
					modifier = Modifier.fillMaxSize()
				)
			}
			Column(
				Modifier
					.weight(1f)
					.fillMaxHeight()
					.padding(vertical = 10.dp)
					.padding(start = 8.dp, end = 10.dp)
			) {
				Text(
					row.title,
					style = MaterialTheme.typography.mediaCardTitle,
					color = MaterialTheme.colorScheme.onSurface,
					maxLines = 2,
					overflow = TextOverflow.Ellipsis
				)
				Spacer(Modifier.height(4.dp))
				Text(
					listOfNotNull(row.releaseDate?.take(4)?.takeIf { it.length == 4 }, if (row.mediaType == MediaType.TV) "TV" else "Movie").joinToString(" · "),
					style = MaterialTheme.typography.labelMedium,
					color = MaterialTheme.colorScheme.onSurfaceVariant
				)
				Spacer(Modifier.weight(1f).height(8.dp))
				Row(verticalAlignment = Alignment.CenterVertically) {
					Text(
						"Hidden ${ago(row.markedAt)}",
						style = MaterialTheme.typography.labelSmall,
						color = MaterialTheme.colorScheme.onSurfaceVariant,
						modifier = Modifier.weight(1f),
						maxLines = 1
					)
					RestoreButton(row.title, onRestore)
				}
			}
		}
	}
}

@Composable
private fun RestoreButton(title: String, onClick: () -> Unit) {
	Row(
		modifier = Modifier
			.clip(CircleShape)
			.border(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), CircleShape)
			.clickable(onClickLabel = "Restore $title", onClick = onClick)
			.padding(start = 8.dp, end = 12.dp, top = 5.dp, bottom = 5.dp),
		verticalAlignment = Alignment.CenterVertically
	) {
		Icon(Icons.Rounded.Undo, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
		Spacer(Modifier.width(4.dp))
		Text("Restore", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
	}
}

@Composable
private fun EmptyState() {
	Column(
		Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 56.dp),
		horizontalAlignment = Alignment.CenterHorizontally
	) {
		Box(
			Modifier.size(72.dp).background(MaterialTheme.colorScheme.surfaceContainer, CircleShape),
			contentAlignment = Alignment.Center
		) {
			Icon(Icons.Outlined.ThumbDown, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(30.dp))
		}
		Spacer(Modifier.height(16.dp))
		Text("Nothing hidden", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
		Spacer(Modifier.height(6.dp))
		Text(
			"Tap the thumbs-down on a title, in its quick actions or on its page, and it won't be recommended again.",
			style = MaterialTheme.typography.bodyMedium,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
			textAlign = TextAlign.Center
		)
	}
}

/** A placeholder row while the list loads, the same shape as a real one. */
@Composable
private fun SkeletonRow() {
	Row(
		Modifier
			.padding(horizontal = ScreenPadding)
			.padding(bottom = CardGap)
			.fillMaxWidth()
			.clip(CardShape)
			.background(MaterialTheme.colorScheme.surfaceContainer)
			.border(0.5.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f), CardShape)
	) {
		Box(Modifier.padding(6.dp).width(PosterWidth).aspectRatio(2f / 3f).shimmer(PosterShape))
		Column(Modifier.weight(1f).padding(vertical = 10.dp).padding(start = 8.dp, end = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
			Box(Modifier.fillMaxWidth(0.7f).height(14.dp).shimmer(CircleShape))
			Box(Modifier.fillMaxWidth(0.3f).height(10.dp).shimmer(CircleShape))
			Spacer(Modifier.height(24.dp))
			Box(Modifier.fillMaxWidth(0.45f).height(18.dp).shimmer(CircleShape))
		}
	}
}

private fun heroKeyOf(row: NotInterested) = heroPosterKey("not-interested", row.mediaType, row.id)

/** "just now", "5 min ago", "3 hours ago", "yesterday", "4 days ago", "2 weeks ago", "3 months ago", "1 year ago". */
private fun ago(at: Long): String {
	val minutes = (Clock.System.now().toEpochMilliseconds() - at).coerceAtLeast(0) / 60_000
	val days = minutes / (60 * 24)
	return when {
		minutes < 1 -> "just now"
		minutes < 60 -> "$minutes min ago"
		minutes < 60 * 24 -> plural(minutes / 60, "hour")
		days == 1L -> "yesterday"
		days < 14 -> plural(days, "day")
		days < 60 -> plural(days / 7, "week")
		days < 365 -> plural(days / 30, "month")
		else -> plural(days / 365, "year")
	}
}

private fun plural(n: Long, unit: String) = if (n == 1L) "1 $unit ago" else "$n ${unit}s ago"
