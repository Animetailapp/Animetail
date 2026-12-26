package eu.kanade.tachiyomi.source.anime

import com.animetail.desktop.data.MediaType
import com.animetail.desktop.extensions.ExtensionManager
import eu.kanade.tachiyomi.animesource.AnimeCatalogueSource
import eu.kanade.tachiyomi.animesource.AnimeSource
import eu.kanade.tachiyomi.animesource.online.AnimeHttpSource
import eu.kanade.tachiyomi.source.online.HttpSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import tachiyomi.domain.source.anime.model.StubAnimeSource
import tachiyomi.domain.source.anime.service.AnimeSourceManager

/**
 * Desktop adapter exposing loaded anime sources from [ExtensionManager].
 */
class AndroidAnimeSourceManager(
    private val extensionManager: ExtensionManager,
) : AnimeSourceManager {
    private val _isInitialized = MutableStateFlow(true)
    override val isInitialized: StateFlow<Boolean> = _isInitialized.asStateFlow()

    override val sources: Flow<List<AnimeSource>> = extensionManager.sources.map { descriptors ->
        descriptors
            .filter { it.mediaType == MediaType.ANIME }
            .mapNotNull { extensionManager.getAnimeSource(it.id) }
    }

    override fun get(sourceKey: Long): AnimeSource? = extensionManager.getAnimeSource(sourceKey)

    override fun getOrStub(sourceKey: Long): AnimeSource =
        get(sourceKey) ?: StubAnimeSource(id = sourceKey, lang = "", name = sourceKey.toString())

    override fun getAll(): List<AnimeSource> = extensionManager.sources.value
        .filter { it.mediaType == MediaType.ANIME }
        .mapNotNull { extensionManager.getAnimeSource(it.id) }

    override fun getOnlineSources(): List<AnimeHttpSource> =
        getAll().filterIsInstance<AnimeHttpSource>()

    override fun getCatalogueSources(): List<AnimeCatalogueSource> =
        getAll().filterIsInstance<AnimeCatalogueSource>()

    override fun getVisibleOnlineSources(): List<HttpSource> = emptyList()

    override fun getVisibleCatalogueSources(): List<AnimeCatalogueSource> = getCatalogueSources()

    override fun getStubSources(): List<StubAnimeSource> = emptyList()
}
