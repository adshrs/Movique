@file:OptIn(ExperimentalMaterial3Api::class)

package org.example.movique.ui.components.library

import org.example.movique.ui.components.scroll.verticalScrollWithScrollbar
import org.example.movique.data.repository.AnimeMode
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.example.movique.data.repository.DiscoverKind
import org.example.movique.data.repository.StreamingService
import org.example.movique.recommendation.Genres
import org.example.movique.ui.components.chip.CountFilterChip
import org.example.movique.ui.components.discover.ChipRow
import org.example.movique.ui.components.discover.FilterSection
import org.example.movique.ui.components.discover.ServicesFilterRow
import org.example.movique.ui.components.discover.FilterToggleRow
import org.example.movique.ui.components.discover.tint
import org.example.movique.data.repository.languageName
import androidx.compose.material.icons.rounded.VisibilityOff
import org.example.movique.ui.components.discover.ServiceLogoStack
import org.example.movique.ui.components.discover.sheetScrollMax
import org.example.movique.ui.components.sheet.MoviqueBottomSheet
import org.example.movique.viewmodel.LibraryFacets
import org.example.movique.viewmodel.LibraryFilter
import org.example.movique.viewmodel.LibrarySort

/**
 * Sort and filter the library (all three tabs at once), with the same filters as Search where they
 * can work on the phone. Chips show only what the library actually has, with how many titles each.
 */
@Composable
fun LibraryFilterSheet(
	initial: LibraryFilter,
	facets: LibraryFacets,
	/** The tab the counts are for ("Favorites"). */
	countsFor: String,
	services: List<StreamingService>,
	onManageServices: () -> Unit,
	onApply: (LibraryFilter) -> Unit,
	onDismiss: () -> Unit
) {
	var draft by remember { mutableStateOf(initial) }
	MoviqueBottomSheet(onDismissRequest = onDismiss) {
		Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
			Column(Modifier.weight(1f)) {
				Text("Sort & filter", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
				Text("Counts for $countsFor · applies to all tabs", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
			}
			TextButton(onClick = { draft = LibraryFilter() }, enabled = !draft.isDefault) { Text("Reset") }
		}
		Column(
			Modifier
				.weight(1f, fill = false)
				.heightIn(max = sheetScrollMax(reserved = 150.dp))
				.verticalScrollWithScrollbar()
				.padding(horizontal = 20.dp)
		) {
			// Same order as Search's filter sheet. Chips show only what the library has, with counts.
			FilterSection("Show") {
				ChipRow {
					DiscoverKind.entries.forEach { kind ->
						CountFilterChip(kind.label, null, null, draft.kind == kind) { draft = draft.copy(kind = kind) }
					}
				}
			}
			FilterSection("Sort by") {
				ChipRow {
					LibrarySort.entries.forEach { sort ->
						CountFilterChip(sort.label, null, null, draft.sort == sort) { draft = draft.copy(sort = sort) }
					}
				}
			}
			if (facets.moods.isNotEmpty() || draft.mood != null) {
				FilterSection("Mood", hint = draft.mood?.blurb) {
					ChipRow {
						facets.moods.forEach { (mood, count) ->
							CountFilterChip(mood.label, count, mood.tint, draft.mood == mood) {
								draft = draft.copy(mood = if (draft.mood == mood) null else mood)
							}
						}
					}
				}
			}
			// Only worth asking when the library has some.
			if (facets.anime > 0 || draft.anime != AnimeMode.ANY) {
				FilterSection("Anime", hint = when (draft.anime) {
					AnimeMode.ANY -> null
					AnimeMode.ONLY -> "Japanese animation only"
					AnimeMode.HIDE -> "Other animation stays in"
				}) {
					ChipRow {
						AnimeMode.entries.forEach { mode ->
							CountFilterChip(mode.label, facets.anime.takeIf { mode == AnimeMode.ONLY }, null, draft.anime == mode) { draft = draft.copy(anime = mode) }
						}
					}
				}
			}
			if (facets.genres.isNotEmpty()) {
				FilterSection("Genres", hint = if (draft.genres.size > 1) "Titles with all of these" else null) {
					ChipRow {
						facets.genres.forEach { (id, count) ->
							val selected = id in draft.genres
							CountFilterChip(Genres.names[id] ?: "", count, null, selected) {
								draft = draft.copy(genres = if (selected) draft.genres - id else draft.genres + id)
							}
						}
					}
				}
			}
			if (facets.decades.size > 1) {
				FilterSection("Released") {
					ChipRow {
						facets.decades.forEach { (decade, count) ->
							CountFilterChip("${decade}s", count, null, draft.decade == decade) {
								draft = draft.copy(decade = if (draft.decade == decade) null else decade)
							}
						}
					}
				}
			}
			FilterSection("Rating") {
				ChipRow {
					CountFilterChip("Any", null, null, draft.minRating == null) { draft = draft.copy(minRating = null) }
					facets.ratings.forEach { (floor, count) ->
						CountFilterChip("★ $floor+", count, null, draft.minRating == floor) { draft = draft.copy(minRating = floor) }
					}
				}
			}
			FilterSection("Length", hint = draft.runtime?.hint) {
				ChipRow {
					CountFilterChip("Any", null, null, draft.runtime == null) { draft = draft.copy(runtime = null) }
					facets.runtimes.forEach { (band, count) ->
						CountFilterChip(band.label, count, null, draft.runtime == band) { draft = draft.copy(runtime = band) }
					}
				}
			}
			if (facets.languages.size > 1) {
				FilterSection("Original language") {
					ChipRow {
						CountFilterChip("Any", null, null, draft.language == null) { draft = draft.copy(language = null) }
						facets.languages.forEach { (code, count) ->
							CountFilterChip(languageName(code), count, null, draft.language == code) {
								draft = draft.copy(language = if (draft.language == code) null else code)
							}
						}
					}
				}
			}
			Spacer(Modifier.height(8.dp))
			ServicesFilterRow(
				title = "Streaming on my services",
				services = services,
				checked = draft.onMyServices && services.isNotEmpty(),
				onCheckedChange = { draft = draft.copy(onMyServices = it) },
				onManage = onManageServices
			)
			FilterToggleRow(
				icon = Icons.Rounded.VisibilityOff,
				title = "Hide what I've watched",
				subtitle = "On Favorites and Watchlist",
				checked = draft.hideWatched,
				enabled = true,
				onCheckedChange = { draft = draft.copy(hideWatched = it) }
			)
			Spacer(Modifier.height(12.dp))
		}
		Button(
			onClick = { onApply(draft) },
			modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp).height(48.dp)
		) {
			Text("Apply", style = MaterialTheme.typography.titleSmall)
		}
	}
}
