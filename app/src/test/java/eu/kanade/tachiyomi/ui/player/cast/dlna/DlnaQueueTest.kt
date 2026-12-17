package eu.kanade.tachiyomi.ui.player.cast.dlna

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class DlnaQueueTest {

    private fun item(episode: String) = DlnaQueueItem(DlnaMedia("Anime", episode, null), episodeId = 1L)

    private fun DlnaQueue.episodes() = items.map { it.media.subtitle }

    private fun queueOf(vararg episodes: String) =
        episodes.fold(DlnaQueue()) { queue, episode -> queue.append(item(episode)) }

    @Test
    fun `play now with nothing current goes first and keeps the rest`() {
        val queue = queueOf("2", "3").playNow(item("1"))

        assertEquals(listOf("1", "2", "3"), queue.episodes())
        assertEquals("1", queue.current?.media?.subtitle)
        assertEquals("2", queue.next?.media?.subtitle)
    }

    @Test
    fun `play now replaces the current video`() {
        val queue = queueOf("1", "2")

        val replaced = queue.jumpTo(queue.items[1].id).playNow(item("9"))

        assertEquals(listOf("1", "9"), replaced.episodes())
        assertEquals("9", replaced.current?.media?.subtitle)
    }

    @Test
    fun `advance skips videos that failed`() {
        val queue = DlnaQueue().playNow(item("1")).append(item("2")).append(item("3"))

        val advanced = queue.markFailed(queue.items[1].id).advance()

        assertEquals("3", advanced.current?.media?.subtitle)
    }

    @Test
    fun `advance at the end stays on the last video`() {
        val queue = DlnaQueue().playNow(item("1")).advance()

        assertEquals("1", queue.current?.media?.subtitle)
        assertNull(queue.next)
    }

    @Test
    fun `removing an upcoming video lands it in the removed list and restore appends it`() {
        val queue = DlnaQueue().playNow(item("1")).append(item("2")).append(item("3"))
        val removedId = queue.items[1].id

        val removed = queue.remove(removedId)
        assertEquals(listOf("1", "3"), removed.episodes())
        assertEquals(listOf("2"), removed.removed.map { it.media.subtitle })

        assertEquals(listOf("1", "3", "2"), removed.restore(removedId).episodes())
    }

    @Test
    fun `the current video can't be removed`() {
        val queue = DlnaQueue().playNow(item("1"))

        assertEquals(queue, queue.remove(queue.current!!.id))
    }

    @Test
    fun `moving a video keeps the current one current`() {
        val queue = DlnaQueue().playNow(item("1")).append(item("2")).append(item("3"))

        val moved = queue.move(queue.items[2].id, 0)

        assertEquals(listOf("3", "1", "2"), moved.episodes())
        assertEquals("1", moved.current?.media?.subtitle)
    }

    @Test
    fun `forgetting a played video moves the current index back`() {
        val queue = DlnaQueue().playNow(item("1")).append(item("2")).advance()

        val forgotten = queue.forget(queue.items[0].id)

        assertEquals(listOf("2"), forgotten.episodes())
        assertEquals("2", forgotten.current?.media?.subtitle)
    }

    @Test
    fun `playing a removed video puts it after the current one`() {
        val queue = DlnaQueue().playNow(item("1")).append(item("2"))
        val withRemoved = queue.remove(queue.items[1].id)

        val replayed = withRemoved.playRemoved(withRemoved.removed.single().id)

        assertEquals(listOf("1", "2"), replayed.episodes())
        assertEquals("2", replayed.current?.media?.subtitle)
        assertEquals(emptyList<DlnaQueueItem>(), replayed.removed)
    }
}
