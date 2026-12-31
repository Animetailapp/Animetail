package eu.kanade.tachiyomi.data.download.anime

import eu.kanade.tachiyomi.animesource.model.Hoster
import eu.kanade.tachiyomi.data.debrid.DebridNotice
import eu.kanade.tachiyomi.data.debrid.DebridNoticeException
import eu.kanade.tachiyomi.network.HttpException
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.MethodSource
import java.io.IOException
import kotlin.time.Duration.Companion.minutes

/**
 * A failure from the video's server moves the download on to another video right away, while a
 * local failure gets the usual retries: another video wouldn't fix a full disk.
 */
class DownloadVideoFailureTest {

    @ParameterizedTest(name = "{0}")
    @MethodSource("failures")
    fun `tells server failures from local ones`(description: String, error: Throwable, isVideoFailure: Boolean) {
        assertEquals(isVideoFailure, error.isVideoFailure(), description)
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("freshLinkCases")
    fun `asks for a fresh link only when the link itself may be at fault`(
        description: String,
        error: Throwable,
        mayHelp: Boolean,
    ) {
        assertEquals(mayHelp, error.freshLinkMayHelp(), description)
    }

    @ParameterizedTest(name = "{0} / {1} -> {2}")
    @MethodSource("labels")
    fun `names a video by its hoster and title`(hosterName: String, videoTitle: String, label: String) {
        assertEquals(label, videoLabel(hosterName, videoTitle))
    }

    @ParameterizedTest(name = "{2} is from {0}")
    @MethodSource("labels")
    fun `a label can always be from its own hoster`(hosterName: String, videoTitle: String, label: String) {
        assertTrue(canBeFromHoster(label, hosterName))
    }

    @Test
    fun `a label isn't from a hoster it doesn't name`() {
        assertFalse(canBeFromHoster("SUB Mp4Upload", "Mega"))
    }

    @ParameterizedTest(name = "{1}")
    @MethodSource("reasons")
    fun `shows the cause of a failure`(error: Throwable, reason: String) {
        assertEquals(reason, error.failureReason())
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("afterFailureCases")
    fun `decides what to do after a video failed`(case: AfterFailureCase) = runTest {
        var picked = false
        val next = afterVideoFailure(case.error, case.lastVideoRetried) {
            picked = true
            case.hasNextVideo
        }
        assertEquals(case.expected, next)
        assertEquals(case.picksNextVideo, picked, "picked the next video")
    }

    data class AfterFailureCase(
        val description: String,
        val error: Throwable?,
        val hasNextVideo: Boolean,
        val lastVideoRetried: Boolean,
        val expected: AfterVideoFailure,
        val picksNextVideo: Boolean,
    ) {
        override fun toString() = description
    }

    companion object {
        @JvmStatic
        fun freshLinkCases() = listOf(
            Arguments.of("expired link", relayFailure("HTTP 403"), true),
            Arguments.of("unreadable video", FFmpegFailedException("Couldn't open the video"), true),
            Arguments.of("rate limited", HttpException(429), false),
            Arguments.of("MEGA transfer quota", relayFailure("HTTP 509"), false),
            Arguments.of("full disk", FFmpegFailedException("No space left on device"), false),
            Arguments.of("debrid notice", noticeFailure(DebridNotice.DOWNLOADING), false),
        )

        private fun noticeFailure(notice: DebridNotice) =
            StreamRelayException("Couldn't fetch host: notice", DebridNoticeException(notice))

        private fun relayFailure(reason: String) =
            StreamRelayException("Couldn't fetch https://host/video.mp4: $reason", IOException(reason))

        @JvmStatic
        fun afterFailureCases() = listOf(
            AfterFailureCase(
                "A video the debrid service doesn't have yet moves on to the next one",
                noticeFailure(DebridNotice.DOWNLOADING),
                hasNextVideo = true,
                lastVideoRetried = false,
                AfterVideoFailure.NEXT_VIDEO,
                picksNextVideo = true,
            ),
            AfterFailureCase(
                "The last video isn't retried while the debrid service downloads it",
                noticeFailure(DebridNotice.DOWNLOADING),
                hasNextVideo = false,
                lastVideoRetried = false,
                AfterVideoFailure.GIVE_UP,
                picksNextVideo = true,
            ),
            AfterFailureCase(
                "A refused debrid account ends the download",
                noticeFailure(DebridNotice.ACCESS_DENIED),
                hasNextVideo = true,
                lastVideoRetried = false,
                AfterVideoFailure.GIVE_UP,
                picksNextVideo = false,
            ),
            AfterFailureCase(
                "Server failure moves on to the next video",
                HttpException(403),
                hasNextVideo = true,
                lastVideoRetried = false,
                AfterVideoFailure.NEXT_VIDEO,
                picksNextVideo = true,
            ),
            AfterFailureCase(
                "The last video left gets one more round of retries",
                HttpException(502),
                hasNextVideo = false,
                lastVideoRetried = false,
                AfterVideoFailure.RETRY_VIDEO,
                picksNextVideo = true,
            ),
            AfterFailureCase(
                "...and then the download gives up",
                HttpException(502),
                hasNextVideo = false,
                lastVideoRetried = true,
                AfterVideoFailure.GIVE_UP,
                picksNextVideo = true,
            ),
            AfterFailureCase(
                "A full disk doesn't go through the other videos",
                FFmpegFailedException("Error writing trailer: No space left on device"),
                hasNextVideo = true,
                lastVideoRetried = false,
                AfterVideoFailure.GIVE_UP,
                picksNextVideo = false,
            ),
            AfterFailureCase(
                "A file left unfinished without an error tries the next video",
                null,
                hasNextVideo = true,
                lastVideoRetried = false,
                AfterVideoFailure.NEXT_VIDEO,
                picksNextVideo = true,
            ),
            AfterFailureCase(
                "...but isn't retried when it's the last one",
                null,
                hasNextVideo = false,
                lastVideoRetried = false,
                AfterVideoFailure.GIVE_UP,
                picksNextVideo = true,
            ),
        )

        @JvmStatic
        fun failures() = listOf(
            Arguments.of("Expired link", HttpException(410), true),
            Arguments.of("Stalled server", DownloadStalledException(3.minutes), true),
            Arguments.of(
                "Rejected input",
                FFmpegFailedException("https://x/master.m3u8: Server returned 403 Forbidden (access denied)"),
                true,
            ),
            Arguments.of("Unreadable input", FFmpegFailedException("Invalid data found when processing input"), true),
            Arguments.of("Rejected HLS segments", IncompleteVideoException("Downloaded video is incomplete"), true),
            Arguments.of(
                "The relay gave up on the server",
                StreamRelayException("Couldn't fetch https://x/seg-12.ts: HTTP 403", IOException("HTTP 403")),
                true,
            ),
            Arguments.of("Full disk", FFmpegFailedException("Error writing trailer: No space left on device"), false),
            Arguments.of(
                "Unwritable output",
                FFmpegFailedException("/storage/x.tmp: Permission denied"),
                false,
            ),
            Arguments.of("Failed folder move", IOException("Failed to move Episode 1_tmp"), false),
        )

        @JvmStatic
        fun reasons() = listOf(
            Arguments.of(FFmpegFailedException("Server returned 404 Not Found"), "Server returned 404 Not Found"),
            Arguments.of(HttpException(503), "HTTP error 503"),
            Arguments.of(IllegalStateException(), "IllegalStateException"),
        )

        @JvmStatic
        fun labels() = listOf(
            Arguments.of("Server", "720p", "Server - 720p"),
            // Sources often repeat the hoster in the title
            Arguments.of("Voe", "Voe - 1080p", "Voe - 1080p"),
            Arguments.of(Hoster.NO_HOSTER_LIST, "1080p", "1080p"),
            Arguments.of("Server", "", "Server"),
        )
    }
}
