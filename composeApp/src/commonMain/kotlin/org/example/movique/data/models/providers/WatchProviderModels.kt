package org.example.movique.data.models.providers

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** TMDB's streaming services for a region (`watch/providers/movie`, `watch/providers/tv`). */
@Serializable
data class WatchProviderListResponse(
	@SerialName("results") val results: List<WatchProvider> = emptyList()
)

@Serializable
data class WatchProvider(
	@SerialName("provider_id") val providerId: Int = 0,
	@SerialName("provider_name") val providerName: String = "",
	@SerialName("logo_path") val logoPath: String? = null,
	@SerialName("display_priority") val displayPriority: Int = Int.MAX_VALUE,
	@SerialName("display_priorities") val displayPriorities: Map<String, Int> = emptyMap()
)

/** The countries TMDB has streaming data for (`watch/providers/regions`). */
@Serializable
data class WatchRegionListResponse(
	@SerialName("results") val results: List<WatchRegion> = emptyList()
)

@Serializable
data class WatchRegion(
	@SerialName("iso_3166_1") val code: String = "",
	@SerialName("english_name") val name: String = ""
)

/** Where one title streams, per country (`movie/{id}/watch/providers`). */
@Serializable
data class TitleWatchProvidersResponse(
	@SerialName("results") val results: Map<String, RegionOffers> = emptyMap()
)

@Serializable
data class RegionOffers(
	@SerialName("link") val link: String? = null,
	@SerialName("flatrate") val flatrate: List<WatchProvider> = emptyList(),
	@SerialName("free") val free: List<WatchProvider> = emptyList(),
	@SerialName("ads") val ads: List<WatchProvider> = emptyList(),
	@SerialName("rent") val rent: List<WatchProvider> = emptyList(),
	@SerialName("buy") val buy: List<WatchProvider> = emptyList()
)
