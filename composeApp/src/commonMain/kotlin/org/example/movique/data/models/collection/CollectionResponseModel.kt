package org.example.movique.data.models.collection

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** TMDB collection/{id}: a franchise and its films. */
@Serializable
data class CollectionResponseModel(
	@SerialName("id") val id: Int = 0,
	@SerialName("name") val name: String? = null,
	@SerialName("overview") val overview: String? = null,
	@SerialName("poster_path") val posterPath: String? = null,
	@SerialName("backdrop_path") val backdropPath: String? = null,
	@SerialName("parts") val parts: List<Part> = emptyList()
) {
	@Serializable
	data class Part(
		@SerialName("id") val id: Int = 0,
		@SerialName("title") val title: String? = null,
		@SerialName("overview") val overview: String? = null,
		@SerialName("poster_path") val posterPath: String? = null,
		@SerialName("backdrop_path") val backdropPath: String? = null,
		@SerialName("release_date") val releaseDate: String? = null,
		@SerialName("vote_average") val voteAverage: Double? = null,
		@SerialName("vote_count") val voteCount: Int? = null,
		@SerialName("adult") val adult: Boolean? = false
	)
}

/** TMDB search/collection: one page of franchises matching a query. */
@Serializable
data class CollectionSearchResponseModel(
	@SerialName("page") val page: Int = 1,
	@SerialName("total_pages") val totalPages: Int = 1,
	@SerialName("results") val results: List<Result> = emptyList()
) {
	@Serializable
	data class Result(
		@SerialName("id") val id: Int = 0,
		@SerialName("name") val name: String? = null,
		@SerialName("overview") val overview: String? = null,
		@SerialName("poster_path") val posterPath: String? = null,
		@SerialName("backdrop_path") val backdropPath: String? = null,
		@SerialName("adult") val adult: Boolean? = false
	)
}

/** Just the franchise a movie belongs to (movie/{id}, every other field skipped): for exploring franchises. */
@Serializable
data class MovieCollectionRef(
	@SerialName("belongs_to_collection") val collection: Ref? = null
) {
	@Serializable
	data class Ref(
		@SerialName("id") val id: Int = 0,
		@SerialName("name") val name: String? = null,
		@SerialName("poster_path") val posterPath: String? = null,
		@SerialName("backdrop_path") val backdropPath: String? = null
	)
}
