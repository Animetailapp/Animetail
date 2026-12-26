package eu.kanade.tachiyomi.ui.browse.manga.source

import com.animetail.desktop.core.SettingsStore
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.extensions.DesktopSourceDescriptor
import com.animetail.desktop.extensions.ExtensionManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class MangaSourcesViewModel(
    private val extensionManager: ExtensionManager,
    private val settingsStore: SettingsStore,
) {
    val sources: Flow<List<DesktopSourceDescriptor>> =
        extensionManager.sources.map { list -> list.filter { it.mediaType == MediaType.MANGA } }

    fun togglePin(sourceId: Long) {
        val key = "${MediaType.MANGA.name}_$sourceId"
        settingsStore.update { cur ->
            val next = cur.pinnedSourceKeys.toMutableSet()
            if (!next.add(key)) next.remove(key)
            cur.copy(pinnedSourceKeys = next)
        }
    }
}
