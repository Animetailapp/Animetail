package eu.kanade.tachiyomi.data.watchparty.connection.syncplay

import eu.kanade.tachiyomi.data.watchparty.connection.RoomLink
import eu.kanade.tachiyomi.data.watchparty.connection.RoomStream
import eu.kanade.tachiyomi.data.watchparty.room.HostMessage
import eu.kanade.tachiyomi.data.watchparty.room.Participant
import eu.kanade.tachiyomi.data.watchparty.room.ParticipantMessage
import eu.kanade.tachiyomi.data.watchparty.room.PlaybackState
import eu.kanade.tachiyomi.data.watchparty.room.PlayerStatus
import eu.kanade.tachiyomi.data.watchparty.room.RoomSettings
import eu.kanade.tachiyomi.data.watchparty.room.WatchPartyRoom
import eu.kanade.tachiyomi.ui.watchparty.components.text
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat
import java.io.IOException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread
import kotlin.math.abs

/**
 * A participant that reaches the room through Syncplay, see [SyncplayRoom]. The host doesn't answer there, so this puts
 * together what it would have said with what the server tells.
 *
 * @param now the clock of this device, which is also the one of the room as Syncplay has none.
 */
internal class SyncplayGuest private constructor(
    private val roomId: String,
    private val roomName: String,
    private val syncplay: SyncplayPlace,
    private val now: () -> Long,
) : RoomLink {
    override val openStream: (() -> RoomStream)? = null
    private lateinit var client: SyncplayClient
    private val received = LinkedBlockingQueue<Received>()
    private val hostArrived = CountDownLatch(1)

    // Guarded by this object, as the server and the user change them from different threads.
    private var self: Participant? = null
    private var users = emptyList<SyncplayUser>()
    private var playback: PlaybackState? = null

    private class Received(val message: HostMessage?)

    override fun send(message: ParticipantMessage) {
        when (message) {
            is ParticipantMessage.Join -> synchronized(this) {
                self = Participant(message.participantId, message.name)
                room()?.let { answer(HostMessage.Welcome(NO_TOKEN, it)) }
            }

            is ParticipantMessage.Chat -> write(message.text.replace('\n', ' '))

            is ParticipantMessage.React -> write(message.emoji)

            is ParticipantMessage.Ping -> answer(HostMessage.Pong(message.sentAtMillis, now()))

            else -> Unit
        }
    }

    private fun write(text: String) {
        client.chat(text)
        synchronized(this) { self }?.let { answer(HostMessage.Chat(it.id, text, now())) }
    }

    override fun receive(): HostMessage {
        val next = received.take()
        return next.message ?: run {
            received.add(next)
            throw IOException("The room isn't in Syncplay anymore")
        }
    }

    private fun answer(message: HostMessage) {
        received.add(Received(message))
    }

    private fun room(): WatchPartyRoom? {
        val self = self ?: return null
        val host = users.find(SyncplayUser::isHost) ?: return null
        return WatchPartyRoom(
            id = roomId,
            name = roomName,
            hostId = SyncplayRoom.participantId(host.name),
            settings = RoomSettings(participantsCanVote = false, participantsCanWatchOther = true),
            participants = users.map(::participant) + self,
            content = host.title?.takeIf(String::isNotEmpty)?.let { title ->
                watchedContentOf(title, host.durationSeconds?.takeIf { it > 0 }?.let { (it * 1_000).toLong() })
            },
            playback = playback,
        )
    }

    /** Syncplay only tells where the room is, which is where its host is. */
    private fun participant(user: SyncplayUser): Participant {
        val id = SyncplayRoom.participantId(user.name)
        val playback = playback?.takeIf { user.isHost } ?: return Participant(id, user.name)
        return Participant(
            id = id,
            name = user.name,
            status = if (playback.isPlaying) PlayerStatus.Playing else PlayerStatus.Paused,
            positionMillis = playback.positionMillis,
            atHostMillis = playback.atHostMillis,
        )
    }

    private fun changed() {
        room()?.let { answer(HostMessage.RoomChanged(it)) }
    }

    private val listener = object : SyncplayListener {
        override fun playback() = synchronized(this@SyncplayGuest) { playback }?.toSyncplay(now())

        override fun onPlayback(playback: SyncplayPlayback, isChange: Boolean) = synchronized(this@SyncplayGuest) {
            val known = this@SyncplayGuest.playback
            val told = playback.toRoom(now(), sequence = (known?.sequence ?: 0) + 1)
            // Every second it tells where someone is, which is a bit off for each one.
            val isKnown = known != null &&
                known.isPlaying == told.isPlaying &&
                abs(known.positionAt(now()) - told.positionMillis) < if (isChange) CHANGE_MILLIS else TOLERANCE_MILLIS
            if (!isKnown) {
                this@SyncplayGuest.playback = told
                changed()
            }
        }

        override fun onChat(userName: String, text: String) = answer(
            HostMessage.Chat(SyncplayRoom.participantId(userName), text, now()),
        )

        override fun onUsers(users: List<SyncplayUser>) = synchronized(this@SyncplayGuest) {
            this@SyncplayGuest.users = users
            if (users.any(SyncplayUser::isHost)) {
                hostArrived.countDown()
                changed()
            } else if (hostArrived.count == 0L) {
                close()
            }
        }
    }

    private fun open(userName: String) {
        client = SyncplayClient.connect(syncplay.address, syncplay.roomName, userName, isHost = false, listener)
        thread(name = "watch-party-syncplay-guest", isDaemon = true) {
            try {
                client.run(onEntered = {})
            } catch (e: IOException) {
                logcat(LogPriority.DEBUG, e) { "The connection to Syncplay ended" }
            } finally {
                close()
            }
        }
        if (!hostArrived.await(HOST_SECONDS, TimeUnit.SECONDS)) {
            close()
            throw IOException("The host isn't in Syncplay")
        }
    }

    override fun close() {
        received.add(Received(null))
        client.close()
    }

    companion object {
        private const val NO_TOKEN = ""
        private const val HOST_SECONDS = 8L
        private const val CHANGE_MILLIS = 300L
        private const val TOLERANCE_MILLIS = 3_000L

        /** @throws IOException when the host isn't there. */
        fun connect(
            roomId: String,
            roomName: String,
            place: SyncplayPlace,
            userName: String,
            now: () -> Long,
        ): SyncplayGuest = SyncplayGuest(roomId, roomName, place, now).apply { open(userName) }
    }
}
