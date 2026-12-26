package eu.kanade.tachiyomi.ui.browse.manga.extension

import com.animetail.desktop.core.SettingsStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class MangaExtensionFilterState(
    val enabledLanguages: Set<String> = emptySet(),
)

class MangaExtensionFilterViewModel(private val settingsStore: SettingsStore) {

    private val _state = MutableStateFlow(
        MangaExtensionFilterState(enabledLanguages = settingsStore.settings.value.enabledExtensionLanguages),
    )
    val state: StateFlow<MangaExtensionFilterState> = _state.asStateFlow()

    fun toggleLanguage(lang: String) {
        val next = _state.value.enabledLanguages.toMutableSet()
        if (!next.add(lang)) next.remove(lang)
        settingsStore.update { it.copy(enabledExtensionLanguages = next) }
        _state.value = MangaExtensionFilterState(enabledLanguages = next)
    }
}
