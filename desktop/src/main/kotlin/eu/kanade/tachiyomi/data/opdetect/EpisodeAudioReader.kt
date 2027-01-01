package eu.kanade.tachiyomi.data.opdetect

import com.animetail.desktop.player.EmbeddedMpvEngine
import eu.kanade.tachiyomi.util.storage.toFFmpegString
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale

/**
 * Desktop port of Android's `EpisodeAudioReader`.
 * Decodes head & tail audio windows (mono s16le PCM at 5512 Hz) using `ffmpeg`/`ffprobe` on PATH
 * or falls back to headless `libmpv` encoding (`--o=<pcm> --of=s16le --oac=pcm_s16le`).
 * Fingerprints are cached by `(animeId, episodeId, fileSize)` on disk using real audio decoding.
 */
class EpisodeAudioReader(private val cacheRootDir: File) {

    private val cacheDir: File get() = File(cacheRootDir, CACHE_DIR)

    suspend fun read(animeId: Long, episodeId: Long, file: File): EpisodeAudio? = withContext(Dispatchers.IO) {
        if (!file.exists() || !file.isFile) return@withContext null
        val size = file.length()
        val cached = cacheFile(animeId, episodeId, size).takeIf { size > 0L }
        cached?.let(::readCached)?.let { return@withContext it }

        val duration = probeDuration(file) ?: return@withContext null
        if (duration <= 0.0) return@withContext null
        val headRange = OpeningEndingDetection.headWindow(duration)
        val tailRange = OpeningEndingDetection.tailWindow(duration)
        val head = fingerprintWindow(file, headRange)?.let { WindowFingerprint(headRange.start, it) }
        val tail = fingerprintWindow(file, tailRange)?.let { WindowFingerprint(tailRange.start, it) }
        if (head == null && tail == null) return@withContext null
        val audio = EpisodeAudio(duration, head, tail)
        if (cached != null && head != null && tail != null) writeCached(cached, audio)
        audio
    }

    fun prune(animeId: Long, keep: Map<Long, Long>) {
        val keepNames = keep.map { (episodeId, size) -> cacheFile(animeId, episodeId, size).name }.toSet()
        cacheDir.listFiles { f -> f.name.startsWith("${animeId}_") && f.name !in keepNames }
            ?.forEach { it.delete() }
    }

    private fun cacheFile(animeId: Long, episodeId: Long, size: Long): File =
        File(cacheDir, "${animeId}_${episodeId}_${size}_v$CACHE_VERSION.fp")

    private fun readCached(file: File): EpisodeAudio? {
        if (!file.exists()) return null
        return try {
            DataInputStream(file.inputStream().buffered()).use { input ->
                val duration = input.readDouble()
                val headOffset = input.readDouble()
                val head = AudioFingerprint.readFrom(input)
                val tailOffset = input.readDouble()
                val tail = AudioFingerprint.readFrom(input)
                EpisodeAudio(duration, WindowFingerprint(headOffset, head), WindowFingerprint(tailOffset, tail))
            }
        } catch (_: IOException) {
            runCatching { file.delete() }
            null
        }
    }

    private fun writeCached(file: File, audio: EpisodeAudio) {
        runCatching {
            file.parentFile?.mkdirs()
            val tmp = File(file.path + ".tmp")
            DataOutputStream(tmp.outputStream().buffered()).use { out ->
                out.writeDouble(audio.durationSeconds)
                out.writeDouble(audio.head!!.offsetSeconds)
                audio.head.fingerprint.writeTo(out)
                out.writeDouble(audio.tail!!.offsetSeconds)
                audio.tail.fingerprint.writeTo(out)
            }
            if (!tmp.renameTo(file)) {
                tmp.copyTo(file, overwrite = true)
                tmp.delete()
            }
        }
    }

    private fun probeDuration(file: File): Double? {
        findExecutable("ffprobe")?.let { ffprobe ->
            val dur = runCatching {
                val proc = ProcessBuilder(
                    ffprobe,
                    "-v",
                    "error",
                    "-show_entries",
                    "format=duration",
                    "-of",
                    "default=noprint_wrappers=1:nokey=1",
                    file.absolutePath,
                ).redirectErrorStream(true).start()
                val out = proc.inputStream.bufferedReader().readText()
                if (proc.waitFor() == 0) {
                    out.lineSequence().mapNotNull { it.trim().toDoubleOrNull() }.lastOrNull { it > 0.0 }
                } else {
                    null
                }
            }.getOrNull()
            if (dur != null) return dur
        }
        return probeDurationViaLibMpv(file)
    }

    private fun probeDurationViaLibMpv(file: File): Double? {
        val engine = EmbeddedMpvEngine()
        return try {
            engine.initialize(wid = null, headless = true).getOrNull() ?: return null
            engine.setStringProperty("pause", "yes")
            engine.executeCommandString("loadfile \"${file.absolutePath.replace("\\", "/")}\" replace")
            repeat(30) {
                val d = engine.getStringProperty("duration")?.toDoubleOrNull()
                if (d != null && d > 0.0) return d
                Thread.sleep(100)
            }
            null
        } catch (_: Throwable) {
            null
        } finally {
            engine.destroy()
        }
    }

    private fun fingerprintWindow(file: File, range: ClosedFloatingPointRange<Double>): AudioFingerprint? {
        val pcm = File.createTempFile("op_ed_", ".pcm", cacheDir.apply { mkdirs() })
        return try {
            val extracted = extractPcmWithFfmpeg(file, pcm, range) || extractPcmWithLibMpv(file, pcm, range)
            if (!extracted || !pcm.exists() || pcm.length() < AudioFingerprinter.FRAME_SIZE * 2L) {
                return null
            }
            val bytes = pcm.readBytes()
            val samples = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
            AudioFingerprinter.fingerprint(ShortArray(samples.remaining()).also { samples.get(it) })
        } finally {
            runCatching { pcm.delete() }
        }
    }

    private fun extractPcmWithFfmpeg(
        file: File,
        pcmOut: File,
        range: ClosedFloatingPointRange<Double>,
    ): Boolean {
        val ffmpeg = findExecutable("ffmpeg") ?: return false
        val args = listOf(ffmpeg) + OpeningEndingDetection.decodeArguments(
            input = file.absolutePath.toFFmpegString(),
            output = pcmOut.absolutePath.toFFmpegString(),
            startSeconds = range.start,
            durationSeconds = (range.endInclusive - range.start).coerceAtLeast(0.1),
        ).toList()
        return runCatching {
            val proc = ProcessBuilder(args).redirectErrorStream(true).start()
            proc.inputStream.bufferedReader().readText()
            proc.waitFor() == 0 && pcmOut.exists() && pcmOut.length() > 0L
        }.getOrDefault(false)
    }

    private fun extractPcmWithLibMpv(
        file: File,
        pcmOut: File,
        range: ClosedFloatingPointRange<Double>,
    ): Boolean {
        val mpv = findExecutable("mpv") ?: return false
        val dur = (range.endInclusive - range.start).coerceAtLeast(0.1)
        val args = listOf(
            mpv,
            "--no-config",
            "--vid=no",
            "--sid=no",
            "--audio-channels=mono",
            "--audio-samplerate=${AudioFingerprinter.SAMPLE_RATE}",
            "--of=s16le",
            "--oac=pcm_s16le",
            "--start=${String.format(Locale.ROOT, "%.3f", range.start)}",
            "--length=${String.format(Locale.ROOT, "%.3f", dur)}",
            "--o=${pcmOut.absolutePath}",
            file.absolutePath,
        )
        return runCatching {
            val proc = ProcessBuilder(args).redirectErrorStream(true).start()
            proc.inputStream.bufferedReader().readText()
            proc.waitFor() == 0 && pcmOut.exists() && pcmOut.length() > 0L
        }.getOrDefault(false)
    }

    private fun findExecutable(command: String): String? = runCatching {
        val os = System.getProperty("os.name").lowercase(Locale.ROOT)
        val lookup = if (os.contains("win")) listOf("where.exe", command) else listOf("which", command)
        val proc = ProcessBuilder(lookup).redirectErrorStream(true).start()
        val lines = proc.inputStream.bufferedReader().readLines()
        if (proc.waitFor() == 0) {
            lines.firstOrNull { it.isNotBlank() && File(it.trim()).exists() }?.trim()
        } else {
            null
        }
    }.getOrNull()

    companion object {
        const val CACHE_DIR = "op_ed_fingerprints"
        private const val CACHE_VERSION = 1
    }
}
