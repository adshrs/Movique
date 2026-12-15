package org.example.movique

import androidx.compose.ui.unit.Dp

interface Platform {
    val name: String

    /**
     * Most of the bottom safe-area inset the bottom bar keeps clear, or null to keep all of it.
     * iOS caps it: the home-indicator strip is 34pt and the bar's icons can sit partly in it, as
     * iOS tab bars do. Android keeps the whole inset, since 3-button navigation sits in it.
     */
    val bottomBarInsetCap: Dp? get() = null

    /**
     * Whether a fade can tint each draw (CompositingStrategy.ModulateAlpha) instead of rendering into an
     * offscreen layer. Android passes that alpha on to nested layers (cards, buttons); iOS draws those at
     * full strength, so content meant to be hidden shows through and is faded offscreen there instead.
     */
    val cheapFades: Boolean get() = true
}

expect fun getPlatform(): Platform

/** The device's country (ISO 3166-1, "IN"), for where titles stream; "US" when it isn't set. */
expect fun deviceRegion(): String

// Comes from `tmdbApiKey` in local.properties (or the TMDB_API_KEY env var) via the buildConfig plugin.
fun getTmdbApiKey(): String = BuildConfig.TMDB_API_KEY