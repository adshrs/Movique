@file:OptIn(ExperimentalMaterial3Api::class, FlowPreview::class)

package org.example.movique.ui

import org.example.movique.ui.components.hero.DetailsStagger

import org.example.movique.ui.components.hero.staggeredEnter

import org.example.movique.util.tools.PageHueCache

import androidx.compose.animation.core.snap

import androidx.compose.animation.core.AnimationSpec

import org.example.movique.ui.components.hero.LocalNavAnimatedVisibilityScope

import org.example.movique.theme.barColor

import androidx.compose.animation.animateColorAsState
import org.example.movique.theme.LocalIsDarkTheme
import org.example.movique.util.tools.tintedWith


import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.ArrowBackIosNew
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MoreTime
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.BottomAppBarDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.size.Precision
import io.ktor.http.LinkHeader.Parameters.Media
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.example.movique.data.models.mediadetails.MovieDetailsResponseModel
import org.example.movique.data.models.mediadetails.TvSeriesDetailsResponseModel
import org.example.movique.theme.titleRegular
import org.example.movique.ui.components.mediadetailssection.MediaBackdrop
import org.example.movique.ui.components.mediadetailssection.backdropOverlayBrush
import org.example.movique.ui.components.mediadetailssection.MediaMainInfoSection
import org.example.movique.ui.components.mediadetailssection.SimilarMediaSection
import org.example.movique.ui.components.mediadetailssection.TrailerPlayer
import org.example.movique.ui.components.mediadetailssection.multipletabssection.MultipleTabsSection
import org.example.movique.ui.components.tab.NoRippleTab
import org.example.movique.util.Result
import org.example.movique.ui.components.errorstate.ErrorState
import org.example.movique.util.tools.Constants.NA
import org.example.movique.viewmodel.MediaDetailsViewModel
import org.example.movique.data.local.MediaType
import org.example.movique.data.local.toMediaSummary
import org.example.movique.ui.components.library.LibraryActionBar
import org.example.movique.ui.components.library.LibrarySnackbar
import org.example.movique.ui.components.library.RatingSheet
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun MediaDetailsScreen(
	navController: NavHostController,
	mediaId: Int,
	mediaType: String,
	previewPosterPath: String? = null,
	previewBackdropPath: String? = null,
	heroKey: String? = null
) {
	val mediaDetailsViewModel = koinViewModel<MediaDetailsViewModel>()
	val isLoading by mediaDetailsViewModel.isLoading.collectAsState()
	val getMovieDetails = mediaDetailsViewModel.getMovieDetails.collectAsState()
	val getTvSeriesDetails = mediaDetailsViewModel.getTvSeriesDetails.collectAsState()
	val loadedMovie = (getMovieDetails.value as? Result.Success)?.data
	val loadedTvSeries = (getTvSeriesDetails.value as? Result.Success)?.data
	// What the tapped card already knew (poster, backdrop): shown until the full details arrive, so
	// the header appears at once and the poster can fly in from the card.
	val hasPreview = previewPosterPath != null || previewBackdropPath != null
	val previewMovie = remember(mediaId, previewPosterPath, previewBackdropPath) {
		MovieDetailsResponseModel(id = mediaId, posterPath = previewPosterPath, backdropPath = previewBackdropPath)
	}
	val previewTvSeries = remember(mediaId, previewPosterPath, previewBackdropPath) {
		TvSeriesDetailsResponseModel(id = mediaId, posterPath = previewPosterPath, backdropPath = previewBackdropPath)
	}
	val isPreview = if (mediaType == "tv") loadedTvSeries == null else loadedMovie == null
	val movie = loadedMovie ?: previewMovie.takeIf { hasPreview && mediaType != "tv" }
	val tvSeries = loadedTvSeries ?: previewTvSeries.takeIf { hasPreview && mediaType == "tv" }
	val listState = rememberScrollState()
	val isScrolling = listState.isScrollInProgress
	val scope = rememberCoroutineScope()
	val localDensity = LocalDensity.current

	val topBarHeightPx = with(localDensity) { 20.dp.toPx() }
	val statusBarPx = with(localDensity) { WindowInsets.statusBars.getTop(localDensity).toFloat() }
	val topTriggerPx = statusBarPx + topBarHeightPx

	var titleTopPx by remember { mutableStateOf(Float.POSITIVE_INFINITY) } // measured in window co-ordinates
	var showTopBar by remember { mutableStateOf(false) }

	var showTrailerPlayer by rememberSaveable { mutableStateOf(false) }
	var showRatingSheet by rememberSaveable { mutableStateOf(false) }

	// User library: saved state from Room, and snackbars ("Added to Watchlist", with Undo)
	val savedMedia by mediaDetailsViewModel.savedMedia.collectAsStateWithLifecycle()
	val mediaSummary = remember(loadedMovie, loadedTvSeries, mediaType) {
		if (mediaType == MediaType.TV) loadedTvSeries?.toMediaSummary() else loadedMovie?.toMediaSummary()
	}
	val snackbarHostState = remember { SnackbarHostState() }

	LaunchedEffect(mediaId, mediaType) {
		mediaDetailsViewModel.observeLibrary(mediaId, mediaType)
	}
	LaunchedEffect(Unit) {
		mediaDetailsViewModel.libraryEvents.collect { event ->
			snackbarHostState.currentSnackbarData?.dismiss() // newest message replaces the old one
			launch {
				val result = snackbarHostState.showSnackbar(
					message = event.message,
					actionLabel = if (event.undo != null) "Undo" else null,
					duration = SnackbarDuration.Short
				)
				if (result == SnackbarResult.ActionPerformed) event.undo?.invoke()
			}
		}
	}


	// Show Top Bar Logic (Show only when scroll reaches the media title text)
	LaunchedEffect(listState) {
		snapshotFlow { titleTopPx to listState.value }
			.map { (titleY, scrolled) ->
				// When title's top is at or above the trigger Y, show top bar (2px fudge).
				// Only once the page is scrolled: while it is still being laid out (opening, data
				// arriving) the title can briefly report a position of 0, which would flash the bar.
				scrolled > 0 && titleY.isFinite() && titleY <= topTriggerPx + 2f
			}
			.distinctUntilChanged()
			.collect { showTopBar = it }
	}

	// Initial fetch
	LaunchedEffect(mediaType) {
		when (mediaType) {
			"movie" -> {
				if (loadedMovie?.id != mediaId) {
					mediaDetailsViewModel.fetchMovieDetails(mediaId)
				}
			}

			"tv" -> {
				if (loadedTvSeries?.id != mediaId) {
					mediaDetailsViewModel.fetchTvSeriesDetails(mediaId)
				}
			}
		}
	}

	val detailsResult = if (mediaType == "tv") getTvSeriesDetails.value else getMovieDetails.value

	// The page and its cards take a tint of the backdrop's dominant hue, so every title feels its own
	// (pale in the light theme, deep in the dark theme).
	// The tint changes colours read by the whole page, so animating it rebuilds the page every frame.
	// To keep the hero animation smooth: a hue seen before is applied from the first frame; a new hue
	// that arrives while the page is still fading in is applied in one step (hidden by the fade);
	// only a hue that arrives after the page has landed fades in.
	val backdropKey = previewBackdropPath ?: loadedMovie?.backdropPath ?: loadedTvSeries?.backdropPath
	var posterHue by remember(mediaId, mediaType) { mutableStateOf(backdropKey?.let { PageHueCache[it] }) }
	val baseScheme = MaterialTheme.colorScheme
	val isDarkTheme = LocalIsDarkTheme.current
	val navTransitionRunning = LocalNavAnimatedVisibilityScope.current?.transition?.isRunning == true
	var snapTint by remember(mediaId, mediaType) { mutableStateOf(true) }
	val onHue: (Float?) -> Unit = { hue ->
		if (hue != null && backdropKey != null) PageHueCache[backdropKey] = hue
		snapTint = navTransitionRunning
		posterHue = hue
	}
	val targetScheme = posterHue?.let { baseScheme.tintedWith(it, isDarkTheme) } ?: baseScheme
	val tintSpec: AnimationSpec<Color> = if (snapTint) snap() else tween(durationMillis = 600)
	val pageColor by animateColorAsState(targetScheme.background, tintSpec, label = "page")
	val surfaceColor by animateColorAsState(targetScheme.surface, tintSpec, label = "surface")
	val containerLow by animateColorAsState(targetScheme.surfaceContainerLow, tintSpec, label = "containerLow")
	val container by animateColorAsState(targetScheme.surfaceContainer, tintSpec, label = "container")
	val containerHigh by animateColorAsState(targetScheme.surfaceContainerHigh, tintSpec, label = "containerHigh")
	val containerHighest by animateColorAsState(targetScheme.surfaceContainerHighest, tintSpec, label = "containerHighest")
	val variant by animateColorAsState(targetScheme.surfaceVariant, tintSpec, label = "variant")

	MaterialTheme(
		colorScheme = baseScheme.copy(
			background = pageColor,
			surface = surfaceColor,
			surfaceContainerLow = containerLow,
			surfaceContainer = container,
			surfaceContainerHigh = containerHigh,
			surfaceContainerHighest = containerHighest,
			surfaceVariant = variant
		)
	) {
		Box(Modifier.fillMaxSize()) {
			if (detailsResult is Result.Error) {
				Scaffold {
					ErrorState(
						error = detailsResult.error,
						onRetry = {
							if (mediaType == "tv") mediaDetailsViewModel.fetchTvSeriesDetails(mediaId)
							else mediaDetailsViewModel.fetchMovieDetails(mediaId)
						}
					)
				}
				DetailsBackBar(onBack = { navController.popBackStack() })
			} else if ((isLoading || detailsResult == null) && !hasPreview) {
				// Loading Indicator
				Scaffold(
					modifier = Modifier.fillMaxSize()
				) {
					Box(
						modifier = Modifier.fillMaxSize()
					) {
						CircularProgressIndicator(
							modifier = Modifier.size(20.dp).align(Alignment.Center),
							color = MaterialTheme.colorScheme.primary
						)
					}
				}
				DetailsBackBar(onBack = { navController.popBackStack() })
			} else {
				// Screen Content
				Scaffold {
					Box(
						modifier = Modifier.fillMaxSize()
					) {
						// Backdrop Background
						MediaBackdrop(
							mediaType = mediaType,
							movie = movie,
							tvSeries = tvSeries,
							scrollOffset = { listState.value },
							topBarVisible = showTopBar,
							onDominantHue = onHue
						)
						Box(
							modifier = Modifier
								.fillMaxSize()
								.verticalScroll(listState)
						) {
							// Backdrop gradient overlay
							Column(modifier = Modifier.matchParentSize()) {
								Box(
									modifier = Modifier
										.fillMaxWidth()
										.aspectRatio(16f / 9f)
										.background(backdropOverlayBrush())
								)
								Box(
									modifier = Modifier
										.fillMaxWidth()
										.weight(1f)
										.background(MaterialTheme.colorScheme.background)
								)
							}

							// Media Info
							Column(
								modifier = Modifier.fillMaxWidth()
							) {
	//							Spacer(modifier = Modifier.padding(WindowInsets.statusBars.asPaddingValues()))
	//							Spacer(modifier = Modifier.padding(top = 104.dp))
								Box(
									modifier = Modifier
										.fillMaxWidth()
										.aspectRatio(16f / 7f)
								)
								// Main Info (including Poster, Tagline & Overview)
								MediaMainInfoSection(
									modifier = Modifier,
									mediaType = mediaType,
									movie = movie,
									tvSeries = tvSeries,
									retrieveTitleTopPx = { titleTopPx = it },
									onTrailerClick = { showTrailerPlayer = true },
									preview = isPreview,
									heroKey = heroKey
								)

								Spacer(modifier = Modifier.height(16.dp))

								// The containers exist from the first frame so their entrance always plays: content
								// created mid-animation (when the details arrive) would otherwise skip it and pop in.
								// Cast, crew and similar titles arrive with the full details.
								Box(Modifier.staggeredEnter(DetailsStagger.TABS).fillMaxWidth()) {
									if (isPreview) {
										Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
											CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.primary)
										}
									} else {
										MultipleTabsSection(
											modifier = Modifier.fillMaxWidth(),
											mediaType = mediaType,
											movie = movie,
											tvSeries = tvSeries
										)
									}
								}

								Box(Modifier.staggeredEnter(DetailsStagger.SIMILAR).fillMaxWidth()) {
									if (!isPreview) {
										Column {
											Spacer(modifier = Modifier.height(16.dp))
											SimilarMediaSection(
												modifier = Modifier.fillMaxWidth(),
												navController = navController,
												isLoading = isLoading,
												mediaType = mediaType,
												movie = movie,
												tvSeries = tvSeries
											)
										}
									}
								}

								Spacer(Modifier.height(96.dp)) // room for the action bar
								Spacer(modifier = Modifier.padding(WindowInsets.navigationBars.asPaddingValues()))
							}
						}

						// Bottom Action Bar
						Box(
							modifier = Modifier
								.align(Alignment.BottomCenter)
								.padding(WindowInsets.navigationBars.asPaddingValues())
						) {
							AnimatedVisibility(
								visible = !isScrolling && !isPreview,
								enter = fadeIn() + slideInVertically(
									initialOffsetY = { 120 },
								),
								exit = fadeOut() + slideOutVertically(
									targetOffsetY = { 120 },
								)
							) {
								LibraryActionBar(
									saved = savedMedia,
									onToggleFavorite = { mediaSummary?.let(mediaDetailsViewModel::toggleFavorite) },
									onToggleWatched = { mediaSummary?.let(mediaDetailsViewModel::toggleWatched) },
									onRateClick = { if (mediaSummary != null) showRatingSheet = true },
									onToggleWatchlist = { mediaSummary?.let(mediaDetailsViewModel::toggleWatchlist) }
								)
							}
						}

						// Above the action bar so the bar stays tappable while a message shows.
						SnackbarHost(
							hostState = snackbarHostState,
							modifier = Modifier
								.align(Alignment.BottomCenter)
								.padding(WindowInsets.navigationBars.asPaddingValues())
								.padding(bottom = 76.dp)
						) { data -> LibrarySnackbar(data) }
					}
				}

				if (showRatingSheet && mediaSummary != null) {
					// The sheet keeps the regular theme colours, not the per-title page tint.
					MaterialTheme(colorScheme = baseScheme) {
						RatingSheet(
							media = mediaSummary,
							saved = savedMedia,
							onSave = { rating ->
								mediaDetailsViewModel.setRating(mediaSummary, rating)
								showRatingSheet = false
							},
							onDismiss = { showRatingSheet = false }
						)
					}
				}

				// Static Top Bar (Only Icon Buttons)
				DetailsBackBar(onBack = { navController.popBackStack() })

				// Animated Top Bar (Icon Buttons + Title)
				AnimatedVisibility(
					visible = showTopBar,
					enter = fadeIn(
						animationSpec = tween(durationMillis = 400, easing = LinearOutSlowInEasing)
					) + slideInVertically(
						initialOffsetY = { -80 }, // start slightly above the screen
						animationSpec = tween(durationMillis = 500, easing = LinearOutSlowInEasing)
					),
					exit = fadeOut(
						animationSpec = tween(durationMillis = 300, easing = FastOutLinearInEasing)
					) + slideOutVertically(
						targetOffsetY = { -80 }, // slide smoothly upward when disappearing
						animationSpec = tween(durationMillis = 400, easing = FastOutLinearInEasing)
					)
				) {
					TopAppBar(
						modifier = Modifier
	//						.height(80.dp)
							.background(
								Brush.verticalGradient(
									listOf(
										MaterialTheme.barColor,
										MaterialTheme.barColor.copy(0.9f)
									)
								)
							),
						title = {
							Box(
								modifier = Modifier,
								contentAlignment = Alignment.Center
							) {
								Text(
									modifier = Modifier
										.fillMaxWidth()
										.basicMarquee(
											iterations = Int.MAX_VALUE,
											velocity = 50.dp
										),
									text = when (mediaType) {
										"movie" -> movie?.title ?: "Movie Title"
										"tv" -> tvSeries?.name ?: "Tv Series Title"
										else -> ""
									},
									style = MaterialTheme.typography.titleRegular,
									color = MaterialTheme.colorScheme.onSurface,
									maxLines = 1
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
			if (showTrailerPlayer) {
				val trailerKey = when (mediaType) {
					"movie" -> movie?.videos?.results
						?.firstOrNull { it.type == "Trailer" && it.site == "YouTube" && it.official == true }
						?.key
						?: movie?.videos?.results?.firstOrNull { it.type == "Trailer" && it.site == "YouTube" }?.key

					"tv" -> tvSeries?.videos?.results
						?.firstOrNull { it.type == "Trailer" && it.site == "YouTube" && it.official == true }
						?.key
						?: tvSeries?.videos?.results?.firstOrNull { it.type == "Trailer" && it.site == "YouTube" }?.key

					else -> null
				}

				AnimatedVisibility(
					visible = showTrailerPlayer,
					enter = fadeIn() + slideInVertically { it },
					exit = fadeOut() + slideOutVertically { it }
				) {
					TrailerPlayer(
						youtubeKey = trailerKey,
						onDismissRequest = { showTrailerPlayer = false }
					)
				}
			}
		}
	}
}

/** Transparent top bar with only the round Back button, drawn over the backdrop, loading and error states. */
@Composable
private fun DetailsBackBar(onBack: () -> Unit) {
	TopAppBar(
		modifier = Modifier.background(Color.Transparent),
		title = { },
		navigationIcon = {
			Box(
				modifier = Modifier.fillMaxHeight(),
				contentAlignment = Alignment.Center
			) {
				IconButton(
					onClick = onBack,
					colors = IconButtonDefaults.iconButtonColors(
						containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(0.4f),
					)
				) {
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
