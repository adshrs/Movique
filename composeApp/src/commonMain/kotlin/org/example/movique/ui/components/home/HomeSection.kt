package org.example.movique.ui.components.home

import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.basicMarquee
import androidx.compose.ui.unit.dp
import org.example.movique.data.local.MediaSummary
import org.example.movique.data.repository.FeedPage
import org.example.movique.data.repository.MediaFeed
import org.example.movique.ui.components.card.MediaCard
import org.example.movique.ui.components.cardshimmer.ShimmerLoadingRow
import org.example.movique.ui.components.errorstate.SectionErrorRow
import org.example.movique.ui.components.hero.heroPosterKey
import org.example.movique.util.NetworkError
import org.example.movique.util.Result

/** Cards in one Home row; "View more" has the rest. */
private const val MaxRowItems = 20

/** How long a card has to stay on screen to count as seen. */
private const val SeenAfterMs = 1_000L

private fun LazyListState.fullyVisibleIndices(): List<Int> {
	val info = layoutInfo
	return info.visibleItemsInfo
		.filter { it.offset >= info.viewportStartOffset && it.offset + it.size <= info.viewportEndOffset }
		.map { it.index }
}

/** Hero-animation key prefix for a Home row, so the same title in two rows animates from the right card. */
fun homeHeroPrefix(feed: MediaFeed) = "home_${feed.id}"

/**
 * One Home row: accent bar + title + "View more", then a horizontal row of poster cards
 * (shimmer while loading, inline error with Retry on failure).
 */
@Composable
fun HomeSection(
	feed: MediaFeed,
	state: Result<FeedPage, NetworkError>?,
	activeCardId: Int?,
	onCardClick: (Int?) -> Unit,
	onRetry: () -> Unit,
	onViewMore: () -> Unit,
	onOpen: (MediaSummary) -> Unit,
	modifier: Modifier = Modifier,
	/** Cards that stayed fully on screen for a moment; null = this row isn't tracked. */
	onSeen: ((List<MediaSummary>) -> Unit)? = null,
	/** Long-press on a card; null = none. */
	onLongPress: ((MediaSummary) -> Unit)? = null
) = MediaRowSection(
	// Personal rows name themselves ("Because You Liked - Dune").
	title = (state as? Result.Success)?.data?.title ?: feed.sectionTitle,
	isMixed = feed.isMixed,
	heroPrefix = homeHeroPrefix(feed),
	cardIdBase = feed.ordinal * 1000,
	state = state,
	activeCardId = activeCardId,
	onCardClick = onCardClick,
	onRetry = onRetry,
	onViewMore = onViewMore,
	onOpen = onOpen,
	modifier = modifier,
	onSeen = onSeen,
	onLongPress = onLongPress
)

/**
 * A titled row of poster cards with "View more": Home's rows, and the browse rows on Search.
 * [cardIdBase] keeps card ids unique across rows (one quick-actions overlay open at a time);
 * [heroPrefix] keys the poster's flight to the details page.
 */
@Composable
fun MediaRowSection(
	title: String,
	isMixed: Boolean,
	heroPrefix: String,
	cardIdBase: Int,
	state: Result<FeedPage, NetworkError>?,
	activeCardId: Int?,
	onCardClick: (Int?) -> Unit,
	onRetry: () -> Unit,
	onViewMore: () -> Unit,
	onOpen: (MediaSummary) -> Unit,
	modifier: Modifier = Modifier,
	onSeen: ((List<MediaSummary>) -> Unit)? = null,
	onLongPress: ((MediaSummary) -> Unit)? = null
) {
	Column(
		modifier = modifier.fillMaxWidth().padding(bottom = 28.dp),
		verticalArrangement = Arrangement.spacedBy(16.dp)
	) {
		Row(
			modifier = Modifier.padding(horizontal = 16.dp),
			verticalAlignment = Alignment.CenterVertically,
		) {
			Box(
				modifier = Modifier
					.size(5.dp, 18.dp)
					.background(MaterialTheme.colorScheme.primary, shape = MaterialTheme.shapes.large)
			)
			Spacer(modifier = Modifier.width(8.dp))
			Text(
				// Scrolls sideways when too long, like the details page title; still otherwise.
				modifier = Modifier.weight(1f).basicMarquee(iterations = Int.MAX_VALUE, velocity = 50.dp),
				text = title,
				maxLines = 1,
				style = MaterialTheme.typography.titleMedium,
				fontWeight = FontWeight.Bold,
				color = MaterialTheme.colorScheme.onSurface
			)
			TextButton(
				modifier = Modifier.height(30.dp),
				onClick = onViewMore,
				contentPadding = PaddingValues(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
			) {
				Row(
					verticalAlignment = Alignment.CenterVertically,
					horizontalArrangement = Arrangement.spacedBy(2.dp)
				) {
					Text(text = "View more", style = MaterialTheme.typography.labelSmall)
					Icon(
						imageVector = Icons.Rounded.ChevronRight,
						contentDescription = "View More",
						modifier = Modifier.size(16.dp),
						tint = MaterialTheme.colorScheme.onSurface
					)
				}
			}
		}
		when (state) {
			is Result.Error -> SectionErrorRow(error = state.error, onRetry = onRetry)
			is Result.Success -> {
				val items = state.data.items.take(MaxRowItems)
				// Saved, so coming back from a details page finds the row where it was and the poster
				// can fly back into its card. A new list (refresh) starts from its first card: without
				// that the row would follow whichever card was first before, sliding by itself.
				val rowState = rememberSaveable(items, saver = LazyListState.Saver) { LazyListState() }
				if (onSeen != null) {
					LaunchedEffect(rowState) {
						// Read from layout info outside composition: no recomposition while scrolling.
						snapshotFlow { rowState.fullyVisibleIndices() }
							.distinctUntilChanged()
							.collectLatest { visible ->
								delay(SeenAfterMs) // flicked past isn't seen
								onSeen(visible.mapNotNull { items.getOrNull(it) })
							}
					}
				}
				LazyRow(
					state = rowState,
					contentPadding = PaddingValues(horizontal = 16.dp),
					horizontalArrangement = Arrangement.spacedBy(8.dp)
				) {
					itemsIndexed(items, key = { _, item -> "${item.mediaType}_${item.id}" }) { index, item ->
						// Unique across rows, so only one card's overlay is open on Home at a time.
						val cardId = cardIdBase + index
						val heroKey = heroPosterKey(heroPrefix, item.mediaType, item.id)
						MediaCard(
							cardId = cardId,
							fixedWidth = true,
							mediaTypeEnabled = isMixed,
							mediaType = item.mediaType,
							posterPath = item.posterPath,
							title = item.title,
							voteAverage = item.voteAverage,
							releaseDate = item.releaseDate,
							isActive = activeCardId == cardId,
							heroKey = heroKey,
							quickActionMedia = item,
							onCardClick = onCardClick,
							onDetailActionClick = { onOpen(item) },
							onLongPress = onLongPress?.let { { it(item) } }
						)
					}
				}
			}
			else -> ShimmerLoadingRow()
		}
	}
}
