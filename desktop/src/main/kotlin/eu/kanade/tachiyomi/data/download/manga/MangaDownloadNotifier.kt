package eu.kanade.tachiyomi.data.download.manga

import eu.kanade.tachiyomi.data.download.manga.model.MangaDownload
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Pure JVM manga download status/progress publisher matching Android's `MangaDownloadNotifier`.
 */
class MangaDownloadNotifier {
    data class Notice(
        val title: String,
        val message: String,
        val progress: Int = 0,
        val isError: Boolean = false,
    )

    private val _current = MutableStateFlow<Notice?>(null)
    val current: StateFlow<Notice?> = _current.asStateFlow()

    fun onProgressChange(download: MangaDownload) {
        _current.value = Notice(
            title = download.mangaTitle,
            message = download.chapterName,
            progress = download.progress,
        )
    }

    fun onError(error: String, chapterName: String? = null) {
        _current.value = Notice(
            title = chapterName.orEmpty(),
            message = error,
            isError = true,
        )
    }

    fun onComplete() {
        _current.value = null
    }
}
