package eu.kanade.tachiyomi.ui.browse.anime.source

import com.animetail.desktop.core.SettingsStore
import com.animetail.desktop.data.MediaType

class AnimeSourcesFilterViewModel(private val settingsStore: SettingsStore) {

    fun isEnabled(sourceId: Long): Boolean =
        "${MediaType.ANIME.name}_$sourceId" !in settingsStore.settings.value.disabledSourceKeys

    fun toggle(sourceId: Long) {
        val key = "${MediaType.ANIME.name}_$sourceId"
        settingsStore.update { cur ->
            val next = cur.disabledSourceKeys.toMutableSet()
            if (!next.add(key)) next.remove(key)
            cur.copy(disabledSourceKeys = next)
        }
    }
}
