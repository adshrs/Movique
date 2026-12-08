package org.example.movique.recommendation

import org.example.movique.data.local.MediaKey
import org.example.movique.data.local.SavedMedia
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.pow
import kotlin.random.Random

/** A library title with how much it says about the user's taste; negative = they disliked it. */
internal data class WeightedTitle(val media: SavedMedia, val weight: Double) {
	val key get() = MediaKey(media.id, media.mediaType)
}

/**
 * Turns library state into taste weights. Stronger signals count more (favourite > high rating >
 * watchlist > plain watched), a low rating counts against, and everything fades with time so the
 * profile follows changing taste. Favourites never fade below a floor: they stay favourites.
 */
internal object Signals {
	private const val HalfLifeDays = 120.0
	private const val DayMs = 86_400_000.0

	fun weigh(library: List<SavedMedia>, now: Long): List<WeightedTitle> =
		library.mapNotNull { media -> weightOf(media, now).takeIf { it != 0.0 }?.let { WeightedTitle(media, it) } }

	fun weightOf(media: SavedMedia, now: Long): Double {
		var base = 0.0
		if (media.isFavorite) base += 3.0
		media.userRating?.let { rating ->
			base += when {
				rating >= 4.5f -> 2.5
				rating >= 4f -> 2.0
				rating >= 3.5f -> 1.0
				rating >= 3f -> 0.3
				else -> -2.5 // 2.5★ or lower: steer away from titles like this
			}
		}
		if (media.isWatchlist) base += 1.5
		// Watched with no other signal: they chose it, but we don't know whether they liked it.
		if (media.isWatched && !media.isFavorite && media.userRating == null) base += 0.8
		if (base == 0.0) return 0.0

		val ageDays = (now - media.updatedAt).coerceAtLeast(0) / DayMs
		val decay = 0.5.pow(ageDays / HalfLifeDays)
		val floor = if (media.isFavorite) 0.4 else 0.15
		return base * max(decay, floor)
	}

	/**
	 * [count] titles drawn at random, more likely the stronger they are (weighted sampling without
	 * replacement). Different builds draw different titles, so over a few sessions every part of a
	 * big library gets its turn, while strong titles still come up most.
	 */
	fun sample(titles: List<WeightedTitle>, count: Int, random: Random = Random.Default): List<WeightedTitle> =
		titles.filter { it.weight > 0 }
			.map { it to ln(random.nextDouble().coerceAtLeast(1e-12)) / it.weight } // Efraimidis–Spirakis key
			.sortedByDescending { it.second }
			.take(count)
			.map { it.first }
}
