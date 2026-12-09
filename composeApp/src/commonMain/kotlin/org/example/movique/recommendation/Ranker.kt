package org.example.movique.recommendation

import org.example.movique.data.local.MediaKey
import kotlin.math.ln
import kotlin.math.sqrt
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

/** Where a candidate list came from: it decides how a title in it counts. */
internal sealed interface Origin {
	/** TMDB's recommendations for a library title ("people who liked X also liked"). */
	data class Seed(val seed: WeightedTitle) : Origin
	/** A Discover query built from the taste profile; [strength] is how central that taste is. */
	data class Taste(val strength: Double, val label: String) : Origin
	/**
	 * Popular titles outside the profile, so the feed can find new interests. [differentGenre]
	 * is set on the list of acclaimed titles from a genre the user doesn't usually watch.
	 */
	data class Explore(val differentGenre: Int? = null) : Origin
}

internal data class SourcedList(val origin: Origin, val items: List<Candidate>)

internal data class Ranked(
	val candidate: Candidate,
	val score: Double,
	/** Short "why", e.g. "Because you liked Iron Man". */
	val reason: String?,
	val isExploration: Boolean,
	/** What the score is made of, weighted, for the debug "Why this?" sheet. */
	val parts: List<Pair<String, Double>> = emptyList(),
	/** The lists that suggested it (first few) and how many there were. */
	val sources: List<String> = emptyList(),
	val sourceCount: Int = 0
)

/**
 * Scores every candidate against the taste profile, then orders the feed with variety rules:
 * at most [MaxPerFranchise] titles of one franchise, no single genre over ~35% of the row, and
 * every [ExploreEvery]th slot an exploration pick. Pure computation, no I/O: a few milliseconds
 * for thousands of candidates.
 */
internal object Ranker {
	private const val MaxPerFranchise = 2
	private const val MaxGenreShare = 0.35
	private const val ExploreEvery = 8
	private const val ExploreOffset = 5 // first exploration pick in slot 6, never the first cards
	private const val MaxSourcesKept = 6

	private fun sourceLabel(origin: Origin): String = when (origin) {
		is Origin.Seed -> when {
			origin.seed.liked -> "Liked: ${origin.seed.title}"
			origin.seed.fromLibrary -> "In your library: ${origin.seed.title}"
			else -> "Looked at: ${origin.seed.title}"
		}
		is Origin.Taste -> "Taste list: ${origin.label}"
		is Origin.Explore -> if (origin.differentGenre != null) "Something different" else "Trending"
	}

	fun rank(
		lists: List<SourcedList>,
		profile: TasteProfile,
		exclude: Set<MediaKey>,
		dates: DateMarks,
		limit: Int,
		/** Held back by this much: titles seen often and never opened (see Signals.fatigue). */
		penalties: Map<MediaKey, Double> = emptyMap(),
		/** False for a row that is one genre on purpose ("More Crime"): no genre share cap. */
		varyGenres: Boolean = true
	): List<Ranked> {
		val acc = aggregate(lists, exclude, dates)
		if (acc.isEmpty()) return emptyList()

		val maxCollab = acc.values.maxOf { it.collab }.takeIf { it > 0 } ?: 1.0
		val maxTaste = acc.values.maxOf { it.taste }.takeIf { it > 0 } ?: 1.0
		val main = ArrayList<Ranked>()
		val explore = ArrayList<Ranked>()
		for (a in acc.values) {
			val c = a.candidate
			val genres = Genres.canonical(c.genreIds)
			if (profile.blocks(genres)) continue // a genre the user set to Never
			val genreFit = profile.genreFit(genres)
			val quality = quality(c)
			val popularity = (ln(1 + c.popularity) / ln(501.0)).coerceIn(0.0, 1.0)
			val penalty = penalties[c.key] ?: 0.0
			if (a.collab == 0.0 && a.taste == 0.0) {
				// Exploration only: don't push genres the user rates low.
				if (genreFit < -0.3) continue
				val parts = listOf(
					"Rating" to 0.55 * quality, "Popularity" to 0.30 * popularity,
					"Genre fit" to 0.15 * genreFit, "Seen before" to -penalty
				)
				explore += Ranked(c, parts.sumOf { it.second }, "Popular right now", isExploration = true, parts, a.sources, a.sourceCount)
				continue
			}
			val year = c.releaseDate?.take(4)?.toIntOrNull()
			val parts = listOf(
				"Your titles" to 0.30 * sqrt(a.collab / maxCollab), // recommended for titles you like
				"Taste lists" to 0.12 * (a.taste / maxTaste),       // Discover queries from your profile
				"Genre fit" to 0.22 * genreFit,
				"Language" to 0.08 * profile.languageFit(c.originalLanguage),
				"Decade" to 0.04 * profile.decadeFit(year),
				"Rating" to 0.14 * quality,
				"Popularity" to 0.05 * popularity,
				"New release" to 0.05 * freshness(c.releaseDate, dates),
				"Seen before" to -penalty
			)
			val score = parts.sumOf { it.second }
			val seed = a.bestSeed
			val reason = when {
				seed != null && a.collab >= a.taste ->
					when {
						seed.liked -> "Because you liked ${seed.title}"
						seed.fromLibrary -> "Similar to ${seed.title}"
						else -> "Because you looked at ${seed.title}"
					}
				a.tasteLabel != null -> a.tasteLabel
				else -> null
			}
			main += Ranked(c, score, reason, isExploration = false, parts, a.sources, a.sourceCount)
		}
		main.sortByDescending { it.score }
		explore.sortByDescending { it.score }
		return diversify(main, explore, limit, varyGenres)
	}

	private class Acc(val candidate: Candidate) {
		var collab = 0.0
		var taste = 0.0
		var bestSeed: WeightedTitle? = null
		var bestSeedShare = 0.0
		var tasteLabel: String? = null
		var bestTasteShare = 0.0
		val sources = ArrayList<String>(MaxSourcesKept)
		var sourceCount = 0

		fun addSource(label: String) {
			sourceCount++
			if (sources.size < MaxSourcesKept) sources += label
		}
	}

	private fun aggregate(lists: List<SourcedList>, exclude: Set<MediaKey>, dates: DateMarks): Map<MediaKey, Acc> {
		val acc = HashMap<MediaKey, Acc>()
		for (list in lists) {
			val n = list.items.size
			list.items.forEachIndexed { index, c ->
				if (!c.isRecommendable(exclude, dates)) return@forEachIndexed
				val a = acc.getOrPut(c.key) { Acc(c) }
				val position = 1.0 - index / (n + 10.0) // higher in a list = stronger
				a.addSource(sourceLabel(list.origin))
				when (val origin = list.origin) {
					is Origin.Seed -> {
						val share = origin.seed.weight * position
						a.collab += share
						if (share > a.bestSeedShare) { a.bestSeedShare = share; a.bestSeed = origin.seed }
					}
					is Origin.Taste -> {
						val share = origin.strength * position
						a.taste += share
						if (share > a.bestTasteShare) { a.bestTasteShare = share; a.tasteLabel = origin.label }
					}
					is Origin.Explore -> Unit
				}
			}
		}
		return acc
	}

	private fun Candidate.isRecommendable(exclude: Set<MediaKey>, dates: DateMarks): Boolean {
		if (key in exclude || posterPath == null || adult) return false
		val date = releaseDate ?: return false
		if (date > dates.today) return false // not out yet: nothing to watch
		return voteCount >= 15 || date >= dates.days90Ago // brand new titles haven't had time to collect votes
	}

	/** -1..1 rating with few votes pulled toward the average (so 9.0 from 12 votes doesn't win). */
	private fun quality(c: Candidate): Double {
		val votes = c.voteCount.toDouble()
		val prior = 150.0
		val bayes = (votes * (c.voteAverage ?: 0.0) + prior * 6.6) / (votes + prior)
		return ((bayes - 6.0) / 2.0).coerceIn(-1.0, 1.0)
	}

	private fun freshness(releaseDate: String?, dates: DateMarks): Double = when {
		releaseDate == null -> 0.0
		releaseDate >= dates.days90Ago -> 1.0
		releaseDate >= dates.days365Ago -> 0.5
		else -> 0.0
	}

	private fun diversify(main: List<Ranked>, explore: List<Ranked>, limit: Int, varyGenres: Boolean): List<Ranked> {
		val result = ArrayList<Ranked>(limit)
		val franchiseCount = HashMap<String, Int>()
		val genreCount = HashMap<Int, Int>()
		val deferred = ArrayList<Ranked>()
		val exploreQueue = ArrayDeque(explore)
		var next = 0

		fun add(r: Ranked) {
			result += r
			franchiseCount[franchiseOf(r.candidate.title)] = (franchiseCount[franchiseOf(r.candidate.title)] ?: 0) + 1
			Genres.canonical(r.candidate.genreIds).firstOrNull()?.let { genreCount[it] = (genreCount[it] ?: 0) + 1 }
		}

		fun genreOf(r: Ranked) = Genres.canonical(r.candidate.genreIds).firstOrNull()
		fun franchiseFull(r: Ranked) = (franchiseCount[franchiseOf(r.candidate.title)] ?: 0) >= MaxPerFranchise
		fun genreFull(r: Ranked): Boolean {
			if (!varyGenres) return false
			val genre = genreOf(r) ?: return false
			return (genreCount[genre] ?: 0) >= maxOf(3.0, MaxGenreShare * (result.size + 1))
		}

		while (result.size < limit) {
			if (result.size % ExploreEvery == ExploreOffset && exploreQueue.isNotEmpty()) {
				add(exploreQueue.removeFirst()); continue
			}
			deferred.removeAll { franchiseFull(it) } // its franchise filled up meanwhile
			// Best first: a held-back title whose genre has room again (the cap grows with the row)
			// outscores anything still unread in main.
			var picked: Ranked? = deferred.firstOrNull { !genreFull(it) }?.also { deferred.remove(it) }
			while (picked == null && next < main.size) {
				val r = main[next++]
				when {
					franchiseFull(r) -> Unit // dropped
					genreFull(r) -> deferred += r
					else -> picked = r
				}
			}
			if (picked == null && deferred.isNotEmpty()) {
				// Every genre left is at its cap: the one shown least goes next, its best title first.
				picked = deferred.minBy { r -> genreOf(r)?.let { genreCount[it] } ?: 0 }.also { deferred.remove(it) }
			}
			when {
				picked != null -> add(picked)
				exploreQueue.isNotEmpty() -> add(exploreQueue.removeFirst())
				else -> break
			}
		}
		return result
	}

	private val sequelSuffix = Regex("""\s+(\d+|i{1,3}|iv|v|vi{1,3}|part\s+\w+)$""")

	/** "Iron Man 3" and "Iron Man 2" -> "iron man"; "Dune: Part Two" -> "dune". Good enough to cap sequels. */
	internal fun franchiseOf(title: String): String =
		title.lowercase().substringBefore(':').trim().replace(sequelSuffix, "").trim()
}

/** Dates as yyyy-MM-dd text (TMDB's format, so comparing strings compares dates). */
internal class DateMarks(now: Instant) {
	val today = now.toString().take(10)
	val days90Ago = (now - 90.days).toString().take(10)
	val days365Ago = (now - 365.days).toString().take(10)
}
