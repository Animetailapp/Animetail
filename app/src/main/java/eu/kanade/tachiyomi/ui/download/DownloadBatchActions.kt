package eu.kanade.tachiyomi.ui.download

import android.content.Context
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import eu.kanade.tachiyomi.ui.entries.anime.cast.AnimeCastController
import eu.kanade.tachiyomi.ui.entries.anime.cast.AnimeCastDialogs
import eu.kanade.tachiyomi.ui.entries.anime.cast.rememberAnimeCastController
import eu.kanade.tachiyomi.ui.main.MainActivity
import eu.kanade.tachiyomi.ui.player.PlayerActivity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import logcat.LogPriority
import tachiyomi.core.common.util.lang.withIOContext
import tachiyomi.core.common.util.system.logcat
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

@Composable
internal fun rememberDownloadBatchActions(viewModel: DownloadedTitlesViewModel, anime: Boolean): DownloadBatchActions {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cast = if (anime) rememberAnimeCastController() else null
    val missing = stringResource(TLMR.strings.downloads_file_missing)
    val openError = stringResource(TLMR.strings.downloads_open_error)
    val actionError = stringResource(MR.strings.internal_error)
    if (cast != null) AnimeCastDialogs(cast)
    return remember(viewModel, context, scope, cast, missing, openError, actionError) {
        DownloadBatchActions(viewModel, context, scope, cast, missing, openError, actionError)
    }
}

internal class DownloadBatchActions(
    private val viewModel: DownloadedTitlesViewModel,
    private val context: Context,
    private val scope: CoroutineScope,
    private val castController: AnimeCastController?,
    private val missing: String,
    private val openError: String,
    private val actionError: String,
) {
    val snackbar = SnackbarHostState()
    private var running by mutableStateOf(false)
    val castEnabled get() = castController?.canSendEpisodes == true
    val busy get() = running || castController?.showDevicePicker == true ||
        castController?.sendState?.isQueueingDownloads == true

    fun play(external: Boolean, resolve: suspend () -> Map<Long, List<Long>>, onStarted: () -> Unit) {
        run(openError) {
            val selection = withIOContext { resolve() }
            val queue = selection.flatMap { (title, ids) -> ids.map { title to it } }
            if (queue.isEmpty()) return@run unavailable()
            if (external) {
                val videos = withIOContext { viewModel.castDownloads(selection) }
                if (videos.size != queue.size) return@run unavailable()
                if (videos.size == 1) {
                    val (title, episode, video) = videos.single()
                    MainActivity.startPlayerActivity(context, title.id, episode.id, true, title.source, video)
                } else {
                    val intent = withIOContext { externalDownloadPlaylist(context, videos) }
                    context.startActivity(intent)
                }
            } else {
                val available =
                    withIOContext { queue.filter { (title, item) -> viewModel.isOnDisk(true, title, item) } }
                if (available.size != queue.size) return@run unavailable()
                context.startActivity(PlayerActivity.newDownloadQueueIntent(context, available))
            }
            onStarted()
        }
    }

    fun cast(
        resolve: suspend () -> Map<Long, List<Long>>,
        onDispatched: () -> Unit,
        askSingle: Boolean = true,
    ) {
        val controller = castController ?: return
        if (busy) return
        controller.whenConnected {
            run(openError) {
                val selection = withIOContext { resolve() }
                val videos = withIOContext { viewModel.castDownloads(selection) }
                if (videos.isEmpty()) return@run unavailable()
                val requested = selection.values.sumOf { it.size }
                if (askSingle && requested == 1) {
                    val (title, episode, video) = videos.single()
                    controller.sendState.send(title, listOf(episode), video, ask = true, onDispatched = onDispatched)
                } else {
                    controller.sendState.enqueueDownloads(videos, requested, onQueued = onDispatched)
                }
            }
        }
    }

    fun finish(anime: Boolean, finished: Boolean, resolve: suspend () -> Map<Long, List<Long>>, onDone: () -> Unit) {
        run(actionError) {
            val updated = withIOContext { viewModel.setFinished(anime, resolve(), finished) }
            if (updated) onDone() else snackbar.showSnackbar(actionError)
        }
    }

    fun bookmark(anime: Boolean, title: Long, ids: Set<Long>, bookmarked: Boolean, onDone: () -> Unit) {
        run(actionError) {
            withIOContext { viewModel.setBookmarks(anime, title, ids, bookmarked) }
            onDone()
        }
    }

    fun delete(anime: Boolean, resolve: suspend () -> Map<Long, List<Long>>, onDone: () -> Unit) {
        run(actionError) {
            withContext(NonCancellable) {
                withIOContext { viewModel.deleteSelection(anime, resolve().mapValues { (_, ids) -> ids.toSet() }) }
            }
            onDone()
        }
    }

    private suspend fun unavailable() {
        viewModel.refresh(true)
        snackbar.showSnackbar(missing)
    }

    private fun run(errorMessage: String, action: suspend () -> Unit) {
        if (busy) return
        running = true
        scope.launch {
            try {
                action()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                logcat(LogPriority.ERROR, error)
                snackbar.showSnackbar(errorMessage)
            } finally {
                running = false
            }
        }
    }
}
