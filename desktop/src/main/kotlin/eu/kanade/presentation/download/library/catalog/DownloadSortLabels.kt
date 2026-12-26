package eu.kanade.presentation.download.library.catalog

import androidx.compose.runtime.Composable
import com.animetail.desktop.i18n.stringRes

enum class DownloadSortMode {
    TITLE,
    SIZE,
    COUNT,
    RECENT,
}

@Composable
fun downloadSortLabel(mode: DownloadSortMode): String = when (mode) {
    DownloadSortMode.TITLE -> stringRes("action_sort_alpha", "Alphabetically")
    DownloadSortMode.SIZE -> stringRes("pref_storage_usage", "Size")
    DownloadSortMode.COUNT -> stringRes("action_sort_count", "Item count")
    DownloadSortMode.RECENT -> stringRes("action_sort_last_read", "Recently updated")
}
