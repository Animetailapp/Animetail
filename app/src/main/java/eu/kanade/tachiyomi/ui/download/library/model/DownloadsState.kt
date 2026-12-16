package eu.kanade.tachiyomi.ui.download.library.model

internal sealed interface DownloadsState<out T> {
    data object Loading : DownloadsState<Nothing>
    data object Failed : DownloadsState<Nothing>
    data class Ready<T>(val data: T) : DownloadsState<T>
}
