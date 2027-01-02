package eu.kanade.tachiyomi.ui.player.preview

import androidx.compose.ui.graphics.ImageBitmap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import logcat.LogPriority
import logcat.asLog
import logcat.logcat
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/** A video as [SeekFrameDecoder] opens it, apart from the player. */
data class SeekFrameSource(
    val url: String,
    /** Key the video cache stores the video under, null to open [url] without the cache. */
    val cacheKey: String? = null,
    val useVideoCache: Boolean = false,
    /** In the format of mpv's `http-header-fields`. */
    val httpHeaders: String = "",
    val mpvOptions: List<Pair<String, String>> = emptyList(),
) {
    val isOnline: Boolean get() = url.startsWith("http")
}

/** Decodes single frames. Only used from one coroutine at a time. */
interface SeekFrameDecoder {
    /** The last keyframe before [seconds] in [source], or null if it couldn't be decoded. */
    suspend fun frameAt(source: SeekFrameSource, seconds: Int): ImageBitmap?

    /** Lets go of the open video and its connection; the next [frameAt] opens it again. */
    fun release()

    fun close()
}

/**
 * The frame to show above the seek bar while a finger moves along it.
 *
 * Only the newest position is worth decoding, so positions passed while a frame is being decoded
 * are skipped. Decoded frames are kept, which makes going back over the same part instant.
 */
class SeekFramePreviews(
    private val decoder: SeekFrameDecoder,
    scope: CoroutineScope,
    // mpv is slow to open a video and its calls block
    dispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private data class Request(val source: SeekFrameSource, val slot: Int, val seconds: Int)

    private val _frame = MutableStateFlow<ImageBitmap?>(null)
    val frame: StateFlow<ImageBitmap?> = _frame.asStateFlow()

    private val requests = Channel<Request>(Channel.CONFLATED)

    // Guarded by `this`
    private var source: SeekFrameSource? = null
    private var wantedSlot: Int? = null
    private var failures = 0
    private val frames = object : LinkedHashMap<Int, ImageBitmap>(MAX_FRAMES, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Int, ImageBitmap>) = size > MAX_FRAMES
    }

    init {
        scope.launch(dispatcher) {
            try {
                decodeRequests()
            } finally {
                decoder.close()
            }
        }
    }

    /** The video now playing, or null when there is none to take frames from. */
    @Synchronized
    fun setSource(newSource: SeekFrameSource?) {
        if (newSource == source) return
        source = newSource
        frames.clear()
        failures = 0
        hide()
    }

    @get:Synchronized
    val isOnline: Boolean get() = source?.isOnline == true

    /** The finger is at [seconds]. */
    @Synchronized
    fun show(seconds: Float) {
        val source = source ?: return
        // A video that can't be decoded isn't retried for every position
        if (failures >= MAX_FAILURES) return
        val slot = (seconds / source.slotSeconds).toInt()
        if (slot == wantedSlot) return
        wantedSlot = slot
        val cached = frames[slot]
        if (cached != null) _frame.value = cached else requests.trySend(Request(source, slot, seconds.toInt()))
    }

    /** The finger was lifted. */
    @Synchronized
    fun hide() {
        wantedSlot = null
        _frame.value = null
    }

    private suspend fun decodeRequests() {
        while (true) {
            val first = withTimeoutOrNull(IDLE_TIMEOUT) { requests.receive() } ?: run {
                decoder.release()
                requests.receive()
            }
            // Every online frame is a download, so the finger gets a moment to move on
            if (first.source.isOnline) delay(ONLINE_SETTLE_TIME)
            val request = requests.tryReceive().getOrNull() ?: first
            if (!isWanted(request)) continue

            val frame = try {
                decoder.frameAt(request.source, request.seconds)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                logcat(LogPriority.WARN) { "Seek preview failed: ${e.asLog()}" }
                null
            }
            onDecoded(request, frame)
        }
    }

    @Synchronized
    private fun isWanted(request: Request) = request.source == source && wantedSlot != null

    @Synchronized
    private fun onDecoded(request: Request, frame: ImageBitmap?) {
        if (request.source != source) return
        if (frame == null) {
            failures++
            return
        }
        failures = 0
        frames[request.slot] = frame
        // While the finger keeps moving this is the closest there is, unless its own frame is known
        val wanted = wantedSlot ?: return
        if (wanted == request.slot || wanted !in frames) _frame.value = frame
    }

    private val SeekFrameSource.slotSeconds: Int
        get() = if (isOnline) ONLINE_SLOT_SECONDS else LOCAL_SLOT_SECONDS

    private companion object {
        const val MAX_FRAMES = 60
        const val MAX_FAILURES = 3
        const val LOCAL_SLOT_SECONDS = 2

        /** About the length of an HLS segment, so a small move doesn't download another one. */
        const val ONLINE_SLOT_SECONDS = 6
        val ONLINE_SETTLE_TIME = 120.milliseconds

        /** An open video keeps a connection to its host, which may allow only a few. */
        val IDLE_TIMEOUT: Duration = 20.seconds
    }
}
