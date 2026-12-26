package eu.kanade.tachiyomi.data.download.anime

import eu.kanade.tachiyomi.data.download.anime.model.AnimeDownload
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Pure JVM anime download status/progress publisher matching Android's `AnimeDownloadNotifier`.
 */
class AnimeDownloadNotifier {
    data class Notice(
        val title: String,
        val message: String,
        val progress: Int = 0,
        val isError: Boolean = false,
    )

    private val _current = MutableStateFlow<Notice?>(null)
    val current: StateFlow<Notice?> = _current.asStateFlow()

    fun onProgressChange(download: AnimeDownload) {
        _current.value = Notice(
            title = download.animeTitle,
            message = download.episodeName,
            progress = download.progress,
        )
    }

    fun onError(error: String, episodeName: String? = null) {
        _current.value = Notice(
            title = episodeName.orEmpty(),
            message = error,
            isError = true,
        )
    }

    fun onComplete() {
        _current.value = null
    }
}
