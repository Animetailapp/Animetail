package eu.kanade.tachiyomi.ui.more

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.animetail.desktop.download.DownloadStatus
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.more.MoreScreen

sealed interface DownloadQueueState {
    data object Stopped : DownloadQueueState
    data class Paused(val pending: Int) : DownloadQueueState
    data class Downloading(val pending: Int) : DownloadQueueState
}

object MoreTab {
    @Composable
    fun title(): String = stringRes("label_more", "More")

    @Composable
    fun Content(appState: DesktopAppState) {
        val queue by appState.downloadManager.queue.collectAsState()
        val isPaused by appState.downloadManager.isPaused.collectAsState()
        val pendingCount = queue.count { it.status != DownloadStatus.COMPLETED }
        val queueState = when {
            pendingCount == 0 -> DownloadQueueState.Stopped
            isPaused -> DownloadQueueState.Paused(pendingCount)
            else -> DownloadQueueState.Downloading(pendingCount)
        }
        MoreScreen(
            appState = appState,
            downloadQueueState = queueState,
        )
    }
}
