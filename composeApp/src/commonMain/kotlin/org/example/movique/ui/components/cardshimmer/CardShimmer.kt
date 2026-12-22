package org.example.movique.ui.components.cardshimmer

import org.example.movique.theme.mediaCardTitle
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.example.movique.theme.lightCardShadow

private val CardShape = RoundedCornerShape(12.dp)

/**
 * A Home-style row of placeholder media cards while a section loads: the same size and spacing
 * as the real row, so nothing jumps when the cards arrive. Not scrollable (there's nothing to
 * scroll to yet); screen readers hear "Loading".
 */
@Composable
fun ShimmerLoadingRow() {
	LazyRow(
		modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) { contentDescription = "Loading" },
		contentPadding = PaddingValues(horizontal = 16.dp),
		horizontalArrangement = Arrangement.spacedBy(8.dp),
		userScrollEnabled = false
	) {
		items(6) { ShimmerMediaCard() }
	}
}

/**
 * A placeholder in the exact shape of a fixed-width media card: poster, a two-line title, then
 * the rating and year row, with the card's corner, border and shadow.
 */
@Composable
fun ShimmerMediaCard(modifier: Modifier = Modifier) {
	Column(
		modifier
			.width(120.dp)
			.lightCardShadow(CardShape)
			.clip(CardShape)
			.background(MaterialTheme.colorScheme.surfaceContainer)
			.border(BorderStroke(0.5.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)), CardShape)
	) {
		Box(Modifier.fillMaxWidth().aspectRatio(2f / 3f).shimmer())
		Column(
			Modifier.fillMaxWidth().padding(8.dp),
			verticalArrangement = Arrangement.spacedBy(10.dp)
		) {
			Column {
				ShimmerLine(MaterialTheme.typography.mediaCardTitle, fraction = 0.92f)
				ShimmerLine(MaterialTheme.typography.mediaCardTitle, fraction = 0.6f)
			}
			Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
				Box(Modifier.size(16.dp).padding(1.dp).shimmer(CircleShape))
				Spacer(Modifier.width(4.dp))
				ShimmerLine(MaterialTheme.typography.labelMedium, Modifier.width(26.dp))
				Spacer(Modifier.weight(1f))
				ShimmerLine(MaterialTheme.typography.labelMedium, Modifier.width(30.dp))
			}
		}
	}
}
