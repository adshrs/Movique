package org.example.movique.ui.components.sheet

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterNotNull
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.abs

private val HoleWidth = 7.dp
private val HoleHeight = 4.5.dp
private val HoleGap = 5.dp
private val StripWidth = 72.dp
private const val VISIBLE_HOLES = 5

/**
 * Bottom-sheet drag handle drawn as a strip of film sprocket holes. The holes fade out at the
 * ends, and while the sheet is dragged they roll sideways like film advancing through a gate.
 * Pass it as ModalBottomSheet's `dragHandle`; the sheet adds the expand/dismiss accessibility actions.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilmStripDragHandle(sheetState: SheetState, modifier: Modifier = Modifier) {
	val color = MaterialTheme.colorScheme.onSurfaceVariant
	// Fades the strip in when the sheet opens.
	val reveal = remember { Animatable(0f) }
	LaunchedEffect(Unit) { reveal.animateTo(1f, tween(durationMillis = 420, delayMillis = 80)) }

	// Where the sheet rests. The roll is measured from here, so a resting sheet always shows the
	// strip centred; once the sheet stops moving, the strip glides back into that alignment.
	val rest = remember { Animatable(Float.NaN) }
	LaunchedEffect(sheetState) {
		snapshotFlow { runCatching { sheetState.requireOffset() }.getOrNull() }
			.filterNotNull()
			.collectLatest { offset ->
				delay(180) // only once the sheet has stopped moving
				if (rest.value.isNaN()) rest.snapTo(offset)
				else rest.animateTo(offset, tween(durationMillis = 320))
			}
	}

	Box(
		modifier = modifier
			.fillMaxWidth()
			.padding(top = 16.dp, bottom = 12.dp)
			.semantics { contentDescription = "Drag handle" },
		contentAlignment = Alignment.Center
	) {
		Canvas(modifier = Modifier.size(width = StripWidth, height = HoleHeight)) {
			val holeW = HoleWidth.toPx()
			val pitch = holeW + HoleGap.toPx()
			val radius = CornerRadius(1.5.dp.toPx())
			// Read in the draw phase only: dragging redraws the strip without recomposing the sheet.
			val sheetOffset = runCatching { sheetState.requireOffset() }.getOrNull()
			val travel = if (sheetOffset == null || rest.value.isNaN()) 0f else sheetOffset - rest.value
			val phase = ((travel * 0.35f) % pitch + pitch) % pitch
			val center = size.width / 2f
			val reach = pitch * (VISIBLE_HOLES / 2f + 0.5f)

			// One extra hole each side so holes slide in and out of the faded ends.
			// At phase 0 the middle hole sits exactly on the centre line.
			for (i in -1..VISIBLE_HOLES) {
				val x = center - holeW / 2f + (i - VISIBLE_HOLES / 2) * pitch + phase
				val mid = x + holeW / 2f
				val edgeFade = (1f - abs(mid - center) / reach).coerceIn(0f, 1f)
				if (edgeFade <= 0f) continue
				drawRoundRect(
					color = color,
					topLeft = Offset(x, 0f),
					size = Size(holeW, size.height),
					cornerRadius = radius,
					alpha = 0.55f * edgeFade * reveal.value
				)
			}
		}
	}
}
