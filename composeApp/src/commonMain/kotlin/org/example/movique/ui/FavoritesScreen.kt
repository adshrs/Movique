package org.example.movique.ui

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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import org.example.movique.data.local.SavedMedia
import org.example.movique.data.local.mediaSummaryOf
import org.example.movique.theme.barColor
import org.example.movique.ui.components.card.MediaCard
import org.example.movique.ui.components.hero.heroPosterKey
import org.example.movique.ui.components.library.LibraryEmptyState
import org.example.movique.ui.components.tab.NoRippleTab
import org.example.movique.ui.components.tab.SprocketTabIndicator
import org.example.movique.ui.components.tab.SprocketHoleHeight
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

	val tabs = LibraryTab.entries
	val pagerState = rememberPagerState(initialPage = requestedTab?.ordinal ?: 0) { tabs.size }
	val scope = rememberCoroutineScope()

	// The drawer asks for a tab: show it, then forget the request.
	LaunchedEffect(requestedTab) {
		val tab = requestedTab ?: return@LaunchedEffect
		pagerState.scrollToPage(tab.ordinal)
		viewModel.tabRequest.consumed()
	}

	// The grids start exactly where the bar (title + tabs) ends.
	val density = LocalDensity.current
	var headerHeight by remember { mutableStateOf(0.dp) }

	Box(modifier = Modifier.fillMaxSize()) {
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
					topInset = headerHeight,
					navController = navController
				)
			}
		}

		// Top bar with the tabs under the title (one surface)
		Column(
			modifier = Modifier
				.fillMaxWidth()
				.onSizeChanged { headerHeight = with(density) { it.height.toDp() } }
				.background(
					Brush.verticalGradient(
						colors = listOf(MaterialTheme.barColor, MaterialTheme.barColor.copy(0.9f))
					)
				)
		) {
			TopAppBar(
				title = {
					Text(
						text = "My Library",
						style = MaterialTheme.typography.titleLarge,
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
				colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
			)
			Box {
				PrimaryTabRow(
					selectedTabIndex = pagerState.currentPage,
					containerColor = Color.Transparent,
					indicator = {}, // drawn over the row below, so it can sit centred on the divider
					divider = { HorizontalDivider(modifier = Modifier.fillMaxWidth(), thickness = 0.5.dp) }
				) {
					tabs.forEachIndexed { index, tab ->
						NoRippleTab(
							icon = tab.icon(selected = pagerState.currentPage == index),
							title = tab.title,
							index = index,
							selectedTabIndex = pagerState.currentPage,
							onClick = { scope.launch { pagerState.animateScrollToPage(it) } }
						)
					}
				}
				// Film sprocket holes as the selected-tab indicator, centred on the divider, sliding with
				// the standard Material tab-indicator animation.
				val indicatorPosition by animateFloatAsState(
					targetValue = pagerState.currentPage.toFloat(),
					animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing),
					label = "tabIndicator"
				)
				BoxWithConstraints(Modifier.matchParentSize()) {
					val tabWidth = maxWidth / tabs.size
					Box(
						Modifier
							.width(tabWidth)
							.align(Alignment.BottomStart)
							.graphicsLayer {
								translationX = indicatorPosition * tabWidth.toPx()
								translationY = (SprocketHoleHeight / 2 - 0.25.dp).toPx()
							},
						contentAlignment = Alignment.Center
					) { SprocketTabIndicator() }
				}
			}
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
	topInset: androidx.compose.ui.unit.Dp,
	navController: NavHostController
) {
	when {
		items == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
			CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.primary)
		}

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
			onBrowse = { navController.navigate(MediaListScreen("popular_movies")) },
			modifier = Modifier.padding(top = topInset)
		)

		else -> {
			var activeCardId by remember { mutableStateOf<Int?>(null) }
			LazyVerticalGrid(
				modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
				columns = GridCells.Adaptive(100.dp),
				verticalArrangement = Arrangement.spacedBy(8.dp),
				horizontalArrangement = Arrangement.spacedBy(8.dp)
			) {
				item(span = { GridItemSpan(maxLineSpan) }) {
					Spacer(modifier = Modifier.height(topInset + 12.dp))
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
		}
	}
}
