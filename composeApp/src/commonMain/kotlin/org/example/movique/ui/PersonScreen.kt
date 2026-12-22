package org.example.movique.ui

import org.example.movique.theme.mediaCardTitle
import org.example.movique.util.tools.goBack

import org.example.movique.ui.components.bottombar.noBarBottomSpace
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import org.example.movique.theme.titleRegular
import org.example.movique.ui.components.cardshimmer.shimmer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import coil3.compose.AsyncImage
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.datetime.LocalDate
import org.example.movique.MediaDetailsScreen
import org.example.movique.data.local.MediaType
import org.example.movique.data.local.mediaSummaryOf
import org.example.movique.recommendation.Person
import org.example.movique.recommendation.PersonCredit
import org.example.movique.theme.Accent
import org.example.movique.theme.TopBarHeight
import org.example.movique.theme.lightCardShadow
import org.example.movique.ui.components.badge.LibraryStatusBadges
import org.example.movique.ui.components.badge.LocalLibraryStatus
import org.example.movique.ui.components.card.MediaCard
import org.example.movique.ui.components.hero.heroPosterKey
import org.example.movique.ui.components.hero.heroPoster
import org.example.movique.ui.components.drawer.drawerTint
import kotlinx.datetime.todayIn
import org.example.movique.ui.components.loader.MoviqueLoader
import org.example.movique.ui.components.scrolltotop.ScrollToTopButton
import org.example.movique.ui.components.scrolltotop.rememberScrollToTop
import org.example.movique.ui.components.scrolltotop.rememberScrolledFar
import org.example.movique.ui.components.scrolltotop.scrollToTop
import org.example.movique.ui.components.text.ExpandableOverview
import org.example.movique.ui.components.text.SectionHeader
import org.example.movique.ui.components.topbar.FloatingBackBar
import org.example.movique.ui.components.topbar.RevealTitleBar
import org.example.movique.viewmodel.PersonState
import org.example.movique.viewmodel.PersonViewModel
import org.example.movique.viewmodel.libraryKey
import org.koin.compose.viewmodel.koinViewModel

private val ScreenPadding = 16.dp
private val SmallPosterShape = RoundedCornerShape(8.dp)

private fun image(path: String?, size: String = "w500") = path?.let { "https://image.tmdb.org/t/p/$size$it" }

/**
 * A person's page, opened from a title's cast or crew: a centred round portrait with their name and
 * Follow (actors and directors), a stats card, biography, what they're known for, what's coming,
 * and every title they acted in or directed, newest first. Tapping a title opens its details.
 */
@Composable
fun PersonScreen(navController: NavHostController, id: Int, name: String, profilePath: String?) {
	val viewModel = koinViewModel<PersonViewModel>()
	val state by viewModel.state.collectAsStateWithLifecycle()
	val followed by viewModel.isFollowed.collectAsStateWithLifecycle()
	LaunchedEffect(id) { viewModel.load(id) }
	val density = LocalDensity.current
	val barCenterPx = with(density) { (WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + TopBarHeight / 2).toPx() }
	val person = (state as? PersonState.Loaded)?.person
	val today = remember { kotlin.time.Clock.System.todayIn(kotlinx.datetime.TimeZone.currentSystemDefault()) }

	fun open(c: PersonCredit, origin: String) {
		navController.navigate(
			MediaDetailsScreen(c.id, c.mediaType, c.posterPath, c.backdropPath, heroKey = heroPosterKey("person-$id-$origin", c.mediaType, c.id))
		)
	}

	val listState = rememberLazyListState()
	var titleCenterPx by remember { mutableStateOf(Float.POSITIVE_INFINITY) }
	var showTopBar by remember { mutableStateOf(false) }
	LaunchedEffect(listState) {
		snapshotFlow {
			val scrolled = listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0
			listState.firstVisibleItemIndex > 0 || (scrolled && titleCenterPx.isFinite() && titleCenterPx <= barCenterPx)
		}
			.distinctUntilChanged()
			.collect { showTopBar = it }
	}

	Box(Modifier.fillMaxSize()) {
		Scaffold {
			LazyColumn(state = listState, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = noBarBottomSpace())) {
				item(key = "hero", contentType = "hero") {
					PersonHeader(
						person = person,
						name = name,
						profilePath = profilePath,
						followed = followed,
						onFollow = viewModel::toggleFollow,
						onTitleCenter = { titleCenterPx = it }
					)
				}
				when (val s = state) {
					PersonState.Loading -> item(key = "loading") {
						Box(Modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) { MoviqueLoader(size = 28.dp) }
					}
					PersonState.Failed -> item(key = "failed") {
						Column(Modifier.fillMaxWidth().padding(vertical = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
							Text("Couldn't load this person.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
							Spacer(Modifier.height(12.dp))
							Text(
								"Try again",
								style = MaterialTheme.typography.labelLarge,
								color = MaterialTheme.colorScheme.primary,
								modifier = Modifier.clip(CircleShape).clickable { viewModel.load(id, retry = true) }.padding(horizontal = 16.dp, vertical = 8.dp)
							)
						}
					}
					is PersonState.Loaded -> {
						val p = s.person
						item(key = "stats", contentType = "stats") {
							StatsCard(p, today, Modifier.padding(horizontal = ScreenPadding).padding(top = 18.dp))
						}
						p.biography?.let { bio ->
							item(key = "bio", contentType = "bio") {
								ExpandableOverview(bio, Modifier.padding(top = 18.dp), textPadding = ScreenPadding)
							}
						}
						val known = p.knownFor
						if (known.isNotEmpty()) {
							item(key = "known-header", contentType = "header") { SectionHeader("Known for", subtitle = null, top = 24.dp) }
							item(key = "known", contentType = "known") { KnownForRow(known, id) { open(it, "known") } }
						}
						val upcoming = p.credits.filter { c -> c.date == null || c.date > today }
							.sortedWith(compareBy<PersonCredit> { it.date == null }.thenBy { it.date })
						val released = p.credits.filter { c -> c.date != null && c.date <= today }
						if (upcoming.isNotEmpty()) {
							item(key = "upcoming-header", contentType = "header") { SectionHeader("Coming up", subtitle = "${upcoming.size}", top = 24.dp) }
							items(upcoming, key = { "up:${it.mediaType}:${it.id}" }, contentType = { "credit" }) { c ->
								CreditRow(c, id, "credits", today, Modifier.padding(horizontal = ScreenPadding)) { open(c, "credits") }
							}
						}
						if (released.isNotEmpty()) {
							item(key = "credits-header", contentType = "header") { SectionHeader("Filmography", subtitle = "${released.size} titles", top = 24.dp) }
							items(released, key = { "cr:${it.mediaType}:${it.id}" }, contentType = { "credit" }) { c ->
								CreditRow(c, id, "credits", today, Modifier.padding(horizontal = ScreenPadding)) { open(c, "credits") }
							}
						}
					}
				}
			}
		}
		ScrollToTopButton(
			visible = rememberScrolledFar(listState, threshold = 8),
			onClick = rememberScrollToTop { listState.scrollToTop() }
		)
		FloatingBackBar(onBack = { navController.goBack() })
		RevealTitleBar(visible = showTopBar, title = person?.name ?: name, onBack = { navController.goBack() })
	}
}

/** "Actor · Born 12 Mar 1965 (59)", or the years for someone who has died. */
private fun personMeta(p: Person): String? {
	val role = when (p.department) {
		Person.Acting -> "Actor"
		Person.Directing -> "Director"
		"Writing" -> "Writer"
		"Production" -> "Producer"
		null -> null
		else -> p.department
	}
	val today = kotlin.time.Clock.System.todayIn(kotlinx.datetime.TimeZone.currentSystemDefault())
	val life = p.birthday?.let { b ->
		val end = p.deathday ?: today
		var age = end.year - b.year
		if (end.month.ordinal < b.month.ordinal || (end.month == b.month && end.day < b.day)) age--
		if (p.deathday != null) "${b.year}–${p.deathday.year}" else "Age $age"
	}
	return listOfNotNull(role, life).joinToString("  •  ").ifEmpty { null }
}

/**
 * The top of the page: a large round portrait (ringed in the follow colour once followed), the
 * name and what they do, where they're from, and Follow. Centred, over the plain page background.
 */
@Composable
private fun PersonHeader(
	person: Person?,
	name: String,
	profilePath: String?,
	followed: Boolean,
	onFollow: () -> Unit,
	onTitleCenter: (Float) -> Unit
) {
	val tint = followTint()
	val ring by animateColorAsState(if (followed) tint else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f))
	Column(
		Modifier
			.fillMaxWidth()
			.padding(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + TopBarHeight + 4.dp)
			.padding(horizontal = 32.dp),
		horizontalAlignment = Alignment.CenterHorizontally
	) {
		Box(
			Modifier
				.size(136.dp)
				.lightCardShadow(CircleShape)
				.border(3.dp, ring, CircleShape)
				.padding(6.dp)
				.clip(CircleShape)
				.background(MaterialTheme.colorScheme.surfaceVariant)
				.then(if (person == null && profilePath == null) Modifier.shimmer(CircleShape) else Modifier),
			contentAlignment = Alignment.Center
		) {
			Icon(Icons.Rounded.Person, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(0.5f), modifier = Modifier.size(56.dp))
			AsyncImage(
				model = image(person?.profilePath ?: profilePath, "h632"),
				contentDescription = name,
				contentScale = ContentScale.Crop,
				modifier = Modifier.fillMaxSize()
			)
		}
		Spacer(Modifier.height(18.dp))
		Text(
			person?.name ?: name,
			style = MaterialTheme.typography.titleRegular,
			color = MaterialTheme.colorScheme.onSurface,
			textAlign = TextAlign.Center,
			maxLines = 2,
			overflow = TextOverflow.Ellipsis,
			modifier = Modifier.onGloballyPositioned { onTitleCenter(it.boundsInWindow().center.y) }
		)
		Spacer(Modifier.height(6.dp))
		// Fixed height so the page doesn't jump when the details arrive.
		Column(Modifier.heightIn(min = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
			if (person != null) {
				personMeta(person)?.let {
					Text(it, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.tertiary.copy(0.85f), textAlign = TextAlign.Center)
				}
				person.placeOfBirth?.let {
					Spacer(Modifier.height(2.dp))
					Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
				}
			} else {
				Box(Modifier.padding(top = 4.dp).width(120.dp).height(12.dp).shimmer(CircleShape))
			}
		}
		if (person?.canFollow == true) {
			Spacer(Modifier.height(16.dp))
			FollowButton(followed = followed, modifier = Modifier.widthIn(min = 180.dp), onClick = onFollow)
		}
	}
}

/** Movies, series and the years they've been working, in one card split three ways. */
@Composable
private fun StatsCard(p: Person, today: LocalDate, modifier: Modifier) {
	val released = p.credits.filter { it.date != null && it.date <= today }
	val movies = p.credits.count { it.mediaType == MediaType.MOVIE }
	val series = p.credits.count { it.mediaType == MediaType.TV }
	val first = released.minOfOrNull { it.date!!.year }
	val upcoming = p.credits.count { it.date == null || it.date > today }
	val shape = RoundedCornerShape(14.dp)
	Row(
		modifier
			.fillMaxWidth()
			.height(IntrinsicSize.Min)
			// Flat and tonal: a soft tint, no shadow or outline.
			.clip(shape)
			.background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
			.padding(vertical = 10.dp),
		verticalAlignment = Alignment.CenterVertically
	) {
		Stat("$movies", if (movies == 1) "Movie" else "Movies", Modifier.weight(1f))
		StatDivider()
		Stat("$series", "Series", Modifier.weight(1f))
		StatDivider()
		if (upcoming > 0) Stat("$upcoming", "Coming up", Modifier.weight(1f), Accent.teal)
		else Stat(first?.let { "${today.year - it}y" } ?: "–", "Active", Modifier.weight(1f))
	}
}

@Composable
private fun Stat(value: String, label: String, modifier: Modifier, valueColor: Color = MaterialTheme.colorScheme.onSurface) {
	Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
		Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = valueColor)
		Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
	}
}

@Composable
private fun StatDivider() {
	Box(Modifier.padding(vertical = 6.dp).width(1.dp).fillMaxHeight().clip(CircleShape).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)))
}

/** The color that marks following, the same as the Following entry in the drawer. */
@Composable
fun followTint(): Color = drawerTint(dark = FollowPinkDark, light = FollowPinkLight)

internal val FollowPinkDark = Color(0xFFEFA3C8)
internal val FollowPinkLight = Color(0xFFB0306E)

/** Follow / Following: filled while not followed (the action), quiet with a tick once followed. */
@Composable
private fun FollowButton(followed: Boolean, modifier: Modifier, onClick: () -> Unit) {
	val tint = followTint()
	val background by animateColorAsState(if (followed) Color.Transparent else tint)
	val content by animateColorAsState(if (followed) tint else MaterialTheme.colorScheme.surface)
	Row(
		modifier
			.height(42.dp)
			.clip(CircleShape)
			.background(background)
			.border(1.dp, tint.copy(alpha = if (followed) 0.6f else 0f), CircleShape)
			.clickable(onClick = onClick)
			.padding(horizontal = 24.dp),
		horizontalArrangement = Arrangement.Center,
		verticalAlignment = Alignment.CenterVertically
	) {
		Icon(if (followed) Icons.Rounded.Check else Icons.Rounded.PersonAdd, contentDescription = null, tint = content, modifier = Modifier.size(18.dp))
		Spacer(Modifier.width(8.dp))
		Text(if (followed) "Following" else "Follow", style = MaterialTheme.typography.labelLarge, color = content)
	}
}

@Composable
private fun KnownForRow(credits: List<PersonCredit>, personId: Int, onOpen: (PersonCredit) -> Unit) {
	var activeCardId by remember { mutableStateOf<Int?>(null) }
	LazyRow(contentPadding = PaddingValues(horizontal = ScreenPadding), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
		itemsIndexed(credits, key = { _, c -> "${c.mediaType}:${c.id}" }) { index, c ->
			MediaCard(
				cardId = index,
				fixedWidth = true,
				mediaTypeEnabled = true,
				mediaType = c.mediaType,
				posterPath = c.posterPath,
				title = c.title,
				voteAverage = c.voteAverage,
				releaseDate = c.date?.toString(),
				isActive = activeCardId == index,
				heroKey = heroPosterKey("person-$personId-known", c.mediaType, c.id),
				quickActionMedia = mediaSummaryOf(c.id, c.mediaType, c.title, c.posterPath, c.backdropPath, c.overview, c.date?.toString(), c.voteAverage),
				onCardClick = { clicked -> activeCardId = if (activeCardId == clicked) null else clicked },
				onDetailActionClick = { onOpen(c) }
			)
		}
	}
}

/** One title: small poster, name, year and role, and the user's library badges. */
@Composable
internal fun CreditRow(c: PersonCredit, personId: Int, origin: String, today: LocalDate, modifier: Modifier = Modifier, extra: String? = null, onClick: () -> Unit) {
	Row(
		modifier
			.fillMaxWidth()
			.clip(RoundedCornerShape(12.dp))
			.clickable(onClick = onClick)
			.padding(vertical = 6.dp),
		verticalAlignment = Alignment.CenterVertically
	) {
		Box(
			Modifier
				.width(46.dp)
				.aspectRatio(2f / 3f)
				.background(MaterialTheme.colorScheme.surfaceVariant, SmallPosterShape)
				.clip(SmallPosterShape),
			contentAlignment = Alignment.Center
		) {
			if (c.posterPath == null) Icon(Icons.Rounded.Movie, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(0.45f), modifier = Modifier.size(20.dp))
			else AsyncImage(
				model = image(c.posterPath, "w185"),
				contentDescription = c.title,
				contentScale = ContentScale.Crop,
				modifier = Modifier.fillMaxSize()
					.heroPoster(heroPosterKey("person-$personId-$origin", c.mediaType, c.id))
			)
		}
		Spacer(Modifier.width(12.dp))
		Column(Modifier.weight(1f)) {
			Text(c.title, style = MaterialTheme.typography.mediaCardTitle, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
			Spacer(Modifier.height(2.dp))
			val kind = if (c.mediaType == MediaType.TV) "Series" else "Movie"
			val whenText = when {
				c.date == null -> "TBA"
				c.date > today -> formatDay(c.date)
				else -> "${c.date.year}"
			}
			Text(
				listOfNotNull(whenText, kind, c.role).joinToString("  •  "),
				style = MaterialTheme.typography.labelMedium,
				color = if (c.date == null || c.date > today) Accent.teal else MaterialTheme.colorScheme.onSurfaceVariant,
				maxLines = 1,
				overflow = TextOverflow.Ellipsis
			)
			if (extra != null) {
				Spacer(Modifier.height(2.dp))
				Text(extra, style = MaterialTheme.typography.labelSmall, color = followTint(), maxLines = 1, overflow = TextOverflow.Ellipsis)
			}
		}
		LibraryStatusBadges(LocalLibraryStatus.current[libraryKey(c.id, c.mediaType)], compact = true)
		Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp))
	}
}

private val Months = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

internal fun formatDay(d: LocalDate): String = "${d.day} ${Months[d.month.ordinal]} ${d.year}"
