package eu.kanade.tachiyomi.ui.player.preview

import android.content.Context
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.scale
import androidx.core.net.toUri
import eu.kanade.tachiyomi.ui.player.HLS_SEGMENT_NAMES
import eu.kanade.tachiyomi.ui.player.PlayerActivity
import eu.kanade.tachiyomi.ui.player.cache.VideoCacheProxy
import eu.kanade.tachiyomi.ui.player.resolveUri
import eu.kanade.tachiyomi.ui.player.utils.displayedAspect
import `is`.xyz.mpv.MPV
import `is`.xyz.mpv.MPVNode
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.seconds

/**
 * Takes frames with a second mpv that shows nothing, so every video the player opens has previews and
 * the one playing isn't moved. Its options follow thumbfast, the same feature for mpv on computers.
 */
class MpvFrameDecoder(private val context: Context) : SeekFrameDecoder {

    private var mpv: MPV? = null
    private var opened: SeekFrameSource? = null
    private val events = Channel<Int>(Channel.UNLIMITED)

    override suspend fun frameAt(source: SeekFrameSource, seconds: Int): ImageBitmap? {
        val mpv = mpv ?: create().also { mpv = it }
        while (events.tryReceive().isSuccess) Unit

        val ready = if (source == opened) {
            mpv.command("seek", "$seconds", "absolute+keyframes")
            awaitFrame(mpv, isOpening = false)
        } else {
            open(mpv, source, seconds) && awaitFrame(mpv, isOpening = true)
        }
        opened = source.takeIf { ready }
        return if (ready) grab(mpv) else null
    }

    override fun release() {
        opened = null
        mpv?.command("stop")
    }

    override fun close() {
        opened = null
        mpv?.close()
        mpv = null
    }

    private fun create() = MPV(context.applicationContext) {
        mapOf(
            "config" to "no",
            "pause" to "yes",
            "keep-open" to "always",
            "vo" to "null",
            "aid" to "no",
            "sid" to "no",
            "sub-auto" to "no",
            "audio-file-auto" to "no",
            "ytdl" to "no",
            "load-scripts" to "no",
            "msg-level" to "all=error",
            "hr-seek" to "no",
            "hwdec" to "no",
            "vd-lavc-fast" to "yes",
            "vd-lavc-skiploopfilter" to "all",
            "vd-lavc-threads" to "2",
            // Only what the frame needs is read
            "cache" to "no",
            "demuxer-readahead-secs" to "0",
            "demuxer-max-bytes" to "$DEMUXER_BYTES",
            "demuxer-max-back-bytes" to "0",
            "network-timeout" to "10",
            "demuxer-lavf-o" to "reconnect=1,reconnect_on_network_error=1,reconnect_delay_max=5,$HLS_SEGMENT_NAMES",
            "tls-verify" to "no",
            "tls-ca-file" to "${context.filesDir.path}/${PlayerActivity.MPV_DIR}/cacert.pem",
            // grabThumbnail cuts a square out of the middle, so the frame is squeezed into one before
            "vf" to "lavfi=[scale=$FRAME_SIZE:$FRAME_SIZE:flags=area,setsar=1]",
        ).forEach { (name, value) -> it.setOptionString(name, value) }
    }.also {
        // The library makes it quit once nothing is open, whatever is set before; see release()
        it.setOptionString("idle", "yes")
        it.addObserver(FrameEvents())
    }

    private fun open(mpv: MPV, source: SeekFrameSource, seconds: Int): Boolean {
        val url = if (source.useVideoCache) {
            VideoCacheProxy.previews(context)?.proxyUrl(source.url, source.cacheKey) ?: source.url
        } else {
            source.url.toUri().resolveUri(context)
                // Unlike fd://, closed by mpv together with the video
                ?.let { if (it.startsWith("fd://")) it.replaceFirst("fd://", "fdclose://") else it }
                ?: source.url
        }
        mpv.setPropertyString("http-header-fields", source.httpHeaders)
        val options = source.mpvOptions
            .filter { (name, _) -> OPENING_OPTIONS.any(name::startsWith) }
            .plus("start" to "$seconds")
            .joinToString(",") { (name, value) -> "$name=\"$value\"" }
        mpv.command("loadfile", url, "replace", "0", options)
        return true
    }

    private suspend fun awaitFrame(mpv: MPV, isOpening: Boolean): Boolean = withTimeoutOrNull(FRAME_TIMEOUT) {
        // Opening a video first ends the one before it
        var started = !isOpening
        while (true) {
            when (events.receive()) {
                MPV.mpvEvent.MPV_EVENT_START_FILE -> started = true

                MPV.mpvEvent.MPV_EVENT_END_FILE -> if (started) return@withTimeoutOrNull false

                // One left from a seek that took too long is followed by the one waited for
                MPV.mpvEvent.MPV_EVENT_PLAYBACK_RESTART ->
                    if (started && mpv.getPropertyBoolean("seeking") != true) return@withTimeoutOrNull true
            }
        }
        @Suppress("UNREACHABLE_CODE")
        false
    } ?: false

    private fun grab(mpv: MPV): ImageBitmap? {
        val squeezed = mpv.grabThumbnail(FRAME_SIZE) ?: return null
        val aspect = displayedAspect(
            mpv.getPropertyDouble("video-dec-params/aspect"),
            mpv.getPropertyInt("video-dec-params/rotate") ?: 0,
        ) ?: return null
        val (width, height) = if (aspect >= 1) {
            FRAME_SIZE to (FRAME_SIZE / aspect).roundToInt()
        } else {
            (FRAME_SIZE * aspect).roundToInt() to FRAME_SIZE
        }
        return squeezed.scale(width.coerceAtLeast(1), height.coerceAtLeast(1)).asImageBitmap()
    }

    private inner class FrameEvents : MPV.EventObserver {
        override fun eventProperty(property: String) = Unit
        override fun eventProperty(property: String, value: Long) = Unit
        override fun eventProperty(property: String, value: Boolean) = Unit
        override fun eventProperty(property: String, value: String) = Unit
        override fun eventProperty(property: String, value: Double) = Unit
        override fun eventProperty(property: String, value: MPVNode) = Unit
        override fun event(eventId: Int, data: MPVNode) {
            events.trySend(eventId)
        }
    }

    private companion object {
        /** Longest side in pixels; the preview is about a quarter of a phone's screen. */
        const val FRAME_SIZE = 400
        const val DEMUXER_BYTES = 1024 * 1024
        val FRAME_TIMEOUT = 12.seconds

        /** The options extensions set to reach a video; the others are about how it plays. */
        val OPENING_OPTIONS =
            listOf("demuxer", "http", "tls", "stream-lavf", "user-agent", "referrer", "cookies", "network")
    }
}
