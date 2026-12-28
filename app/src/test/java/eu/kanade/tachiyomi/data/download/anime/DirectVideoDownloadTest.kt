package eu.kanade.tachiyomi.data.download.anime

import eu.kanade.tachiyomi.animesource.model.Track
import eu.kanade.tachiyomi.animesource.model.Video
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class DirectVideoDownloadTest {

    private val mp4 = probe("mov,mp4,m4a,3gp,3g2,mj2")
    private val video = Video(videoUrl = "https://cdn.example/video.mp4", videoTitle = "1080p")

    private fun probe(formatName: String) =
        SourceProbe.parse("""{ "streams": [], "format": { "duration": "300.0", "format_name": "$formatName" } }""")

    @Test
    fun `a complete MP4 is saved as it is`() {
        canSaveDirectly(video, mp4) shouldBe true
    }

    @Test
    fun `other formats go through FFmpeg`() {
        canSaveDirectly(video, probe("hls")) shouldBe false
        canSaveDirectly(video, probe("matroska,webm")) shouldBe false
        canSaveDirectly(video, probe("mpegts")) shouldBe false
    }

    @Test
    fun `an MP4 with separate tracks or FFmpeg options goes through FFmpeg`() {
        val tracks = listOf(Track("https://cdn.example/es.vtt", "Spanish"))

        canSaveDirectly(video.copy(subtitleTracks = tracks), mp4) shouldBe false
        canSaveDirectly(video.copy(audioTracks = tracks), mp4) shouldBe false
        canSaveDirectly(video.copy(ffmpegVideoArgs = listOf("ss" to "10")), mp4) shouldBe false
    }
}
