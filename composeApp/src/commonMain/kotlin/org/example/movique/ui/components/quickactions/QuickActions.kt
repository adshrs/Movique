package org.example.movique.ui.components.quickactions

import org.example.movique.ui.components.bottombar.LocalBottomBarVisible
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.Text
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import org.example.movique.ui.components.badge.LibraryStatusProvider

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MoreTime
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WatchLater
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.example.movique.data.local.MediaSummary
import org.example.movique.theme.LocalIsDarkTheme
import org.example.movique.theme.extraColors
import org.example.movique.ui.components.library.LibrarySnackbar
import org.example.movique.ui.components.library.RatingSheet
import org.example.movique.util.tools.rememberStepHaptics
import org.example.movique.viewmodel.QuickActionsViewModel
import org.koin.compose.viewmodel.koinViewModel
import kotlin.math.roundToInt

/** A card asking for quick actions: what it shows, where it is on screen, and how to draw it again. */
class QuickActionTarget(
	val media: MediaSummary,
	val bounds: Rect, // in window pixels
	/** Opens the title's details; null = no View button in the popup. */
	val onView: (() -> Unit)? = null,
	val card: @Composable () -> Unit
)

@Stable
class QuickActionsState {
	var target by mutableStateOf<QuickActionTarget?>(null)
		private set

	fun show(target: QuickActionTarget) {
		this.target = target
	}

	fun dismiss() {
		closeInstantly = false
		target = null
	}

	/**
	 * Closes at once, with no fade: for opening the title's details, whose poster flies out of the
	 * card underneath. A closing popup would leave its copy of the card (and the blur) over the flight.
	 */
	fun dismissForNavigation() {
		closeInstantly = true
		target = null
	}

	internal var closeInstantly = false
		private set
}

/** Null outside [QuickActionsHost] (e.g. previews): cards then hide their quick-action button's effect. */
val LocalQuickActions = staticCompositionLocalOf<QuickActionsState?> { null }

private val PillShape = RoundedCornerShape(50)
private val PillGap = 10.dp
private val CaretSize = 7.dp
/** Downward triangle under the pill, pointing at the card. */
private val CaretShape = GenericShape { size, _ ->
	moveTo(0f, 0f); lineTo(size.width, 0f); lineTo(size.width / 2f, size.height); close()
}
private val EdgeMargin = 12.dp

/**
 * Hosts the card quick-actions popup over the whole app: while it is open, the app behind is blurred
 * and dimmed, the chosen card is drawn again in front, lifted, and a compact action pill floats just
 * above it (below it when there's no room). Tap outside or press back to close.
 */
@Composable
fun QuickActionsHost(content: @Composable () -> Unit) {
	val state = remember { QuickActionsState() }
	val viewModel = koinViewModel<QuickActionsViewModel>()
	val snackbarHostState = remember { SnackbarHostState() }
	val savedMedia by viewModel.savedMedia.collectAsStateWithLifecycle()
	val notInterested by viewModel.isNotInterested.collectAsStateWithLifecycle()
	val haptics = rememberStepHaptics()

	// The last target stays drawn while the closing animation runs.
	var shown by remember { mutableStateOf<QuickActionTarget?>(null) }
	val progress = remember { Animatable(0f) }
	LaunchedEffect(state.target) {
		val target = state.target
		viewModel.select(target?.media)
		if (target != null) {
			haptics.popup()
			shown = target
			progress.animateTo(1f, spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow))
		} else if (state.closeInstantly) {
			progress.snapTo(0f)
			shown = null
		} else {
			progress.animateTo(0f, tween(durationMillis = 180))
			shown = null
		}
	}

	LaunchedEffect(Unit) {
		viewModel.events.collect { event ->
			snackbarHostState.currentSnackbarData?.dismiss()
			launch {
				val result = snackbarHostState.showSnackbar(
					event.message,
					actionLabel = if (event.undo != null) "Undo" else null,
					duration = SnackbarDuration.Short
				)
				if (result == SnackbarResult.ActionPerformed) event.undo?.invoke()
			}
		}
	}

	// Back (button or gesture) closes the popup instead of leaving the screen.
	NavigationBackHandler(
		state = rememberNavigationEventState(NavigationEventInfo.None),
		isBackEnabled = state.target != null,
		onBackCompleted = state::dismiss
	)

	val density = LocalDensity.current
	val maxBlurPx = with(density) { 2.dp.toPx() }
	val scrim = if (LocalIsDarkTheme.current) Color.Black.copy(alpha = 0.55f) else Color(0xFF1C252C).copy(alpha = 0.35f)

	LibraryStatusProvider {
	Box(Modifier.fillMaxSize()) {
		// The app, blurred behind the popup (draw phase only: no recomposition while it animates).
		Box(
			Modifier
				.fillMaxSize()
				.graphicsLayer {
					val radius = progress.value * maxBlurPx
					renderEffect = if (radius > 0.5f) BlurEffect(radius, radius, TileMode.Decal) else null
				}
		) {
			androidx.compose.runtime.CompositionLocalProvider(LocalQuickActions provides state) { content() }
		}

		val target = shown
		if (target != null) {
			// Dim + tap-outside-to-close.
			Box(
				Modifier
					.fillMaxSize()
					.drawBehind { drawRect(scrim.copy(alpha = scrim.alpha * progress.value)) }
					.clickable(
						interactionSource = remember { MutableInteractionSource() },
						indication = null,
						onClickLabel = "Close quick actions",
						onClick = state::dismiss
					)
			)
			Spotlight(
				target = target,
				progress = { progress.value },
				saved = savedMedia,
				notInterested = notInterested,
				viewModel = viewModel,
				onDismiss = state::dismiss,
				onNavigate = state::dismissForNavigation
			)
		}

		SnackbarHost(
			hostState = snackbarHostState,
			modifier = Modifier
				.align(Alignment.BottomCenter)
				.navigationBarsPadding()
				.padding(bottom = if (LocalBottomBarVisible.current) 64.dp else 16.dp)
		) { LibrarySnackbar(it) }
	}
	}
}

/** The lifted card and its action pill, placed around the card's on-screen bounds. */
@Composable
private fun Spotlight(
	target: QuickActionTarget,
	progress: () -> Float,
	saved: org.example.movique.data.local.SavedMedia?,
	notInterested: Boolean,
	viewModel: QuickActionsViewModel,
	onDismiss: () -> Unit,
	onNavigate: () -> Unit
) {
	val density = LocalDensity.current
	val safeTop = WindowInsets.statusBars.getTop(density) + with(density) { 8.dp.roundToPx() }
	var showRating by remember { mutableStateOf(false) }
	val haptics = rememberStepHaptics()
	val media = target.media

	Layout(
		content = {
			// 0: the card, drawn again in front of the blur
			Box(
				Modifier
					.graphicsLayer {
						val p = progress()
						scaleX = 1f + 0.04f * p
						scaleY = 1f + 0.04f * p
						shadowElevation = 18.dp.toPx() * p
						shape = RoundedCornerShape(12.dp)
						clip = false
					}
			) { target.card() }
			// 1: pointer from the pill to the card
			Box(
				Modifier
					.size(width = CaretSize * 2, height = CaretSize)
					.background(MaterialTheme.colorScheme.surfaceContainerHigh, CaretShape)
			)
			// 2: the action pill
			ActionPill(
				saved = saved,
				progress = progress,
				onFavorite = { haptics.click(); viewModel.toggleFavorite(media) },
				onWatched = { haptics.click(); viewModel.toggleWatched(media) },
				onRate = { showRating = true },
				onWatchlist = { haptics.click(); viewModel.toggleWatchlist(media) },
				notInterested = notInterested,
				onNotInterested = { haptics.click(); viewModel.toggleNotInterested(media) },
				onView = target.onView?.let { view -> { onNavigate(); view() } }
			)
		}
	) { measurables, constraints ->
		val b = target.bounds
		val card = measurables[0].measure(Constraints.fixed(b.width.roundToInt(), b.height.roundToInt()))
		val caret = measurables[1].measure(Constraints())
		val pill = measurables[2].measure(Constraints())
		val gap = (PillGap + CaretSize).roundToPx()
		val margin = EdgeMargin.roundToPx()
		val above = b.top - pill.height - gap >= safeTop
		val pillY = if (above) b.top - pill.height - gap else b.bottom + gap
		val pillX = (b.center.x - pill.width / 2f).roundToInt()
			.coerceIn(margin, (constraints.maxWidth - pill.width - margin).coerceAtLeast(margin))
		layout(constraints.maxWidth, constraints.maxHeight) {
			card.place(IntOffset(b.left.roundToInt(), b.top.roundToInt()))
			// Pointer at the card's centre, kept within the pill's straight edge.
			val radius = pill.height / 2
			val caretX = (b.center.x - caret.width / 2f).roundToInt()
				.coerceIn(pillX + radius - caret.width / 2, pillX + pill.width - radius - caret.width / 2)
			val caretY = if (above) pillY.roundToInt() + pill.height - 1 else pillY.roundToInt() - caret.height + 1
			caret.placeWithLayer(caretX, caretY) {
				alpha = progress().coerceIn(0f, 1f)
				rotationZ = if (above) 0f else 180f
				translationY = (1f - progress()) * (if (above) 12.dp.toPx() else -12.dp.toPx())
			}
			pill.placeWithLayer(pillX, pillY.roundToInt()) {
				val p = progress()
				alpha = p.coerceIn(0f, 1f)
				val s = 0.85f + 0.15f * p
				scaleX = s; scaleY = s
				// Grows out of the card it belongs to.
				val originX = ((b.center.x - pillX) / pill.width).coerceIn(0f, 1f)
				transformOrigin = TransformOrigin(originX, if (above) 1f else 0f)
				translationY = (1f - p) * (if (above) 12.dp.toPx() else -12.dp.toPx())
			}
		}
	}

	if (showRating) {
		RatingSheet(
			media = media,
			saved = saved,
			onSave = { rating -> viewModel.setRating(media, rating); showRating = false },
			onDismiss = { showRating = false }
		)
	}
}

@Composable
private fun ActionPill(
	saved: org.example.movique.data.local.SavedMedia?,
	progress: () -> Float,
	onFavorite: () -> Unit,
	onWatched: () -> Unit,
	onRate: () -> Unit,
	onWatchlist: () -> Unit,
	notInterested: Boolean,
	onNotInterested: () -> Unit,
	onView: (() -> Unit)?
) {
	val primary = MaterialTheme.colorScheme.primary
	val divider = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)
	Row(
		modifier = Modifier
			.shadow(12.dp, PillShape, clip = false)
			.background(MaterialTheme.colorScheme.surfaceContainerHigh, PillShape)
			.border(BorderStroke(0.5.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)), PillShape)
			.padding(horizontal = 6.dp, vertical = 4.dp),
		verticalAlignment = Alignment.CenterVertically,
		horizontalArrangement = Arrangement.spacedBy(2.dp)
	) {
		PillAction(
			active = saved?.isFavorite == true,
			activeIcon = Icons.Rounded.Favorite, inactiveIcon = Icons.Rounded.FavoriteBorder,
			activeColor = MaterialTheme.extraColors.heartRed, inactiveColor = primary,
			description = if (saved?.isFavorite == true) "Remove from favorites" else "Add to favorites",
			onClick = onFavorite
		)
		PillAction(
			active = saved?.isWatched == true,
			activeIcon = Icons.Rounded.Visibility, inactiveIcon = Icons.Outlined.Visibility,
			activeColor = primary, inactiveColor = primary,
			description = if (saved?.isWatched == true) "Mark as not watched" else "Mark as watched",
			onClick = onWatched
		)
		VerticalDivider(Modifier.size(width = 0.5.dp, height = 22.dp), color = divider)
		PillAction(
			active = saved?.userRating != null,
			activeIcon = Icons.Rounded.Star, inactiveIcon = Icons.Rounded.StarOutline,
			activeColor = MaterialTheme.extraColors.ratingGold, inactiveColor = primary,
			description = saved?.userRating?.let { "Your rating: $it of 5. Change rating" } ?: "Rate",
			onClick = onRate,
			role = Role.Button
		)
		VerticalDivider(Modifier.size(width = 0.5.dp, height = 22.dp), color = divider)
		PillAction(
			active = saved?.isWatchlist == true,
			activeIcon = Icons.Rounded.WatchLater, inactiveIcon = Icons.Rounded.MoreTime,
			activeColor = primary, inactiveColor = primary,
			description = if (saved?.isWatchlist == true) "Remove from watchlist" else "Add to watchlist",
			onClick = onWatchlist
		)
		VerticalDivider(Modifier.size(width = 0.5.dp, height = 22.dp), color = divider)
		PillAction(
			active = notInterested,
			activeIcon = Icons.Rounded.ThumbDown, inactiveIcon = Icons.Outlined.ThumbDown,
			activeColor = MaterialTheme.colorScheme.error, inactiveColor = primary,
			description = if (notInterested) "Undo not interested" else "Not interested",
			onClick = onNotInterested
		)
		if (onView != null) {
			Spacer(Modifier.width(4.dp))
			ViewAction(onView)
		}
	}
}

/** "View": opens the details. The main action, so it's a filled chip at the end of the pill. */
@Composable
private fun ViewAction(onClick: () -> Unit) {
	Row(
		modifier = Modifier
			.height(36.dp)
			.clip(PillShape)
			.background(MaterialTheme.colorScheme.primary)
			.clickable(role = Role.Button, onClickLabel = "View details", onClick = onClick)
			.padding(start = 14.dp, end = 8.dp),
		verticalAlignment = Alignment.CenterVertically,
		horizontalArrangement = Arrangement.spacedBy(2.dp)
	) {
		Text(
			text = "View",
			style = MaterialTheme.typography.labelLarge,
			fontWeight = FontWeight.SemiBold,
			color = MaterialTheme.colorScheme.onPrimary
		)
		Icon(
			Icons.Rounded.ChevronRight,
			contentDescription = null,
			modifier = Modifier.size(20.dp),
			tint = MaterialTheme.colorScheme.onPrimary
		)
	}
}

@Composable
private fun PillAction(
	active: Boolean,
	activeIcon: ImageVector,
	inactiveIcon: ImageVector,
	activeColor: Color,
	inactiveColor: Color,
	description: String,
	onClick: () -> Unit,
	role: Role = Role.Switch
) {
	Box(
		modifier = Modifier
			.size(44.dp) // minimum touch target
			.clickable(
				interactionSource = remember { MutableInteractionSource() },
				indication = null,
				role = role,
				onClickLabel = description,
				onClick = onClick
			),
		contentAlignment = Alignment.Center
	) {
		AnimatedContent(
			targetState = active,
			transitionSpec = {
				if (targetState) (scaleIn(spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium), initialScale = 0.6f) + fadeIn())
					.togetherWith(fadeOut())
				else fadeIn().togetherWith(fadeOut())
			},
			label = description
		) { isActive ->
			Icon(
				imageVector = if (isActive) activeIcon else inactiveIcon,
				contentDescription = description,
				modifier = Modifier.size(24.dp),
				tint = if (isActive) activeColor else inactiveColor
			)
		}
	}
}
