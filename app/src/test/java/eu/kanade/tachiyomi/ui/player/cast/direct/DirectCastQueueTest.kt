package eu.kanade.tachiyomi.ui.player.cast.direct

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DirectCastQueueTest {

    private fun item(id: Int) = DirectCastItem(id, "{}", "Anime", "Episode $id", null, id.toLong())

    private fun DirectCastQueue.ids() = items.map { it.id }

    @Test
    fun `playing now keeps the queued videos after the new one`() {
        val queue = DirectCastQueue().playNow(item(1)).enqueue(item(2)).enqueue(item(3)).playNow(item(4))

        assertEquals(listOf(1, 4, 2, 3), queue.ids())
        assertEquals(4, queue.currentId)
        assertEquals(listOf(2, 3), queue.upcoming.map { it.id })
        assertEquals(1, queue.previous?.id)
    }

    @Test
    fun `next and previous follow the list around the current video`() {
        val queue = DirectCastQueue().playNow(item(1)).enqueue(item(2)).jumpTo(2)

        assertEquals(1, queue.previous?.id)
        assertNull(queue.next)
        assertEquals(2, queue.jumpTo(1).next?.id)
    }

    @Test
    fun `forgetting deletes a played or removed video but never the current one`() {
        val queue = DirectCastQueue().playNow(item(1)).enqueue(item(2)).enqueue(item(3)).jumpTo(2).remove(3)

        assertEquals(listOf(2), queue.forget(1).forget(3).ids())
        assertEquals(emptyList<Int>(), queue.forget(3).removed.map { it.id })
        assertEquals(queue, queue.forget(2))
    }

    @Test
    fun `a removed video goes to the history and can come back at the end`() {
        val removed = DirectCastQueue().playNow(item(1)).enqueue(item(2)).enqueue(item(3)).remove(2)

        assertEquals(listOf(1, 3), removed.ids())
        assertEquals(listOf(2), removed.removed.map { it.id })
        assertEquals(listOf(1, 3, 2), removed.restore(2).ids())
        assertEquals(emptyList<Int>(), removed.restore(2).removed.map { it.id })
    }

    @Test
    fun `after losing the device every link is checked, in the same order`() {
        val queue = DirectCastQueue().playNow(item(1)).enqueue(item(2)).enqueue(item(3)).remove(3).withLinksUnchecked()

        assertEquals(listOf(1, 2), queue.ids())
        assertEquals(1, queue.currentId)
        assertTrue((queue.items + queue.removed).all { it.linkUnchecked })
    }

    @Test
    fun `the current video can't be removed but others can`() {
        val queue = DirectCastQueue().playNow(item(1)).enqueue(item(2))

        assertEquals(listOf(1, 2), queue.remove(1).ids())
        assertEquals(listOf(1), queue.remove(2).ids())
    }

    @Test
    fun `moving clamps to the list bounds`() {
        val queue = DirectCastQueue().playNow(item(1)).enqueue(item(2)).enqueue(item(3))

        assertEquals(listOf(1, 3, 2), queue.move(3, 1).ids())
        assertEquals(listOf(2, 3, 1), queue.move(1, 99).ids())
    }

    @Test
    fun `an empty queue has everything upcoming and nothing current`() {
        val queue = DirectCastQueue().enqueue(item(1))

        assertNull(queue.current)
        assertNull(queue.next)
        assertEquals(listOf(1), queue.upcoming.map { it.id })
    }

    @Test
    fun `the same episode from a fresh link is still the current one`() {
        val queue = DirectCastQueue().playNow(item(1)).enqueue(item(2))

        assertTrue(queue.isCurrentEpisode(item(1)))
        assertTrue(queue.isCurrentEpisode(item(9).copy(episodeId = 1L)))
        assertFalse(queue.isCurrentEpisode(item(2)))
        assertFalse(DirectCastQueue().isCurrentEpisode(item(1)))
    }

    @Test
    fun `items read their titles, cover and episode from the load request`() {
        val request = """
            {"media":{"contentId":"http://x","metadata":{"title":"Frieren","subtitle":"Episode 3",
            "images":[{"url":"http://cover"}]},"customData":{"episodeId":42}},"autoplay":true}
        """.trimIndent()

        val parsed = DirectCastItem.fromLoadRequest(7, request)

        assertEquals(
            DirectCastItem(7, request, "Frieren", "Episode 3", "http://cover", 42L, contentId = "http://x"),
            parsed,
        )
    }
}
