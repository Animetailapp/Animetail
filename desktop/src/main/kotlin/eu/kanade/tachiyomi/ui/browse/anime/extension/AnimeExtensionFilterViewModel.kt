package eu.kanade.tachiyomi.ui.browse.anime.extension

import com.animetail.desktop.core.SettingsStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AnimeExtensionFilterState(
    val enabledLanguages: Set<String> = emptySet(),
)

class AnimeExtensionFilterViewModel(private val settingsStore: SettingsStore) {

    private val _state = MutableStateFlow(
        AnimeExtensionFilterState(enabledLanguages = settingsStore.settings.value.enabledExtensionLanguages),
    )
    val state: StateFlow<AnimeExtensionFilterState> = _state.asStateFlow()

    fun toggleLanguage(lang: String) {
        val next = _state.value.enabledLanguages.toMutableSet()
        if (!next.add(lang)) next.remove(lang)
        settingsStore.update { it.copy(enabledExtensionLanguages = next) }
        _state.value = AnimeExtensionFilterState(enabledLanguages = next)
    }
}
