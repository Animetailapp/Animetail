package eu.kanade.tachiyomi.data.download.anime

import eu.kanade.tachiyomi.animesource.model.Hoster
import java.io.IOException

/** FFmpeg exited with an error; [reason] is the first error it logged. */
class FFmpegFailedException(val reason: String) : IOException("Error in ffmpeg: $reason")

/** Builds an [FFmpegFailedException] translating common negative AVERROR exit codes via [ffmpegExitCodeText]. */
fun ffmpegFailureFromExitCode(code: Int): FFmpegFailedException =
    FFmpegFailedException(ffmpegExitCodeText(code) ?: "FFmpeg exited with code $code")

/** FFmpeg finished, but the file it wrote is empty or much shorter than the source. */
class IncompleteVideoException(message: String) : IOException(message)

/**
 * Whether this failure comes from the video's server (it refused the link, stopped sending, or sent
 * something that can't be read), so another video is more likely to work than retrying this one.
 * Local failures, such as a full disk or a folder that can't be written, are not.
 */
fun Throwable.isVideoFailure(): Boolean = when (this) {
    is DownloadStalledException,
    is IncompleteVideoException,
    is StreamRelayException,
    -> true

    is FFmpegFailedException -> LOCAL_FFMPEG_ERRORS.none { reason.contains(it, ignoreCase = true) }

    else -> javaClass.simpleName == "HttpException"
}

/**
 * Whether a new link from the same server may get past [this]: the video failed, but not because the
 * host limits this client (429, or MEGA's 509 transfer quota), which a new link only makes worse.
 */
fun Throwable.freshLinkMayHelp(): Boolean = isVideoFailure() && !CLIENT_LIMITED.containsMatchIn(message.orEmpty())

private val CLIENT_LIMITED = Regex("""\bHTTP (error )?(429|509)\b""")

/** What the download queue shows as the reason of a failure. */
fun Throwable.failureReason(): String = when (this) {
    is FFmpegFailedException -> reason
    else -> message?.takeIf { it.isNotBlank() } ?: javaClass.simpleName
}

/** What a download does after its video failed and more than one video can be tried. */
enum class AfterVideoFailure { NEXT_VIDEO, RETRY_VIDEO, GIVE_UP }

/**
 * Decides what to do after a video failed with [error]. A local failure ends the download.
 * Otherwise the next video is tried via [pickNextVideo]; when none is left, the last one is
 * retried once if it failed on its server.
 */
suspend fun afterVideoFailure(
    error: Throwable?,
    lastVideoRetried: Boolean,
    pickNextVideo: suspend () -> Boolean,
): AfterVideoFailure {
    if (error != null && !error.isVideoFailure()) return AfterVideoFailure.GIVE_UP
    if (pickNextVideo()) return AfterVideoFailure.NEXT_VIDEO
    return if (error != null && !lastVideoRetried) AfterVideoFailure.RETRY_VIDEO else AfterVideoFailure.GIVE_UP
}

private val LOCAL_FFMPEG_ERRORS = listOf(
    "No space left on device",
    "Error opening output",
    "Read-only file system",
    "Permission denied",
)

/** How a video is named in the download queue: its hoster and its title, without repeating either. */
fun videoLabel(hosterName: String, videoTitle: String): String {
    val title = videoTitle.trim()
    val hoster = hosterName.trim().takeUnless { it.isEmpty() || it == Hoster.NO_HOSTER_LIST }
    return when {
        hoster == null -> title
        title.isEmpty() || title.contains(hoster, ignoreCase = true) -> title.ifEmpty { hoster }
        else -> "$hoster - $title"
    }
}
