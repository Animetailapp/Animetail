package eu.kanade.tachiyomi.source.manga

import com.animetail.desktop.data.MediaType
import com.animetail.desktop.extensions.ExtensionManager
import eu.kanade.tachiyomi.source.CatalogueSource
import eu.kanade.tachiyomi.source.MangaSource
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.online.HttpSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import tachiyomi.domain.source.manga.model.StubMangaSource
import tachiyomi.domain.source.manga.service.MangaSourceManager

/**
 * Desktop adapter exposing loaded manga sources from [ExtensionManager].
 */
class AndroidMangaSourceManager(
    private val extensionManager: ExtensionManager,
) : MangaSourceManager {
    private val _isInitialized = MutableStateFlow(true)
    val isInitialized: StateFlow<Boolean> = _isInitialized.asStateFlow()

    override val catalogueSources: Flow<List<CatalogueSource>> = extensionManager.sources.map { descriptors ->
        descriptors
            .filter { it.mediaType == MediaType.MANGA }
            .mapNotNull { extensionManager.getMangaSource(it.id) as? CatalogueSource }
    }

    override suspend fun get(sourceKey: Long): MangaSource? = extensionManager.getMangaSource(sourceKey) as? MangaSource

    override suspend fun getOrStub(sourceKey: Long): MangaSource =
        get(sourceKey) ?: StubMangaSource(id = sourceKey, lang = "", name = sourceKey.toString())

    override suspend fun getOnlineSources(): List<HttpSource> =
        getCatalogueSources().filterIsInstance<HttpSource>()

    override suspend fun getCatalogueSources(): List<CatalogueSource> = extensionManager.sources.value
        .filter { it.mediaType == MediaType.MANGA }
        .mapNotNull { extensionManager.getMangaSource(it.id) as? CatalogueSource }

    override suspend fun getStubSources(): List<StubMangaSource> = emptyList()

    fun getAllSources(): List<Source> = extensionManager.sources.value
        .filter { it.mediaType == MediaType.MANGA }
        .mapNotNull { extensionManager.getMangaSource(it.id) }
}
