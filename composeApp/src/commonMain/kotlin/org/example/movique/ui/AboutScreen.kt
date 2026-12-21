package org.example.movique.ui

import org.example.movique.util.tools.goBack

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import movique.composeapp.generated.resources.Res
import movique.composeapp.generated.resources.tmdb_logo
import org.example.movique.networking.APP_VERSION
import org.example.movique.theme.Accent
import org.example.movique.theme.logoBrush
import org.example.movique.theme.topBarTitle
import org.example.movique.ui.components.bottombar.noBarBottomSpace
import org.example.movique.ui.components.drawer.yourTasteTint
import org.example.movique.ui.components.settingsoption.SettingsLabel
import org.example.movique.ui.components.settingsoption.SettingsRow
import org.example.movique.ui.components.topbar.BackTopBar
import org.jetbrains.compose.resources.painterResource
import org.koin.compose.koinInject
import org.koin.core.qualifier.named

private const val RepoUrl = "https://github.com/adshrs/Movique"
private const val TmdbUrl = "https://www.themoviedb.org"

/**
 * About Movique: the wordmark and version, what sets it apart, where to get in touch, and the
 * TMDB credit. Same rows and labels as Settings.
 */
@Composable
fun AboutScreen(navController: NavHostController) {
	val version = koinInject<String>(named(APP_VERSION))
	val uriHandler = LocalUriHandler.current

	Box(modifier = Modifier.fillMaxSize()) {
		Scaffold {
			Column(
				modifier = Modifier
					.fillMaxSize()
					.verticalScroll(rememberScrollState())
			) {
				Spacer(Modifier.padding(WindowInsets.statusBars.asPaddingValues()))
				Spacer(Modifier.height(TopAppBarDefaults.TopAppBarExpandedHeight))

				// The wordmark, the version, and one line on what it's for.
				Column(
					Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 8.dp),
					horizontalAlignment = Alignment.CenterHorizontally
				) {
					Text(
						text = "Movique",
						style = MaterialTheme.typography.topBarTitle.copy(brush = MaterialTheme.logoBrush),
						fontSize = 40.sp,
						lineHeight = 48.sp
					)
					if (version.isNotBlank()) {
						Spacer(Modifier.height(6.dp))
						Text(
							"Version $version",
							style = MaterialTheme.typography.labelMedium,
							color = MaterialTheme.colorScheme.onSurfaceVariant,
							modifier = Modifier
								.background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f), RoundedCornerShape(50))
								.padding(horizontal = 10.dp, vertical = 3.dp)
						)
					}
					Spacer(Modifier.height(14.dp))
					Text(
						"Keep track of the movies and shows you love, and find what to watch next.",
						style = MaterialTheme.typography.bodyLarge,
						color = MaterialTheme.colorScheme.onSurface,
						textAlign = TextAlign.Center
					)
				}

				SettingsLabel("What makes it different")
				Feature(
					Icons.Rounded.AutoAwesome, yourTasteTint(),
					"Recommendations made on your phone",
					"It learns from what you save, rate and open, and shows why it picked each title. You can turn genres up or down."
				)
				Feature(
					Icons.Rounded.Lock, Accent.teal,
					"Private by design",
					"Your library and your taste stay on this device. Movique only asks TMDB for public movie and TV data."
				)
				Feature(
					Icons.Rounded.Devices, Accent.gold,
					"Android and iOS",
					"One Kotlin Multiplatform app, with its whole interface built in Compose."
				)

				SettingsLabel("Get in touch")
				SettingsRow(Icons.Rounded.BugReport, MaterialTheme.colorScheme.onSurfaceVariant, "Report a problem or an idea", onClick = { uriHandler.openUri("$RepoUrl/issues") }) { OpensInBrowser() }
				SettingsRow(Icons.Rounded.Code, MaterialTheme.colorScheme.onSurfaceVariant, "Source code on GitHub", divider = false, onClick = { uriHandler.openUri(RepoUrl) }) { OpensInBrowser() }

				SettingsLabel("Data source")
				Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
					Image(
						painter = painterResource(Res.drawable.tmdb_logo),
						contentDescription = "TMDB",
						modifier = Modifier.height(14.dp)
					)
					Spacer(Modifier.height(10.dp))
					Text(
						"Movie and TV information and images come from TMDB. This product uses the TMDB API but is not endorsed or certified by TMDB.",
						style = MaterialTheme.typography.bodySmall,
						color = MaterialTheme.colorScheme.onSurfaceVariant
					)
				}
				SettingsRow(Icons.Rounded.Movie, MaterialTheme.colorScheme.onSurfaceVariant, "themoviedb.org", divider = false, onClick = { uriHandler.openUri(TmdbUrl) }) { OpensInBrowser() }

				Spacer(Modifier.height(noBarBottomSpace()))
			}
		}

		BackTopBar(title = "About", onBack = { navController.goBack() })
	}
}

/** One thing that sets Movique apart: its icon in its colour, a bold line, and a sentence. */
@Composable
private fun Feature(icon: ImageVector, tint: Color, title: String, body: String) {
	Row(
		Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp).semantics(mergeDescendants = true) {},
		verticalAlignment = Alignment.Top
	) {
		Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.padding(top = 1.dp).size(22.dp))
		Spacer(Modifier.width(16.dp))
		Column(Modifier.weight(1f)) {
			Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
			Spacer(Modifier.height(2.dp))
			Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
		}
	}
}

@Composable
private fun OpensInBrowser() {
	Icon(
		Icons.AutoMirrored.Rounded.OpenInNew,
		contentDescription = "Opens in browser",
		modifier = Modifier.size(18.dp),
		tint = MaterialTheme.colorScheme.onSurfaceVariant
	)
}
