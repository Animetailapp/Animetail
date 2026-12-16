package eu.kanade.tachiyomi.ui.download.library.data

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.hippo.unifile.UniFile
import eu.kanade.tachiyomi.ui.download.library.model.DownloadedFile
import eu.kanade.tachiyomi.util.lang.compareToCaseInsensitiveNaturalOrder
import mihon.core.archive.archiveReader
import tachiyomi.core.common.util.system.ImageUtil
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

/** Images taken from the downloaded videos and archives, kept in the cache folder. */
internal class DownloadThumbnails(private val context: Context) {

    private val folder = File(context.cacheDir, "downloaded_thumbnails")
    private val known = ConcurrentHashMap<DownloadedFile, String>()
    private val pruned = AtomicBoolean(false)

    /** Returns the image of [file] if it was already found in this session; doesn't touch the disk. */
    fun cached(file: DownloadedFile): String? = file.firstPageUri?.toString() ?: known[file]

    /** Returns the image of [file], taking it from the download the first time. */
    fun getOrCreate(file: DownloadedFile): String? {
        cached(file)?.let { return it }
        val output = thumbnailFile(file) ?: return null
        if (output.isFile) return output.absolutePath.also { known[file] = it }
        folder.mkdirs()
        // Written apart and then renamed, so that a list never shows a half-written image
        val partial = File.createTempFile("partial", null, folder)
        val created = try {
            val written = when {
                file.videoUri != null -> writeVideoFrame(file.videoUri, partial)
                file.archiveUri != null -> writeChapterPage(file.archiveUri, partial)
                else -> false
            }
            written && partial.length() > 0L && partial.renameTo(output)
        } finally {
            partial.delete()
        }
        if (!created) return null
        if (pruned.compareAndSet(false, true)) prune()
        return output.absolutePath.also { known[file] = it }
    }

    // Once per session is enough to keep the folder bounded; listing it after every image isn't.
    private fun prune() {
        folder.listFiles().orEmpty().sortedByDescending(File::lastModified).drop(MAX_THUMBNAILS).forEach(File::delete)
    }

    private fun thumbnailFile(file: DownloadedFile): File? {
        val uri = file.videoUri ?: file.archiveUri ?: return null
        val name = MessageDigest.getInstance("SHA-256").digest("$uri|${file.modifiedAt}".toByteArray())
            .joinToString("") { "%02x".format(it) }
        return File(folder, name)
    }

    private fun writeVideoFrame(uri: Uri, output: File): Boolean = runCatching {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            val durationUs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()?.times(1_000L)
            val representativeTimeUs = durationUs?.div(3L)?.coerceAtLeast(5_000_000L) ?: 10_000_000L
            val frame = retriever.getFrameAtTime(representativeTimeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.getFrameAtTime(durationUs?.div(2L) ?: 0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.getFrameAtTime(0, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: return false
            try {
                val scaled = if (frame.width > 640 || frame.height > 640) {
                    val scale = minOf(640f / frame.width, 640f / frame.height)
                    Bitmap.createScaledBitmap(
                        frame,
                        (frame.width * scale).toInt(),
                        (frame.height * scale).toInt(),
                        true,
                    )
                } else {
                    frame
                }
                try {
                    output.outputStream().use { scaled.compress(Bitmap.CompressFormat.JPEG, 82, it) }
                } finally {
                    if (scaled !== frame) scaled.recycle()
                }
            } finally {
                frame.recycle()
            }
        } finally {
            retriever.release()
        }
        true
    }.getOrDefault(false)

    private fun writeChapterPage(uri: Uri, output: File): Boolean = runCatching {
        val archiveFile = UniFile.fromUri(context, uri) ?: return false
        archiveFile.archiveReader(context).use { reader ->
            reader.useEntries { entries ->
                val pages = entries.filter { entry ->
                    entry.isFile && ImageUtil.isImage(entry.name) { reader.getInputStream(entry.name)!! }
                }.sortedWith { first, second ->
                    first.name.compareToCaseInsensitiveNaturalOrder(second.name)
                }.toList()
                val firstPage = pages.firstOrNull {
                    it.name.substringAfterLast('/').substringBeforeLast('.')
                        .equals("cover", ignoreCase = true) ||
                        it.name.substringAfterLast('/').substringBeforeLast('.')
                            .equals("frontcover", ignoreCase = true)
                } ?: pages.firstOrNull { page ->
                    page.name.endsWith(".webp", ignoreCase = true) &&
                        reader.getInputStream(page.name)?.use(::isLandscapeWebp) == true
                } ?: pages.getOrNull(2) ?: pages.getOrNull(1) ?: pages.firstOrNull() ?: return@useEntries false
                reader.getInputStream(firstPage.name)?.use { input ->
                    output.outputStream().use { target -> input.copyTo(target) }
                } != null
            }
        }
    }.getOrDefault(false)

    private companion object {
        const val MAX_THUMBNAILS = 500
    }
}
