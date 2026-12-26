package eu.kanade.tachiyomi.ui.download.library.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat
import java.io.File

@Serializable
internal data class FolderSize(
    val count: Int,
    val folderModifiedAt: Long,
    val bytes: Long?,
    val latestModifiedAt: Long,
)

internal class DownloadSizeStore(private val file: File) {

    @Synchronized
    fun read(): Map<String, FolderSize> = try {
        if (file.exists()) Json.decodeFromString<Map<String, FolderSize>>(file.readText()) else emptyMap()
    } catch (error: Exception) {
        logcat(LogPriority.WARN, error) { "Couldn't read the download sizes" }
        emptyMap()
    }

    @Synchronized
    fun write(sizes: Map<String, FolderSize>) {
        try {
            val temporary = File(file.path + ".tmp")
            temporary.writeText(Json.encodeToString(sizes.filterValues { it.bytes != null }))
            if (!temporary.renameTo(file)) temporary.delete()
        } catch (error: Exception) {
            logcat(LogPriority.WARN, error) { "Couldn't save the download sizes" }
        }
    }
}
