package eu.kanade.tachiyomi.ui.download.library.data

import android.net.Uri
import com.hippo.unifile.UniFile
import eu.kanade.tachiyomi.data.download.anime.AnimeDownloader
import eu.kanade.tachiyomi.data.download.anime.KeptOriginalVideo
import eu.kanade.tachiyomi.data.download.manga.MangaDownloader
import eu.kanade.tachiyomi.ui.download.library.model.DownloadedFile
import eu.kanade.tachiyomi.ui.download.library.model.DownloadedFiles
import eu.kanade.tachiyomi.util.lang.compareToCaseInsensitiveNaturalOrder
import eu.kanade.tachiyomi.util.size
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import tachiyomi.core.common.storage.displayablePath
import tachiyomi.core.common.storage.extension
import tachiyomi.core.common.storage.nameWithoutExtension
import tachiyomi.core.common.util.system.ImageUtil
import java.io.InputStream

internal suspend fun readDownloadedFiles(
    directory: UniFile?,
    anime: Boolean,
    includeDetails: Boolean,
): DownloadedFiles? {
    val folder = directory ?: return null
    val files = folder.listFiles() ?: return null
    val tmpSuffix = if (anime) AnimeDownloader.TMP_DIR_SUFFIX else MangaDownloader.TMP_DIR_SUFFIX
    val extensions = if (anime) listOf("mp4", "mkv") else listOf("cbz")
    val byName = sortedMapOf<String, DownloadedFile>(String.CASE_INSENSITIVE_ORDER)
    var totalBytes = 0L
    var latestModifiedAt = 0L
    for (file in files) {
        currentCoroutineContext().ensureActive()
        val name = file.name ?: continue
        if (name.endsWith(tmpSuffix)) continue
        val directoryEntry = file.isDirectory
        if (!directoryEntry && (!file.isFile || file.extension !in extensions)) continue

        val children = if (directoryEntry) file.listFiles().orEmpty() else arrayOf(file)
        val bytes = if (directoryEntry) {
            children.sumOf { child -> child.size().coerceAtLeast(0) }
        } else {
            file.length().coerceAtLeast(0)
        }
        totalBytes += bytes
        val modifiedAt = file.lastModified().takeIf { it > 0 } ?: children.maxOfOrNull { it.lastModified() } ?: 0L
        latestModifiedAt = maxOf(latestModifiedAt, modifiedAt)

        if (includeDetails) {
            val video = if (anime) {
                children
                    .filter { it.isFile && ("video" in it.type.orEmpty() || it.extension in extensions) }
                    .minByOrNull { KeptOriginalVideo.isKeptOriginal(it.name) }
            } else {
                null
            }
            val pageFiles = if (!anime && directoryEntry) {
                children.filter { child ->
                    child.isFile && ImageUtil.isImage(child.name.orEmpty()) { child.openInputStream() }
                }.sortedWith { first, second ->
                    first.name.orEmpty().compareToCaseInsensitiveNaturalOrder(second.name.orEmpty())
                }
            } else {
                emptyList()
            }
            val details = DownloadedFile(
                bytes = bytes,
                modifiedAt = modifiedAt,
                videoUri = video?.uri,
                archiveUri = file.takeIf { !anime && !directoryEntry && it.extension == "cbz" }?.uri,
                fileName = video?.name ?: name,
                filePath = video?.displayablePath ?: file.displayablePath,
                pageCount = pageFiles.size.takeIf { !anime && directoryEntry },
                keptOriginalBytes = children.takeIf { anime }
                    ?.firstOrNull { it.isFile && KeptOriginalVideo.isKeptOriginal(it.name) }
                    ?.length(),
                firstPageUri = pageFiles.firstOrNull { it.nameWithoutExtension.isCoverPageName() }?.uri
                    ?: pageFiles.firstOrNull { page ->
                        page.extension == "webp" && page.openInputStream().use(::isLandscapeWebp)
                    }?.uri
                    ?: pageFiles.getOrNull(2)?.uri
                    ?: pageFiles.firstOrNull()?.uri,
            )
            byName[name] = details
            if (!directoryEntry) {
                file.nameWithoutExtension?.let { byName.putIfAbsent(it, details) }
            }
        }
    }
    return DownloadedFiles(totalBytes, byName, latestModifiedAt)
}

private fun String?.isCoverPageName(): Boolean = this?.lowercase() in setOf("cover", "frontcover", "front-cover")

internal fun isLandscapeWebp(input: InputStream): Boolean {
    val header = ByteArray(30)
    var offset = 0
    while (offset < header.size) {
        val count = input.read(header, offset, header.size - offset)
        if (count <= 0) return false
        offset += count
    }
    if (!header.copyOfRange(
            0,
            4,
        ).contentEquals(byteArrayOf('R'.code.toByte(), 'I'.code.toByte(), 'F'.code.toByte(), 'F'.code.toByte())) ||
        !header.copyOfRange(8, 16).contentEquals("WEBPVP8 ".toByteArray())
    ) {
        return false
    }
    val width = (header[26].toInt() and 0xFF) or ((header[27].toInt() and 0x3F) shl 8)
    val height = (header[28].toInt() and 0xFF) or ((header[29].toInt() and 0x3F) shl 8)
    return width > height * 1.15
}
