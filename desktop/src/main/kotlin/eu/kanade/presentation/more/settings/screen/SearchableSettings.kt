package eu.kanade.presentation.more.settings.screen

import androidx.compose.runtime.Composable

interface SearchableSettings {
    @Composable
    fun getTitle(): String

    fun getSearchKeywords(): List<String> = emptyList()

    companion object {
        var highlightKey: String? = null
    }
}
