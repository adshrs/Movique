package org.example.movique.recommendation

/**
 * What the engine has learned about the user, for the Your Taste screen. Scores are -1..1 relative
 * to the strongest entry of each kind (1 = the strongest, below 0 = disliked).
 */
data class TasteReport(
	/** Titles (library and looked-at) that had metadata to learn from. */
	val learnedFrom: Int,
	val libraryCount: Int,
	/** Canonical genre id to score. */
	val genres: Map<Int, Double>,
	/** TMDB keyword id to score, strongest first. */
	val themes: List<Pair<Int, Double>>,
	/** Decade (1990) to score, oldest first; liked decades only. */
	val decades: List<Pair<Int, Double>>,
	/** Original-language code ("ko") to score, strongest first. */
	val languages: List<Pair<String, Double>>,
	/** 0..1 share of movies vs TV in what was learned; null when nothing was. */
	val movieShare: Double?,
	val influences: List<Influence>
) {
	/** A library title that shapes the profile, and how much of it (0..1 of the total). */
	data class Influence(
		val id: Int,
		val mediaType: String,
		val title: String,
		val posterPath: String?,
		/** "Favourite · Rated 5★". */
		val why: String,
		val share: Double
	)

	companion object {
		const val MaxInfluences = 10
		const val MaxThemes = 12
		const val MaxLanguages = 5

		/** Every genre the user can tune, with its display name. */
		val tunableGenres: List<Pair<Int, String>> get() = Genres.all.mapNotNull { id -> Genres.names[id]?.let { id to it } }
	}
}
