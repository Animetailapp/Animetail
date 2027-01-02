package eu.kanade.tachiyomi.ui.download

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class QueueActivityTest {
    private val queue = listOf("download")

    @Test
    fun opensOnMangaWhenOnlyMangaIsQueued() {
        assertEquals(1, initialPage(manga = QueueActivity.of(queue, running = false)))
    }

    @Test
    fun opensOnTheQueueThatIsDownloading() {
        val waiting = QueueActivity.of(queue, running = false)
        val downloading = QueueActivity.of(queue, running = true)
        assertEquals(1, initialPage(anime = waiting, manga = downloading))
        assertEquals(0, initialPage(anime = downloading, manga = waiting))
    }

    @Test
    fun ignoresARunningDownloaderWithNothingQueued() {
        val finished = QueueActivity.of(emptyList<String>(), running = true)
        assertEquals(1, initialPage(anime = finished, manga = QueueActivity.of(queue, running = false)))
    }

    @Test
    fun opensOnAnimeWhenBothQueuesAreTheSame() {
        QueueActivity.entries.forEach { assertEquals(0, initialPage(anime = it, manga = it)) }
    }

    private fun initialPage(
        anime: QueueActivity = QueueActivity.EMPTY,
        manga: QueueActivity = QueueActivity.EMPTY,
    ) = initialQueuePage(anime, manga)
}
