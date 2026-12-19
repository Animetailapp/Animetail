package eu.kanade.tachiyomi.data.backup.restore.restorers

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import tachiyomi.domain.entries.anime.model.Anime

class MergeRestoredAnimeTest {

    private val airingAt = 1_766_000_000L
    private val existing = Anime.create().copy(
        id = 7,
        version = 5,
        viewerFlags = (airingAt shl 24) or (12L shl 8) or 0x55,
    )

    @Test
    fun `a newer backup keeps the local airing time`() {
        val backup = Anime.create().copy(version = 9, viewerFlags = (13L shl 8) or 0x10)

        val restored = mergeRestoredAnime(backup = backup, existing = existing)

        assertEquals(7, restored.id)
        assertEquals(9, restored.version)
        assertEquals(airingAt, restored.nextEpisodeAiringAt)
    }

    @Test
    fun `an older backup keeps the local airing time and restores its own flags`() {
        val backup = Anime.create().copy(version = 2, viewerFlags = (13L shl 8) or 0x10)

        val restored = mergeRestoredAnime(backup = backup, existing = existing)

        assertEquals(7, restored.id)
        assertEquals(5, restored.version)
        assertEquals(airingAt, restored.nextEpisodeAiringAt)
        assertEquals(13, restored.nextEpisodeToAir)
        assertEquals(0x10, restored.skipIntroLength)
    }
}
