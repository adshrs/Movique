@file:OptIn(ExperimentalMaterial3Api::class)

package org.example.movique.ui

import org.example.movique.util.tools.goBack

import androidx.compose.material.icons.rounded.Tune
import org.example.movique.data.repository.DiscoverFilters
import org.example.movique.data.repository.FollowingRepository
import org.example.movique.data.repository.StreamingServices
import org.example.movique.ui.components.discover.DiscoverFilterSheet
import org.example.movique.ui.components.discover.ServicesSheet
import org.koin.compose.koinInject
import org.example.movique.ui.components.dropdown.CompactMenuItem
import org.example.movique.ui.components.dropdown.CompactDropdownMenu
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlin.time.TimeSource
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.text.font.FontStyle
import org.example.movique.viewmodel.PickCredits
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.draw.shadow
import org.example.movique.ui.components.topbar.BackTopBar
import kotlin.math.abs
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreTime
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WatchLater
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.example.movique.MediaDetailsScreen
import org.example.movique.data.local.MediaSummary
import org.example.movique.data.local.SavedMedia
import org.example.movique.theme.extraColors
import org.example.movique.theme.lightCardShadow
import org.example.movique.theme.Accent
import org.example.movique.theme.topBarTitle
import org.example.movique.ui.components.badge.LibraryStatusBadges
import org.example.movique.ui.components.badge.MediaTypeBadge
import org.example.movique.ui.components.hero.heroPoster
import org.example.movique.ui.components.hero.heroPosterKey
import org.example.movique.util.tools.rememberStepHaptics
import org.example.movique.viewmodel.PickKind
import org.example.movique.viewmodel.PickSource
import org.example.movique.viewmodel.RandomPickState
import org.example.movique.viewmodel.RandomPickViewModel
import org.koin.compose.viewmodel.koinViewModel
import kotlin.math.round

private const val HeroOrigin = "random"
private val CardShape = RoundedCornerShape(20.dp)
private val ShuffleSize = 72.dp

/** The Shuffle icon on gold: the app's navy, readable on both themes' gold. */
private val ShuffleInk = Color(0xFF1C252C)

/** How long a dealt card slides before it flips. */
private const val DealMs = 480L

/** A new pick's reveal (toss, deal, suspense, flip) takes at least this long. */
private const val MinRevealMs = 2100L

/** How long the card takes to turn over. */
private const val FlipMs = 760L

private fun posterUrl(path: String?) = "https://image.tmdb.org/t/p/w500$path"

/** Same size as the details page's backdrop, so opening details finds it already loaded. */
private fun backdropUrl(path: String?) = "https://image.tmdb.org/t/p/w1280$path"

/**
 * The wide card's layout, from its width: a 16:9 backdrop across the top, and the poster
 * overlapping its bottom edge on the left, as on the details page.
 */
private class CardGeometry(val width: Dp, val height: Dp) {
	val backdropHeight = width * 9f / 16f
	val posterWidth = width * 0.3f
	val posterHeight = posterWidth * 1.5f
	/** How far the poster reaches up into the backdrop. */
	val posterOverlap = posterHeight * 0.55f
}
private fun MediaSummary.key() = mediaType to id

/** Random Pick: one title at a time, dealt face down and flipped over, for when you can't decide. */
@Composable
fun RandomPickScreen(navController: NavHostController, initialFilters: DiscoverFilters? = null) {
	val viewModel = koinViewModel<RandomPickViewModel>()
	LaunchedEffect(Unit) { viewModel.start(initialFilters) }
	var showFilters by remember { mutableStateOf(false) }
	var showServices by remember { mutableStateOf(false) }
	val state by viewModel.state.collectAsStateWithLifecycle()
	val saved by viewModel.savedCurrent.collectAsStateWithLifecycle()
	val credits by viewModel.credits.collectAsStateWithLifecycle()
	val latestCredits by rememberUpdatedState(credits)
	val haptics = rememberStepHaptics()
	val context = LocalPlatformContext.current
	val density = LocalDensity.current

	// --- The card and its reveal -------------------------------------------------------------
	// What the card's face shows. It lags behind state.current while the old card is tossed away.
	// Back from details: the pick already revealed shows face up at once.
	val returning = remember { state.current?.key() != null && state.current?.key() == viewModel.revealed }
	var shown by remember { mutableStateOf(if (returning) state.current else null) }
	/** The face-down card is doing its suspense wiggle (its "?" shakes too). */
	var teasing by remember { mutableStateOf(false) }
	var posterReady by remember { mutableStateOf(returning) }
	var animating by remember { mutableStateOf(!returning) }
	val flip = remember { Animatable(if (returning) 180f else 0f) } // 0 = face down, 180 = face up
	val offsetX = remember { Animatable(0f) }
	val tilt = remember { Animatable(0f) }
	val fade = remember { Animatable(1f) }
	val scale = remember { Animatable(1f) }
	var cardWidthPx by remember { mutableFloatStateOf(1000f) }

	LaunchedEffect(state.current?.key(), state.isLoading) {
		val target = state.current
		if (target == null && !state.isLoading || target != null && target.key() == shown?.key()) {
			animating = false // a message replaces the card, or this pick is already showing
			return@LaunchedEffect
		}
		animating = true
		val started = TimeSource.Monotonic.markNow()
		val away = cardWidthPx * 1.3f
		val back = state.movedBack
		// A face-down card is already there (shuffling, or a pick landed while it was being dealt).
		val faceDownAlready = flip.value == 0f && fade.value > 0.99f

		// 1. Toss the old card off the screen (left for a new pick, right when going back).
		if (!faceDownAlready) {
			coroutineScope {
				launch { offsetX.animateTo(if (back) away else -away, tween(320, easing = FastOutLinearInEasing)) }
				launch { tilt.animateTo(if (back) 14f else -14f, tween(320, easing = FastOutLinearInEasing)) }
				launch { fade.animateTo(0f, tween(320)) }
			}
		}

		if (back && target != null) {
			// 2b. "Previous": the earlier card slides back in, already face up.
			shown = target
			posterReady = true
			flip.snapTo(180f)
			offsetX.snapTo(-away * 0.8f)
			tilt.snapTo(-8f)
			fade.snapTo(1f)
			coroutineScope {
				launch { offsetX.animateTo(0f, spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)) }
				launch { tilt.animateTo(0f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow)) }
			}
		} else {
			// 2. Deal a fresh card face down from the right (unless one is already lying there).
			// The new title goes on the hidden face right away, so its poster loads while the card is dealt.
			if (target?.key() != shown?.key()) posterReady = false
			shown = target
			if (!faceDownAlready) {
				flip.snapTo(0f)
				offsetX.snapTo(away * 0.7f)
				tilt.snapTo(10f)
				scale.snapTo(0.9f)
				fade.snapTo(1f)
			}
			// Slide in (or finish sliding in, if a pick landed while it was being dealt). The springs'
			// last wobble carries on under the suspense wiggle. They start right away (UNDISPATCHED): started
			// later, they'd cut into the wiggle's own tilt and scale animations and end the reveal early.
			launch(start = CoroutineStart.UNDISPATCHED) { offsetX.animateTo(0f, spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow)) }
			launch(start = CoroutineStart.UNDISPATCHED) { tilt.animateTo(0f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow)) }
			launch(start = CoroutineStart.UNDISPATCHED) { scale.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow)) }
			if (target == null) return@LaunchedEffect // still shuffling; this runs again when a pick lands
			if (!faceDownAlready) delay(DealMs)

			// 3. Suspense: the face-down card wiggles while its "?" shakes, and meanwhile the poster,
			// credit line and tagline finish loading (so the face doesn't grow lines after it's turned).
			teasing = true
			val flipAt = MinRevealMs - FlipMs // keep the whole reveal to at least MinRevealMs
			try { coroutineScope {
				val ready = async {
					withTimeoutOrNull(3000) {
						snapshotFlow { posterReady && latestCredits.containsKey(target.mediaType to target.id) }.first { it }
					}
				}
				launch { scale.animateTo(1.03f, tween(400, easing = FastOutSlowInEasing)) }
				// Wiggle until the face is ready and it's time to flip, so there's no still pause before the flip.
				var lean = 3.5f
				while (!ready.isCompleted || started.elapsedNow().inWholeMilliseconds < flipAt) {
					tilt.animateTo(lean, tween(120, easing = FastOutSlowInEasing))
					tilt.animateTo(0f, tween(120, easing = FastOutSlowInEasing))
					lean = -lean
				}
				scale.animateTo(1f, tween(160, easing = FastOutSlowInEasing))
			} } finally {
				teasing = false
			}

			// 4. Flip it over with a lift.
			coroutineScope {
				launch { flip.animateTo(180f, tween(FlipMs.toInt(), easing = FastOutSlowInEasing)) }
				launch {
					scale.animateTo(1.08f, tween((FlipMs / 2).toInt(), easing = FastOutSlowInEasing))
					scale.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium))
				}
			}
			haptics.confirm()
		}
		viewModel.markRevealed(target)
		animating = false
	}

	// --- Layout ------------------------------------------------------------------------------
	val systemBottom = WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom).asPaddingValues().calculateBottomPadding()
	val bottomBarSpace = systemBottom // no bottom bar here, just the system's strip
	var headerHeight by remember { mutableStateOf(0.dp) }

	val open: (MediaSummary) -> Unit = { media ->
		navController.navigate(
			MediaDetailsScreen(
				mediaId = media.id,
				mediaType = media.mediaType,
				posterPath = media.posterPath,
				backdropPath = media.backdropPath,
				heroKey = heroPosterKey(HeroOrigin, media.mediaType, media.id)
			)
		)
	}
	val faceUp = shown != null && !animating && flip.value == 180f

	Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
		Column(
			modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
			horizontalAlignment = Alignment.CenterHorizontally
		) {
			Spacer(Modifier.height(headerHeight + 16.dp))
			SourceSwitch(selected = state.source, onSelect = viewModel::setSource)
			Spacer(Modifier.height(16.dp))

			BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
				// As wide as the screen allows; as tall as fits (but not a tower on tall screens).
				val card = CardGeometry(width = maxWidth, height = minOf(maxHeight, maxWidth * 1.3f))
				val cardWidth = card.width
				LaunchedEffect(cardWidth) { cardWidthPx = with(density) { cardWidth.toPx() } }

				when {
					state.noMatches -> Message("Nothing matches", "No titles fit all of these filters.") {
						OutlinedButton(onClick = { showFilters = true }) { Text("Change filters") }
					}
					state.failed -> Message("Couldn't get a pick", "Check your connection and try again.") {
						OutlinedButton(onClick = viewModel::retry) { Text("Try again") }
					}
					state.emptyWatchlist -> Message(
						title = "Nothing to pick",
						body = when (state.kind) {
							PickKind.ALL -> "Your watchlist has no unwatched titles yet."
							PickKind.MOVIES -> "Your watchlist has no unwatched movies."
							PickKind.TV -> "Your watchlist has no unwatched shows."
						}
					) { OutlinedButton(onClick = { viewModel.setSource(PickSource.ANYTHING) }) { Text("Pick from Discover") } }
					else -> Box(
						Modifier
							.width(cardWidth)
							.graphicsLayer {
								translationX = offsetX.value
								rotationZ = tilt.value
								alpha = fade.value
								scaleX = scale.value
								scaleY = scale.value
								// Past halfway the face is showing: turn it back so it isn't mirrored.
								rotationY = if (flip.value < 90f) flip.value else flip.value - 180f
								cameraDistance = 32f * density.density
							}
					) {
						// The next pick's images, drawn invisibly at the card's sizes: they are then in the
						// memory cache exactly as the face will ask for them, and the next reveal never waits.
						state.upNext?.let { next ->
							AsyncImage(
								model = ImageRequest.Builder(context).data(posterUrl(next.posterPath)).build(),
								contentDescription = null,
								contentScale = ContentScale.Crop,
								modifier = Modifier.width(card.posterWidth).height(card.posterHeight).graphicsLayer { alpha = 0f }
							)
							AsyncImage(
								model = ImageRequest.Builder(context).data(backdropUrl(next.backdropPath ?: next.posterPath)).build(),
								contentDescription = null,
								contentScale = ContentScale.Crop,
								modifier = Modifier.width(card.width).height(card.backdropHeight).graphicsLayer { alpha = 0f }
							)
						}
						val media = shown
						// The face is composed as soon as there's a title, so its poster loads while the back still shows.
						if (media != null) {
							CardFace(
								media = media,
								saved = saved.takeIf { media.key() == state.current?.key() },
								credits = credits[media.mediaType to media.id],
								card = card,
								onImagesLoaded = { posterReady = true },
								onClick = { if (faceUp) open(media) },
								modifier = Modifier.graphicsLayer { alpha = if (flip.value >= 90f) 1f else 0f }
							)
						}
						if (flip.value < 90f) {
							CardBack(
								shuffling = state.isLoading || teasing,
								modifier = Modifier.height(card.height).fillMaxWidth()
							)
						}
					}
				}
			}

			Spacer(Modifier.height(20.dp))
			Controls(
				state = state,
				saved = saved,
				busy = animating,
				faceUp = faceUp,
				onPrevious = viewModel::previous,
				onWatchlist = viewModel::toggleWatchlist,
				onShuffle = viewModel::next,
				onSeen = viewModel::markSeen,
				onOpen = { shown?.let(open) }
			)
			Spacer(Modifier.height(bottomBarSpace + 16.dp))
		}

		BackTopBar(
			title = "Random Pick",
			onBack = { navController.goBack() },
			actions = {
				// Discover picks follow the full filters; the watchlist only by kind.
				if (state.source == PickSource.ANYTHING) FiltersPill(state.filters.count) { showFilters = true }
				else KindMenu(state.kind, viewModel::setKind)
			},
			modifier = Modifier.onSizeChanged { headerHeight = with(density) { it.height.toDp() } }
		)
		if (showFilters) {
			val previewCount by viewModel.previewCount.collectAsStateWithLifecycle()
			val services = koinInject<StreamingServices>()
			val chosen by services.selected.collectAsStateWithLifecycle()
			val following = koinInject<FollowingRepository>()
			val followingCount by remember { following.observeAll() }.collectAsStateWithLifecycle(emptyList())
			DiscoverFilterSheet(
				initial = state.filters,
				previewCount = previewCount,
				onDraftChange = viewModel::preview,
				services = chosen,
				followingCount = followingCount.size,
				onManageServices = { showServices = true },
				onApply = { showFilters = false; viewModel.setFilters(it) },
				onDismiss = { showFilters = false },
				forRandomPick = true
			)
		}
		if (showServices) ServicesSheet(onDismiss = { showServices = false })
	}
}

/**
 * Discover / My Watchlist: a pill with a thumb that glides to the picked side. Track and halo as the
 * app's cards; the thumb in the same navy as Home's tab chip.
 */
@Composable
private fun SourceSwitch(selected: PickSource, onSelect: (PickSource) -> Unit) {
	val options = listOf(
		Triple(PickSource.ANYTHING, "Discover", Icons.Rounded.Explore),
		Triple(PickSource.WATCHLIST, "My Watchlist", Icons.Rounded.WatchLater)
	)
	val index = options.indexOfFirst { it.first == selected }
	val position by animateFloatAsState(index.toFloat(), spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow), label = "sourceThumb")
	val shape = CircleShape
	BoxWithConstraints(
		Modifier
			.fillMaxWidth()
			.height(52.dp)
			.lightCardShadow(shape)
			.clip(shape)
			.background(MaterialTheme.colorScheme.surfaceContainer)
			.border(BorderStroke(0.5.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)), shape)
			.padding(5.dp)
	) {
		val half = maxWidth / 2
		// The thumb, moved in the draw phase so gliding never re-lays out the row.
		Box(
			Modifier
				.width(half)
				.fillMaxHeight()
				.graphicsLayer { translationX = position * half.toPx() }
				.clip(shape)
				.background(MaterialTheme.colorScheme.primaryContainer)
		)
		Row(Modifier.fillMaxSize()) {
			options.forEachIndexed { i, (source, label, icon) ->
				// The label brightens as the thumb slides under it.
				val cover = (1f - abs(position - i)).coerceIn(0f, 1f)
				val color = lerp(MaterialTheme.colorScheme.onSurfaceVariant, MaterialTheme.colorScheme.onPrimaryContainer, cover)
				Row(
					modifier = Modifier
						.weight(1f)
						.fillMaxHeight()
						.clip(shape)
						.clickable(indication = null, interactionSource = null) { onSelect(source) },
					horizontalArrangement = Arrangement.Center,
					verticalAlignment = Alignment.CenterVertically
				) {
					Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
					Spacer(Modifier.width(8.dp))
					Text(label, style = MaterialTheme.typography.titleSmall, color = color)
				}
			}
		}
	}
}

/** "Filters" in the top bar while picking from Discover, with how many are set. */
@Composable
private fun FiltersPill(count: Int, onClick: () -> Unit) {
	Box(Modifier.padding(end = 12.dp)) {
		Row(
			modifier = Modifier
				.clip(CircleShape)
				.background(MaterialTheme.colorScheme.primaryContainer)
				.clickable(onClick = onClick)
				.padding(start = 12.dp, end = if (count > 0) 6.dp else 14.dp, top = 6.dp, bottom = 6.dp),
			verticalAlignment = Alignment.CenterVertically
		) {
			Icon(Icons.Rounded.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(18.dp))
			Spacer(Modifier.width(6.dp))
			Text("Filters", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
			if (count > 0) {
				Spacer(Modifier.width(6.dp))
				Box(Modifier.background(MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.14f), CircleShape).padding(horizontal = 7.dp, vertical = 1.dp)) {
					Text("$count", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
				}
			}
		}
	}
}

/** "All ▾" in the top bar while picking from the watchlist: movies, shows, or both. */
@Composable
private fun KindMenu(kind: PickKind, onKind: (PickKind) -> Unit) {
	var open by remember { mutableStateOf(false) }
	Box(Modifier.padding(end = 12.dp)) {
		Row(
			modifier = Modifier
				.clip(CircleShape)
				.background(MaterialTheme.colorScheme.primaryContainer)
				.clickable { open = true }
				.padding(start = 14.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
			verticalAlignment = Alignment.CenterVertically
		) {
			Text(kind.menuLabel, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
			Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Change type", tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(20.dp))
		}
		CompactDropdownMenu(expanded = open, onDismissRequest = { open = false }) {
			PickKind.entries.forEach { option ->
				CompactMenuItem(
					text = option.menuLabel,
					selected = option == kind,
					onClick = { open = false; onKind(option) }
				)
			}
		}
	}
}

private val PickKind.menuLabel: String
	get() = when (this) {
		PickKind.ALL -> "All"
		PickKind.MOVIES -> "Movies"
		PickKind.TV -> "TV Shows"
	}

/** The border and (light mode) shadow of the app's media cards, at this card's size. */
@Composable
private fun Modifier.cardFrame(): Modifier = this
	.lightCardShadow(CardShape)
	.clip(CardShape)
	.border(BorderStroke(0.5.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)), CardShape)

/**
 * The face of the card, wide: the backdrop across the top fading into the card, the poster
 * overlapping its bottom edge (as on the details page) with the title, rating and year beside it,
 * then the overview. Same surface, border and shadow as the app's media cards.
 */
@Composable
private fun CardFace(
	media: MediaSummary,
	saved: SavedMedia?,
	credits: PickCredits?,
	card: CardGeometry,
	onImagesLoaded: () -> Unit,
	onClick: () -> Unit,
	modifier: Modifier = Modifier
) {
	// Both images (or their failures) count; the card flips once both are in.
	var loaded by remember(media.key()) { mutableIntStateOf(0) }
	val onLoaded: () -> Unit = { if (++loaded == 2) onImagesLoaded() }
	val surface = MaterialTheme.colorScheme.surfaceContainer
	val posterShape = RoundedCornerShape(12.dp)
	Box(
		modifier = modifier
			.fillMaxWidth()
			.height(card.height)
			.cardFrame()
			.background(surface)
			.clickable(indication = null, interactionSource = null, onClick = onClick)
	) {
		// Backdrop (the poster stands in when a title has none), fading into the card at the bottom.
		Box(Modifier.fillMaxWidth().height(card.backdropHeight)) {
			AsyncImage(
				model = ImageRequest.Builder(LocalPlatformContext.current).data(backdropUrl(media.backdropPath ?: media.posterPath)).build(),
				contentDescription = null,
				contentScale = ContentScale.Crop,
				onSuccess = { onLoaded() },
				onError = { onLoaded() },
				modifier = Modifier.fillMaxSize()
			)
			Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.45f to Color.Transparent, 1f to surface)))
			MediaTypeBadge(
				mediaType = media.mediaType,
				textStyle = MaterialTheme.typography.labelLarge,
				modifier = Modifier.align(Alignment.TopStart).padding(12.dp)
			)
		}

		Column(Modifier.fillMaxSize()) {
			Spacer(Modifier.height(card.backdropHeight - card.posterOverlap))
			Row(
				modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
				verticalAlignment = Alignment.Bottom
			) {
				Box(
					Modifier
						.width(card.posterWidth)
						.height(card.posterHeight)
						.heroPoster(heroPosterKey(HeroOrigin, media.mediaType, media.id))
						.shadow(8.dp, posterShape, clip = false)
						.clip(posterShape)
						.border(BorderStroke(0.5.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)), posterShape)
						.background(MaterialTheme.colorScheme.surfaceVariant)
				) {
					AsyncImage(
						model = ImageRequest.Builder(LocalPlatformContext.current).data(posterUrl(media.posterPath)).build(),
						contentDescription = media.title,
						contentScale = ContentScale.Crop,
						onSuccess = { onLoaded() },
						onError = { onLoaded() },
						modifier = Modifier.fillMaxSize()
					)
				}
				Spacer(Modifier.width(14.dp))
				Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
					Text(
						text = media.title,
						style = MaterialTheme.typography.titleLarge,
						color = MaterialTheme.colorScheme.onSurface,
						maxLines = 3,
						overflow = TextOverflow.Ellipsis
					)
					Row(verticalAlignment = Alignment.CenterVertically) {
						Icon(Icons.Rounded.Star, contentDescription = "Rating", tint = MaterialTheme.extraColors.ratingGold, modifier = Modifier.size(18.dp))
						Spacer(Modifier.width(4.dp))
						Text(
							text = media.voteAverage?.takeIf { it > 0 }?.let { "${round(it * 10) / 10}" } ?: "–",
							style = MaterialTheme.typography.titleSmall,
							color = MaterialTheme.colorScheme.onSurface
						)
						media.releaseDate?.take(4)?.takeIf { it.length == 4 }?.let { year ->
							Text("  ·  $year", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
						}
					}
					if (credits != null && credits.by.isNotEmpty()) {
						Text(
							text = "${credits.byLabel} ${credits.by.take(2).joinToString(", ")}",
							style = MaterialTheme.typography.labelLarge,
							color = MaterialTheme.colorScheme.tertiary,
							maxLines = 2,
							overflow = TextOverflow.Ellipsis
						)
					}
					LibraryStatusBadges(saved = saved)
				}
			}
			Spacer(Modifier.height(14.dp))
			// Tagline, then the full overview; it scrolls inside the card when it's longer than the space left.
			// Tagline, then the overview, which fills what's left and ends in an ellipsis if it doesn't fit.
			Column(
				modifier = Modifier
					.weight(1f)
					.fillMaxWidth()
					.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
				verticalArrangement = Arrangement.spacedBy(8.dp)
			) {
				credits?.tagline?.let { tagline ->
					Text(
						text = tagline,
						style = MaterialTheme.typography.labelLarge,
						fontStyle = FontStyle.Italic,
						color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f),
						maxLines = 2,
						overflow = TextOverflow.Ellipsis
					)
				}
				Text(
					text = media.overview?.takeIf { it.isNotBlank() } ?: "No overview yet.",
					style = MaterialTheme.typography.bodyMedium,
					color = MaterialTheme.colorScheme.onSurfaceVariant,
					overflow = TextOverflow.Ellipsis,
					modifier = Modifier.weight(1f, fill = false)
				)
			}
		}
	}
}

/** Confetti on the card back: x, y (fractions of the card), size in dp, kind (0 dot, 1 pill, 2 plus, 3 ring), colour slot. */
private val Confetti = listOf(
	floatArrayOf(0.12f, 0.10f, 8f, 0f, 0f), floatArrayOf(0.30f, 0.20f, 12f, 2f, 1f), floatArrayOf(0.78f, 0.08f, 14f, 1f, 2f),
	floatArrayOf(0.90f, 0.26f, 6f, 0f, 1f), floatArrayOf(0.62f, 0.16f, 10f, 3f, 0f), floatArrayOf(0.08f, 0.40f, 12f, 1f, 1f),
	floatArrayOf(0.92f, 0.52f, 12f, 2f, 0f), floatArrayOf(0.14f, 0.70f, 10f, 3f, 2f), floatArrayOf(0.84f, 0.76f, 8f, 0f, 2f),
	floatArrayOf(0.26f, 0.88f, 14f, 1f, 0f), floatArrayOf(0.56f, 0.92f, 6f, 0f, 1f), floatArrayOf(0.74f, 0.90f, 12f, 2f, 2f),
	floatArrayOf(0.40f, 0.06f, 6f, 0f, 2f), floatArrayOf(0.06f, 0.92f, 8f, 0f, 1f)
)

/**
 * The back of the card: soft gold and teal glows drifting over the navy, confetti, and a big gold "?" in a
 * glassy badge with a dashed orbit around it. While a pick is on its way the glows drift faster, the orbit
 * spins, the "?" wobbles and the card breathes.
 */
@Composable
private fun CardBack(shuffling: Boolean, modifier: Modifier = Modifier) {
	val motion = rememberInfiniteTransition(label = "cardBack")
	val breathe by motion.animateFloat(1f, 0.97f, infiniteRepeatable(tween(700, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "breathe")
	val drift by motion.animateFloat(0f, 1f, infiniteRepeatable(tween(if (shuffling) 2400 else 6000, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "drift")
	val orbit by motion.animateFloat(0f, 360f, infiniteRepeatable(tween(if (shuffling) 1600 else 9000, easing = LinearEasing)), label = "orbit")
	val wobble by motion.animateFloat(-10f, 10f, infiniteRepeatable(tween(260, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "wobble")
	val bob by motion.animateFloat(-3f, 3f, infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "bob")

	val base = MaterialTheme.colorScheme.primaryContainer
	val ink = MaterialTheme.colorScheme.onPrimaryContainer
	val gold = Accent.gold
	val teal = Accent.teal
	val confettiColors = listOf(gold, teal, ink.copy(alpha = 0.5f))
	Box(
		modifier = modifier
			.graphicsLayer { if (shuffling) { scaleX = breathe; scaleY = breathe } }
			.cardFrame()
			.background(base)
			.drawBehind {
				// Two soft glows that drift across the card.
				val r = size.maxDimension * 0.55f
				val goldAt = Offset(size.width * (0.15f + 0.25f * drift), size.height * (0.18f + 0.12f * drift))
				val tealAt = Offset(size.width * (0.88f - 0.25f * drift), size.height * (0.85f - 0.15f * drift))
				drawCircle(Brush.radialGradient(listOf(gold.copy(alpha = 0.38f), Color.Transparent), goldAt, r), r, goldAt)
				drawCircle(Brush.radialGradient(listOf(teal.copy(alpha = 0.45f), Color.Transparent), tealAt, r), r, tealAt)

				// Confetti, bobbing gently.
				Confetti.forEachIndexed { i, (fx, fy, dp, kind, slot) ->
					val c = confettiColors[slot.toInt()].copy(alpha = 0.75f)
					val at = Offset(size.width * fx, size.height * fy + (if (i % 2 == 0) bob else -bob).dp.toPx())
					val d = dp.dp.toPx()
					when (kind.toInt()) {
						0 -> drawCircle(c, d / 2, at)
						1 -> rotate(if (i % 2 == 0) 35f else -30f, at) {
							drawRoundRect(c, Offset(at.x - d / 2, at.y - d / 6), Size(d, d / 3), CornerRadius(d / 6))
						}
						2 -> {
							val w = d / 4
							drawRoundRect(c, Offset(at.x - d / 2, at.y - w / 2), Size(d, w), CornerRadius(w / 2))
							drawRoundRect(c, Offset(at.x - w / 2, at.y - d / 2), Size(w, d), CornerRadius(w / 2))
						}
						else -> drawCircle(c, d / 2, at, style = Stroke(d / 5))
					}
				}
			},
		contentAlignment = Alignment.Center
	) {
		Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp)) {
			Box(contentAlignment = Alignment.Center, modifier = Modifier.size(150.dp)) {
				// Dashed orbit with a gold moon riding it.
				Box(
					Modifier
						.fillMaxSize()
						.graphicsLayer { rotationZ = orbit }
						.drawBehind {
							val radius = size.minDimension / 2 - 6.dp.toPx()
							drawCircle(
								ink.copy(alpha = 0.3f), radius,
								style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 8.dp.toPx())))
							)
							drawCircle(gold, 6.dp.toPx(), Offset(center.x, center.y - radius))
							drawCircle(teal, 4.dp.toPx(), Offset(center.x, center.y + radius))
						}
				)
				// Glassy badge with the "?".
				Box(
					contentAlignment = Alignment.Center,
					modifier = Modifier
						.size(104.dp)
						.clip(CircleShape)
						.background(Brush.linearGradient(listOf(ink.copy(alpha = 0.16f), ink.copy(alpha = 0.04f))))
						.border(1.dp, ink.copy(alpha = 0.22f), CircleShape)
				) {
					Text(
						text = "?",
						color = gold,
						fontSize = 64.sp,
						fontWeight = FontWeight.Black,
						style = MaterialTheme.typography.topBarTitle,
						modifier = Modifier.graphicsLayer { rotationZ = if (shuffling) wobble else bob * 2 }
					)
				}
			}
			Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
				Text(
					text = "Roll the reel",
					style = MaterialTheme.typography.topBarTitle,
					color = ink,
					fontSize = MaterialTheme.typography.headlineSmall.fontSize
				)
				Text(
					text = if (shuffling) "Shuffling the deck…" else "Scenedot · Random Pick",
					style = MaterialTheme.typography.labelLarge,
					color = ink.copy(alpha = 0.6f)
				)
			}
		}
	}
}

/** Previous · Watchlist · Shuffle · Seen it · Details. Locked while a card is being dealt. */
@Composable
private fun Controls(
	state: RandomPickState,
	saved: SavedMedia?,
	busy: Boolean,
	faceUp: Boolean,
	onPrevious: () -> Unit,
	onWatchlist: () -> Unit,
	onShuffle: () -> Unit,
	onSeen: () -> Unit,
	onOpen: () -> Unit
) {
	val spin = remember { Animatable(0f) }
	val scope = rememberCoroutineScope()
	val onWatchlistNow = saved?.isWatchlist == true
	Row(
		modifier = Modifier.fillMaxWidth(),
		horizontalArrangement = Arrangement.SpaceEvenly,
		verticalAlignment = Alignment.Top
	) {
		RoundAction(Icons.AutoMirrored.Rounded.Undo, "Previous", size = 46.dp, enabled = faceUp && state.canGoBack, onClick = onPrevious)
		RoundAction(
			icon = if (onWatchlistNow) Icons.Rounded.WatchLater else Icons.Rounded.MoreTime,
			label = "Watchlist",
			size = 56.dp,
			enabled = faceUp,
			active = onWatchlistNow,
			onClick = onWatchlist
		)
		RoundAction(
			icon = Icons.Rounded.Shuffle,
			label = "Shuffle",
			size = ShuffleSize,
			enabled = !busy && !state.isLoading,
			primary = true,
			iconRotation = { spin.value },
			onClick = {
				scope.launch { spin.snapTo(0f); spin.animateTo(360f, tween(700, easing = FastOutSlowInEasing)) }
				onShuffle()
			}
		)
		RoundAction(Icons.Rounded.Visibility, "Seen it", size = 56.dp, enabled = faceUp, onClick = onSeen)
		RoundAction(Icons.Rounded.ChevronRight, "Details", size = 46.dp, enabled = faceUp, onClick = onOpen)
	}
}

@Composable
private fun RoundAction(
	icon: ImageVector,
	label: String,
	size: Dp,
	enabled: Boolean,
	active: Boolean = false,
	primary: Boolean = false,
	iconRotation: () -> Float = { 0f },
	onClick: () -> Unit
) {
	val scheme = MaterialTheme.colorScheme
	val gold = Accent.gold
	// Shuffle wears the app's gold accent (the colour of its loaders) so it stands out from the navy row.
	val fill: Brush = when {
		primary -> SolidColor(gold)
		active -> SolidColor(scheme.primary)
		else -> SolidColor(scheme.primaryContainer)
	}
	val content = when {
		primary -> ShuffleInk
		active -> scheme.onPrimary
		else -> scheme.onPrimaryContainer
	}
	// Locked buttons dim a little rather than greying out, so the row doesn't flash on every deal.
	val dim = if (enabled) 1f else if (primary) 0.75f else 0.4f
	Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
		// Every circle sits centred in the big one's height, so the labels line up.
		Box(Modifier.height(ShuffleSize), contentAlignment = Alignment.Center) {
		Box(
			modifier = Modifier
				.size(size)
				// The glow sits outside the dimming layer, whose bounds would clip it into a square.
				.then(
					if (primary) Modifier.goldGlow(gold, if (enabled) 1f else 0.35f)
					else Modifier
				)
				.graphicsLayer { alpha = dim }
				.clip(CircleShape)
				.background(fill)
				.clickable(enabled = enabled, onClick = onClick),
			contentAlignment = Alignment.Center
		) {
			Icon(
				icon,
				contentDescription = label,
				tint = content,
				modifier = Modifier.size(size * 0.45f).graphicsLayer { rotationZ = iconRotation() }
			)
		}
		}
		Text(
			text = label,
			style = MaterialTheme.typography.labelMedium,
			fontWeight = if (primary) FontWeight.SemiBold else null,
			color = scheme.onSurfaceVariant.copy(alpha = if (enabled) 1f else 0.5f)
		)
	}
}

@Composable
private fun Message(title: String, body: String, action: @Composable () -> Unit) {
	Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
		Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
		Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
		Spacer(Modifier.height(4.dp))
		action()
	}
}

/** How the halo fades from the button's centre outwards: a smoothstep curve, squared, so there's no visible edge. */
private val GlowFalloff: List<Float> = List(13) { i ->
	val t = i / 12f
	val smooth = t * t * (3 - 2 * t)
	(1 - smooth) * (1 - smooth)
}

/**
 * A soft gold halo around a round button, drawn past its edge with a long eased fade.
 * [strength] 0..1 (the halo dims while the button is locked).
 */
private fun Modifier.goldGlow(gold: Color, strength: Float): Modifier = drawBehind {
	val radius = size.minDimension / 2 * 1.7f
	drawCircle(
		brush = Brush.radialGradient(
			*GlowFalloff.mapIndexed { i, f -> i / 12f to gold.copy(alpha = 0.5f * strength * f) }.toTypedArray(),
			center = center,
			radius = radius
		),
		radius = radius
	)
}

