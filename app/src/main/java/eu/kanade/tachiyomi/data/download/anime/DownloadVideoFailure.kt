package eu.kanade.tachiyomi.data.download.anime

import eu.kanade.tachiyomi.animesource.model.Hoster
import eu.kanade.tachiyomi.data.debrid.DebridNotice
import eu.kanade.tachiyomi.data.debrid.DebridNoticeException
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
        is HttpException, is DownloadStalledException, is IncompleteVideoException, is StreamRelayException,
        is DebridNoticeException,
        -> true

        is FFmpegFailedException -> LOCAL_FFMPEG_ERRORS.none { reason.contains(it, ignoreCase = true) }

        else -> false
    }
}

/** What a debrid service answered instead of the video, when that is why it failed. */
val Throwable.debridNotice: DebridNotice?
    get() = (this as? DebridNoticeException ?: cause as? DebridNoticeException)?.notice

/**
 * Whether trying the same video again moments later may work. A debrid service gives the same notice
 * again, unless it only got too many requests.
 */
fun Throwable.retryMayHelp(): Boolean = debridNotice.let { it == null || it == DebridNotice.UNAVAILABLE }

/**
 * Whether a new link from the same server may get past [this]: the video failed, but not because the
 * host limits this client (429, or MEGA's 509 transfer quota), which a new link only makes worse.
 */
fun Throwable.freshLinkMayHelp(): Boolean =
    isVideoFailure() && debridNotice == null && !CLIENT_LIMITED.containsMatchIn(message.orEmpty())

// "HTTP error 429" from OkHttp, "HTTP 429" from the download relay
private val CLIENT_LIMITED = Regex("""\bHTTP (error )?(429|509)\b""")

/** Whether another video of the episode may work where one failed with [this]. */
fun Throwable.anotherVideoMayHelp(): Boolean = isVideoFailure() && debridNotice?.isAboutAccount != true

/** What the download queue shows as the reason of a failure. */
fun Throwable.failureReason(): String = when (this) {
    is FFmpegFailedException -> reason
    else -> message?.takeIf { it.isNotBlank() } ?: javaClass.simpleName
}

/** What a download does after its video failed and more than one video can be tried. */
enum class AfterVideoFailure { NEXT_VIDEO, RETRY_VIDEO, GIVE_UP }

/**
 * Decides what to do after a video failed with [error] (null when the attempt failed without
 * one). A local failure ends the download: another video wouldn't fix a full disk, nor a debrid
 * account that was refused. Otherwise the next video is tried, picked by [pickNextVideo]; when none
 * is left, the last one is retried once if it failed on its server and that may be temporary.
 *
 * @param pickNextVideo picks the next video that hasn't failed, returning false if none is left.
 */
suspend fun afterVideoFailure(
    error: Throwable?,
    lastVideoRetried: Boolean,
    pickNextVideo: suspend () -> Boolean,
): AfterVideoFailure {
    if (error?.anotherVideoMayHelp() == false) return AfterVideoFailure.GIVE_UP
    if (pickNextVideo()) return AfterVideoFailure.NEXT_VIDEO
    return if (error?.retryMayHelp() == true &&
        !lastVideoRetried
    ) {
        AfterVideoFailure.RETRY_VIDEO
    } else {
        AfterVideoFailure.GIVE_UP
    }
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
