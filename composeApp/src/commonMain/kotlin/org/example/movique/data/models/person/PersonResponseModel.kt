package org.example.movique.data.models.person

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** TMDB person/{id} with combined_credits appended: who they are and everything they're credited on. */
@Serializable
data class PersonResponseModel(
	@SerialName("id") val id: Int = 0,
	@SerialName("name") val name: String? = null,
	@SerialName("biography") val biography: String? = null,
	@SerialName("birthday") val birthday: String? = null,
	@SerialName("deathday") val deathday: String? = null,
	@SerialName("place_of_birth") val placeOfBirth: String? = null,
	@SerialName("profile_path") val profilePath: String? = null,
	@SerialName("known_for_department") val knownForDepartment: String? = null,
	@SerialName("adult") val adult: Boolean? = false,
	@SerialName("combined_credits") val credits: Credits = Credits()
) {
	@Serializable
	data class Credits(
		@SerialName("cast") val cast: List<Credit> = emptyList(),
		@SerialName("crew") val crew: List<Credit> = emptyList()
	)

	/** One title they're credited on: as cast ([character]) or crew ([job]). */
	@Serializable
	data class Credit(
		@SerialName("id") val id: Int = 0,
		@SerialName("media_type") val mediaType: String? = null,
		@SerialName("title") val title: String? = null,
		@SerialName("name") val name: String? = null,
		@SerialName("poster_path") val posterPath: String? = null,
		@SerialName("backdrop_path") val backdropPath: String? = null,
		@SerialName("overview") val overview: String? = null,
		@SerialName("release_date") val releaseDate: String? = null,
		@SerialName("first_air_date") val firstAirDate: String? = null,
		@SerialName("vote_average") val voteAverage: Double? = null,
		@SerialName("vote_count") val voteCount: Int? = null,
		@SerialName("popularity") val popularity: Double? = null,
		@SerialName("genre_ids") val genreIds: List<Int> = emptyList(),
		@SerialName("character") val character: String? = null,
		@SerialName("job") val job: String? = null,
		@SerialName("episode_count") val episodeCount: Int? = null,
		@SerialName("adult") val adult: Boolean? = false
	) {
		val displayTitle: String? get() = title ?: name
		val date: String? get() = (releaseDate ?: firstAirDate)?.takeIf { it.isNotBlank() }
	}
}
