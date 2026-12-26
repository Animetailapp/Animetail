package eu.kanade.tachiyomi.data.connections

import eu.kanade.domain.connections.service.ConnectionsPreferences
import eu.kanade.tachiyomi.data.connections.discord.Discord
import eu.kanade.tachiyomi.network.NetworkHelper
import kotlinx.serialization.json.Json

class ConnectionsManager(
    connectionsPreferences: ConnectionsPreferences,
    networkService: NetworkHelper,
    json: Json = Json { ignoreUnknownKeys = true },
) {
    val discord: Discord = Discord(
        id = DISCORD_ID,
        connectionsPreferences = connectionsPreferences,
        networkService = networkService,
        json = json,
    )

    val services: List<ConnectionsService> = listOf(discord)

    fun get(id: Long): ConnectionsService? = services.firstOrNull { it.id == id }

    fun hasLoggedServices(): Boolean = services.any { it.isLogged }

    companion object {
        const val DISCORD_ID = 1L
    }
}
