package org.example.movique.data.models.metadata

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * What Coming Soon needs from a movie/TV details response: when it comes out, and for a show,
 * its next episode. Movies and TV name a few fields differently; both spellings are here.
 */
@Serializable
data class ScheduleResponseModel(
	@SerialName("id") val id: Int = 0,
	@SerialName("title") val title: String? = null,                   // movie
	@SerialName("name") val name: String? = null,                     // TV
	@SerialName("poster_path") val posterPath: String? = null,
	@SerialName("backdrop_path") val backdropPath: String? = null,
	@SerialName("release_date") val releaseDate: String? = null,      // movie
	/** "Released", "Post Production", "Returning Series", "Ended", "Canceled", ... */
	@SerialName("status") val status: String? = null,
	@SerialName("next_episode_to_air") val nextEpisode: Episode? = null // TV
) {
	@Serializable
	data class Episode(
		@SerialName("air_date") val airDate: String? = null,
		@SerialName("episode_number") val episodeNumber: Int = 0,
		@SerialName("season_number") val seasonNumber: Int = 0,
		@SerialName("name") val name: String? = null,
		/** "standard", "finale", "mid_season". */
		@SerialName("episode_type") val episodeType: String? = null
	)
}
