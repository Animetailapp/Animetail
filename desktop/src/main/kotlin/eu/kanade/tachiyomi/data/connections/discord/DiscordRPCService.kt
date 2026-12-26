package eu.kanade.tachiyomi.data.connections.discord

import com.animetail.desktop.connections.DiscordRpcConfig
import com.animetail.desktop.connections.DiscordRpcService
import kotlinx.coroutines.CoroutineScope

/**
 * Android package bridge delegating directly to the desktop IPC [DiscordRpcService].
 */
class DiscordRPCServiceBridge(
    scope: CoroutineScope,
    configProvider: () -> DiscordRpcConfig,
) {
    val delegate: DiscordRpcService = DiscordRpcService(scope, configProvider)

    fun start() {
        DiscordRpcManager.attach(delegate)
    }

    fun stop() {
        delegate.clear()
        DiscordRpcManager.attach(null)
    }
}
