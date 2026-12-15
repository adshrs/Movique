package org.example.movique.ui.components.discover

import org.example.movique.data.repository.AnimeMode
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.example.movique.data.local.MediaSummary
import org.example.movique.data.repository.DiscoverFilters
import org.example.movique.data.repository.DiscoverKind
import org.example.movique.data.repository.DiscoverSort
import org.example.movique.data.repository.FeedPage
import org.example.movique.data.repository.Mood
import org.example.movique.data.repository.languageName
import org.example.movique.recommendation.Genres
import org.example.movique.ui.components.card.MediaCard
import org.example.movique.ui.components.dropdown.CompactDropdownMenu
import org.example.movique.ui.components.dropdown.CompactMenuItem
import org.example.movique.ui.components.errorstate.ErrorState
import org.example.movique.ui.components.errorstate.LoadMoreError
import org.example.movique.ui.components.hero.heroPosterKey
import org.example.movique.ui.components.home.MediaRowSection
import org.example.movique.ui.components.loader.MoviqueLoader
import org.example.movique.util.NetworkError
import org.example.movique.util.Result
import org.example.movique.viewmodel.BrowseRow

/** Height of [BrowseFilterBar], so the content below the top bar can start under it. */
val BrowseFilterBarHeight = 48.dp

/**
 * Under the search bar while browsing: the Filters button (with a count), the sort, then each
 * active filter as a chip that clears it when tapped.
 */
@Composable
fun BrowseFilterBar(filters: DiscoverFilters, onOpenFilters: () -> Unit, onChange: (DiscoverFilters) -> Unit, modifier: Modifier = Modifier) {
	LazyRow(
		modifier = modifier.fillMaxWidth().height(BrowseFilterBarHeight),
		contentPadding = PaddingValues(horizontal = 16.dp),
		horizontalArrangement = Arrangement.spacedBy(8.dp),
		verticalAlignment = Alignment.CenterVertically
	) {
		item("filters") { FiltersButton(filters.count, onOpenFilters) }
		item("kind") {
			MenuChip(filters.kind.label, DiscoverKind.entries.map { it.label to it }, filters.kind) { onChange(filters.copy(kind = it)) }
		}
		item("sort") {
			MenuChip(filters.sort.label, DiscoverSort.entries.map { it.label to it }, filters.sort) { onChange(filters.copy(sort = it)) }
		}
		if (filters.anime != AnimeMode.ANY) item("anime") { RemovableChip(filters.anime.label) { onChange(filters.copy(anime = AnimeMode.ANY)) } }
		filters.mood?.let { mood -> item("mood") { RemovableChip(mood.label, mood.tint) { onChange(filters.copy(mood = null)) } } }
		items(filters.genres, key = { "g$it" }) { id -> RemovableChip(Genres.names[id] ?: "") { onChange(filters.copy(genres = filters.genres - id)) } }
		filters.years()?.let { item("years") { RemovableChip(it) { onChange(filters.copy(fromYear = null, toYear = null)) } } }
		filters.minRating?.let { item("rating") { RemovableChip("★ $it+") { onChange(filters.copy(minRating = null)) } } }
		filters.runtime?.let { item("runtime") { RemovableChip(it.label) { onChange(filters.copy(runtime = null)) } } }
		filters.language?.let { item("lang") { RemovableChip(languageName(it)) { onChange(filters.copy(language = null)) } } }
		filters.company?.let { item("company") { RemovableChip(it.name) { onChange(filters.copy(company = null)) } } }
		if (filters.onMyServices) item("services") { RemovableChip("My services") { onChange(filters.copy(onMyServices = false)) } }
		if (filters.byFollowed) item("people") { RemovableChip("People I follow") { onChange(filters.copy(byFollowed = false)) } }
		if (filters.hideWatched) item("watched") { RemovableChip("Unwatched") { onChange(filters.copy(hideWatched = false)) } }
	}
}

@Composable
private fun FiltersButton(count: Int, onClick: () -> Unit) {
	val colors = MaterialTheme.colorScheme
	val active = count > 0
	Row(
		Modifier
			.clip(CircleShape)
			.background(if (active) colors.primary else colors.surfaceContainer)
			.border(BorderStroke(0.5.dp, colors.onSurface.copy(alpha = if (active) 0f else 0.12f)), CircleShape)
			.clickable(onClick = onClick)
			.padding(start = 10.dp, end = if (active) 6.dp else 12.dp, top = 5.dp, bottom = 5.dp),
		verticalAlignment = Alignment.CenterVertically
	) {
		val content = if (active) colors.onPrimary else colors.onSurface
		Icon(Icons.Rounded.Tune, contentDescription = null, tint = content, modifier = Modifier.size(18.dp))
		Spacer(Modifier.width(6.dp))
		Text("Filters", style = MaterialTheme.typography.labelLarge, color = content)
		if (active) {
			Spacer(Modifier.width(6.dp))
			Box(Modifier.background(content.copy(alpha = 0.16f), CircleShape).padding(horizontal = 7.dp, vertical = 1.dp)) {
				Text("$count", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = content)
			}
		}
	}
}

/** A pill that opens a compact menu of [options]. */
@Composable
private fun <T> MenuChip(label: String, options: List<Pair<String, T>>, selected: T, onSelect: (T) -> Unit) {
	var open by remember { mutableStateOf(false) }
	Box {
		Row(
			Modifier
				.clip(CircleShape)
				.background(MaterialTheme.colorScheme.surfaceContainer)
				.border(BorderStroke(0.5.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)), CircleShape)
				.clickable { open = true }
				.padding(start = 12.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
			verticalAlignment = Alignment.CenterVertically
		) {
			Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
			Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
		}
		CompactDropdownMenu(expanded = open, onDismissRequest = { open = false }) {
			options.forEach { (text, value) ->
				CompactMenuItem(text = text, selected = value == selected, onClick = {
					open = false
					onSelect(value)
				})
			}
		}
	}
}

/**
 * Search with nothing typed and no filters: moods to start from, then ready-made rows, each with
 * "View more".
 */
@Composable
fun BrowseLanding(
	listState: LazyListState,
	top: Dp,
	bottom: Dp,
	rows: List<BrowseRow>,
	rowStates: Map<String, Result<FeedPage, NetworkError>>,
	onLoadRow: (BrowseRow, Boolean) -> Unit,
	onMood: (Mood) -> Unit,
	onViewMore: (BrowseRow) -> Unit,
	onOpen: (BrowseRow, MediaSummary) -> Unit
) {
	var activeCardId by remember { mutableStateOf<Int?>(null) }
	LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
		item { Spacer(Modifier.height(top)) }
		item {
			Text(
				"What are you in the mood for?",
				style = MaterialTheme.typography.titleMedium,
				fontWeight = FontWeight.Bold,
				color = MaterialTheme.colorScheme.onSurface,
				modifier = Modifier.padding(horizontal = 16.dp).padding(top = 8.dp, bottom = 12.dp)
			)
		}
		item {
			LazyHorizontalGrid(
				rows = GridCells.Fixed(2),
				modifier = Modifier.fillMaxWidth().height(136.dp),
				contentPadding = PaddingValues(horizontal = 16.dp),
				horizontalArrangement = Arrangement.spacedBy(8.dp),
				verticalArrangement = Arrangement.spacedBy(8.dp)
			) {
				items(Mood.entries, key = { it.name }) { mood -> MoodCard(mood, onClick = { onMood(mood) }) }
			}
			Spacer(Modifier.height(28.dp))
		}
		rows.forEachIndexed { i, row ->
			item(key = row.id) {
				LaunchedEffect(row.id) { onLoadRow(row, false) }
				MediaRowSection(
					title = row.title,
					isMixed = row.filters.kind == DiscoverKind.ALL,
					heroPrefix = "browse_${row.id}",
					cardIdBase = (i + 1) * 1000,
					state = rowStates[row.id],
					activeCardId = activeCardId,
					onCardClick = { clicked -> activeCardId = if (activeCardId == clicked) null else clicked },
					onRetry = { onLoadRow(row, true) },
					onViewMore = { onViewMore(row) },
					onOpen = { onOpen(row, it) }
				)
			}
		}
		item { Spacer(Modifier.height(bottom)) }
	}
}

/** The grid of what matches the filters, with the count and "Surprise me" above it. */
@Composable
fun BrowseResults(
	gridState: LazyGridState,
	top: Dp,
	bottom: Dp,
	filters: DiscoverFilters,
	items: Result<List<MediaSummary>, NetworkError>?,
	total: Int?,
	isLoading: Boolean,
	loadMoreError: Boolean,
	onLoadMore: () -> Unit,
	onRetry: () -> Unit,
	onSurprise: () -> Unit,
	onOpen: (MediaSummary) -> Unit
) {
	var activeCardId by remember(filters) { mutableStateOf<Int?>(null) }
	val list = (items as? Result.Success)?.data.orEmpty()
	LaunchedEffect(gridState, list.size) {
		androidx.compose.runtime.snapshotFlow { gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0 }
			.collect { last -> if (list.isNotEmpty() && last >= gridState.layoutInfo.totalItemsCount - 6) onLoadMore() }
	}
	when {
		items is Result.Error -> ErrorState(error = items.error, onRetry = onRetry, modifier = Modifier.padding(top = top).fillMaxWidth().height(300.dp))
		items == null -> Box(Modifier.fillMaxSize().padding(top = top + 24.dp), contentAlignment = Alignment.TopCenter) { MoviqueLoader(size = 36.dp) }
		list.isEmpty() -> EmptyResults(top)
		else -> LazyVerticalGrid(
			state = gridState,
			columns = GridCells.Adaptive(100.dp),
			modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
			verticalArrangement = Arrangement.spacedBy(8.dp),
			horizontalArrangement = Arrangement.spacedBy(8.dp)
		) {
			item(span = { GridItemSpan(maxLineSpan) }) { Spacer(Modifier.height(top)) }
			item(span = { GridItemSpan(maxLineSpan) }) {
				Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
					Text(
						total?.let { "${it.grouped()} ${if (it == 1) "title" else "titles"}" } ?: "",
						style = MaterialTheme.typography.titleSmall,
						color = MaterialTheme.colorScheme.onSurfaceVariant,
						modifier = Modifier.weight(1f)
					)
					SurpriseButton(onSurprise)
				}
			}
			itemsIndexed(list, key = { _, it -> "${it.mediaType}_${it.id}" }) { index, item ->
				MediaCard(
					cardId = index,
					mediaTypeEnabled = filters.kind == DiscoverKind.ALL,
					titleEnabled = false,
					mediaType = item.mediaType,
					posterPath = item.posterPath,
					title = item.title,
					voteAverage = item.voteAverage,
					releaseDate = item.releaseDate,
					isActive = activeCardId == index,
					heroKey = heroPosterKey("browse_results", item.mediaType, item.id),
					quickActionMedia = item,
					onCardClick = { clicked -> activeCardId = if (activeCardId == clicked) null else clicked },
					onDetailActionClick = { onOpen(item) }
				)
			}
			item(span = { GridItemSpan(maxLineSpan) }) {
				when {
					loadMoreError -> LoadMoreError(onRetry = onLoadMore, modifier = Modifier.padding(vertical = 12.dp))
					isLoading -> Box(Modifier.fillMaxWidth().height(56.dp), contentAlignment = Alignment.Center) { MoviqueLoader(size = 22.dp) }
					else -> Spacer(Modifier.height(8.dp))
				}
			}
			item(span = { GridItemSpan(maxLineSpan) }) { Spacer(Modifier.height(bottom)) }
		}
	}
}

/** "Surprise me": one random title from these filters, on the Random Pick screen. */
@Composable
private fun SurpriseButton(onClick: () -> Unit) {
	val gold = org.example.movique.theme.Accent.gold
	Row(
		Modifier
			.clip(CircleShape)
			.background(gold.copy(alpha = 0.14f))
			.border(BorderStroke(0.5.dp, gold.copy(alpha = 0.4f)), CircleShape)
			.clickable(onClick = onClick)
			.padding(start = 10.dp, end = 12.dp, top = 5.dp, bottom = 5.dp),
		verticalAlignment = Alignment.CenterVertically
	) {
		Icon(Icons.Rounded.Casino, contentDescription = null, tint = gold, modifier = Modifier.size(18.dp))
		Spacer(Modifier.width(6.dp))
		Text("Surprise me", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
	}
}

@Composable
private fun EmptyResults(top: Dp) {
	Column(Modifier.fillMaxWidth().padding(top = top + 48.dp, start = 32.dp, end = 32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
		Text("Nothing matches all of that", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
		Spacer(Modifier.height(6.dp))
		Text(
			"Try taking a filter or two off.",
			style = MaterialTheme.typography.bodyMedium,
			color = MaterialTheme.colorScheme.onSurfaceVariant
		)
	}
}
