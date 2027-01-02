package eu.kanade.tachiyomi.data.download.anime

import eu.kanade.tachiyomi.animesource.model.Hoster
import eu.kanade.tachiyomi.network.HttpException
import java.io.IOException

/** FFmpeg exited with an error; [reason] is the first error it logged. */
class FFmpegFailedException(val reason: String) : IOException("Error in ffmpeg: $reason")

/** FFmpeg finished, but the file it wrote is empty or much shorter than the source. */
class IncompleteVideoException(message: String) : IOException(message)

/**
 * Whether this failure comes from the video's server (it refused the link, stopped sending, or sent
 * something that can't be read), so another video is more likely to work than retrying this one.
 * Local failures, such as a full disk or a folder that can't be written, are not.
 */
fun Throwable.isVideoFailure(): Boolean {
    return when (this) {
        is HttpException, is DownloadStalledException, is IncompleteVideoException, is StreamRelayException -> true
        is FFmpegFailedException -> LOCAL_FFMPEG_ERRORS.none { reason.contains(it, ignoreCase = true) }
        else -> false
    }
}

/**
 * Whether a new link from the same server may get past [this]: the video failed, but not because the
 * host limits this client (429, or MEGA's 509 transfer quota), which a new link only makes worse.
 */
fun Throwable.freshLinkMayHelp(): Boolean = isVideoFailure() && !CLIENT_LIMITED.containsMatchIn(message.orEmpty())

// "HTTP error 429" from OkHttp, "HTTP 429" from the download relay
private val CLIENT_LIMITED = Regex("""\bHTTP (error )?(429|509)\b""")

/** What the download queue shows as the reason of a failure. */
fun Throwable.failureReason(): String = when (this) {
    is FFmpegFailedException -> reason
    else -> message?.takeIf { it.isNotBlank() } ?: javaClass.simpleName
}

/** What a download does after its video failed and more than one video can be tried. */
enum class AfterVideoFailure { NEXT_VIDEO, RETRY_VIDEO, GIVE_UP }

/**
 * Decides what to do after a video failed with [error] (null when the attempt failed without
 * one). A local failure ends the download: another video wouldn't fix a full disk. Otherwise the
 * next video is tried, picked by [pickNextVideo]; when none is left, the last one is retried once
 * if it failed on its server, in case that was temporary.
 *
 * @param pickNextVideo picks the next video that hasn't failed, returning false if none is left.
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

// FFmpeg errors about writing the output rather than reading the video
private val LOCAL_FFMPEG_ERRORS = listOf(
    "No space left on device",
    "Error opening output",
    "Read-only file system",
    "Permission denied",
)

/** Whether a video named [videoLabel] in the download queue can be from [hosterName]. */
internal fun canBeFromHoster(videoLabel: String, hosterName: String): Boolean {
    val hoster = hosterName.trim()
    return hoster == Hoster.NO_HOSTER_LIST || videoLabel.contains(hoster, ignoreCase = true)
}

/**
 * How a video is named in the download queue: its hoster and its title, without repeating either,
 * after [fallbackSourceName] when it is from one of the anime's fallback sources.
 */
fun videoLabel(hosterName: String, videoTitle: String, fallbackSourceName: String? = null): String {
    if (fallbackSourceName != null) return "$fallbackSourceName: ${videoLabel(hosterName, videoTitle)}"

    val title = videoTitle.trim()
    val hoster = hosterName.trim().takeUnless { it.isEmpty() || it == Hoster.NO_HOSTER_LIST }
    return when {
        hoster == null -> title
        title.isEmpty() || title.contains(hoster, ignoreCase = true) -> title.ifEmpty { hoster }
        else -> "$hoster - $title"
    }
}
