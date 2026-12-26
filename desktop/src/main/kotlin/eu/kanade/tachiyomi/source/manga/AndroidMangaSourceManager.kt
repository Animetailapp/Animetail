package eu.kanade.tachiyomi.source.manga

import com.animetail.desktop.data.MediaType
import com.animetail.desktop.extensions.ExtensionManager
import eu.kanade.tachiyomi.source.Source
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Desktop adapter exposing loaded manga sources from [ExtensionManager].
 */
class AndroidMangaSourceManager(
    private val extensionManager: ExtensionManager,
) {
    private val _isInitialized = MutableStateFlow(true)
    val isInitialized: StateFlow<Boolean> = _isInitialized.asStateFlow()

    fun get(sourceKey: Long): Source? = extensionManager.getMangaSource(sourceKey)

    fun getCatalogueSources(): List<Source> = extensionManager.sources.value
        .filter { it.mediaType == MediaType.MANGA }
        .mapNotNull { extensionManager.getMangaSource(it.id) }
}
