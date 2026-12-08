package org.example.movique.recommendation

import org.example.movique.data.local.MediaKey
import org.example.movique.data.local.MediaMetadata
import org.example.movique.data.local.MediaType
import org.example.movique.data.local.SavedMedia
import org.example.movique.data.local.TitleInterest
import org.example.movique.data.local.toIdText
import kotlin.time.Instant

/** Sample data for the engine tests. All dates are relative to [Now]. */
internal object TestData {
	const val DayMs = 86_400_000L
	/** 2026-06-01T00:00:00Z */
	const val Now = 1_780_272_000_000L
	val dates = DateMarks(Instant.fromEpochMilliseconds(Now))

	// Canonical genre ids (see Genres).
	const val Action = 28
	const val Crime = 80
	const val Drama = 18
	const val Comedy = 35
	const val SciFi = 878
	const val Horror = 27

	fun saved(
		id: Int,
		favorite: Boolean = false,
		watched: Boolean = false,
		watchlist: Boolean = false,
		rating: Float? = null,
		daysAgo: Int = 0,
		mediaType: String = MediaType.MOVIE,
		title: String = "Saved $id"
	) = SavedMedia(
		id = id, mediaType = mediaType, title = title, posterPath = "/p$id.jpg", backdropPath = null,
		overview = null, releaseDate = "2010-01-01", voteAverage = 7.0,
		isFavorite = favorite, isWatched = watched, isWatchlist = watchlist, userRating = rating,
		updatedAt = Now - daysAgo * DayMs
	)

	fun candidate(
		id: Int,
		// No trailing number: "Film 3" would read as a sequel of "Film 2" (one franchise, capped at 2).
		title: String = "Film-$id",
		genres: List<Int> = listOf(Drama),
		votes: Int = 2_000,
		rating: Double = 7.5,
		popularity: Double = 50.0,
		releaseDate: String? = "2015-05-05",
		poster: String? = "/c$id.jpg",
		adult: Boolean = false,
		language: String = "en",
		mediaType: String = MediaType.MOVIE
	) = Candidate(
		id = id, mediaType = mediaType, title = title, posterPath = poster, backdropPath = null,
		overview = null, releaseDate = releaseDate, voteAverage = rating, voteCount = votes,
		popularity = popularity, genreIds = genres, originalLanguage = language, adult = adult
	)

	fun meta(id: Int, genres: List<Int>, mediaType: String = MediaType.MOVIE, year: Int = 2010, language: String = "en") =
		MediaMetadata(
			id = id, mediaType = mediaType, genreIds = genres.toIdText(), keywordIds = "", collectionId = null,
			originalLanguage = language, year = year, runtimeMinutes = 120, voteAverage = 7.0, voteCount = 1000,
			popularity = 10.0, fetchedAt = Now
		)

	fun interest(id: Int, impressions: Int = 0, opens: Int = 0, dwellMs: Long = 0, seenDaysAgo: Double = 3.0, openedDaysAgo: Double = 3.0) =
		TitleInterest(
			id = id, mediaType = MediaType.MOVIE, title = "Looked $id",
			impressions = impressions, lastImpressionAt = if (impressions > 0) Now - (seenDaysAgo * DayMs).toLong() else 0,
			opens = opens, lastOpenAt = if (opens > 0) Now - (openedDaysAgo * DayMs).toLong() else 0,
			dwellMs = dwellMs
		)

	fun liked(id: Int, weight: Double = 3.0, title: String = "Liked $id") =
		WeightedTitle(MediaKey(id, MediaType.MOVIE), title, Now, weight, fromLibrary = true, liked = true)

	fun seedList(seed: WeightedTitle, items: List<Candidate>) = SourcedList(Origin.Seed(seed), items)

	/** A profile that loves drama and crime and dislikes horror. */
	val dramaProfile = TasteProfile(
		genres = mapOf(Drama to 1.0, Crime to 0.8, Horror to -1.0),
		keywords = emptyMap(), languages = mapOf("en" to 1.0), decades = mapOf(2010 to 1.0),
		mediaTypes = mapOf(MediaType.MOVIE to 1.0), learnedFrom = 10
	)
}
