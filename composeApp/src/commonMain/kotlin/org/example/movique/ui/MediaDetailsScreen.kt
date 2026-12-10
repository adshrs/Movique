@file:OptIn(ExperimentalMaterial3Api::class, FlowPreview::class)

package org.example.movique.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.border
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.ChevronRight
import org.example.movique.recommendation.FranchiseProgress
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.rounded.ThumbDown
import org.example.movique.ui.components.loader.MoviqueLoader
import org.example.movique.theme.TopBarHeight
import androidx.compose.ui.unit.sp

import org.example.movique.theme.TopBarShape
import androidx.compose.ui.draw.clip
import org.example.movique.ui.components.mediadetailssection.pageBackdropOverlay

import org.example.movique.ui.components.mediadetailssection.pageBackground

import org.example.movique.ui.components.mediadetailssection.LocalPageBackground

import androidx.compose.runtime.CompositionLocalProvider

import androidx.compose.ui.graphics.lerp

import androidx.compose.animation.core.Animatable

import org.example.movique.ui.components.hero.HERO_DURATION_MS

import kotlinx.coroutines.delay

import kotlin.time.TimeSource

import androidx.compose.runtime.withFrameNanos

import androidx.compose.runtime.mutableIntStateOf


import org.example.movique.ui.components.hero.revealStep
import org.example.movique.ui.components.hero.rememberRevealProgress
import org.example.movique.ui.components.hero.RevealStep
import kotlinx.coroutines.flow.first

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
import androidx.compose.animation.core.EaseInOutCubic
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
import org.example.movique.ui.components.tracking.TrackDetailsVisit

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
	// Nothing new is built while the opening animation runs: building the header text, cast list and
	// similar titles mid-flight froze a frame for ~100 ms. The details are shown once they are loaded
	// AND the animation has landed, then cascade in (revealStep, draw phase only).
	val navScope = LocalNavAnimatedVisibilityScope.current
	val detailsLoaded = if (mediaType == "tv") loadedTvSeries != null else loadedMovie != null
	// Back on this page (from a title opened from it): its details are still loaded, so it comes
	// back fully built at once, scrolled where it was. Built in stages it would look like a
	// reload, lose its scroll position, and the card the poster flies back into wouldn't exist yet.
	val returning = remember(mediaId, mediaType) { detailsLoaded }
	var landed by remember(mediaId, mediaType) { mutableStateOf(navScope == null || returning) }
	LaunchedEffect(navScope) {
		// Watched outside composition, so the animation starting/stopping doesn't rebuild the page.
		if (navScope != null && !landed) {
			// The page's own fade ends before the poster lands; wait for both.
			val start = TimeSource.Monotonic.markNow()
			snapshotFlow { navScope.transition.isRunning }.first { !it }
			val left = HERO_DURATION_MS + 40 - start.elapsedNow().inWholeMilliseconds
			if (left > 0) delay(left)
			landed = true
		}
	}
	val isPreview = !(detailsLoaded && landed)
	// Build the page in stages, one per frame, instead of all at once (which froze one frame for
	// ~130 ms): 1 = header text, 2 = cast/crew tabs, 3 = similar titles, 4 = start the reveal.
	var buildStage by remember(mediaId, mediaType) { mutableIntStateOf(if (returning) 4 else 0) }
	// Tint fade of the page background: 0 = theme colour, 1 = the movie's tint (see pageBackground).
	val tintFraction = remember(mediaId, mediaType) { Animatable(0f) }
	LaunchedEffect(isPreview) {
		if (isPreview) { buildStage = 0; return@LaunchedEffect }
		if (buildStage >= 4) return@LaunchedEffect // came back already built
		for (stage in 1..3) {
			withFrameNanos { }
			buildStage = stage
		}
		withFrameNanos { } // let the last stage finish its first frame
		buildStage = 4
	}
	// The cascade starts only once everything is built (still invisible, nothing moving), so the
	// slow build frames never fall inside an animation; the cascade itself is draw-only.
	val revealProgress = rememberRevealProgress(revealed = buildStage >= 4)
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
	val notInterested by mediaDetailsViewModel.isNotInterested.collectAsStateWithLifecycle()
	val franchise by mediaDetailsViewModel.franchise.collectAsStateWithLifecycle()
	val mediaSummary = remember(loadedMovie, loadedTvSeries, mediaType) {
		if (mediaType == MediaType.TV) loadedTvSeries?.toMediaSummary() else loadedMovie?.toMediaSummary()
	}
	val snackbarHostState = remember { SnackbarHostState() }
	// Opening a title and staying a while teaches the recommendations (on-device only).
	TrackDetailsVisit(mediaId, mediaType, mediaSummary?.title)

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
	val onHue: (Float?) -> Unit = { hue ->
		if (hue != null && backdropKey != null) PageHueCache[backdropKey] = hue
		posterHue = hue
	}
	// Fade from the theme colours into the movie's tint whenever its hue becomes known. The page
	// background fades slowly and is repainted in the draw phase (pageBackground), so the fade never
	// rebuilds the page. The other tinted colours (cards etc.) switch once, when the fade starts:
	// usually before the content is built, so the content simply appears in the movie's colours.
	var fadingHue by remember(mediaId, mediaType) { mutableStateOf<Float?>(null) }
	var settledHue by remember(mediaId, mediaType) { mutableStateOf(if (returning) posterHue else null) } // back: no fade again
	var fadeFrom by remember(mediaId, mediaType) { mutableStateOf(baseScheme.background) }
	val settledScheme = settledHue?.let { baseScheme.tintedWith(it, isDarkTheme) } ?: baseScheme
	val fadeTo = fadingHue?.let { baseScheme.tintedWith(it, isDarkTheme).background }
	val pageBackground: () -> Color = {
		val to = fadeTo
		if (to == null) settledScheme.background else lerp(fadeFrom, to, tintFraction.value)
	}
	val pageBackgroundNow = pageBackground
	LaunchedEffect(posterHue) {
		val hue = posterHue ?: return@LaunchedEffect
		if (hue == settledHue && fadingHue == null) return@LaunchedEffect
		// Start once the poster has landed, so the eye isn't on the flight and the fade is seen.
		snapshotFlow { landed }.first { it }
		fadeFrom = pageBackgroundNow()
		fadingHue = hue
		settledHue = hue
		tintFraction.snapTo(0f)
		tintFraction.animateTo(1f, tween(durationMillis = TINT_FADE_MS, easing = EaseInOutCubic))
		fadingHue = null
	}

	CompositionLocalProvider(LocalPageBackground provides pageBackground) {
	MaterialTheme(colorScheme = settledScheme) {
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
						MoviqueLoader(modifier = Modifier.align(Alignment.Center), size = 44.dp)
					}
				}
				DetailsBackBar(onBack = { navController.popBackStack() })
			} else {
				// Screen Content (transparent container: the page background is painted below, draw-phase)
				Scaffold(modifier = Modifier.pageBackground(), containerColor = Color.Transparent) {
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
										.pageBackdropOverlay()
								)
								Box(
									modifier = Modifier
										.fillMaxWidth()
										.weight(1f)
										.pageBackground()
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
									preview = buildStage < 1,
									revealProgress = revealProgress,
									heroKey = heroKey
								)

								Spacer(modifier = Modifier.height(16.dp))

								// "Part of the Harry Potter franchise": opens the franchise page.
								val partOf = franchise
								if (partOf != null && mediaType != "tv" && buildStage >= 2) {
									FranchiseLinkCard(
										partOf,
										Modifier.padding(horizontal = 16.dp).padding(bottom = 16.dp).revealStep(revealProgress, RevealStep.TABS)
									) {
										navController.navigate(org.example.movique.FranchiseScreen(partOf.franchise.id, partOf.franchise.name, partOf.franchise.posterPath))
									}
								}

								// The containers exist from the first frame so their entrance always plays: content
								// created mid-animation (when the details arrive) would otherwise skip it and pop in.
								// Cast, crew and similar titles arrive with the full details.
								// A Column, not a Box: MultipleTabsSection emits its tab row and its list as siblings.
								Column(Modifier.fillMaxWidth()) {
									if (buildStage < 2) {
										Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
											MoviqueLoader(size = 28.dp)
										}
									} else {
										// Wrapped: MultipleTabsSection applies its modifier to the tab row only, not the list.
										Column(Modifier.fillMaxWidth().revealStep(revealProgress, RevealStep.TABS)) {
											MultipleTabsSection(
												modifier = Modifier.fillMaxWidth(),
												mediaType = mediaType,
												movie = movie,
												tvSeries = tvSeries
											)
										}
									}
								}

								Column(Modifier.fillMaxWidth().revealStep(revealProgress, RevealStep.SIMILAR)) {
									if (buildStage >= 3) {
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
								visible = !isScrolling && buildStage >= 4,
								enter = fadeIn() + slideInVertically(
									initialOffsetY = { 120 },
								),
								exit = fadeOut() + slideOutVertically(
									targetOffsetY = { 120 },
								)
							) {
								// The action bar keeps the regular theme colours, not the per-title page tint.
								MaterialTheme(colorScheme = baseScheme) {
									LibraryActionBar(
										saved = savedMedia,
										onToggleFavorite = { mediaSummary?.let(mediaDetailsViewModel::toggleFavorite) },
										onToggleWatched = { mediaSummary?.let(mediaDetailsViewModel::toggleWatched) },
										onRateClick = { if (mediaSummary != null) showRatingSheet = true },
										onToggleWatchlist = { mediaSummary?.let(mediaDetailsViewModel::toggleWatchlist) }
									)
								}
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
				DetailsBackBar(
					onBack = { navController.popBackStack() },
					actions = {
						if (mediaSummary != null) NotInterestedButton(notInterested, round = true) {
							mediaSummary?.let(mediaDetailsViewModel::toggleNotInterested)
						}
					}
				)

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
					// The title bar keeps the regular theme colours, not the per-title page tint.
					MaterialTheme(colorScheme = baseScheme) {
						TopAppBar(
							expandedHeight = TopBarHeight,
							modifier = Modifier
		//						.height(80.dp)
								.clip(TopBarShape)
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
										style = MaterialTheme.typography.titleRegular.copy(fontSize = 18.sp, lineHeight = 24.sp),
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
							actions = {
								if (mediaSummary != null) Box(Modifier.fillMaxHeight(), contentAlignment = Alignment.Center) {
									NotInterestedButton(notInterested, round = false) {
										mediaSummary?.let(mediaDetailsViewModel::toggleNotInterested)
									}
								}
							},
							colors = TopAppBarDefaults.topAppBarColors(
								containerColor = Color.Transparent
							)
						)
					}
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
}

/** Transparent top bar with only the round Back button, drawn over the backdrop, loading and error states. */
/** "Part of" link to the movie's franchise: name, how many films, and the user's progress. */
@Composable
private fun FranchiseLinkCard(p: FranchiseProgress, modifier: Modifier, onClick: () -> Unit) {
	val shape = RoundedCornerShape(16.dp)
	Row(
		modifier
			.fillMaxWidth()
			.clip(shape)
			.background(MaterialTheme.colorScheme.surfaceContainer)
			.border(0.5.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f), shape)
			.clickable(onClick = onClick)
			.padding(horizontal = 14.dp, vertical = 12.dp),
		verticalAlignment = Alignment.CenterVertically
	) {
		Box(
			Modifier.size(38.dp).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f), RoundedCornerShape(10.dp)),
			contentAlignment = Alignment.Center
		) {
			Icon(Icons.Rounded.VideoLibrary, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(20.dp))
		}
		Spacer(Modifier.width(12.dp))
		Column(Modifier.weight(1f)) {
			Text("Part of a franchise", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
			Text(p.franchise.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
		}
		val films = p.franchise.films.size
		if (films > 0) {
			Text(
				if (p.started) "${p.watchedCount} of ${p.total} watched" else if (films == 1) "1 film" else "$films films",
				style = MaterialTheme.typography.labelMedium,
				color = MaterialTheme.colorScheme.onSurfaceVariant
			)
		}
		Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
	}
}

@Composable
private fun DetailsBackBar(onBack: () -> Unit, actions: @Composable () -> Unit = {}) {
	TopAppBar(
		expandedHeight = TopBarHeight,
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
		actions = {
			Box(modifier = Modifier.fillMaxHeight(), contentAlignment = Alignment.Center) { actions() }
		},
		colors = TopAppBarDefaults.topAppBarColors(
			containerColor = Color.Transparent
		)
	)
}

/**
 * Not interested: a thumbs-down in the top bar. Filled (in the error colour) once marked; tap again
 * to take it back. [round] gives it the same translucent disc as the Back button over the backdrop.
 */
@Composable
private fun NotInterestedButton(active: Boolean, round: Boolean, onClick: () -> Unit) {
	IconButton(
		onClick = onClick,
		colors = if (round) IconButtonDefaults.iconButtonColors(containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(0.4f))
		else IconButtonDefaults.iconButtonColors()
	) {
		Icon(
			imageVector = if (active) Icons.Rounded.ThumbDown else Icons.Outlined.ThumbDown,
			contentDescription = if (active) "Undo not interested" else "Not interested",
			tint = if (active) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
			modifier = Modifier.size(22.dp)
		)
	}
}

/** How long the page takes to fade into a movie's tint. */
private const val TINT_FADE_MS = 1200
