package eu.kanade.tachiyomi.ui.setting.track

class TrackLoginActivity(
    private val onTokenOrCode: (String) -> Boolean = { true },
) : BaseOAuthLoginActivity() {
    override fun handleRedirect(redirectUri: String): Boolean {
        val match = Regex("[#&?](?:access_token|code)=([^&]+)").find(redirectUri)?.groupValues?.getOrNull(1)
            ?: return false
        return onTokenOrCode(match)
    }
}
