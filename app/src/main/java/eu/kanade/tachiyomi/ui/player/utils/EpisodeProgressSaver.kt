package eu.kanade.tachiyomi.ui.player.utils

import eu.kanade.tachiyomi.data.database.models.anime.Episode
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import tachiyomi.domain.items.episode.model.EpisodeUpdate

/**
 * Saves an episode's progress (last second seen and whether it's seen) one save at a time, each
 * with the episode's state when it runs.
 *
 * The player saves on every second from its own coroutine on an IO thread, so two saves can run at
 * once. Without this, a save that read the episode just before it was marked seen could reach the
 * database after the save that marked it, and the episode would stay unseen. Usually a later second
 * saves it again, but not when the player leaves the episode right after marking it, as when the
 * ending starts the next episode.
 */
class EpisodeProgressSaver(private val update: suspend (EpisodeUpdate) -> Unit) {

    private val mutex = Mutex()

    suspend fun save(episode: Episode) {
        mutex.withLock {
            update(
                EpisodeUpdate(
                    id = episode.id!!,
                    seen = episode.seen,
                    bookmark = episode.bookmark,
                    fillermark = episode.fillermark,
                    lastSecondSeen = episode.last_second_seen,
                    totalSeconds = episode.total_seconds,
                ),
            )
        }
    }
}
