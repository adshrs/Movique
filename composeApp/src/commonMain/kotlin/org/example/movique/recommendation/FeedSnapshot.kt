package org.example.movique.recommendation

import kotlinx.serialization.Serializable
import org.example.movique.data.local.MediaSummary

/**
 * A finished set of personal rows, saved in the database so Home shows it instantly (and
 * offline) on the next launch. Rebuilt in the background; the old one stays until the new is ready.
 */
@Serializable
data class FeedSnapshot(
	val builtAt: Long,
	/** Library state it was built from; a different library means it's due a rebuild. */
	val signature: String,
	val rows: List<FeedRow>,
	/** False when some sources failed (offline, TMDB down): rebuilt at the next chance. */
	val complete: Boolean
) {
	fun row(id: String): FeedRow? = rows.firstOrNull { it.id == id }
}

/**
 * One personal row. [title] is the Home section title ("Because You Liked - Dune"),
 * [screenTitle] the "View more" top bar title.
 */
@Serializable
data class FeedRow(val id: String, val title: String, val items: List<FeedItem>, val screenTitle: String? = null)

@Serializable
data class FeedItem(
	val id: Int,
	val mediaType: String,
	val title: String,
	val posterPath: String?,
	val backdropPath: String?,
	val overview: String?,
	val releaseDate: String?,
	val voteAverage: Double?,
	/** Why it's here ("Because you liked Iron Man"); for the debug sheet and future labels. */
	val reason: String?,
	/** How it was scored; shown by the debug "Why this?" sheet. */
	val why: WhyThis? = null,
	/** For the "View more" filters. (Defaults: snapshots saved before these existed.) */
	val genreIds: List<Int> = emptyList(),
	val originalLanguage: String? = null
) {
	fun toSummary() = MediaSummary(id, mediaType, title, posterPath, backdropPath, overview, releaseDate, voteAverage, genreIds, originalLanguage)
}

internal fun Ranked.toItem() = FeedItem(
	id = candidate.id,
	mediaType = candidate.mediaType,
	title = candidate.title,
	posterPath = candidate.posterPath,
	backdropPath = candidate.backdropPath,
	overview = candidate.overview,
	releaseDate = candidate.releaseDate,
	voteAverage = candidate.voteAverage,
	genreIds = candidate.genreIds,
	originalLanguage = candidate.originalLanguage,
	reason = reason,
	why = WhyThis(
		score = score,
		parts = parts.map { (label, value) -> WhyPart(label, value) },
		sources = sources,
		sourceCount = sourceCount,
		exploration = isExploration
	)
)

/** A pick's score, part by part, and the lists that suggested it. Debug only. */
@Serializable
data class WhyThis(
	val score: Double,
	val parts: List<WhyPart>,
	val sources: List<String>,
	val sourceCount: Int,
	val exploration: Boolean
)

@Serializable
data class WhyPart(val label: String, val value: Double)

/** Row ids, also used by Home and "View more". */
object FeedRows {
	const val TopPicks = "top_picks"
	const val Because1 = "because_1"
	const val Because2 = "because_2"
	const val MoreGenre = "more_genre"
	const val Different = "different"
}
