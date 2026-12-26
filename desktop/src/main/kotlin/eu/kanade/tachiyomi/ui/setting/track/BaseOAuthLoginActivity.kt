package eu.kanade.tachiyomi.ui.setting.track

import java.awt.Desktop
import java.net.URI

abstract class BaseOAuthLoginActivity {
    fun openAuthorizationUrl(url: String): Boolean {
        return runCatching {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(URI(url))
                true
            } else {
                false
            }
        }.getOrDefault(false)
    }

    abstract fun handleRedirect(redirectUri: String): Boolean
}
