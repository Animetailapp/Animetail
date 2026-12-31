package eu.kanade.tachiyomi.data.watchparty

import eu.kanade.tachiyomi.data.watchparty.room.HostedRoom
import eu.kanade.tachiyomi.data.watchparty.room.ParticipantMessage
import eu.kanade.tachiyomi.data.watchparty.room.PlaybackState
import eu.kanade.tachiyomi.data.watchparty.sync.PlaybackSync
import eu.kanade.tachiyomi.data.watchparty.sync.SyncAction
import kotlin.math.abs

/**
 * Tells what the user did with the player since the room's last state, or null when it's where it should be.
 *
 * Comparing the player with the room finds every way of moving it: buttons, gestures, chapters or the notification. A
 * host whose video is loading pauses the room, so nobody gets ahead.
 */
internal fun hostChange(
    room: PlaybackState?,
    player: PlayerSnapshot,
    nowMillis: Long,
): ParticipantMessage.ControlPlayback? {
    val isPlaying = player.isPlaying && !player.isLoading
    // The room refuses any other, and would miss the pauses and seeks that come with it.
    val speed = player.speed.coerceIn(HostedRoom.SPEEDS)
    val isInPlace = room != null &&
        room.isPlaying == isPlaying &&
        room.speed == speed &&
        abs(room.positionAt(nowMillis) - player.positionMillis) < HOST_TOLERANCE_MILLIS
    return if (isInPlace) null else ParticipantMessage.ControlPlayback(player.positionMillis, isPlaying, speed)
}

private const val HOST_TOLERANCE_MILLIS = 1_000L

/** Keeps the player of a participant where the room is, unless its user pauses it. */
internal class PartyFollower {
    private val sync = PlaybackSync()
    private var sequence: Long? = null
    private var wasSetPlaying: Boolean? = null

    /** The user paused while the room was playing. */
    var isPausedByUser = false
        private set

    private var wasInPlace = false
    private var isAtOwnPace = false

    /** The video still has to go once to where the room is. */
    private var needsCatchingUp = true

    /** @return whether the user moved the video, which goes back to where the room is. */
    fun follow(room: PlaybackState, player: PartyPlayer, snapshot: PlayerSnapshot, hostMillis: Long): Boolean {
        if (isAtOwnPace) resume()
        isAtOwnPace = false
        needsCatchingUp = false
        if (snapshot.isOpening || hasEnded(room, snapshot, hostMillis)) {
            resume()
            return false
        }
        val distance = abs(room.positionAt(hostMillis) - snapshot.positionMillis)
        val wasMovedByUser = room.sequence == sequence && wasInPlace && distance > MIN_USER_MOVE_MILLIS
        if (room.sequence != sequence) {
            sequence = room.sequence
            sync.onRoomPlaybackChanged()
        } else if (wasSetPlaying == true && room.isPlaying) {
            isPausedByUser = !snapshot.isPlaying
        }
        // Playing again counts also while the room is paused.
        if (snapshot.isPlaying) isPausedByUser = false
        // Moving the video while apart from the room is up to the user.
        wasInPlace = !isPausedByUser && !snapshot.isLoading && distance < IN_PLACE_MILLIS
        if (isPausedByUser) return false

        if (snapshot.isPlaying != room.isPlaying) player.setPlaying(room.isPlaying)
        wasSetPlaying = room.isPlaying
        when (val action = sync.correct(room, snapshot.positionMillis, hostMillis, snapshot.isLoading)) {
            is SyncAction.None -> Unit
            is SyncAction.Seek -> player.seekTo(action.positionMillis.coerceAtMost(snapshot.durationMillis))
            is SyncAction.ChangeSpeed -> if (snapshot.speed != action.speed) player.setSpeed(action.speed)
        }
        return wasMovedByUser
    }

    /** The video ran out while the room goes on, as those of other sources can be a bit shorter. */
    private fun hasEnded(room: PlaybackState, snapshot: PlayerSnapshot, hostMillis: Long): Boolean {
        val end = snapshot.durationMillis - END_MARGIN_MILLIS
        return !snapshot.isPlaying && snapshot.positionMillis >= end && room.positionAt(hostMillis) >= end
    }

    /**
     * Leaves the player to its user. It only goes to where the room is when the video opens or after [resume], so a slow
     * connection isn't made worse by seeks and speed changes.
     */
    fun goAtOwnPace(room: PlaybackState, player: PartyPlayer, snapshot: PlayerSnapshot, hostMillis: Long) {
        if (!isAtOwnPace) {
            isAtOwnPace = true
            isPausedByUser = false
            // Keeping up may have left it slightly faster or slower.
            if (snapshot.speed != room.speed) player.setSpeed(room.speed)
        }
        if (!needsCatchingUp || snapshot.isLoading) return
        needsCatchingUp = false
        player.seekTo(room.positionAt(hostMillis).coerceAtMost(snapshot.durationMillis))
    }

    /** Goes back to where the room is. */
    fun resume() {
        needsCatchingUp = true
        isPausedByUser = false
        wasSetPlaying = null
        wasInPlace = false
        sync.onRoomPlaybackChanged()
    }

    private companion object {
        const val IN_PLACE_MILLIS = 1_000L
        const val MIN_USER_MOVE_MILLIS = 4_000L
        const val END_MARGIN_MILLIS = 1_500L
    }
}
