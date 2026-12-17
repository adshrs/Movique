package org.example.movique.viewmodel

import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.Mutex
import org.example.movique.data.local.TopFive
import org.example.movique.data.local.TopPickDao
import org.example.movique.data.local.TopPick
import kotlin.math.roundToInt
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.russhwolf.settings.ObservableSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.example.movique.data.local.Activity
import org.example.movique.data.local.ActivityKind
import org.example.movique.data.local.FollowedPersonDao
import org.example.movique.data.local.MediaMetadata
import org.example.movique.data.local.MediaMetadataDao
import org.example.movique.data.local.MediaType
import org.example.movique.data.local.SavedMedia
import org.example.movique.data.repository.UserLibraryRepository
import org.example.movique.recommendation.Genres

/** Everything the Profile screen shows, worked out from what's saved on the phone. */
data class ProfileState(
	val name: String? = null,
	val stats: ProfileStats = ProfileStats(),
	val taste: ProfileTaste = ProfileTaste(),
	/** Your best: titles rated 5★, then other favorites, newest first. */
	val favorites: List<SavedMedia> = emptyList(),
	/** The titles changed most recently, newest first. */
	val recent: List<SavedMedia> = emptyList(),
	/** The latest history, one entry per title (its newest), newest first. */
	val activity: List<Activity> = emptyList(),
	/** The backdrop at the top: one of your favorites. */
	val coverBackdrop: String? = null,
	/** Posters for the wall at the top: favorites first, then what you watched, no repeats. */
	val wallPosters: List<String> = emptyList(),
	val followingCount: Int = 0,
	/** Your top 5, ranked 1 first (fewer while you're still choosing). */
	val topFive: List<TopPick> = emptyList(),
	/** What you can pick for the top 5: titles you've watched, rated or favorited, best first. */
	val candidates: List<SavedMedia> = emptyList(),
	/** False until the library has been read once, so the screen doesn't flash zeros. */
	val loaded: Boolean = false
)

data class ProfileStats(
	val watched: Int = 0,
	val watchlist: Int = 0,
	val favorites: Int = 0,
	val rated: Int = 0,
	/** 0.5–5 stars; null when nothing is rated. */
	val averageRating: Double? = null,
	/** Total runtime of the watched movies. */
	val movieMinutes: Int = 0,
	/**
	 * Watched shows, every episode (a show marked watched counts whole): episodes × episode
	 * runtime. Null while none of the watched shows has its numbers yet.
	 */
	val tvMinutes: Int? = 0
) {
	val hasAny: Boolean get() = watched + watchlist + favorites + rated > 0
}

data class ProfileTaste(
	/** Watched titles that are movies, and shows. */
	val movies: Int = 0,
	val shows: Int = 0,
	/** Genre name to how many watched titles have it, most first. */
	val genres: List<Pair<String, Int>> = emptyList(),
	/** Decade (1990) to how many watched titles came out in it, oldest first. */
	val decades: List<Pair<Int, Int>> = emptyList(),
	/** How many ratings fall on each whole star, 1★ to 5★ (half stars round up). */
	val ratings: List<Int> = List(5) { 0 }
) {
	val isEmpty: Boolean get() = movies + shows == 0 && ratings.all { it == 0 }
}

/** Profile: the user's name (kept on the phone), their numbers, taste and recent activity. */
class ProfileViewModel(
	private val library: UserLibraryRepository,
	metadata: MediaMetadataDao,
	following: FollowedPersonDao,
	private val topPicks: TopPickDao,
	private val settings: ObservableSettings
) : ViewModel() {
	/** One change to the top 5 at a time: each reads the list, then writes the new one. */
	private val topLock = Mutex()
	private val name = MutableStateFlow(settings.getStringOrNull(ProfileNameKey))

	init {
		viewModelScope.launch { library.startHistory() }
	}

	val state: StateFlow<ProfileState> = combine(
		combine(
			name,
			library.observeAll(),
			metadata.observeAll(),
			following.observeAll(),
			library.observeActivity(60)
		) { name, all, meta, people, activity ->
			buildProfile(name, all, meta, people.size).copy(activity = latestPerTitle(activity, ActivityCount))
		},
		topPicks.observeAll()
	) { profile, top -> profile.copy(topFive = top.sortedBy { it.rank }.take(TopFive.Size)) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfileState(name = settings.getStringOrNull(ProfileNameKey)))

	/** Adds [media] at the next free place in the top 5 (nothing when full or already there). */
	fun addToTopFive(media: SavedMedia) = changeTopFive {
		TopFive.add(it, TopPick(rank = Int.MAX_VALUE, id = media.id, mediaType = media.mediaType, title = media.title, posterPath = media.posterPath, backdropPath = media.backdropPath))
	}

	fun removeFromTopFive(rank: Int) = changeTopFive { TopFive.remove(it, rank) }

	/** [by] -1 moves it up a place, +1 down. */
	fun arrangeTopFive(keys: List<String>) = changeTopFive { TopFive.arrange(it, keys) }

	private fun changeTopFive(change: (List<TopPick>) -> List<TopPick>) {
		viewModelScope.launch {
			topLock.withLock {
				val before = topPicks.getAll()
				val after = change(before)
				if (after != before) topPicks.replace(after)
			}
		}
	}

	/** Blank clears it. */
	fun setName(value: String) {
		val clean = value.trim().take(MaxNameLength).ifEmpty { null }
		name.value = clean
		if (clean == null) settings.remove(ProfileNameKey) else settings.putString(ProfileNameKey, clean)
	}

	companion object {
		const val MaxNameLength = 30
	}
}

/** The whole Profile from the library rows ([all] may include cleared rows) and their metadata. */
internal fun buildProfile(name: String?, all: List<SavedMedia>, meta: List<MediaMetadata>, followingCount: Int): ProfileState {
	val active = all.filter { it.isActive }
	val watched = active.filter { it.isWatched }
	val ratings = active.mapNotNull { it.userRating }
	val metaByKey = meta.associateBy { it.mediaType to it.id }
	val watchedMeta = watched.mapNotNull { metaByKey[it.mediaType to it.id] }

	val stats = ProfileStats(
		watched = watched.size,
		watchlist = active.count { it.isWatchlist },
		favorites = active.count { it.isFavorite },
		rated = ratings.size,
		averageRating = ratings.takeIf { it.isNotEmpty() }?.average(),
		movieMinutes = watchedMeta.filter { it.mediaType == MediaType.MOVIE }.sumOf { it.runtimeMinutes ?: 0 },
		tvMinutes = tvMinutes(watched.count { it.mediaType == MediaType.TV }, watchedMeta.filter { it.mediaType == MediaType.TV })
	)

	val genres = watchedMeta
		.flatMap { Genres.canonical(it.genres) }
		.groupingBy { it }.eachCount()
		.mapNotNull { (id, count) -> Genres.names[id]?.let { it to count } }
		.sortedByDescending { it.second }
		.take(TopGenres)

	val decades = watched
		.mapNotNull { title -> (metaByKey[title.mediaType to title.id]?.year ?: title.releaseDate?.take(4)?.toIntOrNull()) }
		.groupingBy { it / 10 * 10 }.eachCount()
		.toList().sortedBy { it.first }

	val stars = IntArray(5)
	ratings.forEach { stars[(kotlin.math.ceil(it.toDouble()).toInt() - 1).coerceIn(0, 4)]++ }

	val taste = ProfileTaste(
		movies = watched.count { it.mediaType == MediaType.MOVIE },
		shows = watched.count { it.mediaType == MediaType.TV },
		genres = genres,
		decades = decades,
		ratings = stars.toList()
	)

	val favorites = active
		.filter { it.isFavorite || (it.userRating ?: 0f) >= 4.5f }
		.sortedWith(compareByDescending<SavedMedia> { it.userRating ?: 0f }.thenByDescending { it.updatedAt })
		.take(RowCount)

	val candidates = active
		.filter { it.isWatched || it.isFavorite || it.userRating != null }
		.sortedWith(compareByDescending<SavedMedia> { it.userRating ?: 0f }.thenByDescending { it.isFavorite }.thenByDescending { it.updatedAt })
	return ProfileState(
		candidates = candidates,
		name = name,
		stats = stats,
		taste = taste,
		favorites = favorites,
		recent = active.sortedByDescending { it.updatedAt }.take(RowCount),
		wallPosters = (favorites + watched.sortedByDescending { it.updatedAt } + active)
			.mapNotNull { it.posterPath }.distinct().take(WallPosters),
		coverBackdrop = favorites.firstNotNullOfOrNull { it.backdropPath }
			?: watched.sortedByDescending { it.updatedAt }.firstNotNullOfOrNull { it.backdropPath },
		followingCount = followingCount,
		loaded = true
	)
}

private const val TopGenres = 5
private const val RowCount = 15
private const val ActivityCount = 12

/**
 * Each title once, at its newest entry. One change can make several entries (rated and
 * favorited at once): the most telling one stands for it.
 */
internal fun latestPerTitle(activity: List<Activity>, limit: Int): List<Activity> =
	activity
		.sortedWith(compareByDescending<Activity> { it.at }.thenBy { Telling.indexOf(it.activityKind).let { i -> if (i < 0) Int.MAX_VALUE else i } })
		.distinctBy { it.mediaType to it.id }
		.take(limit)

/** Which entry of one change says the most about it. */
internal val Telling = listOf(
	ActivityKind.RATED, ActivityKind.WATCHED, ActivityKind.FAVORITED, ActivityKind.WATCHLISTED,
	ActivityKind.UNWATCHED, ActivityKind.UNRATED, ActivityKind.UNFAVORITED, ActivityKind.UNWATCHLISTED
)
private const val WallPosters = 24

/** "72", "1,234", "12.3k", "1.2M": short enough for a stat. */
fun compactCount(n: Int): String = when {
	n < 0 -> "0"
	n < 1_000 -> "$n"
	n < 10_000 -> "${n / 1_000},${(n % 1_000).toString().padStart(3, '0')}"
	n < 1_000_000 -> oneDecimal(n / 1_000.0) + "k"
	else -> oneDecimal(n / 1_000_000.0) + "M"
}

/** Whole hours of film; "<1" for under an hour (but more than nothing). */
fun hoursText(minutes: Int): String = if (minutes in 1..59) "<1" else compactCount(minutes / 60)

/** An average of stars to one decimal: "4.6", "5.0". */
fun ratingText(average: Double): String {
	val tenths = (average * 10).roundToInt().coerceIn(0, 50)
	return "${tenths / 10}.${tenths % 10}"
}

/** One decimal, dropped when it's zero, rounded down so 9,999,999 doesn't read "10.0M": "12.3", "12". */
private fun oneDecimal(x: Double): String {
	val tenths = kotlin.math.floor(x * 10).toLong()
	return if (tenths % 10 == 0L) "${tenths / 10}" else "${tenths / 10}.${tenths % 10}"
}

/**
 * Minutes of TV across [shows] (the watched ones' metadata): episodes × episode runtime, for the
 * shows TMDB gives both for. 0 with no shows watched; null when shows are watched but none has
 * its numbers yet (still being fetched).
 */
internal fun tvMinutes(watchedShows: Int, shows: List<MediaMetadata>): Int? {
	if (watchedShows == 0) return 0
	val known = shows.filter { (it.episodeCount ?: 0) > 0 && (it.runtimeMinutes ?: 0) > 0 }
	if (known.isEmpty()) return null
	return known.sumOf { it.episodeCount!!.toLong() * it.runtimeMinutes!! }.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
}

/** Where the user's name is kept (the drawer shows it too). */
internal const val ProfileNameKey = "profile.name"
