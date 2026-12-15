package org.example.movique.ui

import org.example.movique.ui.components.topbar.topBarRim
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import org.example.movique.ui.components.scrolltotop.ScrollToTopButton
import org.example.movique.ui.components.scrolltotop.rememberScrollToTop
import org.example.movique.ui.components.scrolltotop.rememberScrolledFar
import org.example.movique.ui.components.scrolltotop.scrollToTop
import org.example.movique.ui.components.loader.MoviqueLoader
import org.example.movique.theme.TopBarHeight
import org.example.movique.theme.topBarTitle

import org.example.movique.ui.components.topbar.CollapsedTabsGap
import org.example.movique.ui.components.topbar.collapsingHeaderSpace
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.material3.TopAppBarState
import androidx.compose.ui.input.nestedscroll.nestedScroll
import org.example.movique.ui.components.tab.TwoToneTab
import org.example.movique.ui.components.tab.TwoToneTabRow
import org.example.movique.theme.TopBarShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer

import androidx.compose.foundation.layout.width

import androidx.compose.foundation.layout.BoxWithConstraints

import androidx.compose.animation.core.FastOutSlowInEasing

import androidx.compose.animation.core.tween

import androidx.compose.animation.core.animateFloatAsState

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MoreTime
import org.example.movique.ui.components.icons.LibraryFilled
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WatchLater
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onSizeChanged
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import kotlinx.coroutines.launch
import org.example.movique.MediaDetailsScreen
import org.example.movique.MediaListScreen
import org.example.movique.SearchScreen
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.FilterAltOff
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.IconButton
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.Row
import org.example.movique.ui.components.discover.ServicesSheet
import org.example.movique.ui.components.library.LibraryFilterSheet
import org.example.movique.viewmodel.LibraryFilter
import org.example.movique.viewmodel.LibrarySort
import org.example.movique.data.local.SavedMedia
import org.example.movique.data.local.mediaSummaryOf
import org.example.movique.theme.barColor
import org.example.movique.ui.components.card.MediaCard
import org.example.movique.ui.components.hero.heroPosterKey
import org.example.movique.ui.components.library.LibraryEmptyState
import org.example.movique.ui.components.tab.NoRippleTab
import org.example.movique.viewmodel.LibraryTab
import org.example.movique.viewmodel.LibraryViewModel
import org.koin.compose.viewmodel.koinViewModel

/**
 * The user's library: Favorites, Watched and Watchlist as swipeable tabs, each a poster grid of the
 * saved titles (newest change first), live from Room. Opened from the bottom bar (Favorites) and
 * from the drawer (Watched / Watchlist open their tab).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(navController: NavHostController, innerPadding: PaddingValues) {
	val viewModel = koinViewModel<LibraryViewModel>()
	val favorites by viewModel.favorites.collectAsStateWithLifecycle()
	val watched by viewModel.watched.collectAsStateWithLifecycle()
	val watchlist by viewModel.watchlist.collectAsStateWithLifecycle()
	val requestedTab by viewModel.tabRequest.tab.collectAsStateWithLifecycle()
	val filter by viewModel.filter.collectAsStateWithLifecycle()
	val totals by viewModel.totals.collectAsStateWithLifecycle()
	val checking by viewModel.checking.collectAsStateWithLifecycle()
	val facets by viewModel.facets.collectAsStateWithLifecycle()
	val myServices by viewModel.services.selected.collectAsStateWithLifecycle()
	var showFilters by rememberSaveable { mutableStateOf(false) }
	var showServices by rememberSaveable { mutableStateOf(false) }

	val tabs = LibraryTab.entries
	val pagerState = rememberPagerState(initialPage = requestedTab?.ordinal ?: 0) { tabs.size }
	val scope = rememberCoroutineScope()

	// The drawer asks for a tab: show it, then forget the request.
	LaunchedEffect(requestedTab) {
		val tab = requestedTab ?: return@LaunchedEffect
		pagerState.scrollToPage(tab.ordinal)
		viewModel.tabRequest.consumed()
	}

	// The grids start exactly where the bar (title + tabs) ends. Kept at its expanded (largest) height:
	// the title row collapsing must not shift the grid underneath.
	var headerHeight by rememberSaveable { mutableStateOf(0f) } // kept across navigation, so a returning hero poster lands on the right card
	// Like Home: the title row slides away with the finger while scrolling, the tabs stay pinned.
	val topBarState = rememberTopAppBarState()
	val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior(topBarState)

	// Each tab starts with the title row showing.
	LaunchedEffect(pagerState.currentPage) { topBarState.heightOffset = 0f }

	Box(modifier = Modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection)) {
		Scaffold {
			HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
				val tab = tabs[page]
				val items = when (tab) {
					LibraryTab.FAVORITES -> favorites
					LibraryTab.WATCHED -> watched
					LibraryTab.WATCHLIST -> watchlist
				}
				LibraryPage(
					tab = tab,
					items = items,
					// The Watched tab ignores "hide what I've watched", so it isn't a filter there.
					filter = if (tab == LibraryTab.WATCHED) filter.copy(hideWatched = false) else filter,
					total = totals[tab],
					checking = checking,
					onClearFilter = { viewModel.setFilter(LibraryFilter(sort = filter.sort)) },
					onResetSort = { viewModel.setFilter(filter.copy(sort = LibraryFilter().sort)) },
					topBarState = topBarState,
					expandedHeaderPx = { headerHeight },
					navController = navController
				)
			}
		}

		// Top bar with the tabs under the title (one surface)
		Column(
			modifier = Modifier
				.fillMaxWidth()
				.onSizeChanged { headerHeight = maxOf(headerHeight, it.height.toFloat()) }
				// Shaped background, not a clip: the sprocket indicator hangs half below the bar's edge.
				.background(
					Brush.verticalGradient(
						colors = listOf(MaterialTheme.barColor, MaterialTheme.barColor.copy(0.9f))
					),
					shape = TopBarShape
				)
				.topBarRim(glowAt = { (pagerState.currentPage + pagerState.currentPageOffsetFraction + 0.5f) / tabs.size })
		) {
			TopAppBar(
				expandedHeight = TopBarHeight,
				scrollBehavior = scrollBehavior,
				title = {
					Text(
						text = "My Library",
						style = MaterialTheme.typography.topBarTitle,
						color = MaterialTheme.colorScheme.onSurface
					)
				},
				navigationIcon = {
					// Same 48dp slot as the Profile bar's icon button, so the icon-to-title gap matches.
					Box(modifier = Modifier.fillMaxHeight().width(48.dp), contentAlignment = Alignment.Center) {
						Icon(
							imageVector = LibraryFilled,
							contentDescription = null,
							tint = MaterialTheme.colorScheme.onSurface
						)
					}
				},
				actions = {
					LibraryFilterButton(filter.count, sorted = filter.sort != LibrarySort.RECENT) { showFilters = true }
				},
				colors = TopAppBarDefaults.topAppBarColors(
					containerColor = Color.Transparent,
					scrolledContainerColor = Color.Transparent
				)
			)
			CollapsedTabsGap(topBarState)
			TwoToneTabRow(
				tabs = tabs.mapIndexed { index, tab -> TwoToneTab(tab.title, tab.icon(selected = pagerState.currentPage == index)) },
				selectedIndex = pagerState.currentPage,
				onSelect = { scope.launch { pagerState.animateScrollToPage(it) } },
				position = { pagerState.currentPage + pagerState.currentPageOffsetFraction }
			)
		}

		if (showFilters) {
			LibraryFilterSheet(
				initial = filter,
				facets = facets,
				services = myServices,
				onManageServices = { showServices = true },
				onApply = { showFilters = false; viewModel.setFilter(it) },
				onDismiss = { showFilters = false }
			)
		}
		if (showServices) ServicesSheet(onDismiss = { showServices = false })
	}
}

/** The top bar's sort-and-filter button; a dot badge with the number of filters set. */
@Composable
private fun LibraryFilterButton(count: Int, sorted: Boolean, onClick: () -> Unit) {
	IconButton(onClick = onClick) {
		BadgedBox(badge = {
			if (count > 0) Badge(containerColor = MaterialTheme.colorScheme.primary) { Text("$count") }
			else if (sorted) Badge(containerColor = MaterialTheme.colorScheme.primary)
		}) {
			Icon(Icons.Rounded.Tune, contentDescription = "Sort and filter", tint = MaterialTheme.colorScheme.onSurface)
		}
	}
}

private val LibraryTab.title: String
	get() = when (this) {
		LibraryTab.FAVORITES -> "Favorites"
		LibraryTab.WATCHED -> "Watched"
		LibraryTab.WATCHLIST -> "Watchlist"
	}

private fun LibraryTab.icon(selected: Boolean): ImageVector = when (this) {
	LibraryTab.FAVORITES -> if (selected) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder
	LibraryTab.WATCHED -> if (selected) Icons.Rounded.Visibility else Icons.Outlined.Visibility
	LibraryTab.WATCHLIST -> if (selected) Icons.Rounded.WatchLater else Icons.Rounded.MoreTime
}

@Composable
private fun LibraryPage(
	tab: LibraryTab,
	items: List<SavedMedia>?,
	filter: LibraryFilter,
	total: Int?,
	checking: Boolean,
	onClearFilter: () -> Unit,
	onResetSort: () -> Unit,
	topBarState: TopAppBarState,
	expandedHeaderPx: () -> Float,
	navController: NavHostController
) {
	val topInset = with(LocalDensity.current) { expandedHeaderPx().toDp() }
	when {
		items == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
			MoviqueLoader(size = 32.dp)
		}

		// Filters hide everything here (but the tab has titles): say so, with a way out.
		items.isEmpty() && filter.count > 0 && (total ?: 0) > 0 -> if (checking) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
			MoviqueLoader(size = 32.dp)
		} else LibraryEmptyState(
			icon = Icons.Rounded.Tune,
			title = "Nothing here matches",
			message = "None of your ${tab.title.lowercase()} fit these filters.",
			onBrowse = onClearFilter,
			browseLabel = "Clear filters",
			browseIcon = Icons.Rounded.FilterAltOff,
			modifier = Modifier.padding(top = topInset)
		)

		items.isEmpty() -> LibraryEmptyState(
			icon = when (tab) {
				LibraryTab.FAVORITES -> Icons.Rounded.FavoriteBorder
				LibraryTab.WATCHED -> Icons.Outlined.Visibility
				LibraryTab.WATCHLIST -> Icons.Rounded.MoreTime
			},
			title = when (tab) {
				LibraryTab.FAVORITES -> "No favorites yet"
				LibraryTab.WATCHED -> "Nothing watched yet"
				LibraryTab.WATCHLIST -> "Your watchlist is empty"
			},
			message = when (tab) {
				LibraryTab.FAVORITES -> "Tap the heart on any title to keep it here."
				LibraryTab.WATCHED -> "Mark titles as watched, or rate them, to see them here."
				LibraryTab.WATCHLIST -> "Save titles you want to watch later with the clock button."
			},
			// Empty library: off to the Search tab's browse page to find something.
			onBrowse = {
				navController.navigate(SearchScreen) {
					popUpTo(navController.graph.startDestinationId) { saveState = true }
					launchSingleTop = true
					restoreState = true
				}
			},
			modifier = Modifier.padding(top = topInset)
		)

		else -> Box(Modifier.fillMaxSize()) {
			var activeCardId by remember { mutableStateOf<Int?>(null) }
			val gridState = rememberLazyGridState()
			LazyVerticalGrid(
				state = gridState,
				modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
				columns = GridCells.Adaptive(100.dp),
				verticalArrangement = Arrangement.spacedBy(8.dp),
				horizontalArrangement = Arrangement.spacedBy(8.dp)
			) {
				item(span = { GridItemSpan(maxLineSpan) }) {
					Spacer(Modifier.collapsingHeaderSpace(topBarState, expandedHeaderPx, extra = 12.dp))
				}
				if (!filter.isDefault) {
					item(span = { GridItemSpan(maxLineSpan) }) {
						FilterSummary(shown = items.size, total = total, filter = filter, checking = checking, onClear = onClearFilter, onResetSort = onResetSort)
					}
				}
				itemsIndexed(items, key = { _, it -> "${it.mediaType}-${it.id}" }) { index, item ->
					val heroKey = heroPosterKey("library_${tab.name}", item.mediaType, item.id)
					MediaCard(
						cardId = index,
						mediaTypeEnabled = true,
						titleEnabled = false,
						mediaType = item.mediaType,
						posterPath = item.posterPath,
						title = item.title,
						voteAverage = item.voteAverage,
						releaseDate = item.releaseDate,
						isActive = activeCardId == index,
						heroKey = heroKey,
						quickActionMedia = mediaSummaryOf(
							item.id, item.mediaType, item.title, item.posterPath, item.backdropPath,
							item.overview, item.releaseDate, item.voteAverage
						),
						onCardClick = { clicked -> activeCardId = if (activeCardId == clicked) null else clicked },
						onDetailActionClick = {
							navController.navigate(
								MediaDetailsScreen(
									mediaId = item.id,
									mediaType = item.mediaType,
									posterPath = item.posterPath,
									backdropPath = item.backdropPath,
									heroKey = heroKey
								)
							)
						}
					)
				}
				item(span = { GridItemSpan(maxLineSpan) }) {
					Spacer(Modifier.height(84.dp))
				}
				item(span = { GridItemSpan(maxLineSpan) }) {
					Spacer(modifier = Modifier.padding(WindowInsets.navigationBars.asPaddingValues()))
				}
			}
			val scrollToTop = rememberScrollToTop {
				topBarState.heightOffset = 0f
				gridState.scrollToTop()
			}
			ScrollToTopButton(visible = rememberScrolledFar(gridState), onClick = scrollToTop)
		}
	}
}

/** "12 of 40 · Title A–Z" above a filtered tab, with Clear. */
@Composable
private fun FilterSummary(shown: Int, total: Int?, filter: LibraryFilter, checking: Boolean, onClear: () -> Unit, onResetSort: () -> Unit) {
	Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
		val counted = if (filter.count > 0 && total != null) "$shown of $total" else if (shown == 1) "1 title" else "$shown titles"
		Text(
			listOfNotNull(counted, filter.sort.takeIf { it != LibrarySort.RECENT }?.label, "checking services…".takeIf { checking }).joinToString("  ·  "),
			style = MaterialTheme.typography.labelLarge,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
			modifier = Modifier.weight(1f)
		)
		if (filter.count > 0) {
			TextButton(onClick = onClear, modifier = Modifier.height(32.dp)) { Text("Clear filters") }
		} else {
			TextButton(onClick = onResetSort, modifier = Modifier.height(32.dp)) { Text("Reset sort") }
		}
	}
}
