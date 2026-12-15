@file:OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)

package org.example.movique.ui.components.discover

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import org.example.movique.ui.components.scroll.verticalScrollWithScrollbar
import org.example.movique.data.models.providers.WatchRegion
import org.example.movique.data.repository.StreamingService
import org.example.movique.data.repository.StreamingServices
import org.example.movique.ui.components.dropdown.CompactDropdownMenu
import org.example.movique.ui.components.dropdown.CompactMenuItem
import org.example.movique.ui.components.errorstate.LoadMoreError
import org.example.movique.ui.components.loader.MoviqueLoader
import org.example.movique.ui.components.sheet.MoviqueBottomSheet
import org.example.movique.ui.components.text.SeeMoreRow
import org.example.movique.util.Result
import org.koin.compose.koinInject

private val TileShape = RoundedCornerShape(14.dp)

/**
 * "My services": the user's country, then every service TMDB lists there as a logo to tap. Picks
 * are saved at once (no Save button); the chosen ones come first.
 */
@Composable
fun ServicesSheet(onDismiss: () -> Unit) {
	val services = koinInject<StreamingServices>()
	val region by services.region.collectAsState()
	val selected by services.selected.collectAsState()
	var catalogue by remember { mutableStateOf<Result<List<StreamingService>, *>?>(null) }
	var regions by remember { mutableStateOf<List<WatchRegion>>(emptyList()) }
	var showAll by remember { mutableStateOf(false) }
	var attempt by remember { mutableStateOf(0) }
	// Chosen services go first, as they were when the sheet opened: re-sorting on every tap would
	// move tiles out from under the finger.
	val chosenAtOpen = remember(region) { selected.map { it.id }.toSet() }

	LaunchedEffect(region, attempt) {
		catalogue = null
		catalogue = services.catalogue(region)
	}
	LaunchedEffect(Unit) { (services.regions() as? Result.Success)?.let { regions = it.data } }

	MoviqueBottomSheet(onDismissRequest = onDismiss) {
		Column(Modifier.padding(horizontal = 20.dp)) {
			Text("My streaming services", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
			Spacer(Modifier.height(4.dp))
			Text(
				"Pick the ones you pay for. Search can then show only what you can watch tonight.",
				style = MaterialTheme.typography.bodyMedium,
				color = MaterialTheme.colorScheme.onSurfaceVariant
			)
			Spacer(Modifier.height(12.dp))
			RegionPicker(region, regions, onPick = services::setRegion)
			// Room under the picker, so tiles scrolling up don't run into it.
			Spacer(Modifier.height(12.dp))
		}
		Column(
			Modifier
				.weight(1f, fill = false)
				.heightIn(min = 200.dp, max = sheetScrollMax(reserved = 230.dp))
				.verticalScrollWithScrollbar()
				.padding(horizontal = 16.dp, vertical = 4.dp)
		) {
			when (val state = catalogue) {
				null, Result.Loading -> Box(Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) { MoviqueLoader(size = 28.dp) }
				is Result.Error -> LoadMoreError(onRetry = { attempt++ })
				is Result.Success -> if (state.data.isEmpty()) {
					Column(Modifier.fillMaxWidth().padding(vertical = 32.dp, horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
						Text("No streaming data here yet", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
						Spacer(Modifier.height(6.dp))
						Text(
							"TMDB doesn't list services for this country. Pick the nearest one above.",
							style = MaterialTheme.typography.bodyMedium,
							color = MaterialTheme.colorScheme.onSurfaceVariant,
							textAlign = TextAlign.Center
						)
					}
				} else {
					val chosen = selected.map { it.id }.toSet()
					// Chosen services first, then the most used ones there.
					val all = state.data.sortedByDescending { it.id in chosenAtOpen }
					val shown = if (showAll) all else all.take(maxOf(20, chosen.size))
					FlowRow(
						horizontalArrangement = Arrangement.spacedBy(8.dp),
						verticalArrangement = Arrangement.spacedBy(12.dp),
						maxItemsInEachRow = 4,
						modifier = Modifier.fillMaxWidth()
					) {
						shown.forEach { service ->
							ServiceTile(service, service.id in chosen, Modifier.weight(1f)) { services.toggle(service) }
						}
						// Keep the last row's tiles the same width as the others.
						repeat((4 - shown.size % 4) % 4) { Spacer(Modifier.weight(1f)) }
					}
					if (all.size > shown.size || showAll) {
						SeeMoreRow(
							expanded = showAll,
							onToggle = { showAll = !showAll },
							moreLabel = "Show all ${all.size}",
							lessLabel = "Show fewer",
							modifier = Modifier.padding(top = 16.dp, bottom = 4.dp)
						)
					}
				}
			}
		}
		Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
			Text(
				when (selected.size) {
					0 -> "None chosen"
					1 -> "1 service"
					else -> "${selected.size} services"
				},
				style = MaterialTheme.typography.bodyMedium,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
				modifier = Modifier.weight(1f)
			)
			if (selected.isNotEmpty()) TextButton(onClick = services::clear) { Text("Clear") }
			Spacer(Modifier.width(8.dp))
			Button(onClick = onDismiss) { Text("Done") }
		}
	}
}

@Composable
private fun RegionPicker(region: String, regions: List<WatchRegion>, onPick: (String) -> Unit) {
	var open by remember { mutableStateOf(false) }
	val name = regions.firstOrNull { it.code == region }?.name ?: region
	Box {
		Row(
			Modifier
				.clip(CircleShape)
				.background(MaterialTheme.colorScheme.surfaceContainer)
				.border(BorderStroke(0.5.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)), CircleShape)
				.clickable(enabled = regions.isNotEmpty()) { open = true }
				.padding(start = 10.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
			verticalAlignment = Alignment.CenterVertically
		) {
			Icon(Icons.Rounded.Place, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
			Spacer(Modifier.width(6.dp))
			Text(name, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
			Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Change country", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
		}
		CompactDropdownMenu(expanded = open, onDismissRequest = { open = false }, modifier = Modifier.heightIn(max = 360.dp)) {
			// The phone's own country first, then the rest by name.
			val home = org.example.movique.deviceRegion()
			regions.sortedByDescending { it.code == home }.forEach { r ->
				CompactMenuItem(text = r.name, selected = r.code == region, onClick = {
					open = false
					onPick(r.code)
				})
			}
		}
	}
}

@Composable
private fun ServiceTile(service: StreamingService, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
	val scale by animateFloatAsState(if (selected) 1f else 0.94f, label = "tileScale")
	Column(modifier.clip(TileShape).clickable(onClick = onClick).padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
		Box(contentAlignment = Alignment.TopEnd) {
			AsyncImage(
				model = "https://image.tmdb.org/t/p/w154${service.logoPath}",
				contentDescription = service.name,
				contentScale = ContentScale.Crop,
				modifier = Modifier
					.size(56.dp)
					.scale(scale)
					.clip(TileShape)
					.border(
						if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
						else BorderStroke(0.5.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)),
						TileShape
					)
			)
			if (selected) {
				Box(
					Modifier.padding(2.dp).size(18.dp).background(MaterialTheme.colorScheme.primary, CircleShape),
					contentAlignment = Alignment.Center
				) {
					Icon(Icons.Rounded.Check, contentDescription = "Chosen", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(13.dp))
				}
			}
		}
		Spacer(Modifier.height(4.dp))
		Text(
			service.name,
			style = MaterialTheme.typography.labelSmall,
			color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
			maxLines = 1,
			overflow = TextOverflow.Ellipsis,
			textAlign = TextAlign.Center
		)
	}
}
