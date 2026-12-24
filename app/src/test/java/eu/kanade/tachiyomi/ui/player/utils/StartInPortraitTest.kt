package eu.kanade.tachiyomi.ui.player.utils

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.nio.file.Files

class StartInPortraitTest {

    private fun decide(
        autoPortrait: Boolean = true,
        chosen: Boolean = false,
        anime: Boolean? = null,
        source: Boolean? = null,
    ) = shouldStartInPortrait(autoPortrait, chosen, anime, source)

    @Test
    fun `anime remembered as vertical starts in portrait`() {
        assertEquals(true, decide(anime = true))
    }

    @Test
    fun `anime remembered as horizontal wins over a vertical source`() {
        assertEquals(false, decide(anime = false, source = true))
    }

    @Test
    fun `unknown anime follows its source`() {
        assertEquals(true, decide(source = true))
        assertEquals(false, decide(source = false))
    }

    @Test
    fun `nothing remembered keeps the default`() {
        assertEquals(false, decide())
    }

    @Test
    fun `setting off keeps the default`() {
        assertEquals(false, decide(autoPortrait = false, anime = true))
    }

    @Test
    fun `orientation chosen in the player wins`() {
        assertEquals(false, decide(chosen = true, anime = true))
    }

    @Test
    fun `memory keeps shapes per anime and source and survives a restart`() {
        val file = Files.createTempDirectory("vertical").resolve("vertical_videos.json").toFile()
        VerticalVideoMemory(file).remember(animeId = 1, sourceId = 10, vertical = true)

        val reloaded = VerticalVideoMemory(file)
        assertEquals(true, reloaded.ofAnime(1))
        assertEquals(true, reloaded.ofSource(10))
        assertEquals(null, reloaded.ofAnime(2))
    }

    @Test
    fun `memory drops the oldest entries past its limit`() {
        val file = Files.createTempDirectory("vertical").resolve("vertical_videos.json").toFile()
        val memory = VerticalVideoMemory(file, maxEntries = 3)
        (1L..3L).forEach { memory.remember(animeId = it, sourceId = 10, vertical = true) }

        assertEquals(null, memory.ofAnime(1))
        assertEquals(true, memory.ofAnime(3))
    }
}
