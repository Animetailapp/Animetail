package eu.kanade.tachiyomi.ui.player.cast

import eu.kanade.tachiyomi.animesource.model.Track
import eu.kanade.tachiyomi.animesource.model.Video
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class HlsFormatProbeTest {

    @Test
    fun `a list of segments is a media playlist`() {
        assertTrue(probe("#EXTM3U\n#EXTINF:10.000,\nseg-1-v1.ts\n#EXT-X-ENDLIST").isMediaPlaylist(URL))
    }

    @Test
    fun `a list of versions already says where its audio is`() {
        assertFalse(probe("#EXTM3U\n#EXT-X-STREAM-INF:BANDWIDTH=1,AUDIO=\"a\"\nindex-v1.m3u8").isMediaPlaylist(URL))
    }

    @Test
    fun `a playlist the host refuses isn't joined with anything`() {
        assertFalse(probe("", code = 403).isMediaPlaylist(URL))
    }

    @Test
    fun `only the audio playlists of a silent HLS video are separate`() {
        val probe = probe("#EXTM3U\n#EXTINF:10.000,\nseg-1-v1.ts\n#EXT-X-ENDLIST")
        val audio = Track("https://cdn.example/index-a1.m3u8", "Audio")
        fun video(url: String) =
            Video(videoUrl = url, audioTracks = listOf(audio, Track("https://cdn.example/audio.aac", "Other")))

        assertEquals(listOf(audio), probe.separateAudioOf(video("https://cdn.example/index-v1.m3u8"), URL))
        assertEquals(emptyList<Track>(), probe.separateAudioOf(video("https://cdn.example/video.mp4"), URL))
    }

    private fun probe(playlist: String, code: Int = 200) = HlsFormatProbe(
        OkHttpClient.Builder().addInterceptor { chain ->
            Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).message("")
                .code(code).body(playlist.toResponseBody()).build()
        }.build(),
    )

    private companion object {
        const val URL = "http://phone/index-v1.m3u8"
    }
}
