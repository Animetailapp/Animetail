package eu.kanade.tachiyomi.data.watchparty.open

import android.os.SystemClock
import eu.kanade.tachiyomi.data.watchparty.connection.PartyServer
import eu.kanade.tachiyomi.data.watchparty.connection.Relay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.isActive
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.runInterruptible
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat
import java.io.IOException
import kotlin.math.abs

/** Finds the rooms their hosts show to everybody, in all of [servers] at once. */
internal class OpenRooms(servers: List<PartyServer>) {
    // Syncplay doesn't tell which rooms it has.
    private val servers = servers.filter { it is Relay || it is PartyServer.Public }

    /** For as long as it's collected. */
    fun find(): Flow<RoomSearch<OpenRoom>> = channelFlow {
        val found = FoundRooms(servers)
        var isSearching = true

        fun update(change: (nowMillis: Long) -> Unit) = synchronized(found) {
            val now = SystemClock.elapsedRealtime()
            change(now)
            trySend(RoomSearch(found.rooms(now), isSearching))
        }

        update {}
        val firstAnswers = servers.map { server ->
            when (server) {
                is Relay -> {
                    suspend fun ask() {
                        val listings = runInterruptible(Dispatchers.IO) { server.listings() } ?: return
                        update { found.replace(server, listings, it) }
                    }
                    launch { ask() }.also { first ->
                        launch {
                            first.join()
                            while (isActive) {
                                delay(REPEAT_MILLIS)
                                ask()
                            }
                        }
                    }
                }

                else -> {
                    launch(Dispatchers.IO) { askHosts { listing -> update { found.add(server, listing, it) } } }
                    launch { delay(FIRST_ANSWERS_MILLIS) }
                }
            }
        }
        firstAnswers.joinAll()
        update { isSearching = false }
        while (isActive) {
            delay(REPEAT_MILLIS)
            update {}
        }
    }.conflate()

    /** Each host answers by itself through the public servers. */
    private suspend fun askHosts(onListing: (RoomListing) -> Unit) {
        val board = RoomBoard.open(
            RoomBoard.VISITORS,
            onMessage = { message ->
                RoomListing.parse(message.decodeToString())
                    ?.takeIf { abs(System.currentTimeMillis() - it.at) < MAX_CLOCK_DIFFERENCE_MILLIS }
                    ?.let(onListing)
            },
        )
        board.use {
            try {
                runInterruptible { board.awaitReachable() }
            } catch (e: IOException) {
                logcat(LogPriority.DEBUG, e) { "Open rooms can't be searched for in the public servers yet" }
            }
            while (true) {
                board.pass(RoomBoard.HOSTS, RoomBoard.QUESTION, everywhere = true)
                // By then the slower servers are connected too.
                delay(SECOND_QUESTION_MILLIS)
                board.pass(RoomBoard.HOSTS, RoomBoard.QUESTION, everywhere = true)
                delay(REPEAT_MILLIS)
            }
        }
    }

    private companion object {
        const val REPEAT_MILLIS = 60_000L
        const val SECOND_QUESTION_MILLIS = 5_000L
        const val FIRST_ANSWERS_MILLIS = 8_000L

        /** The clocks of two devices are rarely the same, and nobody repeats a listing for longer than this. */
        const val MAX_CLOCK_DIFFERENCE_MILLIS = 600_000L
    }
}
