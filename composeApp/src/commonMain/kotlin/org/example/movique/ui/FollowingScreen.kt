package org.example.movique.ui

import org.example.movique.util.tools.goBack

import org.example.movique.ui.components.bottombar.noBarBottomSpace
import org.example.movique.ui.components.topbar.topBarRim
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import coil3.compose.AsyncImage
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import org.example.movique.MediaDetailsScreen
import org.example.movique.PersonScreen
import org.example.movique.SearchScreen
import org.example.movique.data.local.FollowedPerson
import org.example.movique.recommendation.FollowRelease
import org.example.movique.recommendation.Person
import org.example.movique.theme.TopBarShape
import org.example.movique.theme.barColor
import org.example.movique.ui.components.cardshimmer.shimmer
import org.example.movique.ui.components.hero.heroPosterKey
import org.example.movique.ui.components.library.LibraryEmptyState
import org.example.movique.ui.components.loader.MoviquePullToRefresh
import org.example.movique.ui.components.scrolltotop.ScrollToTopButton
import org.example.movique.ui.components.scrolltotop.rememberScrollToTop
import org.example.movique.ui.components.scrolltotop.rememberScrolledFar
import org.example.movique.ui.components.scrolltotop.scrollToTop
import org.example.movique.ui.components.tab.TwoToneTab
import org.example.movique.ui.components.tab.TwoToneTabRow
import org.example.movique.ui.components.text.SectionHeader
import org.example.movique.ui.components.topbar.CollapsedTabsGap
import org.example.movique.ui.components.topbar.TabbedBackTopBar
import org.example.movique.ui.components.topbar.collapsingHeaderSpace
import org.example.movique.viewmodel.FollowFeedState
import org.example.movique.viewmodel.FollowingViewModel
import org.koin.compose.viewmodel.koinViewModel
import kotlin.time.Clock

private enum class FollowingTab(val title: String) { RELEASES("Releases"), PEOPLE("People") }

private fun FollowingTab.icon(selected: Boolean) = when (this) {
	FollowingTab.RELEASES -> if (selected) Icons.Rounded.Event else Icons.Outlined.Event
	FollowingTab.PEOPLE -> if (selected) Icons.Rounded.Group else Icons.Outlined.Group
}

private val ScreenPadding = 16.dp

/**
 * The actors and directors the user follows, in two tabs under one header (like My Library):
 * **Releases**, what they have coming up and what came out lately; and **People**, the people
 * themselves. People are followed from their page (a title's cast or crew).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FollowingScreen(navController: NavHostController) {
	val viewModel = koinViewModel<FollowingViewModel>()
	val followed by viewModel.followed.collectAsStateWithLifecycle()
	val feed by viewModel.feed.collectAsStateWithLifecycle()
	val refreshing by viewModel.refreshing.collectAsStateWithLifecycle()
	val density = LocalDensity.current
	val scope = rememberCoroutineScope()

	val tabs = FollowingTab.entries
	val pagerState = rememberPagerState { tabs.size }
	var headerHeight by rememberSaveable { mutableStateOf(0f) }
	val topBarState = rememberTopAppBarState()
	val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior(topBarState)
	LaunchedEffect(pagerState.currentPage) { topBarState.heightOffset = 0f }
	val headerSpace = Modifier.collapsingHeaderSpace(topBarState, { headerHeight }, extra = 12.dp)
	val emptyTop = with(density) { headerHeight.toDp() }

	val releasesState = rememberLazyListState()
	val peopleState = rememberLazyListState()

	fun openPerson(p: FollowedPerson) = navController.navigate(PersonScreen(p.id, p.name, p.profilePath))
	val findPeople = { navController.navigate(SearchScreen) }

	Box(Modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection)) {
		Scaffold {
			MoviquePullToRefresh(
				isRefreshing = refreshing,
				onRefresh = viewModel::refresh,
				topPx = { headerHeight + topBarState.heightOffset },
				enabled = !followed.isNullOrEmpty()
			) {
				HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize(), key = { tabs[it].name }) { page ->
					when (tabs[page]) {
						FollowingTab.RELEASES -> ReleasesPage(
							followed = followed,
							feed = feed,
							listState = releasesState,
							headerSpace = headerSpace,
							emptyTop = emptyTop,
							onFind = findPeople,
							onOpen = { r ->
								val c = r.credit
								navController.navigate(
									MediaDetailsScreen(c.id, c.mediaType, c.posterPath, c.backdropPath, heroKey = heroPosterKey("person-0-following", c.mediaType, c.id))
								)
							}
						)
						FollowingTab.PEOPLE -> PeoplePage(
							followed = followed,
							listState = peopleState,
							headerSpace = headerSpace,
							emptyTop = emptyTop,
							onFind = findPeople,
							onOpen = ::openPerson
						)
					}
				}
			}
		}

		val current = if (pagerState.currentPage == FollowingTab.RELEASES.ordinal) releasesState else peopleState
		ScrollToTopButton(
			visible = rememberScrolledFar(current),
			onClick = rememberScrollToTop {
				topBarState.heightOffset = 0f
				current.scrollToTop()
			}
		)

		Column(
			Modifier
				.fillMaxWidth()
				.onSizeChanged { headerHeight = maxOf(headerHeight, it.height.toFloat()) }
				.background(
					Brush.verticalGradient(listOf(MaterialTheme.barColor, MaterialTheme.barColor.copy(0.9f))),
					shape = TopBarShape
				)
				.topBarRim(glowAt = { (pagerState.currentPage + pagerState.currentPageOffsetFraction + 0.5f) / tabs.size })
		) {
			TabbedBackTopBar(title = "Following", onBack = { navController.goBack() }, scrollBehavior = scrollBehavior)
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

@Composable
private fun NoOneFollowed(emptyTop: Dp, onFind: () -> Unit) {
	LibraryEmptyState(
		icon = Icons.Outlined.Group,
		title = "No one followed yet",
		message = "Open a title's cast or crew and follow the actors and directors you like. Their new and upcoming work shows up here and in Coming Soon.",
		onBrowse = onFind,
		browseLabel = "Find a title",
		browseIcon = Icons.Rounded.Search,
		modifier = Modifier.padding(top = emptyTop)
	)
}

@Composable
private fun ReleasesPage(
	followed: List<FollowedPerson>?,
	feed: FollowFeedState,
	listState: LazyListState,
	headerSpace: Modifier,
	emptyTop: Dp,
	onFind: () -> Unit,
	onOpen: (FollowRelease) -> Unit
) {
	if (followed != null && followed.isEmpty()) {
		NoOneFollowed(emptyTop, onFind)
		return
	}
	val today = remember { Clock.System.todayIn(TimeZone.currentSystemDefault()) }
	val releases = (feed as? FollowFeedState.Loaded)?.feed?.releases
	val upcoming = remember(releases) { releases.orEmpty().filter { it.credit.date!! > today }.sortedBy { it.credit.date } }
	val recent = remember(releases) { releases.orEmpty().filter { it.credit.date!! <= today } }
	LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
		item(key = "space") { Spacer(headerSpace) }
		when {
			releases == null -> items(6, key = { "skeleton$it" }) { SkeletonRow() }
			releases.isEmpty() -> item(key = "none") {
				Text(
					"Nothing new or coming up from the people you follow right now.",
					style = MaterialTheme.typography.bodyMedium,
					color = MaterialTheme.colorScheme.onSurfaceVariant,
					modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 40.dp)
				)
			}
			else -> {
				if (upcoming.isNotEmpty()) {
					item(key = "upcoming-header") { SectionHeader("Coming up", subtitle = "${upcoming.size}", top = 4.dp) }
					items(upcoming, key = { "u:${it.credit.mediaType}:${it.credit.id}" }) { r ->
						CreditRow(r.credit, 0, "following", today, Modifier.padding(horizontal = ScreenPadding), extra = r.people.joinToString(", ") { it.name }) { onOpen(r) }
					}
				}
				if (recent.isNotEmpty()) {
					item(key = "recent-header") { SectionHeader("Out lately", subtitle = "last 6 months", top = if (upcoming.isEmpty()) 4.dp else 24.dp) }
					items(recent, key = { "r:${it.credit.mediaType}:${it.credit.id}" }) { r ->
						CreditRow(r.credit, 0, "following", today, Modifier.padding(horizontal = ScreenPadding), extra = r.people.joinToString(", ") { it.name }) { onOpen(r) }
					}
				}
			}
		}
		item(key = "bottom") { Spacer(Modifier.height(noBarBottomSpace())) }
	}
}

@Composable
private fun PeoplePage(
	followed: List<FollowedPerson>?,
	listState: LazyListState,
	headerSpace: Modifier,
	emptyTop: Dp,
	onFind: () -> Unit,
	onOpen: (FollowedPerson) -> Unit
) {
	if (followed != null && followed.isEmpty()) {
		NoOneFollowed(emptyTop, onFind)
		return
	}
	LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
		item(key = "space") { Spacer(headerSpace) }
		items(followed.orEmpty(), key = { it.id }) { p -> PersonRow(p, Modifier.padding(horizontal = ScreenPadding)) { onOpen(p) } }
		item(key = "bottom") { Spacer(Modifier.height(noBarBottomSpace())) }
	}
}

@Composable
private fun PersonRow(p: FollowedPerson, modifier: Modifier, onClick: () -> Unit) {
	Row(
		modifier
			.fillMaxWidth()
			.clip(RoundedCornerShape(12.dp))
			.clickable(onClick = onClick)
			.padding(vertical = 8.dp),
		verticalAlignment = Alignment.CenterVertically
	) {
		Box(
			Modifier.size(52.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant),
			contentAlignment = Alignment.Center
		) {
			Icon(Icons.Rounded.Person, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(0.5f))
			AsyncImage(
				model = p.profilePath?.let { "https://image.tmdb.org/t/p/w185$it" },
				contentDescription = p.name,
				contentScale = ContentScale.Crop,
				modifier = Modifier.fillMaxSize()
			)
		}
		Spacer(Modifier.width(14.dp))
		Column(Modifier.weight(1f)) {
			Text(p.name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
			Spacer(Modifier.height(2.dp))
			Text(
				if (p.department == Person.Directing) "Director" else "Actor",
				style = MaterialTheme.typography.labelMedium,
				color = MaterialTheme.colorScheme.onSurfaceVariant
			)
		}
		Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
	}
}

@Composable
private fun SkeletonRow() {
	Row(Modifier.padding(horizontal = ScreenPadding, vertical = 6.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
		Box(Modifier.width(46.dp).height(69.dp).shimmer(RoundedCornerShape(8.dp)))
		Spacer(Modifier.width(12.dp))
		Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
			Box(Modifier.width(180.dp).height(14.dp).shimmer(CircleShape))
			Box(Modifier.width(120.dp).height(10.dp).shimmer(CircleShape))
		}
	}
}
