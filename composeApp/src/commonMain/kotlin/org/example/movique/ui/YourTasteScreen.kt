package org.example.movique.ui

import org.example.movique.ui.components.bottombar.noBarBottomSpace
import org.example.movique.ui.components.dropdown.CompactMenuItem
import org.example.movique.ui.components.dropdown.CompactDropdownMenu
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import coil3.compose.AsyncImage
import org.example.movique.MediaDetailsScreen
import org.example.movique.data.local.GenreDial
import org.example.movique.recommendation.TasteReport
import org.example.movique.theme.Accent
import org.example.movique.theme.TopBarHeight
import org.example.movique.theme.LocalIsDarkTheme
import org.example.movique.ui.components.topbar.BackTopBar
import org.example.movique.viewmodel.YourTasteViewModel
import org.koin.compose.viewmodel.koinViewModel
import kotlin.math.roundToInt

/** Genres shown before "Show all genres": the ones the user watches most. */
private const val TopGenresShown = 8

/**
 * What the recommendation engine has learned about the user (all worked out on the device), and
 * the genre dials that tune it: More / Normal / Less / Never per genre.
 */
@Composable
fun YourTasteScreen(navController: NavHostController) {
	val viewModel = koinViewModel<YourTasteViewModel>()
	val state by viewModel.state.collectAsStateWithLifecycle()
	val report = state.report

	Box(modifier = Modifier.fillMaxSize()) {
		Scaffold {
			if (report == null) {
				Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
				return@Scaffold
			}
			Column(
				modifier = Modifier
					.fillMaxSize()
					.verticalScroll(rememberScrollState())
					.padding(horizontal = 16.dp),
				verticalArrangement = Arrangement.spacedBy(24.dp)
			) {
				// One spacer: the column's spacing would add a gap after each.
				Spacer(Modifier.padding(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + TopBarHeight - 8.dp))

				Summary(report)

				GenreSection(report, state.dials, viewModel::setDial)

				val themes = report.themes.mapNotNull { (id, _) -> state.themeNames[id] }
				if (themes.isNotEmpty()) {
					Section("Top themes", "What the titles you love tend to be about.", Icons.Rounded.Tag, SectionColors.themes) { ThemeChips(themes) }
				}

				if (report.influences.isNotEmpty()) {
					Section("Top influences", "The titles that shape your recommendations most.", Icons.Rounded.Favorite, SectionColors.influences) {
						val strongest = report.influences.first().share
						report.influences.forEachIndexed { index, influence ->
							InfluenceRow(index + 1, influence, influence.share / strongest) {
								navController.navigate(MediaDetailsScreen(influence.id, influence.mediaType, influence.posterPath))
							}
						}
					}
				}

				if (report.decades.size >= 2) {
					Section("Eras", "When the titles you like were made.", Icons.Rounded.History, SectionColors.eras) { EraChart(report.decades) }
				}

				if (report.languages.isNotEmpty()) {
					Section("Languages", "Original languages of what you watch.", Icons.Rounded.Translate, SectionColors.languages) {
						Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(vertical = 4.dp)) {
							report.languages.forEach { (code, score) ->
								LabeledBar(languageName(code), score, SectionColors.languages)
							}
						}
					}
				}

				Spacer(Modifier.height(noBarBottomSpace()))
			}
		}

		BackTopBar(title = "Your Taste", onBack = { navController.popBackStack() })
	}
}

/**
 * The top card: what this screen is, how much was learned, and the movies/TV split. A soft gold
 * and teal wash with a few floating dots, in the same spirit as Random Pick's card back.
 */
@Composable
private fun Summary(report: TasteReport) {
	val gold = Accent.gold
	val teal = Accent.teal
	val base = MaterialTheme.colorScheme.surfaceContainer
	Box(
		modifier = Modifier
			.fillMaxWidth()
			.clip(RoundedCornerShape(20.dp))
			.background(base)
			.border(0.5.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f), RoundedCornerShape(20.dp))
			.drawBehind {
				drawRect(Brush.radialGradient(listOf(gold.copy(alpha = 0.22f), Color.Transparent), center = Offset(size.width, 0f), radius = size.width * 0.75f))
				drawRect(Brush.radialGradient(listOf(teal.copy(alpha = 0.22f), Color.Transparent), center = Offset(0f, size.height), radius = size.width * 0.7f))
				// Confetti
				drawCircle(gold.copy(alpha = 0.55f), radius = 4.dp.toPx(), center = Offset(size.width - 28.dp.toPx(), 26.dp.toPx()))
				drawCircle(teal.copy(alpha = 0.5f), radius = 3.dp.toPx(), center = Offset(size.width - 54.dp.toPx(), 44.dp.toPx()))
				drawCircle(gold.copy(alpha = 0.35f), radius = 6.dp.toPx(), style = Stroke(1.5.dp.toPx()), center = Offset(size.width - 70.dp.toPx(), 18.dp.toPx()))
			}
			.padding(18.dp)
	) {
		Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
			Row(verticalAlignment = Alignment.CenterVertically) {
				Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = gold, modifier = Modifier.size(20.dp))
				Spacer(Modifier.width(8.dp))
				Text("Your taste profile", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
			}
			Text(
				"Movique learns what you like from what you save, rate and open, and uses it to pick your " +
					"recommendations. Here's what it has picked up, and you can steer it by genre.",
				style = MaterialTheme.typography.bodyMedium,
				color = MaterialTheme.colorScheme.onSurfaceVariant
			)
			if (report.learnedFrom == 0) {
				Text(
					"Nothing learned yet: favourite, rate or save a few titles and your taste shows up here.",
					style = MaterialTheme.typography.bodyMedium,
					color = MaterialTheme.colorScheme.onSurface
				)
				return@Column
			}
			Row(verticalAlignment = Alignment.Bottom) {
				Text(
					"${report.learnedFrom}",
					style = MaterialTheme.typography.titleLarge.copy(fontSize = 34.sp, lineHeight = 38.sp),
					fontWeight = FontWeight.Bold,
					color = gold
				)
				Spacer(Modifier.width(8.dp))
				Text(
					if (report.learnedFrom == 1) "title learned from, all on this phone" else "titles learned from, all on this phone",
					style = MaterialTheme.typography.bodyMedium,
					color = MaterialTheme.colorScheme.onSurface,
					modifier = Modifier.padding(bottom = 7.dp)
				)
			}
			report.movieShare?.let { MovieTvSplit(it) }
		}
	}
}

@Composable
private fun MovieTvSplit(movieShare: Double) {
	val movies = (movieShare * 100).roundToInt()
	val movieColor = Accent.gold
	val tvColor = Accent.teal
	Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
		Row(
			Modifier.fillMaxWidth().height(10.dp).clip(CircleShape),
			horizontalArrangement = Arrangement.spacedBy(2.dp)
		) {
			if (movies > 0) Box(Modifier.weight(movies.toFloat()).fillMaxHeight().background(movieColor))
			if (movies < 100) Box(Modifier.weight((100 - movies).toFloat()).fillMaxHeight().background(tvColor))
		}
		Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
			LegendDot(movieColor, "Movies $movies%")
			LegendDot(tvColor, "TV ${100 - movies}%")
		}
	}
}

@Composable
private fun LegendDot(color: Color, label: String) {
	Row(verticalAlignment = Alignment.CenterVertically) {
		Box(Modifier.size(8.dp).background(color, CircleShape))
		Spacer(Modifier.width(6.dp))
		Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
	}
}

/**
 * Every genre with how much the user watches it and its dial. The top ones show first; the rest
 * (and any the user already tuned) behind "Show all genres".
 */
@Composable
private fun GenreSection(report: TasteReport, dials: Map<Int, GenreDial>, onDial: (Int, GenreDial) -> Unit) {
	var showAll by rememberSaveable { mutableStateOf(false) }
	val all = remember(report) {
		TasteReport.tunableGenres.sortedWith(
			compareByDescending<Pair<Int, String>> { report.genres[it.first] ?: 0.0 }.thenBy { it.second }
		)
	}
	val top = all.take(TopGenresShown).map { it.first }.toSet()
	val shown = if (showAll) all else all.filter { it.first in top || it.first in dials }

	Section("Genres", "Tune how often each genre shows up in your recommendations.", Icons.Rounded.Tune, SectionColors.genres) {
		Column(Modifier.animateContentSize()) {
			shown.forEach { (id, name) ->
				GenreRow(name, report.genres[id] ?: 0.0, dials[id] ?: GenreDial.NORMAL) { onDial(id, it) }
			}
			if (shown.size < all.size || showAll) {
				TextButton(onClick = { showAll = !showAll }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
					Text(if (showAll) "Show fewer genres" else "Show all ${all.size} genres")
				}
			}
		}
	}
}

@Composable
private fun GenreRow(name: String, score: Double, dial: GenreDial, onDial: (GenreDial) -> Unit) {
	Row(
		modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
		verticalAlignment = Alignment.CenterVertically
	) {
		Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
			Text(name, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
			Bar(score.coerceAtLeast(0.0))
		}
		Spacer(Modifier.width(16.dp))
		DialChip(dial, onDial)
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

/** The current dial; tapping opens the four choices. */
@Composable
private fun DialChip(dial: GenreDial, onDial: (GenreDial) -> Unit) {
	var open by remember { mutableStateOf(false) }
	val colors = MaterialTheme.colorScheme
	val (container, content) = when (dial) {
		GenreDial.MORE -> colors.primary to colors.onPrimary
		GenreDial.NORMAL -> colors.surfaceContainerHighest to colors.onSurfaceVariant
		GenreDial.LESS -> colors.tertiaryContainer to colors.onTertiaryContainer
		GenreDial.NEVER -> colors.errorContainer to colors.onErrorContainer
	}
	Box {
		Row(
			modifier = Modifier
				.width(112.dp)
				.clip(CircleShape)
				.background(container)
				.clickable { open = true }
				.padding(start = 10.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
			verticalAlignment = Alignment.CenterVertically
		) {
			Icon(dial.icon, contentDescription = null, tint = content, modifier = Modifier.size(16.dp))
			Spacer(Modifier.width(6.dp))
			Text(dial.label, style = MaterialTheme.typography.labelLarge, color = content, modifier = Modifier.weight(1f))
			Icon(Icons.Rounded.ExpandMore, contentDescription = "Change", tint = content, modifier = Modifier.size(18.dp))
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ThemeChips(themes: List<String>) {
	FlowRow(
		modifier = Modifier.padding(vertical = 4.dp),
		horizontalArrangement = Arrangement.spacedBy(8.dp),
		verticalArrangement = Arrangement.spacedBy(8.dp)
	) {
		val tints = listOf(Accent.teal, Accent.gold)
		themes.forEachIndexed { i, theme ->
			val tint = tints[i % tints.size]
			Row(
				modifier = Modifier
					.background(tint.copy(alpha = 0.16f), CircleShape)
					.padding(start = 10.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
				verticalAlignment = Alignment.CenterVertically
			) {
				Box(Modifier.size(6.dp).background(tint, CircleShape))
				Spacer(Modifier.width(6.dp))
				Text(
					text = theme.replaceFirstChar { it.uppercase() },
					style = MaterialTheme.typography.labelLarge,
					color = MaterialTheme.colorScheme.onSurface
				)
			}
		}
	}
}

@Composable
private fun InfluenceRow(rank: Int, influence: TasteReport.Influence, strength: Double, onClick: () -> Unit) {
	Row(
		modifier = Modifier
			.fillMaxWidth()
			.clip(RoundedCornerShape(12.dp))
			.clickable(onClick = onClick)
			.padding(vertical = 6.dp),
		verticalAlignment = Alignment.CenterVertically
	) {
		Box {
			AsyncImage(
				model = influence.posterPath?.let { "https://image.tmdb.org/t/p/w185$it" },
				contentDescription = null,
				contentScale = ContentScale.Crop,
				modifier = Modifier
					.padding(start = 6.dp, top = 6.dp)
					.width(44.dp)
					.height(66.dp)
					.clip(RoundedCornerShape(8.dp))
					.background(MaterialTheme.colorScheme.surfaceContainerHighest)
			)
			// Rank badge: the top three in gold.
			val top = rank <= 3
			Box(
				Modifier
					.size(20.dp)
					.background(if (top) Accent.gold else MaterialTheme.colorScheme.surfaceContainerHighest, CircleShape),
				contentAlignment = Alignment.Center
			) {
				Text(
					"$rank",
					style = MaterialTheme.typography.labelSmall,
					fontWeight = FontWeight.Bold,
					color = if (top) RankInk else MaterialTheme.colorScheme.onSurface
				)
			}
		}
		Spacer(Modifier.width(12.dp))
		Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
			Text(
				influence.title,
				style = MaterialTheme.typography.bodyLarge,
				color = MaterialTheme.colorScheme.onSurface,
				maxLines = 1,
				overflow = TextOverflow.Ellipsis
			)
			if (influence.why.isNotEmpty()) {
				Text(influence.why, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
			}
		}
		Spacer(Modifier.width(12.dp))
		// How much it counts, next to the strongest influence.
		Box(Modifier.width(56.dp)) { Bar(strength, Accent.gold) }
	}
}

/** One column per decade, as tall as how much the user likes it. */
@Composable
private fun EraChart(decades: List<Pair<Int, Double>>) {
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

@Composable
private fun LabeledBar(label: String, score: Double, color: Color) {
	Row(verticalAlignment = Alignment.CenterVertically) {
		Text(
			label,
			style = MaterialTheme.typography.bodyMedium,
			color = MaterialTheme.colorScheme.onSurface,
			modifier = Modifier.width(96.dp),
			maxLines = 1,
			overflow = TextOverflow.Ellipsis
		)
		Box(Modifier.weight(1f)) { Bar(score, color) }
	}
}

/** A thin rounded bar filled to [fraction] (0..1); teal fading into [color] when given one. */
@Composable
private fun Bar(fraction: Double, color: Color? = null) {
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

/**
 * A section card in its own colour: the header sits inside the card, with a slightly tilted
 * gradient tile for the icon.
 */
@Composable
private fun Section(title: String, subtitle: String, icon: ImageVector, accent: Color, content: @Composable () -> Unit) {
	val dark = LocalIsDarkTheme.current
	Column(
		modifier = Modifier
			.fillMaxWidth()
			.clip(RoundedCornerShape(20.dp))
			.background(MaterialTheme.colorScheme.surfaceContainer)
			.border(0.5.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f), RoundedCornerShape(20.dp))
			.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 10.dp)
	) {
		Row(verticalAlignment = Alignment.CenterVertically) {
			Box(
				Modifier
					.size(38.dp)
					.graphicsLayer { rotationZ = -8f }
					.clip(RoundedCornerShape(12.dp))
					.background(Brush.linearGradient(listOf(accent, accent.copy(alpha = 0.7f)))),
				contentAlignment = Alignment.Center
			) {
				Icon(
					icon,
					contentDescription = null,
					tint = if (dark) RankInk else Color.White,
					modifier = Modifier.size(20.dp).graphicsLayer { rotationZ = 8f }
				)
			}
			Spacer(Modifier.width(14.dp))
			Column {
				Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
				Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
			}
		}
		Spacer(Modifier.height(10.dp))
		content()
	}
}

/** One colour per section, softer in dark mode, deeper in light mode. */
private object SectionColors {
	val genres: Color @Composable get() = if (LocalIsDarkTheme.current) Color(0xFFE8907F) else Color(0xFFC4553F)     // coral
	val themes: Color @Composable get() = if (LocalIsDarkTheme.current) Color(0xFFAE97E8) else Color(0xFF6B4FB8)     // violet
	val influences: Color @Composable get() = Accent.gold                                                              // gold
	val eras: Color @Composable get() = Accent.teal                                                                    // teal
	val languages: Color @Composable get() = if (LocalIsDarkTheme.current) Color(0xFF7DB3E3) else Color(0xFF2D6CA8)  // sky
}

/** Numbers on the gold rank badges: the app's navy, readable on both themes' gold. */
private val RankInk = Color(0xFF1C252C)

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
