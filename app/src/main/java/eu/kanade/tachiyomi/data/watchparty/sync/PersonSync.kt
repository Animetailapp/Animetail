package eu.kanade.tachiyomi.data.watchparty.sync

import eu.kanade.tachiyomi.data.watchparty.room.Participant
import eu.kanade.tachiyomi.data.watchparty.room.WatchPartyRoom
import kotlin.math.abs

/**
 * How far behind the room [participant] is, negative when it's ahead and 0 when they go together.
 *
 * @return null when it isn't watching what the room does.
 */
fun WatchPartyRoom.millisBehind(participant: Participant, hostMillis: Long): Long? {
    val playback = playback?.takeIf { participant.isConnected && participant.id != hostId } ?: return null
    val position = participant.positionAt(hostMillis, playback.speed) ?: return null
    val behind = playback.positionAt(hostMillis) - position
    return if (abs(behind) <= REPORT_MARGIN_MILLIS) 0 else behind
}

/** Each device only tells where it is when it's further than this from what the others expect. */
const val REPORT_MARGIN_MILLIS = 2_000L
