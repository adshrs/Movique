package org.example.movique.ui.components.hero

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import kotlinx.coroutines.launch

/**
 * A title's poster, full screen and sharp (the original size), over a dark scrim. Pinch or
 * double-tap to zoom; a tap outside the poster (or ✕) closes it.
 */
@Composable
fun PosterViewer(posterPath: String, title: String?, onDismiss: () -> Unit) {
	Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
		val appear = remember { Animatable(0f) }
		LaunchedEffect(Unit) { appear.animateTo(1f) }
		var scale by remember { mutableStateOf(1f) }
		var offset by remember { mutableStateOf(Offset.Zero) }
		val scope = rememberCoroutineScope()
		val transform = rememberTransformableState { zoom, pan, _ ->
			scale = (scale * zoom).coerceIn(1f, 4f)
			offset = if (scale == 1f) Offset.Zero else offset + pan
		}
		Box(
			Modifier
				.fillMaxSize()
				.background(Color.Black.copy(alpha = 0.92f * appear.value))
				.pointerInput(Unit) { detectTapGestures(onTap = { onDismiss() }) },
			contentAlignment = Alignment.Center
		) {
			AsyncImage(
				model = "https://image.tmdb.org/t/p/original$posterPath",
				contentDescription = title?.let { "$it poster" } ?: "Poster",
				contentScale = ContentScale.Fit,
				modifier = Modifier
					.padding(24.dp)
					.clip(RoundedCornerShape(16.dp))
					.graphicsLayer {
						val grow = 0.92f + 0.08f * appear.value
						scaleX = scale * grow
						scaleY = scale * grow
						translationX = offset.x
						translationY = offset.y
						alpha = appear.value
					}
					.transformable(transform)
					.pointerInput(Unit) {
						detectTapGestures(onDoubleTap = {
							scope.launch {
								scale = if (scale > 1f) 1f else 2.5f
								offset = Offset.Zero
							}
						})
					}
			)
			IconButton(onClick = onDismiss, modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(8.dp)) {
				Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
			}
		}
	}
}
