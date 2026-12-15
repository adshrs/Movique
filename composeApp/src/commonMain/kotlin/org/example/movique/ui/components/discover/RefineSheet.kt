@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package org.example.movique.ui.components.discover

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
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
import org.example.movique.data.repository.AnimeMode
import org.example.movique.data.repository.DiscoverKind
import org.example.movique.data.repository.languageName
import org.example.movique.recommendation.Genres
import org.example.movique.ui.components.chip.CountFilterChip
import org.example.movique.ui.components.scroll.verticalScrollWithScrollbar
import org.example.movique.ui.components.sheet.MoviqueBottomSheet
import org.example.movique.viewmodel.ListRefine
import org.example.movique.viewmodel.ListSort
import org.example.movique.viewmodel.RefineOptions

/**
 * Filters for a "View more" list TMDB can't filter (Trending, Recommended, Similar...). Same
 * sections and order as Search's sheet, offering only what the list's titles have; the list then
 * narrows as it loads.
 */
@Composable
fun RefineSheet(
	initial: ListRefine,
	options: RefineOptions,
	/** Whether the list mixes movies and TV (else there's nothing to pick under "Show"). */
	mixed: Boolean,
	onApply: (ListRefine) -> Unit,
	onDismiss: () -> Unit
) {
	var draft by remember { mutableStateOf(initial) }
	MoviqueBottomSheet(onDismissRequest = onDismiss) {
		Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
			Column(Modifier.weight(1f)) {
				Text("Sort & filter", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
				Text("The list keeps loading until enough titles match", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
			}
			TextButton(onClick = { draft = ListRefine() }, enabled = !draft.isDefault) { Text("Reset") }
		}
		Column(
			Modifier
				.weight(1f, fill = false)
				.heightIn(max = sheetScrollMax(reserved = 150.dp))
				.verticalScrollWithScrollbar()
				.padding(horizontal = 20.dp)
		) {
			if (mixed) {
				FilterSection("Show") {
					ChipRow {
						DiscoverKind.entries.forEach { kind ->
							CountFilterChip(kind.label, null, null, draft.kind == kind) { draft = draft.copy(kind = kind) }
						}
					}
				}
			}
			FilterSection("Sort by", hint = if (draft.sort != ListSort.DEFAULT) "Of what's loaded so far" else null) {
				ChipRow {
					ListSort.entries.forEach { sort ->
						CountFilterChip(sort.label, null, null, draft.sort == sort) { draft = draft.copy(sort = sort) }
					}
				}
			}
			if (options.hasAnime || draft.anime != AnimeMode.ANY) {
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
			}
			if (options.genres.isNotEmpty()) {
				FilterSection("Genres", hint = if (draft.genres.size > 1) "Titles with all of these" else null) {
					ChipRow {
						// Picked genres stay offered even if the loaded titles no longer have them.
						(options.genres + draft.genres.filter { it !in options.genres }).forEach { id ->
							val selected = id in draft.genres
							CountFilterChip(Genres.names[id] ?: "", null, null, selected) {
								draft = draft.copy(genres = if (selected) draft.genres - id else draft.genres + id)
							}
						}
					}
				}
			}
			if (options.decades.size > 1 || draft.decade != null) {
				FilterSection("Released") {
					ChipRow {
						CountFilterChip("Any", null, null, draft.decade == null) { draft = draft.copy(decade = null) }
						(options.decades + listOfNotNull(draft.decade).filter { it !in options.decades }).forEach { decade ->
							CountFilterChip("${decade}s", null, null, draft.decade == decade) { draft = draft.copy(decade = decade) }
						}
					}
				}
			}
			FilterSection("Rating") {
				ChipRow {
					listOf(null, 6, 7, 8).forEach { floor ->
						CountFilterChip(floor?.let { "★ $it+" } ?: "Any", null, null, draft.minRating == floor) { draft = draft.copy(minRating = floor) }
					}
				}
			}
			if (options.languages.size > 1 || draft.language != null) {
				FilterSection("Original language") {
					ChipRow {
						CountFilterChip("Any", null, null, draft.language == null) { draft = draft.copy(language = null) }
						(options.languages.take(10) + listOfNotNull(draft.language).filter { it !in options.languages.take(10) }).forEach { code ->
							CountFilterChip(languageName(code), null, null, draft.language == code) { draft = draft.copy(language = code) }
						}
					}
				}
			}
			FilterToggleRow(
				icon = Icons.Rounded.VisibilityOff,
				title = "Hide what I've watched",
				subtitle = null,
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
			Text(if (draft.isDefault) "Show everything" else "Apply", style = MaterialTheme.typography.titleSmall)
		}
	}
}
