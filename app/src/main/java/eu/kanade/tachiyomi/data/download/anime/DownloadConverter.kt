package eu.kanade.tachiyomi.data.download.anime

import android.content.Context
import com.arthenica.ffmpegkit.FFmpegKit
import com.arthenica.ffmpegkit.FFmpegKitConfig
import com.hippo.unifile.UniFile
import eu.kanade.tachiyomi.util.storage.renameToOrCopy
import eu.kanade.tachiyomi.util.storage.toFFmpegString
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.download.service.DownloadContainer
import tachiyomi.domain.download.service.DownloadPreferences
import java.io.File
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.time.Duration.Companion.minutes

/**
 * Converts a finished episode download to the container and video codec chosen in the download
 * settings, for players that can't play what the source served.
 *
 * A failed or unplayable conversion keeps the downloaded video as it is: the episode is still
 * watchable in the app, so it isn't worth failing or downloading it again.
 */
internal class DownloadConverter(
    private val context: Context,
    private val preferences: DownloadPreferences,
    private val outputCache: FFmpegOutputCache,
) {

    /**
     * Converts the video [filename] in [tmpDir], an MKV or an MP4 saved as its host served it, to
     * [filename].mkv or [filename].mp4. The original is deleted, or kept as described in
     * [KeptOriginalVideo]. Does nothing when conversion is off or the video already matches.
     * [onProgress] gets how far FFmpeg is, from 0 to 1.
     *
     * @return false when the conversion failed and the downloaded video was kept instead.
     */
    suspend fun convert(tmpDir: UniFile, filename: String, episodeId: Long, onProgress: (Float) -> Unit): Boolean {
        if (!preferences.convertDownloads.get()) return true
        val downloaded = DownloadContainer.entries
            .firstNotNullOfOrNull { type -> tmpDir.findFile("$filename.${type.extension}")?.let { it to type } }
        val (video, downloadedContainer) = downloaded ?: return true
        // Already converted by an attempt that stopped before the episode was finalized
        if (KeptOriginalVideo.find(tmpDir) != null) return true
        val target = conversionTarget()
        val container = target.container
        val plan = DownloadConversionPlan(target, DeviceVideoDecoders::decodes)

        // A saf: path only opens once, so FFprobe and FFmpeg each need their own
        val input = { video.toFFmpegString(context, "r") }
        val original = probe(input()) ?: return true
        val outputArguments = plan.outputArguments(original, downloadedContainer) ?: return true
        val encodedVideoArguments = plan.encodedVideoArguments(original)

        val extension = container.extension
        // Named .tmp so that an interrupted conversion doesn't count as a second finished video
        val workName = "$filename.converted.tmp"
        // FFmpeg can't write to a document tree, and MP4's faststart rewrites the file it wrote
        // (a tree's filePath is set too, but only readable)
        val output = tmpDir.filePath?.takeUnless { tmpDir.uri.scheme == "content" }?.let { File(it, workName) }
            ?: outputCache.conversionFile(episodeId)
        val encodedVideo = outputCache.encodedVideoFile(episodeId)
        val encode: suspend (List<String>, List<String>) -> Boolean = { inputArguments, encoderArguments ->
            if (encodedVideoArguments == null) {
                val inputs = inputArguments + listOf("-i", input())
                encode(inputs, outputArguments + encoderArguments, original, output, onProgress)
            } else {
                // Without -copyts each input would start at 0, moving the audio away from the video
                val inputs = listOf("-copyts") + inputArguments + listOf("-i", input())
                run(inputs, encodedVideoArguments + encoderArguments, original, encodedVideo, onProgress) &&
                    encode(
                        listOf("-copyts", "-i", input(), "-i", encodedVideo.absolutePath),
                        outputArguments,
                        original,
                        output,
                        onProgress = {},
                    )
            }
        }
        try {
            val hardwareDecoding = plan.hardwareDecodingArguments(original)
            val converted = hardwareDecoding.isNotEmpty() &&
                encode(hardwareDecoding, DownloadConversionPlan.FAST_ENCODING)
            if (!converted && !encode(emptyList(), emptyList())) return false
            replaceVideo(tmpDir, video, output, workName, "$filename.$extension")
            return true
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            logcat(LogPriority.WARN, e) { "Kept ${video.name}, converting it to $extension failed" }
            return false
        } finally {
            output.delete()
            encodedVideo.delete()
            tmpDir.findFile(workName)?.delete()
        }
    }

    private fun conversionTarget(): ConversionTarget {
        val custom = ConversionTarget(
            container = preferences.convertedContainer.get(),
            videoCodec = preferences.convertedVideoCodec.get(),
            maxHeight = preferences.convertedMaxHeight.get().takeIf { it > 0 },
            quality = preferences.convertedQuality.get(),
            audio = preferences.convertedAudio.get(),
        )
        return ConversionTarget.of(preferences.conversionPreset.get(), custom)
    }

    private suspend fun probe(file: String): ProbedMedia? {
        val command = "${DownloadConversionPlan.FFPROBE_ARGS} \"$file\""
        return DownloadConversionPlan.parse(runFFprobe(context.cacheDir, FFmpegKitConfig.parseArguments(command)))
    }

    /** Whether FFmpeg wrote a playable [output] from [inputs], the arguments up to the last input. */
    private suspend fun encode(
        inputs: List<String>,
        outputArguments: List<String>,
        original: ProbedMedia,
        output: File,
        onProgress: (Float) -> Unit,
    ): Boolean = run(inputs, outputArguments, original, output, onProgress) &&
        isPlayable(original, output.absolutePath)

    private suspend fun run(
        inputs: List<String>,
        outputArguments: List<String>,
        original: ProbedMedia,
        output: File,
        onProgress: (Float) -> Unit,
    ): Boolean {
        onProgress(0f)
        val durationMs = original.durationSeconds?.takeIf { it > 0 }?.times(1000)
        val arguments = inputs + outputArguments + listOf(output.absolutePath, "-y")
        return try {
            runFFmpeg(arguments.toTypedArray()) { timeMs ->
                if (durationMs != null) onProgress((timeMs / durationMs).toFloat().coerceIn(0f, 1f))
            }
            true
        } catch (e: FFmpegFailedException) {
            logcat(LogPriority.WARN, e) { "Conversion failed with output arguments $outputArguments" }
            false
        }
    }

    private suspend fun isPlayable(original: ProbedMedia, converted: String): Boolean {
        val media = probe(converted) ?: return false
        val frames = ConvertedVideoCheck.FRAMES_PER_SAMPLE
        val middle = ConvertedVideoCheck.middleSampleSeconds(media)
        val command = "-v error -select_streams v:0 -count_frames " +
            "-read_intervals %+#$frames,$middle%+#$frames " +
            "-show_entries stream=nb_read_frames -of csv=p=0 \"$converted\""
        val decodedFrames = runFFprobe(context.cacheDir, FFmpegKitConfig.parseArguments(command)).trim().toIntOrNull()
        return ConvertedVideoCheck.isPlayable(original, media, decodedFrames).also { playable ->
            if (!playable) {
                logcat(LogPriority.WARN) { "Converted $original to $media, $decodedFrames sampled frames decoded" }
            }
        }
    }

    /** Puts [converted] in [tmpDir] before touching [original], so a failure loses nothing. */
    private fun replaceVideo(tmpDir: UniFile, original: UniFile, converted: File, workName: String, name: String) {
        val copy = tmpDir.findFile(workName) ?: tmpDir.createFile(workName)!!.also { target ->
            converted.inputStream().buffered().use { input ->
                target.openOutputStream().buffered().use { input.copyTo(it) }
            }
        }
        val keptOriginal = KeptOriginalVideo.replace(original, copy, name)
        if (preferences.deleteOriginalAfterConverting.get() && !keptOriginal.delete()) {
            logcat(LogPriority.WARN) { "Could not delete ${keptOriginal.name}, kept it next to its conversion" }
        }
    }

    // Some hardware encoders accept the video and never return a frame, which would block the download queue.
    private suspend fun runFFmpeg(arguments: Array<String>, onTimeMs: (Double) -> Unit) = coroutineScope {
        val lastTimeMs = MutableStateFlow(0.0)
        val stallWatchdog = launch {
            lastTimeMs.collectLatest {
                delay(STALL_TIMEOUT)
                throw FFmpegFailedException("no progress in $STALL_TIMEOUT")
            }
        }
        suspendCancellableCoroutine { continuation ->
            val session = FFmpegKit.executeWithArgumentsAsync(
                arguments,
                {
                    if (it.getReturnCode()?.isValueSuccess() == true) {
                        continuation.resume(Unit)
                    } else {
                        continuation.resumeWithException(FFmpegFailedException("return code ${it.getReturnCode()}"))
                    }
                },
                null,
                { statistics ->
                    lastTimeMs.value = statistics.time
                    onTimeMs(statistics.time)
                },
            )
            continuation.invokeOnCancellation { session.cancel() }
        }
        stallWatchdog.cancel()
    }

    private companion object {
        val STALL_TIMEOUT = 2.minutes
    }
}
