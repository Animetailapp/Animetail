package eu.kanade.tachiyomi.data.connections.discord.log

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import tachiyomi.domain.items.episode.model.Episode

class FinishedEntryTest {

    private val last = episode(id = 2, number = 2.0)

    @Test
    fun `is finished when only the episode just seen was left`() {
        assertTrue(listOf(episode(id = 1, number = 1.0, seen = true), last).areAllSeenAfter(last))
    }

    @Test
    fun `isn't finished while another episode is unseen`() {
        assertFalse(listOf(episode(id = 1, number = 1.0), last).areAllSeenAfter(last))
    }

    @Test
    fun `other versions of a seen episode don't count`() {
        val otherVersion = episode(id = 3, number = 2.0)

        assertTrue(listOf(last, otherVersion).areAllSeenAfter(last))
    }

    @Test
    fun `an unseen episode without a number counts`() {
        assertFalse(listOf(last, episode(id = 4, number = -1.0)).areAllSeenAfter(last))
    }

    private fun episode(id: Long, number: Double, seen: Boolean = false) =
        Episode.create().copy(id = id, episodeNumber = number, seen = seen)
}
