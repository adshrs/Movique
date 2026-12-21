package org.example.movique.ui.components.profile

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import com.russhwolf.settings.ObservableSettings
import org.example.movique.data.repository.ProfilePhoto
import org.example.movique.theme.Accent
import org.example.movique.ui.AvatarInk
import org.example.movique.ui.initials
import org.example.movique.viewmodel.ProfileNameKey
import org.koin.compose.koinInject

/** The user's name as set on the Profile, kept up to date as it changes. */
@Composable
fun rememberProfileName(): String? {
	val settings = koinInject<ObservableSettings>()
	var name by remember { mutableStateOf(settings.getStringOrNull(ProfileNameKey)) }
	DisposableEffect(settings) {
		val listener = settings.addStringOrNullListener(ProfileNameKey) { name = it }
		onDispose { listener.deactivate() }
	}
	return name
}

/** The user's profile photo, or null when they haven't chosen one. */
@Composable
fun rememberProfilePhoto(): ImageBitmap? {
	val photo = koinInject<ProfilePhoto>()
	return photo.image.collectAsState().value
}

/**
 * The Profile's avatar, small: their photo, or initials on the app's gold-to-teal (a person when there's no name).
 * Used by the drawer and the bottom bar's Profile tab.
 */
@Composable
fun UserAvatar(name: String?, size: Dp, fontSize: TextUnit, modifier: Modifier = Modifier) {
	val photo = rememberProfilePhoto()
	val initials = remember(name) { initials(name) }
	Box(
		modifier
			.size(size)
			.clip(CircleShape)
			.background(Brush.linearGradient(listOf(Accent.gold, Accent.teal))),
		contentAlignment = Alignment.Center
	) {
		if (photo != null) Image(photo, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(size))
		else if (initials.isEmpty()) Icon(Icons.Rounded.Person, contentDescription = null, tint = AvatarInk, modifier = Modifier.size(size * 0.6f))
		else Text(initials, fontSize = fontSize, fontWeight = FontWeight.Bold, color = AvatarInk, maxLines = 1)
	}
}
