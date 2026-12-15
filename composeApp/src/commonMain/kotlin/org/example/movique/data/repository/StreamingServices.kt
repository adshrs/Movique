package org.example.movique.data.repository

import com.russhwolf.settings.ObservableSettings
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.example.movique.data.local.CachedResponse
import org.example.movique.data.local.ResponseCacheDao
import org.example.movique.data.models.providers.TitleWatchProvidersResponse
import org.example.movique.data.models.providers.WatchRegion
import org.example.movique.deviceRegion
import org.example.movique.networking.TmdbClient
import org.example.movique.util.NetworkError
import org.example.movique.util.Result
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days

/** One streaming service the user can pick ("Netflix"), as TMDB names it. */
@Serializable
data class StreamingService(val id: Int, val name: String, val logoPath: String?)

/** Where a title streams in the user's country: the services, and whether any of them are the user's. */
data class TitleAvailability(val services: List<StreamingService>, val onMine: List<StreamingService>, val link: String?)

/**
 * The user's streaming services ("My services") and their country, kept in settings (a preference,
 * like the theme, not library data). Discover filters by them, and the library can tell which
 * watchlist titles stream on them.
 */
class StreamingServices(
	private val settings: ObservableSettings,
	private val client: TmdbClient,
	private val cache: ResponseCacheDao
) {
	private val json = Json { ignoreUnknownKeys = true }

	private val _region = MutableStateFlow(settings.getStringOrNull(RegionKey) ?: deviceRegion())
	/** ISO 3166-1 country code; the device's own until the user picks another. */
	val region: StateFlow<String> = _region.asStateFlow()

	private val _selected = MutableStateFlow(
		settings.getStringOrNull(SelectedKey)?.let { runCatching { json.decodeFromString<List<StreamingService>>(it) }.getOrNull() }.orEmpty()
	)
	val selected: StateFlow<List<StreamingService>> = _selected.asStateFlow()

	/** Saved only when it differs from where the phone is, so the default follows the phone. */
	fun setRegion(code: String) {
		_region.value = code
		if (code == deviceRegion()) settings.remove(RegionKey) else settings.putString(RegionKey, code)
	}

	fun toggle(service: StreamingService) {
		val now = _selected.value
		save(if (now.any { it.id == service.id }) now.filterNot { it.id == service.id } else now + service)
	}

	fun clear() = save(emptyList())

	private fun save(list: List<StreamingService>) {
		_selected.value = list
		settings.putString(SelectedKey, json.encodeToString(list))
	}

	private val catalogues = HashMap<String, List<StreamingService>>()
	private var regionList: List<WatchRegion>? = null
	private val lock = Mutex()

	/** Every service TMDB lists in [region], movie and TV lists merged, most used there first. */
	suspend fun catalogue(region: String): Result<List<StreamingService>, NetworkError> = coroutineScope {
		lock.withLock { catalogues[region] }?.let { return@coroutineScope Result.Success(it) }
		val movie = async { client.getWatchProviders("movie", region) }
		val tv = async { client.getWatchProviders("tv", region) }
		val lists = listOf(movie.await(), tv.await())
		val ok = lists.filterIsInstance<Result.Success<org.example.movique.data.models.providers.WatchProviderListResponse>>()
		if (ok.isEmpty()) return@coroutineScope (lists.first() as? Result.Error) ?: Result.Error(NetworkError.UNKNOWN)
		val merged = ok.flatMap { it.data.results }
			.groupBy { it.providerId }
			.map { (_, same) -> same.minBy { it.displayPriorities[region] ?: it.displayPriority } }
			.sortedBy { it.displayPriorities[region] ?: it.displayPriority }
			.map { StreamingService(it.providerId, it.providerName, it.logoPath) }
		lock.withLock { catalogues[region] = merged }
		Result.Success(merged)
	}

	/** Countries TMDB has streaming data for, by name. */
	suspend fun regions(): Result<List<WatchRegion>, NetworkError> {
		regionList?.let { return Result.Success(it) }
		return when (val r = client.getWatchRegions()) {
			is Result.Success -> Result.Success(r.data.results.sortedBy { it.name }.also { regionList = it })
			is Result.Error -> r
			Result.Loading -> Result.Error(NetworkError.UNKNOWN)
		}
	}

	/**
	 * Where a title streams (subscription, free or with ads) in the user's country. Kept for a couple
	 * of days, so a watchlist filtered by "On my services" doesn't ask TMDB again on every visit.
	 */
	suspend fun availability(mediaType: String, id: Int): Result<TitleAvailability, NetworkError> {
		val key = "providers:$mediaType/$id"
		val now = Clock.System.now().toEpochMilliseconds()
		val cached = cache.get(key)?.takeIf { now - it.fetchedAt < AvailabilityTtl.inWholeMilliseconds }
			?.let { runCatching { json.decodeFromString<TitleWatchProvidersResponse>(it.body) }.getOrNull() }
		val response = cached ?: when (val r = client.getTitleWatchProviders(mediaType, id)) {
			is Result.Success -> r.data.also { cache.upsert(CachedResponse(key, json.encodeToString(it), now)) }
			is Result.Error -> return r
			Result.Loading -> return Result.Error(NetworkError.UNKNOWN)
		}
		val offers = response.results[_region.value]
		val services = offers?.let { it.flatrate + it.free + it.ads }.orEmpty()
			.distinctBy { it.providerId }
			.sortedBy { it.displayPriority }
			.map { StreamingService(it.providerId, it.providerName, it.logoPath) }
		val mine = _selected.value.map { it.id }.toSet()
		return Result.Success(TitleAvailability(services, services.filter { it.id in mine }, offers?.link))
	}

	private companion object {
		const val RegionKey = "pref_watch_region_override"
		const val SelectedKey = "pref_my_services"
		val AvailabilityTtl = 2.days
	}
}
