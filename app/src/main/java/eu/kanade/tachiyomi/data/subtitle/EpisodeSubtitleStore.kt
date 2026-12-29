package eu.kanade.tachiyomi.data.subtitle

import android.net.Uri
import com.hippo.unifile.UniFile
import java.io.File
import java.io.IOException
import java.security.MessageDigest

/**
 * Keeps the online subtitle of each episode: in the app's own storage under [root], so a later play
 * finds it, and for a downloaded episode also as a file next to its video, which is deleted with it.
 */
internal class EpisodeSubtitleStore(private val root: File) {

    /**
     * Keeps [subtitle] in place of the episode's earlier one.
     *
     * @param episode what identifies the episode, see [EpisodeSubtitles].
     * @param episodeDir the directory the episode is downloaded in, if it is.
     * @param picked whether the user chose it. One found automatically is only kept with the download.
     */
    @Synchronized
    fun save(
        episode: String,
        episodeDir: UniFile?,
        subtitle: DownloadedSubtitle,
        language: String,
        picked: Boolean,
    ): StoredSubtitle? {
        val bytes = subtitle.text.toByteArray()
        // mpv recognizes a file it already loaded by its name, so another subtitle needs another one
        val id = sha256(bytes).take(8)
        val kind = if (picked) PICKED else AUTOMATIC
        val name = "$PREFIX.$kind.${language.fileSafe()}.$id.${subtitle.format.extension}"

        if (!picked) {
            // The user may have picked one while this one was looked for
            return if (find(episode, episodeDir) == null) episodeDir?.let { write(it, name, bytes) } else null
        }

        val directory = directoryOf(episode)
        directory.mkdirs()
        directory.listFiles().orEmpty().forEach { it.delete() }
        val file = File(directory, name)
        try {
            file.writeBytes(bytes)
        } catch (e: IOException) {
            file.delete()
            throw e
        }
        prune()
        episodeDir?.let { write(it, name, bytes) }
        return stored(UniFile.fromFile(file)!!, isSelected = true)
    }

    /** The subtitle picked for the episode, or else the one in its download. */
    @Synchronized
    fun find(episode: String, episodeDir: UniFile?): StoredSubtitle? {
        val isSelected = !File(directoryOf(episode), NOT_SELECTED).exists()
        return (findKept(episode) ?: episodeDir?.let(::findIn))?.let { stored(it, isSelected) }
    }

    /** Copies the subtitle picked for the episode while streaming into its finished download. */
    @Synchronized
    fun addToDownload(episode: String, episodeDir: UniFile): Boolean {
        val kept = findKept(episode) ?: return false
        return write(episodeDir, kept.name!!, kept.openInputStream().use { it.readBytes() }) != null
    }

    /** Remembers whether the episode plays with its online subtitle, or the user went back to another. */
    @Synchronized
    fun setSelected(episode: String, isSelected: Boolean) {
        val mark = File(directoryOf(episode), NOT_SELECTED)
        if (isSelected) {
            mark.delete()
        } else {
            mark.parentFile!!.mkdirs()
            mark.createNewFile()
        }
    }

    private fun write(directory: UniFile, name: String, bytes: ByteArray): StoredSubtitle? {
        // Deleted in the meantime
        if (!directory.isDirectory) return null
        val existing = directory.listFiles().orEmpty().filter { it.isSubtitle() }
        val file = existing.firstOrNull { it.name == name } ?: directory.createFile(name) ?: return null
        try {
            file.openOutputStream().use { it.write(bytes) }
        } catch (e: IOException) {
            file.delete()
            throw e
        }
        existing.filter { it.name != name }.forEach { it.delete() }
        return stored(file, isSelected = true)
    }

    private fun findKept(episode: String): UniFile? = UniFile.fromFile(directoryOf(episode))?.let(::findIn)

    private fun findIn(directory: UniFile): UniFile? = directory.listFiles().orEmpty().firstOrNull { it.isSubtitle() }

    private fun UniFile.isSubtitle() = FILE_NAME.matches(name.orEmpty())

    private fun stored(file: UniFile, isSelected: Boolean): StoredSubtitle? {
        val (kind, language, extension) = FILE_NAME.matchEntire(file.name.orEmpty())?.destructured ?: return null
        val format = SubtitleFormat.entries.firstOrNull { it.extension == extension } ?: return null
        return StoredSubtitle(file, language, format, isPicked = kind == PICKED && isSelected)
    }

    private fun directoryOf(episode: String) = File(root, sha256(episode.toByteArray()))

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    private fun prune() {
        root.listFiles().orEmpty().sortedByDescending { it.lastModified() }.drop(MAX_EPISODES)
            .forEach { it.deleteRecursively() }
    }

    private fun String.fileSafe() = filter { it.isLetterOrDigit() || it == '-' }.ifEmpty { "und" }

    companion object {
        private const val PREFIX = "online-subtitle"
        private const val PICKED = "picked"
        private const val AUTOMATIC = "auto"
        private const val NOT_SELECTED = "not-selected"
        private const val MAX_EPISODES = 500
        private val FILE_NAME = Regex("""$PREFIX\.($PICKED|$AUTOMATIC)\.([\p{L}\d-]+)\.[0-9a-f]{8}\.(srt|ass|vtt)""")
    }
}

/**
 * An episode's online subtitle on the device.
 *
 * @property isPicked whether the episode plays with it whatever else it offers: the user chose it and
 * didn't switch to another since.
 */
class StoredSubtitle(
    private val file: UniFile,
    val language: String,
    val format: SubtitleFormat,
    val isPicked: Boolean,
) {
    val uri: Uri get() = file.uri

    fun readText(): String = file.openInputStream().use { it.readBytes() }.toString(Charsets.UTF_8)
}
