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

	/** A Discover search: the "View more" behind a browse row, or a filtered search opened full screen. */
	data class Discover(val filters: DiscoverFilters, val title: String? = null) : ListSource {
		override val key get() = "discover_${filters.encode().hashCode()}"
		override val isMixed get() = filters.kind == DiscoverKind.ALL
		override val screenTitle get() = title ?: filters.title()
	}
}

/**
 * A details page asking the Search tab to browse something (a genre chip, a studio, a year): it
 * sets the filters here, then switches tabs; Search applies them and clears the request.
 */
class BrowseRequest {
	private val _filters = kotlinx.coroutines.flow.MutableStateFlow<DiscoverFilters?>(null)
	val filters: kotlinx.coroutines.flow.StateFlow<DiscoverFilters?> get() = _filters

	fun request(filters: DiscoverFilters) {
		_filters.value = filters
	}

	fun consumed() {
		_filters.value = null
	}
}
