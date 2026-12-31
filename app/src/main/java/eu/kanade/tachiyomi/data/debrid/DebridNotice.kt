package eu.kanade.tachiyomi.data.debrid

import dev.icerock.moko.resources.StringResource
import okhttp3.HttpUrl
import okhttp3.Response
import tachiyomi.i18n.tail.TLMR
import java.io.IOException

/**
 * Why a debrid link has no video. Torrentio doesn't answer with an error: it redirects the link to a
 * short video that shows the reason, which must not be taken for the episode.
 *
 * @property message what the user is told.
 * @property isAboutAccount whether every other video of the same debrid account fails too.
 */
enum class DebridNotice(
    private val fileName: String,
    val message: StringResource,
    val isAboutAccount: Boolean = false,
) {
    DOWNLOADING("downloading", TLMR.strings.debrid_downloading),
    ACCESS_DENIED("failed_access", TLMR.strings.debrid_access_denied, isAboutAccount = true),
    ACCESS_BLOCKED("blocked_access", TLMR.strings.debrid_access_blocked, isAboutAccount = true),
    LIMIT_EXCEEDED("limits_exceeded", TLMR.strings.debrid_limit_exceeded, isAboutAccount = true),
    INFRINGING("failed_infringement", TLMR.strings.debrid_infringing),
    TOO_BIG("failed_too_big", TLMR.strings.debrid_too_big),
    UNAVAILABLE("failed_unavailable", TLMR.strings.debrid_unavailable),
    DOWNLOAD_FAILED("download_failed", TLMR.strings.debrid_failed),
    ARCHIVED("failed_rar", TLMR.strings.debrid_failed),
    NOT_OPENED("failed_opening", TLMR.strings.debrid_failed),
    UNEXPECTED("failed_unexpected", TLMR.strings.debrid_failed),
    ;

    companion object {
        private val FILE_NAME = Regex("""(\w+)_v\d+\.mp4""")

        /** The notice [url] shows, or null when it is any other video. */
        fun of(url: HttpUrl): DebridNotice? {
            val (folder, file) = url.pathSegments.takeLast(2).takeIf { it.size == 2 } ?: return null
            if (folder != "videos") return null
            val name = FILE_NAME.matchEntire(file)?.groupValues?.get(1) ?: return null
            return entries.firstOrNull { it.fileName == name }
        }

        // "[RD download] Torrentio": the service doesn't have the torrent yet, unlike "[RD+] Torrentio"
        private val NOT_CACHED_TITLE = Regex("""^\[\w+ download]""")

        /** Whether opening the video titled [videoTitle] makes the debrid service download its torrent first. */
        fun needsDownload(videoTitle: String): Boolean = NOT_CACHED_TITLE.containsMatchIn(videoTitle.trim())
    }
}

/** The debrid service answered with [notice] instead of the video. */
class DebridNoticeException(val notice: DebridNotice) : IOException("Debrid notice: ${notice.name}")

/** The notice this response shows instead of the video that was requested, if any. */
fun Response.debridNotice(): DebridNotice? = DebridNotice.of(request.url)
