package mihon.data.extension.repository

import com.animetail.desktop.data.DesktopDatabase
import com.animetail.desktop.data.ExtensionRepo
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.extensions.RemoteExtensionWithRepo
import mihon.data.extension.service.AnimeExtensionStoreService

class AnimeExtensionStoreRepositoryImpl(
    private val db: DesktopDatabase,
    private val service: AnimeExtensionStoreService,
) {
    fun getAll(): List<ExtensionRepo> = db.getExtensionRepos(MediaType.ANIME)

    suspend fun fetchExtensions(
        repo: ExtensionRepo,
        forceRefresh: Boolean = false,
    ): Result<List<RemoteExtensionWithRepo>> = service.fetch(repo, forceRefresh)
}
