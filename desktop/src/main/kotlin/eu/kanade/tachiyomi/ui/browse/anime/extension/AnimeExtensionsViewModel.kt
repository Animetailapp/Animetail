package eu.kanade.tachiyomi.ui.browse.anime.extension

import com.animetail.desktop.data.MediaType
import com.animetail.desktop.extensions.ExtensionManager
import com.animetail.desktop.extensions.LoadedApkExtension
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class AnimeExtensionsViewModel(private val extensionManager: ExtensionManager) {

    val installed: Flow<List<LoadedApkExtension>> =
        extensionManager.loadedExtensions.map { list ->
            list.filter { it.mediaType == MediaType.ANIME || it.animeSources.isNotEmpty() }
        }

    fun revokeAllTrust(): Int = extensionManager.revokeAllExtensionTrust()
}
