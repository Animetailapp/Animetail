package eu.kanade.tachiyomi.ui.watchparty.servers

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import eu.kanade.tachiyomi.data.watchparty.WatchPartyPreferences
import eu.kanade.tachiyomi.data.watchparty.connection.PartyServer
import eu.kanade.tachiyomi.data.watchparty.connection.Relay
import eu.kanade.tachiyomi.data.watchparty.connection.ServerChoice
import eu.kanade.tachiyomi.data.watchparty.connection.ServerChoices
import eu.kanade.tachiyomi.data.watchparty.connection.findRelayAddress
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import mihon.app.di.appGraph

internal enum class ServerCheck { Checking, Works, Fails }

@Composable
internal fun rememberServerListState(): ServerListState {
    val preferences = LocalContext.current.appGraph.watchPartyPreferences
    val scope = rememberCoroutineScope()
    return remember { ServerListState(preferences, scope) }
}

internal class ServerListState(private val preferences: WatchPartyPreferences, private val scope: CoroutineScope) {
    var choices by mutableStateOf(ServerChoices.parse(preferences.servers().get()))
        private set

    /** What is known of each one since the user asked. */
    val checks = mutableStateMapOf<PartyServer, ServerCheck>()

    val isChecking get() = ServerCheck.Checking in checks.values

    fun setEnabled(server: PartyServer, isEnabled: Boolean) =
        save(choices.map { if (it.server == server) it.copy(isEnabled = isEnabled) else it })

    fun move(from: Int, to: Int) {
        if (to !in choices.indices) return
        save(choices.toMutableList().apply { add(to, removeAt(from)) })
    }

    /**
     * @param edited the one that changes, null to add another.
     * @return false when [address] isn't the one of a server.
     */
    fun saveOwn(edited: PartyServer?, name: String, address: String): Boolean {
        val server = findRelayAddress(address)?.let(Relay::Own) ?: return false
        val previous = choices.find { it.server == (edited ?: server) }
        val choice = previous?.copy(server = server, name = name.trim()) ?: ServerChoice(server, name = name.trim())
        // Whoever sets up a server wants it to be the one in use.
        val changed = if (previous == null) {
            listOf(choice) + choices
        } else {
            choices.map { if (it == previous) choice else it }
        }
        save(changed.distinctBy(ServerChoice::server))
        if (server != edited) {
            edited?.let(checks::remove)
            check(listOf(server))
        }
        return true
    }

    fun remove(server: PartyServer) {
        checks -= server
        save(choices.filterNot { it.server == server })
    }

    fun checkEnabled() = check(choices.filter(ServerChoice::isEnabled).map(ServerChoice::server))

    private fun check(servers: List<PartyServer>) = servers.forEach { server ->
        checks[server] = ServerCheck.Checking
        scope.launch {
            val isAvailable = withContext(Dispatchers.IO) { server.isAvailable() }
            if (server in checks) checks[server] = if (isAvailable) ServerCheck.Works else ServerCheck.Fails
        }
    }

    private fun save(changed: List<ServerChoice>) {
        choices = changed
        preferences.servers().set(ServerChoices.format(changed))
    }
}
