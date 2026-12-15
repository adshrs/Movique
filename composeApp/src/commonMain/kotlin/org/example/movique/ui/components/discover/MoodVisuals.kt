package org.example.movique.ui.components.discover

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.Nightlight
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.SentimentVerySatisfied
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.example.movique.data.repository.Mood
import org.example.movique.theme.LocalIsDarkTheme

/** Each mood's icon and colour: a soft pastel in dark mode, a deeper shade in light mode (like the drawer). */
val Mood.icon: ImageVector
	get() = when (this) {
		Mood.FEEL_GOOD -> Icons.Rounded.SentimentVerySatisfied
		Mood.MIND_BENDING -> Icons.Rounded.Psychology
		Mood.EDGE_OF_SEAT -> Icons.Rounded.Bolt
		Mood.COSY -> Icons.Rounded.LocalCafe
		Mood.GOOD_CRY -> Icons.Rounded.WaterDrop
		Mood.LAUGH -> Icons.Rounded.EmojiEmotions
		Mood.EPIC -> Icons.Rounded.Public
		Mood.AFTER_DARK -> Icons.Rounded.Nightlight
		Mood.TRUE_STORIES -> Icons.Rounded.HistoryEdu
		Mood.HEISTS -> Icons.Rounded.Diamond
		Mood.COMING_OF_AGE -> Icons.Rounded.School
		Mood.ROAD_TRIP -> Icons.Rounded.DirectionsCar
		Mood.ANIME -> Icons.Rounded.AutoAwesome
	}

val Mood.tint: Color
	@Composable get() {
		val (dark, light) = when (this) {
			Mood.FEEL_GOOD -> Color(0xFFE8C060) to Color(0xFFC77A0E)
			Mood.MIND_BENDING -> Color(0xFFB59AE6) to Color(0xFF6A47B8)
			Mood.EDGE_OF_SEAT -> Color(0xFFF0A060) to Color(0xFFC25E14)
			Mood.COSY -> Color(0xFFD9B08C) to Color(0xFF8A5A33)
			Mood.GOOD_CRY -> Color(0xFF7FA8E8) to Color(0xFF2F62B0)
			Mood.LAUGH -> Color(0xFFF2D46B) to Color(0xFFB08800)
			Mood.EPIC -> Color(0xFF6FA5A0) to Color(0xFF2E6F6A)
			Mood.AFTER_DARK -> Color(0xFFE88080) to Color(0xFFC0392B)
			Mood.TRUE_STORIES -> Color(0xFF8CC99A) to Color(0xFF2E7D4A)
			Mood.HEISTS -> Color(0xFF7FD3E0) to Color(0xFF1C7F8F)
			Mood.COMING_OF_AGE -> Color(0xFFF0A0C8) to Color(0xFFB03A78)
			Mood.ROAD_TRIP -> Color(0xFFE8A878) to Color(0xFFB0602A)
			Mood.ANIME -> Color(0xFFF09AB0) to Color(0xFFC0406A)
		}
		return if (LocalIsDarkTheme.current) dark else light
	}

private val MoodShape = RoundedCornerShape(16.dp)

/**
 * A mood card for the Search landing page: the mood's icon in a tinted disc, its name and a short
 * line, over a faint wash of its colour.
 */
@Composable
fun MoodCard(mood: Mood, onClick: () -> Unit, modifier: Modifier = Modifier) {
	val tint = mood.tint
	Row(
		modifier = modifier
			.width(196.dp)
			.height(64.dp)
			.clip(MoodShape)
			.background(MaterialTheme.colorScheme.surfaceContainer)
			.background(Brush.horizontalGradient(listOf(tint.copy(alpha = 0.16f), Color.Transparent)))
			.border(BorderStroke(0.5.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)), MoodShape)
			.clickable(onClick = onClick)
			.padding(horizontal = 12.dp),
		verticalAlignment = Alignment.CenterVertically
	) {
		Box(
			Modifier.size(36.dp).background(tint.copy(alpha = 0.18f), CircleShape),
			contentAlignment = Alignment.Center
		) {
			Icon(mood.icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
		}
		Spacer(Modifier.width(10.dp))
		Column {
			Text(mood.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
			Spacer(Modifier.height(1.dp))
			Text(mood.blurb, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
		}
	}
}
