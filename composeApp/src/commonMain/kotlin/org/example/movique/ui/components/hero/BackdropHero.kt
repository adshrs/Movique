package org.example.movique.ui.components.hero

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import org.example.movique.theme.titleRegular
import org.example.movique.ui.components.cardshimmer.shimmer
import org.example.movique.ui.components.mediadetailssection.backdropOverlayBrush

/** How far the image beside the title hangs below the backdrop. */
private val HangBelow = 72.dp

/**
 * The top of a page about a collection of titles (a franchise, a person): a backdrop full width
 * behind the status bar, drifting slower than the page ([parallax]) and fading into it, with an
 * [image] (poster, portrait) overlapping its bottom edge and the [title] and [meta] beside it.
 * [onTitleCenter] reports the title's middle (window co-ordinates) for the slide-in top bar.
 */
@Composable
fun BackdropHero(
	backdropUrl: String?,
	/** Nothing to show yet: the backdrop shimmers. */
	waiting: Boolean,
	title: String,
	parallax: () -> Float,
	onTitleCenter: (Float) -> Unit,
	image: @Composable () -> Unit,
	meta: @Composable ColumnScope.() -> Unit = {}
) {
	val background = MaterialTheme.colorScheme.background
	Box(Modifier.fillMaxWidth()) {
		Box(
			Modifier
				.fillMaxWidth()
				.aspectRatio(16f / 11f)
				.clipToBounds()
		) {
			ShimmerImage(
				model = backdropUrl,
				waiting = waiting,
				contentDescription = null,
				modifier = Modifier.fillMaxSize().graphicsLayer { translationY = parallax() },
				reveal = rememberBackdropReveal(backdropUrl) // comes in like a title's backdrop
			)
			val fade = remember(background) { backdropOverlayBrush(background) }
			Box(Modifier.fillMaxSize().background(fade))
		}
		Row(
			Modifier
				.align(Alignment.BottomStart)
				.fillMaxWidth()
				.padding(horizontal = 16.dp)
				// Sits on the backdrop's lower edge: the image's top half over the backdrop.
				.offset(y = HangBelow),
			verticalAlignment = Alignment.Bottom
		) {
			image()
			Spacer(Modifier.width(16.dp))
			Column(Modifier.weight(1f).padding(bottom = 6.dp)) {
				// Same title style as a title's details page.
				Text(
					title,
					style = MaterialTheme.typography.titleRegular,
					color = MaterialTheme.colorScheme.onSurface,
					maxLines = 3,
					overflow = TextOverflow.Ellipsis,
					modifier = Modifier.onGloballyPositioned { onTitleCenter(it.boundsInWindow().center.y) }
				)
				meta()
			}
		}
	}
	// Room for the part of the image row that hangs below the backdrop.
	Spacer(Modifier.height(HangBelow))
}

/**
 * An image that shimmers until it has loaded: while [waiting] (nothing to load yet) and while
 * [model] downloads. If it fails (or there's no image) the plain background shows instead.
 * With a [reveal] it comes in with the backdrop entrance once loaded.
 */
@Composable
fun ShimmerImage(model: String?, waiting: Boolean, contentDescription: String?, modifier: Modifier, reveal: BackdropReveal? = null) {
	var loading by remember(model) { mutableStateOf(model != null) }
	Box(modifier.then(if (waiting || loading) Modifier.shimmer() else Modifier)) {
		if (model != null) AsyncImage(
			model = model,
			contentDescription = contentDescription,
			contentScale = ContentScale.Crop,
			onSuccess = {
				loading = false
				reveal?.play()
			},
			onError = { loading = false },
			modifier = Modifier.fillMaxSize().then(if (reveal != null) Modifier.backdropReveal(reveal) else Modifier)
		)
	}
}
