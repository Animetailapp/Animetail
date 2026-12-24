package eu.kanade.tachiyomi.ui.player.cast.dlna

import android.content.Context
import android.os.SystemClock
import eu.kanade.tachiyomi.ui.player.cast.CastWatchedEpisode
import eu.kanade.tachiyomi.ui.player.cast.EpisodeProgressWrites
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat

/** Records what the renderer has played of the queue's episodes, as the player would. */
internal class DlnaProgressSaver(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var lastSavedAt = 0L

    /** Saves the position of [item] at most every [INTERVAL_MS]. */
    fun onPosition(item: DlnaQueueItem, positionSeconds: Double, durationSeconds: Double) {
        val now = SystemClock.elapsedRealtime()
        if (now - lastSavedAt < INTERVAL_MS || positionSeconds <= 0) return
        lastSavedAt = now
        save(item, positionSeconds, durationSeconds, finished = false)
    }

    /** Saves [item] as watched to the end, or at [positionSeconds] when the user left it early. */
    fun onLeft(item: DlnaQueueItem, positionSeconds: Double, durationSeconds: Double, finished: Boolean) {
        lastSavedAt = 0L
        save(item, positionSeconds, durationSeconds, finished)
    }

    private fun save(item: DlnaQueueItem, positionSeconds: Double, durationSeconds: Double, finished: Boolean) {
        val episodeId = item.episodeId ?: return
        if (durationSeconds <= 0) return
        val revision = EpisodeProgressWrites.shared.revision(episodeId)
        scope.launch {
            try {
                CastWatchedEpisode(context).save(
                    episodeId = episodeId,
                    sourceId = item.sourceId,
                    progressMs = (positionSeconds * MS_PER_SECOND).toLong(),
                    durationMs = (durationSeconds * MS_PER_SECOND).toLong(),
                    revision = revision,
                    finished = finished,
                )
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                logcat(LogPriority.ERROR, e) { "DLNA: could not save the progress of episode $episodeId" }
            }
        }
    }

    private companion object {
        const val INTERVAL_MS = 10_000L
        const val MS_PER_SECOND = 1000
    }
}
