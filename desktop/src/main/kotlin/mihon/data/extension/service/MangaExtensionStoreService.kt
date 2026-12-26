package mihon.data.extension.service

import com.animetail.desktop.data.ExtensionRepo
import com.animetail.desktop.extensions.ExtensionRepoService
import com.animetail.desktop.extensions.RemoteExtensionWithRepo
import okhttp3.OkHttpClient

/**
 * Desktop adapter delegating manga extension store fetching to [ExtensionRepoService].
 */
class MangaExtensionStoreService(
    client: OkHttpClient,
) {
    private val delegate = ExtensionRepoService(client)

    suspend fun fetch(
        repo: ExtensionRepo,
        forceRefresh: Boolean = false,
    ): Result<List<RemoteExtensionWithRepo>> = runCatching {
        delegate.fetchRepoExtensions(repo = repo, forceRefresh = forceRefresh)
    }
}
