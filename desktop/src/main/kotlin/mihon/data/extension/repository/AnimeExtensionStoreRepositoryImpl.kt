package mihon.data.extension.repository

import com.animetail.desktop.data.AndroidSqlDelightStore
import com.animetail.desktop.data.DesktopDatabase
import com.animetail.desktop.data.ExtensionRepo
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.extensions.RemoteExtensionWithRepo
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import mihon.data.extension.service.AnimeExtensionStoreService
import mihon.domain.extension.anime.repository.AnimeExtensionStoreRepository
import mihon.domain.extension.model.ExtensionStore

class AnimeExtensionStoreRepositoryImpl(
    private val sqlDelight: AndroidSqlDelightStore,
    private val service: AnimeExtensionStoreService,
) : AnimeExtensionStoreRepository {

    constructor(db: DesktopDatabase, service: AnimeExtensionStoreService) : this(db.sqlDelight, service)

    fun getAllRepos(): List<ExtensionRepo> = sqlDelight.getExtensionRepos(MediaType.ANIME)

    suspend fun fetchExtensions(
        repo: ExtensionRepo,
        forceRefresh: Boolean = false,
    ): Result<List<RemoteExtensionWithRepo>> = service.fetch(repo, forceRefresh)

    override suspend fun insert(indexUrl: String): Result<Unit> = runCatching {
        val baseUrl = indexUrl.substringBeforeLast('/')
        sqlDelight.upsertExtensionRepo(
            ExtensionRepo(
                mediaType = MediaType.ANIME,
                name = baseUrl.substringAfter("://"),
                baseUrl = baseUrl,
                indexUrl = indexUrl,
            ),
        )
        sqlDelight.triggerRefresh()
    }

    override suspend fun insertFromPreference(indexUrl: String, name: String) {
        val baseUrl = indexUrl.substringBeforeLast('/')
        sqlDelight.upsertExtensionRepo(
            ExtensionRepo(
                mediaType = MediaType.ANIME,
                name = name.ifBlank { baseUrl.substringAfter("://") },
                baseUrl = baseUrl,
                indexUrl = indexUrl,
            ),
        )
        sqlDelight.triggerRefresh()
    }

    override suspend fun upsert(store: ExtensionStore) {
        val baseUrl = store.indexUrl.substringBeforeLast('/')
        sqlDelight.upsertExtensionRepo(
            ExtensionRepo(
                mediaType = MediaType.ANIME,
                name = store.name,
                baseUrl = baseUrl,
                indexUrl = store.indexUrl,
            ),
        )
        sqlDelight.triggerRefresh()
    }

    override suspend fun refreshAll() {
        sqlDelight.getExtensionRepos(MediaType.ANIME).forEach { repo ->
            service.fetch(repo, forceRefresh = true)
        }
    }

    override suspend fun fetchExtensions(): List<Any> =
        sqlDelight.getExtensionRepos(MediaType.ANIME).flatMap { repo ->
            service.fetch(repo, forceRefresh = false).getOrDefault(emptyList())
        }

    override suspend fun getAll(): List<ExtensionStore> =
        sqlDelight.getExtensionRepos(MediaType.ANIME).map { it.toStore() }

    override fun getAllAsFlow(): Flow<List<ExtensionStore>> =
        sqlDelight.changes.map { getAll() }

    override fun getCountAsFlow(): Flow<Long> =
        getAllAsFlow().map { it.size.toLong() }

    override suspend fun remove(indexUrl: String) {
        val baseUrl = indexUrl.substringBeforeLast('/')
        sqlDelight.deleteExtensionRepoByBaseUrl(baseUrl)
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
