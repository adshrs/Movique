package org.example.movique.ui.components.debug

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.example.movique.data.local.MediaSummary
import org.example.movique.data.local.TitleInterest
import org.example.movique.data.local.TitleInterestDao
import org.example.movique.recommendation.FeedItem
import org.example.movique.recommendation.WhyThis
import org.example.movique.theme.Accent
import org.example.movique.ui.components.sheet.MoviqueBottomSheet
import org.koin.compose.koinInject
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Debug builds only: why the engine put [media] in a personal row. The reason, the score part
 * by part, the lists that suggested it, and what the user did with it so far. [item] is null
 * when the row no longer has the card's build (it was rebuilt meanwhile).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WhyThisSheet(media: MediaSummary, rowTitle: String, item: FeedItem?, onDismiss: () -> Unit) {
	val interestDao = koinInject<TitleInterestDao>()
	var interest by remember { mutableStateOf<TitleInterest?>(null) }
	LaunchedEffect(media.id, media.mediaType) { interest = interestDao.get(media.id, media.mediaType) }

	// The sheet's container is transparent (it draws its own gradient), so set the text colour here.
	MoviqueBottomSheet(onDismissRequest = onDismiss) {
		CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
		Column(
			modifier = Modifier
				.fillMaxWidth()
				.heightIn(max = 560.dp)
				.verticalScroll(rememberScrollState())
				.padding(horizontal = 24.dp)
				.padding(bottom = 24.dp),
			verticalArrangement = Arrangement.spacedBy(14.dp)
		) {
			Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
				Text("WHY THIS? · DEBUG", style = MaterialTheme.typography.labelSmall, color = Accent.teal)
				Text(media.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
				Text(rowTitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
			}
			val why = item?.why
			if (item == null || why == null) {
				Text(
					"No notes for this card: its row came from an older build. Pull to refresh and try again.",
					style = MaterialTheme.typography.bodyMedium
				)
			} else {
				item.reason?.let { Text("“$it”", style = MaterialTheme.typography.bodyLarge) }
				ScoreParts(why)
				HorizontalDivider()
				Sources(why)
			}
			HorizontalDivider()
			Activity(interest)
		}
		}
	}
}

@Composable
private fun ScoreParts(why: WhyThis) {
	Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
		Row(verticalAlignment = Alignment.Bottom) {
			Text("Score", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
			if (why.exploration) {
				Text("exploration pick  ", style = MaterialTheme.typography.labelSmall, color = Accent.gold)
			}
			Text(why.score.fmt(), style = MaterialTheme.typography.titleSmall, fontFamily = FontFamily.Monospace)
		}
		// Bars on one scale, so parts compare at a glance; gold adds, teal takes away.
		val scale = maxOf(0.3, why.parts.maxOf { abs(it.value) })
		why.parts.filter { abs(it.value) >= 0.0005 }.forEach { part ->
			Row(verticalAlignment = Alignment.CenterVertically) {
				Text(part.label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(96.dp))
				Box(Modifier.weight(1f).height(8.dp)) {
					Box(
						Modifier
							.fillMaxWidth((abs(part.value) / scale).toFloat().coerceIn(0.02f, 1f))
							.fillMaxHeight()
							.background(if (part.value >= 0) Accent.gold else Accent.teal, RoundedCornerShape(4.dp))
					)
				}
				Text(
					(if (part.value >= 0) "+" else "") + part.value.fmt(),
					style = MaterialTheme.typography.bodySmall,
					fontFamily = FontFamily.Monospace,
					modifier = Modifier.width(64.dp).padding(start = 8.dp)
				)
			}
		}
	}
}

@Composable
private fun Sources(why: WhyThis) {
	Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
		Text(
			"Suggested by ${why.sourceCount} list${if (why.sourceCount == 1) "" else "s"}",
			style = MaterialTheme.typography.titleSmall
		)
		why.sources.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
		val more = why.sourceCount - why.sources.size
		if (more > 0) Text("…and $more more", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
	}
}

@Composable
private fun Activity(interest: TitleInterest?) {
	Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
		Text("Your activity", style = MaterialTheme.typography.titleSmall)
		val text = if (interest == null) "Not seen or opened yet."
		else "Seen ${interest.impressions}× · opened ${interest.opens}× · ${(interest.dwellMs / 1000.0).roundToInt()}s on its page"
		Text(text, style = MaterialTheme.typography.bodySmall)
	}
	Spacer(Modifier.height(4.dp))
}

private fun Double.fmt(): String {
	val thousandths = (abs(this) * 1000).roundToInt()
	val sign = if (this < 0 && thousandths > 0) "-" else ""
	return "$sign${thousandths / 1000}.${(thousandths % 1000).toString().padStart(3, '0')}"
}
