package eu.kanade.tachiyomi.ui.setting.track

class GoogleDriveLoginActivity(
    private val onAuthCode: (String) -> Boolean = { true },
) : BaseOAuthLoginActivity() {
    override fun handleRedirect(redirectUri: String): Boolean {
        val code = Regex("[?&]code=([^&]+)").find(redirectUri)?.groupValues?.getOrNull(1) ?: return false
        return onAuthCode(code)
    }
}
