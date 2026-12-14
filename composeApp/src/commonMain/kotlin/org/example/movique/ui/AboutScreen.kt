package org.example.movique.ui

import org.example.movique.ui.components.bottombar.noBarBottomSpace
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import org.example.movique.networking.APP_VERSION
import org.example.movique.theme.logoBrush
import org.example.movique.theme.topBarTitle
import org.example.movique.ui.components.topbar.BackTopBar
import org.koin.compose.koinInject
import movique.composeapp.generated.resources.Res
import movique.composeapp.generated.resources.tmdb_logo
import org.jetbrains.compose.resources.painterResource
import org.koin.core.qualifier.named

private const val RepoUrl = "https://github.com/adshrs/Movique"
private const val TmdbUrl = "https://www.themoviedb.org"

/** About Movique: version, how the user's data is kept, feedback, and the TMDB credit. */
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
					.padding(horizontal = 16.dp),
				verticalArrangement = Arrangement.spacedBy(24.dp)
			) {
				Spacer(Modifier.padding(WindowInsets.statusBars.asPaddingValues()))
				Spacer(Modifier.height(TopAppBarDefaults.TopAppBarExpandedHeight - 8.dp))

				// Logo and version
				Column(
					modifier = Modifier.fillMaxWidth(),
					horizontalAlignment = Alignment.CenterHorizontally,
					verticalArrangement = Arrangement.spacedBy(4.dp)
				) {
					Text(
						text = "Movique",
						style = MaterialTheme.typography.topBarTitle.copy(brush = MaterialTheme.logoBrush),
						fontSize = MaterialTheme.typography.displaySmall.fontSize
					)
					if (version.isNotBlank()) {
						Text(
							text = "Version $version",
							style = MaterialTheme.typography.bodyMedium,
							color = MaterialTheme.colorScheme.onSurfaceVariant
						)
					}
					Spacer(Modifier.height(8.dp))
					Text(
						text = "Keep track of the movies and shows you love, and find what to watch next.",
						style = MaterialTheme.typography.bodyLarge,
						color = MaterialTheme.colorScheme.onSurface,
						textAlign = TextAlign.Center
					)
				}

				AboutSection("Your data") {
					Text(
						text = "Your library and the taste profile behind your recommendations are stored on this " +
							"device only. Recommendations are worked out on your phone. To show titles, Movique " +
							"asks TMDB for public movie and TV data.",
						style = MaterialTheme.typography.bodyMedium,
						color = MaterialTheme.colorScheme.onSurface
					)
				}

				AboutSection("Feedback") {
					AboutLink(Icons.Rounded.BugReport, "Report a problem or an idea") {
						uriHandler.openUri("$RepoUrl/issues")
					}
					AboutLink(Icons.Rounded.Code, "Source code on GitHub") { uriHandler.openUri(RepoUrl) }
				}

				AboutSection("Data source") {
					Image(
						painter = painterResource(Res.drawable.tmdb_logo),
						contentDescription = "TMDB",
						modifier = Modifier.padding(top = 6.dp, bottom = 6.dp).height(14.dp)
					)
					Text(
						text = "Movie and TV information and images come from TMDB. This product uses the TMDB " +
							"API but is not endorsed or certified by TMDB.",
						style = MaterialTheme.typography.bodyMedium,
						color = MaterialTheme.colorScheme.onSurface
					)
					AboutLink(Icons.Rounded.Movie, "themoviedb.org") { uriHandler.openUri(TmdbUrl) }
				}

				Spacer(Modifier.height(noBarBottomSpace()))
			}
		}

		BackTopBar(title = "About", onBack = { navController.popBackStack() })
	}
}

@Composable
private fun AboutSection(title: String, content: @Composable () -> Unit) {
	Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
		Text(
			text = title,
			style = MaterialTheme.typography.titleSmall,
			color = MaterialTheme.colorScheme.primary
		)
		Column(
			modifier = Modifier
				.fillMaxWidth()
				.background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(16.dp))
				.padding(horizontal = 16.dp, vertical = 12.dp),
			verticalArrangement = Arrangement.spacedBy(4.dp)
		) { content() }
	}
}

/** A row that opens a web page in the browser. */
@Composable
private fun AboutLink(icon: ImageVector, label: String, onClick: () -> Unit) {
	Row(
		modifier = Modifier
			.fillMaxWidth()
			.clickable(onClick = onClick)
			.padding(vertical = 10.dp),
		verticalAlignment = Alignment.CenterVertically
	) {
		Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurface)
		Spacer(Modifier.width(12.dp))
		Text(
			text = label,
			style = MaterialTheme.typography.bodyLarge,
			color = MaterialTheme.colorScheme.onSurface,
			modifier = Modifier.weight(1f)
		)
		Icon(
			Icons.AutoMirrored.Rounded.OpenInNew,
			contentDescription = "Opens in browser",
			modifier = Modifier.size(18.dp),
			tint = MaterialTheme.colorScheme.onSurfaceVariant
		)
	}
}
