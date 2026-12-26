package eu.kanade.tachiyomi.ui.download.library

/**
 * Pure JVM selection and batch action coordinator matching Android's `DownloadBatchActions`.
 */
class DownloadBatchActions(
    private val onDeleteIds: (Set<Long>) -> Unit,
    private val onSetFinished: (Set<Long>, Boolean) -> Unit = { _, _ -> },
    private val onSetBookmarked: (Set<Long>, Boolean) -> Unit = { _, _ -> },
) {
    fun toggleSelection(current: Set<Long>, id: Long): Set<Long> =
        if (id in current) current - id else current + id

    fun selectAll(visibleIds: List<Long>): Set<Long> = visibleIds.toSet()

    fun clearSelection(): Set<Long> = emptySet()

    fun deleteSelected(selected: Set<Long>): Set<Long> {
        if (selected.isNotEmpty()) onDeleteIds(selected)
        return emptySet()
    }

    fun markFinished(selected: Set<Long>, finished: Boolean): Set<Long> {
        if (selected.isNotEmpty()) onSetFinished(selected, finished)
        return emptySet()
    }

    fun setBookmarked(selected: Set<Long>, bookmarked: Boolean): Set<Long> {
        if (selected.isNotEmpty()) onSetBookmarked(selected, bookmarked)
        return emptySet()
    }
}
