package eu.kanade.tachiyomi.ui.player.cast.components.queue

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class CastQueueSnapshotTest {

    private fun split(currentIndex: Int) = CastQueueSnapshot.split(listOf(10, 11, 12, 13), currentIndex) { id, index ->
        CastQueueEntry(id = id, queueIndex = index, episode = "Episode $id", series = null, imageUrl = null)
    }

    @Test
    fun `videos before the current one count as played and the rest as upcoming`() {
        val queue = split(currentIndex = 1)

        assertEquals(listOf(10), queue.played.map { it.id })
        assertEquals(11, queue.current?.id)
        assertEquals(listOf(12, 13), queue.upcoming.map { it.id })
        assertEquals(listOf(2, 3), queue.upcoming.map { it.queueIndex })
    }

    @Test
    fun `with nothing current every video is still to play`() {
        val queue = split(currentIndex = -1)

        assertNull(queue.current)
        assertEquals(4, queue.upcoming.size)
    }
}
