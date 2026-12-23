package eu.kanade.tachiyomi.data.backup.models

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import tachiyomi.domain.entries.anime.model.Anime

class BackupAnimeViewerFlagsTest {

    @Test
    fun `a truncated airing time doesn't come back as a date in 2106`() {
        val introLength = 0x55
        val airingEpisode = 12 shl 8
        // What older backups stored: the low 32 bits of the flags, with the airing time's top byte setting the sign.
        val backup = BackupAnime(
            source = 1,
            url = "/anime",
            viewer_flags =
            0xE8000000.toInt() or airingEpisode or introLength,
        )

        val anime = backup.getAnimeImpl()

        assertEquals(0L, anime.nextEpisodeAiringAt)
        assertEquals(12, anime.nextEpisodeToAir)
        assertEquals(introLength, anime.skipIntroLength)
    }
}
