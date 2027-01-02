package eu.kanade.tachiyomi.ui.watchparty.cast

import kotlin.math.abs

/**
 * What a cast device was asked to do and may not have told yet. It answers after a second or more, and until then what
 * it says would look like its user moving it.
 */
internal class CastCommands {
    private class Command(
        val isPlaying: Boolean,
        val positionMillis: Long,
        val before: CastedVideo,
        val atMillis: Long,
    ) {
        fun positionAt(nowMillis: Long) = positionMillis + if (isPlaying) nowMillis - atMillis else 0
    }

    private var command: Command? = null
    private var isMeasuring = false

    /** How long the device takes to go on playing after a jump, to jump that further. */
    var leadMillis = INITIAL_LEAD_MILLIS
        private set

    fun onPlaying(isPlaying: Boolean, now: CastedVideo, nowMillis: Long) {
        command = Command(isPlaying, now.positionMillis, now, nowMillis)
        isMeasuring = false
    }

    fun onSeek(positionMillis: Long, now: CastedVideo, nowMillis: Long) {
        command = Command(now.isPlaying, positionMillis, now, nowMillis)
        isMeasuring = now.isPlaying
    }

    /** @return [reported], or where the device should be while it hasn't told that it obeyed. */
    fun settle(reported: CastedVideo, nowMillis: Long): CastedVideo {
        val command = command ?: return reported
        if (reported.episodeId != command.before.episodeId) {
            this.command = null
            return reported
        }
        val expected = command.positionAt(nowMillis)
        val hasObeyed = reported.isPlaying == command.isPlaying && !reported.isLoading &&
            !command.isIgnoredBy(reported, nowMillis)
        if (hasObeyed && isMeasuring) {
            leadMillis = (expected - reported.positionMillis).coerceIn(0, MAX_LEAD_MILLIS)
        }
        if (hasObeyed || nowMillis - command.atMillis > MAX_WAIT_MILLIS) {
            this.command = null
            return reported
        }
        return reported.copy(isPlaying = command.isPlaying, positionMillis = expected)
    }

    /** Whether it goes on as if it hadn't been told to jump. */
    private fun Command.isIgnoredBy(reported: CastedVideo, nowMillis: Long): Boolean {
        val isJump = abs(positionMillis - before.positionMillis) > SAME_PLACE_MILLIS
        val wouldBe = before.positionMillis + if (before.isPlaying) nowMillis - atMillis else 0
        return isJump && abs(reported.positionMillis - wouldBe) < SAME_PLACE_MILLIS
    }

    private companion object {
        const val INITIAL_LEAD_MILLIS = 1_000L
        const val MAX_LEAD_MILLIS = 8_000L
        const val MAX_WAIT_MILLIS = 8_000L
        const val SAME_PLACE_MILLIS = 700L
    }
}
