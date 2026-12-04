package eu.kanade.tachiyomi.ui.player.utils

import eu.kanade.tachiyomi.data.database.models.anime.EpisodeImpl
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import tachiyomi.domain.items.episode.model.EpisodeUpdate

class EpisodeProgressSaverTest {

    @Test
    fun `a save started before the episode was marked seen doesn't land after the one that marks it`() = runTest {
        val episode = EpisodeImpl().apply {
            id = 1
            last_second_seen = 120_000
            total_seconds = 150_000
        }
        val firstWrite = CompletableDeferred<Unit>()
        val written = mutableListOf<EpisodeUpdate>()
        var writes = 0
        val saver = EpisodeProgressSaver { update ->
            // The database write of the first save is slow
            if (writes++ == 0) firstWrite.await()
            written += update
        }

        // The regular save of second 120 starts...
        launch { saver.save(episode) }
        runCurrent()
        // ...then the ending starts the next episode, marking this one seen and saving it again
        episode.seen = true
        episode.last_second_seen = 150_000
        launch { saver.save(episode) }
        runCurrent()
        firstWrite.complete(Unit)
        runCurrent()

        assertEquals(
            EpisodeUpdate(
                id = 1,
                seen = true,
                bookmark = false,
                fillermark = false,
                lastSecondSeen = 150_000,
                totalSeconds = 150_000,
            ),
            written.last(),
        )
    }
}
