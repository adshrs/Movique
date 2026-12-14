package org.example.movique.data.repository

/** What a "View more" grid lists: one of the app's feeds, or the titles similar to one title. */
sealed interface ListSource {
	/** Stable per list: one list ViewModel, and one set of hero keys, per source. */
	val key: String
	/** True when the list mixes movies and TV, so its cards show which is which. */
	val isMixed: Boolean
	/** The top bar title, until the list names itself (personal rows do). */
	val screenTitle: String

	data class Feed(val feed: MediaFeed) : ListSource {
		override val key get() = feed.id
		override val isMixed get() = feed.isMixed
		override val screenTitle get() = feed.screenTitle
	}

	/**
	 * The full list behind the details page's "Similar" row: TMDB's [list] ("recommendations", or
	 * "similar" when the title has none) for [title].
	 */
	data class Similar(val mediaType: String, val id: Int, val title: String, val list: String) : ListSource {
		override val key get() = "${list}_${mediaType}_$id"
		override val isMixed get() = false
		override val screenTitle get() = "Similar to $title"
	}
}
