package eu.kanade.tachiyomi.ui.watchparty.cast

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class CastCommandsTest {
    private val commands = CastCommands()
    private val playing = CastedVideo(1, 60_000, 600_000, isPlaying = true, isLoading = false)

    private fun after(millis: Long) = playing.copy(positionMillis = playing.positionMillis + millis)

    @Test
    fun `what the device says is taken as it is without commands`() {
        assertEquals(playing, commands.settle(playing, 1_000))
    }

    @Test
    fun `a device that hasn't paused yet isn't taken for a user who goes on`() {
        commands.onPlaying(false, playing, nowMillis = 0)
        assertEquals(false, commands.settle(after(500), 500).isPlaying)
        val paused = after(900).copy(isPlaying = false)
        assertEquals(paused, commands.settle(paused, 1_000))
        assertEquals(after(5_000), commands.settle(after(5_000), 5_000))
    }

    @Test
    fun `the position before a jump is ignored until the device jumps`() {
        commands.onSeek(200_000, playing, nowMillis = 0)
        assertEquals(200_500, commands.settle(after(500), 500).positionMillis)
        assertEquals(201_000, commands.settle(after(500).copy(isLoading = true), 1_000).positionMillis)
        val arrived = playing.copy(positionMillis = 200_100)
        assertEquals(arrived, commands.settle(arrived, 2_600))
    }

    @Test
    fun `the next jump makes up for what this one took`() {
        commands.onSeek(200_000, playing, nowMillis = 0)
        commands.settle(playing.copy(positionMillis = 200_100), 2_600)
        assertEquals(2_500, commands.leadMillis)
    }

    @Test
    fun `a device that never obeys is believed in the end`() {
        commands.onPlaying(false, playing, nowMillis = 0)
        assertEquals(true, commands.settle(after(9_000), 9_000).isPlaying)
    }

    @Test
    fun `another episode has nothing to do with the last command`() {
        commands.onSeek(200_000, playing, nowMillis = 0)
        val next = playing.copy(episodeId = 2, positionMillis = 0)
        assertEquals(next, commands.settle(next, 500))
    }
}
