package org.example.movique.ui

import org.example.movique.theme.mediaCardTitle
import org.example.movique.util.tools.goBack

import org.example.movique.ui.components.bottombar.noBarBottomSpace
import org.example.movique.ui.components.topbar.topBarRim
import org.example.movique.ui.components.text.SectionHeader
import org.example.movique.ui.components.hero.ShimmerImage
import org.example.movique.ui.components.hero.BackdropHero
import org.example.movique.viewmodel.libraryKey
import org.example.movique.ui.components.badge.LocalLibraryStatus
import org.example.movique.ui.components.badge.LibraryStatusBadges
import org.example.movique.ui.components.topbar.RevealTitleBar
import org.example.movique.ui.components.topbar.FloatingBackBar
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import org.example.movique.theme.topBarTitle
import org.example.movique.theme.titleRegular
import org.example.movique.ui.components.text.ExpandableOverview
import kotlin.math.roundToInt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.Canvas
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawBehind
import org.example.movique.viewmodel.ExploreState
import org.example.movique.viewmodel.FranchisesState
import org.example.movique.ui.components.library.LibraryEmptyState
import org.example.movique.ui.components.tab.TwoToneTab
import org.example.movique.ui.components.tab.TwoToneTabRow
import org.example.movique.ui.components.topbar.collapsingHeaderSpace
import org.example.movique.ui.components.topbar.CollapsedTabsGap
import org.example.movique.theme.barColor
import org.example.movique.theme.TopBarShape
import kotlinx.coroutines.launch
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.IconButton
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import org.example.movique.ui.components.scrolltotop.ScrollToTopButton
import org.example.movique.ui.components.scrolltotop.rememberScrollToTop
import org.example.movique.ui.components.scrolltotop.rememberScrolledFar
import org.example.movique.ui.components.scrolltotop.scrollToTop
import org.example.movique.ui.components.chip.CountFilterChip
import org.example.movique.viewmodel.ExploreGenre
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import coil3.compose.AsyncImage
import coil3.size.Precision
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import kotlinx.datetime.LocalDate
import org.example.movique.FranchiseScreen
import org.example.movique.MediaDetailsScreen
import org.example.movique.data.local.MediaType
import org.example.movique.recommendation.CuratedFranchise
import org.example.movique.recommendation.FranchiseFilm
import org.example.movique.recommendation.FranchiseHit
import org.example.movique.recommendation.FranchiseProgress
import org.example.movique.recommendation.Franchises
import org.example.movique.ui.components.cardshimmer.ShimmerLine
import org.example.movique.ui.components.cardshimmer.shimmer
import org.example.movique.theme.Accent
import org.example.movique.theme.TopBarHeight
import org.example.movique.theme.lightCardShadow
import org.example.movique.ui.components.hero.heroPoster
import org.example.movique.ui.components.hero.heroPosterKey
import org.example.movique.ui.components.loader.MoviqueLoader
import org.example.movique.ui.components.mediadetailssection.backdropOverlayBrush
import org.example.movique.ui.components.loader.MoviquePullToRefresh
import org.example.movique.ui.components.topbar.BackTopBar
import org.example.movique.ui.components.topbar.TabbedBackTopBar
import org.example.movique.viewmodel.FranchiseSearch
import org.example.movique.viewmodel.FranchiseState
import org.example.movique.viewmodel.FranchiseViewModel
import org.example.movique.viewmodel.FranchisesViewModel
import org.koin.compose.viewmodel.koinViewModel

private val ScreenPadding = 16.dp
private val CardGap = 8.dp
private val SectionGap = 28.dp
private val CardRadius = 16.dp
private val CardShape = RoundedCornerShape(CardRadius)
private val PosterRadius = 12.dp
private val PosterShape = RoundedCornerShape(PosterRadius)
private val PosterWidth = 64.dp

@Composable
private fun Modifier.appCard(): Modifier = this
	.lightCardShadow(CardShape)
	.clip(CardShape)
	.background(MaterialTheme.colorScheme.surfaceContainer)
	.border(0.5.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f), CardShape)

/** A TMDB image URL. [size] only hints the shape (wide: "w780"); the loader picks the real size per slot. */
private fun image(path: String?, size: String = "w500") = path?.let { "https://image.tmdb.org/t/p/$size$it" }

// ---------------------------------------------------------------------------------------------
// Franchises: yours, search, and a hand-picked shelf
// ---------------------------------------------------------------------------------------------

/** The Franchises screen's two tabs. */
private enum class FranchiseTab(val title: String) { EXPLORE("Explore"), YOURS("Yours") }

private fun FranchiseTab.icon(selected: Boolean): ImageVector = when (this) {
	FranchiseTab.YOURS -> if (selected) Icons.Rounded.VideoLibrary else Icons.Outlined.VideoLibrary
	FranchiseTab.EXPLORE -> if (selected) Icons.Rounded.Explore else Icons.Outlined.Explore
}

/**
 * Franchises, in two tabs under one header (like My Library): **Explore**, a shelf of franchises
 * to browse by genre that keeps loading more; and **Yours**, the franchises the user has a movie
 * from, grouped by how far along they are. Search sits behind the top bar's icon and covers both.
 * Tapping a franchise opens its page.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FranchisesScreen(navController: NavHostController) {
	val viewModel = koinViewModel<FranchisesViewModel>()
	val state by viewModel.state.collectAsStateWithLifecycle()
	val query by viewModel.query.collectAsStateWithLifecycle()
	val search by viewModel.search.collectAsStateWithLifecycle()
	val shelf by viewModel.shelfProgress.collectAsStateWithLifecycle()
	val explore by viewModel.explore.collectAsStateWithLifecycle()
	val density = LocalDensity.current
	val scope = rememberCoroutineScope()
	val searchTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + TopBarHeight

	// Search lives behind the top bar's icon: open, the title turns into the search field.
	var searching by rememberSaveable { mutableStateOf(false) }
	fun closeSearch() {
		searching = false
		viewModel.setQuery("")
	}
	// Back (button or gesture) closes the search before it leaves the screen.
	NavigationBackHandler(
		state = rememberNavigationEventState(NavigationEventInfo.None),
		isBackEnabled = searching,
		onBackCompleted = ::closeSearch
	)

	val tabs = FranchiseTab.entries
	val pagerState = rememberPagerState { tabs.size }

	// Like My Library: the title row slides away with the finger, the tabs stay pinned. The pages
	// start where the header ends, kept at its expanded (largest) height so nothing shifts.
	var headerHeight by rememberSaveable { mutableStateOf(0f) } // kept across navigation, so a returning hero poster lands on the right card
	val topBarState = rememberTopAppBarState()
	val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior(topBarState)
	LaunchedEffect(pagerState.currentPage, searching) { topBarState.heightOffset = 0f }

	val mineState = rememberLazyListState()
	val exploreState = rememberLazyListState()
	val searchState = rememberLazyListState()
	// Near the end of the shelf: explore for more franchises (the view model ignores repeats).
	val nearEnd by remember {
		derivedStateOf {
			val info = exploreState.layoutInfo
			val last = info.visibleItemsInfo.lastOrNull()?.index ?: return@derivedStateOf false
			last >= info.totalItemsCount - 4
		}
	}
	LaunchedEffect(nearEnd, explore.cards.size, explore.genre, state.loading) {
		if (nearEnd && !state.loading) viewModel.loadMore()
	}

	// As many shelf columns as fit at a comfortable card width: 2 on phones, more on tablets,
	// unfolded foldables and landscape. Follows the window, so it adapts on rotate and resize.
	val windowWidth = with(density) { LocalWindowInfo.current.containerSize.width.toDp() }
	val shelfColumns = ((windowWidth - ScreenPadding * 2 + ShelfGap) / (ShelfMinCardWidth + ShelfGap)).toInt().coerceIn(2, 6)

	/** [origin] null: nothing on screen to fly into the page's poster. */
	fun open(id: Int, name: String, poster: String?, origin: String?) {
		navController.navigate(FranchiseScreen(id, name, poster, heroKey = origin?.let { franchiseHeroKey(it, id) }))
	}
	val headerSpace = Modifier.collapsingHeaderSpace(topBarState, { headerHeight }, extra = 12.dp)

	Box(Modifier.fillMaxSize().then(if (searching) Modifier else Modifier.nestedScroll(scrollBehavior.nestedScrollConnection))) {
		Scaffold {
			MoviquePullToRefresh(
				isRefreshing = state.refreshing,
				onRefresh = { viewModel.load(refresh = true) },
				topPx = { headerHeight + topBarState.heightOffset },
				enabled = !state.loading && !searching
			) {
				if (searching) {
					SearchPage(searchState, searchTop, query, search) { hit -> open(hit.id, hit.name, hit.posterPath, "search") }
				} else HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize(), key = { tabs[it].name }) { page ->
					when (tabs[page]) {
						FranchiseTab.YOURS -> YoursPage(
							state = state,
							listState = mineState,
							headerSpace = headerSpace,
							emptyTop = with(density) { headerHeight.toDp() },
							onExplore = { scope.launch { pagerState.animateScrollToPage(FranchiseTab.EXPLORE.ordinal) } },
							onOpen = { p -> open(p.franchise.id, p.franchise.name, p.franchise.posterPath, "mine") }
						)
						FranchiseTab.EXPLORE -> ExplorePage(
							explore = explore,
							shelf = shelf,
							listState = exploreState,
							headerSpace = headerSpace,
							shelfColumns = shelfColumns,
							onGenre = viewModel::setGenre,
							onNeed = viewModel::needShelf,
							onRetry = viewModel::loadMore,
							onOpen = { c -> open(c.id, c.name, c.posterPath, origin = null) }
						)
					}
				}
			}
		}

		val current = when {
			searching -> searchState
			pagerState.currentPage == FranchiseTab.YOURS.ordinal -> mineState
			else -> exploreState
		}
		ScrollToTopButton(
			visible = rememberScrolledFar(current),
			onClick = rememberScrollToTop {
				topBarState.heightOffset = 0f
				current.scrollToTop()
			}
		)

		// Top bar with the tabs under it (one surface). Searching, the tabs step aside.
		Column(
			Modifier
				.fillMaxWidth()
				.onSizeChanged { if (!searching) headerHeight = maxOf(headerHeight, it.height.toFloat()) }
				// Shaped background, not a clip: the tab indicator hangs half below the bar's edge.
				.background(
					Brush.verticalGradient(listOf(MaterialTheme.barColor, MaterialTheme.barColor.copy(0.9f))),
					shape = TopBarShape
				)
				.topBarRim(glowAt = if (searching) null else { { (pagerState.currentPage + pagerState.currentPageOffsetFraction + 0.5f) / tabs.size } })
		) {
			TabbedBackTopBar(
				title = "Franchises",
				onBack = { if (searching) closeSearch() else navController.goBack() },
				scrollBehavior = if (searching) null else scrollBehavior,
				titleContent = if (searching) {
					{ TopBarSearchField(query, viewModel::setQuery, "Search franchises") }
				} else null,
				actions = {
					if (searching) {
						if (query.isNotEmpty()) IconButton(onClick = { viewModel.setQuery("") }) {
							Icon(Icons.Rounded.Clear, contentDescription = "Clear search")
						}
					} else {
						IconButton(onClick = { searching = true }) {
							Icon(Icons.Rounded.Search, contentDescription = "Search franchises")
						}
					}
				}
			)
			if (!searching) {
				CollapsedTabsGap(topBarState)
				TwoToneTabRow(
					tabs = tabs.mapIndexed { index, tab -> TwoToneTab(tab.title, tab.icon(selected = pagerState.currentPage == index)) },
					selectedIndex = pagerState.currentPage,
					onSelect = { scope.launch { pagerState.animateScrollToPage(it) } },
					position = { pagerState.currentPage + pagerState.currentPageOffsetFraction }
				)
			}
		}
	}
}

/** Search results, under the plain (tab-less) top bar. */
@Composable
private fun SearchPage(listState: LazyListState, top: Dp, query: String, search: FranchiseSearch, onOpen: (FranchiseHit) -> Unit) {
	LazyColumn(
		state = listState,
		modifier = Modifier.fillMaxSize(),
		contentPadding = PaddingValues(top = top + 20.dp, bottom = noBarBottomSpace())
	) {
		when (search) {
			FranchiseSearch.Idle -> item(key = "hint") {
				CenterNote(if (query.isBlank()) "Search any franchise by name" else "Keep typing to search franchises")
			}
			FranchiseSearch.Loading -> item(key = "loading") {
				Box(Modifier.fillMaxWidth().padding(vertical = 40.dp), contentAlignment = Alignment.Center) { MoviqueLoader(size = 28.dp) }
			}
			FranchiseSearch.Failed -> item(key = "failed") { CenterNote("Couldn't search right now. Check your connection.") }
			is FranchiseSearch.Results -> if (search.hits.isEmpty()) {
				item(key = "none") { CenterNote("No franchises match \"${query.trim()}\"") }
			} else {
				items(search.hits, key = { "hit:${it.id}" }, contentType = { "hit" }) { hit ->
					SearchHitRow(hit, Modifier.padding(horizontal = ScreenPadding).padding(bottom = CardGap)) { onOpen(hit) }
				}
			}
		}
	}
}

/** The Yours tab's groups, one chip each. */
private enum class MineGroup(val label: String) { IN_PROGRESS("In progress"), NOT_STARTED("Not started"), FINISHED("Finished") }

/**
 * The user's franchises, one group at a time, picked with chips (with counts): in progress, not
 * started yet, finished. Opens on the first group that has any. Empty: a friendly note with a
 * way into Explore.
 */
@Composable
private fun YoursPage(
	state: FranchisesState,
	listState: LazyListState,
	headerSpace: Modifier,
	emptyTop: Dp,
	onExplore: () -> Unit,
	onOpen: (FranchiseProgress) -> Unit
) {
	if (!state.loading && state.mine.isEmpty()) {
		LibraryEmptyState(
			icon = Icons.Outlined.VideoLibrary,
			title = "No franchises yet",
			message = "Save or watch a movie that's part of a series and its franchise shows up here, with your progress.",
			onBrowse = onExplore,
			browseLabel = "Explore franchises",
			browseIcon = Icons.Rounded.Explore,
			modifier = Modifier.padding(top = emptyTop)
		)
		return
	}
	val groups = remember(state.mine) {
		mapOf(
			MineGroup.IN_PROGRESS to state.mine.filter { it.started && !it.complete },
			MineGroup.NOT_STARTED to state.mine.filter { !it.started },
			MineGroup.FINISHED to state.mine.filter { it.complete }
		)
	}
	var picked by rememberSaveable { mutableStateOf<MineGroup?>(null) }
	val selected = picked ?: MineGroup.entries.firstOrNull { groups.getValue(it).isNotEmpty() } ?: MineGroup.IN_PROGRESS
	val shown = groups.getValue(selected)
	val dotOf = mapOf(MineGroup.IN_PROGRESS to Accent.gold, MineGroup.NOT_STARTED to MaterialTheme.colorScheme.onSurfaceVariant, MineGroup.FINISHED to Accent.teal)
	LazyColumn(
		state = listState,
		modifier = Modifier.fillMaxSize(),
		contentPadding = PaddingValues(bottom = noBarBottomSpace())
	) {
		item(key = "header-space", contentType = "space") { Spacer(headerSpace) }
		item(key = "groups", contentType = "chips") {
			Row(
				Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = ScreenPadding).padding(top = 2.dp, bottom = 14.dp),
				horizontalArrangement = Arrangement.spacedBy(8.dp)
			) {
				MineGroup.entries.forEach { g ->
					CountFilterChip(g.label, count = groups.getValue(g).size.takeIf { !state.loading }, dot = dotOf.getValue(g), selected = g == selected) { picked = g }
				}
			}
		}
		when {
			state.loading -> items(3, contentType = { "skeleton" }) { SkeletonRow() }
			shown.isEmpty() -> item(key = "group-empty:${selected.name}", contentType = "note") {
				CenterNote(
					when (selected) {
						MineGroup.IN_PROGRESS -> "Nothing in progress. Watch a film from one of your franchises to start it."
						MineGroup.NOT_STARTED -> "You've started every franchise you have."
						MineGroup.FINISHED -> "No finished franchises yet. Keep going!"
					}
				)
			}
			else -> items(shown, key = { "mine:${it.franchise.id}" }, contentType = { "mine" }) { p ->
				MyFranchiseRow(p, Modifier.animateItem().padding(horizontal = ScreenPadding).padding(bottom = CardGap)) { onOpen(p) }
			}
		}
		if (state.incomplete) item(key = "incomplete") {
			Text(
				"Some franchises couldn't load. Pull down to try again.",
				style = MaterialTheme.typography.bodySmall,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
				modifier = Modifier.padding(horizontal = ScreenPadding, vertical = 4.dp)
			)
		}
	}
}

/** Genre chips, then the shelf of franchise cards, which keeps loading more as you near its end. */
@Composable
private fun ExplorePage(
	explore: ExploreState,
	shelf: Map<Int, FranchiseProgress>,
	listState: LazyListState,
	headerSpace: Modifier,
	shelfColumns: Int,
	onGenre: (ExploreGenre) -> Unit,
	onNeed: (Int) -> Unit,
	onRetry: () -> Unit,
	onOpen: (CuratedFranchise) -> Unit
) {
	LazyColumn(
		state = listState,
		modifier = Modifier.fillMaxSize(),
		contentPadding = PaddingValues(bottom = noBarBottomSpace())
	) {
		item(key = "header-space", contentType = "space") { Spacer(headerSpace) }
		item(key = "genres", contentType = "genres") {
			Row(
				Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = ScreenPadding).padding(top = 2.dp, bottom = 14.dp),
				horizontalArrangement = Arrangement.spacedBy(8.dp)
			) {
				ExploreGenre.entries.forEach { g ->
					CountFilterChip(g.label, count = null, dot = null, selected = g == explore.genre) { onGenre(g) }
				}
			}
		}
		// A row of cards per list item, so rows recycle as you scroll. Loading, placeholder cards
		// finish the last row and add more below it (three rows for a genre's first cards).
		val shelfCards = if (!explore.loading) explore.cards else {
			val fill = (shelfColumns - explore.cards.size % shelfColumns) % shelfColumns + shelfColumns * (if (explore.cards.isEmpty()) 3 else 1)
			explore.cards + List(fill) { CuratedFranchise(id = -(it + 1), name = "", posterPath = null) }
		}
		items(shelfCards.chunked(shelfColumns), key = { "shelf:${explore.genre}:${it.first().id}" }, contentType = { "shelf" }) { row ->
			// Measured here, outside the row: the row sizes cards to the tallest one (intrinsics),
			// which a BoxWithConstraints inside a card can't take part in.
			BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = ScreenPadding).padding(bottom = ShelfGap)) {
				val cardWidth = (maxWidth - ShelfGap * (shelfColumns - 1)) / shelfColumns
				Row(
					Modifier.fillMaxWidth().height(IntrinsicSize.Max),
					horizontalArrangement = Arrangement.spacedBy(ShelfGap)
				) {
					row.forEach { c ->
						if (c.id > 0) LaunchedEffect(c.id) { onNeed(c.id) }
						ShelfCard(c, shelf[c.id], cardWidth, Modifier.weight(1f).fillMaxHeight()) {
							if (c.id > 0) onOpen(c)
						}
					}
					repeat(shelfColumns - row.size) { Spacer(Modifier.weight(1f)) }
				}
			}
		}
		when {
			explore.loading -> item(key = "explore-loading", contentType = "footer") {
				Column(
					Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 24.dp),
					horizontalAlignment = Alignment.CenterHorizontally,
					verticalArrangement = Arrangement.spacedBy(10.dp)
				) {
					MoviqueLoader(size = 28.dp)
					Text("Finding more franchises…", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
				}
			}
			explore.failed -> item(key = "explore-failed", contentType = "footer") {
				Column(
					Modifier.fillMaxWidth().padding(vertical = 20.dp),
					horizontalAlignment = Alignment.CenterHorizontally,
					verticalArrangement = Arrangement.spacedBy(10.dp)
				) {
					Text("Couldn't load more franchises.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
					CountFilterChip("Try again", count = null, dot = null, selected = true) { onRetry() }
				}
			}
			explore.end && explore.cards.isEmpty() -> item(key = "explore-none", contentType = "footer") {
				CenterNote("No ${explore.genre.label.lowercase()} franchises found")
			}
			explore.end -> item(key = "explore-end", contentType = "footer") {
				CenterNote("That's every franchise we could find")
			}
		}
	}
}

@Composable
private fun CenterNote(text: String) {
	Text(
		text,
		style = MaterialTheme.typography.bodyMedium,
		color = MaterialTheme.colorScheme.onSurfaceVariant,
		textAlign = TextAlign.Center,
		modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 40.dp)
	)
}

/** A franchise the user has a movie from: poster, name, progress bar, and what's next. */
@Composable
private fun MyFranchiseRow(p: FranchiseProgress, modifier: Modifier, onClick: () -> Unit) {
	val f = p.franchise
	Row(
		modifier
			.fillMaxWidth()
			.height(IntrinsicSize.Min)
			.appCard()
			.clickable(onClick = onClick)
	) {
		PosterBox(f.posterPath, f.name, Modifier.padding(6.dp).heroPoster(franchiseHeroKey("mine", f.id)).width(PosterWidth))
		Column(
			Modifier.weight(1f).fillMaxHeight().padding(vertical = 10.dp).padding(start = 8.dp, end = 12.dp)
		) {
			Text(f.name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
			Spacer(Modifier.height(4.dp))
			Text(
				when {
					p.complete -> "All ${p.total} watched"
					p.started -> "${p.watchedCount} of ${p.total} watched"
					else -> filmCount(p.total + p.upcoming.size)
				},
				style = MaterialTheme.typography.labelMedium,
				color = MaterialTheme.colorScheme.onSurfaceVariant
			)
			Spacer(Modifier.weight(1f).height(8.dp))
			ProgressBar(p.fraction, complete = p.complete)
			Spacer(Modifier.height(8.dp))
			val next = p.upNext
			Text(
				when {
					p.complete && p.upcoming.isNotEmpty() -> "Next film: ${p.upcoming.first().title}"
					p.complete -> "Finished"
					next != null && p.started -> "Up next: ${next.title}"
					next != null -> "Start with ${next.title}"
					else -> "Nothing out yet"
				},
				style = MaterialTheme.typography.labelSmall,
				color = if (p.complete) Accent.teal else MaterialTheme.colorScheme.onSurfaceVariant,
				maxLines = 1,
				overflow = TextOverflow.Ellipsis
			)
		}
	}
}

@Composable
private fun ProgressBar(fraction: Float, complete: Boolean, modifier: Modifier = Modifier) {
	val color = if (complete) Accent.teal else Accent.gold
	Box(
		modifier
			.fillMaxWidth()
			.height(6.dp)
			.clip(CircleShape)
			.background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f))
	) {
		if (fraction > 0f) Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).fillMaxHeight().clip(CircleShape).background(color))
	}
}

@Composable
private fun SearchHitRow(hit: FranchiseHit, modifier: Modifier, onClick: () -> Unit) {
	Row(
		modifier.fillMaxWidth().appCard().clickable(onClick = onClick),
		verticalAlignment = Alignment.CenterVertically
	) {
		PosterBox(hit.posterPath, hit.name, Modifier.padding(6.dp).heroPoster(franchiseHeroKey("search", hit.id)).width(48.dp))
		Text(
			hit.name,
			style = MaterialTheme.typography.titleSmall,
			color = MaterialTheme.colorScheme.onSurface,
			maxLines = 2,
			overflow = TextOverflow.Ellipsis,
			modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
		)
		Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(end = 12.dp))
	}
}

/** The narrowest a shelf card gets before a row drops a column. */
private val ShelfMinCardWidth = 165.dp
private val ShelfGap = 10.dp
private const val StackSlots = 4
private val StackInset = 10.dp // the posters' gap from the card's edge
private val StackRing = 1.5.dp
// The same corner as the app's posters; the image inside the ring sits concentric with it.
private val StackShape = RoundedCornerShape(PosterRadius)
private val StackImageShape = RoundedCornerShape(PosterRadius - StackRing)

/**
 * A shelf franchise, one column of the shelf (two on phones). The franchise's own artwork is a wide banner across
 * the top, so it never reads as one of the films; its films sit as a fanned row of small posters
 * along the banner's bottom edge ("+N" on the last when there are more). Name and years below.
 */
@Composable
private fun ShelfCard(c: CuratedFranchise, progress: FranchiseProgress?, cardWidth: Dp, modifier: Modifier, onClick: () -> Unit) {
	Column(
		modifier
			.appCard()
			.clickable(onClickLabel = "Open ${c.name}", onClick = onClick)
	) {
		BannerDeck(c, progress, cardWidth)
		Column(Modifier.padding(horizontal = 10.dp).padding(top = 8.dp, bottom = 10.dp)) {
			if (c.name.isEmpty()) ShimmerLine(MaterialTheme.typography.titleSmall, fraction = 0.7f)
			else Text(
				c.name,
				style = MaterialTheme.typography.titleSmall,
				fontWeight = FontWeight.SemiBold,
				color = MaterialTheme.colorScheme.onSurface,
				maxLines = 2,
				overflow = TextOverflow.Ellipsis
			)
			Spacer(Modifier.height(2.dp))
			if (progress == null) ShimmerLine(MaterialTheme.typography.labelSmall, fraction = 0.5f)
			else Text(
				filmMeta(progress),
				style = MaterialTheme.typography.labelSmall,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
				maxLines = 1,
				overflow = TextOverflow.Ellipsis
			)
			if (progress != null && progress.started) {
				Spacer(Modifier.height(8.dp))
				ProgressBar(progress.fraction, complete = progress.complete)
				Spacer(Modifier.height(4.dp))
				Text(
					if (progress.complete) "All ${progress.total} watched" else "${progress.watchedCount} of ${progress.total} watched",
					style = MaterialTheme.typography.labelSmall,
					fontWeight = FontWeight.SemiBold,
					color = if (progress.complete) Accent.teal else MaterialTheme.colorScheme.onSurface
				)
			}
		}
		// Cards in a row share the tallest one's height; the spare room goes at the bottom.
		Spacer(Modifier.weight(1f))
	}
}

/** "8 films · 2001–2011". */
private fun filmMeta(p: FranchiseProgress): String {
	val years = p.franchise.films.mapNotNull { it.releaseDate?.year }
	val span = years.takeIf { it.isNotEmpty() }?.let { if (it.min() == it.max()) "${it.min()}" else "${it.min()}–${it.max()}" }
	return listOfNotNull(filmCount(p.franchise.films.size), span).joinToString(" · ")
}

/**
 * The franchise banner (its wide backdrop; its poster if it has none) with the films fanned
 * across its bottom edge, first film in front. Up to [StackSlots] slots; with more films the
 * last slot is "+N". Sized from [width], the card's width. Grey slots while the films load.
 */
@Composable
private fun BannerDeck(c: CuratedFranchise, progress: FranchiseProgress?, width: Dp) {
	val franchise = progress?.franchise
	val films = franchise?.films
	val shown = when {
		films == null -> null
		films.size > StackSlots -> films.take(StackSlots - 1)
		else -> films
	}
	val extra = if (films != null && films.size > StackSlots) films.size - (StackSlots - 1) else 0
	val slots = if (films == null) StackSlots - 1 else shown!!.size + (if (extra > 0) 1 else 0)
	val surface = MaterialTheme.colorScheme.surfaceContainer

	val bannerHeight = width * 0.56f
	val inset = StackInset
	val filmWidth = width * 0.27f
	val filmHeight = filmWidth * 1.5f
	// Spread across the card, but always overlapping a little.
	val step = if (slots <= 1) 0.dp else minOf((width - inset * 2 - filmWidth) / (slots - 1), filmWidth * 0.78f)
	val rise = filmHeight * 0.6f // how much of each poster sits on the banner

	Box(Modifier.fillMaxWidth().height(bannerHeight + filmHeight - rise)) {
		Box(
			Modifier
				.fillMaxWidth()
				.height(bannerHeight)
				.clip(RoundedCornerShape(topStart = CardRadius, topEnd = CardRadius))
		) {
			ShimmerImage(
				model = franchise?.let { image(it.backdropPath ?: it.posterPath ?: c.posterPath, "w780") },
				waiting = franchise == null,
				contentDescription = null,
				modifier = Modifier.fillMaxSize()
			)
			// The details page's cinematic fade, ending fully in the card colour: no seam at the banner's edge.
			val fade = remember(surface) { backdropOverlayBrush(surface) }
			Box(Modifier.fillMaxSize().background(fade))
		}
		// Back to front: the last slot first, so each film sits on top of the one after it.
		for (i in slots - 1 downTo 0) {
			val film = shown?.getOrNull(i)
			Box(
				Modifier
					.offset(x = inset + step * i, y = bannerHeight - rise)
					.width(filmWidth)
					.height(filmHeight)
					.lightCardShadow(StackShape)
					.clip(StackShape)
					.background(surface)
					.padding(StackRing)
					.clip(StackImageShape)
					.background(surface)
			) {
				when {
					film != null -> {
						ShimmerImage(image(film.posterPath, "w185"), waiting = false, contentDescription = film.title, modifier = Modifier.fillMaxSize())
						if (progress?.watchedIds?.contains(film.id) == true) {
							Box(
								Modifier.align(Alignment.BottomEnd).padding(3.dp).size(13.dp).background(Accent.teal, CircleShape),
								contentAlignment = Alignment.Center
							) {
								Icon(Icons.Rounded.Check, contentDescription = "Watched", tint = Color.White, modifier = Modifier.size(9.dp))
							}
						}
					}
					extra > 0 && i == slots - 1 -> {
						Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) {
							Text(
								"+$extra",
								style = MaterialTheme.typography.labelMedium,
								fontWeight = FontWeight.Bold,
								color = MaterialTheme.colorScheme.onPrimary,
								textAlign = TextAlign.Center,
								maxLines = 1
							)
						}
					}
					else -> Box(Modifier.fillMaxSize().shimmer())
				}
			}
		}
	}
}

@Composable
private fun PosterBox(path: String?, description: String, modifier: Modifier) {
	Box(
		modifier
			.aspectRatio(2f / 3f)
			.background(MaterialTheme.colorScheme.surfaceVariant, PosterShape)
			.clip(PosterShape)
	) {
		// Inexact: a copy already in memory at another size (the tile it flies from) is shown at once,
		// so the hero poster never flies in as an empty box.
		AsyncImage(
			model = ImageRequest.Builder(LocalPlatformContext.current).data(image(path)).precision(Precision.INEXACT).build(),
			contentDescription = description,
			contentScale = ContentScale.Crop,
			modifier = Modifier.fillMaxSize()
		)
	}
}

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
		Column(Modifier.weight(1f).padding(vertical = 10.dp).padding(start = 8.dp, end = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
			Box(Modifier.fillMaxWidth(0.6f).height(14.dp).shimmer(CircleShape))
			Box(Modifier.fillMaxWidth(0.35f).height(10.dp).shimmer(CircleShape))
			Spacer(Modifier.height(16.dp))
			Box(Modifier.fillMaxWidth().height(6.dp).shimmer(CircleShape))
		}
	}
}

private fun franchiseHeroKey(origin: String, id: Int) = heroPosterKey("franchises-$origin", "collection", id)

private fun filmCount(n: Int) = if (n == 1) "1 film" else "$n films"

// ---------------------------------------------------------------------------------------------
// One franchise
// ---------------------------------------------------------------------------------------------

/**
 * A franchise's page: poster and name, progress, what to watch next, then every film in release
 * order with a tick on the ones watched. Tapping a film opens its details.
 */
@Composable
fun FranchiseScreen(navController: NavHostController, id: Int, name: String, posterPath: String?, heroKey: String?) {
	val viewModel = koinViewModel<FranchiseViewModel>()
	val state by viewModel.state.collectAsStateWithLifecycle()
	LaunchedEffect(id) { viewModel.load(id) }
	val density = LocalDensity.current
	// The middle of the bar that slides in: it does so once the title's middle reaches it, as on a
	// title's details page.
	val barCenterPx = with(density) { (WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + TopBarHeight / 2).toPx() }
	val loaded = (state as? FranchiseState.Loaded)?.progress

	fun openFilm(film: FranchiseFilm) {
		navController.navigate(
			MediaDetailsScreen(film.id, MediaType.MOVIE, film.posterPath, film.backdropPath, heroKey = heroPosterKey("franchise-$id", MediaType.MOVIE, film.id))
		)
	}

	val filmsState = rememberLazyListState()
	var titleCenterPx by remember { mutableStateOf(Float.POSITIVE_INFINITY) } // in window co-ordinates
	var showTopBar by remember { mutableStateOf(false) }
	LaunchedEffect(filmsState) {
		snapshotFlow {
			val scrolled = filmsState.firstVisibleItemIndex > 0 || filmsState.firstVisibleItemScrollOffset > 0
			// Scrolled out of the list (hero recycled): the title is long gone above the bar.
			filmsState.firstVisibleItemIndex > 0 ||
				// Only once scrolled: while the page lays out the title can briefly report 0.
				(scrolled && titleCenterPx.isFinite() && titleCenterPx <= barCenterPx)
		}
			.distinctUntilChanged()
			.collect { showTopBar = it }
	}

	Box(Modifier.fillMaxSize()) {
		Scaffold {
			LazyColumn(
				state = filmsState,
				modifier = Modifier.fillMaxSize(),
				contentPadding = PaddingValues(bottom = noBarBottomSpace())
			) {
				item(key = "hero", contentType = "hero") {
					FranchiseHero(
						p = loaded,
						name = name,
						posterPath = posterPath,
						heroKey = heroKey,
						parallax = { if (filmsState.firstVisibleItemIndex == 0) filmsState.firstVisibleItemScrollOffset * 0.45f else 0f },
						onTitleCenter = { titleCenterPx = it }
					)
				}
				when (val s = state) {
					FranchiseState.Loading -> item(key = "loading") {
						Box(Modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) { MoviqueLoader(size = 28.dp) }
					}
					FranchiseState.Failed -> item(key = "failed") {
						Column(Modifier.fillMaxWidth().padding(vertical = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
							Text("Couldn't load this franchise.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
							Spacer(Modifier.height(12.dp))
							Text(
								"Try again",
								style = MaterialTheme.typography.labelLarge,
								color = MaterialTheme.colorScheme.primary,
								modifier = Modifier.clip(CircleShape).clickable { viewModel.load(id, retry = true) }.padding(horizontal = 16.dp, vertical = 8.dp)
							)
						}
					}
					is FranchiseState.Loaded -> {
						val p = s.progress
						item(key = "stats", contentType = "stats") {
							StatTiles(p, Modifier.padding(horizontal = ScreenPadding).padding(top = 20.dp))
						}
						p.franchise.overview?.takeIf { it.isNotBlank() }?.let { overview ->
							item(key = "overview", contentType = "overview") {
								ExpandableOverview(overview, Modifier.padding(top = 18.dp), textPadding = ScreenPadding)
							}
						}
						val next = p.upNext
						if (next != null) item(key = "next", contentType = "next") {
							UpNextCard(next, started = p.started, Modifier.padding(horizontal = ScreenPadding).padding(top = 22.dp)) { openFilm(next) }
						}
						item(key = "films-header", contentType = "header") {
							SectionHeader("Films", subtitle = "in release order", top = 26.dp)
						}
						val films = p.franchise.films
						itemsIndexed(films, key = { _, f -> "film:${f.id}" }, contentType = { _, _ -> "film" }) { index, film ->
							FilmRow(
								index + 1, film, watched = film.id in p.watchedIds, today = p.today, franchiseId = id,
								upNext = film.id == next?.id,
								rail = Rail(
									first = index == 0,
									last = index == films.lastIndex,
									prevWatched = films.getOrNull(index - 1)?.id in p.watchedIds,
									nextWatched = films.getOrNull(index + 1)?.id in p.watchedIds,
									nextUpNext = films.getOrNull(index + 1)?.id == next?.id,
									nextOut = films.getOrNull(index + 1)?.isOut(p.today) ?: true
								),
								modifier = Modifier.padding(horizontal = ScreenPadding)
							) { openFilm(film) }
						}
					}
				}
			}
		}
		ScrollToTopButton(
			visible = rememberScrolledFar(filmsState, threshold = 6),
			onClick = rememberScrollToTop { filmsState.scrollToTop() }
		)
		// Over the hero, just a floating Back; the full bar with the title slides in over it.
		FloatingBackBar(onBack = { navController.goBack() })
		RevealTitleBar(visible = showTopBar, title = loaded?.franchise?.name ?: name, onBack = { navController.goBack() })
	}
}

/**
 * The franchise's backdrop, full width behind the status bar, drifting slower than the page
 * ([parallax]) and fading into it. The poster (which flies in from the tapped tile) overlaps
 * its bottom edge, with the name and film count beside it.
 */
@Composable
private fun FranchiseHero(
	p: FranchiseProgress?,
	name: String,
	posterPath: String?,
	heroKey: String?,
	parallax: () -> Float,
	onTitleCenter: (Float) -> Unit
) {
	val franchise = p?.franchise
	val backdrop = franchise?.let { f -> f.backdropPath ?: f.films.firstNotNullOfOrNull { it.backdropPath } }
	BackdropHero(
		backdropUrl = image(backdrop, "w1280"),
		waiting = franchise == null,
		title = franchise?.name ?: name,
		parallax = parallax,
		onTitleCenter = onTitleCenter,
		image = {
			PosterBox(
				franchise?.posterPath ?: posterPath, name,
				Modifier.width(112.dp).lightCardShadow(PosterShape).then(if (heroKey != null) Modifier.heroPoster(heroKey) else Modifier)
			)
		}
	) {
		if (franchise != null) {
			Text(
				filmCount(franchise.films.size) + (p.upcoming.size.takeIf { it > 0 }?.let { "  •  $it coming" } ?: ""),
				style = MaterialTheme.typography.labelLarge,
				color = MaterialTheme.colorScheme.tertiary.copy(0.8f)
			)
		}
	}
}

/** Three small tiles: how far along (a ring), the years the series spans, and its average rating. */
@Composable
private fun StatTiles(p: FranchiseProgress, modifier: Modifier) {
	val years = p.franchise.films.mapNotNull { it.releaseDate?.year }
	val span = years.takeIf { it.isNotEmpty() }?.let { if (it.min() == it.max()) "${it.min()}" else "${it.min()}–${it.max()}" }
	val ratings = p.released.mapNotNull { it.voteAverage?.takeIf { v -> v > 0 } }
	val rating = ratings.takeIf { it.isNotEmpty() }?.average()
	Row(modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
		StatTile(Modifier.weight(1f)) {
			ProgressRing(p.fraction, complete = p.complete, Modifier.size(StatIconSize))
			Spacer(Modifier.height(8.dp))
			StatValue(if (p.total == 0) "–" else "${p.watchedCount}/${p.total}")
			StatLabel(if (p.complete) "all watched" else "watched")
		}
		StatTile(Modifier.weight(1f)) {
			StatIcon(Icons.Rounded.CalendarMonth)
			Spacer(Modifier.height(8.dp))
			StatValue(span ?: "TBA")
			StatLabel(if (years.size > 1 && years.min() != years.max()) "${years.max() - years.min() + 1} years" else "release")
		}
		StatTile(Modifier.weight(1f)) {
			StatIcon(Icons.Rounded.Star, tint = Accent.gold)
			Spacer(Modifier.height(8.dp))
			StatValue(rating?.let { ((it * 10).roundToInt() / 10.0).toString() } ?: "–")
			StatLabel("avg rating")
		}
	}
}

@Composable
private fun StatTile(modifier: Modifier, content: @Composable ColumnScope.() -> Unit) {
	Column(
		modifier.fillMaxHeight().appCard().padding(horizontal = 12.dp, vertical = 12.dp),
		content = content
	)
}

private val StatIconSize = 34.dp

/**
 * The disc behind a tile's icon. Clearly visible, so its edge (not the smaller icon inside it)
 * is what lines up with the value and label below: a faint one read as an indented icon.
 */
@Composable
private fun statDisc() = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.11f)

@Composable
private fun StatIcon(icon: ImageVector, tint: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
	Box(
		Modifier.size(StatIconSize).background(statDisc(), CircleShape),
		contentAlignment = Alignment.Center
	) {
		Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
	}
}

@Composable
private fun StatValue(text: String) {
	// Shrinks a little rather than cutting off a long one, e.g. "2000–2025" in a narrow tile.
	val style = MaterialTheme.typography.titleMedium
	BasicText(
		text,
		style = style.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface),
		maxLines = 1,
		autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = style.fontSize)
	)
}

@Composable
private fun StatLabel(text: String) {
	Text(text, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
}

/**
 * How far along, in the same disc as the other tiles' icons: an eye (watched) in the middle and
 * the progress around the disc's edge, gold while in progress; teal with a check once complete.
 * Sweeps in when shown.
 */
@Composable
private fun ProgressRing(fraction: Float, complete: Boolean, modifier: Modifier) {
	val color = if (complete) Accent.teal else Accent.gold
	val disc = statDisc()
	var shown by remember { mutableStateOf(false) }
	LaunchedEffect(Unit) { shown = true }
	val sweep by animateFloatAsState(if (shown) fraction.coerceIn(0f, 1f) else 0f, tween(900, easing = FastOutSlowInEasing), label = "ring")
	Box(modifier.background(disc, CircleShape), contentAlignment = Alignment.Center) {
		Canvas(Modifier.fillMaxSize()) {
			val stroke = 3.dp.toPx()
			val inset = stroke / 2
			val arc = Size(size.width - stroke, size.height - stroke)
			if (sweep > 0f) drawArc(color, -90f, 360f * sweep, false, Offset(inset, inset), arc, style = Stroke(stroke, cap = StrokeCap.Round))
		}
		Icon(
			if (complete) Icons.Rounded.Check else Icons.Rounded.Visibility,
			contentDescription = null,
			tint = if (complete) color else MaterialTheme.colorScheme.onSurfaceVariant,
			modifier = Modifier.size(18.dp)
		)
	}
}

/** The film to watch next, as a wide backdrop card. */
@Composable
private fun UpNextCard(film: FranchiseFilm, started: Boolean, modifier: Modifier, onClick: () -> Unit) {
	Box(
		modifier
			.fillMaxWidth()
			.aspectRatio(16f / 8f)
			.appCard()
			.clickable(onClick = onClick)
	) {
		AsyncImage(
			model = image(film.backdropPath ?: film.posterPath, "w780"),
			contentDescription = film.title,
			contentScale = ContentScale.Crop,
			modifier = Modifier.fillMaxSize()
		)
		Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.35f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.85f))))
		Row(
			Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(14.dp),
			verticalAlignment = Alignment.CenterVertically
		) {
			Column(Modifier.weight(1f)) {
				Text(
					if (started) "UP NEXT" else "START HERE",
					style = MaterialTheme.typography.labelSmall,
					fontWeight = FontWeight.Bold,
					color = Color(0xFFE8C060)
				)
				Spacer(Modifier.height(2.dp))
				Text(film.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
				film.releaseDate?.let { Text("${it.year}", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.75f)) }
			}
			Box(
				Modifier.size(40.dp).background(Color.White.copy(alpha = 0.92f), CircleShape),
				contentAlignment = Alignment.Center
			) {
				Icon(Icons.Rounded.ChevronRight, contentDescription = "View ${film.title}", tint = Color.Black, modifier = Modifier.size(26.dp))
			}
		}
	}
}

/** Where a film sits on the timeline, so its line joins the ones above and below. */
private data class Rail(
	val first: Boolean,
	val last: Boolean,
	val prevWatched: Boolean,
	val nextWatched: Boolean,
	/** The film below is the one to watch next: the line runs on towards it in gold. */
	val nextUpNext: Boolean,
	/** The film below is out: if not, the line towards it is dashed, like its ring. */
	val nextOut: Boolean
)

private val RailWidth = 28.dp
private val RailGap = 12.dp
private val RailLine = 3.dp

/**
 * One film: its mark on the timeline to the left of the card, then the card with its poster,
 * year and rating. The timeline reads as progress: teal through the films watched, turning gold
 * into the one to watch next (which glows), plain ahead, dashed towards films not out yet.
 */
@Composable
private fun FilmRow(
	number: Int,
	film: FranchiseFilm,
	watched: Boolean,
	upNext: Boolean,
	today: LocalDate,
	franchiseId: Int,
	rail: Rail,
	modifier: Modifier,
	onClick: () -> Unit
) {
	val out = film.isOut(today)
	val idle = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
	val done = Accent.teal
	val gold = Accent.gold
	Row(modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
		// The rail runs the row's full height, the gap below the card included, so it meets the next one.
		Box(
			Modifier
				.width(RailWidth)
				.fillMaxHeight()
				.drawBehind {
					val line = RailLine.toPx()
					val x = size.width / 2
					val mid = (size.height - CardGap.toPx()) / 2
					val dash = PathEffect.dashPathEffect(floatArrayOf(line * 1.6f, line * 1.8f))
					// Square ends: segments of two rows meet edge to edge (round ones would overlap
					// and, the line being translucent, leave a darker dot at every join).
					// Above the mark: teal between watched films; teal turning gold into the next one.
					if (!rail.first) {
						val top = Offset(x, 0f)
						val end = Offset(x, mid)
						when {
							upNext && rail.prevWatched -> drawLine(Brush.verticalGradient(listOf(done, gold), 0f, mid), top, end, line)
							watched && rail.prevWatched -> drawLine(done, top, end, line)
							else -> drawLine(idle, top, end, line, pathEffect = if (out) null else dash)
						}
					}
					// Below it, towards the next film.
					if (!rail.last) {
						val start = Offset(x, mid)
						val bottom = Offset(x, size.height)
						when {
							watched && (rail.nextWatched || rail.nextUpNext) -> drawLine(done, start, bottom, line)
							else -> drawLine(idle, start, bottom, line, pathEffect = if (rail.nextOut) null else dash)
						}
					}
				}
				.padding(bottom = CardGap),
			contentAlignment = Alignment.Center
		) {
			RailMark(number, watched = watched, upNext = upNext, out = out)
		}
		Spacer(Modifier.width(RailGap))
		FilmCard(film, out, franchiseId, Modifier.weight(1f).padding(bottom = CardGap), onClick)
	}
}

/**
 * A film's card: poster, title, year and rating (or when it's coming), and the start of its
 * overview, so the card is full of the film rather than empty space.
 */
@Composable
private fun FilmCard(film: FranchiseFilm, out: Boolean, franchiseId: Int, modifier: Modifier, onClick: () -> Unit) {
	Row(
		modifier.fillMaxWidth().height(IntrinsicSize.Min).appCard().clickable(onClick = onClick),
		verticalAlignment = Alignment.CenterVertically
	) {
		// Favorite / Watchlist / Watched on the poster, as on the app's media cards.
		Box(Modifier.padding(6.dp)) {
			PosterBox(
				film.posterPath, film.title,
				Modifier.heroPoster(heroPosterKey("franchise-$franchiseId", MediaType.MOVIE, film.id)).width(FilmPosterWidth)
			)
			LibraryStatusBadges(
				saved = LocalLibraryStatus.current[libraryKey(film.id, MediaType.MOVIE)],
				modifier = Modifier.align(Alignment.BottomStart).padding(4.dp),
				compact = true
			)
		}
		Column(
			Modifier.weight(1f).padding(start = 6.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
			verticalArrangement = Arrangement.Center
		) {
			Text(film.title, style = MaterialTheme.typography.mediaCardTitle, color = MaterialTheme.colorScheme.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
			Spacer(Modifier.height(3.dp))
			Row(verticalAlignment = Alignment.CenterVertically) {
				Text(
					when {
						film.releaseDate == null -> "Announced"
						out -> "${film.releaseDate.year}"
						else -> "Coming ${film.releaseDate.year}"
					},
					style = MaterialTheme.typography.labelMedium,
					fontWeight = if (out) null else FontWeight.SemiBold,
					color = if (out) MaterialTheme.colorScheme.onSurfaceVariant else Accent.teal
				)
				val rating = film.voteAverage?.takeIf { out && it > 0 }
				if (rating != null) {
					Text("  •  ", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
					Icon(Icons.Rounded.Star, contentDescription = null, tint = Accent.gold, modifier = Modifier.size(13.dp))
					Spacer(Modifier.width(3.dp))
					Text(((rating * 10).toInt() / 10.0).toString(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
				}
			}
			film.overview?.takeIf { it.isNotBlank() }?.let {
				Spacer(Modifier.height(5.dp))
				Text(
					it,
					style = MaterialTheme.typography.bodySmall,
					color = MaterialTheme.colorScheme.onSurfaceVariant,
					maxLines = 2,
					overflow = TextOverflow.Ellipsis
				)
			}
		}
	}
}

private val FilmPosterWidth = 58.dp

/**
 * A film's mark on the timeline: a teal check once watched; the next one to watch glowing gold
 * with its number; the rest a filled disc with their number. Films not out yet get a dashed ring.
 */
@Composable
private fun RailMark(number: Int, watched: Boolean, upNext: Boolean, out: Boolean) {
	val numberStyle = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
	when {
		watched -> Box(
			Modifier.size(RailWidth).background(Accent.teal, CircleShape).semantics { contentDescription = "Film $number, watched" },
			contentAlignment = Alignment.Center
		) {
			Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.surface, modifier = Modifier.size(18.dp))
		}
		upNext -> {
			val gold = Accent.gold
			Box(
				Modifier
					.size(RailWidth)
					// A soft halo around it: this is where you are in the series.
					.drawBehind { drawCircle(gold.copy(alpha = 0.16f), radius = size.minDimension / 2 + 5.dp.toPx()) }
					.background(MaterialTheme.colorScheme.surfaceContainerHigh, CircleShape)
					.border(2.dp, gold, CircleShape)
					.semantics { contentDescription = "Film $number, up next" },
				contentAlignment = Alignment.Center
			) {
				Text("$number", style = numberStyle, color = gold)
			}
		}
		else -> {
			val ring = MaterialTheme.colorScheme.onSurface.copy(alpha = if (out) 0.16f else 0.22f)
			Box(
				Modifier
					.size(RailWidth)
					// Filled, so the line doesn't run through it.
					.background(if (out) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.background, CircleShape)
					.then(
						if (out) Modifier.border(1.dp, ring, CircleShape)
						else Modifier.drawBehind {
							val w = 1.5.dp.toPx()
							drawCircle(
								ring, radius = (size.minDimension - w) / 2,
								style = Stroke(w, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 2.5.dp.toPx())))
							)
						}
					)
					.semantics { contentDescription = if (out) "Film $number, not watched" else "Film $number, not out yet" },
				contentAlignment = Alignment.Center
			) {
				Text(
					"$number",
					style = numberStyle,
					color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (out) 0.8f else 0.4f)
				)
			}
		}
	}
}

/** The search field that takes the top bar's title place; focused (keyboard up) as it opens. */
@Composable
private fun TopBarSearchField(query: String, onQueryChange: (String) -> Unit, placeholder: String) {
	val focus = remember { FocusRequester() }
	val keyboard = LocalSoftwareKeyboardController.current
	LaunchedEffect(Unit) { focus.requestFocus() }
	BasicTextField(
		value = query,
		onValueChange = onQueryChange,
		modifier = Modifier.fillMaxWidth().focusRequester(focus),
		textStyle = MaterialTheme.typography.titleMedium.copy(color = MaterialTheme.colorScheme.onSurface),
		singleLine = true,
		cursorBrush = SolidColor(MaterialTheme.colorScheme.onSurface),
		keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
		keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
		decorationBox = { field ->
			Box(contentAlignment = Alignment.CenterStart) {
				if (query.isEmpty()) Text(
					placeholder,
					style = MaterialTheme.typography.titleMedium,
					color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
				)
				field()
			}
		}
	)
}
