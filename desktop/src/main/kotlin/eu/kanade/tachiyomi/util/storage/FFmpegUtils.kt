package eu.kanade.tachiyomi.util.storage

import android.content.Context
import com.hippo.unifile.UniFile
import java.io.File
import java.net.URI

/**
 * Pure-JVM desktop replacement for Android `FFmpegUtils`.
 */
fun String.toFFmpegString(@Suppress("UNUSED_PARAMETER") context: Context? = null): String {
    return File(this).absolutePath.replace("\"", "\\\"")
}

fun URI.toFFmpegString(
    @Suppress(
        "UNUSED_PARAMETER",
    ) context: Context? = null,
    @Suppress("UNUSED_PARAMETER") mode: String = "rw",
): String {
    val resolved = if (scheme == "file") File(this).absolutePath else toString()
    return resolved.replace("\"", "\\\"")
}

fun UniFile.toFFmpegString(
    @Suppress(
        "UNUSED_PARAMETER",
    ) context: Context? = null,
    @Suppress("UNUSED_PARAMETER") mode: String = "rw",
): String {
    return filePath.replace("\"", "\\\"")
}
