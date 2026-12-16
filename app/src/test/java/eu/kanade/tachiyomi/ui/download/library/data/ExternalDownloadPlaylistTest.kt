package eu.kanade.tachiyomi.ui.download.library.data

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ExternalDownloadPlaylistTest {
    @Test
    fun `playlist keeps selected order and episode metadata without allowing extra lines`() {
        val playlist = buildString {
            writeDownloadPlaylist(
                "Descargas\nAnime",
                listOf(
                    ExternalPlaylistEntry("content://downloads/2", "Título A – Episodio 2", 1260),
                    ExternalPlaylistEntry("content://downloads/1", "Título B – Episodio 1\r\nParte 2", null),
                ),
            )
        }

        assertEquals(
            listOf(
                "#EXTM3U",
                "#PLAYLIST:Descargas Anime",
                "#EXTINF:1260,Título A – Episodio 2",
                "content://downloads/2",
                "#EXTINF:-1,Título B – Episodio 1  Parte 2",
                "content://downloads/1",
                "",
            ),
            playlist.lines(),
        )
    }
}
