package eu.kanade.tachiyomi.data.download.anime

import logcat.LogPriority
import okio.ByteString.Companion.encodeUtf8
import tachiyomi.core.common.util.system.logcat
import java.io.File
import java.io.IOException

/**
 * Keeps the parts of an unfinished download (HLS segments, ranges of a video file) in [dir], so that
 * a download that was paused or interrupted doesn't fetch them again. FFmpeg can't continue a file
 * it left halfway: it starts over, and [DownloadStreamRelay] gives it the parts kept here.
 *
 * The parts belong to one video of the episode, [video]. Opening the store for another one deletes
 * them, since parts of different videos must never end up in the same file.
 */
internal class DownloadPartStore(
    private val dir: File,
    video: String,
    private val availableSpace: () -> Long = { dir.usableSpace },
) {

    init {
        val owner = File(dir, OWNER_FILE)
        if (!owner.isFile || owner.readText() != video) {
            dir.deleteRecursively()
            dir.mkdirs()
            owner.writeText(video)
        }
        dir.listFiles { file -> file.name.endsWith(UNFINISHED_EXTENSION) }.orEmpty().forEach { it.delete() }
    }

    fun find(key: String): File? = partFile(key).takeIf(File::isFile)

    /** Keeps a complete part. Without room for it, or if writing it fails, the download goes on without it. */
    fun save(key: String, bytes: ByteArray) {
        if (availableSpace() - bytes.size < RESERVED_SPACE) return
        var unfinished: File? = null
        try {
            unfinished = File.createTempFile("part", UNFINISHED_EXTENSION, dir)
            unfinished.writeBytes(bytes)
            unfinished.renameTo(partFile(key))
        } catch (e: IOException) {
            logcat(LogPriority.WARN, e) { "Could not keep a part of the download" }
        } finally {
            unfinished?.delete()
        }
    }

    /**
     * Where a video file of [size] bytes is written from start to end. What it already holds is the
     * start of that file, left by an earlier attempt.
     */
    fun videoFile(size: Long): File = File(dir, "$size$VIDEO_FILE_EXTENSION")

    fun clear() {
        dir.deleteRecursively()
    }

    private fun partFile(key: String) = File(dir, key.encodeUtf8().sha256().hex())

    private companion object {
        const val OWNER_FILE = "video"
        const val VIDEO_FILE_EXTENSION = ".file"
        const val UNFINISHED_EXTENSION = ".tmp"

        // The finished video still has to be written while the parts are kept
        const val RESERVED_SPACE = 1024L * 1024 * 1024
    }
}
