@file:OptIn(ExperimentalMaterial3Api::class, FlowPreview::class)

package org.example.movique.ui

import org.example.movique.ui.components.bottombar.noBarBottomSpace
import org.example.movique.ui.components.topbar.topBarRim
import org.example.movique.ui.components.scrolltotop.ScrollToTopButton
import org.example.movique.ui.components.scrolltotop.rememberScrollToTop
import org.example.movique.ui.components.scrolltotop.rememberScrolledFar
import org.example.movique.ui.components.scrolltotop.scrollToTop
import org.example.movique.ui.components.loader.MoviquePullToRefresh
import org.example.movique.ui.components.loader.MoviqueLoader
import org.example.movique.theme.TopBarHeight
import org.example.movique.theme.topBarTitle

import org.example.movique.theme.TopBarShape
import androidx.compose.ui.draw.clip
import org.example.movique.data.repository.MediaFeed

import org.example.movique.ui.components.hero.heroPosterKey

import org.example.movique.theme.barColor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowBackIosNew
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material3.BottomAppBarDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.basicMarquee
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import org.example.movique.MediaDetailsScreen
import org.example.movique.ui.components.card.MediaCard
import org.example.movique.ui.components.errorstate.ErrorState
import org.example.movique.ui.components.errorstate.LoadMoreError
import org.example.movique.util.Result
import org.example.movique.viewmodel.MediaListViewModel
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun MediaListScreen(
	navController: NavHostController,
	category: String,
) {
	val feed = MediaFeed.fromId(category) ?: MediaFeed.POPULAR_MOVIES
	val mediaListViewModel = koinViewModel<MediaListViewModel>(key = feed.id)
	val isLoading by mediaListViewModel.isLoading.collectAsState()
	val loadMoreError by mediaListViewModel.loadMoreError.collectAsState()
	val itemsState by mediaListViewModel.items.collectAsState()
	val isRefreshing by mediaListViewModel.isRefreshing.collectAsState()
	val listTitle by mediaListViewModel.title.collectAsState()
	// Pull-to-refresh disc comes out from under the top bar.
	val contentTopPx = WindowInsets.statusBars.getTop(LocalDensity.current) + with(LocalDensity.current) { TopBarHeight.toPx() }
	val listState = rememberLazyGridState()
	var activeCardId by rememberSaveable { mutableStateOf<Int?>(null) }

	val localDensity = LocalDensity.current
	val topBarHeight = with(localDensity) {
		TopAppBarDefaults.TopAppBarExpandedHeight
	}

	// Initial fetch (kept when coming back from Detail)
	LaunchedEffect(feed) {
		activeCardId = null
		if (mediaListViewModel.items.value !is Result.Success) mediaListViewModel.fetch(feed, append = false)
	}

	// Pagination: load next page when near bottom
	LaunchedEffect(listState) {
		snapshotFlow { listState.layoutInfo.visibleItemsInfo }
			.debounce(300L)
			.collect { visible ->
				val lastVisible = visible.lastOrNull()?.index ?: return@collect
				val total = listState.layoutInfo.totalItemsCount
				// After a failed page, wait for the user to tap Retry instead of re-requesting on every scroll.
				if (lastVisible >= total - 4 && !isLoading && !mediaListViewModel.loadMoreError.value) {
					mediaListViewModel.fetch(feed, append = true)
				}
			}
	}

	val mediaItems = (itemsState as? Result.Success)?.data.orEmpty()
	val firstPageError = itemsState as? Result.Error

	Box(Modifier.fillMaxHeight()) {
		// Screen content
		Scaffold {
			MoviquePullToRefresh(
				isRefreshing = isRefreshing,
				onRefresh = { mediaListViewModel.refresh(feed) },
				topPx = { contentTopPx }
			) {
				if (firstPageError != null) {
					ErrorState(
						error = firstPageError.error,
						onRetry = { mediaListViewModel.fetch(feed, append = false) }
					)
				} else LazyVerticalGrid(
					state = listState,
					modifier = Modifier
						.fillMaxSize()
						.padding(horizontal = 16.dp),
					columns = GridCells.Adaptive(100.dp),
					verticalArrangement = Arrangement.spacedBy(8.dp),
					horizontalArrangement = Arrangement.spacedBy(8.dp)
				) {
					item(span = { GridItemSpan(maxLineSpan) }) {
						Spacer(modifier = Modifier.padding(WindowInsets.statusBars.asPaddingValues()))
					}
					item(span = { GridItemSpan(maxLineSpan) }) {
						Spacer(modifier = Modifier.height(topBarHeight + 4.dp))
					}

					itemsIndexed(mediaItems) { index, item ->
						val cardId = index
						MediaCard(
							cardId = cardId,
							mediaTypeEnabled = feed.isMixed,
							titleEnabled = false,
							mediaType = item.mediaType,
							posterPath = item.posterPath,
							title = item.title,
							voteAverage = item.voteAverage,
							releaseDate = item.releaseDate,
							isActive = activeCardId == cardId,
							heroKey = heroPosterKey("list_${feed.id}", item.mediaType, item.id),
							quickActionMedia = item,
							onCardClick = { clicked ->
								activeCardId = if (activeCardId == clicked) null else clicked
							},
							onDetailActionClick = {
								navController.navigate(
									MediaDetailsScreen(
										mediaId = item.id,
										mediaType = item.mediaType,
										posterPath = item.posterPath,
										backdropPath = item.backdropPath,
										heroKey = heroPosterKey("list_${feed.id}", item.mediaType, item.id)
									)
								)
							}
						)
					}

					if (loadMoreError) {
						item(span = { GridItemSpan(maxLineSpan) }) {
							LoadMoreError(onRetry = { mediaListViewModel.fetch(feed, append = true) })
						}
					} else if (isLoading) {
						item(span = { GridItemSpan(maxLineSpan) }) {
							Column(
								modifier = Modifier
									.fillMaxWidth()
									.height(32.dp),
								horizontalAlignment = Alignment.CenterHorizontally,
								verticalArrangement = Arrangement.Center
							) {
								MoviqueLoader(size = 22.dp)
							}
						}
					}

					item(span = { GridItemSpan(maxLineSpan) }) {
						Spacer(Modifier.height(noBarBottomSpace()))
					}
					item(span = { GridItemSpan(maxLineSpan) }) {
						Spacer(modifier = Modifier.padding(WindowInsets.navigationBars.asPaddingValues()))
					}
				}
			}
		}

		val scrollToTop = rememberScrollToTop { listState.scrollToTop() }
		ScrollToTopButton(visible = rememberScrolledFar(listState), onClick = scrollToTop)

		//Top Bar
		TopAppBar(
			expandedHeight = TopBarHeight,
			modifier = Modifier
//				.height(80.dp)
				.clip(TopBarShape)
				.background(
					Brush.verticalGradient(
						listOf(
							MaterialTheme.barColor,
							MaterialTheme.barColor.copy(0.9f)
						)
					)
				)
				.topBarRim(),
			title = {
				Box(
					modifier = Modifier,
					contentAlignment = Alignment.Center
				) {
					Text(
						modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE, velocity = 50.dp),
						text = listTitle ?: feed.screenTitle,
						maxLines = 1,
						style = MaterialTheme.typography.topBarTitle,
						color = MaterialTheme.colorScheme.onSurface
					)
				}
			},
			navigationIcon = {
				Box(
					modifier = Modifier.fillMaxHeight(),
					contentAlignment = Alignment.Center
				) {
					IconButton(onClick = { navController.popBackStack() }) {
						Icon(
							imageVector = Icons.Rounded.ChevronLeft,
							contentDescription = "Back",
							tint = MaterialTheme.colorScheme.onSurface,
							modifier = Modifier.size(30.dp)
						)
					}
				}
			},
			colors = TopAppBarDefaults.topAppBarColors(
				containerColor = Color.Transparent
			)
		)
	}
}


