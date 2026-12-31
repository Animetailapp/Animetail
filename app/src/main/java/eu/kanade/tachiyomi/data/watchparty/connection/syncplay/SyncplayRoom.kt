package eu.kanade.tachiyomi.data.watchparty.connection.syncplay

import eu.kanade.tachiyomi.data.watchparty.room.HostMessage
import eu.kanade.tachiyomi.data.watchparty.room.ParticipantMessage
import eu.kanade.tachiyomi.data.watchparty.room.PlaybackState
import eu.kanade.tachiyomi.data.watchparty.room.WatchPartyRoom
import eu.kanade.tachiyomi.data.watchparty.room.WatchedContent
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat
import java.io.Closeable
import java.io.IOException
import java.util.concurrent.Executors
import java.util.concurrent.RejectedExecutionException
import kotlin.concurrent.thread
import kotlin.math.abs

/**
 * Keeps a room open in Syncplay too, where its users are participants like the others.
 *
 * The room follows its host, so what the users of Syncplay do with the video is undone. Nothing about what is watched
 * or written is sent while there is nobody there.
 *
 * @param ticket the current one of the room, as only those the host invited know where it is in Syncplay.
 * @param now the clock of the room, in milliseconds.
 * @param onMessage receives what each user does, as if it came from this app.
 */
internal class SyncplayRoom(
    private val place: SyncplayPlace,
    private val hostName: String,
    private val ticket: () -> String,
    private val now: () -> Long,
    private val onMessage: (participantId: String, message: ParticipantMessage) -> Unit,
    private val onReachable: (Boolean) -> Unit,
) : Closeable {
    private val sender = Executors.newSingleThreadExecutor {
        Thread(it, "watch-party-syncplay").apply { isDaemon = true }
    }

    @Volatile
    private var client: SyncplayClient? = null

    @Volatile
    private var room: WatchPartyRoom? = null

    @Volatile
    private var isClosed = false

    @Volatile
    private var present = emptySet<String>()

    // What Syncplay knows. Only used from the sender.
    private var knownPlayback: PlaybackState? = null
    private var knownContent: WatchedContent? = null

    fun start() {
        thread(name = "watch-party-syncplay-room", isDaemon = true) {
            while (!isClosed) {
                try {
                    val connected = SyncplayClient.connect(
                        place.address,
                        place.roomName,
                        hostName,
                        isHost = true,
                        listener,
                    )
                    client = connected
                    connected.use { if (!isClosed) it.run(onEntered = { onReachable(true) }) }
                } catch (e: IOException) {
                    logcat(LogPriority.DEBUG, e) { "The room isn't in Syncplay" }
                }
                client = null
                onReachable(false)
                listener.onUsers(emptyList())
                if (!isClosed) Thread.sleep(RETRY_MILLIS)
            }
        }
    }

    fun onRoom(room: WatchPartyRoom) {
        this.room = room
        if (present.isNotEmpty()) onSender(::align)
    }

    /** @param author null when it's the host. */
    fun onChat(chat: HostMessage.Chat, author: String?) {
        if (present.isEmpty() || isFromSyncplay(chat.participantId)) return
        onSender { it.chat(if (author == null) chat.text else "$author: ${chat.text}") }
    }

    /** Tells Syncplay what the room watches, only when it isn't there already. */
    private fun align(client: SyncplayClient) {
        val room = room ?: return
        val content = room.content ?: return
        if (content != knownContent) {
            client.open(content.syncplayTitle(), (content.durationMillis ?: 0) / MILLIS)
            knownContent = content
        }
        val playback = room.playback ?: return
        val nowMillis = now()
        val distance = knownPlayback?.let { abs(it.positionAt(nowMillis) - playback.positionAt(nowMillis)) }
        val isMoved = distance == null || distance > TOLERANCE_MILLIS
        if (!isMoved && knownPlayback?.isPlaying == playback.isPlaying) return
        client.change(playback.toSyncplay(nowMillis), isSeek = isMoved)
        knownPlayback = playback
    }

    private val listener = object : SyncplayListener {
        override fun playback() = room?.playback?.toSyncplay(now())

        override fun onPlayback(playback: SyncplayPlayback, isChange: Boolean) {
            if (!isChange) return
            val changed = playback.toRoom(now(), sequence = 0)
            onSender {
                knownPlayback = changed
                align(it)
            }
        }

        override fun onChat(userName: String, text: String) =
            onMessage(participantId(userName), ParticipantMessage.Chat(text))

        override fun onUsers(users: List<SyncplayUser>) {
            val names = users.mapTo(mutableSetOf(), SyncplayUser::name)
            val before = present
            present = names
            (before - names).forEach { onMessage(participantId(it), ParticipantMessage.Leave) }
            (names - before).forEach {
                onMessage(participantId(it), ParticipantMessage.Join(participantId(it), null, it, ticket()))
            }
            if (before.isEmpty() && names.isNotEmpty()) {
                onSender {
                    knownPlayback = null
                    knownContent = null
                    align(it)
                }
            }
        }
    }

    private fun onSender(action: (SyncplayClient) -> Unit) {
        try {
            sender.execute {
                try {
                    client?.let(action)
                } catch (e: IOException) {
                    logcat(LogPriority.DEBUG, e) { "Syncplay didn't get a message" }
                }
            }
        } catch (_: RejectedExecutionException) {
            // Closed
        }
    }

    override fun close() {
        isClosed = true
        sender.execute { client?.close() }
        sender.shutdown()
    }

    companion object {
        private const val RETRY_MILLIS = 10_000L
        private const val TOLERANCE_MILLIS = 1_500L
        private const val ID_START = "syncplay-"

        fun participantId(userName: String) = ID_START + userName

        fun isFromSyncplay(participantId: String) = participantId.startsWith(ID_START)
    }
}

private const val MILLIS = 1_000.0

internal fun PlaybackState.toSyncplay(nowMillis: Long) = SyncplayPlayback(positionAt(nowMillis) / MILLIS, !isPlaying)

internal fun SyncplayPlayback.toRoom(nowMillis: Long, sequence: Long) =
    PlaybackState((positionSeconds * MILLIS).toLong(), !isPaused, atHostMillis = nowMillis, sequence = sequence)
