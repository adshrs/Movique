package org.example.movique.recommendation

import org.example.movique.data.local.MediaKey
import kotlin.random.Random

/**
 * Turns one build's candidate lists into Home's personal rows:
 * - Recommended For You: the main ranked feed;
 * - Because You Liked X (two): recommendations for a favourite or highly rated title, drawn by
 *   weight so different titles get their turn;
 * - More [genre] For You: one of the user's top genres, drawn by how much they watch it;
 * - Something Different: acclaimed titles in a genre they don't usually watch.
 *
 * A row never repeats a title from the cards another row shows on Home (its first [Preview]),
 * and a row with too few titles is left out. Pure computation on lists already fetched.
 */
internal object PersonalRows {
	/** Cards a Home row shows; must match HomeSection's MaxRowItems. */
	const val Preview = 20
	private const val RowSize = 40
	private const val MinRowSize = 8

	fun build(
		topPicks: List<Ranked>,
		lists: List<SourcedList>,
		profile: TasteProfile,
		libraryKeys: Set<MediaKey>,
		dates: DateMarks,
		penalties: Map<MediaKey, Double>,
		random: Random = Random.Default
	): List<FeedRow> {
		val rows = ArrayList<FeedRow>()
		val onHome = HashSet<MediaKey>()

		fun add(id: String, title: String, screenTitle: String, items: List<Ranked>, minSize: Int = MinRowSize): Boolean {
			if (items.size < minSize) return false
			rows += FeedRow(id, title, items.map { it.toItem() }, screenTitle)
			items.take(Preview).forEach { onHome += it.candidate.key }
			return true
		}
		fun rank(from: List<SourcedList>, varyGenres: Boolean = true) =
			Ranker.rank(from, profile, libraryKeys + onHome, dates, RowSize, penalties, varyGenres)

		add(FeedRows.TopPicks, "Recommended - For You", "Recommended For You", topPicks, minSize = 1)

		// Because you liked X: favourites and 4★+ titles whose recommendations are at hand.
		val likedLists = lists.filter { (it.origin as? Origin.Seed)?.seed?.liked == true }
			.associateBy { (it.origin as Origin.Seed).seed }
		val becauseIds = listOf(FeedRows.Because1, FeedRows.Because2)
		val franchisesUsed = HashSet<String>()
		var made = 0
		for (seed in Signals.sample(likedLists.keys.toList(), likedLists.size, random)) {
			if (made == becauseIds.size) break
			val franchise = Ranker.franchiseOf(seed.title)
			if (franchise in franchisesUsed) continue // not two rows for two Avengers films
			val items = rank(listOf(likedLists.getValue(seed)))
			if (add(becauseIds[made], "Because You Liked - ${seed.title}", "Because You Liked ${seed.title}", items)) {
				made++
				franchisesUsed += franchise
			}
		}

		// More of a top genre: every candidate in that genre, whatever list it came from.
		pickWeighted(profile.topGenres(3), random)?.let { genre ->
			val name = Genres.names[genre] ?: return@let
			val inGenre = lists.map { list -> list.copy(items = list.items.filter { genre in Genres.canonical(it.genreIds) }) }
			add(FeedRows.MoreGenre, "More $name - For You", "More $name For You", rank(inGenre, varyGenres = false))
		}

		// Something different: the acclaimed list from a genre outside the usual.
		lists.firstOrNull { (it.origin as? Origin.Explore)?.differentGenre != null }?.let { list ->
			val name = Genres.names[(list.origin as Origin.Explore).differentGenre] ?: return@let
			val items = rank(listOf(list)).map { it.copy(reason = "Something different: $name") }
			add(FeedRows.Different, "Something Different - $name", "Something Different: $name", items)
		}
		return rows
	}

	/** One of [options] at random, more likely the higher its weight. */
	private fun pickWeighted(options: List<Pair<Int, Double>>, random: Random): Int? {
		if (options.isEmpty()) return null
		var left = random.nextDouble() * options.sumOf { it.second }
		for ((id, weight) in options) {
			left -= weight
			if (left <= 0) return id
		}
		return options.last().first
	}
}
