package eu.kanade.tachiyomi.ui.deeplink.anime

import com.animetail.desktop.ui.DesktopAppState
import java.net.URI

/**
 * Desktop entry helper corresponding to Android `DeepLinkAnimeActivity.kt`.
 */
object DeepLinkAnimeActivity {
    fun handle(rawUri: String, appState: DesktopAppState): Boolean {
        val uri = runCatching { URI(rawUri) }.getOrNull() ?: return false
        val query = uri.path.orEmpty().trim('/').ifBlank { uri.host.orEmpty() }
        if (query.isBlank()) return false
        DeepLinkAnimeScreenModel(appState).resolve(query)
        return true
    }
}
