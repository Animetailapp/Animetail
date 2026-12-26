package eu.kanade.tachiyomi.ui.download.library

import com.animetail.desktop.download.DownloadManager
import eu.kanade.tachiyomi.ui.download.library.data.DownloadedMedia
import eu.kanade.tachiyomi.ui.download.library.model.DownloadCatalog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

/**
 * Pure JVM state holder for downloaded titles catalog matching Android's `DownloadedTitlesViewModel`.
 */
class DownloadedTitlesViewModel(
    private val downloadManager: DownloadManager,
    private val storageDir: File? = null,
    private val sourceNameResolver: (Long) -> String = { it.toString() },
) {
    private val _animeCatalog = MutableStateFlow(DownloadCatalog())
    val animeCatalog: StateFlow<DownloadCatalog> = _animeCatalog.asStateFlow()

    private val _mangaCatalog = MutableStateFlow(DownloadCatalog())
    val mangaCatalog: StateFlow<DownloadCatalog> = _mangaCatalog.asStateFlow()

    private val _selectedIds = MutableStateFlow<Set<Long>>(emptySet())
    val selectedIds: StateFlow<Set<Long>> = _selectedIds.asStateFlow()

    fun refresh() {
        _animeCatalog.value = DownloadedMedia.loadCatalog(downloadManager, true, storageDir, sourceNameResolver)
        _mangaCatalog.value = DownloadedMedia.loadCatalog(downloadManager, false, storageDir, sourceNameResolver)
    }

    fun toggleSelection(id: Long) {
        val current = _selectedIds.value
        _selectedIds.value = if (id in current) current - id else current + id
    }

    fun clearSelection() {
        _selectedIds.value = emptySet()
    }
}
