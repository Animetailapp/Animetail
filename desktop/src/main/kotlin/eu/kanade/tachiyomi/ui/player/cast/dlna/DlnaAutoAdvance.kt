package eu.kanade.tachiyomi.ui.player.cast.dlna

/**
 * 1:1 desktop port of Android's `DlnaAutoAdvance`.
 */
object DlnaAutoAdvance {
    const val PREPARE_SECONDS = 30.0
    const val ENDED_TOLERANCE_SECONDS = 10.0

    private val ENDED_STATES = setOf("STOPPED", "NO_MEDIA_PRESENT")

    fun isNearEnd(positionSeconds: Double, durationSeconds: Double): Boolean =
        durationSeconds > 0.0 && durationSeconds - positionSeconds <= PREPARE_SECONDS

    fun isAtTheEnd(positionSeconds: Double, durationSeconds: Double): Boolean =
        durationSeconds > 0.0 && durationSeconds - positionSeconds <= ENDED_TOLERANCE_SECONDS

    fun endedAtTheEnd(transportState: String, lastPositionSeconds: Double, durationSeconds: Double): Boolean =
        transportState in ENDED_STATES && isAtTheEnd(lastPositionSeconds, durationSeconds)

    fun movedToPrepared(reportedUri: String?, preparedUrl: String?): Boolean =
        reportedUri != null && preparedUrl != null && DlnaClient.sameUri(reportedUri, preparedUrl)
}
