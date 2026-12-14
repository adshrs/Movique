@file:OptIn(ExperimentalMaterial3Api::class)

package org.example.movique.ui

import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Spring
import org.example.movique.ui.components.topbar.topBarRim
import org.example.movique.ui.components.scrolltotop.ScrollToTopButton
import org.example.movique.ui.components.scrolltotop.rememberScrolledFar
import org.example.movique.ui.components.scrolltotop.scrollToTop
import org.example.movique.ui.components.loader.MoviquePullToRefresh
import org.example.movique.theme.TopBarHeight
import org.example.movique.theme.topBarTitle

import org.example.movique.ui.components.topbar.CollapsedTabsGap
import org.example.movique.ui.components.topbar.collapsingHeaderSpace
import org.example.movique.theme.TopBarShape
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DrawerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import kotlinx.coroutines.launch
import org.example.movique.MediaDetailsScreen
import org.example.movique.MediaListScreen
import org.example.movique.theme.barColor
import org.example.movique.theme.logoBrush
import org.example.movique.ui.components.hero.heroPosterKey
import org.example.movique.ui.components.home.HomeSection
import org.example.movique.ui.components.tab.BarTab
import org.example.movique.ui.components.tab.BarTabRow
import org.example.movique.data.repository.HomeMode
import org.example.movique.data.repository.MediaFeed
import org.example.movique.util.Result
import org.example.movique.ui.components.home.homeHeroPrefix
import org.example.movique.viewmodel.HomeViewModel
import org.koin.compose.viewmodel.koinViewModel
import org.koin.compose.koinInject
import org.koin.core.qualifier.named
import org.example.movique.networking.DEBUG_BUILD
import org.example.movique.data.local.MediaSummary
import org.example.movique.ui.components.debug.WhyThisSheet
import org.example.movique.recommendation.InteractionTracker

@Composable
fun HomeScreen(
	navController: NavHostController,
	innerPadding: PaddingValues,
	drawerState: DrawerState
) {
	val scope = rememberCoroutineScope()
	val homeViewModel = koinViewModel<HomeViewModel>()
	val tracker = koinInject<InteractionTracker>()
	// Debug builds: long-press a personal row's card for the engine's "Why this?" notes.
	val debugBuild = koinInject<Boolean>(named(DEBUG_BUILD))
	var whyFor by remember { mutableStateOf<Pair<MediaFeed, MediaSummary>?>(null) }
	val mode by homeViewModel.mode.collectAsState()
	val feeds by homeViewModel.feeds.collectAsState()
	val isRefreshing by homeViewModel.isRefreshing.collectAsState()
	var activeCardId by rememberSaveable { mutableStateOf<Int?>(null) }
	val listState = rememberLazyListState()
	val density = LocalDensity.current
	// Height of the top bar + switch, measured, so the first row starts right below it.
	// Full (expanded) height of the top bar + tabs, so the first row starts right below it. Kept at
	// its largest value: the logo row collapsing must not shift the list underneath.
	var headerHeight by rememberSaveable { mutableStateOf(0f) }
	// The logo + drawer row slides away as you scroll down and back as you scroll up, following the
	// finger; the tabs stay pinned. Released mid-way, it snaps open or closed.
	val topBarState = rememberTopAppBarState()
	val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior(topBarState)

	// Home came into view: swap in newer personal rows, unless we're back from a title or list
	// opened from Home. Then Home stays exactly as it was left, so the poster can fly back into
	// its card and nothing changes under the user.
	var openedFromHere by rememberSaveable { mutableStateOf(false) }
	LaunchedEffect(Unit) {
		activeCardId = null
		if (openedFromHere) openedFromHere = false else homeViewModel.refreshRecommendations()
	}

	Box(modifier = Modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection)) {
		// Screen Content
		Scaffold {
			MoviquePullToRefresh(
				isRefreshing = isRefreshing,
				onRefresh = { homeViewModel.refresh() },
				topPx = { headerHeight + topBarState.heightOffset }
			) {
				LazyColumn(
					state = listState,
					modifier = Modifier.fillMaxSize()
				) {
					item(key = "header_space") {
						// Shrinks with the collapsing logo row, so the list moves up with the bar.
						Spacer(Modifier.collapsingHeaderSpace(topBarState, { headerHeight }, extra = 16.dp))
					}
					// A row with nothing in it is left out, e.g. recommendations before the library has anything.
					// Extra personal rows show only once they have cards (no shimmer or error for a row that may not come).
					val visibleFeeds = mode.feeds.filter { feed ->
						val items = (feeds[feed] as? Result.Success)?.data?.items
						when {
							items != null -> items.isNotEmpty()
							else -> !feed.isForUser || feed == MediaFeed.RECOMMENDED
						}
					}
					items(visibleFeeds, key = { it.id }) { feed ->
						HomeSection(
							feed = feed,
							state = feeds[feed],
							activeCardId = activeCardId,
							onCardClick = { clicked -> activeCardId = if (activeCardId == clicked) null else clicked },
							onRetry = { homeViewModel.load(feed) },
							onViewMore = {
								openedFromHere = true
								navController.navigate(MediaListScreen(feed.id))
							},
							onLongPress = if (debugBuild && feed.isPersonal) { item -> whyFor = feed to item } else null,
							onSeen = if (feed.isPersonal) {
								{ seen -> tracker.seen(seen.map { Triple(it.id, it.mediaType, it.title) }) }
							} else null,
							onOpen = { item ->
								openedFromHere = true
								navController.navigate(
									MediaDetailsScreen(
										mediaId = item.id,
										mediaType = item.mediaType,
										posterPath = item.posterPath,
										backdropPath = item.backdropPath,
										heroKey = heroPosterKey(homeHeroPrefix(feed), item.mediaType, item.id)
									)
								)
							}
						)
					}
					item(key = "bottom_space") {
						Spacer(modifier = Modifier.height(48.dp))
						Spacer(modifier = Modifier.padding(WindowInsets.navigationBars.asPaddingValues()))
					}
				}
			}
		}

		// Top Bar + All / Movies / TV switch. The rim's glow glides with the tab chip.
		val modeGlow = animateFloatAsState(mode.ordinal.toFloat(), spring(stiffness = Spring.StiffnessMediumLow), label = "rimGlow")
		Column(
			modifier = Modifier
				.fillMaxWidth()
				// Shaped background, not a clip: the sprocket indicator hangs half below the bar's edge.
				.background(
					Brush.verticalGradient(
						colors = listOf(MaterialTheme.barColor, MaterialTheme.barColor.copy(0.8f))
					),
					shape = TopBarShape
				)
				.topBarRim(glowAt = { (modeGlow.value + 0.5f) / HomeMode.entries.size })
				.onSizeChanged { headerHeight = maxOf(headerHeight, it.height.toFloat()) }
		) {
			CenterAlignedTopAppBar(
				expandedHeight = TopBarHeight,
				scrollBehavior = scrollBehavior,
				title = {
					Text(
						text = "Movique",
						style = MaterialTheme.typography.topBarTitle.copy(brush = MaterialTheme.logoBrush),
						textAlign = TextAlign.Center
					)
				},
				navigationIcon = {
					Box(modifier = Modifier.fillMaxHeight(), contentAlignment = Alignment.Center) {
						IconButton(onClick = { scope.launch { drawerState.open() } }) {
							Icon(
								imageVector = Icons.Rounded.Menu,
								contentDescription = "Menu",
								tint = MaterialTheme.colorScheme.onSurface
							)
						}
					}
				},
				colors = TopAppBarDefaults.topAppBarColors(
					containerColor = Color.Transparent,
					scrolledContainerColor = Color.Transparent,
					titleContentColor = MaterialTheme.colorScheme.onSurface,
					navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
					actionIconContentColor = MaterialTheme.colorScheme.onSurface
				)
			)
			CollapsedTabsGap(topBarState)
			BarTabRow(
				tabs = HomeMode.entries.map { BarTab(it.label, icon = null) },
				selectedIndex = mode.ordinal,
				onSelect = {
					activeCardId = null
					homeViewModel.setMode(HomeMode.entries[it])
					scope.launch { listState.scrollToItem(0) }
					topBarState.heightOffset = 0f // back at the top: show the logo row again
				}
			)
		}

		ScrollToTopButton(
			visible = rememberScrolledFar(listState),
			onClick = {
				scope.launch { listState.scrollToTop() }
				topBarState.heightOffset = 0f
			}
		)
	}

	whyFor?.let { (feed, media) ->
		WhyThisSheet(
			media = media,
			rowTitle = (feeds[feed] as? Result.Success)?.data?.title ?: feed.sectionTitle,
			item = homeViewModel.why(feed, media.id, media.mediaType),
			onDismiss = { whyFor = null }
		)
	}
}

