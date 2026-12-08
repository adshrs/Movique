package org.example.movique.recommendation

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
	val learnedFrom: Int
) {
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
