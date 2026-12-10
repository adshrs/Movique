package org.example.movique.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.PlayArrow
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
import androidx.compose.ui.graphics.graphicsLayer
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
import kotlinx.datetime.LocalDate
import org.example.movique.FranchiseScreen
import org.example.movique.MediaDetailsScreen
import org.example.movique.data.local.MediaType
import org.example.movique.recommendation.CuratedFranchise
import org.example.movique.recommendation.FranchiseFilm
import org.example.movique.recommendation.FranchiseHit
import org.example.movique.recommendation.FranchiseProgress
import org.example.movique.recommendation.Franchises
import org.example.movique.theme.Accent
import org.example.movique.theme.TopBarHeight
import org.example.movique.theme.lightCardShadow
import org.example.movique.ui.components.hero.heroPoster
import org.example.movique.ui.components.hero.heroPosterKey
import org.example.movique.ui.components.loader.MoviqueLoader
import org.example.movique.ui.components.mediadetailssection.backdropOverlayBrush
import org.example.movique.ui.components.loader.MoviquePullToRefresh
import org.example.movique.ui.components.searchbar.CustomSearchBar
import org.example.movique.ui.components.topbar.BackTopBar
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

/**
 * Franchises: the ones the user has started (with how far they are), a search for any
 * franchise, and a shelf of big ones to browse. Tapping one opens its page.
 */
@Composable
fun FranchisesScreen(navController: NavHostController) {
	val viewModel = koinViewModel<FranchisesViewModel>()
	val state by viewModel.state.collectAsStateWithLifecycle()
	val query by viewModel.query.collectAsStateWithLifecycle()
	val search by viewModel.search.collectAsStateWithLifecycle()
	val shelf by viewModel.shelfProgress.collectAsStateWithLifecycle()
	val density = LocalDensity.current
	val contentTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + TopBarHeight
	val contentTopPx = with(density) { contentTop.toPx() }
	val searching = query.isNotBlank()
	// As many shelf columns as fit at a comfortable card width: 2 on phones, more on tablets,
	// unfolded foldables and landscape. Follows the window, so it adapts on rotate and resize.
	val windowWidth = with(density) { LocalWindowInfo.current.containerSize.width.toDp() }
	val shelfColumns = ((windowWidth - ScreenPadding * 2 + ShelfGap) / (ShelfMinCardWidth + ShelfGap)).toInt().coerceIn(2, 6)

	/** [origin] null: nothing on screen to fly into the page's poster. */
	fun open(id: Int, name: String, poster: String?, origin: String?) {
		navController.navigate(FranchiseScreen(id, name, poster, heroKey = origin?.let { franchiseHeroKey(it, id) }))
	}

	Box(Modifier.fillMaxSize()) {
		Scaffold {
			MoviquePullToRefresh(
				isRefreshing = state.refreshing,
				onRefresh = { viewModel.load(refresh = true) },
				topPx = { contentTopPx },
				enabled = !state.loading && !searching
			) {
				LazyColumn(
					state = rememberLazyListState(),
					modifier = Modifier.fillMaxSize(),
					contentPadding = PaddingValues(top = contentTop + 12.dp, bottom = 112.dp)
				) {
					item(key = "search", contentType = "search") {
						CustomSearchBar(
							query = query,
							onQueryChange = viewModel::setQuery,
							onSearch = viewModel::setQuery,
							placeholder = "Search franchises",
							modifier = Modifier.padding(horizontal = ScreenPadding)
						)
					}

					if (searching) {
						item(key = "search-gap") { Spacer(Modifier.height(16.dp)) }
						when (val s = search) {
							FranchiseSearch.Idle -> item(key = "hint") { CenterNote("Keep typing to search franchises") }
							FranchiseSearch.Loading -> item(key = "loading") {
								Box(Modifier.fillMaxWidth().padding(vertical = 40.dp), contentAlignment = Alignment.Center) { MoviqueLoader(size = 28.dp) }
							}
							FranchiseSearch.Failed -> item(key = "failed") { CenterNote("Couldn't search right now. Check your connection.") }
							is FranchiseSearch.Results -> if (s.hits.isEmpty()) {
								item(key = "none") { CenterNote("No franchises match \"${query.trim()}\"") }
							} else {
								items(s.hits, key = { "hit:${it.id}" }, contentType = { "hit" }) { hit ->
									SearchHitRow(hit, Modifier.padding(horizontal = ScreenPadding).padding(bottom = CardGap)) {
										open(hit.id, hit.name, hit.posterPath, "search")
									}
								}
							}
						}
					} else {
						item(key = "mine-header", contentType = "header") {
							SectionHeader("Your franchises", subtitle = when {
								state.loading -> null
								state.mine.isEmpty() -> null
								else -> "${state.mine.count { it.started && !it.complete }} in progress"
							}, top = 20.dp)
						}
						when {
							state.loading -> items(2, contentType = { "skeleton" }) { SkeletonRow() }
							state.mine.isEmpty() -> item(key = "mine-empty") { MineEmpty() }
							else -> items(state.mine, key = { "mine:${it.franchise.id}" }, contentType = { "mine" }) { p ->
								MyFranchiseRow(
									p,
									Modifier.animateItem().padding(horizontal = ScreenPadding).padding(bottom = CardGap)
								) { open(p.franchise.id, p.franchise.name, p.franchise.posterPath, "mine") }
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

						item(key = "popular-header", contentType = "header") {
							SectionHeader("Popular franchises", subtitle = null, top = SectionGap - CardGap)
						}
						// Two cards a row; each row is one list item so rows recycle as you scroll.
						items(Franchises.Curated.chunked(shelfColumns), key = { "shelf:${it.first().id}" }, contentType = { "shelf" }) { row ->
							// Measured here, outside the row: the row sizes cards to the tallest one (intrinsics),
							// which a BoxWithConstraints inside a card can't take part in.
							BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = ScreenPadding).padding(bottom = ShelfGap)) {
								val cardWidth = (maxWidth - ShelfGap * (shelfColumns - 1)) / shelfColumns
								Row(
									Modifier.fillMaxWidth().height(IntrinsicSize.Max),
									horizontalArrangement = Arrangement.spacedBy(ShelfGap)
								) {
									row.forEach { c ->
										LaunchedEffect(c.id) { viewModel.needShelf(c.id) }
										ShelfCard(c, shelf[c.id], cardWidth, Modifier.weight(1f).fillMaxHeight()) {
											open(c.id, c.name, c.posterPath, origin = null)
										}
									}
									repeat(shelfColumns - row.size) { Spacer(Modifier.weight(1f)) }
								}
							}
						}
					}
				}
			}
		}
		BackTopBar(title = "Franchises", onBack = { navController.popBackStack() })
	}
}

@Composable
private fun SectionHeader(title: String, subtitle: String?, top: Dp) {
	Row(
		modifier = Modifier.fillMaxWidth().padding(horizontal = ScreenPadding).padding(top = top, bottom = 12.dp),
		verticalAlignment = Alignment.Bottom
	) {
		Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
		if (subtitle != null) {
			Spacer(Modifier.width(8.dp))
			Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 2.dp))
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
private fun MineEmpty() {
	Row(
		Modifier.padding(horizontal = ScreenPadding).fillMaxWidth().appCard().padding(16.dp),
		verticalAlignment = Alignment.CenterVertically
	) {
		Box(
			Modifier.size(44.dp).background(MaterialTheme.colorScheme.surfaceContainerHighest, CircleShape),
			contentAlignment = Alignment.Center
		) {
			Icon(Icons.Outlined.VideoLibrary, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
		}
		Spacer(Modifier.width(14.dp))
		Text(
			"Save or watch a movie that's part of a series and its franchise shows up here, with your progress.",
			style = MaterialTheme.typography.bodySmall,
			color = MaterialTheme.colorScheme.onSurfaceVariant
		)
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
			Text(
				c.name,
				style = MaterialTheme.typography.titleSmall,
				fontWeight = FontWeight.SemiBold,
				color = MaterialTheme.colorScheme.onSurface,
				maxLines = 2,
				overflow = TextOverflow.Ellipsis
			)
			Spacer(Modifier.height(2.dp))
			Text(
				progress?.let(::filmMeta) ?: " ",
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
	val placeholder = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)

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
				.background(placeholder)
		) {
			if (franchise != null) {
				AsyncImage(
					model = image(franchise.backdropPath ?: franchise.posterPath ?: c.posterPath, "w780"),
					contentDescription = null,
					contentScale = ContentScale.Crop,
					modifier = Modifier.fillMaxSize()
				)
			}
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
					.background(if (film == null && !(extra > 0 && i == slots - 1)) placeholder else surface)
			) {
				when {
					film != null -> {
						AsyncImage(model = image(film.posterPath, "w185"), contentDescription = film.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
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
		AsyncImage(model = image(path), contentDescription = description, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
	}
}

@Composable
private fun SkeletonRow() {
	val pulse by rememberInfiniteTransition(label = "skeleton").animateFloat(
		initialValue = 0.45f, targetValue = 0.9f,
		animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "pulse"
	)
	val block = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
	Row(
		Modifier
			.padding(horizontal = ScreenPadding)
			.padding(bottom = CardGap)
			.fillMaxWidth()
			.clip(CardShape)
			.background(MaterialTheme.colorScheme.surfaceContainer)
			.graphicsLayer { alpha = pulse }
	) {
		Box(Modifier.padding(6.dp).width(PosterWidth).aspectRatio(2f / 3f).clip(PosterShape).background(block))
		Column(Modifier.weight(1f).padding(vertical = 10.dp).padding(start = 8.dp, end = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
			Box(Modifier.fillMaxWidth(0.6f).height(14.dp).clip(CircleShape).background(block))
			Box(Modifier.fillMaxWidth(0.35f).height(10.dp).clip(CircleShape).background(block))
			Spacer(Modifier.height(16.dp))
			Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(block))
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
	val contentTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + TopBarHeight
	val loaded = (state as? FranchiseState.Loaded)?.progress

	fun openFilm(film: FranchiseFilm) {
		navController.navigate(
			MediaDetailsScreen(film.id, MediaType.MOVIE, film.posterPath, film.backdropPath, heroKey = heroPosterKey("franchise-$id", MediaType.MOVIE, film.id))
		)
	}

	Box(Modifier.fillMaxSize()) {
		Scaffold {
			LazyColumn(
				modifier = Modifier.fillMaxSize(),
				contentPadding = PaddingValues(top = contentTop + 12.dp, bottom = 112.dp)
			) {
				item(key = "header", contentType = "header") {
					FranchiseHeader(loaded, name, posterPath, heroKey)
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
						p.franchise.overview?.let { overview ->
							item(key = "overview") {
								Text(
									overview,
									style = MaterialTheme.typography.bodyMedium,
									color = MaterialTheme.colorScheme.onSurfaceVariant,
									modifier = Modifier.padding(horizontal = ScreenPadding).padding(top = 16.dp)
								)
							}
						}
						val next = p.upNext
						if (next != null) item(key = "next", contentType = "next") {
							UpNextCard(next, started = p.started, Modifier.padding(horizontal = ScreenPadding).padding(top = 20.dp)) { openFilm(next) }
						}
						item(key = "films-header", contentType = "header") {
							SectionHeader("Films", subtitle = "in release order", top = 24.dp)
						}
						itemsIndexed(p.franchise.films, key = { _, f -> "film:${f.id}" }, contentType = { _, _ -> "film" }) { index, film ->
							FilmRow(
								index + 1, film, watched = film.id in p.watchedIds, today = p.today, franchiseId = id,
								modifier = Modifier.padding(horizontal = ScreenPadding).padding(bottom = CardGap)
							) { openFilm(film) }
						}
					}
				}
			}
		}
		BackTopBar(title = loaded?.franchise?.name ?: name, onBack = { navController.popBackStack() })
	}
}

/** Poster on the left (flies in from the tapped tile), name, film count and years, and progress. */
@Composable
private fun FranchiseHeader(p: FranchiseProgress?, name: String, posterPath: String?, heroKey: String?) {
	Row(Modifier.fillMaxWidth().padding(horizontal = ScreenPadding), verticalAlignment = Alignment.CenterVertically) {
		PosterBox(
			p?.franchise?.posterPath ?: posterPath, name,
			Modifier.width(108.dp).lightCardShadow(PosterShape).then(if (heroKey != null) Modifier.heroPoster(heroKey) else Modifier)
		)
		Spacer(Modifier.width(16.dp))
		Column(Modifier.weight(1f)) {
			Text(
				p?.franchise?.name ?: name,
				style = MaterialTheme.typography.titleLarge,
				fontWeight = FontWeight.SemiBold,
				color = MaterialTheme.colorScheme.onSurface,
				maxLines = 3,
				overflow = TextOverflow.Ellipsis
			)
			if (p != null) {
				Spacer(Modifier.height(4.dp))
				val years = p.franchise.films.mapNotNull { it.releaseDate?.year }
				Text(
					listOfNotNull(
						filmCount(p.franchise.films.size),
						years.takeIf { it.isNotEmpty() }?.let { if (it.min() == it.max()) "${it.min()}" else "${it.min()}–${it.max()}" }
					).joinToString(" · "),
					style = MaterialTheme.typography.labelMedium,
					color = MaterialTheme.colorScheme.onSurfaceVariant
				)
				Spacer(Modifier.height(14.dp))
				ProgressBar(p.fraction, complete = p.complete)
				Spacer(Modifier.height(6.dp))
				Text(
					when {
						p.total == 0 -> "Nothing out yet"
						p.complete -> "All ${p.total} watched"
						else -> "${p.watchedCount} of ${p.total} watched"
					},
					style = MaterialTheme.typography.labelMedium,
					fontWeight = FontWeight.SemiBold,
					color = if (p.complete) Accent.teal else MaterialTheme.colorScheme.onSurface
				)
			}
		}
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
				Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.Black, modifier = Modifier.size(24.dp))
			}
		}
	}
}

/** One film: its place in the series, poster, year and rating, and a tick once watched. */
@Composable
private fun FilmRow(
	number: Int,
	film: FranchiseFilm,
	watched: Boolean,
	today: LocalDate,
	franchiseId: Int,
	modifier: Modifier,
	onClick: () -> Unit
) {
	val out = film.isOut(today)
	Row(
		modifier.fillMaxWidth().height(IntrinsicSize.Min).appCard().clickable(onClick = onClick),
		verticalAlignment = Alignment.CenterVertically
	) {
		PosterBox(
			film.posterPath, film.title,
			Modifier.padding(6.dp).heroPoster(heroPosterKey("franchise-$franchiseId", MediaType.MOVIE, film.id)).width(PosterWidth)
		)
		Column(Modifier.weight(1f).padding(vertical = 10.dp).padding(start = 8.dp, end = 8.dp)) {
			Text(
				"#$number",
				style = MaterialTheme.typography.labelSmall,
				fontWeight = FontWeight.Bold,
				color = MaterialTheme.colorScheme.onSurfaceVariant
			)
			Spacer(Modifier.height(2.dp))
			Text(film.title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
			Spacer(Modifier.height(4.dp))
			Row(verticalAlignment = Alignment.CenterVertically) {
				Text(
					when {
						film.releaseDate == null -> "Announced"
						out -> "${film.releaseDate.year}"
						else -> "Coming ${film.releaseDate.year}"
					},
					style = MaterialTheme.typography.labelMedium,
					color = if (out) MaterialTheme.colorScheme.onSurfaceVariant else Accent.teal
				)
				val rating = film.voteAverage?.takeIf { out && it > 0 }
				if (rating != null) {
					Spacer(Modifier.width(10.dp))
					Icon(Icons.Rounded.Star, contentDescription = null, tint = Accent.gold, modifier = Modifier.size(14.dp))
					Spacer(Modifier.width(2.dp))
					Text(((rating * 10).toInt() / 10.0).toString(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
				}
			}
		}
		if (out || watched) WatchedMark(watched, Modifier.padding(end = 14.dp))
	}
}

@Composable
private fun WatchedMark(watched: Boolean, modifier: Modifier) {
	if (watched) {
		Box(modifier.size(26.dp).background(Accent.teal, CircleShape), contentAlignment = Alignment.Center) {
			Icon(Icons.Rounded.Check, contentDescription = "Watched", tint = MaterialTheme.colorScheme.surface, modifier = Modifier.size(18.dp))
		}
	} else {
		Box(modifier.size(26.dp).border(1.5.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.18f), CircleShape))
	}
}
