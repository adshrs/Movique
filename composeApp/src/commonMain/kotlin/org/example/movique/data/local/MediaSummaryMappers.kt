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
