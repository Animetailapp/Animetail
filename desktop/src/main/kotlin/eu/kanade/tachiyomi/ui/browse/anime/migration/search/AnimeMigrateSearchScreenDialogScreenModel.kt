package eu.kanade.tachiyomi.ui.browse.anime.migration.search

import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.extensions.DesktopSourceDescriptor
import com.animetail.desktop.extensions.ExtensionManager

class AnimeMigrateSearchScreenDialogScreenModel(
    private val extensionManager: ExtensionManager,
    val source: DesktopSourceDescriptor,
) {
    suspend fun searchCandidates(query: String): List<MediaEntry> =
        extensionManager.search(source, query, 1).entries
}
