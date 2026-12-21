package eu.kanade.tachiyomi.data.cache

import eu.kanade.tachiyomi.util.storage.DiskUtil
import java.io.File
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
        ConcurrentHashMap.newKeySet<String>().apply { directory.list()?.let(::addAll) }
    }

    fun file(entryId: Long?): File = File(directory, fileName(entryId))

    fun exists(entryId: Long?): Boolean = fileName(entryId) in storedNames

    fun write(entryId: Long?, stream: InputStream) {
        file(entryId).outputStream().use { stream.copyTo(it) }
        storedNames += fileName(entryId)
    }

    /**
     * @return whether a file was deleted.
     */
    fun delete(entryId: Long?): Boolean {
        storedNames -= fileName(entryId)
        val file = file(entryId)
        return file.exists() && file.delete()
    }

    /**
     * Deletes the images of entries whose database rows are gone.
     *
     * @param existingIds ids of every entry still in the database.
     * @return number of deleted files.
     */
    fun deleteOrphans(existingIds: Collection<Long>): Int {
        val ownedNames = existingIds.mapTo(HashSet(), ::fileName)
        return storedNames.filterNot { it in ownedNames }
            .count { name ->
                storedNames -= name
                File(directory, name).delete()
            }
    }

    private fun fileName(entryId: Long?): String = DiskUtil.hashKeyForDisk(entryId.toString())
}
