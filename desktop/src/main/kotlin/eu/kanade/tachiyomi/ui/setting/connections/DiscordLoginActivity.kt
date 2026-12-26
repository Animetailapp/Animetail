package eu.kanade.tachiyomi.ui.setting.connections

import eu.kanade.tachiyomi.ui.setting.track.BaseOAuthLoginActivity

class DiscordLoginActivity(
    private val onToken: (String) -> Boolean = { true },
) : BaseOAuthLoginActivity() {
    override fun handleRedirect(redirectUri: String): Boolean {
        val token = Regex("[#&?]token=([^&]+)").find(redirectUri)?.groupValues?.getOrNull(1) ?: return false
        return onToken(token)
    }
}
