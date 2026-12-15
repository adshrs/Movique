package org.example.movique.data.local

import org.example.movique.data.models.mediadetails.MovieDetailsResponseModel
import org.example.movique.data.models.mediadetails.TvSeriesDetailsResponseModel

// TMDB sends "" for missing strings in some responses; store null instead.
private fun String?.orNullIfBlank() = this?.takeIf { it.isNotBlank() }

fun MovieDetailsResponseModel.toMediaSummary(): MediaSummary? = id?.takeIf { it > 0 }?.let {
	MediaSummary(
		id = it,
		mediaType = MediaType.MOVIE,
		title = title.orNullIfBlank() ?: "Untitled",
		posterPath = posterPath.orNullIfBlank(),
		backdropPath = backdropPath.orNullIfBlank(),
		overview = overview.orNullIfBlank(),
		releaseDate = releaseDate.orNullIfBlank(),
		voteAverage = voteAverage
	)
}

fun TvSeriesDetailsResponseModel.toMediaSummary(): MediaSummary? = id?.takeIf { it > 0 }?.let {
	MediaSummary(
		id = it,
		mediaType = MediaType.TV,
		title = name.orNullIfBlank() ?: "Untitled",
		posterPath = posterPath.orNullIfBlank(),
		backdropPath = backdropPath.orNullIfBlank(),
		overview = overview.orNullIfBlank(),
		releaseDate = firstAirDate.orNullIfBlank(),
		voteAverage = voteAverage
	)
}

/** Summary from the fields a list card has (title may be missing in some TMDB lists). */
fun mediaSummaryOf(
	id: Int?,
	mediaType: String?,
	title: String?,
	posterPath: String?,
	backdropPath: String?,
	overview: String?,
	releaseDate: String?,
	voteAverage: Double?,
	genreIds: List<Int>? = null,
	originalLanguage: String? = null
): MediaSummary? = id?.takeIf { it > 0 }?.let {
	MediaSummary(
		id = it,
		mediaType = if (mediaType == MediaType.TV) MediaType.TV else MediaType.MOVIE,
		title = title.orNullIfBlank() ?: "Untitled",
		posterPath = posterPath.orNullIfBlank(),
		backdropPath = backdropPath.orNullIfBlank(),
		overview = overview.orNullIfBlank(),
		releaseDate = releaseDate.orNullIfBlank(),
		voteAverage = voteAverage,
		genreIds = genreIds.orEmpty(),
		originalLanguage = originalLanguage.orNullIfBlank()
	)
}
