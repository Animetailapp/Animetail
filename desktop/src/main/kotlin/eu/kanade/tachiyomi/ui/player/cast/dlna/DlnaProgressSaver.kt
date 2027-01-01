package eu.kanade.tachiyomi.ui.player.cast.dlna

/**
 * Pure JVM progress saver deduplicating DLNA playback updates matching Android's `DlnaProgressSaver`.
 */
class DlnaProgressSaver(
    private val minStepSeconds: Double = 5.0,
    private val onSave: suspend (episodeId: Long, positionMs: Long, durationMs: Long, finished: Boolean) -> Unit,
) {
    private var lastEpisodeId: Long? = null
    private var lastSavedSeconds: Double = -minStepSeconds

    suspend fun onPosition(
        episodeId: Long,
        positionSeconds: Double,
        durationSeconds: Double,
        finished: Boolean = false,
    ) {
        if (episodeId <= 0L) return
        val switched = episodeId != lastEpisodeId
        if (!finished && !switched && kotlin.math.abs(positionSeconds - lastSavedSeconds) < minStepSeconds) return
        lastEpisodeId = episodeId
        lastSavedSeconds = positionSeconds
        onSave(episodeId, (positionSeconds * 1000.0).toLong(), (durationSeconds * 1000.0).toLong(), finished)
    }

    fun reset() {
        lastEpisodeId = null
        lastSavedSeconds = -minStepSeconds
    }
}
