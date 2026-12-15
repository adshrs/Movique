@file:OptIn(ExperimentalMaterial3Api::class, FlowPreview::class)

package org.example.movique.ui

import kotlinx.coroutines.launch
import org.example.movique.ui.components.scrolltotop.ScrollToTopButton
import org.example.movique.ui.components.scrolltotop.rememberScrolledFar
import org.example.movique.ui.components.scrolltotop.scrollToTop
import org.example.movique.ui.components.loader.MoviquePullToRefresh
import org.example.movique.ui.components.loader.MoviqueLoader
import org.example.movique.data.local.mediaSummaryOf

import org.example.movique.ui.components.hero.heroPosterKey


import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.size.Precision
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import org.example.movique.MediaDetailsScreen
import org.example.movique.MediaListScreen
import org.example.movique.RandomPickScreen
import org.example.movique.data.local.MediaSummary
import org.example.movique.data.repository.DiscoverFilters
import org.example.movique.ui.components.discover.BrowseFilterBar
import org.example.movique.ui.components.discover.BrowseFilterBarHeight
import org.example.movique.ui.components.discover.BrowseLanding
import org.example.movique.ui.components.discover.BrowseResults
import org.example.movique.ui.components.discover.DiscoverFilterSheet
import org.example.movique.ui.components.discover.ServicesSheet
import org.example.movique.viewmodel.BrowseViewModel
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import org.example.movique.data.models.search.MultiSearchResponseModel
import org.example.movique.theme.extraColors
import org.example.movique.ui.components.card.MultiSearchResultCard
import org.example.movique.ui.components.searchbar.CustomSearchBar
import org.example.movique.util.Result
import org.example.movique.ui.components.errorstate.ErrorState
import org.example.movique.ui.components.errorstate.LoadMoreError
import org.example.movique.util.tools.Constants.NA
import org.example.movique.viewmodel.SearchViewModel
import org.koin.compose.viewmodel.koinViewModel
import kotlin.math.round

@Composable
fun SearchScreen(navController: NavHostController, innerPadding: PaddingValues) {
	val scope = rememberCoroutineScope()
	val searchViewModel = koinViewModel<SearchViewModel>()
	val state by searchViewModel.getMultiSearchResults.collectAsState()
	val searchResults by searchViewModel.searchResults.collectAsState()
	val isLoading by searchViewModel.isLoading.collectAsState()
	val loadMoreError by searchViewModel.loadMoreError.collectAsState()
	val isRefreshing by searchViewModel.isRefreshing.collectAsState()
	// Pull-to-refresh disc comes out from under the search bar.
	val contentTopPx = WindowInsets.statusBars.getTop(LocalDensity.current) + with(LocalDensity.current) { TopAppBarDefaults.TopAppBarExpandedHeight.toPx() }
	val listState = rememberLazyListState()
	var query by rememberSaveable { mutableStateOf("") }
	var activeCardId by rememberSaveable { mutableStateOf<Int?>(null) }

	val localDensity = LocalDensity.current
	val topBarHeight = with(localDensity) {
		TopAppBarDefaults.TopAppBarExpandedHeight
	}

	// ---- Browsing (nothing typed): moods and rows, or a grid filtered by the Filters sheet ----
	val browse = koinViewModel<BrowseViewModel>()
	val filters by browse.filters.collectAsState()
	val browseItems by browse.items.collectAsState()
	val browseTotal by browse.total.collectAsState()
	val browseLoading by browse.isLoading.collectAsState()
	val browseLoadMoreError by browse.loadMoreError.collectAsState()
	val browseRefreshing by browse.isRefreshing.collectAsState()
	val rowStates by browse.rowStates.collectAsState()
	val myServices by browse.services.selected.collectAsState()
	val followingCount by browse.followingCount.collectAsState()
	val previewCount by browse.previewCount.collectAsState()
	val browseRequest by browse.browseRequest.filters.collectAsState()
	var showFilters by rememberSaveable { mutableStateOf(false) }
	var showServices by rememberSaveable { mutableStateOf(false) }
	val landingState = rememberLazyListState()
	val resultsState = rememberLazyGridState()
	val browsing = query.isBlank()
	val browseTop = with(localDensity) { WindowInsets.statusBars.getTop(this).toDp() } + topBarHeight + BrowseFilterBarHeight + 8.dp
	val browseRows = remember(myServices.isNotEmpty(), followingCount > 0) { browse.rows(myServices.isNotEmpty(), followingCount > 0) }

	// A details page asked to browse something (a genre, a studio, a year): show it.
	LaunchedEffect(browseRequest) {
		val requested = browseRequest ?: return@LaunchedEffect
		query = ""
		browse.setFilters(requested)
		browse.browseRequest.consumed()
		resultsState.scrollToItem(0)
	}
	LaunchedEffect(filters) { if (!filters.isDefault) resultsState.scrollToItem(0) }

	fun openDetails(item: MediaSummary, prefix: String) = navController.navigate(
		MediaDetailsScreen(
			mediaId = item.id,
			mediaType = item.mediaType,
			posterPath = item.posterPath,
			backdropPath = item.backdropPath,
			heroKey = heroPosterKey(prefix, item.mediaType, item.id)
		)
	)

	// Live search: Trigger search only for non-empty queries with debounce
	LaunchedEffect(query) {
		snapshotFlow { query }
			.debounce(300L)
			.distinctUntilChanged()
			.collect { searchQuery ->
				if (searchQuery.isNotBlank()) {
					searchViewModel.fetchMultiSearchResults(searchQuery)
					activeCardId = null
				} else {
					searchViewModel.resetSearch()
				}
			}
	}

	// Pagination: Load next page when nearing the end
	LaunchedEffect(listState) {
		snapshotFlow { listState.layoutInfo.visibleItemsInfo }
			.debounce(300L)
			.collect { visibleItems ->
				val lastVisibleItem = visibleItems.lastOrNull()?.index
				if (lastVisibleItem != null && lastVisibleItem >= searchResults.size - 2 && !isLoading && !searchViewModel.loadMoreError.value && query.isNotBlank()) {
					searchViewModel.fetchMultiSearchResults(query, append = true)
				}
			}
	}

	Box(
		modifier = Modifier.fillMaxSize(),
	) {
		if (browsing) Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
			if (filters.isDefault) {
				BrowseLanding(
					listState = landingState,
					top = browseTop,
					bottom = 112.dp,
					rows = browseRows,
					rowStates = rowStates,
					onLoadRow = browse::loadRow,
					onMood = { browse.setFilters(DiscoverFilters(mood = it)) },
					onViewMore = { row -> navController.navigate(MediaListScreen(category = "discover", discover = row.filters.encode(), discoverTitle = row.title)) },
					onOpen = { row, item -> openDetails(item, "browse_${row.id}") }
				)
			} else {
				MoviquePullToRefresh(
					isRefreshing = browseRefreshing,
					onRefresh = browse::refresh,
					topPx = { with(localDensity) { browseTop.toPx() } }
				) {
					BrowseResults(
						gridState = resultsState,
						top = browseTop,
						bottom = 112.dp,
						filters = filters,
						items = browseItems,
						total = browseTotal,
						isLoading = browseLoading,
						loadMoreError = browseLoadMoreError,
						onLoadMore = browse::loadMore,
						onRetry = browse::retry,
						onSurprise = { navController.navigate(RandomPickScreen(filters.encode())) },
						onOpen = { openDetails(it, "browse_results") }
					)
				}
			}
		} else
		// Screen Content
		Scaffold {
			MoviquePullToRefresh(
				isRefreshing = isRefreshing,
				onRefresh = { searchViewModel.refresh() },
				topPx = { contentTopPx },
				enabled = query.isNotBlank() && searchResults.isNotEmpty()
			) {
				LazyColumn(
					state = listState,
					modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)
				) {
					item {
						Spacer(modifier = Modifier.padding(WindowInsets.statusBars.asPaddingValues()))
					}
					item {
						Spacer(modifier = Modifier.height(topBarHeight + 16.dp))
					}
					when {
						query.isBlank() && searchResults.isEmpty() -> {
							item {
								Text(
									text = AnnotatedString.Builder().apply {
										withStyle(SpanStyle(fontSize = 22.sp)) { append("⌕") }
										append("  Your search results will appear here.")
									}.toAnnotatedString(),
									modifier = Modifier
										.fillMaxSize()
										.wrapContentSize(Alignment.Center),
									style = MaterialTheme.typography.labelLarge,
									textAlign = TextAlign.Center,
									color = MaterialTheme.colorScheme.onSurfaceVariant
								)
							}
						}
						state?.isLoading == true && searchResults.isEmpty() -> {
							item {
								Box(modifier = Modifier.fillMaxSize()) {
									MoviqueLoader(modifier = Modifier.align(Alignment.TopCenter).padding(top = 24.dp), size = 36.dp)
								}
							}
						}
						state?.isError == true && searchResults.isEmpty() -> {
							item {
								ErrorState(
									error = (state as Result.Error).error,
									onRetry = { searchViewModel.fetchMultiSearchResults(query) },
									// Fixed height right under the search bar: stays visible above the keyboard and bottom bar.
									modifier = Modifier.fillMaxWidth().height(300.dp)
								)
							}
						}
						state?.isSuccess == true || searchResults.isNotEmpty() -> {
							if (searchResults.isEmpty() && query.isNotBlank()) {
								item {
									Text(
										text = AnnotatedString.Builder().apply {
											append("No results found ")
											withStyle(SpanStyle(fontSize = 18.sp)) { append("☹") }
											append(".")
										}.toAnnotatedString(),
										modifier = Modifier
											.fillMaxSize()
											.wrapContentSize(Alignment.Center),
										style = MaterialTheme.typography.labelLarge,
										textAlign = TextAlign.Center,
										color = MaterialTheme.colorScheme.onSurfaceVariant
									)
								}
							} else {
								itemsIndexed(searchResults) { index, item ->
									val cardId = index
									MultiSearchResultCard(
										cardId = cardId,
										result = item,
										isActive = activeCardId == cardId,
										heroKey = heroPosterKey("search", item.mediaType, item.id),
										quickActionMedia = mediaSummaryOf(item.id, item.mediaType, item.title ?: item.name, item.posterPath, item.backdropPath, item.overview, item.releaseDate ?: item.firstAirDate, item.voteAverage),
										onCardClick = { clicked ->
											activeCardId = if (activeCardId == clicked) null else clicked
										},
										onDetailActionClick = {
											navController.navigate(
												MediaDetailsScreen(
													mediaId = item.id,
													mediaType = item.mediaType ?: "movie",
													posterPath = item.posterPath,
													backdropPath = item.backdropPath,
													heroKey = heroPosterKey("search", item.mediaType, item.id)
												)
											)
										}
									)
								}
								if (loadMoreError) {
									item {
										LoadMoreError(
											onRetry = { searchViewModel.fetchMultiSearchResults(query, append = true) },
											modifier = Modifier.padding(top = 8.dp, bottom = 40.dp)
										)
									}
								} else if (isLoading || state?.isLoading == true) {
									item {
										Column(
											modifier = Modifier
												.fillMaxWidth()
												.height(80.dp),
											horizontalAlignment = Alignment.CenterHorizontally
										) {
											MoviqueLoader(size = 22.dp)
										}
									}
								} else {
									item {
										Spacer(modifier = Modifier.height(80.dp))
									}
								}
							}
						}
					}
					item {
						Spacer(modifier = Modifier.padding(WindowInsets.navigationBars.asPaddingValues()))
					}
				}
			}
		}

		val landingFar = rememberScrolledFar(landingState)
		val resultsFar = rememberScrolledFar(resultsState)
		val searchFar = rememberScrolledFar(listState)
		ScrollToTopButton(
			visible = when {
				!browsing -> searchFar
				filters.isDefault -> landingFar
				else -> resultsFar
			},
			onClick = {
				scope.launch {
					when {
						!browsing -> listState.scrollToTop()
						filters.isDefault -> landingState.scrollToTop()
						else -> resultsState.scrollToTop()
					}
				}
			}
		)

		// Top Bar (and, while browsing, the filter bar under it)
		Column(
			Modifier.background(
				Brush.verticalGradient(
					colors = listOf(
						MaterialTheme.colorScheme.background,
						MaterialTheme.colorScheme.background.copy(0.8f)
					)
				)
			)
		) {
		CenterAlignedTopAppBar(
			modifier = Modifier,
			title = {
				Box(
					modifier = Modifier.padding(end = 16.dp).padding(top = 4.dp),
					contentAlignment = Alignment.Center
				) {
					CustomSearchBar(
						query = query,
						onQueryChange = { query = it },
						onSearch = { searchViewModel.fetchMultiSearchResults(it) },
						placeholder = "Search movies & TV series..."
					)
				}
			},
			colors = TopAppBarDefaults.topAppBarColors(
				containerColor = Color.Transparent,
			)
		)
			if (browsing) {
				BrowseFilterBar(
					filters = filters,
					onOpenFilters = { showFilters = true },
					onChange = browse::setFilters,
					modifier = Modifier.padding(bottom = 8.dp)
				)
			}
		}

		if (showFilters) {
			DiscoverFilterSheet(
				initial = filters,
				previewCount = previewCount,
				onDraftChange = browse::preview,
				services = myServices,
				followingCount = followingCount,
				onManageServices = { showServices = true },
				onApply = { showFilters = false; browse.setFilters(it) },
				onDismiss = { showFilters = false }
			)
		}
		if (showServices) ServicesSheet(onDismiss = { showServices = false })
	}
}