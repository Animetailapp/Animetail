package eu.kanade.tachiyomi.data.watchparty.connection

import eu.kanade.tachiyomi.App
import eu.kanade.tachiyomi.BuildConfig
import eu.kanade.tachiyomi.data.watchparty.connection.direct.MeetingPoint
import eu.kanade.tachiyomi.data.watchparty.connection.syncplay.SyncplayAddress
import eu.kanade.tachiyomi.data.watchparty.connection.syncplay.SyncplayClient
import eu.kanade.tachiyomi.data.watchparty.connection.syncplay.SyncplayPlace
import eu.kanade.tachiyomi.data.watchparty.connection.syncplay.SyncplayRoom
import eu.kanade.tachiyomi.data.watchparty.open.RoomListing
import kotlinx.coroutines.flow.first
import okhttp3.Headers
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import java.util.concurrent.TimeUnit

/** Keeps a room together when its devices can't connect directly. */
sealed interface PartyServer {
    /** Blocks until it's known whether it works. */
    fun isAvailable(): Boolean

    /** The ones other people run for anyone, see [PublicRoom]. */
    data object Public : PartyServer {
        override fun isAvailable(): Boolean = try {
            MeetingPoint("check", "check", onMessage = {}).use {
                it.open()
                it.awaitReachable()
            }
            true
        } catch (_: IOException) {
            false
        }
    }

    /**
     * The ones of Syncplay, which people can also use from a computer. They read what goes through them, so rooms with a
     * password aren't there. See [SyncplayRoom].
     */
    data object Syncplay : PartyServer {
        override fun isAvailable(): Boolean = try {
            SyncplayClient.connect(SyncplayAddress(SyncplayPlace.HOST, SyncplayPlace.PORTS.first)).close()
            true
        } catch (_: IOException) {
            false
        }
    }
}

/** A server made for these rooms, see [RelayedRoom]. */
sealed interface Relay : PartyServer {
    val address: String

    /** What it needs to let this app in, never sent to the other ones. */
    val headers: Headers get() = Headers.headersOf()

    /** The one of the app. Its address isn't shown anywhere, so invitations only say that it's this one. */
    data object Animetail : Relay {
        override val address = "https://watch-party.animetail-party.workers.dev"

        // Only the official builds have a key, and the server can work without asking for one.
        override val headers: Headers = BuildConfig.WATCH_PARTY_KEY.let {
            if (it.isEmpty()) Headers.headersOf() else Headers.headersOf("X-App-Key", it)
        }
    }

    /** @param address see [relayAddress]. */
    data class Own(override val address: String) : Relay

    override fun isAvailable(): Boolean = try {
        get("health").use { it.isSuccessful }
    } catch (_: IOException) {
        false
    }

    /** The rooms anyone can enter. Null when it doesn't answer, or it's from before there were any. */
    fun listings(): List<RoomListing>? = try {
        get("v1/rooms").use { response ->
            response.takeIf { it.isSuccessful }?.peekBody(MAX_LISTINGS_BYTES)?.string()?.let(RoomListing::parseAll)
        }
    } catch (_: IOException) {
        null
    }

    private fun get(path: String): Response =
        client.newCall(Request.Builder().url("$address/$path").headers(headers).build()).execute()

    private companion object {
        const val CHECK_SECONDS = 10L
        const val MAX_LISTINGS_BYTES = 512L * 1024

        // Without the cookies or the name of the app that its other connections carry.
        val client by lazy { OkHttpClient.Builder().callTimeout(CHECK_SECONDS, TimeUnit.SECONDS).build() }
    }
}

/**
 * A server in the order the user wants, which is the one they are tried in.
 *
 * @param name what the user calls their own one, never sent to anybody. Blank when they didn't choose it.
 */
data class ServerChoice(val server: PartyServer, val isEnabled: Boolean = true, val name: String = "")

/** How the choices of the user are saved. */
object ServerChoices {
    private const val APP = "app"
    private const val PUBLIC = "public"
    private const val SYNCPLAY = "syncplay"
    private const val OFF = "-"
    private val LINE_BREAKS = Regex("\\R+")
    private val BUILT_IN =
        listOf(Relay.Animetail, PartyServer.Public, PartyServer.Syncplay).map { ServerChoice(it) }

    /** What tells [server] apart from the others in what is saved. */
    fun idOf(server: PartyServer): String = when (server) {
        is Relay.Animetail -> APP
        is PartyServer.Public -> PUBLIC
        is PartyServer.Syncplay -> SYNCPLAY
        is Relay.Own -> server.address
    }

    /** The ones the app has are always there, also after an update that adds another. */
    fun parse(saved: String): List<ServerChoice> {
        val choices = saved.lines().filter(String::isNotBlank).mapNotNull { line ->
            val id = line.removePrefix(OFF).substringBefore(' ')
            val server = when (id) {
                APP -> Relay.Animetail
                PUBLIC -> PartyServer.Public
                SYNCPLAY -> PartyServer.Syncplay
                else -> id.takeIf { relayAddress(it) == it }?.let(Relay::Own)
            }
            server?.let { ServerChoice(it, !line.startsWith(OFF), name = line.substringAfter(' ', "")) }
        }
        val known = choices.map(ServerChoice::server)
        return (choices + BUILT_IN.filterNot { it.server in known }).distinctBy(ServerChoice::server)
    }

    /**
     * The servers a room uses, in the order of the user.
     *
     * @param ids those chosen for that room, null for the ones that are on.
     */
    fun forRoom(choices: List<ServerChoice>, ids: Set<String>?, hasPassword: Boolean): List<PartyServer> = choices
        .filter { choice -> ids?.contains(idOf(choice.server)) ?: choice.isEnabled }
        .map(ServerChoice::server)
        // Nothing asks for the password there.
        .filterNot { hasPassword && it is PartyServer.Syncplay }

    fun format(choices: List<ServerChoice>): String = choices.joinToString("\n") { (server, isEnabled, name) ->
        val id = idOf(server)
        val line = if (name.isBlank()) id else "$id ${name.trim().replace(LINE_BREAKS, " ")}"
        if (isEnabled) line else OFF + line
    }
}
