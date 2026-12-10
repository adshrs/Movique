package org.example.movique.recommendation

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import org.example.movique.data.local.CachedResponse
import org.example.movique.data.local.MediaKey
import org.example.movique.data.local.MediaType
import org.example.movique.data.local.ResponseCacheDao
import org.example.movique.data.local.SavedMedia
import org.example.movique.data.local.TitleInterest
import org.example.movique.data.local.TitleInterestDao
import org.example.movique.data.local.TasteSettingsDao
import org.example.movique.data.local.GenreDial
import org.example.movique.data.local.toDials
import org.example.movique.data.local.NotInterested
import org.example.movique.data.local.NotInterestedDao
import org.example.movique.data.local.FollowedPerson
import org.example.movique.data.local.FollowedPersonDao
import kotlinx.coroutines.flow.combine
import org.example.movique.data.repository.UserLibraryRepository
import org.example.movique.util.NetworkError
import org.example.movique.util.Result
import kotlin.math.abs
import kotlin.random.Random
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** What Home can show for the personal rows right now. */
sealed interface FeedState {
	/** Nothing saved yet and the first build hasn't finished. */
	data object Loading : FeedState
	data class Ready(val snapshot: FeedSnapshot) : FeedState
	/** The first build failed (e.g. offline on first launch); retried at the next chance. */
	data object Unavailable : FeedState
}

/** A batch past the built feed; [nextSourcePage] is the TMDB page to ask for next time. */
internal data class MorePicks(val items: List<FeedItem>, val nextSourcePage: Int, val exhausted: Boolean)

/**
 * The recommendation engine. While the app is in the foreground it keeps library metadata filled
 * in and rebuilds the personal feed when it's due: no feed yet, the library changed, or the feed
 * is a few hours old. A build:
 *
 * 1. weighs every library title, plus titles the user opened lately (weakly, fading fast), and
 *    builds the taste profile (Signals, TasteProfile);
 * 2. gathers candidates: TMDB recommendations for a weighted sample of library titles (cached per
 *    title, so a big library contributes over a few sessions), Discover queries built from the
 *    profile, and popular titles for exploration (CandidateSource);
 * 3. ranks them with variety and exploration, holding back cards the user keeps scrolling past
 *    (Ranker), and saves the result (FeedSnapshot).
 *
 * Everything runs on [Dispatchers.Default], cancels cleanly when the app goes to the background
 * or the library changes mid-build, and never replaces a good feed with a failed one.
 */
class RecommendationEngine internal constructor(
	private val library: UserLibraryRepository,
	private val metadata: MetadataStore,
	private val candidates: CandidateSource,
	private val cache: ResponseCacheDao,
	private val interest: TitleInterestDao,
	private val tasteSettings: TasteSettingsDao,
	private val notInterested: NotInterestedDao,
	private val tracker: InteractionTracker,
	private val following: FollowedPersonDao,
	private val now: () -> Long = { Clock.System.now().toEpochMilliseconds() }
) {
	private val json = Json { ignoreUnknownKeys = true }
	private val _state = MutableStateFlow<FeedState>(FeedState.Loading)
	val state: StateFlow<FeedState> = _state.asStateFlow()

	private val loadLock = Mutex()
	/** One build at a time: the background loop and pull-to-refresh can ask together. */
	private val buildLock = Mutex()
	private var loaded = false

	/** The current feed, waiting for the first build if there's none yet. Null if it failed. */
	suspend fun awaitFeed(): FeedSnapshot? {
		loadSaved()
		return when (val s = _state.first { it != FeedState.Loading }) {
			is FeedState.Ready -> s.snapshot
			else -> null
		}
	}

	@OptIn(FlowPreview::class)
	suspend fun runWhileForeground() = withContext(Dispatchers.Default) {
		// What the user does with titles is written in small batches while the app is open.
		launch { tracker.flushPeriodically() }
		loadSaved()
		delay(StartDelayMs)
		cache.deleteOlderThan(now() - CacheKeepFor.inWholeMilliseconds)
		interest.deleteInactiveSince(now() - InterestKeepFor.inWholeMilliseconds)
		combine(library.observeAll(), tasteSettings.observeGenrePreferences(), notInterested.observeAll(), following.observeAll()) { saved, prefs, hidden, followed ->
			Inputs(saved, prefs.toDials(), hidden, followed)
		}
			.debounce(LibraryQuietMs) // a burst of taps becomes one run
			.collectLatest { inputs ->
				// A newer library state (or a changed genre dial, or a title marked Not interested)
				// cancels this run; finished work is already saved.
				val saved = inputs.saved
				val signature = signatureOf(inputs)
				var snapshot = (_state.value as? FeedState.Ready)?.snapshot
				if (snapshot == null) snapshot = rebuild(inputs, signature, fullRefresh = true) // first feed: don't wait for metadata

				val toDescribe = metadataOrder(saved, interest.getAll(), inputs.hidden)
				val backfill = EngineLog.timed("metadata backfill (${toDescribe.size} titles)") { metadata.backfill(toDescribe) }
				if (backfill.fetched > 0 || backfill.stoppedBy != null) {
					EngineLog.log("metadata: fetched ${backfill.fetched}, missing ${backfill.remaining}" + (backfill.stoppedBy?.let { ", stopped: $it" } ?: ""))
				}

				val age = snapshot?.let { now() - it.builtAt }
				val due = when {
					snapshot == null -> true
					snapshot.signature != signature -> true
					age!! > RebuildAfter.inWholeMilliseconds -> true
					!snapshot.complete && age > RetryIncompleteAfter.inWholeMilliseconds -> true
					backfill.fetched >= maxOf(5, saved.size / 10) -> true // the profile learned a lot more
					else -> false
				}
				if (due) rebuild(inputs, signature, fullRefresh = snapshot == null || age!! > RebuildAfter.inWholeMilliseconds)
			}
	}

	private suspend fun loadSaved() = loadLock.withLock {
		if (loaded) return@withLock
		loaded = true
		val saved = cache.get(FeedKey)?.let { runCatching { json.decodeFromString(FeedSnapshot.serializer(), it.body) }.getOrNull() }
		if (saved != null && _state.value == FeedState.Loading) _state.value = FeedState.Ready(saved)
	}

	/**
	 * Pull-to-refresh: a full rebuild now, with a fresh draw of library titles. Returns when the
	 * new feed is published (or the old one is kept because the build failed).
	 */
	suspend fun refreshNow() = withContext(Dispatchers.Default) {
		loadSaved()
		tracker.flush() // so cards seen just now count in this build
		val inputs = Inputs(library.observeAll().first(), tasteSettings.getGenrePreferences().toDials(), notInterested.getAll(), following.getAll())
		rebuild(inputs, signatureOf(inputs), fullRefresh = true)
	}

	/** Builds and publishes a new feed; keeps the old one if this build found nothing to show. */
	private suspend fun rebuild(inputs: Inputs, signature: String, fullRefresh: Boolean): FeedSnapshot? = buildLock.withLock {
		val snapshot = EngineLog.timed("feed build (${if (fullRefresh) "full" else "update"})") { build(inputs, signature, fullRefresh) }
		if (snapshot == null) {
			if (_state.value == FeedState.Loading) _state.value = FeedState.Unavailable
			return@withLock (_state.value as? FeedState.Ready)?.snapshot
		}
		cache.upsert(CachedResponse(FeedKey, json.encodeToString(FeedSnapshot.serializer(), snapshot), snapshot.builtAt))
		_state.value = FeedState.Ready(snapshot)
		snapshot
	}

	private suspend fun build(inputs: Inputs, signature: String, fullRefresh: Boolean): FeedSnapshot? = coroutineScope {
		val (saved, dials, hiddenRows) = inputs
		val nowMs = now()
		val libraryKeys = saved.mapTo(HashSet()) { MediaKey(it.id, it.mediaType) }
		val hidden = hiddenRows.mapTo(HashSet()) { it.key }
		// Never recommended again: treated like titles already in the library.
		val exclude = libraryKeys + hidden
		val interestRows = interest.getAll()
		val libraryTitles = Signals.weigh(saved, nowMs)
		val lookedAt = Signals.weighInterest(interestRows, exclude, nowMs)
		val titles = libraryTitles + lookedAt + Signals.weighNotInterested(hiddenRows, libraryKeys, nowMs)
		val positives = titles.filter { it.weight > 0 }
		if (positives.isEmpty()) {
			// Nothing to go on yet: no personal rows (Home shows its general rows).
			return@coroutineScope FeedSnapshot(nowMs, signature, rows = emptyList(), complete = true)
		}
		val meta = metadata.getAll().associateBy { MediaKey(it.id, it.mediaType) }
		val profile = TasteProfile.build(titles, meta).withDials(dials)

		// 1. Seeds: the latest strong library titles and the latest looked-at ones always (so what
		//    the user just did shows on the next refresh), then a weighted random draw over the rest.
		//    Cached recommendations cost nothing, so every seed with fresh ones joins; only a few new
		//    ones are fetched per build.
		val latest = positives.filter { it.fromLibrary }.sortedByDescending { it.updatedAt }.take(AlwaysSeedLatest)
		val latestLookedAt = lookedAt.filter { it.weight >= MinLookedAtSeedWeight }.sortedByDescending { it.updatedAt }.take(AlwaysSeedLookedAt)
		val order = (latest + latestLookedAt + Signals.sample(positives, positives.size)).distinctBy { it.key }
		val seedLists = ArrayList<SourcedList>()
		val toFetch = ArrayList<WeightedTitle>()
		val networkBudget = if (fullRefresh) FullRefreshFetches else UpdateFetches
		// One query for which seeds have fresh cached recommendations, not one per library title.
		val cachedSeeds = cache.keysWithPrefix(SeedPrefix, since = nowMs - SeedTtl.inWholeMilliseconds).toHashSet()
		for (seed in order) {
			if (seedLists.size + toFetch.size >= MaxSeeds) break
			val cached = if (seedKey(seed) in cachedSeeds) candidates.cached(seedKey(seed), SeedTtl) else null
			when {
				cached != null -> seedLists += SourcedList(Origin.Seed(seed), cached)
				toFetch.size < networkBudget -> toFetch += seed
			}
		}

		val fetches = toFetch.map { seed ->
			async {
				candidates.get(seedKey(seed), SeedTtl, "${seed.key.mediaType}/${seed.key.id}/recommendations", mediaType = null)
					.let { r -> (r as? Result.Success)?.let { SourcedList(Origin.Seed(seed), it.data) } }
			}
		} + tasteQueries(profile).map { q ->
			async {
				candidates.get(q.cacheKey, TasteTtl, q.path, q.mediaType, q.params)
					.let { r -> (r as? Result.Success)?.let { SourcedList(Origin.Taste(q.strength, q.label), it.data) } }
			}
		} + followQueries(inputs.followed).map { q ->
			async {
				candidates.get(q.cacheKey, FollowTtl, q.path, q.mediaType, q.params)
					.let { r -> (r as? Result.Success)?.let { SourcedList(Origin.Taste(q.strength, q.label), it.data) } }
			}
		} + exploreQueries(profile, nowMs).map { q ->
			async {
				candidates.get(q.cacheKey, q.ttl, q.path, q.mediaType, q.params)
					.let { r -> (r as? Result.Success)?.let { SourcedList(Origin.Explore(q.differentGenre), it.data) } }
			}
		}
		val fetched = fetches.awaitAll()
		val failures = fetched.count { it == null }
		val lists = seedLists + fetched.filterNotNull()
		if (lists.none { it.items.isNotEmpty() }) return@coroutineScope null // offline with nothing cached

		val fatigue = Signals.fatigue(interestRows, nowMs)
		val dates = DateMarks(Instant.fromEpochMilliseconds(nowMs))
		val ranked = EngineLog.timed("ranking ${lists.sumOf { it.items.size }} candidates from ${lists.size} lists") {
			Ranker.rank(lists, profile, exclude, dates, limit = FeedSize, penalties = fatigue)
		}
		val rows = EngineLog.timed("personal rows") {
			PersonalRows.build(ranked, lists, profile, exclude, dates, fatigue)
		}
		val seeds = seedLists.map { (it.origin as Origin.Seed).seed } + toFetch
		EngineLog.log(
			"feed: ${ranked.size} picks, ${seedLists.size} cached + ${toFetch.size} fetched seeds " +
				"(${seeds.count { !it.fromLibrary }} looked-at), profile from ${profile.learnedFrom} titles, " +
				"${lookedAt.size} looked-at titles, ${hidden.size} not interested, ${fatigue.size} faded, $failures failed requests, " +
				"scores #1 ${ranked.firstOrNull()?.score.fmt()} #10 ${ranked.getOrNull(9)?.score.fmt()} #20 ${ranked.getOrNull(19)?.score.fmt()} #60 ${ranked.lastOrNull()?.score.fmt()}"
		)
		EngineLog.log("rows: " + rows.joinToString { "${it.title} (${it.items.size})" })
		FeedSnapshot(
			builtAt = nowMs,
			signature = signature,
			rows = rows,
			complete = failures == 0
		)
	}

	/**
	 * More for "Recommended For You" past the built feed, so the full list never runs out: the same
	 * sources (the strongest library titles, the taste and follow lists, trending) one TMDB page
	 * deeper, ranked the same way, leaving out everything in [shown]. Tries a few pages on if one
	 * holds nothing new. Discover lists run hundreds of pages deep, so this keeps going for as long
	 * as anyone scrolls; [MorePicks.exhausted] only when every source is out.
	 */
	internal suspend fun morePicks(sourcePage: Int, shown: Set<MediaKey>): Result<MorePicks, NetworkError> = withContext(Dispatchers.Default) {
		val nowMs = now()
		val saved = library.observeAll().first()
		val libraryKeys = saved.mapTo(HashSet()) { MediaKey(it.id, it.mediaType) }
		val hiddenRows = notInterested.getAll()
		val interestRows = interest.getAll()
		val exclude = libraryKeys + hiddenRows.map { it.key }
		val titles = Signals.weigh(saved, nowMs) + Signals.weighInterest(interestRows, exclude, nowMs) +
			Signals.weighNotInterested(hiddenRows, libraryKeys, nowMs)
		val positives = titles.filter { it.weight > 0 }
		if (positives.isEmpty()) return@withContext Result.Success(MorePicks(emptyList(), sourcePage, exhausted = true))
		val meta = metadata.getAll().associateBy { MediaKey(it.id, it.mediaType) }
		val profile = TasteProfile.build(titles, meta).withDials(tasteSettings.getGenrePreferences().toDials())
		val seeds = positives.sortedByDescending { it.weight }.take(MoreSeeds)
		val queries = tasteQueries(profile) + followQueries(following.getAll()) + exploreQueries(profile, nowMs)
		val fatigue = Signals.fatigue(interestRows, nowMs)
		val dates = DateMarks(Instant.fromEpochMilliseconds(nowMs))

		var page = sourcePage
		repeat(MorePageTries) {
			val fetched = coroutineScope {
				seeds.map { seed ->
					async {
						candidates.get("${seedKey(seed)}@$page", SeedTtl, "${seed.key.mediaType}/${seed.key.id}/recommendations", mediaType = null, page = page)
							.let { r -> (r as? Result.Success)?.let { SourcedList(Origin.Seed(seed), it.data) } }
					}
				} + queries.map { q ->
					async {
						candidates.get("${q.cacheKey}&page=$page", q.ttl, q.path, q.mediaType, q.params, page = page)
							.let { r ->
								(r as? Result.Success)?.let {
									val origin = if (q.strength > 0) Origin.Taste(q.strength, q.label) else Origin.Explore(q.differentGenre)
									SourcedList(origin, it.data)
								}
							}
					}
				}
			}.awaitAll()
			val lists = fetched.filterNotNull()
			if (lists.isEmpty()) return@withContext Result.Error(NetworkError.NO_INTERNET)
			if (lists.all { it.items.isEmpty() }) return@withContext Result.Success(MorePicks(emptyList(), page + 1, exhausted = true))
			val ranked = Ranker.rank(lists, profile, exclude + shown, dates, limit = MorePerPage, penalties = fatigue)
			page++
			if (ranked.isNotEmpty()) {
				EngineLog.log("more picks: ${ranked.size} from source page ${page - 1}")
				return@withContext Result.Success(MorePicks(ranked.map { it.toItem() }, page, exhausted = false))
			}
		}
		Result.Success(MorePicks(emptyList(), page, exhausted = true))
	}

	private data class Query(
		val path: String,
		/** Null when each result says its own kind (trending). */
		val mediaType: String?,
		val params: Map<String, String>,
		val strength: Double,
		val label: String,
		val ttl: Duration = TasteTtl,
		/** Set on the "something different" query: the genre it's for. */
		val differentGenre: Int? = null
	) {
		val cacheKey = "list:$path?" + params.entries.sortedBy { it.key }.joinToString("&") { "${it.key}=${it.value}" }
	}

	/** Discover queries for the user's strongest genres, keywords and language, per kind they watch. */
	private fun tasteQueries(profile: TasteProfile): List<Query> {
		if (profile.learnedFrom == 0) return emptyList()
		val kinds = profile.mediaTypes.filter { it.value >= 0.25 }.keys.ifEmpty { setOf(MediaType.MOVIE) }
		val topGenres = profile.topGenres(3)
		val topKeywords = profile.topKeywords(5)
		val language = profile.topLanguages(1).firstOrNull()?.takeIf { it.first != "en" && it.second >= 0.5 }

		return kinds.flatMap { kind ->
			val votes = if (kind == MediaType.TV) 50 else 100
			val genreIds = topGenres.mapNotNull { (id, score) -> Genres.forDiscover(id, kind)?.let { it to score } }.distinctBy { it.first }
			buildList {
				if (genreIds.size >= 2) {
					val (a, b) = genreIds[0] to genreIds[1]
					add(Query(
						"discover/$kind", kind,
						mapOf("with_genres" to "${a.first},${b.first}", "sort_by" to "popularity.desc", "vote_count.gte" to "$votes"),
						strength = (a.second + b.second) / 2, label = "Matches your love of ${nameOf(a.first)} & ${nameOf(b.first)}"
					))
				}
				genreIds.firstOrNull()?.let { (id, score) ->
					add(Query(
						"discover/$kind", kind,
						mapOf("with_genres" to "$id", "sort_by" to "vote_average.desc", "vote_count.gte" to "${votes * 5}"),
						strength = score * 0.8, label = "Acclaimed ${nameOf(id)}"
					))
				}
				if (topKeywords.size >= 2) {
					add(Query(
						"discover/$kind", kind,
						mapOf("with_keywords" to topKeywords.joinToString("|") { "${it.first}" }, "sort_by" to "popularity.desc", "vote_count.gte" to "${votes / 2}"),
						strength = topKeywords.map { it.second }.average() * 0.8, label = "Matches your taste"
					))
				}
				if (language != null && genreIds.isNotEmpty()) {
					add(Query(
						"discover/$kind", kind,
						mapOf("with_original_language" to language.first, "with_genres" to "${genreIds[0].first}", "sort_by" to "popularity.desc", "vote_count.gte" to "${votes / 2}"),
						strength = language.second * 0.7, label = "Matches your taste"
					))
				}
			}
		}
	}

	/**
	 * The films of the people the user follows (the most recently followed few), as taste lists:
	 * a small boost, and "Because you follow …" as the reason when that's where a pick came from.
	 */
	private fun followQueries(followed: List<FollowedPerson>): List<Query> =
		followed.take(MaxFollowQueries).map { person ->
			Query(
				"discover/movie", MediaType.MOVIE,
				mapOf("with_people" to "${person.id}", "sort_by" to "popularity.desc", "vote_count.gte" to "50"),
				strength = FollowStrength, label = "Because you follow ${person.name}"
			)
		}

	/** Trending this week, plus acclaimed titles in a genre the user doesn't usually watch (changes daily). */
	private fun exploreQueries(profile: TasteProfile, nowMs: Long): List<Query> {
		val usual = profile.topGenres(5).map { it.first }.toSet()
		val disliked = profile.genres.filter { it.value < 0 }.keys
		val options = (Genres.all - usual - disliked).filter { Genres.forDiscover(it, MediaType.MOVIE) != null }.sorted()
		val day = nowMs / 1.days.inWholeMilliseconds
		val different = options.takeIf { it.isNotEmpty() }?.let { it[Random(day).nextInt(it.size)] }
		return buildList {
			add(Query("trending/all/week", null, emptyMap(), 0.0, "Popular right now", ttl = 12.hours))
			if (different != null) add(Query(
				"discover/movie", MediaType.MOVIE,
				mapOf("with_genres" to "$different", "sort_by" to "vote_average.desc", "vote_count.gte" to "1000"),
				0.0, "Something different", ttl = 7.days, differentGenre = different
			))
		}
	}

	private fun Double?.fmt() = this?.let { (it * 1000).toInt() / 1000.0 }?.toString() ?: "-"

	private fun nameOf(genreId: Int) = Genres.names[genreId] ?: "these"

	private fun seedKey(seed: WeightedTitle) = "$SeedPrefix${seed.key.mediaType}:${seed.key.id}"

	/**
	 * Titles to keep metadata for, most telling first: the library by signal strength, then the
	 * titles the user looked at most (capped, they matter less).
	 */
	private fun metadataOrder(saved: List<SavedMedia>, interestRows: List<TitleInterest>, hidden: List<NotInterested>): List<MediaKey> {
		val nowMs = now()
		val libraryKeys = saved.mapTo(HashSet()) { MediaKey(it.id, it.mediaType) }
		val fromLibrary = saved.sortedByDescending { abs(Signals.weightOf(it, nowMs)) }.map { MediaKey(it.id, it.mediaType) }
		val lookedAt = Signals.weighInterest(interestRows, libraryKeys, nowMs)
			.sortedByDescending { it.weight }
			.take(MaxLookedAtWithMetadata)
			.map { it.key }
		// Not-interested titles teach a little too, so they need metadata (newest first, capped).
		val notInterested = hidden.asSequence().map { it.key }.filter { it !in libraryKeys }.take(MaxNotInterestedWithMetadata).toList()
		return fromLibrary + lookedAt + notInterested
	}

	/** Changes whenever any library title's flags or rating, or a genre dial, change. Cheap: one pass, no allocation per field. */
	private fun signatureOf(inputs: Inputs): String {
		val (saved, dials, hidden) = inputs
		var hash = 17L
		saved.sortedWith(compareBy({ it.mediaType }, { it.id })).forEach {
			hash = hash * 31 + it.id
			hash = hash * 31 + it.mediaType.hashCode()
			hash = hash * 31 + (if (it.isFavorite) 1 else 0) + (if (it.isWatched) 2 else 0) + (if (it.isWatchlist) 4 else 0)
			hash = hash * 31 + (it.userRating?.times(2)?.toInt() ?: -1)
		}
		dials.entries.sortedBy { it.key }.forEach { hash = hash * 31 + it.key * 7 + it.value.code }
		hidden.sortedWith(compareBy({ it.mediaType }, { it.id })).forEach { hash = hash * 31 + it.id * 3 + it.mediaType.hashCode() }
		inputs.followed.map { it.id }.sorted().forEach { hash = hash * 31 + it * 5 }
		return "${saved.size}:${hidden.size}:${inputs.followed.size}:$hash"
	}

	/**
	 * What the engine has learned, for the Your Taste screen: the profile before the user's dials
	 * (so the screen shows what was learned, next to how it's tuned) and the titles that count most.
	 * Local only: library, metadata and interest rows, no network.
	 */
	suspend fun tasteReport(): TasteReport = withContext(Dispatchers.Default) {
		val nowMs = now()
		val saved = library.observeAll().first()
		val savedByKey = saved.associateBy { MediaKey(it.id, it.mediaType) }
		val hiddenRows = notInterested.getAll()
		val lookedAt = Signals.weighInterest(interest.getAll(), savedByKey.keys + hiddenRows.map { it.key }, nowMs)
		val libraryTitles = Signals.weigh(saved, nowMs)
		val titles = libraryTitles + lookedAt + Signals.weighNotInterested(hiddenRows, savedByKey.keys, nowMs)
		val meta = metadata.getAll().associateBy { MediaKey(it.id, it.mediaType) }
		val profile = TasteProfile.build(titles, meta)
		val counted = titles.filter { it.weight > 0 && it.key in meta }
		val total = counted.sumOf { it.weight }.takeIf { it > 0 } ?: 1.0

		val influences = counted.filter { it.fromLibrary }
			.sortedByDescending { it.weight }
			.take(TasteReport.MaxInfluences)
			.mapNotNull { title ->
				val media = savedByKey[title.key] ?: return@mapNotNull null
				TasteReport.Influence(
					id = media.id, mediaType = media.mediaType, title = media.title, posterPath = media.posterPath,
					why = whyItCounts(media), share = title.weight / total
				)
			}
		val movie = profile.mediaTypes[MediaType.MOVIE]?.coerceAtLeast(0.0) ?: 0.0
		val tv = profile.mediaTypes[MediaType.TV]?.coerceAtLeast(0.0) ?: 0.0
		TasteReport(
			learnedFrom = profile.learnedFrom,
			libraryCount = saved.size,
			genres = profile.genres.filterKeys { it in Genres.names }.mapValues { it.value },
			themes = profile.topKeywords(TasteReport.MaxThemes),
			decades = profile.decades.filterValues { it > 0 }.toList().sortedBy { it.first },
			languages = profile.topLanguages(TasteReport.MaxLanguages),
			movieShare = if (movie + tv > 0) movie / (movie + tv) else null,
			influences = influences
		)
	}

	/** The taste profile as the feed uses it (with the genre dials), for other screens (Coming Soon). Local only. */
	internal suspend fun currentProfile(): TasteProfile = withContext(Dispatchers.Default) {
		val nowMs = now()
		val saved = library.observeAll().first()
		val libraryKeys = saved.mapTo(HashSet()) { MediaKey(it.id, it.mediaType) }
		val hiddenRows = notInterested.getAll()
		val titles = Signals.weigh(saved, nowMs) +
			Signals.weighInterest(interest.getAll(), libraryKeys + hiddenRows.map { it.key }, nowMs) +
			Signals.weighNotInterested(hiddenRows, libraryKeys, nowMs)
		val meta = metadata.getAll().associateBy { MediaKey(it.id, it.mediaType) }
		TasteProfile.build(titles, meta).withDials(tasteSettings.getGenrePreferences().toDials())
	}

	private fun whyItCounts(media: SavedMedia): String = buildList {
		if (media.isFavorite) add("Favourite")
		media.userRating?.let { add("Rated ${if (it % 1f == 0f) it.toInt().toString() else it.toString()}★") }
		if (media.isWatched && media.userRating == null) add("Watched")
		if (media.isWatchlist && !media.isWatched) add("On your watchlist")
	}.joinToString(" · ")

	private companion object {
		const val FeedKey = "engine:feed"
		const val SeedPrefix = "recs:"
		/** Lets the first screen and its images load before the engine asks for anything. */
		const val StartDelayMs = 2_000L
		const val LibraryQuietMs = 1_500L
		const val FeedSize = 60
		/** Past the feed (see morePicks): library titles asked for one more page each, and titles per batch. */
		const val MoreSeeds = 10
		const val MorePerPage = 40
		const val MorePageTries = 3
		const val MaxSeeds = 40
		const val AlwaysSeedLatest = 3
		const val AlwaysSeedLookedAt = 2
		/** A single quick look (no time on the page, opened once) isn't enough to go on. */
		const val MinLookedAtSeedWeight = 0.5
		/** New seed fetches per build: more on a scheduled refresh, few after a library change. */
		const val FullRefreshFetches = 8
		const val UpdateFetches = 3
		val SeedTtl = 14.days
		val TasteTtl = 3.days
		/** A followed person's films: their newest change rarely, so a few days is fine. */
		val FollowTtl = 3.days
		const val MaxFollowQueries = 8
		/** How much a followed person's list counts, next to taste lists (0..1). */
		const val FollowStrength = 0.7
		val RebuildAfter = 6.hours
		val RetryIncompleteAfter = 5.minutes
		val CacheKeepFor = 30.days
		/** Looked-at titles with no activity this long are forgotten. */
		val InterestKeepFor = 180.days
		const val MaxLookedAtWithMetadata = 100
		const val MaxNotInterestedWithMetadata = 200
	}

	/** What a feed is built from; any change to it makes a new feed due. */
	private data class Inputs(
		val saved: List<SavedMedia>,
		val dials: Map<Int, GenreDial>,
		val hidden: List<NotInterested>,
		val followed: List<FollowedPerson> = emptyList()
	)
}
