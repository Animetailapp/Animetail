package eu.kanade.tachiyomi.ui.player.cast

import com.google.android.gms.cast.HlsSegmentFormat
import com.google.android.gms.cast.HlsVideoSegmentFormat
import io.kotest.matchers.shouldBe
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.jupiter.api.Test

class HlsSegmentFormatsTest {

    @Test
    fun `muxed MPEG-TS segments are cast as TS`() {
        val playlist = """
            #EXTM3U
            #EXT-X-TARGETDURATION:12
            #EXTINF:12.0,
            seg-1-v1-a1.ts?t=abc
            #EXT-X-ENDLIST
        """.trimIndent()

        HlsSegmentFormats.detect(playlist, audioPlaylist = null) shouldBe HlsSegmentFormats.MPEG_TS
    }

    @Test
    fun `segments disguised as images are still TS`() {
        val playlist = "#EXTM3U\n#EXTINF:10,\nhttps://cdn.example/part1.jpg\n#EXT-X-ENDLIST"

        HlsSegmentFormats.detect(playlist, audioPlaylist = null) shouldBe HlsSegmentFormats.MPEG_TS
    }

    @Test
    fun `an initialization segment means fMP4`() {
        val playlist = """
            #EXTM3U
            #EXT-X-MAP:URI="init.bin"
            #EXTINF:6.0,
            chunk-1.bin
        """.trimIndent()

        HlsSegmentFormats.detect(playlist, audioPlaylist = null) shouldBe
            HlsSegmentFormats(HlsSegmentFormat.FMP4, HlsVideoSegmentFormat.FMP4)
    }

    @Test
    fun `a separate audio track decides the audio format`() {
        val video = "#EXTM3U\n#EXTINF:6,\nvideo-1.m4s"
        val audio = "#EXTM3U\n#EXTINF:6,\naudio-1.aac"

        HlsSegmentFormats.detect(video, audio) shouldBe
            HlsSegmentFormats(HlsSegmentFormat.AAC, HlsVideoSegmentFormat.FMP4)
    }

    @Test
    fun `the audio playlist comes from the audio rendition`() {
        val master = """
            #EXTM3U
            #EXT-X-MEDIA:TYPE=SUBTITLES,GROUP-ID="subs",NAME="es",URI="subs/es.m3u8"
            #EXT-X-MEDIA:TYPE=AUDIO,GROUP-ID="aud",NAME="ja",URI="audio/ja.m3u8"
            #EXT-X-STREAM-INF:BANDWIDTH=1000000,AUDIO="aud"
            video/720.m3u8
        """.trimIndent()

        HlsSegmentFormats.audioPlaylistUrl(master, "https://cdn.example/hls/master.m3u8".toHttpUrl()) shouldBe
            "https://cdn.example/hls/audio/ja.m3u8".toHttpUrl()
    }

    @Test
    fun `muxed audio has no audio playlist`() {
        val master = "#EXTM3U\n#EXT-X-STREAM-INF:BANDWIDTH=1000000\nindex-v1-a1.m3u8"

        HlsSegmentFormats.audioPlaylistUrl(master, "https://cdn.example/master.m3u8".toHttpUrl()) shouldBe null
    }
}
