package org.example.movique.data.models.metadata

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Only the fields of a movie/TV details response (with keywords appended) that the
 * recommendation engine uses. Unknown fields are skipped by the JSON config, which keeps
 * parsing cheap. Movies and TV name a few fields differently; both spellings are here.
 */
@Serializable
data class MetadataResponseModel(
	@SerialName("id") val id: Int = 0,
	@SerialName("genres") val genres: List<IdOnly> = emptyList(),
	@SerialName("original_language") val originalLanguage: String? = null,
	@SerialName("release_date") val releaseDate: String? = null,      // movie
	@SerialName("first_air_date") val firstAirDate: String? = null,   // TV
	@SerialName("runtime") val runtime: Int? = null,                  // movie
	@SerialName("episode_run_time") val episodeRunTime: List<Int> = emptyList(), // TV (often empty now)
	@SerialName("number_of_episodes") val numberOfEpisodes: Int? = null,      // TV
	@SerialName("last_episode_to_air") val lastEpisode: Episode? = null,     // TV
	@SerialName("vote_average") val voteAverage: Double? = null,
	@SerialName("vote_count") val voteCount: Int? = null,
	@SerialName("popularity") val popularity: Double? = null,
	@SerialName("belongs_to_collection") val collection: IdOnly? = null,
	@SerialName("keywords") val keywords: Keywords? = null
) {
	@Serializable
	data class Episode(@SerialName("runtime") val runtime: Int? = null)

	@Serializable
	data class IdOnly(@SerialName("id") val id: Int = 0)

	/** Movies send keywords.keywords, TV sends keywords.results. */
	@Serializable
	data class Keywords(
		@SerialName("keywords") val keywords: List<Named> = emptyList(),
		@SerialName("results") val results: List<Named> = emptyList()
	)

	@Serializable
	data class Named(@SerialName("id") val id: Int = 0, @SerialName("name") val name: String = "")
}
