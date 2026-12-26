package eu.kanade.tachiyomi.ui.download.library.data

/**
 * Pure JVM helper filtering hidden/private entry IDs matching Android's `SecretDownloadIds`.
 */
object SecretDownloadIds {
    fun filterVisibleIds(ids: Iterable<Long>, hiddenIds: Set<Long>): List<Long> =
        if (hiddenIds.isEmpty()) ids.toList() else ids.filterNot { it in hiddenIds }

    fun isHidden(entryId: Long, hiddenIds: Set<Long>): Boolean = entryId in hiddenIds
}
