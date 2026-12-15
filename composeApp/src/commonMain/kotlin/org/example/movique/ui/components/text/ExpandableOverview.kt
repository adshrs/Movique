package org.example.movique.ui.components.text

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.example.movique.ui.components.divider.DottedDivider

/**
 * The app's overview text: three lines at first, then, when it's cut off, a "See more" pill
 * between dotted lines that expands it (tapping the text works too). Used on a title's details
 * page and a franchise's page.
 *
 * [textPadding] insets the text only; the dotted row runs the full width.
 */
@Composable
fun ExpandableOverview(
	text: String,
	modifier: Modifier = Modifier,
	textPadding: Dp = 16.dp,
	collapsedLines: Int = 3
) {
	// Saved: on coming back the "See more" row must be there from the first frame, or the page is
	// briefly shorter and its scroll position gets cut back.
	var wasOverflowing by rememberSaveable { mutableStateOf(false) }
	var expanded by rememberSaveable { mutableStateOf(false) }
	val toggle = { expanded = !expanded }

	Column(modifier) {
		Text(
			text = text,
			style = MaterialTheme.typography.bodyMedium,
			color = MaterialTheme.colorScheme.onSurface.copy(0.9f),
			maxLines = if (expanded) Int.MAX_VALUE else collapsedLines,
			overflow = TextOverflow.Ellipsis,
			modifier = Modifier
				.padding(horizontal = textPadding)
				.clickable(indication = null, interactionSource = remember { MutableInteractionSource() }, onClick = toggle)
				.animateContentSize(),
			onTextLayout = { if (it.hasVisualOverflow) wasOverflowing = true }
		)

		if (wasOverflowing) SeeMoreRow(expanded, onToggle = toggle, modifier = Modifier.padding(top = 12.dp))

	}
}

/**
 * The details page's "See more" pill between two dotted lines; the arrow turns over when
 * [expanded]. Tapping the dotted lines toggles too.
 */
@Composable
fun SeeMoreRow(
	expanded: Boolean,
	onToggle: () -> Unit,
	modifier: Modifier = Modifier,
	moreLabel: String = "See more",
	lessLabel: String = "See less"
) {
	Row(
		modifier = modifier.fillMaxWidth(),
		verticalAlignment = Alignment.CenterVertically
	) {
		val rotation by animateFloatAsState(
			targetValue = if (expanded) 180f else 0f,
			animationSpec = tween(durationMillis = 300, easing = LinearOutSlowInEasing),
			label = "arrowRotation"
		)
		DottedDivider(
			modifier = Modifier
				.weight(1f)
				.clickable(indication = null, interactionSource = remember { MutableInteractionSource() }, onClick = onToggle),
			thickness = 1.dp,
			dashLength = 4f, // smaller value → more dot-like
			gapLength = 20f
		)
		OutlinedButton(
			modifier = Modifier.height(24.dp),
			onClick = onToggle,
			contentPadding = PaddingValues(top = 0.dp, bottom = 0.dp, start = 12.dp, end = 6.dp),
			colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
			border = BorderStroke(0.5.dp, DividerDefaults.color)
		) {
			Text(
				text = if (!expanded) moreLabel else lessLabel,
				style = MaterialTheme.typography.labelMedium
			)
			Icon(
				imageVector = Icons.Rounded.KeyboardArrowDown,
				contentDescription = if (expanded) lessLabel else moreLabel,
				modifier = Modifier.size(20.dp).graphicsLayer { rotationZ = rotation }
			)
		}
		DottedDivider(
			modifier = Modifier
				.weight(1f)
				.clickable(indication = null, interactionSource = remember { MutableInteractionSource() }, onClick = onToggle),
			thickness = 1.dp,
			dashLength = 4f,
			gapLength = 20f
		)
	}
}
