package org.example.movique.ui

import org.example.movique.theme.mediaCardTitle
import org.example.movique.util.tools.goBack

import androidx.compose.runtime.setValue
import org.example.movique.ui.components.text.SeeMoreRow
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.Placeholder
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.material.icons.rounded.WatchLater
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import coil3.compose.AsyncImage
import org.example.movique.MediaDetailsScreen
import org.example.movique.data.local.GenreDial
import org.example.movique.recommendation.TasteReport
import org.example.movique.theme.Accent
import org.example.movique.theme.LocalIsDarkTheme
import org.example.movique.ui.components.bottombar.noBarBottomSpace
import org.example.movique.ui.components.dropdown.CompactDropdownMenu
import org.example.movique.ui.components.dropdown.CompactMenuItem
import org.example.movique.ui.components.profile.Label
import org.example.movique.ui.components.profile.PosterWall
import org.example.movique.ui.components.profile.RankBadge
import org.example.movique.ui.components.profile.SectionLabel
import org.example.movique.ui.components.topbar.FloatingBackBar
import org.example.movique.ui.components.topbar.RevealTitleBar
import org.example.movique.viewmodel.YourTasteViewModel
import org.koin.compose.viewmodel.koinViewModel
import kotlin.math.roundToInt

/** Genres shown before "Show all genres": the ones the user watches most. */
private const val TopGenresShown = 8

/** As on the Profile and Franchises pages. */
private val SectionGap = 28.dp

/** The poster wall's height below the status bar: a little shorter than the Profile's. */
private val WallHeight = 196.dp

/**
 * What the recommendation engine has learned about the user (all worked out on the device), and
 * the genre dials that tune it: More / Normal / Less / Never per genre. Laid out like the
 * Profile: a wall of the titles that shape it, a sentence that sums it up, then flat sections.
 */
@Composable
fun YourTasteScreen(navController: NavHostController) {
	val viewModel = koinViewModel<YourTasteViewModel>()
	val state by viewModel.state.collectAsStateWithLifecycle()
	val report = state.report
	val scroll = rememberScrollState()
	val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
	val density = LocalDensity.current
	// The title bar slides in once the headline has gone up under it.
	val revealAt = with(density) { (WallHeight - 24.dp).toPx() }
	val showBar by remember { derivedStateOf { scroll.value > revealAt } }
	val back = { navController.goBack() }

	Box(Modifier.fillMaxSize()) {
		Scaffold {
			if (report == null) {
				Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
				return@Scaffold
			}
			Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
				Hero(report, wallHeight = statusBar + WallHeight, parallax = { scroll.value * 0.4f })

				if (report.influences.isNotEmpty()) {
					Section("What shapes your picks", "The titles that count most, and why.") {
						Influences(report.influences) { influence ->
							navController.navigate(MediaDetailsScreen(influence.id, influence.mediaType, influence.posterPath))
						}
					}
				}

				Section("Genres", "Tune how often each one shows up in your recommendations.") {
					Genres(report, state.dials, viewModel::setDial)
				}

				val themes = report.themes.mapNotNull { (id, _) -> state.themeNames[id] }
				if (themes.isNotEmpty()) {
					Section("Themes", "What the titles you love tend to be about.") { Themes(themes) }
				}

				if (report.decades.size >= 2) {
					Section("Eras", "When the titles you like were made.") {
						Box(Modifier.padding(horizontal = 20.dp)) { EraChart(report.decades) }
					}
				}

				if (report.languages.isNotEmpty()) {
					Section("Languages", "The original languages of what you watch.") { Languages(report.languages) }
				}

				Footnote()
				Spacer(Modifier.height(noBarBottomSpace()))
			}
		}
		FloatingBackBar(onBack = back)
		RevealTitleBar(visible = showBar, title = "Your Taste", onBack = back)
	}
}

/* ---------------------------------------------------------------- the top */

/**
 * The titles that shape your taste as a wall behind the status bar (a soft gold and teal wash
 * when there are too few), then a sentence that sums it up and the numbers behind it.
 */
@Composable
private fun Hero(report: TasteReport, wallHeight: androidx.compose.ui.unit.Dp, parallax: () -> Float) {
	Box(Modifier.fillMaxWidth()) {
		PosterWall(report.influences.mapNotNull { it.posterPath }, wallHeight, parallax)
		Column(Modifier.fillMaxWidth().padding(top = wallHeight - 40.dp).padding(horizontal = 20.dp)) {
			Label(
				when (report.learnedFrom) {
					0 -> "Your taste"
					1 -> "Learned from 1 title"
					else -> "Learned from ${report.learnedFrom} titles"
				}
			)
			Spacer(Modifier.height(8.dp))
			Text(
				headline(report),
				fontSize = 24.sp,
				lineHeight = 31.sp,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
				modifier = Modifier.semantics { heading() }
			)
			val movies = report.movieShare
			if (report.learnedFrom > 0 && movies != null) {
				Spacer(Modifier.height(20.dp))
				Split(movies)
			}
		}
	}
}

/**
 * "You're drawn to Drama and Action, mostly in films, with a soft spot for the 2000s." The
 * findings stand out; the words around them stay quiet. Leaves out whatever isn't known yet.
 */
@Composable
private fun headline(report: TasteReport) = buildAnnotatedString {
	val strong = SpanStyle(color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
	if (report.learnedFrom == 0) {
		append("Nothing learned yet. ")
		withStyle(strong) { append("Favourite, rate or save") }
		append(" a few titles and your taste shows up here.")
		return@buildAnnotatedString
	}
	val names = TasteReport.tunableGenres.toMap()
	val top = report.genres.entries.filter { it.value > 0 && it.key in names }.sortedByDescending { it.value }.take(2).map { names.getValue(it.key) }
	val era = report.decades.maxByOrNull { it.second }?.first
	val parts = mutableListOf<() -> Unit>()
	if (top.isNotEmpty()) parts += {
		append("You're drawn to ")
		withStyle(strong) { append(top[0]) }
		if (top.size > 1) { append(" and "); withStyle(strong) { append(top[1]) } }
	}
	report.movieShare?.let { share ->
		parts += {
			append(if (parts.size > 1) "mostly in " else "You watch mostly ")
			when {
				share >= 0.6 -> withStyle(strong) { append("films") }
				share <= 0.4 -> withStyle(strong) { append("TV series") }
				else -> { withStyle(strong) { append("films and TV") }; append(" alike") }
			}
		}
	}
	if (era != null) parts += {
		append(if (parts.size > 1) "with a soft spot for the " else "You have a soft spot for the ")
		withStyle(strong) { append("${era}s") }
	}
	parts.forEachIndexed { i, part ->
		if (i > 0) append(", ")
		part()
	}
	append(".")
}

/** Films and TV as two numbers over one bar, split where your watching splits. */
@Composable
private fun Split(movieShare: Double) {
	val movies = (movieShare * 100).roundToInt()
	Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
		Row(verticalAlignment = Alignment.Bottom) {
			Share("$movies%", "Films", Accent.gold, Modifier.weight(1f))
			Share("${100 - movies}%", "TV", Accent.teal, Modifier.weight(1f), end = true)
		}
		Row(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
			if (movies > 0) Box(Modifier.weight(movies.toFloat()).fillMaxHeight().clip(CircleShape).background(Accent.gold))
			if (movies < 100) Box(Modifier.weight((100 - movies).toFloat()).fillMaxHeight().clip(CircleShape).background(Accent.teal))
		}
	}
}

@Composable
private fun Share(value: String, label: String, color: Color, modifier: Modifier, end: Boolean = false) {
	Column(modifier, horizontalAlignment = if (end) Alignment.End else Alignment.Start) {
		Text(value, fontSize = 22.sp, lineHeight = 26.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
		Row(verticalAlignment = Alignment.CenterVertically) {
			Box(Modifier.size(6.dp).background(color, CircleShape))
			Spacer(Modifier.width(6.dp))
			Label(label)
		}
	}
}

/* ---------------------------------------------------------------- sections */

/** A Profile-style section: its title, a line on what it is, then the content. */
@Composable
private fun Section(title: String, subtitle: String, content: @Composable () -> Unit) {
	Column(Modifier.fillMaxWidth().padding(top = SectionGap)) {
		SectionLabel(title)
		Text(
			subtitle,
			style = MaterialTheme.typography.bodyMedium,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
			modifier = Modifier.padding(horizontal = 20.dp)
		)
		Spacer(Modifier.height(14.dp))
		content()
	}
}

/** The titles that count most, as posters with their rank, the strongest in gold. */
@Composable
private fun Influences(influences: List<TasteReport.Influence>, onOpen: (TasteReport.Influence) -> Unit) {
	LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
		itemsIndexed(influences, key = { _, it -> "${it.mediaType}:${it.id}" }) { index, influence ->
			Column(
				Modifier
					.width(108.dp)
					.clip(RoundedCornerShape(12.dp))
					.clickable(onClickLabel = "Open ${influence.title}") { onOpen(influence) }
			) {
				Box {
					AsyncImage(
						model = influence.posterPath?.let { "https://image.tmdb.org/t/p/w185$it" },
						contentDescription = null,
						contentScale = ContentScale.Crop,
						modifier = Modifier
							.fillMaxWidth()
							.aspectRatio(2f / 3f)
							.clip(RoundedCornerShape(12.dp))
							.background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
					)
					RankBadge(index + 1, filled = true, modifier = Modifier.padding(6.dp))
				}
				Spacer(Modifier.height(8.dp))
				Text(
					influence.title,
					style = MaterialTheme.typography.mediaCardTitle,
					color = MaterialTheme.colorScheme.onSurface,
					maxLines = 1,
					overflow = TextOverflow.Ellipsis
				)
				if (influence.why.isNotEmpty()) Spacer(Modifier.height(3.dp))
				WhyItCounts(influence.why)
			}
		}
	}
}

/**
 * Why a title counts, as the Profile's library marks in one line: a heart for a favourite, the
 * stars you gave it, an eye if watched, a clock if it's on your watchlist. [why] is the engine's
 * "Favourite · Rated 5★"; anything it doesn't recognise is shown as words.
 */
@Composable
private fun WhyItCounts(why: String) {
	if (why.isBlank()) return
	val muted = MaterialTheme.colorScheme.onSurfaceVariant
	Row(
		Modifier.semantics(mergeDescendants = true) { contentDescription = why },
		horizontalArrangement = Arrangement.spacedBy(8.dp),
		verticalAlignment = Alignment.CenterVertically
	) {
		why.split(" · ").forEach { part ->
			when {
				part == "Favourite" -> Icon(Icons.Rounded.Favorite, null, tint = FavoriteRed, modifier = Modifier.size(13.dp))
				part.startsWith("Rated ") -> Row(verticalAlignment = Alignment.CenterVertically) {
					Icon(Icons.Rounded.Star, null, tint = Accent.gold, modifier = Modifier.size(13.dp))
					Spacer(Modifier.width(2.dp))
					Text(part.removePrefix("Rated ").removeSuffix("★"), style = MaterialTheme.typography.labelMedium, color = muted)
				}
				part == "Watched" -> Icon(Icons.Rounded.Visibility, null, tint = Accent.teal, modifier = Modifier.size(14.dp))
				part == "On your watchlist" -> Icon(Icons.Rounded.WatchLater, null, tint = Accent.gold, modifier = Modifier.size(13.dp))
				else -> Text(part, style = MaterialTheme.typography.labelMedium, color = muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
			}
		}
	}
}

private val FavoriteRed = Color(0xFFE5484D)

/**
 * Every genre with how much you watch it and its dial. The top ones show first; the rest (and
 * any you already tuned) behind "Show all genres".
 */
@Composable
private fun Genres(report: TasteReport, dials: Map<Int, GenreDial>, onDial: (Int, GenreDial) -> Unit) {
	var showAll by rememberSaveable { mutableStateOf(false) }
	val all = remember(report) {
		TasteReport.tunableGenres.sortedWith(
			compareByDescending<Pair<Int, String>> { report.genres[it.first] ?: 0.0 }.thenBy { it.second }
		)
	}
	val top = all.take(TopGenresShown).map { it.first }.toSet()
	val shown = if (showAll) all else all.filter { it.first in top || it.first in dials }
	val most = all.firstOrNull()?.let { report.genres[it.first] }?.takeIf { it > 0 } ?: 1.0
	val leader = all.firstOrNull()?.first?.takeIf { (report.genres[it] ?: 0.0) > 0 }
	Column(Modifier.animateContentSize()) {
		shown.forEach { (id, name) ->
			GenreRow(name, ((report.genres[id] ?: 0.0) / most).coerceIn(0.0, 1.0), id == leader, dials[id] ?: GenreDial.NORMAL) { onDial(id, it) }
		}
		if (shown.size < all.size || showAll) {
			SeeMoreRow(
				expanded = showAll,
				onToggle = { showAll = !showAll },
				modifier = Modifier.padding(top = 10.dp),
				moreLabel = "Show all ${all.size} genres",
				lessLabel = "Show fewer"
			)
		}
	}
}

/** "Drama  ━━━━━━  [Normal ▾]": the one you watch most in gold. */
@Composable
private fun GenreRow(name: String, fraction: Double, leader: Boolean, dial: GenreDial, onDial: (GenreDial) -> Unit) {
	Row(
		Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(start = 20.dp, end = 16.dp),
		verticalAlignment = Alignment.CenterVertically
	) {
		Text(
			name,
			style = MaterialTheme.typography.bodyLarge,
			fontWeight = if (leader) FontWeight.SemiBold else FontWeight.Normal,
			color = if (dial == GenreDial.NEVER) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
			maxLines = 1,
			overflow = TextOverflow.Ellipsis,
			modifier = Modifier.width(112.dp)
		)
		Box(Modifier.weight(1f)) { Bar(fraction, if (leader) Accent.gold else Accent.teal) }
		Spacer(Modifier.width(14.dp))
		DialPill(dial, onDial)
	}
}

private val GenreDial.icon: ImageVector
	get() = when (this) {
		GenreDial.MORE -> Icons.AutoMirrored.Rounded.TrendingUp
		GenreDial.NORMAL -> Icons.Rounded.Remove
		GenreDial.LESS -> Icons.AutoMirrored.Rounded.TrendingDown
		GenreDial.NEVER -> Icons.Rounded.Block
	}

private val GenreDial.description: String
	get() = when (this) {
		GenreDial.MORE -> "Show it more often"
		GenreDial.NORMAL -> "Go by what you watch"
		GenreDial.LESS -> "Show it less often"
		GenreDial.NEVER -> "Never recommend it"
	}

/**
 * The genre's dial; tapping opens the four choices. Normal stays quiet; a changed one takes its
 * colour (teal more, gold less, red never), so what you've tuned stands out down the list.
 */
@Composable
private fun DialPill(dial: GenreDial, onDial: (GenreDial) -> Unit) {
	var open by remember { mutableStateOf(false) }
	val tint = when (dial) {
		GenreDial.MORE -> Accent.teal
		GenreDial.NORMAL -> null
		GenreDial.LESS -> Accent.gold
		GenreDial.NEVER -> NeverRed
	}
	val ink = if (tint == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
	Box {
		Row(
			Modifier
				.width(108.dp)
				.clip(CircleShape)
				.background(tint?.copy(alpha = 0.18f) ?: MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
				.clickable(onClickLabel = "Change how often you see it") { open = true }
				.padding(start = 10.dp, end = 6.dp, top = 7.dp, bottom = 7.dp),
			verticalAlignment = Alignment.CenterVertically
		) {
			if (tint != null) {
				Icon(dial.icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
				Spacer(Modifier.width(6.dp))
			} else Spacer(Modifier.width(4.dp))
			Text(dial.label, style = MaterialTheme.typography.labelLarge, color = ink, maxLines = 1, softWrap = false, modifier = Modifier.weight(1f))
			Icon(Icons.Rounded.ExpandMore, contentDescription = null, tint = ink, modifier = Modifier.size(18.dp))
		}
		CompactDropdownMenu(expanded = open, onDismissRequest = { open = false }) {
			GenreDial.entries.forEach { option ->
				CompactMenuItem(
					text = option.label,
					supporting = option.description,
					icon = option.icon,
					selected = option == dial,
					onClick = {
						open = false
						if (option != dial) onDial(option)
					}
				)
			}
		}
	}
}

private val NeverRed = FavoriteRed

/** The themes as words, largest first: the strongest in gold, fading as they get weaker. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Themes(themes: List<String>) {
	FlowRow(
		Modifier.fillMaxWidth().padding(horizontal = 20.dp),
		horizontalArrangement = Arrangement.spacedBy(14.dp),
		verticalArrangement = Arrangement.spacedBy(4.dp),
		itemVerticalAlignment = Alignment.CenterVertically
	) {
		themes.forEachIndexed { i, theme ->
			val size = (22 - i * 1.2f).coerceAtLeast(14f)
			Text(
				theme.replaceFirstChar { it.uppercase() },
				fontSize = size.sp,
				lineHeight = (size + 6).sp,
				fontWeight = if (i < 3) FontWeight.SemiBold else FontWeight.Normal,
				color = when {
					i == 0 -> Accent.gold
					i < 4 -> MaterialTheme.colorScheme.onSurface
					else -> MaterialTheme.colorScheme.onSurfaceVariant
				}
			)
		}
	}
}

/** "Korean  ━━━━  12%": shares of everything learned, the top one in gold. */
@Composable
private fun Languages(languages: List<Pair<String, Double>>) {
	val total = languages.sumOf { it.second }.takeIf { it > 0 } ?: 1.0
	val most = languages.maxOf { it.second }.takeIf { it > 0 } ?: 1.0
	Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
		languages.forEachIndexed { i, (code, score) ->
			Row(verticalAlignment = Alignment.CenterVertically) {
				Text(
					languageName(code),
					style = MaterialTheme.typography.bodyLarge,
					fontWeight = if (i == 0) FontWeight.SemiBold else FontWeight.Normal,
					color = MaterialTheme.colorScheme.onSurface,
					maxLines = 1,
					overflow = TextOverflow.Ellipsis,
					modifier = Modifier.width(112.dp)
				)
				Box(Modifier.weight(1f)) { Bar(score / most, if (i == 0) Accent.gold else Accent.teal) }
				Text(
					"${(score / total * 100).roundToInt()}%",
					style = MaterialTheme.typography.labelMedium,
					color = MaterialTheme.colorScheme.onSurfaceVariant,
					textAlign = TextAlign.End,
					modifier = Modifier.width(44.dp)
				)
			}
		}
	}
}

/** Where all this comes from, said once and quietly at the end. */
@Composable
private fun Footnote() {
	val muted = MaterialTheme.colorScheme.onSurfaceVariant
	// The lock sits in the text itself, centred on the first line, so it stays with the words
	// however they wrap.
	Text(
		buildAnnotatedString {
			appendInlineContent("lock", "🔒")
			append("  Worked out on this phone from what you save, rate and open.")
		},
		inlineContent = mapOf(
			"lock" to InlineTextContent(Placeholder(13.sp, 13.sp, PlaceholderVerticalAlign.TextCenter)) {
				Icon(Icons.Rounded.Lock, contentDescription = null, tint = muted, modifier = Modifier.fillMaxSize())
			}
		),
		style = MaterialTheme.typography.bodySmall,
		color = muted,
		textAlign = TextAlign.Center,
		modifier = Modifier.fillMaxWidth().padding(top = 36.dp, start = 32.dp, end = 32.dp)
	)
}

/** One column per decade, as tall as how much the user likes it. */
@Composable
internal fun EraChart(decades: List<Pair<Int, Double>>) {
	val first = decades.first().first
	val last = decades.last().first
	val all = (first..last step 10).map { decade -> decade to (decades.firstOrNull { it.first == decade }?.second ?: 0.0) }
	val peak = decades.maxBy { it.second }.first
	val gold = Accent.gold
	val teal = Accent.teal
	Row(
		modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
		horizontalArrangement = Arrangement.spacedBy(6.dp),
		verticalAlignment = Alignment.Bottom
	) {
		all.forEach { (decade, score) ->
			Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
				if (decade == peak) {
					Icon(Icons.Rounded.Star, contentDescription = "Your era", tint = gold, modifier = Modifier.size(14.dp))
					Spacer(Modifier.height(2.dp))
				}
				Box(
					Modifier
						.fillMaxWidth()
						.height((88 * score).coerceAtLeast(3.0).dp)
						.clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
						.background(
							if (decade == peak) Brush.verticalGradient(listOf(gold, teal))
							else Brush.verticalGradient(listOf(teal.copy(alpha = (0.45 + 0.55 * score).toFloat()), teal.copy(alpha = 0.3f)))
						)
				)
				Spacer(Modifier.height(6.dp))
				Text(
					"'${(decade % 100).toString().padStart(2, '0')}s",
					style = MaterialTheme.typography.labelSmall,
					color = MaterialTheme.colorScheme.onSurfaceVariant,
					maxLines = 1
				)
			}
		}
	}
}

/** A thin rounded bar filled to [fraction] (0..1); teal fading into [color] when given one. */
@Composable
internal fun Bar(fraction: Double, color: Color? = null) {
	val fill = color?.let { SolidColor(it) } ?: Brush.horizontalGradient(listOf(Accent.teal, Accent.gold))
	Box(
		Modifier
			.fillMaxWidth()
			.height(6.dp)
			.clip(CircleShape)
			.background(MaterialTheme.colorScheme.onSurface.copy(alpha = if (LocalIsDarkTheme.current) 0.10f else 0.14f))
	) {
		if (fraction > 0) {
			Box(
				Modifier
					.fillMaxWidth(fraction.coerceIn(0.02, 1.0).toFloat())
					.fillMaxHeight()
					.clip(CircleShape)
					.background(fill)
			)
		}
	}
}

private fun languageName(code: String): String = LanguageNames[code] ?: code.uppercase()

private val LanguageNames = mapOf(
	"en" to "English", "es" to "Spanish", "fr" to "French", "de" to "German", "it" to "Italian",
	"pt" to "Portuguese", "ja" to "Japanese", "ko" to "Korean", "zh" to "Chinese", "cn" to "Cantonese",
	"hi" to "Hindi", "ta" to "Tamil", "te" to "Telugu", "ml" to "Malayalam", "kn" to "Kannada",
	"bn" to "Bengali", "mr" to "Marathi", "pa" to "Punjabi", "ru" to "Russian", "tr" to "Turkish",
	"ar" to "Arabic", "fa" to "Persian", "he" to "Hebrew", "th" to "Thai", "id" to "Indonesian",
	"ms" to "Malay", "tl" to "Tagalog", "vi" to "Vietnamese", "sv" to "Swedish", "da" to "Danish",
	"no" to "Norwegian", "nb" to "Norwegian", "fi" to "Finnish", "is" to "Icelandic", "nl" to "Dutch",
	"pl" to "Polish", "cs" to "Czech", "hu" to "Hungarian", "ro" to "Romanian", "el" to "Greek",
	"uk" to "Ukrainian", "sr" to "Serbian", "hr" to "Croatian", "ur" to "Urdu", "xx" to "No language"
)
