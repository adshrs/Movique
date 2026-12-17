@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package org.example.movique.ui.components.discover

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import org.example.movique.ui.components.text.SeeMoreRow
import org.example.movique.ui.components.scroll.verticalScrollWithScrollbar
import org.example.movique.data.repository.AnimeMode
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import org.example.movique.ui.components.button.PillButton
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import org.example.movique.data.local.MediaType
import org.example.movique.data.repository.DiscoverFilters
import org.example.movique.data.repository.DiscoverKind
import org.example.movique.data.repository.DiscoverLanguages
import org.example.movique.data.repository.DiscoverSort
import org.example.movique.data.repository.Mood
import org.example.movique.data.repository.RuntimeBand
import org.example.movique.data.repository.StreamingService
import org.example.movique.recommendation.Genres
import org.example.movique.ui.components.chip.CountFilterChip
import org.example.movique.ui.components.sheet.MoviqueBottomSheet
import kotlin.time.Clock

/** Genres offered in the filters, in the order people look for them. Canonical (movie) ids. */
private val FilterGenres = listOf(28, 12, 16, 35, 80, 99, 18, 10751, 14, 36, 27, 10402, 9648, 10749, 878, 53, 10752, 37)

private const val FirstYear = 1920

/**
 * Every Discover filter in one sheet. Changes stay in a draft until "Show N titles", which counts
 * the matches live as the draft changes ([previewCount], fed by [onDraftChange]).
 */
@Composable
fun DiscoverFilterSheet(
	initial: DiscoverFilters,
	previewCount: Int?,
	onDraftChange: (DiscoverFilters) -> Unit,
	services: List<StreamingService>,
	followingCount: Int,
	onManageServices: () -> Unit,
	onApply: (DiscoverFilters) -> Unit,
	onDismiss: () -> Unit,
	/** Random Pick reuses the sheet; it has no "hide watched" (it never shows watched titles) and no sort. */
	forRandomPick: Boolean = false
) {
	var draft by remember { mutableStateOf(initial) }
	LaunchedEffect(draft) { onDraftChange(draft) }

	MoviqueBottomSheet(onDismissRequest = onDismiss) {
		Row(
			Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
			verticalAlignment = Alignment.CenterVertically
		) {
			Text("Filters", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
			TextButton(onClick = { draft = DiscoverFilters() }, enabled = !draft.isDefault) { Text("Reset") }
		}
		Column(
			Modifier
				.weight(1f, fill = false)
				.heightIn(max = sheetScrollMax(reserved = 150.dp))
				.verticalScrollWithScrollbar()
				.padding(horizontal = 20.dp)
		) {
			FilterSection("Show") {
				ChipRow {
					DiscoverKind.entries.forEach { kind ->
						CountFilterChip(kind.label, null, null, draft.kind == kind) { draft = draft.copy(kind = kind) }
					}
				}
			}
			if (!forRandomPick) {
				FilterSection("Sort by", hint = draft.sort.hint) {
					ChipRow {
						DiscoverSort.entries.forEach { sort ->
							CountFilterChip(sort.label, null, null, draft.sort == sort) { draft = draft.copy(sort = sort) }
						}
					}
				}
			}
			FilterSection("Mood", hint = draft.mood?.blurb) {
				ChipRow {
					Mood.entries.forEach { mood ->
						CountFilterChip(mood.label, null, mood.tint, draft.mood == mood) {
							draft = draft.copy(mood = if (draft.mood == mood) null else mood)
						}
					}
				}
			}
			FilterSection("Anime", hint = when (draft.anime) {
				AnimeMode.ANY -> null
				AnimeMode.ONLY -> "Japanese animation only"
				AnimeMode.HIDE -> "Other animation stays in"
			}) {
				ChipRow {
					AnimeMode.entries.forEach { mode ->
						CountFilterChip(mode.label, null, null, draft.anime == mode) { draft = draft.copy(anime = mode) }
					}
				}
			}
			FilterSection("Genres", hint = if (draft.genres.size > 1) "Titles with all of these" else null) {
				ChipRow {
					FilterGenres.forEach { id ->
						val selected = id in draft.genres
						// TV has no Horror, Thriller, Romance... genre: those can't match when only TV is shown.
						val possible = draft.kind != DiscoverKind.TV || Genres.forDiscover(id, MediaType.TV) != null
						Box(Modifier.alpha(if (possible || selected) 1f else 0.4f)) {
							CountFilterChip(Genres.names[id] ?: "", null, null, selected) {
								draft = draft.copy(genres = if (selected) draft.genres - id else draft.genres + id)
							}
						}
					}
				}
			}
			YearsSection(draft) { from, to -> draft = draft.copy(fromYear = from, toYear = to) }
			FilterSection("Rating") {
				ChipRow {
					listOf(null, 6, 7, 8).forEach { floor ->
						CountFilterChip(floor?.let { "★ $it+" } ?: "Any", null, null, draft.minRating == floor) { draft = draft.copy(minRating = floor) }
					}
				}
			}
			FilterSection("Length", hint = draft.runtime?.hint) {
				ChipRow {
					CountFilterChip("Any", null, null, draft.runtime == null) { draft = draft.copy(runtime = null) }
					RuntimeBand.entries.forEach { band ->
						CountFilterChip(band.label, null, null, draft.runtime == band) { draft = draft.copy(runtime = band) }
					}
				}
			}
			LanguageSection(draft.language) { draft = draft.copy(language = it) }
			draft.company?.let { company ->
				FilterSection("Studio") {
					ChipRow {
						RemovableChip(company.name) { draft = draft.copy(company = null) }
					}
				}
			}
			Spacer(Modifier.height(8.dp))
			ServicesFilterRow(
				title = "Only on my services",
				services = services,
				checked = draft.onMyServices,
				onCheckedChange = { draft = draft.copy(onMyServices = it) },
				onManage = onManageServices
			)
			FilterToggleRow(
				icon = Icons.Rounded.Group,
				title = "From people you follow",
				subtitle = if (followingCount == 0) "Follow actors and directors to use this" else "Films with any of your $followingCount people",
				checked = draft.byFollowed,
				enabled = followingCount > 0,
				onCheckedChange = { draft = draft.copy(byFollowed = it) }
			)
			if (!forRandomPick) {
				FilterToggleRow(
					icon = Icons.Rounded.VisibilityOff,
					title = "Hide what I've watched",
					subtitle = null,
					checked = draft.hideWatched,
					enabled = true,
					onCheckedChange = { draft = draft.copy(hideWatched = it) }
				)
			}
			Spacer(Modifier.height(12.dp))
		}
		val noMatches = previewCount == 0 && !draft.isDefault
		Button(
			onClick = { onApply(draft) },
			enabled = !noMatches,
			modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp).height(48.dp),
			colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
		) {
			AnimatedContent(
				targetState = when {
					forRandomPick -> if (noMatches) "Nothing matches" else "Pick from these"
					draft.isDefault -> "Show everything"
					previewCount == null -> "Show titles"
					previewCount == 0 -> "Nothing matches"
					else -> "Show ${previewCount.grouped()} ${if (previewCount == 1) "title" else "titles"}"
				},
				transitionSpec = { fadeIn() togetherWith fadeOut() },
				label = "applyLabel"
			) { label ->
				Text(label, style = MaterialTheme.typography.titleSmall)
			}
		}
	}
}

/**
 * The most a sheet's scrolling middle may take, so a tall sheet stops short of the status bar
 * (keeping its handle in reach) with [reserved] left for its header and buttons.
 */
@Composable
fun sheetScrollMax(reserved: androidx.compose.ui.unit.Dp): androidx.compose.ui.unit.Dp {
	val density = androidx.compose.ui.platform.LocalDensity.current
	val window = with(density) { androidx.compose.ui.platform.LocalWindowInfo.current.containerSize.height.toDp() }
	val top = with(density) { WindowInsets.statusBars.getTop(this).toDp() }
	return (window - top - 48.dp - reserved).coerceAtLeast(160.dp)
}

/** 1248 → "1,248". */
fun Int.grouped(): String = toString().reversed().chunked(3).joinToString(",").reversed()

@Composable
internal fun FilterSection(title: String, hint: String? = null, content: @Composable ColumnScope.() -> Unit) {
	Column(Modifier.fillMaxWidth().padding(top = 14.dp)) {
		Row(verticalAlignment = Alignment.Bottom) {
			Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
			if (hint != null) {
				Spacer(Modifier.width(8.dp))
				Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
			}
		}
		Spacer(Modifier.height(10.dp))
		content()
	}
}

@Composable
internal fun ChipRow(content: @Composable () -> Unit) {
	FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }
}

/** A selected filter value with an ✕ to clear it. */
@Composable
fun RemovableChip(label: String, dot: Color? = null, onRemove: () -> Unit) {
	val colors = MaterialTheme.colorScheme
	Row(
		Modifier
			.clip(CircleShape)
			.background(colors.secondaryContainer)
			.clickable(onClick = onRemove)
			.padding(start = if (dot != null) 10.dp else 12.dp, end = 8.dp, top = 5.dp, bottom = 5.dp),
		verticalAlignment = Alignment.CenterVertically
	) {
		if (dot != null) {
			Box(Modifier.size(7.dp).background(dot, CircleShape))
			Spacer(Modifier.width(6.dp))
		}
		Text(label, style = MaterialTheme.typography.labelLarge, color = colors.onSecondaryContainer, maxLines = 1)
		Spacer(Modifier.width(4.dp))
		Icon(Icons.Rounded.Close, contentDescription = "Remove $label", tint = colors.onSecondaryContainer, modifier = Modifier.size(16.dp))
	}
}

/** Decades as one tap, or any span on the slider. */
@Composable
private fun YearsSection(draft: DiscoverFilters, onChange: (Int?, Int?) -> Unit) {
	val lastYear = remember { Clock.System.now().toString().take(4).toInt() }
	val from = draft.fromYear ?: FirstYear
	val to = draft.toYear ?: lastYear
	FilterSection("Released", hint = draft.years() ?: "Any year") {
		ChipRow {
			listOf(2020, 2010, 2000, 1990, 1980).forEach { decade ->
				val selected = draft.fromYear == decade && draft.toYear == decade + 9
				CountFilterChip("${decade}s", null, null, selected) {
					if (selected) onChange(null, null) else onChange(decade, decade + 9)
				}
			}
			val classics = draft.fromYear == null && draft.toYear == 1979
			CountFilterChip("Classics", null, null, classics) { if (classics) onChange(null, null) else onChange(null, 1979) }
		}
		RangeSlider(
			value = from.toFloat()..to.toFloat(),
			onValueChange = { range ->
				val a = range.start.toInt()
				val b = range.endInclusive.toInt()
				onChange(a.takeIf { it > FirstYear }, b.takeIf { it < lastYear })
			},
			valueRange = FirstYear.toFloat()..lastYear.toFloat(),
			colors = SliderDefaults.colors(inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest),
			modifier = Modifier.padding(top = 4.dp)
		)
	}
}

@Composable
private fun LanguageSection(selected: String?, onSelect: (String?) -> Unit) {
	var showAll by rememberSaveable { mutableStateOf(false) }
	val shown = if (showAll) DiscoverLanguages else DiscoverLanguages.take(8)
	FilterSection("Original language") {
		ChipRow {
			CountFilterChip("Any", null, null, selected == null) { onSelect(null) }
			shown.forEach { (code, name) ->
				CountFilterChip(name, null, null, selected == code) { onSelect(if (selected == code) null else code) }
			}
			// A picked language past the first eight stays visible when the list is folded.
			if (!showAll && selected != null && shown.none { it.first == selected }) {
				DiscoverLanguages.firstOrNull { it.first == selected }?.let { (code, name) ->
					CountFilterChip(name, null, null, true) { onSelect(null) }
				}
			}
		}
		SeeMoreRow(
			expanded = showAll,
			onToggle = { showAll = !showAll },
			modifier = Modifier.padding(top = 12.dp),
			moreLabel = "Show all ${DiscoverLanguages.size}",
			lessLabel = "Show fewer"
		)
	}
}

/**
 * The "only on my services" filter. Before any services are chosen a "Choose" pill stands where
 * the switch will be (rather than a switch that can't be used); after, the switch turns the filter
 * on and an "Edit" pill beside their logos changes them.
 */
@Composable
fun ServicesFilterRow(
	title: String,
	services: List<StreamingService>,
	checked: Boolean,
	onCheckedChange: (Boolean) -> Unit,
	onManage: () -> Unit
) {
	val dim = MaterialTheme.colorScheme.onSurfaceVariant
	val chosen = services.isNotEmpty()
	Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
		Row(
			Modifier
				.fillMaxWidth()
				.clip(MaterialTheme.shapes.medium)
				.clickable { if (chosen) onCheckedChange(!checked) else onManage() }
				.padding(vertical = 4.dp),
			verticalAlignment = Alignment.CenterVertically
		) {
			Icon(Icons.Rounded.LiveTv, contentDescription = null, tint = dim, modifier = Modifier.size(22.dp))
			Spacer(Modifier.width(12.dp))
			Column(Modifier.weight(1f)) {
				Text(title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
				if (!chosen) Text("Pick the services you pay for first", style = MaterialTheme.typography.bodySmall, color = dim)
			}
			if (chosen) {
				Switch(
					checked = checked,
					onCheckedChange = onCheckedChange,
					colors = SwitchDefaults.colors(uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest)
				)
			} else {
				PillButton("Choose", onClick = onManage, icon = Icons.Rounded.Add)
			}
		}
		if (chosen) {
			Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 34.dp, top = 2.dp)) {
				ServiceLogoStack(services, size = 22)
				Text(
					serviceNames(services),
					style = MaterialTheme.typography.bodySmall,
					color = dim,
					maxLines = 1,
					overflow = TextOverflow.Ellipsis,
					modifier = Modifier.weight(1f).padding(start = 8.dp, end = 8.dp)
				)
				PillButton("Edit", onClick = onManage, icon = Icons.Rounded.Edit)
			}
		}
	}
}

/** "Netflix", "Netflix and Stan", "Netflix, Stan +2". */
private fun serviceNames(services: List<StreamingService>): String = when (services.size) {
	1 -> services[0].name
	2 -> "${services[0].name} and ${services[1].name}"
	else -> "${services[0].name}, ${services[1].name} +${services.size - 2}"
}

/** Overlapping logos of [services] (up to five, then "+N"). */
@Composable
fun ServiceLogoStack(services: List<StreamingService>, size: Int) {
	// Negative spacing (not offsets) so the stack's width is what you see.
	Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy((-6).dp)) {
		services.take(5).forEach { service ->
			AsyncImage(
				model = "https://image.tmdb.org/t/p/w92${service.logoPath}",
				contentDescription = service.name,
				contentScale = ContentScale.Crop,
				modifier = Modifier
					.size(size.dp)
					.clip(CircleShape)
					.border(BorderStroke(1.5.dp, MaterialTheme.colorScheme.surfaceContainerHigh), CircleShape)
			)
		}
		if (services.size > 5) {
			Text("+${services.size - 5}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 10.dp))
		}
	}
}

@Composable
fun FilterToggleRow(
	icon: ImageVector,
	title: String,
	subtitle: String?,
	checked: Boolean,
	enabled: Boolean,
	onCheckedChange: (Boolean) -> Unit,
	below: (@Composable () -> Unit)? = null
) {
	Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
		Row(
			Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).clickable(enabled = enabled) { onCheckedChange(!checked) }.padding(vertical = 4.dp),
			verticalAlignment = Alignment.CenterVertically
		) {
			Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (enabled) 1f else 0.5f), modifier = Modifier.size(22.dp))
			Spacer(Modifier.width(12.dp))
			Column(Modifier.weight(1f)) {
				Text(title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else 0.5f))
				if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
			}
			Switch(
				checked = checked,
				onCheckedChange = onCheckedChange,
				enabled = enabled,
				colors = SwitchDefaults.colors(uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest)
			)
		}
		below?.invoke()
	}
}
