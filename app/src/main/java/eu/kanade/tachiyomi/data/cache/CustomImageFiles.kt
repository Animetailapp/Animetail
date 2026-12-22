package eu.kanade.tachiyomi.data.cache

import eu.kanade.tachiyomi.util.storage.DiskUtil
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.util.concurrent.ConcurrentHashMap

/**
 * User-picked images stored in [directory], one file per entry named after the hashed entry id.
 *
 * The file names are kept in memory because cover keyers ask for every item of a browse or
 * library list, often on the main thread, and any entry can have a custom image.
 */
class CustomImageFiles(private val directory: File) {

    private val storedNames: MutableSet<String> by lazy {
        ConcurrentHashMap.newKeySet<String>().apply {
            directory.list()?.filterNot { it.endsWith(PARTIAL_SUFFIX) }?.let(::addAll)
        }
    }

    fun file(entryId: Long?): File = File(directory, fileName(entryId))

    fun exists(entryId: Long?): Boolean = fileName(entryId) in storedNames

    fun write(entryId: Long?, stream: InputStream) {
        val target = file(entryId)
        val partial = File(directory, "${target.name}$PARTIAL_SUFFIX")
        partial.outputStream().use { stream.copyTo(it) }
        if (!partial.renameTo(target)) {
            partial.delete()
            throw IOException("Couldn't store the custom image at ${target.name}")
        }
        storedNames += target.name
    }

    /**
     * @return whether a file was deleted.
     */
    fun delete(entryId: Long?): Boolean {
        val file = file(entryId)
        if (!file.exists()) {
            storedNames -= file.name
            return false
        }
        val deleted = file.delete()
        if (deleted) storedNames -= file.name
        return deleted
    }

    /**
     * Deletes the images of entries whose database rows are gone.
     *
     * The stored names are read before the ids are loaded, so an image added in between (its row
     * already exists, but may be missing from a list loaded earlier) is never mistaken for an orphan.
     *
     * @param loadExistingIds ids of every entry still in the database.
     * @return number of deleted files.
     */
    suspend fun deleteOrphans(loadExistingIds: suspend () -> Collection<Long>): Int {
        val candidates = storedNames.toList()
        val ownedNames = loadExistingIds().mapTo(HashSet(), ::fileName)
        return candidates.filterNot { it in ownedNames }
            .count { name ->
                val deleted = File(directory, name).delete()
                if (deleted) storedNames -= name
                deleted
            }
    }

    private fun fileName(entryId: Long?): String = DiskUtil.hashKeyForDisk(entryId.toString())

    private companion object {
        const val PARTIAL_SUFFIX = ".tmp"
    }
}
