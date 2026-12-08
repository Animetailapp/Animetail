package eu.kanade.tachiyomi.animesource.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class VideoHttpServerTest {

    @Test
    fun `placeholder urls are served by the source's http server`() {
        val video = Video(
            videoUrl = "${HttpServer.PLACEHOLDER_URL}/_kp/7/https/cdn.example/master.m3u8",
            subtitleTracks = listOf(Track("${HttpServer.PLACEHOLDER_URL}/_kp/7/https/cdn.example/en.vtt", "English")),
        )

        assertTrue(video.usesHttpServer())

        val served = video.copyHttpServer(41234)
        assertEquals("http://localhost:41234/_kp/7/https/cdn.example/master.m3u8", served.videoUrl)
        assertEquals("http://localhost:41234/_kp/7/https/cdn.example/en.vtt", served.subtitleTracks.single().url)
    }

    @Test
    fun `legacy port 8080 urls still use the http server`() {
        assertTrue(Video(videoUrl = "http://127.0.0.1:8080/video.mp4").usesHttpServer())
    }

    @Test
    fun `other local ports are left alone`() {
        assertFalse(Video(videoUrl = "http://127.0.0.1:1234/video.mp4").usesHttpServer())
        assertFalse(Video(videoUrl = "http://localhost:10/video.mp4").usesHttpServer())
    }
}
