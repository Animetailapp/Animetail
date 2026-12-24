package com.animetail.desktop

import com.animetail.desktop.player.MpvPlayerController
import eu.kanade.tachiyomi.animesource.model.Video
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import okhttp3.Headers
import org.junit.jupiter.api.Test

class MpvPlayerControllerTest {

    @Test
    fun `buildMpvCommand includes headers, resume time, subtitle and ipc`() {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val controller = MpvPlayerController(scope)
            val video = Video(
                videoUrl = "https://cdn.example.com/ep1.m3u8",
                videoTitle = "1080p",
                headers = Headers.headersOf(
                    "Referer",
                    "https://stream.example.com/",
                    "User-Agent",
                    "CustomUA/1.0",
                    "X-Token",
                    "abc123",
                ),
                mpvArgs = listOf("hwdec" to "auto"),
            )
            val cmd = controller.buildMpvCommand(
                mpvBinary = "mpv",
                video = video,
                mediaTitle = "Frieren - Ep 1",
                startSeconds = 180,
                subtitleUrl = "https://cdn.example.com/ep1.ass",
                audioUrl = "https://cdn.example.com/ep1.aac",
                ipcEndpoint = "\\\\.\\pipe\\test_mpv",
                extraArgs = "--volume=75",
                mpvConfEnabled = true,
                mpvConfContent = "# comment\ndeband=yes\nscale=ewa_lanczossharp",
                bufferMb = 128,
                tryHw = false,
                useYuv420p = true,
                smoothSeek = false,
                subBlackBars = true,
            )
            cmd.first() shouldBe "mpv"
            cmd shouldContain "--force-media-title=Frieren - Ep 1"
            cmd shouldContain "--start=180"
            cmd shouldContain "--input-ipc-server=\\\\.\\pipe\\test_mpv"
            cmd shouldContain "--demuxer-max-bytes=128MiB"
            cmd shouldContain "--demuxer-max-back-bytes=64MiB"
            cmd shouldContain "--hwdec=no"
            cmd shouldContain "--vf=format=yuv420p"
            cmd shouldContain "--hr-seek=no"
            cmd shouldContain "--sub-use-margins=yes"
            cmd shouldContain "--sub-ass-force-margins=yes"
            cmd shouldContain "--deband=yes"
            cmd shouldContain "--scale=ewa_lanczossharp"
            cmd shouldContain "--referrer=https://stream.example.com/"
            cmd shouldContain "--user-agent=CustomUA/1.0"
            cmd shouldContain "--http-header-fields=X-Token: abc123"
            cmd shouldContain "--sub-file=https://cdn.example.com/ep1.ass"
            cmd shouldContain "--audio-file=https://cdn.example.com/ep1.aac"
            cmd shouldContain "--hwdec=auto"
            cmd shouldContain "--volume=75"
            cmd.last() shouldBe "https://cdn.example.com/ep1.m3u8"
        } finally {
            scope.cancel()
        }
    }
}
