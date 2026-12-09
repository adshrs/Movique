package org.example.movique.recommendation

import org.example.movique.data.local.MediaKey
import org.example.movique.data.local.NotInterested
import org.example.movique.data.local.SavedMedia
import org.example.movique.data.local.TitleInterest
import kotlin.math.min
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.pow
import kotlin.random.Random

/**
 * A title with how much it says about the user's taste; negative = they disliked it. Either in
 * the library ([fromLibrary]) or one they only looked at (opened its details).
 */
internal data class WeightedTitle(
	val key: MediaKey,
	val title: String,
	val updatedAt: Long,
	val weight: Double,
	val fromLibrary: Boolean = true,
	/** A favourite or rated 4★+: enough to say "because you liked it". */
	val liked: Boolean = false
)

/**
 * Turns library state into taste weights. Stronger signals count more (favourite > high rating >
 * watchlist > plain watched), a low rating counts against, and everything fades with time so the
 * profile follows changing taste. Favourites never fade below a floor: they stay favourites.
 */
internal object Signals {
	private const val HalfLifeDays = 120.0
	private const val DayMs = 86_400_000.0
	private const val InterestHalfLifeDays = 30.0
	private const val MaxInterestWeight = 1.5
	private const val MinInterestWeight = 0.05
	// A 60-card feed spans only ~0.1 of score (e.g. #1 0.69, #20 0.63, #60 0.59), so these are
	// small: seen once today ≈ 20 places back; seen 3+ times, never opened ≈ out of the feed.
	private const val SeenPenalty = 0.035
	private const val SeenTodayPenalty = 0.03
	private const val OpenedPenalty = 0.04
	/** A low rating is -2.5; Not interested is a gentle nudge. */
	private const val NotInterestedWeight = -0.8

	/**
	 * Titles marked Not interested: a mild dislike, so similar titles drop a little. Much weaker
	 * than a low rating (it may only mean "not now" or "seen elsewhere"), and it fades, but never
	 * to nothing while the title stays on the list. Titles also in the library are skipped: what
	 * the user did with them there says more.
	 */
	fun weighNotInterested(rows: List<NotInterested>, libraryKeys: Set<MediaKey>, now: Long): List<WeightedTitle> =
		rows.mapNotNull { row ->
			if (row.key in libraryKeys) return@mapNotNull null
			val ageDays = (now - row.markedAt).coerceAtLeast(0) / DayMs
			val weight = NotInterestedWeight * max(0.5.pow(ageDays / HalfLifeDays), 0.4)
			WeightedTitle(row.key, row.title, row.markedAt, weight, fromLibrary = false)
		}

	fun weigh(library: List<SavedMedia>, now: Long): List<WeightedTitle> =
		library.mapNotNull { media ->
			weightOf(media, now).takeIf { it != 0.0 }?.let {
				WeightedTitle(
					MediaKey(media.id, media.mediaType), media.title, media.updatedAt, it,
					liked = media.isFavorite || (media.userRating ?: 0f) >= 4f
				)
			}
		}

	/**
	 * Titles the user opened but didn't save: a weak, quickly fading signal ("looked at" is far
	 * less than "liked"). Opening more than once and staying a while count more. Titles already in
	 * the library are skipped; their library state says more.
	 */
	fun weighInterest(interest: List<TitleInterest>, libraryKeys: Set<MediaKey>, now: Long): List<WeightedTitle> =
		interest.mapNotNull { i ->
			val key = MediaKey(i.id, i.mediaType)
			if (i.opens == 0 || key in libraryKeys) return@mapNotNull null
			val dwell = when {
				i.dwellMs >= 60_000 -> 0.8
				i.dwellMs >= 20_000 -> 0.4
				else -> 0.0
			}
			val base = min(0.4 * min(i.opens, 3) + dwell, MaxInterestWeight)
			val ageDays = (now - i.lastOpenAt).coerceAtLeast(0) / DayMs
			val weight = base * 0.5.pow(ageDays / InterestHalfLifeDays)
			if (weight < MinInterestWeight) null
			else WeightedTitle(key, i.title, i.lastOpenAt, weight, fromLibrary = false)
		}

	/**
	 * How much to hold back a recommended title the user has already met, so a refresh brings
	 * new titles forward:
	 * - seen and never opened: a little more each time it's seen (up to a cap), plus more if it
	 *   was on screen today, so it steps aside for a while but can come back later;
	 * - opened: a small fixed amount. They know it now; it can stay, just not up front.
	 * Titles in the library never reach the ranking, so they aren't here.
	 */
	fun fatigue(interest: List<TitleInterest>, now: Long): Map<MediaKey, Double> =
		interest.asSequence()
			.filter { it.opens > 0 || it.impressions > 0 }
			.associate { i ->
				val penalty = if (i.opens > 0) OpenedPenalty else {
					val today = if (now - i.lastImpressionAt < DayMs) SeenTodayPenalty else 0.0
					SeenPenalty * min(i.impressions, 6) + today
				}
				MediaKey(i.id, i.mediaType) to penalty
			}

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
