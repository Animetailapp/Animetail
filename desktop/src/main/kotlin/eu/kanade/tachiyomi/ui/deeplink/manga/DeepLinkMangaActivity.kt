package eu.kanade.tachiyomi.ui.deeplink.manga

import com.animetail.desktop.ui.DesktopAppState
import com.animetail.desktop.ui.DesktopRoute
import java.net.URI
import java.net.URLDecoder

/**
 * Desktop entry helper corresponding to Android `DeepLinkMangaActivity.kt`.
 */
object DeepLinkMangaActivity {
    fun extractQuery(rawUri: String): String {
        val uri = runCatching { URI(rawUri) }.getOrNull() ?: return ""
        val qParam = uri.rawQuery
            ?.split('&')
            ?.firstOrNull { it.startsWith("q=") }
            ?.substringAfter('=')
            ?.let { URLDecoder.decode(it, Charsets.UTF_8) }
            ?.trim()
            .orEmpty()
        if (qParam.isNotEmpty()) return qParam
        val path = uri.path.orEmpty().trim('/')
        if (path.isNotEmpty()) return path
        val host = uri.host.orEmpty().trim()
        return if (host.equals("manga", ignoreCase = true)) "" else host
    }

    fun handle(rawUri: String, appState: DesktopAppState): Boolean {
        val query = extractQuery(rawUri)
        if (query.isBlank()) return false
        val model = DeepLinkMangaViewModel(appState)
        model.resolve(query)
        return when (val state = model.state.value) {
            is DeepLinkMangaState.Resolved -> true

            is DeepLinkMangaState.Search -> {
                appState.navigateRoot(DesktopRoute.Browse(initialQuery = state.query, initialTab = 1))
                true
            }

            DeepLinkMangaState.NotFound, DeepLinkMangaState.Loading -> false
        }
    }
}
