package eu.kanade.tachiyomi.util

import com.arthenica.ffmpegkit.FFmpegKitConfig
import `is`.xyz.mpv.Utils

/**
 * Versions of the native libraries behind the player and downloads, for the debug info.
 *
 * mpv-android-lib writes its versions in at build time and ffmpeg-kit reports the FFmpeg it
 * loaded. The fallbacks cover a library build that left them out; keep them in step with
 * aniyomi-mpv-lib and ffmpeg-kit in aniyomi.versions.toml.
 */
object NativeLibraryVersions {

    private const val MPV_FALLBACK = "v0.42.0-dev-g55de5f162"
    private const val LIBPLACEBO_FALLBACK = "v7.417.0"
    private const val FFMPEG_FALLBACK = "n9.1"

    val mpv: String
        get() = Utils.VERSIONS.mpv.orFallback(MPV_FALLBACK)

    val libPlacebo: String
        get() = Utils.VERSIONS.libPlacebo.orFallback(LIBPLACEBO_FALLBACK)

    val ffmpeg: String
        get() = runCatching { FFmpegKitConfig.getFFmpegVersion() }.getOrNull().orFallback(FFMPEG_FALLBACK)

    // An unfilled build-time placeholder looks like "%MPV_VERSION%"
    private fun String?.orFallback(fallback: String): String =
        this?.takeUnless { it.isBlank() || it.startsWith("%") } ?: fallback
}
