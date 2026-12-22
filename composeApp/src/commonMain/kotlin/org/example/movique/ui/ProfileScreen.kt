@file:OptIn(ExperimentalMaterial3Api::class)

package org.example.movique.ui

import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Close
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.IconButton
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.window.Dialog
import org.example.movique.util.tools.fullScreenDialogProperties
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.Image
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import org.example.movique.data.repository.ProfilePhoto
import org.example.movique.ui.components.profile.rememberPhotoPicker
import org.example.movique.ui.components.profile.rememberProfilePhoto
import org.example.movique.ui.components.settingsoption.SettingsRow
import androidx.compose.material.icons.rounded.WatchLater
import androidx.compose.material.icons.rounded.Favorite
import org.example.movique.viewmodel.ratingText
import org.example.movique.viewmodel.hoursText
import org.example.movique.viewmodel.compactCount
import org.example.movique.viewmodel.LibraryTabRequest
import org.example.movique.viewmodel.LibraryTab
import androidx.compose.material3.VerticalDivider
import androidx.compose.foundation.layout.IntrinsicSize
import org.example.movique.viewmodel.ProfileStats
import org.example.movique.ui.components.profile.timeAgo
import org.example.movique.ui.components.profile.tint
import org.example.movique.ui.components.profile.shortPhrase
import org.example.movique.ui.components.profile.icon
import org.example.movique.ui.components.profile.Label
import org.example.movique.ui.components.profile.TimelineStop
import org.example.movique.ui.components.profile.ActivityTimeline
import org.example.movique.data.local.Activity
import org.example.movique.ActivityScreen
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import kotlinx.coroutines.flow.distinctUntilChanged
import org.example.movique.AboutScreen
import org.example.movique.FavoritesScreen
import org.example.movique.FollowingScreen
import org.example.movique.FranchisesScreen
import org.example.movique.MediaDetailsScreen
import org.example.movique.YourTasteScreen
import org.example.movique.data.local.SavedMedia
import org.example.movique.data.repository.StreamingServices
import org.example.movique.networking.APP_VERSION
import org.example.movique.theme.Accent
import org.example.movique.theme.TopBarHeight
import org.example.movique.theme.lightCardShadow
import org.example.movique.theme.titleRegular
import org.example.movique.ui.components.discover.ServicesSheet
import org.example.movique.ui.components.profile.TopFiveFan
import org.example.movique.ui.components.profile.TopFiveSheet
import org.example.movique.ui.components.profile.PosterWall
import org.example.movique.ui.components.profile.ProfilePoster
import org.example.movique.ui.components.profile.SectionLabel
import org.example.movique.ui.components.sheet.MoviqueBottomSheet
import org.example.movique.ui.components.topbar.FloatingBackBar
import org.example.movique.ui.components.topbar.RevealTitleBar
import org.example.movique.viewmodel.ProfileState
import org.example.movique.viewmodel.ProfileTaste
import org.example.movique.viewmodel.ProfileViewModel
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.qualifier.named
import kotlin.math.roundToInt
import kotlin.time.Clock

private const val RepoUrl = "https://github.com/adshrs/Movique"

/** How tall the poster wall is, under the status bar. */
private val WallHeight = 236.dp

/**
 * Profile: a wall of your posters with you in front of it, your numbers, your top 5 fanned like a
 * hand of cards, your latest activity on a timeline, and your taste. Then the ways into your
 * other pages.
 */
@Composable
fun ProfileScreen(navController: NavHostController, innerPadding: PaddingValues) {
	val viewModel = koinViewModel<ProfileViewModel>()
	val state by viewModel.state.collectAsStateWithLifecycle()
	val streaming = koinInject<StreamingServices>()
	val myServices by streaming.selected.collectAsState()
	var showServices by remember { mutableStateOf(false) }
	if (showServices) ServicesSheet(onDismiss = { showServices = false })
	var editingName by rememberSaveable { mutableStateOf(false) }
	if (editingName) NameSheet(state.name.orEmpty(), onSave = { viewModel.setName(it); editingName = false }, onDismiss = { editingName = false })

	// The photo: chosen from the system picker, kept on this device only.
	val profilePhoto = koinInject<ProfilePhoto>()
	val photo = rememberProfilePhoto()
	val photoScope = rememberCoroutineScope()
	val pickPhoto = rememberPhotoPicker { jpeg -> photoScope.launch { profilePhoto.set(jpeg) } }
	var photoSheet by rememberSaveable { mutableStateOf(false) }
	var viewingPhoto by rememberSaveable { mutableStateOf(false) }
	if (viewingPhoto) photo?.let { PhotoViewer(it, onDismiss = { viewingPhoto = false }) }
	if (photoSheet) {
		EditProfileSheet(
			hasPhoto = photo != null,
			hasName = state.name != null,
			onChoose = { photoSheet = false; pickPhoto() },
			onRemove = { photoSheet = false; photoScope.launch { profilePhoto.clear() } },
			onEditName = { photoSheet = false; editingName = true },
			onDismiss = { photoSheet = false }
		)
	}

	// The top 5 sheet: null closed, else whether it opens straight on picking a title.
	var topSheet by rememberSaveable { mutableStateOf<Boolean?>(null) }
	topSheet?.let { picking ->
		TopFiveSheet(
			picks = state.topFive,
			candidates = state.candidates,
			startPicking = picking,
			onAdd = viewModel::addToTopFive,
			onRemove = viewModel::removeFromTopFive,
			onArrange = viewModel::arrangeTopFive,
			onDismiss = { topSheet = null }
		)
	}
	fun openPick(poster: ProfilePoster) {
		val pick = state.topFive.firstOrNull { "${it.mediaType}:${it.id}" == poster.key } ?: return
		navController.navigate(MediaDetailsScreen(pick.id, pick.mediaType, pick.posterPath, pick.backdropPath))
	}

	// The Library is a bottom-bar tab: go there as the bar does (one copy, its state kept), on [tab].
	val libraryTab = koinInject<LibraryTabRequest>()
	fun openLibrary(tab: LibraryTab) {
		libraryTab.request(tab)
		navController.navigate(FavoritesScreen) {
			popUpTo(navController.graph.startDestinationId) { saveState = true }
			launchSingleTop = true
			restoreState = true
		}
	}

	fun openActivity(a: Activity) = navController.navigate(MediaDetailsScreen(a.id, a.mediaType, a.posterPath, a.backdropPath))

	// The full bar slides in once the name has scrolled up under it (as on a franchise page).
	val listState = rememberLazyListState()
	val density = LocalDensity.current
	val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
	val barCenterPx = with(density) { (statusBar + TopBarHeight / 2).toPx() }
	var nameCenterPx by remember { mutableStateOf(Float.POSITIVE_INFINITY) }
	var showTopBar by remember { mutableStateOf(false) }
	LaunchedEffect(listState) {
		snapshotFlow {
			val scrolled = listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0
			listState.firstVisibleItemIndex > 0 || (scrolled && nameCenterPx.isFinite() && nameCenterPx <= barCenterPx)
		}.distinctUntilChanged().collect { showTopBar = it }
	}

	Box(Modifier.fillMaxSize()) {
		Scaffold {
			LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
				item(key = "hero") {
					Hero(
						state = state,
						wallHeight = statusBar + WallHeight,
						parallax = { if (listState.firstVisibleItemIndex == 0) listState.firstVisibleItemScrollOffset * 0.4f else 0f },
						onNameCenter = { nameCenterPx = it },
						photo = photo,
						onEdit = { photoSheet = true },
						onAvatar = { if (photo != null) viewingPhoto = true else photoSheet = true }
					)
				}
				if (state.loaded) {
					if (state.stats.hasAny) {
						item(key = "numbers") { Numbers(state.stats, onLibrary = ::openLibrary, modifier = Modifier.padding(top = 20.dp)) }
					}
					item(key = "top5") {
						Column(Modifier.padding(top = SectionGap)) {
							SectionLabel(
								"Your top 5",
								trailing = if (state.topFive.isEmpty()) "Choose" else "Edit",
								onTrailing = { topSheet = state.topFive.isEmpty() }
							)
							if (state.topFive.isEmpty()) {
								Text(
									"The five titles that say the most about you. Tap a card to start.",
									style = MaterialTheme.typography.bodyMedium,
									color = MaterialTheme.colorScheme.onSurfaceVariant,
									modifier = Modifier.padding(horizontal = 20.dp)
								)
							}
							TopFiveFan(
								picks = state.topFive.map { ProfilePoster("${it.mediaType}:${it.id}", it.posterPath, it.title) },
								onOpen = ::openPick,
								onAdd = { topSheet = true },
								modifier = Modifier.padding(top = 4.dp)
							)
						}
					}
					if (state.activity.isNotEmpty()) {
						item(key = "activity") {
							val now = remember(state.activity) { Clock.System.now().toEpochMilliseconds() }
							Column(Modifier.padding(top = SectionGap)) {
								SectionLabel("Recent activity", trailing = "See all", onTrailing = { navController.navigate(ActivityScreen) })
								Spacer(Modifier.height(8.dp))
								ActivityTimeline(
									state.activity.map { a ->
										TimelineStop(
											ProfilePoster("${a.mediaType}:${a.id}", a.posterPath, a.title),
											a.shortPhrase(), a.icon(), a.tint(), timeAgo(now - a.at)
										)
									},
									onOpen = { poster -> state.activity.firstOrNull { "${it.mediaType}:${it.id}" == poster.key }?.let { openActivity(it) } }
								)
							}
						}
					}
					if (!state.taste.isEmpty) {
						item(key = "taste") { Taste(state.taste, onMore = { navController.navigate(YourTasteScreen) }) }
					}
					item(key = "links") {
						Links(
							followingCount = state.followingCount,
							onFollowing = { navController.navigate(FollowingScreen) },
							onFranchises = { navController.navigate(FranchisesScreen) },
							onYourTaste = { navController.navigate(YourTasteScreen) },
							onAbout = { navController.navigate(AboutScreen) }
						)
					}
				}
				// Clear of the bottom bar.
				item(key = "end") { Spacer(Modifier.height(80.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding())) }
			}
		}

		val servicesButton: @Composable () -> Unit = {
			IconButton(
				onClick = { showServices = true },
				colors = IconButtonDefaults.iconButtonColors(
					containerColor = if (showTopBar) Color.Transparent else MaterialTheme.colorScheme.surfaceContainer.copy(0.4f)
				)
			) {
				BadgedBox(badge = { if (myServices.isNotEmpty()) Badge(containerColor = MaterialTheme.colorScheme.primary) { Text("${myServices.size}") } }) {
					Icon(Icons.Rounded.LiveTv, contentDescription = "My streaming services", tint = MaterialTheme.colorScheme.onSurface)
				}
			}
		}
		FloatingBackBar(onBack = null) { servicesButton() }
		RevealTitleBar(visible = showTopBar, title = state.name ?: "Profile", onBack = null) {
			Box(Modifier.fillMaxHeight(), contentAlignment = Alignment.Center) { servicesButton() }
		}
	}
}

private val SectionGap = 28.dp // as on the Franchises page


/** The poster wall, and you in front of it: avatar, name, and the library in a line. */
@Composable
private fun Hero(state: ProfileState, wallHeight: androidx.compose.ui.unit.Dp, parallax: () -> Float, onNameCenter: (Float) -> Unit, photo: ImageBitmap?, onEdit: () -> Unit, onAvatar: () -> Unit) {
	Box(Modifier.fillMaxWidth()) {
		PosterWall(state.wallPosters, wallHeight, parallax)
		Column(
			Modifier.fillMaxWidth().padding(top = wallHeight - 84.dp).padding(horizontal = 24.dp),
			horizontalAlignment = Alignment.CenterHorizontally
		) {
			Avatar(state.name, photo, onClick = onAvatar, onEdit = onEdit)
			Spacer(Modifier.height(10.dp))
			Text(
				state.name ?: "Your profile",
				style = MaterialTheme.typography.titleRegular,
				color = MaterialTheme.colorScheme.onSurface,
				textAlign = TextAlign.Center,
				maxLines = 2,
				overflow = TextOverflow.Ellipsis,
				modifier = Modifier
					.padding(horizontal = 6.dp)
					.onGloballyPositioned { onNameCenter(it.boundsInWindow().center.y) }
			)
			val s = state.stats
			val hint = when {
				!state.loaded -> null
				state.name == null -> "Add your name and photo with the pencil"
				s.watched + s.watchlist + s.favorites == 0 -> "Save a few titles and this page fills in"
				else -> null
			}
			if (hint != null) {
				Spacer(Modifier.height(4.dp))
				Text(hint, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
			}
		}
	}
}

/**
 * Your photo (a tap opens it), or initials on the app's gold-to-teal, with a ring of page colour
 * lifting it off the wall. The pencil on its edge is where the profile is edited.
 */
@Composable
private fun Avatar(name: String?, photo: ImageBitmap?, onClick: () -> Unit, onEdit: () -> Unit) {
	val initials = remember(name) { initials(name) }
	Box(Modifier.size(96.dp)) {
		Box(
			Modifier
				.matchParentSize()
				.lightCardShadow(CircleShape)
				.border(4.dp, MaterialTheme.colorScheme.background, CircleShape)
				.padding(4.dp)
				.clip(CircleShape)
				.background(Brush.linearGradient(listOf(Accent.gold, Accent.teal)))
				.clickable(onClickLabel = if (photo == null) "Edit profile" else "View your photo", onClick = onClick),
			contentAlignment = Alignment.Center
		) {
			if (photo != null) Image(photo, contentDescription = "Your profile photo", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
			else Text(initials.ifEmpty { "+" }, fontSize = 32.sp, fontWeight = FontWeight.Bold, color = AvatarInk)
		}
		Box(
			Modifier
				.align(Alignment.BottomEnd)
				.offset(x = 4.dp, y = 2.dp)
				.size(36.dp)
				.border(3.dp, MaterialTheme.colorScheme.background, CircleShape)
				.padding(3.dp)
				.clip(CircleShape)
				.background(MaterialTheme.colorScheme.surfaceContainerHighest)
				.clickable(role = Role.Button, onClickLabel = "Edit profile", onClick = onEdit),
			contentAlignment = Alignment.Center
		) {
			Icon(Icons.Rounded.Edit, contentDescription = "Edit profile", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(16.dp))
		}
	}
}

/** Everything about you that can be changed: the photo and the name. */
/** The photo full screen over a dark scrim; a tap anywhere, or back, closes it. */
@Composable
private fun PhotoViewer(photo: ImageBitmap, onDismiss: () -> Unit) {
	val shown = remember { Animatable(0f) }
	LaunchedEffect(Unit) { shown.animateTo(1f, tween(220, easing = FastOutSlowInEasing)) }
	Dialog(onDismissRequest = onDismiss, properties = fullScreenDialogProperties()) {
		Box(
			Modifier
				.fillMaxSize()
				.graphicsLayer { alpha = shown.value }
				.background(Color.Black.copy(alpha = 0.92f))
				.clickable(interactionSource = null, indication = null, onClickLabel = "Close", onClick = onDismiss),
			contentAlignment = Alignment.Center
		) {
			Image(
				photo,
				contentDescription = "Your profile photo",
				contentScale = ContentScale.Fit,
				modifier = Modifier
					.padding(24.dp)
					.fillMaxWidth()
					.aspectRatio(1f)
					.graphicsLayer {
						val scale = 0.85f + 0.15f * shown.value
						scaleX = scale; scaleY = scale
					}
					.clip(RoundedCornerShape(16.dp))
			)
			IconButton(
				onClick = onDismiss,
				modifier = Modifier.align(Alignment.TopEnd).windowInsetsPadding(WindowInsets.statusBars).padding(8.dp)
			) {
				Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
			}
		}
	}
}

@Composable
private fun EditProfileSheet(hasPhoto: Boolean, hasName: Boolean, onChoose: () -> Unit, onRemove: () -> Unit, onEditName: () -> Unit, onDismiss: () -> Unit) {
	MoviqueBottomSheet(onDismissRequest = onDismiss) {
		Column(Modifier.padding(bottom = 16.dp)) {
			Text(
				"Edit profile",
				style = MaterialTheme.typography.titleLarge,
				fontWeight = FontWeight.SemiBold,
				color = MaterialTheme.colorScheme.onSurface,
				modifier = Modifier.padding(horizontal = 20.dp).padding(bottom = 8.dp)
			)
			SettingsRow(Icons.Rounded.PhotoLibrary, Accent.teal, if (hasPhoto) "Choose a new photo" else "Choose a photo", "Stays on this device", onClick = onChoose, trailing = {})
			SettingsRow(Icons.Rounded.Badge, Accent.gold, if (hasName) "Change your name" else "Add your name", divider = hasPhoto, onClick = onEditName, trailing = {})
			if (hasPhoto) {
				SettingsRow(Icons.Rounded.Delete, MaterialTheme.colorScheme.error, "Remove photo", divider = false, onClick = onRemove, trailing = {})
			}
		}
	}
}

/** Up to two initials ("Sam Rivera" → "SR"); an emoji or other two-char letter is kept whole. */
internal fun initials(name: String?): String =
	name.orEmpty().split(' ', '-').filter { it.isNotBlank() }.take(2).joinToString("") { word ->
		val first = if (word.first().isHighSurrogate() && word.length > 1) word.take(2) else word.take(1)
		first.uppercase()
	}

/** The app's navy: readable on both ends of the avatar gradient, in both themes. */
internal val AvatarInk = Color(0xFF1C252C)

/**
 * Your numbers. On top, three as type on the page: hours of film, hours of TV, average rating.
 * Under them, your library as three matching tiles (watched, favorites, watchlist), each opening
 * that Library tab.
 */
@Composable
private fun Numbers(stats: ProfileStats, onLibrary: (LibraryTab) -> Unit, modifier: Modifier) {
	Column(modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
		Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
			Number(hoursText(stats.movieMinutes), "Hours of film", Modifier.weight(1f))
			Number(stats.tvMinutes?.let(::hoursText) ?: "–", "Hours of TV", Modifier.weight(1f))
			Number(stats.averageRating?.let(::ratingText) ?: "–", "Avg rating", Modifier.weight(1f), star = stats.averageRating != null)
		}
		Spacer(Modifier.height(16.dp))
		Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
			LibraryTile(Icons.Rounded.Visibility, Accent.teal, stats.watched, "Watched", Modifier.weight(1f)) { onLibrary(LibraryTab.WATCHED) }
			LibraryTile(Icons.Rounded.Favorite, HeartRed, stats.favorites, "Favorites", Modifier.weight(1f)) { onLibrary(LibraryTab.FAVORITES) }
			LibraryTile(Icons.Rounded.WatchLater, Accent.gold, stats.watchlist, "Watchlist", Modifier.weight(1f)) { onLibrary(LibraryTab.WATCHLIST) }
		}
	}
}

private val HeartRed = Color(0xFFE5484D)

@Composable
private fun Number(value: String, label: String, modifier: Modifier, star: Boolean = false) {
	Column(modifier.semantics(mergeDescendants = true) {}, horizontalAlignment = Alignment.CenterHorizontally) {
		// The star is an icon, not a "★" character: that one falls back to a taller font and pushes the label down.
		Row(verticalAlignment = Alignment.CenterVertically) {
			Text(
				value,
				fontSize = 24.sp,
				lineHeight = 28.sp,
				fontWeight = FontWeight.Bold,
				color = MaterialTheme.colorScheme.onSurface,
				maxLines = 1,
				softWrap = false
			)
			if (star) Icon(Icons.Rounded.Star, contentDescription = null, tint = Accent.gold, modifier = Modifier.padding(start = 4.dp).size(18.dp))
		}
		Spacer(Modifier.height(4.dp))
		Label(label)
	}
}

/** One of your Library lists as a tile: its icon and count, then its name. Opens it. */
@Composable
private fun LibraryTile(icon: ImageVector, tint: Color, count: Int, label: String, modifier: Modifier, onClick: () -> Unit) {
	Column(
		modifier
			.clip(RoundedCornerShape(18.dp))
			.background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
			.clickable(onClickLabel = "Open $label", onClick = onClick)
			.semantics(mergeDescendants = true) {}
			.padding(start = 14.dp, end = 8.dp, top = 12.dp, bottom = 12.dp)
	) {
		Row(verticalAlignment = Alignment.CenterVertically) {
			Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
			Spacer(Modifier.width(8.dp))
			Text(
				compactCount(count),
				fontSize = 20.sp,
				lineHeight = 24.sp,
				fontWeight = FontWeight.Bold,
				color = MaterialTheme.colorScheme.onSurface,
				maxLines = 1,
				softWrap = false
			)
		}
		Spacer(Modifier.height(4.dp))
		Row(verticalAlignment = Alignment.CenterVertically) {
			Text(
				label,
				style = MaterialTheme.typography.bodySmall,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
				maxLines = 1,
				overflow = TextOverflow.Ellipsis,
				modifier = Modifier.weight(1f, fill = false)
			)
			Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
		}
	}
}

/**
 * Your taste, plainly: a sentence, your top genres ranked with how many titles each, and when
 * the titles you've watched came out (the same chart as Your Taste).
 */
@Composable
private fun Taste(taste: ProfileTaste, onMore: () -> Unit) {
	val watched = taste.movies + taste.shows
	val strong = SpanStyle(color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
	val sentence = buildAnnotatedString {
		if (watched > 0) {
			val movieShare = (taste.movies * 100.0 / watched).roundToInt()
			withStyle(strong) {
				append(
					when {
						movieShare >= 65 -> "Mostly movies"
						movieShare <= 35 -> "Mostly TV"
						else -> "Movies and TV alike"
					}
				)
			}
			append(if (movieShare in 36..64) " ($movieShare% movies)" else " ($movieShare%)")
			taste.genres.firstOrNull()?.let { (genre, _) ->
				append(", with ")
				withStyle(strong) { append(genre) }
				append(" on top")
			}
			append(".")
		}
	}
	Column(Modifier.fillMaxWidth().padding(top = SectionGap)) {
		SectionLabel("Your taste", trailing = "In depth", onTrailing = onMore)
		if (sentence.isNotEmpty()) {
			Text(
				sentence,
				style = MaterialTheme.typography.bodyLarge,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
				modifier = Modifier.padding(horizontal = 20.dp).padding(top = 6.dp)
			)
		}
		if (taste.genres.isNotEmpty()) {
			Spacer(Modifier.height(18.dp))
			SubHeading("Top genres")
			Spacer(Modifier.height(10.dp))
			val most = taste.genres.first().second.toDouble()
			Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
				taste.genres.forEachIndexed { index, (genre, count) ->
					GenreRank(index + 1, genre, count, count / most)
				}
			}
		}
		if (taste.decades.size >= 2) {
			Spacer(Modifier.height(20.dp))
			SubHeading("Eras")
			Spacer(Modifier.height(4.dp))
			val most = taste.decades.maxOf { it.second }.toDouble()
			Box(Modifier.padding(horizontal = 20.dp)) {
				EraChart(taste.decades.map { (decade, count) -> decade to count / most })
			}
		}
	}
}

/** A heading inside a section ("Top genres", "Eras"): a step down from [SectionLabel]. */
@Composable
private fun SubHeading(text: String) {
	Text(
		text,
		style = MaterialTheme.typography.titleSmall,
		fontWeight = FontWeight.SemiBold,
		color = MaterialTheme.colorScheme.onSurfaceVariant,
		modifier = Modifier.padding(horizontal = 20.dp).semantics { heading() }
	)
}

/** "1  Drama  ━━━━━━━━  42": the top one in gold. */
@Composable
private fun GenreRank(rank: Int, genre: String, count: Int, fraction: Double) {
	val top = rank == 1
	Row(verticalAlignment = Alignment.CenterVertically) {
		Text(
			"$rank",
			style = MaterialTheme.typography.labelLarge,
			fontWeight = FontWeight.Bold,
			color = if (top) Accent.gold else MaterialTheme.colorScheme.onSurfaceVariant,
			modifier = Modifier.width(22.dp)
		)
		Text(
			genre,
			style = MaterialTheme.typography.bodyLarge,
			fontWeight = if (top) FontWeight.SemiBold else FontWeight.Normal,
			color = MaterialTheme.colorScheme.onSurface,
			maxLines = 1,
			overflow = TextOverflow.Ellipsis,
			modifier = Modifier.width(108.dp)
		)
		Box(Modifier.weight(1f)) { Bar(fraction, if (top) Accent.gold else Accent.teal) }
		Text(
			"$count",
			style = MaterialTheme.typography.labelMedium,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
			textAlign = TextAlign.End,
			modifier = Modifier.width(36.dp)
		)
	}
}

/** The ways into your other pages: a plain list, like settings. */
@Composable
private fun Links(followingCount: Int, onFollowing: () -> Unit, onFranchises: () -> Unit, onYourTaste: () -> Unit, onAbout: () -> Unit) {
	val version = koinInject<String>(named(APP_VERSION))
	val uriHandler = LocalUriHandler.current
	Column(Modifier.fillMaxWidth().padding(top = SectionGap)) {
		SectionLabel("More")
		LinkRow("Following", if (followingCount > 0) "$followingCount" else null, onClick = onFollowing)
		LinkRow("Franchises", null, onClick = onFranchises)
		LinkRow("Your Taste", null, onClick = onYourTaste)
		LinkRow("About Movique", version.takeIf { it.isNotBlank() }?.let { "v$it" }, onClick = onAbout)
		LinkRow("Source code", "GitHub", divider = false) { uriHandler.openUri(RepoUrl) }
	}
}

@Composable
private fun LinkRow(title: String, trailing: String?, divider: Boolean = true, onClick: () -> Unit) {
	Column(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
		Row(
			Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 13.dp),
			verticalAlignment = Alignment.CenterVertically
		) {
			Text(title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
			if (trailing != null) {
				Text(trailing, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
				Spacer(Modifier.width(4.dp))
			}
			Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
		}
		if (divider) HorizontalDivider(Modifier.padding(start = 20.dp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
	}
}

/** Type a name (or clear it); saved on Done or Save. */
@Composable
private fun NameSheet(current: String, onSave: (String) -> Unit, onDismiss: () -> Unit) {
	// Cursor at the end, so typing adds to the name rather than going in front of it.
	var text by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue(current, TextRange(current.length))) }
	val focus = remember { FocusRequester() }
	LaunchedEffect(Unit) { focus.requestFocus() }
	MoviqueBottomSheet(onDismissRequest = onDismiss) {
		Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 16.dp).imePadding()) {
			Text("Your name", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
			Spacer(Modifier.height(16.dp))
			OutlinedTextField(
				value = text,
				onValueChange = { if (it.text.length <= ProfileViewModel.MaxNameLength) text = it },
				singleLine = true,
				placeholder = { Text("Name") },
				keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
				keyboardActions = KeyboardActions(onDone = { onSave(text.text) }),
				shape = RoundedCornerShape(14.dp),
				modifier = Modifier.fillMaxWidth().focusRequester(focus)
			)
			Spacer(Modifier.height(16.dp))
			Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
				if (current.isNotEmpty()) {
					TextButton(onClick = { onSave("") }) { Text("Remove") }
					Spacer(Modifier.weight(1f))
				}
				TextButton(onClick = onDismiss) { Text("Cancel") }
				Spacer(Modifier.width(8.dp))
				Button(onClick = { onSave(text.text) }) { Text("Save") }
			}
		}
	}
}
