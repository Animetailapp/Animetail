package eu.kanade.tachiyomi.ui.player.cast.dlna

/**
 * When the queue moves on by itself. The renderer reports only position, duration, state and
 * track address, so these rules read the end of an episode from them.
 */
internal object DlnaAutoAdvance {

    /**
     * How long before the end the next episode is resolved and announced. Hoster links such as
     * MEGA's expire within a minute or two, so announcing earlier leaves the TV a dead link.
     */
    const val PREPARE_SECONDS = 30.0

    /** How close to the end a stop still counts as the episode finishing rather than the user stopping it. */
    const val ENDED_TOLERANCE_SECONDS = 10.0

    private val ENDED_STATES = setOf("STOPPED", "NO_MEDIA_PRESENT")

    /** Whether the end is within [PREPARE_SECONDS]. */
    fun isNearEnd(positionSeconds: Double, durationSeconds: Double): Boolean =
        durationSeconds > 0 && durationSeconds - positionSeconds <= PREPARE_SECONDS

    /** Whether the video is close enough to its end for leaving it to count as finishing it. */
    fun isAtTheEnd(positionSeconds: Double, durationSeconds: Double): Boolean =
        durationSeconds > 0 && durationSeconds - positionSeconds <= ENDED_TOLERANCE_SECONDS

    /** Whether the renderer stopped on its own at the end of the episode. */
    fun endedAtTheEnd(transportState: String, lastPositionSeconds: Double, durationSeconds: Double): Boolean =
        transportState in ENDED_STATES && isAtTheEnd(lastPositionSeconds, durationSeconds)

    /** Whether the renderer is already playing [preparedUrl], announced to it with SetNextAVTransportURI. */
    fun movedToPrepared(reportedUri: String?, preparedUrl: String?): Boolean =
        reportedUri != null && preparedUrl != null && DlnaClient.sameUri(reportedUri, preparedUrl)
}
