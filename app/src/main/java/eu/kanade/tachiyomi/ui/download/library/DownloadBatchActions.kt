package eu.kanade.tachiyomi.ui.download.library

import android.content.Context
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import eu.kanade.tachiyomi.ui.download.library.data.externalDownloadPlaylist
import eu.kanade.tachiyomi.ui.download.library.domain.DownloadOpenTarget
import eu.kanade.tachiyomi.ui.download.library.domain.downloadOpenTarget
import eu.kanade.tachiyomi.ui.download.library.model.DownloadedItem
import eu.kanade.tachiyomi.ui.entries.anime.cast.AnimeCastController
import eu.kanade.tachiyomi.ui.entries.anime.cast.AnimeCastDialogs
import eu.kanade.tachiyomi.ui.entries.anime.cast.rememberAnimeCastController
import eu.kanade.tachiyomi.ui.main.MainActivity
import eu.kanade.tachiyomi.ui.player.PlayerActivity
import eu.kanade.tachiyomi.ui.reader.ReaderActivity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import logcat.LogPriority
import mihon.app.di.appGraph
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

/**
 * Runs the actions on downloaded episodes and chapters one at a time, reporting failures in [snackbar].
 *
 * Every action returns whether it started: it doesn't while another one is still running.
 */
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

    /** Whether a cast device is connected, or null when cast is off or this media can't be cast. */
    val castConnected get() = castController?.takeIf { it.showsButton }?.isConnected

    /** Picks a cast device, or opens the controls of the connected one, like the anime screen's cast button. */
    fun openCast() {
        castController?.onCastButtonClicked()
    }

    /** The cast controls to show as a mini player, as in the anime screen, or null when it's hidden. */
    val castMiniPlayer get() = castController?.takeIf { it.showsMiniPlayer }
    val busy get() = running || castController?.showDevicePicker == true ||
        castController?.sendState?.isQueueingDownloads == true

    /**
     * Opens [item] in the player or reader. With a cast device connected and tap to cast on, an episode goes to the
     * device instead, as in the library; [external] picks a player and so always plays on the phone.
     */
    fun open(anime: Boolean, titleId: Long, item: DownloadedItem, external: Boolean?): Boolean {
        val controller = castController
        val target = downloadOpenTarget(anime, external, controller?.castsTappedEpisodes == true)
        if (target == DownloadOpenTarget.Cast && controller != null) {
            return run(openError) { sendToCast(controller, mapOf(titleId to listOf(item.id)), ask = false) {} }
        }
        return play(anime, titleId, item, external)
    }

    private fun play(anime: Boolean, titleId: Long, item: DownloadedItem, external: Boolean?) = run(openError) {
        if (!withIOContext { viewModel.isOnDisk(anime, titleId, item.id) }) {
            unavailable(anime)
        } else if (anime) {
            val useExternal = external ?: context.appGraph.playerPreferences.alwaysUseExternalPlayer().get()
            MainActivity.startPlayerActivity(context, titleId, item.id, useExternal)
        } else {
            context.startActivity(ReaderActivity.newIntent(context, titleId, item.id))
        }
    }

    fun update(anime: Boolean, titleId: Long, item: DownloadedItem, bookmark: Boolean) = run(actionError) {
        val updated = withIOContext {
            if (bookmark) {
                viewModel.updateBookmark(anime, titleId, item)
            } else {
                viewModel.updateFinished(anime, titleId, item)
            }
        }
        if (!updated) show(actionError)
    }

    fun play(external: Boolean, resolve: suspend () -> Map<Long, List<Long>>, onStarted: () -> Unit) =
        run(openError) {
            val selection = withIOContext { resolve() }
            val queue = selection.flatMap { (title, ids) -> ids.map { title to it } }
            if (queue.isEmpty()) return@run unavailable(anime = true)
            if (external) {
                val videos = withIOContext { viewModel.castDownloads(selection) }
                if (videos.size != queue.size) return@run unavailable(anime = true)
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
                if (available.size != queue.size) return@run unavailable(anime = true)
                context.startActivity(PlayerActivity.newDownloadQueueIntent(context, available))
            }
            onStarted()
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
                if (askSingle) {
                    sendToCast(controller, selection, ask = true, onDispatched)
                } else {
                    queueOnCast(controller, selection, onDispatched)
                }
            }
        }
    }

    /** Sends one episode with the play now or queue choice, [ask]ing even when one was saved; more are queued. */
    private suspend fun sendToCast(
        controller: AnimeCastController,
        selection: Map<Long, List<Long>>,
        ask: Boolean,
        onDispatched: () -> Unit,
    ) {
        if (selection.values.sumOf { it.size } != 1) return queueOnCast(controller, selection, onDispatched)
        val (title, episode, video) = withIOContext { viewModel.castDownloads(selection) }.singleOrNull()
            ?: return unavailable(anime = true)
        controller.sendState.send(title, listOf(episode), video, ask = ask, onDispatched = onDispatched)
    }

    private suspend fun queueOnCast(
        controller: AnimeCastController,
        selection: Map<Long, List<Long>>,
        onDispatched: () -> Unit,
    ) {
        val videos = withIOContext { viewModel.castDownloads(selection) }
        val requested = selection.values.sumOf { it.size }
        // Same as playing: a queue with gaps would skip episodes without telling.
        if (videos.isEmpty() || videos.size != requested) return unavailable(anime = true)
        controller.sendState.enqueueDownloads(videos, requested, onQueued = onDispatched)
    }

    fun finish(anime: Boolean, finished: Boolean, resolve: suspend () -> Map<Long, List<Long>>, onDone: () -> Unit) =
        run(actionError) {
            val updated = withIOContext { viewModel.setFinished(anime, resolve(), finished) }
            if (updated) onDone() else show(actionError)
        }

    fun bookmark(anime: Boolean, title: Long, ids: Set<Long>, bookmarked: Boolean, onDone: () -> Unit) =
        run(actionError) {
            withIOContext { viewModel.setBookmarks(anime, title, ids, bookmarked) }
            onDone()
        }

    fun delete(anime: Boolean, resolve: suspend () -> Map<Long, List<Long>>, onDone: () -> Unit) =
        run(actionError) {
            withContext(NonCancellable) {
                withIOContext { viewModel.deleteSelection(anime, resolve().mapValues { (_, ids) -> ids.toSet() }) }
            }
            onDone()
        }

    private fun unavailable(anime: Boolean) {
        viewModel.refresh(anime)
        show(missing)
    }

    // Shown apart from the action: showSnackbar suspends until the message goes away, which would keep every
    // button disabled meanwhile.
    private fun show(message: String) {
        scope.launch { snackbar.showSnackbar(message) }
    }

    private fun run(errorMessage: String, action: suspend () -> Unit): Boolean {
        if (busy) return false
        running = true
        scope.launch {
            try {
                action()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                logcat(LogPriority.ERROR, error)
                show(errorMessage)
            } finally {
                running = false
            }
        }
        return true
    }
}
