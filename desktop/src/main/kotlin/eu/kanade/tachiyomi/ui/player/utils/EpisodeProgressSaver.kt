package eu.kanade.tachiyomi.ui.player.utils

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class EpisodeProgressUpdate(
    val episodeId: Long,
    val lastSecondSeen: Long,
    val totalSeconds: Long,
    val seen: Boolean,
)

/**
 * 1:1 desktop port of Android's `EpisodeProgressSaver`.
 * Serializes episode progress saves with a [Mutex] so an older IO write cannot overwrite a newer
 * `seen = true` update when switching episodes.
 */
class EpisodeProgressSaver(private val update: suspend (EpisodeProgressUpdate) -> Unit) {

    private val mutex = Mutex()

    suspend fun save(progress: EpisodeProgressUpdate) {
        mutex.withLock {
            update(progress)
        }
    }
}
