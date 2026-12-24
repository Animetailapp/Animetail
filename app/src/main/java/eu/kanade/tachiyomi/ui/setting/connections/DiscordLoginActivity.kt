// AM (DISCORD) -->

package eu.kanade.tachiyomi.ui.setting.connections

import android.os.Bundle
import android.util.Log
import eu.kanade.domain.connections.service.ConnectionsPreferences
import eu.kanade.tachiyomi.data.connections.ConnectionsManager
import eu.kanade.tachiyomi.data.connections.discord.DiscordAccount
import eu.kanade.tachiyomi.data.connections.discord.DiscordRPCService
import eu.kanade.tachiyomi.data.connections.discord.DiscordRpcManager
import eu.kanade.tachiyomi.data.connections.discord.DiscordTokenStore
import eu.kanade.tachiyomi.ui.base.activity.BaseActivity
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import mihon.app.di.appGraph
import tachiyomi.i18n.MR

/**
 * Activity for Discord login using the official Discord Partner SDK.
 * Opens the Discord Android app for secure OAuth PKCE consent flow.
 * No WebView, no token extraction — completely safe.
 */
class DiscordLoginActivity : BaseActivity() {

    private val connectionsManager: ConnectionsManager by lazy { applicationContext.appGraph.connectionsManager }
    private val connectionsPreferences: ConnectionsPreferences by lazy {
        applicationContext.appGraph.connectionsPreferences
    }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private var hasOpenedLogin = false
    private var isWaitingForUser = true

    companion object {
        private const val TAG = "DiscordLogin"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Initialize DiscordRpcManager if not already done
        if (!DiscordRpcManager.isInitialized()) {
            DiscordRpcManager.init(applicationContext)
        }

        Log.i(TAG, "Starting Discord OAuth PKCE authorization flow")

        // Start the OAuth PKCE flow through the Discord app
        DiscordRpcManager.authorize(onAnswer = { isWaitingForUser = false }) { success ->
            if (success) {
                Log.i(TAG, "Authorization successful, fetching user info")
                scope.launch {
                    val token = DiscordRpcManager.getAccessToken()
                    val refreshToken = DiscordRpcManager.getRefreshToken()
                    val expiresAt = DiscordRpcManager.getExpiresAt()
                    if (token != null) {
                        val user = withContext(Dispatchers.IO) {
                            DiscordRpcManager.fetchCurrentUser(token)
                        }
                        if (user != null) {
                            Log.i(TAG, "Got user info: ${user.username}")
                            saveAccount(user, token, refreshToken, expiresAt)
                            handleLoginSuccess()
                        } else {
                            Log.e(TAG, "Failed to fetch user info")
                            handleLoginError("Failed to fetch Discord user info")
                        }
                    } else {
                        Log.e(TAG, "Access token is null after successful authorization")
                        handleLoginError("Authorization succeeded but no token received")
                    }
                }
            } else if (!isFinishing) {
                // An abandoned login is only reported as cancelled when the next one starts
                Log.e(TAG, "Authorization failed or was cancelled")
                handleLoginError("Discord authorization failed or was cancelled")
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // This screen has no content of its own, so coming back to it without an answer would leave it blank
        if (hasOpenedLogin && isWaitingForUser) {
            setResult(RESULT_CANCELED)
            finish()
        }
        hasOpenedLogin = true
    }

    /**
     * Creates a DiscordAccount and saves it to preferences.
     */
    private fun saveAccount(
        user: eu.kanade.tachiyomi.data.connections.discord.DiscordUser,
        token: String,
        refreshToken: String?,
        expiresAt: Long,
    ) {
        val account = DiscordAccount(
            id = user.id,
            username = user.username,
            avatarUrl = user.avatar,
            token = token,
            isActive = true,
            refreshToken = refreshToken,
            expiresAt = expiresAt,
        )

        Log.i(TAG, "Saving Discord account: ${account.username}")

        // Save account through ConnectionsManager
        connectionsManager.discord.addAccount(account)

        // Store token in ConnectionsPreferences for backward compatibility
        connectionsPreferences.connectionsToken(connectionsManager.discord).set(token)
        connectionsPreferences.setConnectionsCredentials(
            connectionsManager.discord,
            "Discord",
            "Logged In",
        )

        // Also store in DiscordTokenStore for the native SDK
        val expiresInSeconds = if (expiresAt > System.currentTimeMillis()) {
            (expiresAt - System.currentTimeMillis()) / 1000L
        } else {
            0L
        }
        DiscordTokenStore.store(token, refreshToken, expiresInSeconds)
    }

    /**
     * Handles successful login completion.
     */
    private fun handleLoginSuccess() {
        toast(MR.strings.login_success)
        setResult(RESULT_OK)
        if (connectionsPreferences.enableDiscordRPC().get()) {
            DiscordRPCService.start(applicationContext)
        }
        finish()
    }

    /**
     * Handles login errors.
     */
    private fun handleLoginError(message: String) {
        toast(message)
        setResult(RESULT_CANCELED)
        finish()
    }
}
// <-- AM (DISCORD)
