package org.example.movique.ui.components.profile

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.zIndex
import org.example.movique.util.tools.rememberStepHaptics
import kotlin.math.round
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import org.example.movique.data.local.MediaType
import org.example.movique.data.local.SavedMedia
import org.example.movique.data.local.TopFive
import org.example.movique.data.local.TopPick
import org.example.movique.theme.Accent
import org.example.movique.ui.components.sheet.MoviqueBottomSheet

/**
 * Choosing and ordering your top 5. Opens on the list of five places (drag to reorder, remove,
 * add); adding switches to your library to pick from, searchable by title, then comes back.
 * [startPicking] opens straight on the library (from an empty place on the Profile).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopFiveSheet(
	picks: List<TopPick>,
	candidates: List<SavedMedia>,
	startPicking: Boolean,
	onAdd: (SavedMedia) -> Unit,
	onRemove: (Int) -> Unit,
	onArrange: (keys: List<String>) -> Unit,
	onDismiss: () -> Unit
) {
	var picking by rememberSaveable { mutableStateOf(startPicking && picks.size < TopFive.Size) }
	MoviqueBottomSheet(onDismissRequest = onDismiss) {
		if (picking) {
			Picker(
				picks = picks,
				candidates = candidates,
				canGoBack = true,
				onBack = { picking = false },
				onPick = { onAdd(it); picking = false }
			)
		} else {
			Places(picks, onAdd = { picking = true }, onRemove = onRemove, onArrange = onArrange, onDone = onDismiss)
		}
	}
}

/**
 * The five places, in order: a filled one can be dragged by its handle to any place, or removed;
 * the first empty one adds. While you drag, the others make room and the numbers follow.
 */
@Composable
private fun Places(picks: List<TopPick>, onAdd: () -> Unit, onRemove: (Int) -> Unit, onArrange: (List<String>) -> Unit, onDone: () -> Unit) {
	val haptics = rememberStepHaptics()
	val rowPx = with(LocalDensity.current) { PlaceHeight.toPx() }
	// Shown order: follows the saved one, but changes at once on a drop so nothing jumps back
	// while it's being saved.
	val saved = remember(picks) { picks.sortedBy { it.rank } }
	var order by remember(saved) { mutableStateOf(saved) }
	var dragKey by remember { mutableStateOf<String?>(null) }
	var dragY by remember { mutableFloatStateOf(0f) }
	// Where the dropped row was let go, so it can glide from there into its place.
	var released by remember { mutableStateOf<Pair<String, Float>?>(null) }
	val from = order.indexOfFirst { TopFive.key(it) == dragKey }
	val target by remember(order) {
		derivedStateOf {
			val f = order.indexOfFirst { TopFive.key(it) == dragKey }
			if (f < 0) -1 else (f + round(dragY / rowPx).toInt()).coerceIn(0, order.lastIndex)
		}
	}
	LaunchedEffect(Unit) {
		var last = -1
		snapshotFlow { target }.collect { if (it >= 0 && last >= 0 && it != last) haptics.tick(); last = it }
	}
	fun arrange(newOrder: List<TopPick>) {
		order = newOrder
		onArrange(newOrder.map(TopFive::key))
	}
	fun moved(list: List<TopPick>, from: Int, to: Int) = list.toMutableList().apply { add(to, removeAt(from)) }

	Column(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
		Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 12.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
			Column(Modifier.weight(1f)) {
				Text("Your top 5", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
				Text(
					if (order.size > 1) "Drag to change the order." else "The five that say the most about your taste.",
					style = MaterialTheme.typography.bodyMedium,
					color = MaterialTheme.colorScheme.onSurfaceVariant
				)
			}
			Text(
				"Done",
				style = MaterialTheme.typography.labelLarge,
				color = MaterialTheme.colorScheme.primary,
				modifier = Modifier.clip(RoundedCornerShape(50)).clickable(onClick = onDone).padding(horizontal = 12.dp, vertical = 10.dp)
			)
		}
		Spacer(Modifier.height(12.dp))
		// The filled places, each laid at its own height so they can slide past one another.
		Box(Modifier.fillMaxWidth().height(PlaceHeight * order.size)) {
			order.forEachIndexed { index, pick ->
				key(TopFive.key(pick)) {
					val k = TopFive.key(pick)
					val dragged = k == dragKey
					// Where this row sits right now: its own place, or one along to make room.
					val slot = when {
						dragged || from < 0 || target < 0 -> index
						index in (from + 1)..target -> index - 1
						index in target until from -> index + 1
						else -> index
					}
					val y = remember { Animatable(slot * rowPx) }
					LaunchedEffect(slot, dragged) {
						if (dragged) return@LaunchedEffect
						released?.takeIf { it.first == k }?.let { y.snapTo(it.second); released = null }
						y.animateTo(slot * rowPx, spring(dampingRatio = 0.85f, stiffness = 500f))
					}
					val lift by animateFloatAsState(if (dragged) 1f else 0f, spring(stiffness = 600f))
					val rank = (if (dragged) target else slot) + 1
					val upKeys = if (index > 0) moved(order, index, index - 1) else null
					val downKeys = if (index < order.lastIndex) moved(order, index, index + 1) else null
					PlaceRow(
						rank = rank,
						pick = pick,
						lift = { lift },
						modifier = Modifier
							.zIndex(if (dragged || lift > 0f) 1f else 0f)
							.graphicsLayer {
								translationY = if (dragged) {
									(index * rowPx + dragY).coerceIn(-rowPx * 0.25f, (order.lastIndex + 0.25f) * rowPx)
								} else y.value
							}
							.semantics {
								customActions = listOfNotNull(
									upKeys?.let { CustomAccessibilityAction("Move up") { arrange(it); true } },
									downKeys?.let { CustomAccessibilityAction("Move down") { arrange(it); true } }
								)
							},
						handle = Modifier.pointerInput(k) {
							detectDragGestures(
								onDragStart = {
									dragKey = k
									dragY = 0f
									haptics.click()
								},
								onDrag = { change, amount ->
									change.consume()
									dragY += amount.y
								},
								onDragEnd = {
									val f = order.indexOfFirst { TopFive.key(it) == k }
									val t = target
									val f0 = f.coerceAtLeast(0)
									released = k to (f0 * rowPx + dragY).coerceIn(-rowPx * 0.25f, (order.lastIndex + 0.25f) * rowPx)
									if (f >= 0 && t >= 0 && t != f) arrange(moved(order, f, t))
									dragKey = null
									dragY = 0f
								},
								onDragCancel = {
									released = k to ((order.indexOfFirst { TopFive.key(it) == k }.coerceAtLeast(0)) * rowPx + dragY)
									dragKey = null
									dragY = 0f
								}
							)
						},
						onRemove = { onRemove(pick.rank) }
					)
				}
			}
		}
		for (rank in order.size + 1..TopFive.Size) {
			if (rank == order.size + 1) AddRow(rank, onAdd) else EmptyRow(rank)
		}
	}
}

private val PlaceHeight = 76.dp

@Composable
private fun RankNumber(rank: Int, dim: Boolean = false) {
	Text(
		"$rank",
		fontSize = 20.sp,
		fontWeight = FontWeight.Bold,
		color = when {
			dim -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
			rank == 1 -> Accent.gold
			else -> MaterialTheme.colorScheme.onSurfaceVariant
		},
		textAlign = TextAlign.Center,
		modifier = Modifier.width(28.dp)
	)
}

@Composable
private fun PlaceRow(rank: Int, pick: TopPick, lift: () -> Float, modifier: Modifier, handle: Modifier, onRemove: () -> Unit) {
	val shape = RoundedCornerShape(16.dp)
	val raised = MaterialTheme.colorScheme.surfaceContainerHighest
	Row(
		modifier
			.fillMaxWidth()
			.height(PlaceHeight)
			.padding(horizontal = 8.dp)
			.graphicsLayer {
				val l = lift()
				scaleX = 1f + 0.03f * l
				scaleY = 1f + 0.03f * l
				shadowElevation = 10.dp.toPx() * l
				this.shape = shape
				clip = false
			}
			.drawBehind { if (lift() > 0f) drawRoundRect(raised.copy(alpha = lift()), cornerRadius = CornerRadius(16.dp.toPx())) }
			.padding(start = 8.dp),
		verticalAlignment = Alignment.CenterVertically
	) {
		RankNumber(rank)
		Spacer(Modifier.width(10.dp))
		Thumb(pick.posterPath)
		Spacer(Modifier.width(12.dp))
		Column(Modifier.weight(1f)) {
			Text(pick.title, style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
			Text(
				if (pick.mediaType == MediaType.TV) "TV series" else "Movie",
				style = MaterialTheme.typography.bodySmall,
				color = MaterialTheme.colorScheme.onSurfaceVariant
			)
		}
		IconButton(onClick = onRemove) { Icon(Icons.Rounded.Close, contentDescription = "Remove ${pick.title}", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
		// The handle: grab here and drag up or down.
		Box(handle.size(48.dp), contentAlignment = Alignment.Center) {
			Icon(Icons.Rounded.DragHandle, contentDescription = "Reorder ${pick.title}", tint = MaterialTheme.colorScheme.onSurfaceVariant)
		}
	}
}

@Composable
private fun AddRow(rank: Int, onAdd: () -> Unit) {
	Row(
		Modifier.fillMaxWidth().height(76.dp).clickable(onClickLabel = "Choose your number $rank", onClick = onAdd).padding(start = 16.dp, end = 16.dp),
		verticalAlignment = Alignment.CenterVertically
	) {
		RankNumber(rank)
		Spacer(Modifier.width(10.dp))
		Box(
			Modifier.width(40.dp).aspectRatio(2f / 3f).clip(RoundedCornerShape(6.dp)).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
			contentAlignment = Alignment.Center
		) {
			Icon(Icons.Rounded.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
		}
		Spacer(Modifier.width(12.dp))
		Text("Add a title", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary)
	}
}

@Composable
private fun EmptyRow(rank: Int) {
	Row(Modifier.fillMaxWidth().height(76.dp).padding(start = 16.dp), verticalAlignment = Alignment.CenterVertically) {
		RankNumber(rank, dim = true)
		Spacer(Modifier.width(10.dp))
		Box(Modifier.width(40.dp).aspectRatio(2f / 3f).clip(RoundedCornerShape(6.dp)).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)))
	}
}

@Composable
private fun Thumb(posterPath: String?) {
	AsyncImage(
		model = posterPath?.let { "https://image.tmdb.org/t/p/w154$it" },
		contentDescription = null,
		contentScale = ContentScale.Crop,
		modifier = Modifier.width(40.dp).aspectRatio(2f / 3f).clip(RoundedCornerShape(6.dp)).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
	)
}

/** Your library to pick from (what's already in the top 5 left out), searchable by title. */
@Composable
private fun Picker(picks: List<TopPick>, candidates: List<SavedMedia>, canGoBack: Boolean, onBack: () -> Unit, onPick: (SavedMedia) -> Unit) {
	var query by rememberSaveable { mutableStateOf("") }
	val keyboard = LocalSoftwareKeyboardController.current
	val chosen = remember(picks) { picks.map { it.mediaType to it.id }.toSet() }
	val shown = remember(candidates, chosen, query) {
		val q = query.trim()
		candidates.filter { (it.mediaType to it.id) !in chosen && (q.isEmpty() || it.title.contains(q, ignoreCase = true)) }
	}
	Column(Modifier.fillMaxWidth().fillMaxHeight(0.88f).imePadding()) {
		Row(Modifier.fillMaxWidth().padding(start = 8.dp, end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
			if (canGoBack) IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to your top 5") }
			Text(
				"Choose #${picks.size + 1}",
				style = MaterialTheme.typography.titleLarge,
				fontWeight = FontWeight.SemiBold,
				modifier = Modifier.padding(start = if (canGoBack) 4.dp else 16.dp)
			)
		}
		// Search, in the style of the Franchises search.
		Row(
			Modifier
				.fillMaxWidth()
				.padding(horizontal = 16.dp, vertical = 8.dp)
				.clip(RoundedCornerShape(50))
				.background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
				.padding(start = 16.dp, end = 4.dp)
				.height(48.dp),
			verticalAlignment = Alignment.CenterVertically
		) {
			Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
			Spacer(Modifier.width(10.dp))
			BasicTextField(
				value = query,
				onValueChange = { query = it.take(60) },
				modifier = Modifier.weight(1f),
				textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
				singleLine = true,
				cursorBrush = SolidColor(MaterialTheme.colorScheme.onSurface),
				keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
				keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
				decorationBox = { field ->
					Box(contentAlignment = Alignment.CenterStart) {
						if (query.isEmpty()) Text("Search your library", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
						field()
					}
				}
			)
			if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Rounded.Clear, contentDescription = "Clear search", modifier = Modifier.size(20.dp)) }
		}
		if (shown.isEmpty()) {
			Text(
				when {
					candidates.isEmpty() -> "Mark titles as watched, rate them or add them to favorites, and you can pick them here."
					query.isNotBlank() -> "Nothing in your library matches “${query.trim()}”."
					else -> "Everything you've watched is already in your top 5."
				},
				style = MaterialTheme.typography.bodyMedium,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
				textAlign = TextAlign.Center,
				modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 40.dp)
			)
		} else {
			LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 16.dp)) {
				items(shown, key = { "${it.mediaType}:${it.id}" }) { media ->
					Row(
						Modifier.fillMaxWidth().clickable(onClickLabel = "Pick ${media.title}") { onPick(media) }.padding(horizontal = 20.dp, vertical = 8.dp),
						verticalAlignment = Alignment.CenterVertically
					) {
						Thumb(media.posterPath)
						Spacer(Modifier.width(14.dp))
						Column(Modifier.weight(1f)) {
							Text(media.title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
							Text(
								listOfNotNull(
									media.releaseDate?.take(4)?.takeIf { it.length == 4 },
									if (media.mediaType == MediaType.TV) "TV series" else "Movie",
									media.userRating?.let { "★ ${stars(it)}" }
								).joinToString("  ·  "),
								style = MaterialTheme.typography.bodySmall,
								color = MaterialTheme.colorScheme.onSurfaceVariant
							)
						}
						if (media.isFavorite) {
							Icon(Icons.Rounded.Favorite, contentDescription = "Favorite", tint = Color(0xFFE5484D), modifier = Modifier.size(16.dp))
						}
					}
				}
			}
		}
	}
}

private fun stars(rating: Float): String {
	val halves = kotlin.math.round(rating * 2).toInt()
	return if (halves % 2 == 0) "${halves / 2}" else "${halves / 2}.5"
}
