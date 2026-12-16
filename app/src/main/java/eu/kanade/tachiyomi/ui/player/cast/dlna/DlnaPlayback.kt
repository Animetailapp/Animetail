package eu.kanade.tachiyomi.ui.player.cast.dlna

import android.content.Context
import eu.kanade.tachiyomi.animesource.model.Video
import eu.kanade.tachiyomi.animesource.online.AnimeHttpSource
import eu.kanade.tachiyomi.data.player.service.SourceServerLeases
import eu.kanade.tachiyomi.ui.player.cache.VideoCacheProxy
import eu.kanade.tachiyomi.ui.player.cast.CastVideoUrl
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

internal class DlnaPlayback(private val context: Context, private val scope: CoroutineScope) {

    data class State(
        val renderer: DlnaRenderer? = null,
        val connecting: DlnaRenderer? = null,
        val busy: Boolean = false,
        val failed: Boolean = false,
    )

    private val _state = MutableStateFlow(State())
    val state = _state.asStateFlow()
    private var operation: Job? = null
    private var proxy: VideoCacheProxy? = null

    fun send(renderer: DlnaRenderer, video: Video, source: AnimeHttpSource?, onPlaying: () -> Unit) {
        if (state.value.renderer != null || state.value.busy) return
        _state.value = state.value.copy(connecting = renderer)
        operate {
            try {
                val address = checkNotNull(CastVideoUrl.localIpAddress(context))
                val playable = checkNotNull(CastVideoUrl.withSourceServer(video, source, this))
                val lanProxy = VideoCacheProxy.newLanProxy(context, address).also { proxy = it }
                val url = checkNotNull(
                    lanProxy.proxyUrl(
                        playable.videoUrl,
                        requiredHeaders =
                        playable.headers ?: source?.headers,
                    ),
                )
                DlnaClient.load(renderer, url, DlnaClient.contentType(url))
                DlnaClient.play(renderer)
                _state.value = state.value.copy(renderer = renderer)
                onPlaying()
            } finally {
                if (state.value.renderer == null) releaseProxy()
            }
        }
    }

    fun play() {
        val renderer = state.value.renderer ?: return
        operate { DlnaClient.play(renderer) }
    }

    fun pause() {
        val renderer = state.value.renderer ?: return
        operate { DlnaClient.pause(renderer) }
    }

    fun stop() {
        val renderer = state.value.renderer ?: return
        operate {
            try {
                DlnaClient.stop(renderer)
            } finally {
                _state.value = state.value.copy(renderer = null)
                releaseProxy()
            }
        }
    }

    private fun operate(action: suspend () -> Unit) {
        if (state.value.busy) return
        _state.value = state.value.copy(busy = true, failed = false)
        operation = scope.launch {
            try {
                action()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _state.value = state.value.copy(failed = true)
            } finally {
                _state.value = state.value.copy(busy = false, connecting = null)
            }
        }
    }

    fun close() {
        operation?.cancel()
        releaseProxy()
    }

    private fun releaseProxy() {
        proxy?.stop()
        proxy = null
        SourceServerLeases.release(this)
    }
}
