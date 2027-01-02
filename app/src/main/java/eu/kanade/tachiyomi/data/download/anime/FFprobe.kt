package eu.kanade.tachiyomi.data.download.anime

import com.arthenica.ffmpegkit.FFprobeKit
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Runs ffprobe with [ffprobeCommand] and returns what it printed. */
internal suspend fun runFFprobe(cacheDir: File, ffprobeCommand: Array<String>): String {
    // ffprobe prints through FFmpeg's log callback, which the player takes over once it has been
    // opened (mpv uses the same FFmpeg libraries). FFmpegKit then gets no output from it at all,
    // until the app restarts. The file that -o writes doesn't depend on that callback.
    val outputFile = File.createTempFile("ffprobe", ".txt", cacheDir)
    try {
        // A thread can run ffprobe with -o only once (see withSingleUseExecutor).
        withSingleUseExecutor { executor ->
            suspendCancellableCoroutine { continuation ->
                val session = FFprobeKit.executeWithArgumentsAsync(
                    arrayOf("-o", outputFile.absolutePath) + ffprobeCommand,
                    {
                        if (it.getReturnCode()?.isValueSuccess() == true) {
                            continuation.resume(it)
                        } else {
                            continuation.resumeWithException(Exception(it.getOutput()))
                        }
                    },
                    executor,
                )
                continuation.invokeOnCancellation { session.cancel() }
            }
        }
        return outputFile.readText()
    } finally {
        outputFile.delete()
    }
}
