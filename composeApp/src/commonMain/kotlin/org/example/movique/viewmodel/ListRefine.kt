package org.example.movique.viewmodel

import org.example.movique.data.local.MediaSummary
import org.example.movique.data.repository.AnimeMode
import org.example.movique.data.repository.DiscoverKind
import org.example.movique.data.repository.isAnime
import org.example.movique.recommendation.Genres

/** How a "View more" list TMDB can't sort is ordered: its own order, or by what its titles say. */
enum class ListSort(val label: String) {
	DEFAULT("List order"), RATING("Rating"), NEWEST("Newest"), OLDEST("Oldest"), TITLE("Title A–Z")
}

/**
 * Sort and filters for a "View more" list that TMDB can't filter itself (Trending, Recommended, Similar...):
 * they narrow the titles as they load, and the list loads on until enough match. Genres are
 * canonical ids, all of which must match.
 */
data class ListRefine(
	val kind: DiscoverKind = DiscoverKind.ALL,
	val genres: Set<Int> = emptySet(),
	val anime: AnimeMode = AnimeMode.ANY,
	/** TMDB rating floor (7 for "7+"). */
	val minRating: Int? = null,
	/** First year of a decade (1990), or null for any. */
	val decade: Int? = null,
	/** Original language (ISO 639-1). */
	val language: String? = null,
	val hideWatched: Boolean = false,
	/** Applies to the titles loaded so far; more fall into place as they load. */
	val sort: ListSort = ListSort.DEFAULT
) {
	val isDefault: Boolean get() = this == ListRefine()
	/** Filters set (the sort aside), for the button's badge. */
	val count: Int
		get() = listOf(kind != DiscoverKind.ALL, genres.isNotEmpty(), anime != AnimeMode.ANY, minRating != null, decade != null, language != null, hideWatched)
			.count { it }
}

/** What the loaded titles offer, for the sheet's chips (most common first). */
data class RefineOptions(
	/** False when the list's titles don't say their genres and language (those chips are left out). */
	val hasDetails: Boolean = false,
	val genres: List<Int> = emptyList(),
	val decades: List<Int> = emptyList(),
	val languages: List<String> = emptyList(),
	val hasAnime: Boolean = false
)

private fun MediaSummary.decade(): Int? = releaseDate?.take(4)?.toIntOrNull()?.let { it / 10 * 10 }

private fun MediaSummary.canonicalGenres(): List<Int> = Genres.canonical(genreIds)

/** [items] that pass [refine]. [watched]: the user's watched titles, as (type, id). */
fun refineItems(items: List<MediaSummary>, refine: ListRefine, watched: Set<Pair<String, Int>>): List<MediaSummary> {
	if (refine.isDefault) return items
	val kept = if (refine.count == 0) items else items.filter { item ->
		val genres = item.canonicalGenres()
		(refine.kind == DiscoverKind.ALL || item.mediaType in refine.kind.types) &&
			(refine.genres.isEmpty() || genres.containsAll(refine.genres)) &&
			when (refine.anime) {
				AnimeMode.ANY -> true
				AnimeMode.ONLY -> isAnime(genres, item.originalLanguage)
				AnimeMode.HIDE -> !isAnime(genres, item.originalLanguage)
			} &&
			(refine.minRating == null || (item.voteAverage ?: 0.0) >= refine.minRating) &&
			(refine.decade == null || item.decade() == refine.decade) &&
			(refine.language == null || item.originalLanguage == refine.language) &&
			(!refine.hideWatched || (item.mediaType to item.id) !in watched)
	}
	return when (refine.sort) {
		ListSort.DEFAULT -> kept
		ListSort.RATING -> kept.sortedByDescending { it.voteAverage ?: 0.0 }
		ListSort.NEWEST -> kept.sortedByDescending { it.releaseDate.orEmpty() }
		// Undated titles last, not first.
		ListSort.OLDEST -> kept.sortedBy { it.releaseDate?.takeIf { d -> d.isNotBlank() } ?: "9999" }
		ListSort.TITLE -> kept.sortedBy { it.title.lowercase() }
	}
}

/** The chips worth offering for [items]: only what the loaded titles have. */
fun refineOptions(items: List<MediaSummary>): RefineOptions {
	val detailed = items.filter { it.genreIds.isNotEmpty() }
	fun <T> List<T>.byCount() = groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.map { it.key }
	return RefineOptions(
		hasDetails = detailed.isNotEmpty(),
		genres = detailed.flatMap { it.canonicalGenres() }.filter { it in Genres.names }.byCount(),
		decades = items.mapNotNull { it.decade() }.distinct().sortedDescending(),
		languages = detailed.mapNotNull { it.originalLanguage }.byCount(),
		hasAnime = detailed.any { isAnime(it.canonicalGenres(), it.originalLanguage) }
	)
}
