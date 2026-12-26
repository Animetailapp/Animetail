package eu.kanade.tachiyomi.source.anime

import com.animetail.desktop.data.MediaType
import com.animetail.desktop.extensions.ExtensionManager
import eu.kanade.tachiyomi.animesource.AnimeSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Desktop adapter exposing loaded anime sources from [ExtensionManager].
 */
class AndroidAnimeSourceManager(
    private val extensionManager: ExtensionManager,
) {
    private val _isInitialized = MutableStateFlow(true)
    val isInitialized: StateFlow<Boolean> = _isInitialized.asStateFlow()

    fun get(sourceKey: Long): AnimeSource? = extensionManager.getAnimeSource(sourceKey)

    fun getCatalogueSources(): List<AnimeSource> = extensionManager.sources.value
        .filter { it.mediaType == MediaType.ANIME }
        .mapNotNull { extensionManager.getAnimeSource(it.id) }
}
