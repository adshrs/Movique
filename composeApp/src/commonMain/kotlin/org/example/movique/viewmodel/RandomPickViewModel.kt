package org.example.movique.viewmodel

import org.example.movique.data.repository.NotInterestedRepository
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.example.movique.data.local.MediaSummary
import org.example.movique.data.local.MediaType
import org.example.movique.data.local.SavedMedia
import org.example.movique.data.local.mediaSummaryOf
import org.example.movique.data.repository.UserLibraryRepository
import org.example.movique.networking.TmdbClient
import org.example.movique.util.NetworkError
import org.example.movique.util.Result
import kotlin.random.Random
import org.example.movique.data.repository.DiscoverFilters
import org.example.movique.data.repository.DiscoverKind
import org.example.movique.data.repository.DiscoverRepository
import org.example.movique.data.repository.DiscoverSort

/** Extra lines for a pick's card, from its details: the tagline and who directed or created it. */
data class PickCredits(val tagline: String? = null, val byLabel: String? = null, val by: List<String> = emptyList())

/** Where a random pick comes from. */
enum class PickSource { ANYTHING, WATCHLIST }

/** Which kinds of title a random pick may be. */
enum class PickKind(val label: String) { ALL("All"), MOVIES("Movies"), TV("TV") }

fun DiscoverKind.toPickKind() = when (this) {
	DiscoverKind.ALL -> PickKind.ALL
	DiscoverKind.MOVIES -> PickKind.MOVIES
	DiscoverKind.TV -> PickKind.TV
}

fun PickKind.toDiscoverKind() = when (this) {
	PickKind.ALL -> DiscoverKind.ALL
	PickKind.MOVIES -> DiscoverKind.MOVIES
	PickKind.TV -> DiscoverKind.TV
}

data class RandomPickState(
	val source: PickSource = PickSource.ANYTHING,
	val kind: PickKind = PickKind.ALL,
	/** What Discover picks are drawn from (its kind mirrors [kind]); the watchlist only uses the kind. */
	val filters: DiscoverFilters = DiscoverFilters(),
	/** Discover with these filters has nothing at all to pick from. */
	val noMatches: Boolean = false,
	/** The title on screen; null before the first pick lands (or when there's nothing to pick). */
	val current: MediaSummary? = null,
	/** The pick after [current], already fetched, so its poster can load ahead of time. */
	val upNext: MediaSummary? = null,
	val isLoading: Boolean = false,
	val failed: Boolean = false,
	/** Watchlist mode with nothing (of this kind) on the watchlist. */
	val emptyWatchlist: Boolean = false,
	val canGoBack: Boolean = false,
	/** [current] came from "Back" (the card slides back in face up) rather than a new pick. */
	val movedBack: Boolean = false
)

/**
 * Random Pick: one title at a time, from all of TMDB (well-rated titles only) or from the user's
 * watchlist. Titles already marked watched never come up, and nothing repeats within a visit.
 * A small queue is kept filled in the background so "Shuffle" is instant.
 */
class RandomPickViewModel(
	private val client: TmdbClient,
	private val library: UserLibraryRepository,
	private val notInterested: NotInterestedRepository,
	private val discover: DiscoverRepository
) : ViewModel() {
	private val _state = MutableStateFlow(RandomPickState())
	val state: StateFlow<RandomPickState> = _state.asStateFlow()

	@OptIn(ExperimentalCoroutinesApi::class)
	val savedCurrent: StateFlow<SavedMedia?> = _state
		.flatMapLatest { s -> s.current?.let { library.observeSavedMedia(it.id, it.mediaType) } ?: flowOf(null) }
		.stateIn(viewModelScope, SharingStarted.Eagerly, null)

	private val _credits = MutableStateFlow<Map<Pair<String, Int>, PickCredits>>(emptyMap())

	/** Tagline and credits per pick, fetched for the current pick and the next one. */
	val credits: StateFlow<Map<Pair<String, Int>, PickCredits>> = _credits.asStateFlow()
	private val creditsRequested = mutableSetOf<Pair<String, Int>>()

	private val queue = ArrayDeque<MediaSummary>()
	private val history = mutableListOf<MediaSummary>()
	private var historyIndex = -1
	private val shown = mutableSetOf<Pair<String, Int>>()

	/** Discover's page count per media type, learned from the first answer. */
	private val totalPages = mutableMapOf<String, Int>()
	private val totalPagesLock = Mutex()

	private var refill: Job? = null

	/** The user asked for a pick while the queue was empty: show one as soon as it fills. */
	private var waiting = false

	/** Refills in a row that found nothing new (every title drawn was already shown or watched). */
	private var emptyRounds = 0

	/** Bumped when the options change, so a refill for the old options can't land in the new queue. */
	private var generation = 0

	private var started = false

	/** Called by the screen with the filters it was opened with ("Surprise me" on Search); once. */
	fun start(filters: DiscoverFilters?) {
		if (started) return
		started = true
		if (filters != null) _state.update { it.copy(filters = filters, kind = filters.kind.toPickKind()) }
		next()
	}

	fun setFilters(filters: DiscoverFilters) {
		if (filters == _state.value.filters) return
		_state.update { it.copy(filters = filters, kind = filters.kind.toPickKind()) }
		totalPages.clear()
		emptyTypes.clear()
		restart()
	}

	// ---- The filter sheet's live count ----
	private val _previewCount = MutableStateFlow<Int?>(null)
	val previewCount: StateFlow<Int?> = _previewCount.asStateFlow()
	private var previewJob: Job? = null

	fun preview(draft: DiscoverFilters) {
		previewJob?.cancel()
		_previewCount.value = null
		previewJob = viewModelScope.launch {
			kotlinx.coroutines.delay(350)
			(discover.count(draft) as? Result.Success)?.let { _previewCount.value = it.data }
		}
	}

	/** Media types whose Discover search came back empty: picks stop trying them. */
	private val emptyTypes = mutableSetOf<String>()

	fun setSource(source: PickSource) {
		if (source == _state.value.source) return
		_state.update { it.copy(source = source) }
		restart()
	}

	fun setKind(kind: PickKind) {
		if (kind == _state.value.kind) return
		_state.update { it.copy(kind = kind, filters = it.filters.copy(kind = kind.toDiscoverKind())) }
		totalPages.clear()
		emptyTypes.clear()
		restart()
	}

	/** "Another one": forward in the history if the user went back, else a fresh pick. */
	fun next() {
		if (historyIndex < history.lastIndex) {
			historyIndex++
			show(history[historyIndex], back = false)
			return
		}
		val pick = queue.removeFirstOrNull()
		if (pick != null) {
			history += pick
			historyIndex = history.lastIndex
			show(pick, back = false)
			fillQueue()
		} else {
			// Nothing ready: the card turns face down and waits for the queue.
			waiting = true
			_state.update { it.copy(current = null, isLoading = true, failed = false, emptyWatchlist = false, noMatches = false, movedBack = false) }
			fillQueue()
		}
	}

	fun previous() {
		if (historyIndex <= 0) return
		historyIndex--
		show(history[historyIndex], back = true)
	}

	fun retry() = next()

	/** "Seen it": marks the title watched (so it won't come up again) and moves on. */
	fun markSeen() {
		val media = _state.value.current ?: return
		viewModelScope.launch {
			if (savedCurrent.value?.isWatched != true) library.toggleWatched(media)
		}
		history.removeAt(historyIndex)
		historyIndex--
		next()
	}

	fun toggleWatchlist() {
		val media = _state.value.current ?: return
		viewModelScope.launch { library.toggleWatchlist(media) }
	}

	/**
	 * The title whose reveal has played. The screen leaves composition while details is open; on
	 * the way back it shows this one face up at once instead of revealing it again.
	 */
	var revealed: Pair<String, Int>? = null
		private set

	fun markRevealed(media: MediaSummary) {
		revealed = key(media)
	}

	private fun loadCredits(media: MediaSummary?) {
		media ?: return
		val key = key(media)
		if (!creditsRequested.add(key)) return
		viewModelScope.launch {
			val credits = when (media.mediaType) {
				MediaType.MOVIE -> when (val r = client.getMovieDetails(media.id, append = "credits")) {
					is Result.Success -> PickCredits(
						tagline = r.data.tagline?.takeIf { it.isNotBlank() },
						byLabel = "Directed by",
						by = r.data.credits?.crew?.filter { it?.job == "Director" }?.mapNotNull { it?.name }.orEmpty().distinct()
					)
					else -> PickCredits()
				}
				MediaType.TV -> when (val r = client.getTvSeriesDetails(media.id, append = "credits")) {
					is Result.Success -> {
						val creators = r.data.createdBy?.mapNotNull { it?.name }.orEmpty()
						val directors = r.data.credits?.crew
							?.filter { it?.job == "Director" || it?.job == "Series Director" }
							?.mapNotNull { it?.name }.orEmpty()
						PickCredits(
							tagline = r.data.tagline?.takeIf { it.isNotBlank() },
							byLabel = if (creators.isNotEmpty()) "Created by" else "Directed by",
							by = creators.ifEmpty { directors }.distinct()
						)
					}
					else -> PickCredits()
				}
				else -> PickCredits()
			}
			_credits.update { it + (key to credits) }
		}
	}

	private fun show(media: MediaSummary, back: Boolean) {
		loadCredits(media)
		loadCredits(queue.firstOrNull())
		_state.update {
			it.copy(
				current = media,
				upNext = queue.firstOrNull(),
				isLoading = false,
				failed = false,
				emptyWatchlist = false,
				canGoBack = historyIndex > 0,
				movedBack = back
			)
		}
	}

	private fun restart() {
		generation++
		waiting = false
		emptyRounds = 0
		refill?.cancel()
		refill = null
		queue.clear()
		history.clear()
		historyIndex = -1
		next()
	}

	/** Tops the queue up in the background; if a pick is [waiting], shows it once one is ready. */
	private fun fillQueue() {
		if (refill?.isActive == true) return
		if (queue.size >= QueueTarget) {
			_state.update { it.copy(upNext = queue.firstOrNull()) }
			return
		}
		val gen = generation
		refill = viewModelScope.launch {
			val options = _state.value
			val watched = library.observeWatched().first().mapTo(HashSet()) { it.mediaType to it.id }
			// Discover also skips titles marked Not interested; the user's own watchlist doesn't.
			val hidden = if (options.source == PickSource.ANYTHING) notInterested.keys().mapTo(HashSet()) { it.mediaType to it.id } else emptySet()
			val found = when (options.source) {
				PickSource.ANYTHING -> fromDiscover(options.kind, QueueTarget - queue.size) {
					key(it) !in shown && (it.mediaType to it.id) !in watched && (it.mediaType to it.id) !in hidden
				}
				PickSource.WATCHLIST -> Result.Success(fromWatchlist(options.kind))
			}
			if (gen != generation) return@launch
			refill = null
			when (found) {
				is Result.Success -> {
					val fresh = found.data.filter { key(it) !in shown && (it.mediaType to it.id) !in watched && (it.mediaType to it.id) !in hidden }
					fresh.forEach { shown += key(it) }
					queue += fresh
					// Every watchlist title has been shown once: go round again (the last one shown goes last).
					if (waiting && queue.isEmpty() && options.source == PickSource.WATCHLIST) {
						val last = history.lastOrNull()?.let(::key)
						val again = found.data.filter { (it.mediaType to it.id) !in watched }.sortedBy { key(it) == last }
						shown.clear()
						again.forEach { shown += key(it) }
						queue += again
					}
					when {
						!waiting -> {
							_state.update { it.copy(upNext = queue.firstOrNull()) }
							loadCredits(queue.firstOrNull())
						}
						queue.isNotEmpty() -> { emptyRounds = 0; waiting = false; next() }
						options.source == PickSource.ANYTHING && options.kind.types().all { it in emptyTypes } -> {
							waiting = false
							_state.update { it.copy(isLoading = false, noMatches = true) }
						}
						options.source == PickSource.WATCHLIST -> {
							waiting = false
							_state.update { it.copy(isLoading = false, emptyWatchlist = true) }
						}
						// Discover: those pages held only titles already shown or watched; try a few more.
						++emptyRounds < MaxEmptyRounds -> fillQueue()
						else -> {
							emptyRounds = 0
							waiting = false
							_state.update { it.copy(isLoading = false, failed = true) }
						}
					}
				}
				is Result.Error -> if (waiting) {
					waiting = false
					_state.update { it.copy(isLoading = false, failed = true) }
				}
				Result.Loading -> Unit
			}
		}
	}

	private suspend fun fromWatchlist(kind: PickKind): List<MediaSummary> =
		library.observeWatchlist().first()
			.filter { kind.allows(it.mediaType) }
			.mapNotNull {
				mediaSummaryOf(it.id, it.mediaType, it.title, it.posterPath, it.backdropPath, it.overview, it.releaseDate, it.voteAverage)
			}
			.shuffled()

	/**
	 * [count] picks from all of Discover's well-rated titles. Each pick comes from its own random page (one
	 * title taken from it, the rest left), so every pick is drawn from the whole list rather than from one
	 * page. The pages are fetched in parallel. For [PickKind.ALL] each pick is a coin flip, movie or show.
	 */
	private suspend fun fromDiscover(
		kind: PickKind,
		count: Int,
		allowed: (MediaSummary) -> Boolean
	): Result<List<MediaSummary>, NetworkError> = coroutineScope {
		val types = when (kind) {
			PickKind.MOVIES -> listOf(MediaType.MOVIE)
			PickKind.TV -> listOf(MediaType.TV)
			PickKind.ALL -> listOf(MediaType.MOVIE, MediaType.TV)
		}
		val results = List(count.coerceAtLeast(1)) {
			// A type the filters rule out entirely (no Horror on TV) isn't tried again.
			val type = (types - emptyTypes).randomOrNull() ?: return@coroutineScope Result.Success(emptyList())
			async { pickFromRandomPage(type, allowed) }
		}.awaitAll()
		val picks = results.filterIsInstance<Result.Success<MediaSummary?>>().mapNotNull { it.data }.distinctBy(::key)
		if (picks.isEmpty()) results.firstOrNull { it is Result.Error }?.let { @Suppress("UNCHECKED_CAST") return@coroutineScope it as Result<List<MediaSummary>, NetworkError> }
		Result.Success(picks)
	}

	/**
	 * One title from a uniformly random page of the whole list. Discover serves only the first 500 pages of
	 * any ordering, so pages past that are read from the other end (least popular first): together the two
	 * orderings reach every page.
	 */
	private suspend fun pickFromRandomPage(type: String, allowed: (MediaSummary) -> Boolean): Result<MediaSummary?, NetworkError> {
		// The parallel picks share one page-count lookup per type instead of each making their own.
		val total = totalPagesLock.withLock {
			totalPages[type] ?: when (val first = discover(type, page = 1, ascending = false)) {
				is Result.Success -> first.data.second.also { totalPages[type] = it }
				is Result.Error -> return first
				Result.Loading -> return Result.Error(NetworkError.UNKNOWN)
			}
		}
		val index = Random.nextInt(total.coerceAtLeast(1)) // 0-based over the whole list
		val (page, ascending) = if (index < MaxDiscoverPage) (index + 1) to false else (total - index) to true
		return when (val response = discover(type, page, ascending)) {
			is Result.Success -> Result.Success(response.data.first.filter(allowed).randomOrNull())
			is Result.Error -> response
			Result.Loading -> Result.Error(NetworkError.UNKNOWN)
		}
	}

	/**
	 * One Discover page for the current filters, and the search's page count. With no filters set
	 * the picks stay well rated and well known (a rating floor of 6 and a vote floor).
	 */
	private suspend fun discover(type: String, page: Int, ascending: Boolean): Result<Pair<List<MediaSummary>, Int>, NetworkError> {
		val filters = _state.value.filters
		val query = filters.copy(
			kind = if (type == MediaType.MOVIE) DiscoverKind.MOVIES else DiscoverKind.TV,
			sort = DiscoverSort.POPULAR,
			minRating = filters.minRating ?: if (filters.mood == null) 6 else null,
			hideWatched = false
		)
		val minVotes = if (filters.count == 0) (if (type == MediaType.MOVIE) 100 else 50) else null
		return when (val response = discover.page(query, page, ascending, minVotes)) {
			is Result.Success -> {
				if (page == 1 && response.data.totalResults == 0) emptyTypes += type
				Result.Success(response.data.page.items to response.data.page.totalPages)
			}
			is Result.Error -> response
			Result.Loading -> Result.Error(NetworkError.UNKNOWN)
		}
	}

	private fun PickKind.types() = when (this) {
		PickKind.ALL -> listOf(MediaType.MOVIE, MediaType.TV)
		PickKind.MOVIES -> listOf(MediaType.MOVIE)
		PickKind.TV -> listOf(MediaType.TV)
	}

	private fun PickKind.allows(mediaType: String) = when (this) {
		PickKind.ALL -> true
		PickKind.MOVIES -> mediaType == MediaType.MOVIE
		PickKind.TV -> mediaType == MediaType.TV
	}

	private fun key(media: MediaSummary) = media.mediaType to media.id

	private companion object {
		const val QueueTarget = 4

		/** Give up (and offer a retry) after this many refills in a row turn up nothing new. */
		const val MaxEmptyRounds = 5

		/** Discover serves at most 500 pages of any one ordering. */
		const val MaxDiscoverPage = 500
	}
}

