package org.example.movique.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.example.movique.data.local.GenreDial
import org.example.movique.data.local.GenrePreference
import org.example.movique.data.local.TasteSettingsDao
import org.example.movique.data.local.toDials
import org.example.movique.recommendation.MetadataStore
import org.example.movique.recommendation.RecommendationEngine
import org.example.movique.recommendation.TasteReport
import kotlin.time.Clock

data class YourTasteState(
	val report: TasteReport? = null,
	/** Names of the report's themes; filled in after the report (may need TMDB once). */
	val themeNames: Map<Int, String> = emptyMap(),
	val dials: Map<Int, GenreDial> = emptyMap()
)

/** The Your Taste screen: what the engine learned (computed on the device) and the genre dials. */
class YourTasteViewModel(
	private val engine: RecommendationEngine,
	private val metadata: MetadataStore,
	private val settings: TasteSettingsDao
) : ViewModel() {
	private val _state = MutableStateFlow(YourTasteState())
	val state: StateFlow<YourTasteState> = _state.asStateFlow()

	init {
		viewModelScope.launch {
			settings.observeGenrePreferences().collect { prefs -> _state.update { it.copy(dials = prefs.toDials()) } }
		}
		viewModelScope.launch {
			val report = engine.tasteReport()
			_state.update { it.copy(report = report) }
			val names = runCatching { metadata.keywordNames(report.themes.map { it.first }) }.getOrDefault(emptyMap())
			_state.update { it.copy(themeNames = names) }
		}
	}

	/** Saved at once; the engine notices and rebuilds the feed shortly after. */
	fun setDial(genreId: Int, dial: GenreDial) {
		_state.update { it.copy(dials = if (dial == GenreDial.NORMAL) it.dials - genreId else it.dials + (genreId to dial)) }
		viewModelScope.launch {
			if (dial == GenreDial.NORMAL) settings.deleteGenrePreference(genreId)
			else settings.upsertGenrePreference(GenrePreference(genreId, dial.code, Clock.System.now().toEpochMilliseconds()))
		}
	}
}
