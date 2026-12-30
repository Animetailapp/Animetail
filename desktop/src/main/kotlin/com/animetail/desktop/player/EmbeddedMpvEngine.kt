package com.animetail.desktop.player

import animetail.feature.mpvfiles.MpvConfig
import com.animetail.desktop.core.DebandMode
import com.animetail.desktop.core.DecoderMode
import com.animetail.desktop.core.PlayerAspectMode
import com.animetail.desktop.data.CustomButtonItem
import com.animetail.desktop.i18n.LocaleManager
import com.sun.jna.Pointer
import eu.kanade.tachiyomi.animesource.model.Video
import org.json.JSONArray
import java.io.File
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.locks.ReentrantReadWriteLock
import kotlin.concurrent.read
import kotlin.concurrent.write
import kotlin.math.roundToInt

data class MpvTrack(
    val id: Int,
    val type: String,
    val title: String,
    val lang: String,
    val selected: Boolean,
) {
    val displayLabel: String
        get() = buildString {
            append("#$id")
            if (title.isNotBlank()) append(" · $title")
            if (lang.isNotBlank()) append(" ($lang)")
        }
}

data class MpvChapter(
    val title: String,
    val startSeconds: Double,
    val endSeconds: Double = 0.0,
    val type: String = "other",
)

data class VideoFilterSettings(
    val brightness: Int = 0,
    val contrast: Int = 0,
    val saturation: Int = 0,
    val gamma: Int = 0,
    val hue: Int = 0,
)

data class SubtitleStyleSettings(
    val fontSize: Int = 55,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val colorHex: String = "#FFFFFFFF",
    val borderColorHex: String = "#FF000000",
    val borderSize: Int = 3,
    val shadowOffset: Int = 0,
    val backgroundAlpha: Int = 0,
    val pos: Int = 100,
    val overrideAss: Boolean = false,
)

data class EmbeddedPlaybackState(
    val ready: Boolean = false,
    val loadingFile: Boolean = false,
    val fileLoaded: Boolean = false,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionSeconds: Double = 0.0,
    val durationSeconds: Double = 0.0,
    val abLoopA: Double? = null,
    val abLoopB: Double? = null,
    val volume: Int = 100,
    val muted: Boolean = false,
    val speed: Double = 1.0,
    val audioTracks: List<MpvTrack> = emptyList(),
    val subtitleTracks: List<MpvTrack> = emptyList(),
    val secondarySubId: Int = 0,
    val audioDelayMs: Int = 0,
    val subDelayMs: Int = 0,
    val chapters: List<MpvChapter> = emptyList(),
    val aspectMode: PlayerAspectMode = PlayerAspectMode.FIT,
    val hwDec: DecoderMode = DecoderMode.AUTO_SAFE,
    val debandMode: DebandMode = DebandMode.NONE,
    val filters: VideoFilterSettings = VideoFilterSettings(),
    val eofReached: Boolean = false,
    val playbackErrorSeq: Int = 0,
    val errorMessage: String? = null,
)

class EmbeddedMpvEngine {

    private val rwLock = ReentrantReadWriteLock()
    private val destroyed = AtomicBoolean(false)
    private val playbackErrorSeq = AtomicInteger(0)

    @Volatile
    private var lib: LibMpv? = null

    @Volatile
    private var handle: Pointer? = null

    @Volatile
    private var eventThread: Thread? = null

    @Volatile
    private var loadingFile: Boolean = false

    @Volatile
    private var fileLoaded: Boolean = false

    @Volatile
    private var eventEofReached: Boolean = false

    @Volatile
    private var lastPlaybackError: String? = null

    @Volatile
    private var replacingFile: Boolean = false

    @Volatile
    private var lastRequestedUrl: String = ""

    @Volatile
    private var currentAspectMode: PlayerAspectMode = PlayerAspectMode.FIT

    @Volatile
    private var currentHwDec: DecoderMode = DecoderMode.AUTO_SAFE

    @Volatile
    private var currentDebandMode: DebandMode = DebandMode.NONE

    @Volatile
    private var currentFilters: VideoFilterSettings = VideoFilterSettings()

    @Volatile
    private var currentVolumeMax: Int = 200

    @Volatile
    var loadedVersion: String = ""
        private set

    @Volatile
    var loadedSource: String = ""
        private set

    val isInitialized: Boolean get() = handle != null && !destroyed.get()

    fun initialize(
        wid: Long?,
        headless: Boolean = false,
        extraArgs: String = "",
        configDir: File? = null,
        gpuNext: Boolean = false,
        hwDec: DecoderMode = DecoderMode.AUTO_SAFE,
        deband: DebandMode = DebandMode.NONE,
        mpvConfEnabled: Boolean = true,
        mpvConfContent: String = "",
        mpvInputConfContent: String = "",
        bufferMb: Int = 64,
        fastStart: Boolean = true,
        retryFailedParts: Boolean = true,
        tryHw: Boolean = true,
        useYuv420p: Boolean = false,
        subBlackBars: Boolean = false,
        smoothSeek: Boolean = true,
        userFilesDir: String = "",
        customButtons: List<CustomButtonItem> = emptyList(),
    ): Result<Unit> = runCatching {
        rwLock.write {
            if (handle != null && !destroyed.get()) return@runCatching
            val loaded = LibMpvLoader.load().getOrThrow()
            val mpv = loaded.lib
            loadedVersion = loaded.version
            loadedSource = loaded.source

            val ctx = mpv.mpv_create() ?: error("mpv_create() returned null")
            destroyed.set(false)
            loadingFile = false
            fileLoaded = false
            eventEofReached = false
            lastPlaybackError = null
            lib = mpv
            handle = ctx

            currentHwDec = hwDec
            currentDebandMode = deband

            val hasMpvConfig = mpvConfEnabled && mpvConfContent.isNotBlank()
            val hasInputConfig = mpvInputConfContent.isNotBlank()
            if (configDir != null && (hasMpvConfig || hasInputConfig)) {
                runCatching {
                    configDir.mkdirs()
                    if (mpvConfEnabled && mpvConfContent.isNotBlank()) {
                        File(configDir, MpvConfigManager.MPV_CONF_FILE).writeText(mpvConfContent, Charsets.UTF_8)
                    }
                    if (mpvInputConfContent.isNotBlank()) {
                        val inputConfFile = File(configDir, MpvConfigManager.INPUT_CONF_FILE)
                        inputConfFile.writeText(mpvInputConfContent, Charsets.UTF_8)
                        mpv.mpv_set_option_string(ctx, "input-conf", inputConfFile.absolutePath)
                    }
                    mpv.mpv_set_option_string(ctx, "config", if (mpvConfEnabled) "yes" else "no")
                    mpv.mpv_set_option_string(ctx, "config-dir", configDir.absolutePath)
                }
            }

            if (wid != null && wid != 0L) {
                mpv.mpv_set_option_string(ctx, "wid", wid.toString())
            }
            if (headless) {
                mpv.mpv_set_option_string(ctx, "vo", "null")
                mpv.mpv_set_option_string(ctx, "ao", "null")
            } else {
                mpv.mpv_set_option_string(ctx, "vo", if (gpuNext) "gpu-next" else "gpu")
                val effectiveHwDec = if (!tryHw || hwDec == DecoderMode.SW) "no" else hwDec.toMpvValue()
                mpv.mpv_set_option_string(ctx, "hwdec", effectiveHwDec)
                mpv.mpv_set_option_string(ctx, "deband", if (deband == DebandMode.GPU) "yes" else "no")
                if (useYuv420p) {
                    mpv.mpv_set_option_string(ctx, "vf", "format=yuv420p")
                }
            }
            // Robust playback & streaming options to prevent stalls on remote hosts
            mpv.mpv_set_option_string(ctx, "osc", "no")
            mpv.mpv_set_option_string(ctx, "osd-level", "1")
            mpv.mpv_set_option_string(ctx, "input-default-bindings", "no")
            mpv.mpv_set_option_string(ctx, "input-vo-keyboard", "no")
            mpv.mpv_set_option_string(ctx, "keep-open", "yes")
            mpv.mpv_set_option_string(ctx, "ytdl", "no")
            mpv.mpv_set_option_string(ctx, "force-window", "no")
            mpv.mpv_set_option_string(ctx, "hr-seek", if (smoothSeek) "yes" else "no")
            mpv.mpv_set_option_string(ctx, "cache", "yes")
            val clampedBuf = bufferMb.coerceIn(16, 512)
            val backBuf = (clampedBuf / 2).coerceAtLeast(8)
            mpv.mpv_set_option_string(ctx, "demuxer-max-bytes", "${clampedBuf}MiB")
            mpv.mpv_set_option_string(ctx, "demuxer-max-back-bytes", "${backBuf}MiB")
            if (fastStart) {
                mpv.mpv_set_option_string(ctx, "demuxer-lavf-probesize", "524288")
                mpv.mpv_set_option_string(ctx, "demuxer-lavf-analyzeduration", "1.5")
            }
            mpv.mpv_set_option_string(ctx, "sub-use-margins", if (subBlackBars) "yes" else "no")
            mpv.mpv_set_option_string(ctx, "sub-ass-force-margins", if (subBlackBars) "yes" else "no")
            mpv.mpv_set_option_string(ctx, "network-timeout", "20")
            mpv.mpv_set_option_string(ctx, "tls-verify", "no")
            if (retryFailedParts) {
                mpv.mpv_set_option_string(
                    ctx,
                    "stream-lavf-o",
                    "reconnect=1,reconnect_streamed=1,reconnect_delay_max=5",
                )
            }

            // Load user scripts, shaders, and fonts from `playerMpvUserFilesDir`
            val userFiles = MpvConfigManager.discoverUserFiles(userFilesDir)
            val scriptFiles = userFiles.scripts.toMutableList()
            if (configDir != null && customButtons.isNotEmpty()) {
                val mpvRoot = if (configDir.name.equals(MpvConfig.MPV_DIR, ignoreCase = true)) {
                    configDir.parentFile ?: configDir
                } else {
                    configDir
                }
                runCatching {
                    MpvConfig(mpvRoot).setupCustomButtons(customButtons)
                }.getOrNull()?.let { scriptFiles.add(it) }
            }
            if (scriptFiles.isNotEmpty()) {
                mpv.mpv_set_option_string(
                    ctx,
                    "scripts",
                    scriptFiles.joinToString(File.pathSeparator) { it.absolutePath },
                )
            }
            if (userFiles.shaders.isNotEmpty()) {
                mpv.mpv_set_option_string(
                    ctx,
                    "glsl-shaders",
                    userFiles.shaders.joinToString(File.pathSeparator) { it.absolutePath },
                )
            }
            userFiles.fontsDir?.let { fonts ->
                mpv.mpv_set_option_string(ctx, "sub-fonts-dir", fonts.absolutePath)
            }

            // Apply parsed mpv.conf options explicitly so presets work reliably even without auto-config
            if (mpvConfEnabled && mpvConfContent.isNotBlank()) {
                MpvConfigManager.parseMpvConfOptions(mpvConfContent, forEmbedded = true).forEach { (k, v) ->
                    runCatching { mpv.mpv_set_option_string(ctx, k, v) }
                }
            }

            if (extraArgs.isNotBlank()) {
                extraArgs.split(Regex("\\s+")).filter { it.startsWith("--") }.forEach { token ->
                    val cleaned = token.removePrefix("--")
                    val eq = cleaned.indexOf('=')
                    if (eq > 0) {
                        mpv.mpv_set_option_string(ctx, cleaned.substring(0, eq), cleaned.substring(eq + 1))
                    } else if (cleaned.isNotBlank()) {
                        mpv.mpv_set_option_string(ctx, cleaned, "yes")
                    }
                }
            }

            val rc = mpv.mpv_initialize(ctx)
            if (rc < 0) {
                val msg = mpv.mpv_error_string(rc)
                mpv.mpv_terminate_destroy(ctx)
                handle = null
                lib = null
                error("mpv_initialize failed: $msg ($rc)")
            }

            if (!headless && deband == DebandMode.CPU) {
                mpv.mpv_command_async(ctx, 0L, arrayOf("vf", "add", "@deband:gradfun=radius=12", null))
            }

            startEventLoop(mpv, ctx)
        }
    }

    private fun startEventLoop(mpv: LibMpv, ctx: Pointer) {
        val thread = Thread {
            while (!destroyed.get()) {
                val event = runCatching { mpv.mpv_wait_event(ctx, 0.25) }.getOrNull() ?: break
                when (event.event_id) {
                    MpvEventIds.NONE -> continue

                    MpvEventIds.SHUTDOWN -> break

                    MpvEventIds.START_FILE -> {
                        replacingFile = false
                        lastPlaybackError = null
                        eventEofReached = false
                        loadingFile = true
                        fileLoaded = false
                    }

                    MpvEventIds.FILE_LOADED -> {
                        loadingFile = false
                        fileLoaded = true
                    }

                    MpvEventIds.END_FILE -> {
                        loadingFile = false
                        val dataPtr = event.data
                        if (dataPtr != null) {
                            val endFile = runCatching { MpvEventEndFile(dataPtr) }.getOrNull()
                            if (endFile != null) {
                                when (endFile.reason) {
                                    MpvEventIds.END_FILE_REASON_EOF -> if (!replacingFile) {
                                        eventEofReached = true
                                    }

                                    MpvEventIds.END_FILE_REASON_ERROR -> {
                                        val errText = runCatching { mpv.mpv_error_string(endFile.error) }
                                            .getOrDefault("Error (${endFile.error})")
                                        if (replacingFile) {
                                            System.err.println(
                                                "[libmpv] Ignored stale END_FILE error during replace: $errText",
                                            )
                                        } else {
                                            System.err.println(
                                                "[libmpv] END_FILE error for $lastRequestedUrl: $errText (${endFile.error})",
                                            )
                                            lastPlaybackError = errText
                                            playbackErrorSeq.incrementAndGet()
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }.apply {
            name = "animetail-mpv-events"
            isDaemon = true
        }
        eventThread = thread
        thread.start()
    }

    fun loadVideo(
        video: Video,
        startSeconds: Long = 0,
        extraSubtitleUrl: String? = null,
    ) {
        withHandle { mpv, ctx ->
            replacingFile = true
            lastRequestedUrl = video.videoUrl
            loadingFile = true
            fileLoaded = false
            eventEofReached = false
            lastPlaybackError = null

            val extraHeaders = mutableListOf<String>()
            var userAgent: String? = null
            var referrer: String? = null
            video.headers?.let { headers ->
                for (i in 0 until headers.size) {
                    val name = headers.name(i).trim()
                    val value = headers.value(i).replace('\r', ' ').replace('\n', ' ').trim()
                    if (name.isEmpty() || value.isEmpty()) continue
                    when (name.lowercase(Locale.ROOT)) {
                        "user-agent" -> userAgent = value

                        "referer", "referrer" -> referrer = value

                        "accept", "accept-encoding", "connection", "host" -> continue

                        else -> {
                            // Escape commas so mpv's list parser doesn't split header values
                            val safeValue = value.replace(",", "\\,")
                            extraHeaders.add("$name: $safeValue")
                        }
                    }
                }
            }
            userAgent?.let { mpv.mpv_set_property_string(ctx, "user-agent", it) }
            referrer?.let { mpv.mpv_set_property_string(ctx, "referrer", it) }
            mpv.mpv_set_property_string(ctx, "http-header-fields", extraHeaders.joinToString(","))

            mpv.mpv_set_property_string(ctx, "start", if (startSeconds > 5) startSeconds.toString() else "0")

            video.mpvArgs.forEach { (k, v) ->
                val name = k.removePrefix("--")
                if (name.isNotBlank()) {
                    mpv.mpv_set_property_string(ctx, name, v.ifEmpty { "yes" })
                }
            }

            mpv.mpv_set_property_string(ctx, "pause", "no")
            mpv.mpv_command_async(ctx, 0L, arrayOf("loadfile", video.videoUrl, "replace", null))

            video.subtitleTracks.forEach { sub ->
                if (sub.url.isNotBlank()) {
                    mpv.mpv_command_async(ctx, 0L, arrayOf("sub-add", sub.url, "auto", sub.lang, sub.lang, null))
                }
            }
            if (!extraSubtitleUrl.isNullOrBlank()) {
                mpv.mpv_command_async(ctx, 0L, arrayOf("sub-add", extraSubtitleUrl, "select", null))
            }
            video.audioTracks.forEach { audio ->
                if (audio.url.isNotBlank()) {
                    mpv.mpv_command_async(
                        ctx,
                        0L,
                        arrayOf("audio-add", audio.url, "auto", audio.lang, audio.lang, null),
                    )
                }
            }
        }
    }

    fun togglePause() {
        withHandle { mpv, ctx ->
            mpv.mpv_command_async(ctx, 0L, arrayOf("cycle", "pause", null))
        }
    }

    fun setPaused(paused: Boolean) {
        setStringProperty("pause", if (paused) "yes" else "no")
    }

    fun seekAbsolute(seconds: Double) {
        withHandle { mpv, ctx ->
            val clamped = seconds.coerceAtLeast(0.0)
            mpv.mpv_command_async(
                ctx,
                0L,
                arrayOf("seek", String.format(Locale.US, "%.2f", clamped), "absolute", null),
            )
        }
    }

    fun seekRelative(deltaSeconds: Double) {
        withHandle { mpv, ctx ->
            mpv.mpv_command_async(
                ctx,
                0L,
                arrayOf("seek", String.format(Locale.US, "%.2f", deltaSeconds), "relative", null),
            )
        }
    }

    fun setVolume(volume: Int) {
        setStringProperty("volume", volume.coerceIn(0, currentVolumeMax).toString())
    }

    fun setVolumeMax(max: Int) {
        val clamped = max.coerceIn(100, 300)
        currentVolumeMax = clamped
        setStringProperty("volume-max", clamped.toString())
    }

    fun setVideoZoom(zoom: Double) {
        setStringProperty("video-zoom", String.format(Locale.US, "%.2f", zoom.coerceIn(-1.0, 2.0)))
    }

    fun setPanScan(panScan: Double) {
        setStringProperty("panscan", String.format(Locale.US, "%.2f", panScan.coerceIn(0.0, 1.0)))
    }

    fun setAbLoopA(seconds: Double?) {
        val v = if (seconds == null || seconds < 0.0) "no" else String.format(Locale.US, "%.2f", seconds)
        setStringProperty("ab-loop-a", v)
    }

    fun setAbLoopB(seconds: Double?) {
        val v = if (seconds == null || seconds < 0.0) "no" else String.format(Locale.US, "%.2f", seconds)
        setStringProperty("ab-loop-b", v)
    }

    fun clearAbLoop() {
        withHandle { mpv, ctx ->
            mpv.mpv_set_property_string(ctx, "ab-loop-a", "no")
            mpv.mpv_set_property_string(ctx, "ab-loop-b", "no")
        }
    }

    fun setDeinterlace(enabled: Boolean) {
        setStringProperty("deinterlace", if (enabled) "yes" else "no")
    }

    fun setInterpolation(enabled: Boolean) {
        withHandle { mpv, ctx ->
            mpv.mpv_set_property_string(ctx, "interpolation", if (enabled) "yes" else "no")
            mpv.mpv_set_property_string(ctx, "video-sync", if (enabled) "display-resample" else "audio")
        }
    }

    fun setSubtitleFont(font: String) {
        val cleaned = font.trim()
        setStringProperty("sub-font", cleaned.ifEmpty { "sans-serif" })
    }

    fun setSubtitleMarginY(margin: Int) {
        setStringProperty("sub-margin-y", margin.coerceIn(0, 200).toString())
    }

    fun setSubBlackBars(enabled: Boolean) {
        withHandle { mpv, ctx ->
            val v = if (enabled) "yes" else "no"
            mpv.mpv_set_property_string(ctx, "sub-use-margins", v)
            mpv.mpv_set_property_string(ctx, "sub-ass-force-margins", v)
        }
    }

    fun setBrightness(brightness: Int) {
        val clamped = brightness.coerceIn(-100, 100)
        currentFilters = currentFilters.copy(brightness = clamped)
        setStringProperty("brightness", clamped.toString())
    }

    fun setCustomAspectOverride(ratio: String) {
        val normalized = ratio.trim().ifEmpty { "no" }
        setStringProperty("video-aspect-override", normalized)
    }

    fun toggleMute() {
        withHandle { mpv, ctx ->
            mpv.mpv_command_async(ctx, 0L, arrayOf("cycle", "mute", null))
        }
    }

    fun setSpeed(speed: Double) {
        setStringProperty("speed", String.format(Locale.US, "%.2f", speed.coerceIn(0.25, 4.0)))
    }

    fun selectAudioTrack(id: Int) {
        setStringProperty("aid", if (id <= 0) "no" else id.toString())
    }

    fun selectSubtitleTrack(id: Int) {
        setStringProperty("sid", if (id <= 0) "no" else id.toString())
    }

    fun selectSecondarySubtitleTrack(id: Int) {
        setStringProperty("secondary-sid", if (id <= 0) "no" else id.toString())
    }

    fun addSubtitleFile(pathOrUrl: String) {
        withHandle { mpv, ctx ->
            mpv.mpv_command_async(ctx, 0L, arrayOf("sub-add", pathOrUrl, "select", null))
        }
    }

    fun addAudioFile(pathOrUrl: String) {
        withHandle { mpv, ctx ->
            mpv.mpv_command_async(ctx, 0L, arrayOf("audio-add", pathOrUrl, "select", null))
        }
    }

    fun setAudioDelayMs(ms: Int) {
        val seconds = ms / 1000.0
        setStringProperty("audio-delay", String.format(Locale.US, "%.3f", seconds))
    }

    fun setSubDelayMs(ms: Int) {
        val seconds = ms / 1000.0
        setStringProperty("sub-delay", String.format(Locale.US, "%.3f", seconds))
    }

    fun setAudioPitchCorrection(enabled: Boolean) {
        setStringProperty("audio-pitch-correction", if (enabled) "yes" else "no")
    }

    fun setAudioChannels(channels: String) {
        if (channels.isNotBlank()) {
            setStringProperty("audio-channels", channels)
        }
    }

    fun applyAspectMode(mode: PlayerAspectMode) {
        withHandle { mpv, ctx ->
            currentAspectMode = mode
            when (mode) {
                PlayerAspectMode.FIT -> {
                    mpv.mpv_set_property_string(ctx, "keepaspect", "yes")
                    mpv.mpv_set_property_string(ctx, "panscan", "0")
                    mpv.mpv_set_property_string(ctx, "video-aspect-override", "no")
                }

                PlayerAspectMode.STRETCH -> {
                    mpv.mpv_set_property_string(ctx, "keepaspect", "no")
                    mpv.mpv_set_property_string(ctx, "panscan", "0")
                    mpv.mpv_set_property_string(ctx, "video-aspect-override", "no")
                }

                PlayerAspectMode.CROP -> {
                    mpv.mpv_set_property_string(ctx, "keepaspect", "yes")
                    mpv.mpv_set_property_string(ctx, "panscan", "1")
                    mpv.mpv_set_property_string(ctx, "video-aspect-override", "no")
                }
            }
        }
    }

    fun applyDecoderMode(mode: DecoderMode) {
        withHandle { mpv, ctx ->
            currentHwDec = mode
            mpv.mpv_set_property_string(ctx, "hwdec", mode.toMpvValue())
        }
    }

    fun applyDebandMode(mode: DebandMode) {
        withHandle { mpv, ctx ->
            currentDebandMode = mode
            when (mode) {
                DebandMode.NONE -> {
                    mpv.mpv_set_property_string(ctx, "deband", "no")
                    mpv.mpv_command_async(ctx, 0L, arrayOf("vf", "remove", "@deband", null))
                }

                DebandMode.CPU -> {
                    mpv.mpv_set_property_string(ctx, "deband", "no")
                    mpv.mpv_command_async(ctx, 0L, arrayOf("vf", "remove", "@deband", null))
                    mpv.mpv_command_async(ctx, 0L, arrayOf("vf", "add", "@deband:gradfun=radius=12", null))
                }

                DebandMode.GPU -> {
                    mpv.mpv_command_async(ctx, 0L, arrayOf("vf", "remove", "@deband", null))
                    mpv.mpv_set_property_string(ctx, "deband", "yes")
                }
            }
        }
    }

    fun applyVideoFilters(filters: VideoFilterSettings) {
        withHandle { mpv, ctx ->
            val clamped = VideoFilterSettings(
                brightness = filters.brightness.coerceIn(-100, 100),
                contrast = filters.contrast.coerceIn(-100, 100),
                saturation = filters.saturation.coerceIn(-100, 100),
                gamma = filters.gamma.coerceIn(-100, 100),
                hue = filters.hue.coerceIn(-100, 100),
            )
            currentFilters = clamped
            mpv.mpv_set_property_string(ctx, "brightness", clamped.brightness.toString())
            mpv.mpv_set_property_string(ctx, "contrast", clamped.contrast.toString())
            mpv.mpv_set_property_string(ctx, "saturation", clamped.saturation.toString())
            mpv.mpv_set_property_string(ctx, "gamma", clamped.gamma.toString())
            mpv.mpv_set_property_string(ctx, "hue", clamped.hue.toString())
        }
    }

    fun applySubtitleStyle(style: SubtitleStyleSettings) {
        withHandle { mpv, ctx ->
            mpv.mpv_set_property_string(ctx, "sub-font-size", style.fontSize.coerceIn(10, 150).toString())
            mpv.mpv_set_property_string(ctx, "sub-bold", if (style.bold) "yes" else "no")
            mpv.mpv_set_property_string(ctx, "sub-italic", if (style.italic) "yes" else "no")
            if (style.colorHex.isNotBlank()) {
                mpv.mpv_set_property_string(ctx, "sub-color", style.colorHex)
            }
            if (style.borderColorHex.isNotBlank()) {
                mpv.mpv_set_property_string(ctx, "sub-border-color", style.borderColorHex)
            }
            mpv.mpv_set_property_string(ctx, "sub-border-size", style.borderSize.coerceIn(0, 12).toString())
            mpv.mpv_set_property_string(ctx, "sub-shadow-offset", style.shadowOffset.coerceIn(0, 10).toString())
            val alpha = style.backgroundAlpha.coerceIn(0, 255)
            val bgHex = String.format(Locale.US, "#%02X000000", alpha)
            mpv.mpv_set_property_string(ctx, "sub-back-color", bgHex)
            mpv.mpv_set_property_string(
                ctx,
                "sub-border-style",
                if (alpha > 0) "opaque-box" else "outline-and-shadow",
            )
            mpv.mpv_set_property_string(ctx, "sub-pos", style.pos.coerceIn(0, 150).toString())
            mpv.mpv_set_property_string(ctx, "sub-ass-override", if (style.overrideAss) "force" else "no")
            mpv.mpv_set_property_string(ctx, "sub-ass-justify", if (style.overrideAss) "yes" else "no")
        }
    }

    fun takeScreenshot(outputFile: File, includeSubs: Boolean = true): Boolean = rwLock.read {
        val mpv = lib ?: return@read false
        val ctx = handle ?: return@read false
        if (destroyed.get()) return@read false
        runCatching {
            outputFile.parentFile?.mkdirs()
            val mode = if (includeSubs) "subtitles" else "video"
            val rc = mpv.mpv_command(ctx, arrayOf("screenshot-to-file", outputFile.absolutePath, mode, null))
            rc >= 0 && outputFile.exists()
        }.getOrDefault(false)
    }

    fun toggleStatsOverlay() {
        withHandle { mpv, ctx ->
            mpv.mpv_command_async(ctx, 0L, arrayOf("script-binding", "stats/display-stats-toggle", null))
        }
    }

    fun frameStep() {
        withHandle { mpv, ctx ->
            mpv.mpv_command_async(ctx, 0L, arrayOf("frame-step", null))
        }
    }

    fun frameBackStep() {
        withHandle { mpv, ctx ->
            mpv.mpv_command_async(ctx, 0L, arrayOf("frame-back-step", null))
        }
    }

    fun showOsdText(text: String, durationMs: Int = 1500) {
        if (text.isBlank()) return
        withHandle { mpv, ctx ->
            mpv.mpv_command_async(
                ctx,
                0L,
                arrayOf("show-text", text, durationMs.coerceIn(300, 10000).toString(), null),
            )
        }
    }

    fun setStringProperty(name: String, value: String) {
        withHandle { mpv, ctx ->
            mpv.mpv_set_property_string(ctx, name, value)
        }
    }

    fun getStringProperty(name: String): String? = rwLock.read {
        val mpv = lib ?: return@read null
        val ctx = handle ?: return@read null
        if (destroyed.get()) return@read null
        val ptr = mpv.mpv_get_property_string(ctx, name) ?: return@read null
        try {
            ptr.getString(0, "UTF-8")
        } finally {
            mpv.mpv_free(ptr)
        }
    }

    fun pollState(): EmbeddedPlaybackState = rwLock.read {
        val mpv = lib ?: return@read EmbeddedPlaybackState()
        val ctx = handle ?: return@read EmbeddedPlaybackState()
        if (destroyed.get()) return@read EmbeddedPlaybackState()

        fun prop(name: String): String? {
            val ptr = mpv.mpv_get_property_string(ctx, name) ?: return null
            return try {
                ptr.getString(0, "UTF-8")
            } finally {
                mpv.mpv_free(ptr)
            }
        }

        val pause = prop("pause") == "yes"
        val idle = prop("core-idle") == "yes"
        val buffering = prop("paused-for-cache") == "yes"
        val pos = prop("time-pos")?.toDoubleOrNull() ?: 0.0
        val dur = prop("duration")?.toDoubleOrNull() ?: 0.0
        val loopA = prop("ab-loop-a")?.takeUnless { it == "no" }?.toDoubleOrNull()
        val loopB = prop("ab-loop-b")?.takeUnless { it == "no" }?.toDoubleOrNull()
        val vol = prop("volume")?.toDoubleOrNull()?.toInt() ?: 100
        val mute = prop("mute") == "yes"
        val speed = prop("speed")?.toDoubleOrNull() ?: 1.0
        val eof = eventEofReached || prop("eof-reached") == "yes"
        val secSid = prop("secondary-sid")?.toIntOrNull() ?: 0
        val audioDelayMs = ((prop("audio-delay")?.toDoubleOrNull() ?: 0.0) * 1000.0).roundToInt()
        val subDelayMs = ((prop("sub-delay")?.toDoubleOrNull() ?: 0.0) * 1000.0).roundToInt()
        val tracksRaw = prop("track-list")
        val chaptersRaw = prop("chapter-list")

        val audio = mutableListOf<MpvTrack>()
        val subs = mutableListOf<MpvTrack>()
        if (!tracksRaw.isNullOrBlank()) {
            runCatching {
                val arr = JSONArray(tracksRaw)
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val track = MpvTrack(
                        id = obj.optInt("id", 0),
                        type = obj.optString("type", ""),
                        title = obj.optString("title", ""),
                        lang = obj.optString("lang", ""),
                        selected = obj.optBoolean("selected", false),
                    )
                    when (track.type) {
                        "audio" -> audio.add(track)
                        "sub" -> subs.add(track)
                    }
                }
            }
        }

        val chapters = parseChapters(chaptersRaw, dur)

        EmbeddedPlaybackState(
            ready = true,
            loadingFile = loadingFile,
            fileLoaded = fileLoaded,
            isPlaying = !pause && !idle && !eof,
            isBuffering = buffering,
            positionSeconds = pos.coerceAtLeast(0.0),
            durationSeconds = dur.coerceAtLeast(0.0),
            abLoopA = loopA,
            abLoopB = loopB,
            volume = vol,
            muted = mute,
            speed = speed,
            audioTracks = audio,
            subtitleTracks = subs,
            secondarySubId = secSid,
            audioDelayMs = audioDelayMs,
            subDelayMs = subDelayMs,
            chapters = chapters,
            aspectMode = currentAspectMode,
            hwDec = currentHwDec,
            debandMode = currentDebandMode,
            filters = currentFilters,
            eofReached = eof,
            playbackErrorSeq = playbackErrorSeq.get(),
            errorMessage = lastPlaybackError,
        )
    }

    private fun parseChapters(raw: String?, durationSeconds: Double): List<MpvChapter> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            val entries = mutableListOf<Pair<String, Double>>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val start = obj.optDouble("time", -1.0)
                if (start < 0.0 || start.isNaN()) continue
                val fallbackTitle = "${LocaleManager.trOrDefault("player_sheets_chapters_title", "Chapter")} ${i + 1}"
                val title = obj.optString("title", "").ifBlank { fallbackTitle }
                entries.add(title to start)
            }
            entries.mapIndexed { idx, (title, start) ->
                val end = when {
                    idx < entries.lastIndex -> entries[idx + 1].second
                    durationSeconds > start -> durationSeconds
                    else -> start
                }
                MpvChapter(
                    title = title,
                    startSeconds = start,
                    endSeconds = end,
                    type = classifyChapterType(title),
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun classifyChapterType(title: String): String {
        val lower = title.lowercase(Locale.ROOT)
        return when {
            lower.contains("opening") || lower.contains("intro") || Regex("""\bop\b""").containsMatchIn(lower) -> {
                "opening"
            }

            lower.contains("ending") || lower.contains("outro") || lower.contains("credits") ||
                Regex("""\bed\b""").containsMatchIn(lower) -> {
                "ending"
            }

            lower.contains("recap") || lower.contains("previously") -> "recap"

            else -> "other"
        }
    }

    private fun DecoderMode.toMpvValue(): String = when (this) {
        DecoderMode.AUTO_SAFE -> "auto-safe"
        DecoderMode.AUTO_COPY -> "auto-copy"
        DecoderMode.SW -> "no"
    }

    private inline fun withHandle(block: (LibMpv, Pointer) -> Unit) {
        rwLock.read {
            val mpv = lib ?: return
            val ctx = handle ?: return
            if (destroyed.get()) return
            block(mpv, ctx)
        }
    }

    fun executeCommandString(command: String): Boolean {
        val trimmed = command.trim()
        if (trimmed.isEmpty()) return false
        var ok = false
        withHandle { mpv, ctx ->
            val rc = mpv.mpv_command_string(ctx, trimmed)
            ok = rc >= 0
        }
        return ok
    }

    fun destroy() {
        if (!destroyed.compareAndSet(false, true)) return
        val mpv = lib
        val ctx = handle
        val thread = eventThread
        if (mpv != null && ctx != null) {
            runCatching { mpv.mpv_wakeup(ctx) }
        }
        runCatching { thread?.join(1000L) }
        rwLock.write {
            eventThread = null
            handle = null
            lib = null
            if (mpv != null && ctx != null) {
                runCatching { mpv.mpv_terminate_destroy(ctx) }
            }
        }
    }
}
