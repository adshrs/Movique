package org.example.movique.recommendation

import org.example.movique.data.local.GenreDial
import org.example.movique.data.local.MediaKey
import org.example.movique.data.local.MediaMetadata
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * What the user likes, summed over the whole library: every title adds its weight to its genres,
 * keywords, language, decade and kind (movie/TV). Each map is scaled so its strongest entry is 1
 * (dislikes go negative), which makes scores comparable however big the library is.
 *
 * Building it is a single pass over the library: about a millisecond for thousands of titles.
 */
internal class TasteProfile(
	val genres: Map<Int, Double>,
	val keywords: Map<Int, Double>,
	val languages: Map<String, Double>,
	val decades: Map<Int, Double>,
	val mediaTypes: Map<String, Double>,
	/** Library titles that had metadata to learn from. */
	val learnedFrom: Int,
	/** Genres set to Never on the Your Taste screen: titles in them are never recommended. */
	val blockedGenres: Set<Int> = emptySet()
) {
	/** True when any of a title's (canonical) genres is set to Never. */
	fun blocks(canonicalGenres: List<Int>): Boolean = blockedGenres.isNotEmpty() && canonicalGenres.any { it in blockedGenres }

	/**
	 * This profile with the user's genre dials applied on top of what was learned. More lifts a
	 * genre near the top (a bit more the more it's already liked), Less turns it into a mild
	 * dislike, Never a full one, and also blocks it outright.
	 */
	fun withDials(dials: Map<Int, GenreDial>): TasteProfile {
		if (dials.isEmpty()) return this
		val tuned = HashMap(genres)
		dials.forEach { (id, dial) ->
			val learned = genres[id] ?: 0.0
			when (dial) {
				GenreDial.MORE -> tuned[id] = 0.85 + 0.3 * learned.coerceAtLeast(0.0)
				GenreDial.LESS -> tuned[id] = -0.5 + 0.5 * learned.coerceAtMost(0.0)
				GenreDial.NEVER -> tuned[id] = -1.0
				GenreDial.NORMAL -> Unit
			}
		}
		val blocked = dials.filterValues { it == GenreDial.NEVER }.keys
		return TasteProfile(tuned, keywords, languages, decades, mediaTypes, learnedFrom, blockedGenres + blocked)
	}

	/** -1..1: how well a set of (canonical) genres fits. Averaged, so a title with many genres isn't favoured. */
	fun genreFit(canonicalGenres: List<Int>): Double {
		if (canonicalGenres.isEmpty()) return 0.0
		return (canonicalGenres.sumOf { genres[it] ?: 0.0 } / sqrt(canonicalGenres.size.toDouble())).coerceIn(-1.0, 1.0)
	}

	fun languageFit(language: String?): Double = language?.let { languages[it] } ?: 0.0

	fun decadeFit(year: Int?): Double = year?.let { decades[it / 10 * 10] } ?: 0.0

	/** Strongest liked entries first. */
	fun topGenres(count: Int): List<Pair<Int, Double>> = genres.top(count)
	fun topKeywords(count: Int): List<Pair<Int, Double>> = keywords.top(count)
	fun topLanguages(count: Int): List<Pair<String, Double>> = languages.top(count)

	companion object {
		fun build(titles: List<WeightedTitle>, metadata: Map<MediaKey, MediaMetadata>): TasteProfile {
			val genres = HashMap<Int, Double>()
			val keywords = HashMap<Int, Double>()
			val languages = HashMap<String, Double>()
			val decades = HashMap<Int, Double>()
			val mediaTypes = HashMap<String, Double>()
			var learnedFrom = 0

			for (title in titles) {
				val meta = metadata[title.key] ?: continue
				learnedFrom++
				val w = title.weight
				val titleGenres = Genres.canonical(meta.genres)
				// Spread over the title's genres/keywords so a title with many doesn't count extra.
				if (titleGenres.isNotEmpty()) {
					val share = w / sqrt(titleGenres.size.toDouble())
					titleGenres.forEach { genres[it] = (genres[it] ?: 0.0) + share }
				}
				val titleKeywords = meta.keywords
				if (titleKeywords.isNotEmpty()) {
					val share = w / sqrt(titleKeywords.size.toDouble())
					titleKeywords.forEach { keywords[it] = (keywords[it] ?: 0.0) + share }
				}
				meta.originalLanguage?.let { languages[it] = (languages[it] ?: 0.0) + w }
				meta.year?.let { decades[it / 10 * 10] = (decades[it / 10 * 10] ?: 0.0) + w }
				mediaTypes[meta.mediaType] = (mediaTypes[meta.mediaType] ?: 0.0) + w
			}
			return TasteProfile(
				genres.normalized(), keywords.normalized(), languages.normalized(),
				decades.normalized(), mediaTypes.normalized(), learnedFrom
			)
		}

		val Empty = TasteProfile(emptyMap(), emptyMap(), emptyMap(), emptyMap(), emptyMap(), 0)

		private fun <K> Map<K, Double>.normalized(): Map<K, Double> {
			val scale = values.maxOfOrNull { abs(it) }?.takeIf { it > 0 } ?: return this
			return mapValues { it.value / scale }
		}

		private fun <K> Map<K, Double>.top(count: Int): List<Pair<K, Double>> =
			entries.filter { it.value > 0 }.sortedByDescending { it.value }.take(count).map { it.key to it.value }
	}
}
