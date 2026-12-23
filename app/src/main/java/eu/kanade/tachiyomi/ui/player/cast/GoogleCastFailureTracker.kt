package eu.kanade.tachiyomi.ui.player.cast

/**
 * Tells which queued video a receiver's error is about, as the error doesn't name it: in a queue the
 * receiver may have moved on to the next video by the time it arrives.
 */
internal class GoogleCastFailureTracker {

    data class Failure(val itemId: Int, val positionMs: Long?)

    private class Item(val id: Int) {
        var played = false
        var playing = false
        var positionMs = 0L
        var durationMs = 0L
        var rate = 1.0
        var updatedAtMs = 0L

        // The receiver only reports changes, so the position while it plays is worked out from the last one.
        fun positionAt(nowMs: Long): Long {
            val position = if (playing) positionMs + ((nowMs - updatedAtMs) * rate).toLong() else positionMs
            return if (durationMs > 0) position.coerceAtMost(durationMs) else position
        }
    }

    private var current: Item? = null
    private var previous: Item? = null
    private var changedAtMs = 0L
    private var jumpedAtMs = Long.MIN_VALUE / 2
    private val resumedAt = mutableMapOf<Int, Long>()

    fun onStatus(itemId: Int, playing: Boolean, positionMs: Long, durationMs: Long, rate: Double, nowMs: Long) {
        if (current?.id != itemId) {
            // A video chosen by the user leaves the one before it unfinished too.
            previous = current?.takeIf { nowMs - jumpedAtMs > JUMP_WINDOW_MS }?.apply {
                this.positionMs = positionAt(nowMs)
                this.playing = false
            }
            current = Item(itemId)
            changedAtMs = nowMs
        }
        current?.apply {
            this.playing = playing
            if (playing) played = true
            this.positionMs = positionMs
            this.durationMs = durationMs
            this.rate = rate
            updatedAtMs = nowMs
        }
    }

    /** The user picked another video, so the one that stops playing didn't fail. */
    fun onJump(nowMs: Long) {
        jumpedAtMs = nowMs
    }

    /** The video that failed and where, or null if the error isn't about one that has to be recovered. */
    fun onError(nowMs: Long): Failure? {
        val left = previous
        previous = null
        if (left != null && !left.played) return Failure(left.id, positionMs = null)
        if (left != null && nowMs - changedAtMs <= ERROR_DELAY_MS && !left.finishedAt(nowMs)) {
            return Failure(left.id, left.positionMs)
        }
        val failed = current ?: return null
        if (!failed.played) return Failure(failed.id, positionMs = null)
        return if (failed.finishedAt(nowMs)) null else Failure(failed.id, failed.positionAt(nowMs))
    }

    /**
     * Whether to play the same video again from where it failed. Not twice around the same position:
     * the file or the link is then what fails.
     */
    fun shouldResume(failure: Failure): Boolean {
        val positionMs = failure.positionMs ?: return false
        val lastMs = resumedAt[failure.itemId]
        if (lastMs != null && positionMs < lastMs + MIN_PROGRESS_MS) return false
        resumedAt[failure.itemId] = positionMs
        return true
    }

    private fun Item.finishedAt(nowMs: Long): Boolean =
        durationMs > 0 && positionAt(nowMs) >= durationMs - END_MARGIN_MS

    private companion object {
        const val ERROR_DELAY_MS = 5_000L
        const val JUMP_WINDOW_MS = 5_000L
        const val END_MARGIN_MS = 10_000L
        const val MIN_PROGRESS_MS = 60_000L
    }
}
