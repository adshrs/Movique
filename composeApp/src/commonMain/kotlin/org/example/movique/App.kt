@file:OptIn(ExperimentalMaterial3Api::class)

package org.example.movique

import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.border
import org.example.movique.ui.components.profile.rememberProfileName
import org.example.movique.ui.components.profile.UserAvatar
import org.example.movique.ui.components.bottombar.BottomBarTab
import org.example.movique.ui.components.bottombar.MoviqueBottomBar
import org.example.movique.ui.components.bottombar.LocalBottomBarVisible
import androidx.compose.ui.draw.clip
import org.example.movique.ui.components.icons.LibraryOutlined

import org.example.movique.ui.components.icons.LibraryFilled

import org.koin.compose.koinInject
import org.koin.core.qualifier.named
import org.example.movique.networking.DEBUG_BUILD
import coil3.compose.setSingletonImageLoaderFactory
import org.example.movique.util.moviqueImageLoader
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import org.example.movique.recommendation.RecommendationEngine

import org.example.movique.viewmodel.LibraryTabRequest

import org.example.movique.viewmodel.LibraryTab

import org.example.movique.ui.components.quickactions.QuickActionsHost

import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.CompositionLocalProvider
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraphBuilder
import org.example.movique.ui.components.hero.HERO_DURATION_MS
import org.example.movique.ui.components.hero.HeroEasing
import org.example.movique.ui.components.hero.LocalNavAnimatedVisibilityScope
import org.example.movique.ui.components.hero.LocalSharedTransitionScope

import org.example.movique.theme.barColor

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContent
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.WatchLater
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WatchLater
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.BottomAppBarDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DrawerState
import org.example.movique.ui.components.drawer.MoviqueDrawerSheet
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.example.movique.di.sharedModule
import org.example.movique.data.repository.ListSource
import org.example.movique.data.repository.DiscoverFilters
import org.example.movique.data.repository.MediaFeed
import androidx.compose.ui.tooling.preview.Preview
import org.example.movique.theme.MoviqueTheme
import org.example.movique.theme.thememode.ThemeMode
import org.example.movique.theme.thememode.ThemeRepository
import org.example.movique.ui.FavoritesScreen
import org.example.movique.ui.HomeScreen
import org.example.movique.ui.MediaDetailsScreen
import org.example.movique.ui.MediaListScreen
import org.example.movique.ui.ProfileScreen
import org.example.movique.ui.SearchScreen
import org.example.movique.ui.SettingsScreen
import org.example.movique.ui.AboutScreen
import org.example.movique.ui.RandomPickScreen
import org.example.movique.ui.YourTasteScreen
import org.example.movique.ui.ComingSoonScreen
import org.example.movique.ui.NotInterestedScreen
import org.example.movique.ui.FranchisesScreen
import org.example.movique.ui.FranchiseScreen
import org.example.movique.ui.FollowingScreen
import org.example.movique.ui.ActivityScreen
import org.example.movique.ui.PersonScreen
import org.example.movique.ui.SplashScreen
import org.koin.compose.getKoin
import org.koin.core.context.startKoin

@Composable
@Preview
fun MoviqueApp() {
	val repo: ThemeRepository = getKoin().get()// from Koin-Compose or getKoin().get()
	val themeFlow = remember { repo.observeTheme() }
	val theme by themeFlow.collectAsState(initial = ThemeMode.SYSTEM)

	// Images: a failed poster gets a fresh retry (see moviqueImageLoader); debug builds log failures.
	val debugBuild = koinInject<Boolean>(named(DEBUG_BUILD))
	setSingletonImageLoaderFactory { context -> moviqueImageLoader(context, debugBuild) }

	// Recommendation engine: background work only while the app is in the foreground.
	val engine = koinInject<RecommendationEngine>()
	val lifecycleOwner = LocalLifecycleOwner.current
	LaunchedEffect(lifecycleOwner) {
		lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) { engine.runWhileForeground() }
	}

	MoviqueTheme(theme) {
		val navController = rememberNavController()
		val currentBackStackEntry by navController.currentBackStackEntryAsState()
		val currentRoute = currentBackStackEntry?.destination?.route
		val isHomeScreen = currentRoute == HomeScreen::class.qualifiedName
		// The bottom bar belongs to the four tab screens only; every other screen goes without it.
		val showBottomBar = listOf(HomeScreen, SearchScreen, FavoritesScreen, ProfileScreen)
			.any { currentRoute == it::class.qualifiedName }
		val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
		val scope = rememberCoroutineScope()

		CompositionLocalProvider(LocalBottomBarVisible provides showBottomBar) {
		MoviqueAppContent(
			drawerState,
			isHomeScreen,
			showBottomBar,
			scope,
			navController,
			currentRoute
		)
		}
	}
}

@Composable
private fun MoviqueAppContent(
	drawerState: DrawerState,
	isHomeScreen: Boolean,
	showBottomBar: Boolean,
	scope: CoroutineScope,
	navController: NavHostController,
	currentRoute: String?
) {

	// Quick actions popup (card "+" button) sits over everything, bottom bar included.
	QuickActionsHost {
		ModalNavigationDrawer(
			drawerState = drawerState,
			gesturesEnabled = isHomeScreen, // Enable drawer gestures only on Home screen
			drawerContent = {
				MoviqueDrawerSheet(scope, drawerState, navController, currentRoute)
			}
		) {
			Box(
				modifier = Modifier.fillMaxSize()
			) {
				SharedTransitionLayout(Modifier.fillMaxSize()) {
					CompositionLocalProvider(LocalSharedTransitionScope provides this) {
						NavHost(
							navController = navController,
							startDestination = HomeScreen,
							// Details fades in over the previous screen while its poster flies in from the card;
							// going back (button or predictive swipe) fades it out while the poster flies back.
							// Every other navigation stays instant.
							// The page background replaces the previous screen quickly; its content cascades in once the poster has landed (revealStep).
							enterTransition = { if (targetState.isHeroPage()) fadeIn(tween(200, easing = LinearOutSlowInEasing)) else EnterTransition.None },
							exitTransition = { ExitTransition.None },
							popEnterTransition = { EnterTransition.None },
							// A steady fade: the emphasized curve dropped most of the page in the first frame or two.
							popExitTransition = { if (initialState.isHeroPage()) fadeOut(tween(BACK_FADE_MS, easing = LinearEasing)) else ExitTransition.None },
							predictivePopEnterTransition = { EnterTransition.None },
							predictivePopExitTransition = { if (initialState.isHeroPage()) fadeOut(tween(BACK_FADE_MS, easing = LinearEasing)) else ExitTransition.None }
						) {
							heroComposable<MediaDetailsScreen> {
								val args = it.toRoute<MediaDetailsScreen>()
								MediaDetailsScreen(
									navController, args.mediaId, args.mediaType,
									previewPosterPath = args.posterPath,
									previewBackdropPath = args.backdropPath,
									heroKey = args.heroKey
								)
							}
							heroComposable<MediaListScreen> {
								val args = it.toRoute<MediaListScreen>()
								val source = if (args.discover.isNotEmpty()) ListSource.Discover(DiscoverFilters.decode(args.discover), args.discoverTitle.ifEmpty { null })
									else if (args.similarId != 0) ListSource.Similar(args.similarType, args.similarId, args.similarTitle, args.similarList)
									else ListSource.Feed(MediaFeed.fromId(args.category) ?: MediaFeed.POPULAR_MOVIES)
								MediaListScreen(navController, source)
							}
							heroComposable<SplashScreen> { SplashScreen(navController) }
							heroComposable<HomeScreen> { HomeScreen(navController, PaddingValues(), drawerState) }
							heroComposable<SearchScreen> { SearchScreen(navController, PaddingValues()) }
							heroComposable<FavoritesScreen> { FavoritesScreen(navController, PaddingValues()) }
							heroComposable<ProfileScreen> { ProfileScreen(navController, PaddingValues()) }
							heroComposable<SettingsScreen> { SettingsScreen(navController, PaddingValues()) }
							heroComposable<AboutScreen> { AboutScreen(navController) }
							heroComposable<RandomPickScreen> {
								val args = it.toRoute<RandomPickScreen>()
								RandomPickScreen(navController, args.filters.takeIf { f -> f.isNotEmpty() }?.let(DiscoverFilters::decode))
							}
							heroComposable<YourTasteScreen> { YourTasteScreen(navController) }
							heroComposable<ComingSoonScreen> { ComingSoonScreen(navController) }
							heroComposable<NotInterestedScreen> { NotInterestedScreen(navController) }
							heroComposable<FranchisesScreen> { FranchisesScreen(navController) }
							heroComposable<FranchiseScreen> {
								val args = it.toRoute<FranchiseScreen>()
								FranchiseScreen(navController, args.id, args.name, args.posterPath, args.heroKey)
							}
							heroComposable<FollowingScreen> { FollowingScreen(navController) }
							heroComposable<ActivityScreen> { ActivityScreen(navController) }
							heroComposable<PersonScreen> {
								val args = it.toRoute<PersonScreen>()
								PersonScreen(navController, args.id, args.name, args.profilePath)
							}
						}
					}
				}
				// Fades with the page above it instead of popping (e.g. back from a title's details).
				AnimatedVisibility(
					visible = showBottomBar,
					modifier = Modifier.align(Alignment.BottomCenter),
					enter = fadeIn(tween(BACK_FADE_MS, easing = LinearEasing)),
					exit = fadeOut(tween(150, easing = LinearEasing))
				) {
					// Keeps the bar's icons clear of the system's bottom strip (capped on iOS, see Platform).
					val systemBottom = WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom).asPaddingValues().calculateBottomPadding()
					val insetCap = remember { getPlatform().bottomBarInsetCap }
					val tabs = listOf(
						Triple(HomeScreen, "Home", Icons.Outlined.Home to Icons.Rounded.Home),
						Triple(SearchScreen, "Search", Icons.Rounded.Search to Icons.Rounded.Search),
						Triple(FavoritesScreen, "My Library", LibraryOutlined to LibraryFilled),
						Triple(ProfileScreen, "Profile", Icons.Outlined.Person to Icons.Rounded.Person)
					)
					MoviqueBottomBar(
						tabs = tabs.map { (screen, label, icons) ->
							BottomBarTab(
								label, icons.first, icons.second,
								content = if (screen == ProfileScreen) { selected -> ProfileTabAvatar(selected) } else null
							) {
								navController.navigate(screen) {
									popUpTo(navController.graph.startDestinationId) { saveState = true }
									launchSingleTop = true
									restoreState = true
								}
							}
						},
						selected = tabs.indexOfFirst { currentRoute == it.first::class.qualifiedName },
						bottomInset = insetCap?.let { minOf(systemBottom, it) } ?: systemBottom,
						modifier = Modifier
					)
				}
			}
		}
	}
}

/** Back from a title's details: how long the page (and the bottom bar coming back) fades. */
private const val BACK_FADE_MS = 320

/** Pages a poster flies into (a title's details, a franchise): they fade in over the previous screen. */
private fun NavBackStackEntry.isHeroPage(): Boolean =
	destination.hasRoute<MediaDetailsScreen>() || destination.hasRoute<FranchiseScreen>()

/** A NavHost destination that exposes its enter/exit animation scope for hero transitions. */
private inline fun <reified T : Any> NavGraphBuilder.heroComposable(
	noinline content: @Composable AnimatedContentScope.(NavBackStackEntry) -> Unit
) {
	composable<T> { entry ->
		CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) { content(entry) }
	}
}

/**
 * The Profile tab: your avatar rather than a person icon. Unselected it sits a little dimmed with
 * a thin ring in the icons' colour; selected it's at full strength with a ring of the text colour.
 */
@Composable
private fun ProfileTabAvatar(selected: Boolean) {
	val name = rememberProfileName()
	val ring = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary
	UserAvatar(
		name, size = 26.dp, fontSize = 10.sp,
		modifier = Modifier
			.border(1.5.dp, ring, CircleShape)
			.padding(2.5.dp)
			.alpha(if (selected) 1f else 0.85f)
	)
}
