package eu.kanade.tachiyomi.data.download.anime

import java.io.File
import java.io.IOException

/**
 * Local files FFmpeg writes a download to when the download directory is a document tree, which
 * FFmpeg can't write to directly. The finished video is then copied into the episode directory.
 *
 * A finished video is kept here until it is saved in the episode directory: that copy fails when
 * the storage is too full for a second copy of the video, and some document providers fail it or
 * the rename that follows. The next attempt then only copies it again instead of downloading the
 * whole episode again.
 */
internal class FFmpegOutputCache(private val dir: File) {

    /** The file FFmpeg writes the episode's video to. */
    fun partialFile(episodeId: Long): File {
        dir.mkdirs()
        return File(dir, "$EPISODE_PREFIX$episodeId$PARTIAL_EXTENSION")
    }

    /** The file FFmpeg converts the episode's finished video to (see [DownloadConverter]). */
    fun conversionFile(episodeId: Long): File {
        dir.mkdirs()
        return File(dir, "$EPISODE_PREFIX$episodeId$CONVERSION_EXTENSION")
    }

    /** The file FFmpeg re-encodes only the video of the episode to, before adding the rest of its streams. */
    fun encodedVideoFile(episodeId: Long): File {
        dir.mkdirs()
        return File(dir, "$EPISODE_PREFIX$episodeId$ENCODED_VIDEO_EXTENSION")
    }

    /** Where the parts of the episode's unfinished download are kept (see [DownloadPartStore]). */
    fun partsDir(episodeId: Long): File = File(dir, "$EPISODE_PREFIX$episodeId$PARTS_EXTENSION")

    /** The episode's video FFmpeg finished, if it exists. */
    fun finishedFile(
        episodeId: Long,
    ): File? = File(dir, "$EPISODE_PREFIX$episodeId$FINISHED_EXTENSION").takeIf(File::isFile)

    /** Marks the episode's [partialFile] as finished. */
    fun finish(episodeId: Long): File {
        val finished = File(dir, "$EPISODE_PREFIX$episodeId$FINISHED_EXTENSION")
        if (!partialFile(episodeId).renameTo(finished)) throw IOException("Could not keep the downloaded video")
        return finished
    }

    /** Deletes the episode's files, finished or not. */
    fun delete(episodeId: Long) {
        partialFile(episodeId).delete()
        finishedFile(episodeId)?.delete()
        partsDir(episodeId).deleteRecursively()
    }

    /**
     * Deletes the files of downloads that are not running: everything except the finished videos
     * and the parts of [keepEpisodeIds], the downloads still queued.
     */
    fun clean(keepEpisodeIds: Set<Long>) {
        val kept = keepEpisodeIds.flatMapTo(mutableSetOf()) { id ->
            listOf("$EPISODE_PREFIX$id$FINISHED_EXTENSION", "$EPISODE_PREFIX$id$PARTS_EXTENSION")
        }
        dir.listFiles().orEmpty().forEach { file ->
            if (file.name !in kept) file.deleteRecursively()
        }
    }

    private companion object {
        const val EPISODE_PREFIX = "episode_"
        const val PARTIAL_EXTENSION = ".part"
        const val CONVERSION_EXTENSION = ".converted"
        const val ENCODED_VIDEO_EXTENSION = ".video"
        const val PARTS_EXTENSION = ".parts"
        const val FINISHED_EXTENSION = ".mkv"
    }
}
