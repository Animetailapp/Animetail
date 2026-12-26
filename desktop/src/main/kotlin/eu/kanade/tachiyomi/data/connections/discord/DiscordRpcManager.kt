package eu.kanade.tachiyomi.data.connections.discord

import com.animetail.desktop.connections.DiscordRpcService

object DiscordRpcManager {
    @Volatile
    private var activeService: DiscordRpcService? = null

    fun attach(service: DiscordRpcService?) {
        activeService = service
    }

    fun updateBrowsing(screenName: String) {
        activeService?.updateBrowsing(screenName)
    }

    fun clear() {
        activeService?.clear()
    }

    fun logout() {
        activeService?.clear()
        DiscordTokenStore.clear()
    }
}
