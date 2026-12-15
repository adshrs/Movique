package org.example.movique.networking

import org.example.movique.data.models.providers.TitleWatchProvidersResponse
import org.example.movique.data.models.providers.WatchProviderListResponse
import org.example.movique.data.models.providers.WatchRegionListResponse
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.network.sockets.ConnectTimeoutException
import io.ktor.client.network.sockets.SocketTimeoutException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.statement.HttpResponse
import io.ktor.util.network.UnresolvedAddressException
import kotlinx.coroutines.CancellationException
import kotlinx.io.IOException
import kotlinx.serialization.SerializationException
import org.example.movique.data.models.media.MovieResponseModel
import org.example.movique.data.models.collection.CollectionResponseModel
import org.example.movique.data.models.collection.MovieCollectionRef
import org.example.movique.data.models.collection.CollectionSearchResponseModel
import org.example.movique.data.models.media.TvSeriesResponseModel
import org.example.movique.data.models.mediadetails.MovieDetailsResponseModel
import org.example.movique.data.models.mediadetails.TvSeriesDetailsResponseModel
import org.example.movique.data.models.search.MultiSearchResponseModel
import org.example.movique.data.models.metadata.MetadataResponseModel
import org.example.movique.data.models.metadata.ScheduleResponseModel
import org.example.movique.data.models.person.PersonResponseModel
import org.example.movique.getTmdbApiKey
import org.example.movique.util.NetworkError
import org.example.movique.util.Result

class TmdbClient(
	private val httpClient: HttpClient,
) {
	private val apiKey = getTmdbApiKey()
	private val baseUrl = "https://api.themoviedb.org/3/"

	suspend fun getTvSeriesDetails(
		id: Int,
		append: String = "credits,videos,similar,recommendations"
	): Result<TvSeriesDetailsResponseModel, NetworkError> = get("tv/$id") {
		parameter("append_to_response", append)
		parameter("language", "en-US")
	}

	suspend fun getMovieDetails(
		id: Int,
		append: String = "credits,videos,similar,recommendations"
	): Result<MovieDetailsResponseModel, NetworkError> = get("movie/$id") {
		parameter("append_to_response", append)
		parameter("language", "en-US")
	}

	/** Genres, keywords, franchise, language, year: what the recommendation engine stores per title. */
	suspend fun getMetadata(mediaType: String, id: Int): Result<MetadataResponseModel, NetworkError> =
		get("$mediaType/$id") {
			parameter("append_to_response", "keywords")
			parameter("language", "en-US")
		}

	/** Release date, status and (for a show) the next episode: what Coming Soon shows. */
	suspend fun getSchedule(mediaType: String, id: Int): Result<ScheduleResponseModel, NetworkError> =
		get("$mediaType/$id") { parameter("language", "en-US") }

	/** A keyword's name, for keywords stored before their names were kept. */
	suspend fun getKeyword(id: Int): Result<MetadataResponseModel.Named, NetworkError> = get("keyword/$id")

	/** A franchise (TMDB collection) and its films. */
	suspend fun getCollection(id: Int): Result<CollectionResponseModel, NetworkError> =
		get("collection/$id") { parameter("language", "en-US") }

	/** Which franchise a movie belongs to, if any (the details response, read for that one field). */
	suspend fun getMovieCollection(id: Int): Result<MovieCollectionRef, NetworkError> =
		get("movie/$id") { parameter("language", "en-US") }

	/** A person (actor, director...) and every title they're credited on. */
	suspend fun getPerson(id: Int): Result<PersonResponseModel, NetworkError> =
		get("person/$id") {
			parameter("append_to_response", "combined_credits")
			parameter("language", "en-US")
		}

	/** Franchises whose name matches [query]. */
	suspend fun searchCollections(query: String, page: Int = 1): Result<CollectionSearchResponseModel, NetworkError> =
		get("search/collection") {
			parameter("query", query)
			parameter("page", page)
			parameter("include_adult", false)
			parameter("language", "en-US")
		}

	suspend fun multiSearch(query: String, page: Int = 1): Result<MultiSearchResponseModel, NetworkError> {
		if (query.isBlank()) throw IllegalArgumentException("Query cannot be blank")
		return get("search/multi") {
			parameter("query", query)
			parameter("page", page)
			parameter("include_adult", false) // Optional: Exclude adult content
			parameter("language", "en-US")
		}
	}

	suspend fun searchMovies(query: String, page: Int = 1): Result<MovieResponseModel, NetworkError> {
		if (query.isBlank()) throw IllegalArgumentException("Query cannot be blank")
		return get("search/movie") {
			parameter("query", query)
			parameter("page", page)
		}
	}

	suspend fun getTrending(
		mediaType: String,
		timeWindow: String,
		page: Int
	): Result<MultiSearchResponseModel, NetworkError> = get("trending/$mediaType/$timeWindow") {
		parameter("page", page)
	}

	/** Any TMDB list endpoint (trending, popular, now playing, top rated...) as one page of mixed results. */
	suspend fun getList(
		path: String,
		page: Int,
		params: Map<String, String> = emptyMap()
	): Result<MultiSearchResponseModel, NetworkError> = get(path) {
		parameter("language", "en-US")
		parameter("page", page)
		params.forEach { (key, value) -> parameter(key, value) }
	}

	/** The streaming services TMDB knows in [region], for movies or TV ([mediaType]). */
	suspend fun getWatchProviders(mediaType: String, region: String): Result<WatchProviderListResponse, NetworkError> =
		get("watch/providers/$mediaType") {
			parameter("language", "en-US")
			parameter("watch_region", region)
		}

	suspend fun getWatchRegions(): Result<WatchRegionListResponse, NetworkError> =
		get("watch/providers/regions") { parameter("language", "en-US") }

	/** Where one title streams, rents and sells, in every country. */
	suspend fun getTitleWatchProviders(mediaType: String, id: Int): Result<TitleWatchProvidersResponse, NetworkError> =
		get("$mediaType/$id/watch/providers")

	suspend fun getPopularTvSeries(page: Int): Result<TvSeriesResponseModel, NetworkError> = get("tv/popular") {
		parameter("language", "en-US")
		parameter("page", page)
	}

	suspend fun getPopularMovies(page: Int = 1): Result<MovieResponseModel, NetworkError> = get("movie/popular") {
		parameter("page", page)
		parameter("language", "en-US")
	}

	/**
	 * GET [path] with the API key, mapping every failure to a [NetworkError] instead of throwing:
	 * no connection, timeouts, HTTP errors and malformed responses.
	 */
	private suspend inline fun <reified T> get(
		path: String,
		crossinline block: HttpRequestBuilder.() -> Unit = {}
	): Result<T, NetworkError> {
		return try {
			val response = httpClient.get("$baseUrl$path") {
				parameter("api_key", apiKey)
				block()
			}
			when (val error = response.toNetworkError()) {
				null -> Result.Success(response.body<T>())
				else -> Result.Error(error)
			}
		} catch (e: CancellationException) {
			throw e
		} catch (e: UnresolvedAddressException) {
			Result.Error(NetworkError.NO_INTERNET)
		} catch (e: HttpRequestTimeoutException) {
			Result.Error(NetworkError.REQUEST_TIMEOUT)
		} catch (e: ConnectTimeoutException) {
			Result.Error(NetworkError.REQUEST_TIMEOUT)
		} catch (e: SocketTimeoutException) {
			Result.Error(NetworkError.REQUEST_TIMEOUT)
		} catch (e: IOException) {
			// Connection refused/reset, no network (Android), DarwinHttpRequestException (iOS).
			Result.Error(NetworkError.NO_INTERNET)
		} catch (e: SerializationException) {
			Result.Error(NetworkError.SERIALIZATION)
		} catch (e: Exception) {
			Result.Error(NetworkError.UNKNOWN)
		}
	}

	private fun HttpResponse.toNetworkError(): NetworkError? = when (status.value) {
		in 200..299 -> null
		401 -> NetworkError.UNAUTHORIZED
		408 -> NetworkError.REQUEST_TIMEOUT
		409 -> NetworkError.CONFLICT
		413 -> NetworkError.PAYLOAD_TOO_LARGE
		429 -> NetworkError.TOO_MANY_REQUESTS
		in 500..599 -> NetworkError.SERVER_ERROR
		else -> NetworkError.UNKNOWN
	}
}
