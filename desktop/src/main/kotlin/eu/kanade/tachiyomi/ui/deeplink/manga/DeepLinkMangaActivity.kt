package eu.kanade.tachiyomi.ui.deeplink.manga

import com.animetail.desktop.ui.DesktopAppState
import java.net.URI

/**
 * Desktop entry helper corresponding to Android `DeepLinkMangaActivity.kt`.
 */
object DeepLinkMangaActivity {
    fun handle(rawUri: String, appState: DesktopAppState): Boolean {
        val uri = runCatching { URI(rawUri) }.getOrNull() ?: return false
        val query = uri.path.orEmpty().trim('/').ifBlank { uri.host.orEmpty() }
        if (query.isBlank()) return false
        DeepLinkMangaViewModel(appState).resolve(query)
        return true
    }
}
