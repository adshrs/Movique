package org.example.movique.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedCard
import org.example.movique.theme.lightCardShadow
import org.example.movique.ui.components.hero.heroPoster
import org.example.movique.ui.components.hero.heroPosterKey
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.key
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import coil3.compose.AsyncImage
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.number
import kotlinx.datetime.plus
import org.example.movique.MediaDetailsScreen
import org.example.movique.recommendation.UpcomingItem
import org.example.movique.theme.Accent
import org.example.movique.theme.TopBarHeight
import org.example.movique.ui.components.loader.MoviquePullToRefresh
import org.example.movique.ui.components.topbar.BackTopBar
import org.example.movique.viewmodel.ComingSoonFilter
import org.example.movique.viewmodel.ComingSoonViewModel
import org.koin.compose.viewmodel.koinViewModel

// One spacing scale for the whole screen.
private val ScreenPadding = 16.dp
private val CardGap = 8.dp // the search list's spacing between cards
private val GroupGap = 24.dp
private val PosterWidth = 64.dp
private val DateWidth = 44.dp
private val DateGap = 8.dp
private val CardShape = RoundedCornerShape(16.dp)
private val PosterShape = RoundedCornerShape(12.dp)
private val TileShape = RoundedCornerShape(12.dp)

/** The app's card look (as the search results): hairline border, light-mode shadow, 16dp corners. */
@Composable
private fun Modifier.appCard(): Modifier = this
	.lightCardShadow(CardShape)
	.clip(CardShape)
	.background(MaterialTheme.colorScheme.surfaceContainer)
	.border(0.5.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f), CardShape)

private val LibraryColor: Color @Composable get() = Accent.gold
private val ForYouColor: Color @Composable get() = Accent.teal

/**
 * Coming Soon: what's coming out from the user's library (saved movies, next episodes of their
 * shows) and upcoming releases picked for their taste. A timeline by default; the top bar button
 * switches to a month calendar. Pull down to refresh.
 */
@Composable
fun ComingSoonScreen(navController: NavHostController) {
	val viewModel = koinViewModel<ComingSoonViewModel>()
	val state by viewModel.state.collectAsStateWithLifecycle()
	// Saved with the back stack entry: back from details keeps the view; opening from the drawer is a new entry, so a timeline.
	var calendar by rememberSaveable { mutableStateOf(false) }
	val open: (UpcomingItem) -> Unit = {
		navController.navigate(MediaDetailsScreen(it.id, it.mediaType, it.posterPath, it.backdropPath, heroKey = heroKeyOf(it)))
	}

	val density = LocalDensity.current
	val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
	val contentTop = statusTop + TopBarHeight
	val contentTopPx = with(density) { contentTop.toPx() }

	Box(Modifier.fillMaxSize()) {
		Scaffold {
			MoviquePullToRefresh(
				isRefreshing = state.refreshing,
				onRefresh = { viewModel.load(refresh = true) },
				topPx = { contentTopPx },
				enabled = !state.loading
			) {
				val shown = state.shown
				// Each view keeps its own scroll position, starting at the top.
				key(calendar) {
				LazyColumn(
					state = rememberLazyListState(),
					modifier = Modifier.fillMaxSize(),
					contentPadding = PaddingValues(top = contentTop + 12.dp, bottom = 112.dp)
				) {
					item(key = "filters", contentType = "filters") {
						FilterRow(state.filter, state.items, enabled = !state.loading, onSelect = viewModel::setFilter)
					}
					if (state.incomplete && !state.loading) {
						item(key = "incomplete", contentType = "notice") {
							IncompleteNotice(onRetry = { viewModel.load(refresh = true) })
						}
					}
					when {
						state.loading -> items(6, contentType = { "skeleton" }) { i ->
							if (i == 0) Spacer(Modifier.height(GroupGap - CardGap))
							SkeletonRow()
						}
						calendar -> item(key = "calendar", contentType = "calendar") {
							CalendarView(state.today, shown, open)
						}
						shown.isEmpty() -> item(key = "empty", contentType = "empty") { EmptyState(state.filter) }
						else -> groupByWhen(shown, state.today).forEachIndexed { index, (label, group) ->
							item(key = "h:$label", contentType = "header") { GroupHeader(label, group.size, first = index == 0) }
							itemsIndexed(group, key = { _, it -> "${it.mediaType}:${it.id}:${it.date}" }, contentType = { _, _ -> "release" }) { i, it ->
								ReleaseRow(
									it, state.today,
									showDate = i == 0 || group[i - 1].date != it.date,
									modifier = Modifier.padding(horizontal = ScreenPadding).padding(bottom = CardGap)
								) { open(it) }
							}
						}
					}
				}
				}
			}
		}

		BackTopBar(
			title = "Coming Soon",
			onBack = { navController.popBackStack() },
			actions = {
				IconButton(onClick = { calendar = !calendar }) {
					Icon(
						if (calendar) Icons.AutoMirrored.Outlined.FormatListBulleted else Icons.Outlined.CalendarMonth,
						contentDescription = if (calendar) "Show as list" else "Show as calendar",
						tint = MaterialTheme.colorScheme.onSurface
					)
				}
			}
		)
	}
}

// ---- Filters ---------------------------------------------------------------------------------

@Composable
private fun FilterRow(selected: ComingSoonFilter, items: List<UpcomingItem>, enabled: Boolean, onSelect: (ComingSoonFilter) -> Unit) {
	Row(
		modifier = Modifier
			.fillMaxWidth()
			.horizontalScroll(rememberScrollState())
			.padding(horizontal = ScreenPadding),
		horizontalArrangement = Arrangement.spacedBy(8.dp)
	) {
		ComingSoonFilter.entries.forEach { filter ->
			val count = when (filter) {
				ComingSoonFilter.ALL -> items.size
				ComingSoonFilter.LIBRARY -> items.count { it.fromLibrary }
				ComingSoonFilter.FOR_YOU -> items.count { !it.fromLibrary }
			}
			val dot = when (filter) {
				ComingSoonFilter.ALL -> null
				ComingSoonFilter.LIBRARY -> LibraryColor
				ComingSoonFilter.FOR_YOU -> ForYouColor
			}
			FilterChip(filter.label, count.takeIf { enabled }, dot, filter == selected) { onSelect(filter) }
		}
	}
}

@Composable
private fun FilterChip(label: String, count: Int?, dot: Color?, selected: Boolean, onClick: () -> Unit) {
	val colors = MaterialTheme.colorScheme
	val content = if (selected) colors.onPrimary else colors.onSurface
	Row(
		modifier = Modifier
			.height(IntrinsicSize.Min)
			.clip(CircleShape)
			.background(if (selected) colors.primary else colors.surfaceContainer)
			.clickable(onClick = onClick)
			.padding(
				start = if (dot != null) 12.dp else 14.dp,
				end = if (count != null) 5.dp else 14.dp,
				top = 5.dp,
				bottom = 5.dp
			),
		verticalAlignment = Alignment.CenterVertically
	) {
		if (dot != null) {
			Box(Modifier.size(7.dp).background(dot, CircleShape))
			Spacer(Modifier.width(6.dp))
		}
		// Same height with or without a count, so the chips line up.
		Text(label, style = MaterialTheme.typography.labelLarge, color = content)
		if (count != null) {
			Spacer(Modifier.width(6.dp))
			Box(
				Modifier
					.background(content.copy(alpha = 0.12f), CircleShape)
					.padding(horizontal = 8.dp, vertical = 2.dp),
				contentAlignment = Alignment.Center
			) {
				Text("$count", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = content)
			}
		}
	}
}

@Composable
private fun IncompleteNotice(onRetry: () -> Unit) {
	Row(
		modifier = Modifier
			.padding(horizontal = ScreenPadding)
			.padding(top = 12.dp)
			.fillMaxWidth()
			.appCard()
			.padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
		verticalAlignment = Alignment.CenterVertically
	) {
		Icon(Icons.Rounded.CloudOff, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
		Spacer(Modifier.width(10.dp))
		Text(
			"Some releases couldn't load",
			style = MaterialTheme.typography.bodyMedium,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
			modifier = Modifier.weight(1f)
		)
		TextButton(onClick = onRetry) { Text("Retry") }
	}
}

// ---- Timeline --------------------------------------------------------------------------------

@Composable
private fun GroupHeader(label: String, count: Int, first: Boolean) {
	Row(
		modifier = Modifier
			.fillMaxWidth()
			.padding(horizontal = ScreenPadding)
			.padding(top = if (first) 20.dp else GroupGap - CardGap, bottom = 12.dp),
		verticalAlignment = Alignment.Bottom
	) {
		Text(label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
		Spacer(Modifier.width(8.dp))
		Text(
			if (count == 1) "1 release" else "$count releases",
			style = MaterialTheme.typography.bodySmall,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
			modifier = Modifier.padding(bottom = 2.dp)
		)
	}
}

/**
 * One release: the date on its own on the left (only on the first release of that day, so a day
 * reads as one block), and the title card on the right, styled like the app's other list cards.
 */
@Composable
private fun ReleaseRow(item: UpcomingItem, today: LocalDate, showDate: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
	val accent = if (item.fromLibrary) LibraryColor else ForYouColor
	Row(modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
		DateColumn(item.date, accent, visible = showDate)
		Spacer(Modifier.width(DateGap))
		ReleaseCard(item, today, accent, Modifier.weight(1f), onClick)
	}
}

/** The card: matches the search result card (16dp corners, hairline border, light-mode shadow, 6dp poster inset). */
@Composable
private fun ReleaseCard(item: UpcomingItem, today: LocalDate, accent: Color, modifier: Modifier, onClick: () -> Unit) {
	OutlinedCard(
		modifier = modifier
			.lightCardShadow(CardShape)
			.clickable(indication = null, interactionSource = null, onClick = onClick),
		colors = CardDefaults.cardColors(
			containerColor = MaterialTheme.colorScheme.surfaceContainer,
			contentColor = MaterialTheme.colorScheme.onSurface
		),
		border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)),
		shape = CardShape
	) {
		Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
			Box(
				Modifier
					.padding(6.dp)
					.heroPoster(heroKeyOf(item)) // flies into the details screen
					.width(PosterWidth)
					.aspectRatio(2f / 3f)
					.background(MaterialTheme.colorScheme.surfaceVariant, PosterShape)
					.clip(PosterShape)
			) {
				AsyncImage(
					model = item.posterPath?.let { "https://image.tmdb.org/t/p/w500$it" }, // the size details shows, so the hero needs no reload
					contentDescription = item.title,
					contentScale = ContentScale.Crop,
					modifier = Modifier.fillMaxSize()
				)
			}
			Column(
				Modifier
					.fillMaxHeight()
					.padding(vertical = 10.dp)
					.padding(start = 8.dp, end = 10.dp)
			) {
				Text(
					item.title,
					style = MaterialTheme.typography.titleSmall,
					color = MaterialTheme.colorScheme.onSurface,
					maxLines = 2,
					overflow = TextOverflow.Ellipsis
				)
				Spacer(Modifier.height(4.dp))
				Text(
					item.detail,
					style = MaterialTheme.typography.labelMedium,
					color = MaterialTheme.colorScheme.onSurfaceVariant,
					maxLines = 1,
					overflow = TextOverflow.Ellipsis
				)
				Spacer(Modifier.weight(1f).height(8.dp))
				Row(verticalAlignment = Alignment.CenterVertically) {
					// The reason takes what the countdown leaves, and shortens if it must.
					Box(Modifier.weight(1f)) {
						Text(
							if (item.fromLibrary) "In your library" else item.reason ?: "For you",
							style = MaterialTheme.typography.labelSmall,
							fontWeight = FontWeight.Medium,
							color = MaterialTheme.colorScheme.onSurface,
							maxLines = 1,
							overflow = TextOverflow.Ellipsis,
							modifier = Modifier
								.background(accent.copy(alpha = 0.18f), CircleShape)
								.padding(horizontal = 8.dp, vertical = 3.dp)
						)
					}
					Spacer(Modifier.width(8.dp))
					Countdown(today.daysUntil(item.date), accent)
				}
			}
		}
	}
}

/** "in 6 days"; today and tomorrow stand out as a filled pill. */
@Composable
private fun Countdown(days: Int, accent: Color) {
	val label = countdown(days)
	if (days <= 1) {
		Text(
			label,
			style = MaterialTheme.typography.labelSmall,
			fontWeight = FontWeight.Bold,
			color = MaterialTheme.colorScheme.surface,
			modifier = Modifier.background(accent, CircleShape).padding(horizontal = 8.dp, vertical = 3.dp)
		)
	} else {
		Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = accent, maxLines = 1)
	}
}

/** Month (accent), day, weekday: stacked outside the card, centred on it. Blank keeps the column for repeats. */
@Composable
private fun DateColumn(date: LocalDate, accent: Color, visible: Boolean) {
	Column(
		modifier = Modifier.width(DateWidth).fillMaxHeight(),
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.Center
	) {
		if (visible) {
			Text(MonthShort[date.month.number - 1].uppercase(), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = accent)
			Text(
				"${date.day}",
				style = MaterialTheme.typography.titleLarge.copy(fontSize = 24.sp, lineHeight = 28.sp),
				fontWeight = FontWeight.Bold,
				color = MaterialTheme.colorScheme.onSurface
			)
			Text(WeekdayShort[date.dayOfWeek.isoDayNumber - 1], style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
		}
	}
}

/** A placeholder row while the first load runs, the same shape as a release, pulsing gently. */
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
			.height(IntrinsicSize.Min)
			.graphicsLayer { alpha = pulse }
	) {
		Column(Modifier.width(DateWidth).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)) {
			Box(Modifier.width(26.dp).height(10.dp).clip(CircleShape).background(block))
			Box(Modifier.width(30.dp).height(22.dp).clip(CircleShape).background(block))
			Box(Modifier.width(24.dp).height(10.dp).clip(CircleShape).background(block))
		}
		Spacer(Modifier.width(DateGap))
		Row(
			Modifier
				.weight(1f)
				.appCard()
		) {
			Box(Modifier.padding(6.dp).width(PosterWidth).aspectRatio(2f / 3f).clip(PosterShape).background(block))
			Column(Modifier.weight(1f).padding(vertical = 10.dp).padding(start = 8.dp, end = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
				Box(Modifier.fillMaxWidth(0.75f).height(14.dp).clip(CircleShape).background(block))
				Box(Modifier.fillMaxWidth(0.35f).height(10.dp).clip(CircleShape).background(block))
				Spacer(Modifier.height(24.dp))
				Box(Modifier.fillMaxWidth(0.5f).height(18.dp).clip(CircleShape).background(block))
			}
		}
	}
}

@Composable
private fun EmptyState(filter: ComingSoonFilter) {
	Column(
		Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 64.dp),
		horizontalAlignment = Alignment.CenterHorizontally
	) {
		Box(
			Modifier.size(72.dp).background(MaterialTheme.colorScheme.surfaceContainer, CircleShape),
			contentAlignment = Alignment.Center
		) {
			Icon(Icons.Rounded.EventBusy, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(32.dp))
		}
		Spacer(Modifier.height(16.dp))
		Text("Nothing coming up", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
		Spacer(Modifier.height(6.dp))
		Text(
			when (filter) {
				ComingSoonFilter.LIBRARY -> "Save upcoming movies or the shows you follow, and their release dates show up here."
				ComingSoonFilter.FOR_YOU -> "Favourite or rate a few titles so Movique can pick upcoming releases for you."
				ComingSoonFilter.ALL -> "Nothing is scheduled yet. Pull down to check again."
			},
			style = MaterialTheme.typography.bodyMedium,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
			textAlign = TextAlign.Center
		)
	}
}

// ---- Calendar --------------------------------------------------------------------------------

/**
 * A month grid: a dot on every day with a release (gold: library, teal: for you). Tapping a
 * day lists what comes out then. Starts on the month of the first release; goes from this month
 * to the last month with a release.
 */
@Composable
private fun CalendarView(today: LocalDate, items: List<UpcomingItem>, open: (UpcomingItem) -> Unit) {
	val byDay = remember(items) { items.groupBy { it.date } }
	val thisMonth = monthOf(today)
	val lastMonth = items.maxOfOrNull { it.date }?.let { monthOf(it) }?.takeIf { it > thisMonth } ?: thisMonth
	val firstRelease = items.firstOrNull()?.date ?: today

	// Saved (as ISO dates) so coming back from a title's details keeps the month and day.
	var monthStartIso by rememberSaveable(today, firstRelease) { mutableStateOf(monthOf(firstRelease).toString()) }
	var selectedIso by rememberSaveable(today, firstRelease) { mutableStateOf(firstRelease.toString()) }
	val monthStart = LocalDate.parse(monthStartIso)
	val selected = LocalDate.parse(selectedIso)
	var direction by remember { mutableIntStateOf(1) }

	fun goTo(month: LocalDate, step: Int) {
		direction = step
		monthStartIso = month.toString()
		// Select the month's first release, or else its first day still to come.
		selectedIso = (items.firstOrNull { monthOf(it.date) == month }?.date ?: if (month == thisMonth) today else month).toString()
	}

	Column(Modifier.padding(horizontal = ScreenPadding).padding(top = 20.dp)) {
		Column(
			Modifier
				.fillMaxWidth()
				.appCard()
				.padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 12.dp)
		) {
			Row(verticalAlignment = Alignment.CenterVertically) {
				Text(
					"${MonthLong[monthStart.month.number - 1]} ${monthStart.year}",
					style = MaterialTheme.typography.titleMedium,
					fontWeight = FontWeight.SemiBold,
					color = MaterialTheme.colorScheme.onSurface,
					modifier = Modifier.weight(1f)
				)
				MonthArrow(Icons.Rounded.ChevronLeft, "Previous month", enabled = monthStart > thisMonth) {
					goTo(monthStart.minus(DatePeriod(months = 1)), -1)
				}
				Spacer(Modifier.width(4.dp))
				MonthArrow(Icons.Rounded.ChevronRight, "Next month", enabled = monthStart < lastMonth) {
					goTo(monthStart.plus(DatePeriod(months = 1)), 1)
				}
			}
			Spacer(Modifier.height(6.dp))
			Row(Modifier.fillMaxWidth().padding(end = 6.dp)) {
				WeekdayShort.forEach {
					Text(
						it.take(1),
						style = MaterialTheme.typography.labelMedium,
						color = MaterialTheme.colorScheme.onSurfaceVariant,
						modifier = Modifier.weight(1f),
						textAlign = TextAlign.Center
					)
				}
			}
			Spacer(Modifier.height(4.dp))
			AnimatedContent(
				targetState = monthStart,
				transitionSpec = {
					(slideInHorizontally { it / 4 * direction } + fadeIn()) togetherWith
						(slideOutHorizontally { -it / 4 * direction } + fadeOut())
				},
				label = "month"
			) { start ->
				MonthGrid(start, today, selected, byDay) { selectedIso = it.toString() }
			}
			Spacer(Modifier.height(8.dp))
			Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(start = 2.dp)) {
				LegendDot(LibraryColor, "Your library")
				LegendDot(ForYouColor, "For you")
			}
		}

		val onDay = byDay[selected].orEmpty()
		Row(
			modifier = Modifier.fillMaxWidth().padding(top = GroupGap, bottom = 12.dp),
			verticalAlignment = Alignment.Bottom
		) {
			Text(
				"${WeekdayLong[selected.dayOfWeek.isoDayNumber - 1]}, ${MonthLong[selected.month.number - 1]} ${selected.day}",
				style = MaterialTheme.typography.titleMedium,
				fontWeight = FontWeight.SemiBold,
				color = MaterialTheme.colorScheme.onSurface
			)
			if (onDay.isNotEmpty()) {
				Spacer(Modifier.width(8.dp))
				Text(
					if (onDay.size == 1) "1 release" else "${onDay.size} releases",
					style = MaterialTheme.typography.bodySmall,
					color = MaterialTheme.colorScheme.onSurfaceVariant,
					modifier = Modifier.padding(bottom = 2.dp)
				)
			}
		}
		if (onDay.isEmpty()) {
			Row(
				modifier = Modifier
					.fillMaxWidth()
					.appCard()
					.padding(horizontal = 16.dp, vertical = 18.dp),
				verticalAlignment = Alignment.CenterVertically
			) {
				Icon(Icons.Rounded.EventAvailable, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
				Spacer(Modifier.width(12.dp))
				Text("Nothing comes out on this day", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
			}
		} else {
			onDay.forEachIndexed { i, item -> ReleaseRow(item, today, showDate = i == 0, modifier = Modifier.padding(bottom = CardGap)) { open(item) } }
		}
	}
}

@Composable
private fun MonthArrow(icon: androidx.compose.ui.graphics.vector.ImageVector, description: String, enabled: Boolean, onClick: () -> Unit) {
	Box(
		modifier = Modifier
			.size(width = 48.dp, height = 30.dp) // a horizontal oval
			.clip(CircleShape)
			.background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = if (enabled) 1f else 0.4f))
			.clickable(enabled = enabled, onClick = onClick),
		contentAlignment = Alignment.Center
	) {
		Icon(
			icon,
			contentDescription = description,
			tint = MaterialTheme.colorScheme.onSurface,
			modifier = Modifier.size(20.dp).alpha(if (enabled) 1f else 0.3f)
		)
	}
}

@Composable
private fun LegendDot(color: Color, label: String) {
	Row(verticalAlignment = Alignment.CenterVertically) {
		Box(Modifier.size(6.dp).background(color, CircleShape))
		Spacer(Modifier.width(6.dp))
		Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
	}
}

@Composable
private fun MonthGrid(
	monthStart: LocalDate,
	today: LocalDate,
	selected: LocalDate,
	byDay: Map<LocalDate, List<UpcomingItem>>,
	onSelect: (LocalDate) -> Unit
) {
	val daysInMonth = monthStart.daysUntil(monthStart.plus(DatePeriod(months = 1)))
	val leading = monthStart.dayOfWeek.isoDayNumber - 1 // weeks start on Monday
	val rows = (leading + daysInMonth + 6) / 7
	val gold = LibraryColor
	val teal = ForYouColor
	val colors = MaterialTheme.colorScheme
	Column(Modifier.padding(end = 6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
		repeat(rows) { row ->
			Row(Modifier.fillMaxWidth().height(38.dp)) {
				repeat(7) { col ->
					val index = row * 7 + col - leading
					Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
						if (index in 0 until daysInMonth) {
							val date = monthStart.plus(DatePeriod(days = index))
							val releases = byDay[date].orEmpty()
							val isSelected = date == selected
							val isPast = date < today
							Column(
								modifier = Modifier
									.size(width = 38.dp, height = 38.dp)
									.clip(TileShape)
									.background(if (isSelected) colors.primary else Color.Transparent)
									.then(if (date == today && !isSelected) Modifier.border(1.5.dp, gold, TileShape) else Modifier)
									.clickable(enabled = !isPast) { onSelect(date) },
								horizontalAlignment = Alignment.CenterHorizontally,
								verticalArrangement = Arrangement.Center
							) {
								Text(
									"${date.day}",
									style = MaterialTheme.typography.bodyMedium,
									fontWeight = if (releases.isNotEmpty()) FontWeight.Bold else FontWeight.Normal,
									color = when {
										isSelected -> colors.onPrimary
										isPast -> colors.onSurface.copy(alpha = 0.3f)
										else -> colors.onSurface
									}
								)
								Spacer(Modifier.height(2.dp))
								Row(Modifier.height(4.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
									if (releases.any { it.fromLibrary }) Box(Modifier.size(4.dp).background(if (isSelected) colors.onPrimary else gold, CircleShape))
									if (releases.any { !it.fromLibrary }) Box(Modifier.size(4.dp).background(if (isSelected) colors.onPrimary.copy(alpha = 0.7f) else teal, CircleShape))
								}
							}
						}
					}
				}
			}
		}
	}
}

// ---- Dates -----------------------------------------------------------------------------------

private fun heroKeyOf(item: UpcomingItem) = heroPosterKey("coming-soon", item.mediaType, item.id)

private fun monthOf(date: LocalDate) = LocalDate(date.year, date.month.number, 1)

/** Releases in date order, grouped: Today, Tomorrow, This week, Next week, then by month. */
private fun groupByWhen(items: List<UpcomingItem>, today: LocalDate): List<Pair<String, List<UpcomingItem>>> =
	items.groupBy { item ->
		val days = today.daysUntil(item.date)
		when {
			days <= 0 -> "Today"
			days == 1 -> "Tomorrow"
			days <= 6 -> "This week"
			days <= 13 -> "Next week"
			item.date.year == today.year && item.date.month == today.month -> "Later in ${MonthLong[today.month.number - 1]}"
			item.date.year == today.year -> MonthLong[item.date.month.number - 1]
			else -> "${MonthLong[item.date.month.number - 1]} ${item.date.year}"
		}
	}.toList()

private fun countdown(days: Int): String = when {
	days <= 0 -> "Today"
	days == 1 -> "Tomorrow"
	days < 14 -> "in $days days"
	days < 60 -> "in ${days / 7} weeks"
	else -> "in ${days / 30} months"
}

private val MonthShort = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
private val MonthLong = listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")
private val WeekdayShort = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
private val WeekdayLong = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
