package org.example.movique

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform

// Comes from `tmdbApiKey` in local.properties (or the TMDB_API_KEY env var) via the buildConfig plugin.
fun getTmdbApiKey(): String = BuildConfig.TMDB_API_KEY