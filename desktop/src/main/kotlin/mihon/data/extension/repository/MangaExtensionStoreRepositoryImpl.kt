package mihon.data.extension.repository

import com.animetail.desktop.data.DesktopDatabase
import com.animetail.desktop.data.ExtensionRepo
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.extensions.RemoteExtensionWithRepo
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import mihon.data.extension.service.MangaExtensionStoreService
import mihon.domain.extension.manga.repository.MangaExtensionStoreRepository
import mihon.domain.extension.model.ExtensionStore

class MangaExtensionStoreRepositoryImpl(
    private val db: DesktopDatabase,
    private val service: MangaExtensionStoreService,
) : MangaExtensionStoreRepository {

    fun getAllRepos(): List<ExtensionRepo> = db.getExtensionRepos(MediaType.MANGA)

    suspend fun fetchExtensions(
        repo: ExtensionRepo,
        forceRefresh: Boolean = false,
    ): Result<List<RemoteExtensionWithRepo>> = service.fetch(repo, forceRefresh)

    override suspend fun insert(indexUrl: String): Result<Unit> = runCatching {
        val baseUrl = indexUrl.substringBeforeLast('/')
        db.upsertExtensionRepo(
            ExtensionRepo(
                mediaType = MediaType.MANGA,
                name = baseUrl.substringAfter("://"),
                baseUrl = baseUrl,
                indexUrl = indexUrl,
            ),
        )
    }

    override suspend fun insertFromPreference(indexUrl: String, name: String) {
        val baseUrl = indexUrl.substringBeforeLast('/')
        db.upsertExtensionRepo(
            ExtensionRepo(
                mediaType = MediaType.MANGA,
                name = name.ifBlank { baseUrl.substringAfter("://") },
                baseUrl = baseUrl,
                indexUrl = indexUrl,
            ),
        )
    }

    override suspend fun upsert(store: ExtensionStore) {
        val baseUrl = store.indexUrl.substringBeforeLast('/')
        db.upsertExtensionRepo(
            ExtensionRepo(
                mediaType = MediaType.MANGA,
                name = store.name,
                baseUrl = baseUrl,
                indexUrl = store.indexUrl,
            ),
        )
    }

    override suspend fun refreshAll() {
        db.getExtensionRepos(MediaType.MANGA).forEach { repo ->
            service.fetch(repo, forceRefresh = true)
        }
    }

    override suspend fun fetchExtensions(): List<Any> =
        db.getExtensionRepos(MediaType.MANGA).flatMap { repo ->
            service.fetch(repo, forceRefresh = false).getOrDefault(emptyList())
        }

    override suspend fun getAll(): List<ExtensionStore> =
        db.getExtensionRepos(MediaType.MANGA).map { it.toStore() }

    override fun getAllAsFlow(): Flow<List<ExtensionStore>> =
        db.changes.map { getAll() }

    override fun getCountAsFlow(): Flow<Long> =
        getAllAsFlow().map { it.size.toLong() }

    override suspend fun remove(indexUrl: String) {
        db.getExtensionRepos(MediaType.MANGA)
            .filter { it.indexUrl == indexUrl }
            .forEach { db.deleteExtensionRepo(it.id) }
    }

    private fun ExtensionRepo.toStore() = ExtensionStore(
        indexUrl = indexUrl,
        name = name,
        badgeLabel = "",
        signingKey = "",
        contact = ExtensionStore.Contact(website = baseUrl, discord = null),
        isLegacy = true,
    )
}
