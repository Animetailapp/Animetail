package eu.kanade.tachiyomi.data.download.anime.model

import eu.kanade.tachiyomi.animesource.model.Video
import eu.kanade.tachiyomi.animesource.online.AnimeHttpSource
import io.mockk.mockk
import kotlinx.coroutines.Job
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.items.episode.model.Episode

class AnimeDownloadTest {

    @Test
    fun `download keeps its running job when its video changes`() {
        // The downloader keys its jobs by download and starts one for every active download not in
        // the map. Picking or switching the video must not make the download look like a new one,
        // or a second job downloads the same episode alongside the first.
        val download = AnimeDownload(mockk(), mockk(), mockk())
        val jobs = mutableMapOf<AnimeDownload, Job>(download to Job())

        download.video = Video(videoUrl = "https://example.com/a.m3u8", videoTitle = "Sub - a")
        assertTrue(download in jobs)

        download.video = Video(videoUrl = "https://example.com/b.m3u8", videoTitle = "Sub - b")
        assertTrue(download in jobs)
        assertEquals(1, jobs.size)
    }

    @Test
    fun `an unfinished attempt drops a fallback video together with its source`() {
        // A retry must not load a fallback source's video with the anime's own source, nor keep a
        // video it can't switch away from: both go, and the next attempt picks again.
        val source = mockk<AnimeHttpSource>()
        val fallbackSource = mockk<AnimeHttpSource>()
        val download = AnimeDownload(source, mockk(), mockk())
        download.videoSource = fallbackSource
        download.video = Video(videoUrl = "https://fallback.example/a.m3u8", videoTitle = "1080p")
        assertSame(fallbackSource, download.videoHttpSource)

        download.restoreQueuedVideo(queuedVideo = null, queuedVideoSource = null)

        assertNull(download.video)
        assertSame(source, download.videoHttpSource)
    }

    @Test
    fun `a video queued from a fallback source is tried again with that source`() {
        val source = mockk<AnimeHttpSource>()
        val fallbackSource = mockk<AnimeHttpSource>()
        val queued = Video(videoUrl = "https://fallback.example/a.m3u8", videoTitle = "1080p")
        val download = AnimeDownload(source, mockk(), mockk())
        // The attempt moved on to the anime's own source and failed
        download.video = Video(videoUrl = "https://example.com/a.m3u8", videoTitle = "720p")

        download.restoreQueuedVideo(queued, fallbackSource)
        download.resetForRetry()

        assertSame(queued, download.video)
        assertSame(fallbackSource, download.videoHttpSource)

        // Another video picked from the queue is one of the anime's own source
        download.resetForRetry(Video(videoUrl = "https://example.com/b.m3u8", videoTitle = "720p"), "B - 720p")
        assertSame(source, download.videoHttpSource)
    }

    @Test
    fun `downloads are distinct queue entries`() {
        val source = mockk<AnimeHttpSource>()
        val anime = mockk<Anime>()
        val episode = mockk<Episode>()

        assertNotEquals(AnimeDownload(source, anime, episode), AnimeDownload(source, anime, episode))
    }

    @Test
    fun `retrying with another video keeps the videos that already failed`() {
        // They stay listed as failed, and "Retry with another video" doesn't offer them again
        val download = AnimeDownload(mockk(), mockk(), mockk())
        download.failure = AnimeDownload.Failure("HTTP error 403", listOf("Server A - 720p"))
        download.status = AnimeDownload.State.ERROR
        val other = Video(videoUrl = "https://example.com/b.mp4", videoTitle = "720p")

        download.resetForRetry(other, "Server B - 720p")

        assertEquals(AnimeDownload.State.QUEUE, download.status)
        assertEquals(null, download.failure)
        assertEquals(other, download.video)
        assertEquals("Server B - 720p", download.videoLabel)
        assertEquals(listOf("Server A - 720p"), download.earlierFailedVideos)
    }

    @Test
    fun `a plain retry starts over`() {
        val download = AnimeDownload(mockk(), mockk(), mockk())
        download.earlierFailedVideos = listOf("Server A - 720p")
        download.failure = AnimeDownload.Failure("HTTP error 403", listOf("Server A - 720p", "Server B - 720p"))
        download.status = AnimeDownload.State.ERROR

        download.resetForRetry()

        assertEquals(AnimeDownload.State.QUEUE, download.status)
        assertEquals(emptyList<String>(), download.earlierFailedVideos)
    }
}
