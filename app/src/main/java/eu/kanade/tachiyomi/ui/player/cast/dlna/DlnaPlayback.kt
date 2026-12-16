package eu.kanade.tachiyomi.ui.player.cast.dlna

import android.content.Context
import android.net.Uri
import eu.kanade.tachiyomi.animesource.model.Video
import eu.kanade.tachiyomi.animesource.online.AnimeHttpSource
import eu.kanade.tachiyomi.data.player.service.SourceServerLeases
import eu.kanade.tachiyomi.ui.player.cache.VideoCacheProxy
import eu.kanade.tachiyomi.ui.player.cast.CastVideoUrl
import fi.iki.elonen.NanoHTTPD.SOCKET_READ_TIMEOUT
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal class DlnaPlayback(private val context: Context, private val scope: CoroutineScope) {

    data class State(
        val renderer: DlnaRenderer? = null,
        val connecting: DlnaRenderer? = null,
        val busy: Boolean = false,
        val failed: Boolean = false,
        val videoUnavailable: Boolean = false,
    )

    private val _state = MutableStateFlow(State())
    val state = _state.asStateFlow()
    private var operation: Job? = null
    private var proxy: VideoCacheProxy? = null
    private var fileServer: DlnaFileServer? = null

    fun send(
        renderer: DlnaRenderer,
        getVideo: suspend () -> Video?,
        source: () -> AnimeHttpSource?,
        onPlaying: () -> Unit,
    ) {
        if (state.value.busy) return
        _state.value = state.value.copy(connecting = renderer)
        operate {
            val video = getVideo()
            val uri = video?.let { Uri.parse(it.videoUrl) }
            if (video == null || (uri?.scheme !in castableSchemes && !video.usesHttpServer())) {
                _state.value = state.value.copy(videoUnavailable = true)
                return@operate
            }
            val previous = state.value.renderer
            if (previous != null) {
                DlnaClient.stop(previous)
                _state.value = state.value.copy(renderer = null)
                releaseMedia()
            }

            try {
                val address = checkNotNull(CastVideoUrl.localIpAddress(context))
                val (url, mimeType) = if (uri?.scheme == "content" || uri?.scheme == "file") {
                    val server = withContext(Dispatchers.IO) {
                        DlnaFileServer(address, context.contentResolver, uri)
                    }
                    fileServer = server
                    server.start(SOCKET_READ_TIMEOUT, true)
                    server.url to server.mimeType
                } else {
                    val animeSource = source()
                    val playable = checkNotNull(CastVideoUrl.withSourceServer(video, animeSource, this))
                    val lanProxy = VideoCacheProxy.newLanProxy(context, address).also { proxy = it }
                    val url = checkNotNull(
                        lanProxy.proxyUrl(
                            playable.videoUrl,
                            requiredHeaders =
                            playable.headers ?: animeSource?.headers,
                        ),
                    )
                    url to DlnaClient.contentType(url)
                }
                DlnaClient.load(renderer, url, mimeType)
                DlnaClient.play(renderer)
                _state.value = state.value.copy(renderer = renderer)
                onPlaying()
            } finally {
                if (state.value.renderer == null) releaseMedia()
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
                releaseMedia()
            }
        }
    }

    private fun operate(action: suspend () -> Unit) {
        if (state.value.busy) return
        _state.value = state.value.copy(busy = true, failed = false, videoUnavailable = false)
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
        releaseMedia()
    }

    private fun releaseMedia() {
        fileServer?.stop()
        fileServer = null
        proxy?.stop()
        proxy = null
        SourceServerLeases.release(this)
    }
    private companion object {
        val castableSchemes = setOf("content", "file", "http", "https")
    }
}
