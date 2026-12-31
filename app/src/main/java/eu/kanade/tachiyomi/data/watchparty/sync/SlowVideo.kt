package eu.kanade.tachiyomi.data.watchparty.sync

/** What can be done when the video of this device can't keep up with the room. */
enum class SlowVideoHelp { OtherServer, Download, OwnPace }

/**
 * Notices when the video of a participant loads too often or falls behind the room.
 *
 * It only counts with what the player already tells, so it doesn't measure the network nor cost anything.
 */
internal class SlowVideoDetector {
    private val stalls = ArrayDeque<Stall>()
    private var loadingSince: Long? = null
    private var behindSince: Long? = null
    private var quietUntil = 0L

    /**
     * @param isExpected the video loads because someone moved it.
     * @param millisBehind the room, null when it doesn't matter.
     * @return whether the user should be told.
     */
    fun check(nowMillis: Long, isLoading: Boolean, isExpected: Boolean, millisBehind: Long?): Boolean {
        onLoading(nowMillis, isLoading, isExpected)
        val isBehind = millisBehind != null && millisBehind > FAR_BEHIND_MILLIS
        behindSince = if (isBehind) behindSince ?: nowMillis else null
        while (stalls.isNotEmpty() && nowMillis - stalls.first().endedAt > WINDOW_MILLIS) stalls.removeFirst()

        val currentStall = loadingSince?.let { nowMillis - it } ?: 0
        val isSlow = stalls.size >= MAX_STALLS ||
            stalls.sumOf(Stall::millis) + currentStall >= MAX_LOADING_MILLIS ||
            behindSince?.let { nowMillis - it >= MAX_BEHIND_MILLIS } == true
        return isSlow && nowMillis >= quietUntil
    }

    private fun onLoading(nowMillis: Long, isLoading: Boolean, isExpected: Boolean) {
        val since = loadingSince
        when {
            isLoading && since == null && !isExpected -> loadingSince = nowMillis

            !isLoading && since != null -> {
                loadingSince = null
                val millis = nowMillis - since
                if (millis >= MIN_STALL_MILLIS) stalls += Stall(nowMillis, millis)
            }
        }
    }

    /** The user already knows, so it takes a while to say it again. */
    fun onAnswered(nowMillis: Long) {
        reset()
        quietUntil = nowMillis + QUIET_MILLIS
    }

    /** What was noticed is of another video. */
    fun reset() {
        stalls.clear()
        loadingSince = null
        behindSince = null
    }

    private class Stall(val endedAt: Long, val millis: Long)

    private companion object {
        const val WINDOW_MILLIS = 120_000L
        const val MIN_STALL_MILLIS = 1_000L
        const val MAX_STALLS = 3
        const val MAX_LOADING_MILLIS = 25_000L
        const val FAR_BEHIND_MILLIS = 8_000L
        const val MAX_BEHIND_MILLIS = 20_000L
        const val QUIET_MILLIS = 300_000L
    }
}
