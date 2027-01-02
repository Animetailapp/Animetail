package eu.kanade.tachiyomi.data.download.anime

import com.hippo.unifile.UniFile
import eu.kanade.tachiyomi.util.storage.renameToOrCopy
import tachiyomi.core.common.storage.extension
import java.io.IOException

/** Which video an episode keeps when its original was kept next to the conversion. */
enum class KeptVideo {
    CONVERTED,
    ORIGINAL,
}

/**
 * The original video [DownloadConverter] keeps next to a conversion when the user doesn't want it
 * deleted. It is named `<video>.original.mkv` (or `.mp4`) and never played while the conversion exists.
 */
internal object KeptOriginalVideo {

    const val SUFFIX = ".original"

    fun nameFor(videoName: String): String {
        val extension = videoName.substringAfterLast('.')
        return "${videoName.removeSuffix(".$extension")}$SUFFIX.$extension"
    }

    fun isKeptOriginal(fileName: String?): Boolean {
        return fileName.orEmpty().substringBeforeLast('.').endsWith(SUFFIX)
    }

    /**
     * Puts [converted] in the place of [original] as [name], and keeps the original under [nameFor]
     * its name. Throws when a file can't be renamed, with the original back under its own name.
     */
    fun replace(original: UniFile, converted: UniFile, name: String): UniFile {
        val originalName = original.name!!
        val kept = original.renameToOrCopy(nameFor(originalName)) ?: throw IOException("Could not rename $originalName")
        if (converted.renameToOrCopy(name) == null) {
            kept.renameToOrCopy(originalName)
            throw IOException("Could not rename ${converted.name} to $name")
        }
        return kept
    }

    fun find(episodeDir: UniFile): UniFile? {
        return episodeDir.listFiles().orEmpty().firstOrNull { it.isFile && isKeptOriginal(it.name) }
    }

    /**
     * Leaves [episodeDir] with only the [keep] video. Keeping the original deletes the conversion
     * and gives the original its name back. Returns false when a file couldn't be changed.
     */
    fun keepOnly(episodeDir: UniFile, keep: KeptVideo): Boolean {
        val original = find(episodeDir) ?: return true
        if (keep == KeptVideo.CONVERTED) return original.delete()

        val conversions = episodeDir.listFiles().orEmpty()
            .filter { it.isFile && !isKeptOriginal(it.name) && it.extension in VIDEO_EXTENSIONS }
        if (!conversions.all(UniFile::delete)) return false
        val name = original.name!!.replaceFirst("$SUFFIX.", ".")
        return original.renameToOrCopy(name) != null
    }

    private val VIDEO_EXTENSIONS = setOf("mkv", "mp4")
}
