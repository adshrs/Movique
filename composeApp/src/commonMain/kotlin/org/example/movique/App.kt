@file:OptIn(ExperimentalMaterial3Api::class)

package org.example.movique

import org.example.movique.theme.BottomBarShape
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
		val showBottomBar = currentRoute?.contains(MediaDetailsScreen::class.qualifiedName ?: "") == false
		val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
		val scope = rememberCoroutineScope()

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
				MoviqueModalDrawerSheet(scope, drawerState, navController, currentRoute)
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
							enterTransition = { if (targetState.isDetails()) fadeIn(tween(200, easing = LinearOutSlowInEasing)) else EnterTransition.None },
							exitTransition = { ExitTransition.None },
							popEnterTransition = { EnterTransition.None },
							popExitTransition = { if (initialState.isDetails()) fadeOut(tween(HERO_DURATION_MS, easing = HeroEasing)) else ExitTransition.None },
							predictivePopEnterTransition = { EnterTransition.None },
							predictivePopExitTransition = { if (initialState.isDetails()) fadeOut(tween(HERO_DURATION_MS, easing = HeroEasing)) else ExitTransition.None }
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
								MediaListScreen(navController, args.category)
							}
							heroComposable<SplashScreen> { SplashScreen(navController) }
							heroComposable<HomeScreen> { HomeScreen(navController, PaddingValues(), drawerState) }
							heroComposable<SearchScreen> { SearchScreen(navController, PaddingValues()) }
							heroComposable<FavoritesScreen> { FavoritesScreen(navController, PaddingValues()) }
							heroComposable<ProfileScreen> { ProfileScreen(navController, PaddingValues()) }
							heroComposable<SettingsScreen> { SettingsScreen(navController, PaddingValues()) }
						}
					}
				}
				if (showBottomBar) {
					Box(
						modifier = Modifier
							.align(Alignment.BottomCenter)
							.clip(BottomBarShape)
							.background(
								Brush.verticalGradient(
									colors = listOf(
										MaterialTheme.barColor.copy(0.7f),
										MaterialTheme.barColor
									)
								)
							)
					) {
						// Keeps the bar's icons clear of the system's bottom strip (capped on iOS, see Platform).
						val systemBottom = WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom).asPaddingValues().calculateBottomPadding()
						val insetCap = remember { getPlatform().bottomBarInsetCap }
						Box(
							modifier = Modifier.padding(bottom = insetCap?.let { minOf(systemBottom, it) } ?: systemBottom)
						) {
							BottomAppBar(
								modifier = Modifier
									.height(52.dp),
								tonalElevation = 8.dp,
								containerColor = Color.Transparent,
								windowInsets = WindowInsets(0) // the Box above already keeps clear of the system strip
							) {
								Row(
									modifier = Modifier.fillMaxSize(),
									horizontalArrangement = Arrangement.SpaceAround,
									verticalAlignment = Alignment.CenterVertically
								) {
									val items = listOf(
										HomeScreen to "Home",
										SearchScreen to "Search",
										FavoritesScreen to "My Library",
										ProfileScreen to "Profile"
									)

									items.forEach { (screen, label) ->
										val isSelected = currentRoute == screen::class.qualifiedName
										Button(
											onClick = {
												navController.navigate(screen) {
													popUpTo(navController.graph.startDestinationId) {
														saveState = true
													}
													launchSingleTop = true
													restoreState = true
												}
											},
											colors = ButtonDefaults.buttonColors(
												containerColor = Color.Transparent
											),
											contentPadding = PaddingValues(0.dp)
										) {
											Icon(
												imageVector = when (screen) {
													HomeScreen -> if (isSelected) Icons.Rounded.Home else Icons.Outlined.Home
													SearchScreen -> if (isSelected) Icons.Rounded.Search else Icons.Rounded.Search
													FavoritesScreen -> if (isSelected) LibraryFilled else LibraryOutlined
													ProfileScreen -> if (isSelected) Icons.Rounded.Person else Icons.Outlined.Person
													else -> Icons.Default.Info // Fallback (not used)
												},
												contentDescription = label,
												modifier = Modifier.size(28.dp),
												tint = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary
											)
										}
									}
								}
							}
						}
					}
				}
			}
		}
	}
}

// Drawer Sheet Content
@Composable
private fun MoviqueModalDrawerSheet(
	scope: CoroutineScope,
	drawerState: DrawerState,
	navController: NavHostController,
	currentRoute: String?
) {
	// Drawer items that open the Library screen on a given tab.
	val libraryTabRequest = koinInject<LibraryTabRequest>()
	val openLibrary: (LibraryTab) -> Unit = { tab ->
		libraryTabRequest.request(tab)
		navController.navigate(FavoritesScreen) {
			popUpTo(navController.graph.startDestinationId) { saveState = true }
			launchSingleTop = true
			restoreState = true
		}
	}
	ModalDrawerSheet(
		modifier = Modifier.width(IntrinsicSize.Max)
	) {
		Column(
			modifier = Modifier
				.fillMaxHeight()
				.verticalScroll(rememberScrollState()),
			verticalArrangement = Arrangement.spacedBy(4.dp)
		) {
			// Drawer Header
			Row(
				modifier = Modifier
					.padding(top = 4.dp, bottom = 8.dp)
					.padding(horizontal = 12.dp),
				verticalAlignment = Alignment.CenterVertically,
				horizontalArrangement = Arrangement.spacedBy(2.dp)
			) {
				IconButton(onClick = { scope.launch { drawerState.close() } }) {
					Icon(
						imageVector = Icons.Rounded.Menu,
						contentDescription = "Menu",
						tint = MaterialTheme.colorScheme.onSurface
					)
				}
				Text(
					text = "Movique Menu",
					style = MaterialTheme.typography.titleLarge,
					color = MaterialTheme.colorScheme.onSurface,
				)
			}

			//Explore Section
			Text(
				text = "Explore",
				style = MaterialTheme.typography.titleSmall,
				color = MaterialTheme.colorScheme.primary,
				modifier = Modifier.padding(start = 24.dp)
			)
			NavigationDrawerItem(
				icon = {
					Icon(
						modifier = Modifier.padding(end = 8.dp).size(20.dp),
						imageVector = Icons.Rounded.Movie,
						contentDescription = "Browse Movies"
					)
				},
				label = { Text("Browse Movies", style = MaterialTheme.typography.titleMedium) },
				selected = false,
				onClick = {
					scope.launch { drawerState.close() }
				},
				modifier = Modifier
					.padding(horizontal = 8.dp)
					.padding(top = 4.dp, bottom = 2.dp)
					.height(48.dp)
			)
			NavigationDrawerItem(
				icon = {
					Icon(
						modifier = Modifier.padding(end = 8.dp).size(20.dp),
						imageVector = Icons.Rounded.Visibility,
						contentDescription = "Watched"
					)
				},
				label = { Text("Watched", style = MaterialTheme.typography.titleMedium) },
				selected = false,
				onClick = {
					scope.launch { drawerState.close() }
					openLibrary(LibraryTab.WATCHED)
				},
				modifier = Modifier
					.padding(horizontal = 8.dp, vertical = 2.dp)
					.height(48.dp)
			)
			NavigationDrawerItem(
				icon = {
					Icon(
						modifier = Modifier.padding(end = 8.dp).size(20.dp),
						imageVector = Icons.Rounded.WatchLater,
						contentDescription = "Watchlist"
					)
				},
				label = { Text("Watchlist", style = MaterialTheme.typography.titleMedium) },
				selected = false,
				onClick = {
					scope.launch { drawerState.close() }
					openLibrary(LibraryTab.WATCHLIST)
				},
				modifier = Modifier
					.padding(horizontal = 8.dp, vertical = 2.dp)
					.height(48.dp)
			)
			NavigationDrawerItem(
				icon = {
					Icon(
						modifier = Modifier.padding(end = 8.dp).size(20.dp),
						imageVector = Icons.Rounded.Favorite,
						contentDescription = "Favorites"
					)
				},
				label = { Text("Favorites", style = MaterialTheme.typography.titleMedium) },
				selected = currentRoute == FavoritesScreen::class.qualifiedName,
				onClick = {
					scope.launch { drawerState.close() }
					openLibrary(LibraryTab.FAVORITES)
				},
				modifier = Modifier
					.padding(horizontal = 8.dp)
					.padding(top = 2.dp, bottom = 4.dp)
					.height(48.dp)
			)

			// Tools Section
			Text(
				text = "Tools",
				style = MaterialTheme.typography.titleSmall,
				color = MaterialTheme.colorScheme.primary,
				modifier = Modifier.padding(start = 24.dp, top = 8.dp)
			)
			NavigationDrawerItem(
				icon = {
					Icon(
						modifier = Modifier.padding(end = 8.dp).size(20.dp),
						imageVector = Icons.Rounded.Shuffle,
						contentDescription = "Random Movie Generator"
					)
				},
				label = {
					Text(
						"Random Movie Generator",
						style = MaterialTheme.typography.titleMedium
					)
				},
				selected = false,
				onClick = {
					scope.launch { drawerState.close() }
				},
				modifier = Modifier
					.padding(horizontal = 8.dp, vertical = 4.dp)
					.height(48.dp)
			)

			// Account Section
			Text(
				text = "Account",
				style = MaterialTheme.typography.titleSmall,
				color = MaterialTheme.colorScheme.primary,
				modifier = Modifier.padding(start = 24.dp, top = 8.dp)
			)
			NavigationDrawerItem(
				icon = {
					Icon(
						modifier = Modifier.padding(end = 8.dp).size(20.dp),
						imageVector = Icons.Rounded.Person,
						contentDescription = "Profile"
					)
				},
				label = { Text("Profile", style = MaterialTheme.typography.titleMedium) },
				selected = currentRoute == ProfileScreen::class.qualifiedName,
				onClick = {
					scope.launch { drawerState.close() }
				},
				modifier = Modifier
					.padding(horizontal = 8.dp)
					.padding(top = 4.dp, bottom = 2.dp)
					.height(48.dp)
			)
			NavigationDrawerItem(
				icon = {
					Icon(
						modifier = Modifier.padding(end = 8.dp).size(20.dp),
						imageVector = Icons.Rounded.Settings,
						contentDescription = "Settings"
					)
				},
				label = { Text("Settings", style = MaterialTheme.typography.titleMedium) },
				selected = false,
				onClick = {
					navController.navigate(SettingsScreen) {
						popUpTo(navController.graph.startDestinationId) {
							saveState = true
						}
						launchSingleTop = true
						restoreState = true
					}
					scope.launch { drawerState.close() }
				},
				modifier = Modifier
					.padding(horizontal = 8.dp)
					.padding(top = 2.dp, bottom = 4.dp)
					.height(48.dp)
			)
		}
	}
}

private fun NavBackStackEntry.isDetails(): Boolean = destination.hasRoute<MediaDetailsScreen>()

/** A NavHost destination that exposes its enter/exit animation scope for hero transitions. */
private inline fun <reified T : Any> NavGraphBuilder.heroComposable(
	noinline content: @Composable AnimatedContentScope.(NavBackStackEntry) -> Unit
) {
	composable<T> { entry ->
		CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) { content(entry) }
	}
}
