package eu.kanade.tachiyomi.data.connections.discord

import eu.kanade.domain.connections.service.ConnectionsPreferences
import eu.kanade.tachiyomi.data.connections.ConnectionsService
import eu.kanade.tachiyomi.network.NetworkHelper
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class Discord(
    id: Long,
    connectionsPreferences: ConnectionsPreferences,
    networkService: NetworkHelper,
    private val json: Json,
) : ConnectionsService(id, connectionsPreferences, networkService) {

    override fun nameRes(): Int = 0

    override fun getLogo(): Int = 0

    override fun getLogoColor(): Int = 0xFF5865F2.toInt()

    override fun logout() {
        super.logout()
        connectionsPreferences.connectionsToken(this).delete()
        DiscordRpcManager.logout()
    }

    override suspend fun login(username: String, password: String) = Unit

    fun getAccounts(): List<DiscordAccount> {
        val accountsJson = connectionsPreferences.discordAccounts().get()
        return runCatching {
            if (accountsJson.isNotBlank()) {
                json.decodeFromString<List<DiscordAccount>>(accountsJson)
            } else {
                emptyList()
            }
        }.getOrDefault(emptyList())
    }

    fun addAccount(account: DiscordAccount) {
        val accounts = getAccounts().toMutableList()
        if (account.isActive) {
            accounts.replaceAll { it.copy(isActive = false) }
            connectionsPreferences.connectionsToken(this).set(account.token)
            DiscordTokenStore.store(
                token = account.token,
                refreshToken = account.refreshToken,
                expiresInSeconds = if (account.expiresAt > System.currentTimeMillis()) {
                    (account.expiresAt - System.currentTimeMillis()) / 1000L
                } else {
                    0L
                },
            )
        }
        val index = accounts.indexOfFirst { it.id == account.id }
        if (index >= 0) {
            accounts[index] = account
        } else {
            accounts.add(account)
        }
        saveAccounts(accounts)
    }

    fun removeAccount(accountId: String) {
        val accounts = getAccounts().toMutableList()
        accounts.removeAll { it.id == accountId }
        saveAccounts(accounts)
    }

    fun setActiveAccount(accountId: String) {
        val accounts = getAccounts().toMutableList()
        accounts.replaceAll { it.copy(isActive = it.id == accountId) }
        saveAccounts(accounts)
        accounts.find { it.id == accountId }?.let { account ->
            connectionsPreferences.connectionsToken(this).set(account.token)
            DiscordTokenStore.store(
                token = account.token,
                refreshToken = account.refreshToken,
                expiresInSeconds = if (account.expiresAt > System.currentTimeMillis()) {
                    (account.expiresAt - System.currentTimeMillis()) / 1000L
                } else {
                    0L
                },
            )
            restartRichPresence()
        }
    }

    fun updateToken(token: String, refreshToken: String?, expiresAt: Long) {
        val accounts = getAccounts().toMutableList()
        val activeIndex = accounts.indexOfFirst { it.isActive }
        if (activeIndex >= 0) {
            val active = accounts[activeIndex]
            accounts[activeIndex] = active.copy(
                token = token,
                refreshToken = refreshToken ?: active.refreshToken,
                expiresAt = if (expiresAt > 0) expiresAt else active.expiresAt,
            )
            connectionsPreferences.connectionsToken(this).set(token)
            saveAccounts(accounts)
        }
    }

    fun restartRichPresence() {
        connectionsPreferences.enableDiscordRPC().set(false)
        connectionsPreferences.enableDiscordRPC().set(true)
    }

    private fun saveAccounts(accounts: List<DiscordAccount>) {
        runCatching {
            val accountsJson = json.encodeToString(accounts)
            connectionsPreferences.discordAccounts().set(accountsJson)
        }
    }
}
