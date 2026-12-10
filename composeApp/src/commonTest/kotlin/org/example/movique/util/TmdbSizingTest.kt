package org.example.movique.util

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TmdbSizingTest {
	private val poster = "https://image.tmdb.org/t/p/w500/abc.jpg"
	private val backdrop = "https://image.tmdb.org/t/p/w1280/abc.jpg"

	@Test fun phonePosterCardStaysSmall() =
		assertEquals("https://image.tmdb.org/t/p/w342/abc.jpg", tmdbSizedUrl(poster, 330, 495))

	@Test fun tinyThumbnailGetsATinyFile() =
		assertEquals("https://image.tmdb.org/t/p/w154/abc.jpg", tmdbSizedUrl(poster, 147, 220))

	@Test fun tabletPosterGetsBigger() =
		assertEquals("https://image.tmdb.org/t/p/w780/abc.jpg", tmdbSizedUrl(poster, 700, 1050))

	@Test fun phoneFullWidthBackdrop() =
		assertEquals("https://image.tmdb.org/t/p/w1280/abc.jpg", tmdbSizedUrl(backdrop, 1206, 680))

	@Test fun ipadLandscapeBackdropGoesOriginal() =
		assertEquals("https://image.tmdb.org/t/p/original/abc.jpg", tmdbSizedUrl(backdrop, 2732, 1100))

	@Test fun tallSlotLimitsByHeight() =
		// A backdrop cropped into a square needs 16:9 times the height in width.
		assertEquals("https://image.tmdb.org/t/p/w780/abc.jpg", tmdbSizedUrl(backdrop, 400, 400))

	@Test fun slackAvoidsJumpingASizeForAFewPixels() =
		assertEquals("https://image.tmdb.org/t/p/w500/abc.jpg", tmdbSizedUrl(poster, 520, 780))

	@Test fun leavesOtherUrlsAlone() {
		assertNull(tmdbSizedUrl("https://example.com/a.jpg", 300, 300))
		assertNull(tmdbSizedUrl("https://image.tmdb.org/t/p/w500null", 300, 300))
		assertNull(tmdbSizedUrl("https://image.tmdb.org/t/p/w500/null", 300, 300))
		assertNull(tmdbSizedUrl(poster, null, null))
	}
}
