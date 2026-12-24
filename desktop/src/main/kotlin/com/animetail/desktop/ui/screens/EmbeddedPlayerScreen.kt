package com.animetail.desktop.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.awt.SwingPanel
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.animetail.desktop.core.DebandMode
import com.animetail.desktop.core.DecoderMode
import com.animetail.desktop.core.PlayerAspectMode
import com.animetail.desktop.core.PlayerTapAction
import com.animetail.desktop.core.SkipMode
import com.animetail.desktop.data.CustomButtonItem
import com.animetail.desktop.data.EpisodeItem
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.i18n.DesktopStrings
import com.animetail.desktop.i18n.LocalStrings
import com.animetail.desktop.i18n.LocaleManager
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.player.CastPickerAndQueueDialog
import com.animetail.desktop.player.CastQueueItem
import com.animetail.desktop.player.CastSessionManager
import com.animetail.desktop.player.ChapterSkipPlanner
import com.animetail.desktop.player.ClipboardImageHelper
import com.animetail.desktop.player.EmbeddedMpvEngine
import com.animetail.desktop.player.EmbeddedPlaybackState
import com.animetail.desktop.player.LanStreamRelay
import com.animetail.desktop.player.LastVideoMemory
import com.animetail.desktop.player.MpvChapter
import com.animetail.desktop.player.MpvConfigEditorDialog
import com.animetail.desktop.player.MpvConfigManager
import com.animetail.desktop.player.OpEdIntervalDetector
import com.animetail.desktop.player.PlaybackEarlyEndDetector
import com.animetail.desktop.player.RememberedTrack
import com.animetail.desktop.player.SubtitleStyleSettings
import com.animetail.desktop.player.SubtitleTrackFilter
import com.animetail.desktop.player.TorrentServerConfig
import com.animetail.desktop.player.TorrentStreamService
import com.animetail.desktop.player.VideoCacheManager
import com.animetail.desktop.player.VideoFilterSettings
import com.animetail.desktop.ui.DesktopAppState
import com.animetail.desktop.ui.components.DesktopVerticalScrollbar
import com.animetail.desktop.ui.components.formatDuration
import com.animetail.desktop.ui.components.pickFileAsync
import com.animetail.desktop.ui.components.pickFileSuspend
import com.sun.jna.Native
import eu.kanade.tachiyomi.animesource.model.ChapterType
import eu.kanade.tachiyomi.animesource.model.TimeStamp
import eu.kanade.tachiyomi.animesource.model.Video
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.awt.Canvas
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.awt.event.ComponentAdapter
import java.awt.event.ComponentEvent
import java.awt.event.KeyAdapter
import java.awt.event.KeyEvent
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import java.awt.event.MouseMotionAdapter
import java.awt.event.MouseWheelEvent
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import org.jetbrains.skia.Image as SkiaImage

private enum class PlayerSidePanel {
    SERVERS,
    EPISODES,
    CHAPTERS,
    AUDIO,
    SUBTITLES,
    SPEED,
    MORE,
    SCREENSHOT,
    SHORTCUTS,
}

private fun PlayerSidePanel.localizedTitle(strings: DesktopStrings): String = when (this) {
    PlayerSidePanel.SERVERS -> strings.getOrDefault("player_sheets_qualities_title", "Qualities")
    PlayerSidePanel.EPISODES -> strings.getOrDefault("episodes", "Episodes")
    PlayerSidePanel.CHAPTERS -> strings.getOrDefault("player_sheets_chapters_title", "Chapters")
    PlayerSidePanel.AUDIO -> strings.getOrDefault("pref_player_audio", "Audio")
    PlayerSidePanel.SUBTITLES -> strings.getOrDefault("pref_player_subtitle", "Subtitles")
    PlayerSidePanel.SPEED -> strings.getOrDefault("player_sheets_speed_slider_label", "Speed")
    PlayerSidePanel.MORE -> strings.getOrDefault("player_sheets_more_title", "More")
    PlayerSidePanel.SCREENSHOT -> strings.getOrDefault("desktop_screenshot_preview", "Screenshot preview")
    PlayerSidePanel.SHORTCUTS -> strings.getOrDefault("desktop_shortcuts", "Keyboard shortcuts")
}

private data class MergedChapter(
    val title: String,
    val startSeconds: Double,
    val endSeconds: Double,
    val kind: String,
) {
    val key: String get() = "$kind:${startSeconds.toInt()}:${endSeconds.toInt()}"
    val isSkipSegment: Boolean get() = kind == "opening" || kind == "ending" || kind == "recap"

    fun localizedKind(strings: DesktopStrings): String = when (kind) {
        "opening" -> strings.getOrDefault("player_chapter_type_opening", "Opening")
        "ending" -> strings.getOrDefault("player_chapter_type_ending", "Ending")
        "recap" -> strings.getOrDefault("player_chapter_type_recap", "Recap")
        else -> title
    }

    fun skipLabel(strings: DesktopStrings): String =
        strings.getOrDefault("player_skip_action", "Skip %1\$s", localizedKind(strings))
}

private data class SubColorPreset(val hex: String, val color: Color)

private val SUB_TEXT_COLOR_PRESETS = listOf(
    SubColorPreset("#FFFFFFFF", Color.White),
    SubColorPreset("#FFFFFF00", Color(0xFFFFFF00)),
    SubColorPreset("#FF00FFFF", Color(0xFF00FFFF)),
    SubColorPreset("#FF69F0AE", Color(0xFF69F0AE)),
    SubColorPreset("#FFCCCCCC", Color(0xFFCCCCCC)),
)

private val SUB_BORDER_COLOR_PRESETS = listOf(
    SubColorPreset("#FF000000", Color.Black),
    SubColorPreset("#FF303030", Color(0xFF303030)),
    SubColorPreset("#FFFFFFFF", Color.White),
    SubColorPreset("#FF0D47A1", Color(0xFF0D47A1)),
    SubColorPreset("#FFB71C1C", Color(0xFFB71C1C)),
)

private val AUDIO_CHANNEL_OPTIONS = listOf("auto-safe", "stereo", "mono", "5.1", "7.1")
private val SLEEP_TIMER_OPTIONS = listOf(0, 15, 30, 45, 60)
private val SPEED_OPTIONS = listOf(0.5, 0.75, 1.0, 1.25, 1.5, 1.75, 2.0)
private val CUSTOM_ASPECT_OPTIONS = listOf("no", "16:9", "4:3", "21:9", "1:1")
private val SUB_FONT_PRESETS = listOf("", "Segoe UI", "Arial", "Roboto", "Consolas", "Georgia")
private const val AUTO_HIDE_DELAY_MS = 3500L

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class, ExperimentalComposeUiApi::class)
@Composable
fun EmbeddedPlayerScreen(
    appState: DesktopAppState,
    entry: MediaEntry,
    initialEpisode: EpisodeItem,
    allEpisodes: List<EpisodeItem>,
    offlineFileResolver: ((MediaEntry, EpisodeItem) -> File?)? = null,
    skipTimesLoader: (suspend (MediaEntry, EpisodeItem) -> List<TimeStamp>)? = null,
    onWatchPresence: ((title: String, episode: String, cover: String?, startSec: Long?, endSec: Long?) -> Unit)? = null,
    directStreamVideo: Video? = null,
) {
    val strings = LocalStrings.current
    val settings by appState.settingsStore.settings.collectAsState()
    val isFullscreen by appState.isFullscreen.collectAsState()
    val alwaysOnTop by appState.alwaysOnTop.collectAsState()
    val dbVersion by appState.db.changes.collectAsState()
    val customButtons = remember(dbVersion) { appState.db.getCustomButtons() }
    val scope = rememberCoroutineScope()

    val episodeItems = remember(allEpisodes) {
        mutableStateMapOf<Long, EpisodeItem>().apply {
            allEpisodes.forEach { put(it.id, it) }
        }
    }
    val sortedEpisodes = remember(allEpisodes) { allEpisodes.sortedBy { it.episodeNumber } }
    var currentEpisode by remember(initialEpisode.id) { mutableStateOf(initialEpisode) }

    // Precompute downloaded episode IDs off UI thread for EPISODES panel badges
    var downloadedEpisodeIds by remember(entry.id, allEpisodes) { mutableStateOf<Set<Long>>(emptySet()) }
    LaunchedEffect(entry.id, allEpisodes, offlineFileResolver) {
        if (offlineFileResolver == null || directStreamVideo != null) {
            downloadedEpisodeIds = emptySet()
            return@LaunchedEffect
        }
        downloadedEpisodeIds = withContext(Dispatchers.IO) {
            allEpisodes.mapNotNull { ep ->
                val f = offlineFileResolver.invoke(entry, ep)
                if (f != null && f.exists() && f.isFile) ep.id else null
            }.toSet()
        }
    }

    var videos by remember(currentEpisode.id, directStreamVideo) { mutableStateOf<List<Video>>(emptyList()) }
    var selectedVideoIdx by remember(currentEpisode.id, directStreamVideo) { mutableIntStateOf(0) }
    var loadingVideos by remember(currentEpisode.id, directStreamVideo) { mutableStateOf(true) }
    var videoError by remember(currentEpisode.id, directStreamVideo) { mutableStateOf<String?>(null) }
    var reloadNonce by remember { mutableIntStateOf(0) }
    val failedVideoIndices = remember(currentEpisode.id, reloadNonce) { mutableStateMapOf<Int, Boolean>() }
    var lastHandledErrorSeq by remember { mutableIntStateOf(0) }

    var externalSkipTimes by remember(currentEpisode.id) { mutableStateOf<List<TimeStamp>>(emptyList()) }

    var canvasWid by remember { mutableLongStateOf(0L) }
    var engineInitError by remember { mutableStateOf<String?>(null) }
    var engineReady by remember { mutableStateOf(false) }
    var state by remember { mutableStateOf(EmbeddedPlaybackState()) }
    var barsHidden by remember { mutableStateOf(false) }
    var manualBarsHidden by remember { mutableStateOf(false) }
    var lastActivityMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var activePanel by remember { mutableStateOf<PlayerSidePanel?>(null) }

    // Rich OSD feedback state (rendered cleanly inside bar area + native mpv OSD when bars hidden)
    var osdMessage by remember { mutableStateOf<String?>(null) }
    var osdClearJob by remember { mutableStateOf<Job?>(null) }

    // Player control states
    var autoPlayNext by remember(settings.playerAutoPlayNext) { mutableStateOf(settings.playerAutoPlayNext) }
    var audioDelayMs by remember { mutableIntStateOf(0) }
    var subDelayMs by remember { mutableIntStateOf(0) }
    var audioPitchCorrection by remember(settings.playerAudioPitchCorrection) {
        mutableStateOf(settings.playerAudioPitchCorrection)
    }
    var audioChannels by remember(settings.playerAudioChannels) { mutableStateOf(settings.playerAudioChannels) }
    var subStyle by remember {
        mutableStateOf(
            SubtitleStyleSettings(
                fontSize = settings.playerSubSize,
                bold = settings.playerSubBold,
                italic = settings.playerSubItalic,
                colorHex = settings.playerSubColor,
                borderColorHex = settings.playerSubBorderColor,
                borderSize = settings.playerSubBorderSize,
                backgroundAlpha = settings.playerSubBgAlpha,
                pos = settings.playerSubPos,
                overrideAss = settings.playerSubOverrideAss,
            ),
        )
    }
    var videoFilters by remember { mutableStateOf(VideoFilterSettings()) }
    var videoZoom by remember { mutableDoubleStateOf(0.0) }
    var panScan by remember { mutableDoubleStateOf(0.0) }
    var abLoopA by remember { mutableStateOf<Double?>(null) }
    var abLoopB by remember { mutableStateOf<Double?>(null) }
    var deinterlaceEnabled by remember(settings.playerDeinterlace) { mutableStateOf(settings.playerDeinterlace) }
    var interpolationEnabled by remember(settings.playerInterpolation) {
        mutableStateOf(settings.playerInterpolation)
    }
    var subFont by remember(settings.playerSubFont) { mutableStateOf(settings.playerSubFont) }
    var subMarginY by remember(settings.playerSubMarginY) { mutableIntStateOf(settings.playerSubMarginY) }
    var customAspectRatio by remember { mutableStateOf("no") }
    val lanRelay = remember { LanStreamRelay() }
    val torrentService = remember { TorrentStreamService() }
    var lanRelayUrl by remember { mutableStateOf<String?>(null) }
    var lanRelayError by remember { mutableStateOf<String?>(null) }
    var showCastDialog by remember { mutableStateOf(false) }
    var showMpvConfigEditor by remember { mutableStateOf(false) }
    var sleepMinutes by remember { mutableIntStateOf(0) }
    var sleepRemainingSec by remember { mutableIntStateOf(0) }
    var statsEnabled by remember { mutableStateOf(false) }
    var invertDuration by remember { mutableStateOf(false) }
    var isDraggingSeek by remember { mutableStateOf(false) }
    var dragSeekSeconds by remember { mutableDoubleStateOf(0.0) }
    var markedCompletedForEpId by remember { mutableLongStateOf(-1L) }
    var autoAdvancedForEpId by remember { mutableLongStateOf(-1L) }

    // Remembered tracks applied guard per loaded stream
    var appliedRememberedAudioKey by remember { mutableStateOf("") }
    var appliedRememberedSubKey by remember { mutableStateOf("") }

    // Screenshot preview state (docked in side panel — ZERO overlap with SwingPanel)
    var screenshotIncludeSubs by remember { mutableStateOf(true) }
    var screenshotPreviewFile by remember { mutableStateOf<File?>(null) }
    var screenshotPreviewBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var screenshotCapturing by remember { mutableStateOf(false) }

    // 1:1 Android ChapterSkipPlanner & PlaybackEarlyEndDetector state machines
    val skipPlanner = remember { ChapterSkipPlanner() }
    val earlyEndDetector = remember { PlaybackEarlyEndDetector() }
    var lastSavedVolume by remember { mutableIntStateOf(100) }
    var lastSavedBrightness by remember { mutableIntStateOf(0) }
    var skipAction by remember(currentEpisode.id) {
        mutableStateOf<ChapterSkipPlanner.Action>(ChapterSkipPlanner.Action.None)
    }

    val engine = remember { EmbeddedMpvEngine() }
    val focusRequester = remember { FocusRequester() }
    val panelListState = rememberLazyListState()
    var singleClickJob by remember { mutableStateOf<Job?>(null) }

    val currentEpIdx = sortedEpisodes.indexOfFirst { it.id == currentEpisode.id }
    val prevEp = if (currentEpIdx > 0) sortedEpisodes[currentEpIdx - 1] else null
    val nextEp = if (currentEpIdx >= 0 && currentEpIdx < sortedEpisodes.lastIndex) {
        sortedEpisodes[currentEpIdx + 1]
    } else {
        null
    }

    val activeVideo = videos.getOrNull(selectedVideoIdx)

    val mergedChapters = remember(
        state.chapters,
        activeVideo?.timestamps,
        externalSkipTimes,
        state.durationSeconds,
        settings.disableAniSkipWithChapters,
        settings.playerDetectOpEd,
    ) {
        val useExternal = !(settings.disableAniSkipWithChapters && state.chapters.isNotEmpty())
        val base = mergeChapters(
            mpvChapters = state.chapters,
            videoTimestamps = activeVideo?.timestamps.orEmpty(),
            externalTimestamps = if (useExternal) externalSkipTimes else emptyList(),
            durationSeconds = state.durationSeconds,
        )
        if (base.isEmpty() && settings.playerDetectOpEd) {
            mergeChapters(
                mpvChapters = emptyList(),
                videoTimestamps = emptyList(),
                externalTimestamps = OpEdIntervalDetector.detectFallbackIntervals(state.durationSeconds, 0),
                durationSeconds = state.durationSeconds,
            )
        } else {
            base
        }
    }

    val plannerChapters = remember(mergedChapters) {
        mergedChapters.map { ch ->
            ChapterSkipPlanner.Chapter(
                start = ch.startSeconds,
                end = ch.endSeconds,
                kind = ch.kind,
                title = ch.title,
            )
        }
    }

    fun runMpv(action: EmbeddedMpvEngine.() -> Unit) {
        scope.launch(Dispatchers.IO) {
            runCatching { engine.action() }
        }
    }

    fun registerActivity(revealBars: Boolean = true) {
        lastActivityMs = System.currentTimeMillis()
        if (revealBars && !manualBarsHidden && barsHidden) {
            barsHidden = false
        }
    }

    fun showOsd(text: String) {
        osdMessage = text
        osdClearJob?.cancel()
        osdClearJob = scope.launch {
            delay(1800)
            osdMessage = null
        }
        if (barsHidden) {
            runMpv { showOsdText(text, 1500) }
        }
    }

    fun togglePanel(panel: PlayerSidePanel) {
        registerActivity()
        activePanel = if (activePanel == panel) null else panel
    }

    fun closePlayer() {
        appState.setFullscreen(false)
        appState.setAlwaysOnTop(false)
        appState.pop()
    }

    fun updateSubStyle(next: SubtitleStyleSettings) {
        subStyle = next
        runMpv { applySubtitleStyle(next) }
        appState.settingsStore.update {
            it.copy(
                playerSubSize = next.fontSize,
                playerSubBold = next.bold,
                playerSubItalic = next.italic,
                playerSubColor = next.colorHex,
                playerSubBorderColor = next.borderColorHex,
                playerSubBorderSize = next.borderSize,
                playerSubBgAlpha = next.backgroundAlpha,
                playerSubPos = next.pos,
                playerSubOverrideAss = next.overrideAss,
            )
        }
    }

    fun captureScreenshotPreview(includeSubs: Boolean) {
        scope.launch {
            screenshotCapturing = true
            val cacheFile = File(appState.paths.rootDir, "cache/screenshot_preview.png")
            val decoded = withContext(Dispatchers.IO) {
                val ok = engine.takeScreenshot(cacheFile, includeSubs = includeSubs)
                if (!ok || !cacheFile.exists()) return@withContext null
                runCatching {
                    SkiaImage.makeFromEncoded(cacheFile.readBytes()).toComposeImageBitmap()
                }.getOrNull()
            }
            screenshotCapturing = false
            if (decoded != null) {
                screenshotPreviewFile = cacheFile
                screenshotPreviewBitmap = decoded
                activePanel = PlayerSidePanel.SCREENSHOT
                showOsd(LocaleManager.currentStrings.value.getOrDefault("desktop_screenshot_preview", "Screenshot"))
            } else {
                appState.showMessage(
                    LocaleManager.currentStrings.value.getOrDefault("error_saving_picture", "Error saving picture"),
                )
            }
        }
    }

    fun savePreviewScreenshot(useDialog: Boolean) {
        val src = screenshotPreviewFile ?: return
        scope.launch {
            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val defaultName = "animetail_${entry.effectiveTitle}_$timestamp.png"
                .replace(Regex("""[\\/:*?"<>|]"""), "_")
            val targetFile = if (useDialog) {
                pickFileSuspend(
                    title = LocaleManager.currentStrings.value.getOrDefault("desktop_save_image", "Save image"),
                    extensions = listOf("png"),
                    saveMode = true,
                    defaultName = defaultName,
                ) ?: return@launch
            } else {
                val picturesDir = File(System.getProperty("user.home"), "Pictures/Animetail")
                val baseDir = if (picturesDir.parentFile?.exists() == true) {
                    picturesDir
                } else {
                    File(appState.paths.rootDir, "screenshots")
                }
                File(baseDir, defaultName)
            }
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    targetFile.parentFile?.mkdirs()
                    src.copyTo(targetFile, overwrite = true)
                    true
                }.getOrDefault(false)
            }
            val s = LocaleManager.currentStrings.value
            if (ok) {
                val msg = "${s.getOrDefault("action_save", "Save")}: ${targetFile.name}"
                appState.showMessage(msg)
                showOsd(msg)
            } else {
                appState.showMessage(s.getOrDefault("error_saving_picture", "Error saving picture"))
            }
        }
    }

    fun copyPreviewScreenshotToClipboard() {
        val src = screenshotPreviewFile ?: return
        scope.launch {
            val ok = withContext(Dispatchers.IO) { ClipboardImageHelper.copyImageFile(src) }
            val s = LocaleManager.currentStrings.value
            if (ok) {
                val msg = s.getOrDefault("desktop_copy_image", "Image copied")
                appState.showMessage(msg)
                showOsd(msg)
            } else {
                appState.showMessage(s.getOrDefault("error_saving_picture", "Error"))
            }
        }
    }

    fun applyPreviewScreenshotAsArt(asBackground: Boolean) {
        val src = screenshotPreviewFile ?: return
        scope.launch {
            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val prefix = if (asBackground) "bg" else "cover"
            val targetFile = File(appState.paths.rootDir, "covers/${prefix}_${entry.id}_$timestamp.png")
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    targetFile.parentFile?.mkdirs()
                    src.copyTo(targetFile, overwrite = true)
                    true
                }.getOrDefault(false)
            }
            val s = LocaleManager.currentStrings.value
            if (ok) {
                if (asBackground) {
                    appState.db.updateCustomBackground(entry.id, targetFile.toURI().toString())
                } else {
                    appState.db.updateCustomCover(entry.id, targetFile.toURI().toString())
                }
                val msg = s.getOrDefault("cover_updated", "Cover updated")
                appState.showMessage(msg)
                showOsd(msg)
            } else {
                appState.showMessage(s.getOrDefault("error_saving_picture", "Error"))
            }
        }
    }

    fun executeSkipAction(action: ChapterSkipPlanner.Action) {
        val s = LocaleManager.currentStrings.value
        when (action) {
            is ChapterSkipPlanner.Action.SkipTo -> {
                runMpv { seekAbsolute(action.position) }
                val label = when (action.chapter.kind) {
                    "opening" -> s.getOrDefault("player_chapter_type_opening", "Opening")
                    "ending" -> s.getOrDefault("player_chapter_type_ending", "Ending")
                    "recap" -> s.getOrDefault("player_chapter_type_recap", "Recap")
                    else -> action.chapter.title
                }
                showOsd(s.getOrDefault("player_intro_skipped", "%1\$s skipped", label))
            }

            is ChapterSkipPlanner.Action.EndOfEpisode -> {
                if (nextEp != null) {
                    currentEpisode = nextEp
                } else if (state.durationSeconds > 1.0) {
                    runMpv { seekAbsolute((state.durationSeconds - 0.5).coerceAtLeast(0.0)) }
                }
            }

            is ChapterSkipPlanner.Action.PlayNext -> {
                if (nextEp != null) {
                    currentEpisode = nextEp
                }
            }

            else -> Unit
        }
    }

    fun performIntroSkip() {
        val res = skipPlanner.onButtonPressed(state.positionSeconds, state.durationSeconds, plannerChapters)
        if (res is ChapterSkipPlanner.Action.SkipTo ||
            res is ChapterSkipPlanner.Action.EndOfEpisode ||
            res is ChapterSkipPlanner.Action.PlayNext
        ) {
            executeSkipAction(res)
            skipAction = ChapterSkipPlanner.Action.None
        } else if (res is ChapterSkipPlanner.Action.ShowSkipButton) {
            skipAction = res
        } else {
            val skipLen = settings.playerSkipIntroLength.takeIf { it > 0 } ?: 85
            earlyEndDetector.onSeekRequested()
            runMpv { seekRelative(skipLen.toDouble()) }
            showOsd("+${skipLen}s")
        }
    }

    fun seekWithOsd(deltaSec: Double) {
        earlyEndDetector.onSeekRequested()
        runMpv { seekRelative(deltaSec) }
        val sign = if (deltaSec >= 0) "+" else ""
        showOsd("$sign${deltaSec.toInt()}s")
    }

    fun adjustVolumeWithOsd(newVolume: Int) {
        val maxVol = settings.playerVolumeMax.coerceIn(100, 300)
        val clamped = newVolume.coerceIn(0, maxVol)
        lastSavedVolume = clamped
        runMpv { setVolume(clamped) }
        showOsd("${LocaleManager.currentStrings.value.getOrDefault("pref_player_audio", "Volume")}: $clamped%")
    }

    fun runTapAction(action: PlayerTapAction) {
        val stepSec = settings.playerSkipLengthSec.coerceIn(3, 60).toDouble()
        when (action) {
            PlayerTapAction.NONE -> Unit
            PlayerTapAction.PLAY_PAUSE -> runMpv { togglePause() }
            PlayerTapAction.SEEK_BACK -> seekWithOsd(-stepSec)
            PlayerTapAction.SEEK_FORWARD -> seekWithOsd(stepSec)
            PlayerTapAction.PREV_EPISODE -> prevEp?.let { currentEpisode = it }
            PlayerTapAction.NEXT_EPISODE -> nextEp?.let { currentEpisode = it }
            PlayerTapAction.TOGGLE_MUTE -> runMpv { toggleMute() }
            PlayerTapAction.TOGGLE_FULLSCREEN -> appState.setFullscreen(!appState.isFullscreen.value)
            PlayerTapAction.TOGGLE_PIP -> appState.toggleAlwaysOnTop()
            PlayerTapAction.SCREENSHOT -> captureScreenshotPreview(screenshotIncludeSubs)
        }
    }

    fun adjustSpeedWithOsd(newSpeed: Double) {
        val clamped = (kotlin.math.round(newSpeed * 20.0) / 20.0).coerceIn(0.25, 3.0)
        runMpv { setSpeed(clamped) }
        showOsd("${String.format(Locale.US, "%.2f", clamped).trimEnd('0').trimEnd('.')}x")
    }

    fun cycleAbLoop() {
        val pos = state.positionSeconds.coerceAtLeast(0.0)
        val s = LocaleManager.currentStrings.value
        when {
            abLoopA == null -> {
                abLoopA = pos
                abLoopB = null
                runMpv {
                    setAbLoopA(pos)
                    setAbLoopB(null)
                }
                showOsd("${s.getOrDefault("desktop_ab_loop_set_a", "A")}: ${formatDuration(pos.toLong())}")
            }

            abLoopB == null -> {
                if (pos > abLoopA!! + 0.2) {
                    abLoopB = pos
                    runMpv { setAbLoopB(pos) }
                    showOsd(
                        "${s.getOrDefault("desktop_ab_loop", "A-B")}: " +
                            "${formatDuration(abLoopA!!.toLong())}–${formatDuration(pos.toLong())}",
                    )
                } else {
                    abLoopA = pos
                    runMpv { setAbLoopA(pos) }
                    showOsd("${s.getOrDefault("desktop_ab_loop_set_a", "A")}: ${formatDuration(pos.toLong())}")
                }
            }

            else -> {
                abLoopA = null
                abLoopB = null
                runMpv { clearAbLoop() }
                showOsd(s.getOrDefault("desktop_ab_loop_clear", "A-B Loop off"))
            }
        }
    }

    fun handleKey(code: Int, shiftDown: Boolean = false) {
        registerActivity(revealBars = code != KeyEvent.VK_H)
        when (code) {
            KeyEvent.VK_SPACE, KeyEvent.VK_K -> {
                runMpv { togglePause() }
                val s = LocaleManager.currentStrings.value
                showOsd(
                    if (state.isPlaying) {
                        s.getOrDefault("action_pause", "Pause")
                    } else {
                        s.getOrDefault("action_play", "Play")
                    },
                )
            }

            KeyEvent.VK_RIGHT -> seekWithOsd(settings.playerSkipLengthSec.coerceIn(3, 60).toDouble())

            KeyEvent.VK_LEFT -> seekWithOsd(-settings.playerSkipLengthSec.coerceIn(3, 60).toDouble())

            KeyEvent.VK_L -> seekWithOsd(10.0)

            KeyEvent.VK_J -> seekWithOsd(-10.0)

            KeyEvent.VK_G -> cycleAbLoop()

            KeyEvent.VK_PERIOD -> {
                runMpv { frameStep() }
                showOsd("+1 frame")
            }

            KeyEvent.VK_COMMA -> {
                runMpv { frameBackStep() }
                showOsd("-1 frame")
            }

            KeyEvent.VK_S -> performIntroSkip()

            KeyEvent.VK_UP -> adjustVolumeWithOsd(state.volume + 5)

            KeyEvent.VK_DOWN -> adjustVolumeWithOsd(state.volume - 5)

            KeyEvent.VK_M -> {
                runMpv { toggleMute() }
                showOsd(
                    if (state.muted) {
                        "${state.volume}%"
                    } else {
                        LocaleManager.currentStrings.value.getOrDefault("player_sheets_tracks_off", "Muted")
                    },
                )
            }

            KeyEvent.VK_OPEN_BRACKET -> adjustSpeedWithOsd(state.speed - 0.1)

            KeyEvent.VK_CLOSE_BRACKET -> adjustSpeedWithOsd(state.speed + 0.1)

            KeyEvent.VK_BACK_SPACE -> adjustSpeedWithOsd(1.0)

            KeyEvent.VK_F -> appState.setFullscreen(!isFullscreen)

            KeyEvent.VK_T -> {
                val pinned = appState.toggleAlwaysOnTop()
                val s = LocaleManager.currentStrings.value
                val label = s.getOrDefault("desktop_always_on_top", "Always on top")
                val stateLbl = if (pinned) s.getOrDefault("on", "ON") else s.getOrDefault("off", "OFF")
                showOsd("$label: $stateLbl")
            }

            KeyEvent.VK_H -> {
                manualBarsHidden = !manualBarsHidden
                barsHidden = manualBarsHidden
            }

            KeyEvent.VK_I -> {
                statsEnabled = !statsEnabled
                runMpv { toggleStatsOverlay() }
            }

            KeyEvent.VK_P -> captureScreenshotPreview(screenshotIncludeSubs)

            KeyEvent.VK_PAGE_UP -> prevEp?.let { currentEpisode = it }

            KeyEvent.VK_PAGE_DOWN -> nextEp?.let { currentEpisode = it }

            KeyEvent.VK_F1 -> togglePanel(PlayerSidePanel.SHORTCUTS)

            KeyEvent.VK_SLASH -> if (shiftDown) togglePanel(PlayerSidePanel.SHORTCUTS)

            KeyEvent.VK_ESCAPE -> {
                when {
                    activePanel != null -> activePanel = null

                    isFullscreen -> {
                        appState.setFullscreen(false)
                        manualBarsHidden = false
                        barsHidden = false
                    }

                    else -> closePlayer()
                }
            }
        }
    }

    // Native AWT Canvas — wait until displayable AND non-zero size before exposing wid
    val videoCanvas = remember {
        object : Canvas() {
            private fun publishWidIfReady() {
                if (isDisplayable && width > 0 && height > 0) {
                    val id = runCatching { Native.getComponentID(this) }.getOrDefault(0L)
                    if (id != 0L && canvasWid == 0L) {
                        canvasWid = id
                    }
                }
            }

            override fun addNotify() {
                super.addNotify()
                publishWidIfReady()
            }

            init {
                addComponentListener(
                    object : ComponentAdapter() {
                        override fun componentResized(e: ComponentEvent?) = publishWidIfReady()
                        override fun componentShown(e: ComponentEvent?) = publishWidIfReady()
                    },
                )
            }
        }.apply {
            background = java.awt.Color.BLACK
            isFocusable = true
            addKeyListener(
                object : KeyAdapter() {
                    override fun keyPressed(e: KeyEvent) {
                        handleKey(e.keyCode, shiftDown = e.isShiftDown)
                    }
                },
            )
            addMouseMotionListener(
                object : MouseMotionAdapter() {
                    override fun mouseMoved(e: MouseEvent) {
                        registerActivity()
                    }
                },
            )
            addMouseListener(
                object : MouseAdapter() {
                    override fun mouseClicked(e: MouseEvent) {
                        registerActivity()
                        if (e.button != MouseEvent.BUTTON1) return
                        if (e.clickCount >= 2) {
                            singleClickJob?.cancel()
                            singleClickJob = null
                            val w = width.coerceAtLeast(1)
                            val frac = e.x.toFloat() / w.toFloat()
                            val curSettings = appState.settingsStore.current
                            val tapAction = when {
                                frac < 0.33f -> curSettings.playerLeftDoubleTap
                                frac > 0.67f -> curSettings.playerRightDoubleTap
                                else -> curSettings.playerCenterDoubleTap
                            }
                            runTapAction(tapAction)
                        } else if (e.clickCount == 1) {
                            singleClickJob?.cancel()
                            singleClickJob = scope.launch {
                                delay(200)
                                runMpv { togglePause() }
                            }
                        }
                    }
                },
            )
            addMouseWheelListener { e: MouseWheelEvent ->
                registerActivity(revealBars = false)
                val up = e.wheelRotation < 0
                when {
                    e.isControlDown -> seekWithOsd(if (up) 5.0 else -5.0)
                    e.isShiftDown -> adjustSpeedWithOsd(state.speed + if (up) 0.1 else -0.1)
                    else -> adjustVolumeWithOsd(state.volume + if (up) 5 else -5)
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            singleClickJob?.cancel()
            osdClearJob?.cancel()
            runCatching { lanRelay.stop() }
            appState.setFullscreen(false)
            appState.setAlwaysOnTop(false)
            if (settings.clearVideoCacheWhenDone) {
                appState.scope.launch(Dispatchers.IO) {
                    VideoCacheManager.clearCache(appState.paths.rootDir)
                }
            } else if (settings.videoCacheSizeMb > 0) {
                appState.scope.launch(Dispatchers.IO) {
                    VideoCacheManager.trimCache(appState.paths.rootDir, settings.videoCacheSizeMb)
                }
            }
            appState.scope.launch(Dispatchers.IO) {
                runCatching { engine.destroy() }
            }
        }
    }

    LaunchedEffect(activeVideo?.videoUrl) {
        if (lanRelay.isRunning) {
            withContext(Dispatchers.IO) { runCatching { lanRelay.stop() } }
            lanRelayUrl = null
            lanRelayError = null
        }
    }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    // Auto-hide controls on mouse idle while playing (respecting `playerHideControls` & `playerTimeToDisappearSec`)
    LaunchedEffect(
        lastActivityMs,
        state.isPlaying,
        activePanel,
        isDraggingSeek,
        manualBarsHidden,
        engineInitError,
        settings.playerHideControls,
        settings.playerTimeToDisappearSec,
    ) {
        if (manualBarsHidden || settings.playerHideControls) {
            barsHidden = true
            return@LaunchedEffect
        }
        if (!state.isPlaying ||
            activePanel != null ||
            isDraggingSeek ||
            engineInitError != null ||
            videoError != null
        ) {
            barsHidden = false
            return@LaunchedEffect
        }
        val hideDelayMs = settings.playerTimeToDisappearSec.coerceIn(1, 30) * 1000L
        delay(hideDelayMs)
        if (System.currentTimeMillis() - lastActivityMs >= hideDelayMs - 100L &&
            state.isPlaying &&
            activePanel == null &&
            !isDraggingSeek
        ) {
            barsHidden = true
        }
    }

    // Sleep timer countdown
    LaunchedEffect(sleepMinutes) {
        if (sleepMinutes <= 0) {
            sleepRemainingSec = 0
            return@LaunchedEffect
        }
        sleepRemainingSec = sleepMinutes * 60
        while (sleepRemainingSec > 0) {
            delay(1000)
            sleepRemainingSec--
        }
        runMpv { setPaused(true) }
        sleepMinutes = 0
        appState.showMessage(
            LocaleManager.currentStrings.value.getOrDefault("toast_sleep_timer_ended", "Sleep timer ended"),
        )
    }

    // Initialize libmpv once Canvas has a valid non-zero native window handle
    LaunchedEffect(canvasWid) {
        if (canvasWid != 0L && !engine.isInitialized && engineInitError == null) {
            val res = withContext(Dispatchers.IO) {
                engine.initialize(
                    wid = canvasWid,
                    headless = false,
                    extraArgs = settings.mpvExtraArgs,
                    configDir = MpvConfigManager.mpvConfigDir(appState.paths.rootDir),
                    gpuNext = settings.playerGpuNext,
                    hwDec = settings.playerHwDec,
                    deband = settings.playerDeband,
                    mpvConfEnabled = settings.mpvConfEnabled,
                    mpvConfContent = settings.mpvConfContent,
                    mpvInputConfContent = settings.mpvInputConfContent,
                    bufferMb = settings.playerBufferMb,
                    fastStart = settings.fastVideoStart,
                    retryFailedParts = settings.retryFailedVideoParts,
                    tryHw = settings.playerTryHw,
                    useYuv420p = settings.playerUseYuv420p,
                    subBlackBars = settings.playerSubBlackBars,
                    smoothSeek = settings.playerSmoothSeek,
                    userFilesDir = settings.playerMpvUserFilesDir,
                )
            }
            res.onSuccess {
                withContext(Dispatchers.IO) {
                    engine.setVolumeMax(settings.playerVolumeMax)
                    if (settings.rememberPlayerVolume) {
                        engine.setVolume(lastSavedVolume)
                    }
                    if (settings.rememberPlayerBrightness && lastSavedBrightness != 0) {
                        engine.setBrightness(lastSavedBrightness)
                    }
                    engine.applyAspectMode(settings.playerAspect)
                    engine.applySubtitleStyle(subStyle)
                    engine.setSubtitleFont(subFont)
                    engine.setSubtitleMarginY(subMarginY)
                    engine.setDeinterlace(deinterlaceEnabled)
                    engine.setInterpolation(interpolationEnabled)
                    engine.setAudioPitchCorrection(audioPitchCorrection)
                    engine.setAudioChannels(audioChannels)
                }
                engineReady = true
            }.onFailure { err ->
                engineInitError = err.message ?: "libmpv error"
            }
        }
    }

    // Fetch videos (direct stream > offline file > extension source)
    LaunchedEffect(currentEpisode.id, directStreamVideo, reloadNonce) {
        loadingVideos = true
        videoError = null
        markedCompletedForEpId = -1L
        autoAdvancedForEpId = -1L
        externalSkipTimes = emptyList()
        audioDelayMs = 0
        subDelayMs = 0
        abLoopA = null
        abLoopB = null
        skipPlanner.reset()
        skipAction = ChapterSkipPlanner.Action.None

        if (directStreamVideo != null) {
            videos = listOf(directStreamVideo)
            selectedVideoIdx = 0
            loadingVideos = false
            return@LaunchedEffect
        }

        val offlineFile = withContext(Dispatchers.IO) {
            if (currentEpisode.seen && !settings.playFinishedDownload) {
                null
            } else {
                offlineFileResolver?.invoke(entry, currentEpisode)?.takeIf { it.exists() && it.isFile }
            }
        }
        if (offlineFile != null) {
            videos = listOf(
                Video(
                    videoUrl = offlineFile.absolutePath,
                    videoTitle = "Offline (${offlineFile.extension.uppercase(Locale.ROOT)})",
                    preferred = true,
                ),
            )
            selectedVideoIdx = 0
            loadingVideos = false
            return@LaunchedEffect
        }

        runCatching {
            val ttl = if (reloadNonce > 0) 0 else settings.hosterCacheDurationHours
            appState.extensionManager.fetchVideos(entry, currentEpisode, ttlHours = ttl)
        }.onSuccess { list ->
            val priorityList = settings.sourceHosterPriorities[entry.sourceId].orEmpty()
            val sorted = if (priorityList.isNotEmpty()) {
                list.sortedBy { v ->
                    val name = v.videoTitle.lowercase(Locale.ROOT)
                    val idx = priorityList.indexOfFirst { p -> name.contains(p.lowercase(Locale.ROOT)) }
                    if (idx >= 0) idx else Int.MAX_VALUE
                }
            } else {
                list
            }
            videos = sorted
            val lastIdx = if (settings.rememberLastVideo) LastVideoMemory.findIndex(entry.id, sorted) else -1
            val preferred = sorted.indexOfFirst { it.preferred }
            selectedVideoIdx = when {
                lastIdx >= 0 -> lastIdx
                preferred >= 0 -> preferred
                else -> 0
            }
            if (sorted.isEmpty()) {
                videoError = LocaleManager.currentStrings.value.getOrDefault(
                    "no_available_videos",
                    "No available videos",
                )
                if (settings.hostersShowEmpty) {
                    activePanel = PlayerSidePanel.SERVERS
                }
            }
        }.onFailure { err ->
            videoError = err.message
                ?: LocaleManager.currentStrings.value.getOrDefault("player_hoster_failed", "Failed to load videos")
            if (settings.hostersShowFailure) {
                activePanel = PlayerSidePanel.SERVERS
            }
        }
        loadingVideos = false
    }

    // Preload next episode hosters when `preloadNextEpisode` or `prefetchVideoSegments` is enabled
    LaunchedEffect(currentEpisode.id, nextEp?.id, settings.preloadNextEpisode, settings.prefetchVideoSegments) {
        val upcoming = nextEp ?: return@LaunchedEffect
        if ((!settings.preloadNextEpisode && !settings.prefetchVideoSegments) || directStreamVideo != null) {
            return@LaunchedEffect
        }
        withContext(Dispatchers.IO) {
            runCatching {
                appState.extensionManager.fetchVideos(
                    entry,
                    upcoming,
                    ttlHours = settings.hosterCacheDurationHours,
                )
            }
        }
    }

    // Load AniSkip / external timestamps if available
    LaunchedEffect(currentEpisode.id, settings.aniSkipEnabled) {
        if (!settings.aniSkipEnabled || directStreamVideo != null || skipTimesLoader == null) return@LaunchedEffect
        val loaded = withContext(Dispatchers.IO) {
            runCatching { skipTimesLoader.invoke(entry, currentEpisode) }.getOrDefault(emptyList())
        }
        externalSkipTimes = loaded
    }

    // Load selected video into embedded libmpv (auto-resolving magnet/.torrent via TorrServer)
    LaunchedEffect(engineReady, currentEpisode.id, selectedVideoIdx, videos, reloadNonce) {
        val rawVideo = videos.getOrNull(selectedVideoIdx) ?: return@LaunchedEffect
        if (!engineReady) return@LaunchedEffect
        val video = if (TorrentStreamService.isTorrentUrl(rawVideo.videoUrl)) {
            val cfg = TorrentServerConfig.fromSettings(settings)
            val resolved = withContext(Dispatchers.IO) {
                torrentService.resolveVideo(cfg, rawVideo)
            }
            resolved.getOrElse { err ->
                videoError = err.message ?: LocaleManager.currentStrings.value.getOrDefault(
                    "desktop_torrent_resolve_fail",
                    "Failed to resolve torrent stream",
                )
                return@LaunchedEffect
            }
        } else {
            rawVideo
        }
        appliedRememberedAudioKey = ""
        appliedRememberedSubKey = ""
        if (settings.rememberLastVideo) {
            LastVideoMemory.record(entry.id, rawVideo.videoTitle)
        }
        val resumeAt = when {
            directStreamVideo != null -> 0L
            !settings.preserveWatchingPosition -> 0L
            currentEpisode.seen -> 0L
            else -> currentEpisode.lastSecondSeen
        }
        earlyEndDetector.start()
        earlyEndDetector.onStartPosition(resumeAt.toFloat())
        val effectiveAudioLang = entry.audioLanguage
            .ifBlank { settings.playerAudioDefaultLanguage }
            .ifBlank { settings.playerPreferredAudioLang }
        val effectiveSubLang = settings.playerPreferredSubLang
        withContext(Dispatchers.IO) {
            engine.clearAbLoop()
            engine.loadVideo(video, startSeconds = resumeAt)
            if (effectiveAudioLang.isNotBlank()) {
                engine.executeCommandString("set alang $effectiveAudioLang")
            }
            if (effectiveSubLang.isNotBlank()) {
                engine.executeCommandString("set slang $effectiveSubLang")
            }
            customButtons.forEach { btn ->
                btn.onStartup.lineSequence()
                    .map { it.trim() }
                    .filter { it.isNotEmpty() && !it.startsWith("#") }
                    .forEach { cmd -> engine.executeCommandString(cmd) }
            }
        }
    }

    // Apply remembered per-anime audio/subtitle tracks once stream loads
    val streamTrackKey = "${currentEpisode.id}:$selectedVideoIdx:$reloadNonce"
    LaunchedEffect(state.fileLoaded, state.audioTracks, streamTrackKey, settings.rememberTrackChoices) {
        if (!state.fileLoaded ||
            directStreamVideo != null ||
            !settings.rememberTrackChoices ||
            appliedRememberedAudioKey == streamTrackKey
        ) {
            return@LaunchedEffect
        }
        val remembered = RememberedTrack.decode(settings.rememberedAudioTracks[entry.id]) ?: return@LaunchedEffect
        if (remembered.off) {
            appliedRememberedAudioKey = streamTrackKey
            runMpv { selectAudioTrack(0) }
        } else if (state.audioTracks.isNotEmpty()) {
            appliedRememberedAudioKey = streamTrackKey
            val match = remembered.findIn(state.audioTracks)
            if (match != null && !match.selected) {
                runMpv { selectAudioTrack(match.id) }
            }
        }
    }

    LaunchedEffect(
        state.fileLoaded,
        state.subtitleTracks,
        streamTrackKey,
        settings.rememberTrackChoices,
        settings.playerSubWhitelist,
        settings.playerSubBlacklist,
    ) {
        if (!state.fileLoaded || directStreamVideo != null || appliedRememberedSubKey == streamTrackKey) {
            return@LaunchedEffect
        }
        val remembered = if (settings.rememberTrackChoices) {
            RememberedTrack.decode(settings.rememberedSubTracks[entry.id])
        } else {
            null
        }
        if (remembered != null) {
            if (remembered.off) {
                appliedRememberedSubKey = streamTrackKey
                runMpv { selectSubtitleTrack(0) }
            } else if (state.subtitleTracks.isNotEmpty()) {
                appliedRememberedSubKey = streamTrackKey
                val match = remembered.findIn(state.subtitleTracks)
                if (match != null && !match.selected) {
                    runMpv { selectSubtitleTrack(match.id) }
                }
            }
        } else if (state.subtitleTracks.isNotEmpty() &&
            (settings.playerSubWhitelist.isNotBlank() || settings.playerSubBlacklist.isNotBlank())
        ) {
            appliedRememberedSubKey = streamTrackKey
            val preferred = SubtitleTrackFilter.pickPreferredTrack(
                tracks = state.subtitleTracks,
                preferredLangsRaw = settings.playerPreferredSubLang,
                whitelistRaw = settings.playerSubWhitelist,
                blacklistRaw = settings.playerSubBlacklist,
            )
            runMpv { selectSubtitleTrack(preferred?.id ?: 0) }
        }
    }

    // Auto-fallback to next server when mpv reports an END_FILE error (respects `hostersSwitchOnError`)
    LaunchedEffect(state.playbackErrorSeq) {
        val seq = state.playbackErrorSeq
        if (seq > lastHandledErrorSeq && seq > 0 && videos.isNotEmpty()) {
            lastHandledErrorSeq = seq
            failedVideoIndices[selectedVideoIdx] = true
            val nextIdx = if (settings.hostersSwitchOnError) {
                videos.indices.firstOrNull { it != selectedVideoIdx && failedVideoIndices[it] != true }
            } else {
                null
            }
            val s = LocaleManager.currentStrings.value
            if (nextIdx != null) {
                val nextTitle = videos[nextIdx].videoTitle.ifBlank { "#${nextIdx + 1}" }
                appState.showMessage(s.getOrDefault("player_hoster_switching", "Playback failed, trying %s", nextTitle))
                selectedVideoIdx = nextIdx
            } else {
                videoError = state.errorMessage
                    ?: s.getOrDefault("player_hoster_failed", "Failed to load videos")
                if (settings.hostersShowFailure) {
                    activePanel = PlayerSidePanel.SERVERS
                }
            }
        }
    }

    // Poll libmpv state & save progress / presence / auto-play next / drive ChapterSkipPlanner
    LaunchedEffect(engineReady, currentEpisode.id) {
        if (!engineReady) return@LaunchedEffect
        var tick = 0
        while (true) {
            val snap = withContext(Dispatchers.IO) { engine.pollState() }
            state = snap
            tick++
            val pos = snap.positionSeconds.toLong()
            val dur = snap.durationSeconds.toLong()
            val positionValid = earlyEndDetector.onPosition(snap.positionSeconds.toFloat(), snap.durationSeconds.toFloat())
            val endedEarly = settings.treatEarlyEndAsError &&
                snap.eofReached &&
                earlyEndDetector.endedEarly(snap.durationSeconds.toFloat())

            if (snap.fileLoaded && plannerChapters.isNotEmpty() && !isDraggingSeek) {
                val curSettings = appState.settingsStore.current
                val action = skipPlanner.onPosition(
                    episodeKey = currentEpisode.id,
                    position = snap.positionSeconds,
                    duration = snap.durationSeconds,
                    chapters = plannerChapters,
                    settings = ChapterSkipPlanner.Settings(
                        openingMode = curSettings.openingSkipMode,
                        endingMode = curSettings.endingSkipMode,
                        recapMode = curSettings.recapSkipMode,
                        countdownSeconds = curSettings.skipCountdownSec,
                        hasNextEpisode = nextEp != null,
                    ),
                )
                skipAction = action
                if (action is ChapterSkipPlanner.Action.SkipTo ||
                    action is ChapterSkipPlanner.Action.EndOfEpisode ||
                    action is ChapterSkipPlanner.Action.PlayNext
                ) {
                    executeSkipAction(action)
                    skipAction = ChapterSkipPlanner.Action.None
                }
            } else if (plannerChapters.isEmpty()) {
                skipAction = ChapterSkipPlanner.Action.None
            }

            if (tick % 2 == 0 && directStreamVideo == null && pos >= 2L && positionValid && !endedEarly) {
                val markPercent = settings.playerMarkSeenPercent.coerceIn(50, 100) / 100.0
                val finished = (dur > 0 && pos >= (dur * markPercent).toLong()) || snap.eofReached
                val currentStored = episodeItems[currentEpisode.id] ?: currentEpisode
                withContext(Dispatchers.IO) {
                    runCatching {
                        appState.db.updateEpisodeProgress(
                            episodeId = currentEpisode.id,
                            lastSecondSeen = pos,
                            totalSeconds = dur,
                            seen = finished || currentStored.seen,
                        )
                    }
                }
                if (finished && markedCompletedForEpId != currentEpisode.id) {
                    markedCompletedForEpId = currentEpisode.id
                    episodeItems[currentEpisode.id] = currentStored.copy(seen = true)
                    appState.syncTrackersAfterComplete(entry, currentEpisode.episodeNumber.toInt())
                    appState.onEpisodeCompleted(entry, currentStored, sortedEpisodes)
                }
            }

            if (endedEarly && videos.isNotEmpty()) {
                failedVideoIndices[selectedVideoIdx] = true
                val nextIdx = if (settings.hostersSwitchOnError) {
                    videos.indices.firstOrNull { it != selectedVideoIdx && failedVideoIndices[it] != true }
                } else {
                    null
                }
                if (nextIdx != null) {
                    selectedVideoIdx = nextIdx
                }
            }

            if (tick % 6 == 0) {
                val startEpoch = if (snap.isPlaying) (System.currentTimeMillis() / 1000L) - pos else null
                val endEpoch = if (snap.isPlaying && dur > pos) {
                    (System.currentTimeMillis() / 1000L) + (dur - pos)
                } else {
                    null
                }
                onWatchPresence?.invoke(
                    entry.effectiveTitle,
                    currentEpisode.name,
                    entry.effectiveCoverUrl,
                    startEpoch,
                    endEpoch,
                )
            }

            if (autoPlayNext && snap.eofReached && !endedEarly && nextEp != null && autoAdvancedForEpId != currentEpisode.id) {
                autoAdvancedForEpId = currentEpisode.id
                currentEpisode = nextEp
            }

            delay(500)
        }
    }

    val statusText = remember(
        engineReady,
        loadingVideos,
        state.loadingFile,
        state.isBuffering,
        videoError,
        engineInitError,
        strings.languageTag,
    ) {
        when {
            engineInitError != null -> "libmpv error"
            videoError != null -> strings.getOrDefault("player_hoster_failed", "Stream error")
            !engineReady -> "libmpv…"
            loadingVideos -> strings.getOrDefault("loading", "Loading…")
            state.loadingFile && !state.fileLoaded -> strings.getOrDefault("loading", "Loading…")
            state.isBuffering -> "Buffering…"
            else -> ""
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .onPointerEvent(PointerEventType.Move) { registerActivity() }
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { ev ->
                if (ev.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (ev.key) {
                    Key.Spacebar -> handleKey(KeyEvent.VK_SPACE)

                    Key.DirectionRight -> handleKey(KeyEvent.VK_RIGHT)

                    Key.DirectionLeft -> handleKey(KeyEvent.VK_LEFT)

                    Key.L -> handleKey(KeyEvent.VK_L)

                    Key.J -> handleKey(KeyEvent.VK_J)

                    Key.Period -> handleKey(KeyEvent.VK_PERIOD)

                    Key.Comma -> handleKey(KeyEvent.VK_COMMA)

                    Key.S -> handleKey(KeyEvent.VK_S)

                    Key.DirectionUp -> handleKey(KeyEvent.VK_UP)

                    Key.DirectionDown -> handleKey(KeyEvent.VK_DOWN)

                    Key.M -> handleKey(KeyEvent.VK_M)

                    Key.LeftBracket -> handleKey(KeyEvent.VK_OPEN_BRACKET)

                    Key.RightBracket -> handleKey(KeyEvent.VK_CLOSE_BRACKET)

                    Key.Backspace -> handleKey(KeyEvent.VK_BACK_SPACE)

                    Key.F -> handleKey(KeyEvent.VK_F)

                    Key.T -> handleKey(KeyEvent.VK_T)

                    Key.H -> handleKey(KeyEvent.VK_H)

                    Key.I -> handleKey(KeyEvent.VK_I)

                    Key.P -> handleKey(KeyEvent.VK_P)

                    Key.PageUp -> runTapAction(settings.playerMediaPrevAction)

                    Key.PageDown -> runTapAction(settings.playerMediaNextAction)

                    Key.G -> handleKey(KeyEvent.VK_G)

                    Key.K -> runTapAction(settings.playerMediaPlayPauseAction)

                    Key.F1 -> handleKey(KeyEvent.VK_F1)

                    Key.Slash -> {
                        if (ev.isShiftPressed) {
                            handleKey(KeyEvent.VK_SLASH, shiftDown = true)
                        } else {
                            return@onPreviewKeyEvent false
                        }
                    }

                    Key.Escape -> handleKey(KeyEvent.VK_ESCAPE)

                    else -> return@onPreviewKeyEvent false
                }
                true
            },
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar (strictly outside SwingPanel)
            val barEnter = if (settings.playerReduceMotion) EnterTransition.None else fadeIn()
            val barExit = if (settings.playerReduceMotion) ExitTransition.None else fadeOut()
            AnimatedVisibility(visible = !barsHidden, enter = barEnter, exit = barExit) {
                Surface(
                    color = Color(0xFF141418),
                    contentColor = Color.White,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        IconButton(onClick = { closePlayer() }) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringRes("action_close", "Back"),
                                tint = Color.White,
                            )
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { togglePanel(PlayerSidePanel.EPISODES) }
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = entry.effectiveTitle,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = buildString {
                                    append(currentEpisode.name)
                                    if (sleepRemainingSec > 0) {
                                        append("  ·  ")
                                        append(
                                            strings.getOrDefault(
                                                "timer_remaining",
                                                "%s remaining",
                                                formatDuration(sleepRemainingSec.toLong()),
                                            ),
                                        )
                                    }
                                },
                                fontSize = 13.sp,
                                fontStyle = FontStyle.Italic,
                                color = Color.White.copy(alpha = 0.6f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        // Rich non-overlapping OSD feedback pill inside top bar
                        osdMessage?.let { msg ->
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                shape = RoundedCornerShape(999.dp),
                            ) {
                                Text(
                                    text = msg,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                )
                            }
                        }

                        // Non-overlapping status badge inside top bar
                        if (statusText.isNotEmpty()) {
                            val isErr = engineInitError != null || videoError != null
                            Surface(
                                color = if (isErr) {
                                    MaterialTheme.colorScheme.errorContainer
                                } else {
                                    Color(0xFF2B2B36)
                                },
                                shape = RoundedCornerShape(999.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    if (!isErr) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(12.dp),
                                            strokeWidth = 1.5.dp,
                                            color = Color.White,
                                        )
                                    }
                                    Text(
                                        text = statusText,
                                        fontSize = 11.sp,
                                        color = if (isErr) {
                                            MaterialTheme.colorScheme.onErrorContainer
                                        } else {
                                            Color.White
                                        },
                                    )
                                }
                            }
                        }

                        // Android-style AutoPlay pill switch
                        Surface(
                            shape = CircleShape,
                            color = if (autoPlayNext) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                Color.Gray.copy(alpha = 0.55f)
                            },
                            modifier = Modifier
                                .size(width = 48.dp, height = 24.dp)
                                .clip(CircleShape)
                                .clickable {
                                    autoPlayNext = !autoPlayNext
                                    showOsd(
                                        if (autoPlayNext) {
                                            strings.getOrDefault("enable_auto_play", "Auto-play on")
                                        } else {
                                            strings.getOrDefault("disable_auto_play", "Auto-play off")
                                        },
                                    )
                                },
                        ) {
                            Box(
                                contentAlignment = if (autoPlayNext) Alignment.CenterEnd else Alignment.CenterStart,
                                modifier = Modifier.fillMaxSize().padding(horizontal = 2.dp),
                            ) {
                                Icon(
                                    imageVector = if (autoPlayNext) {
                                        Icons.Default.PlayCircle
                                    } else {
                                        Icons.Default.PauseCircle
                                    },
                                    contentDescription = stringRes("enable_auto_play", "Auto-play"),
                                    tint = if (autoPlayNext) {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        Color.White
                                    },
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }

                        if (videos.isNotEmpty() || videoError != null) {
                            IconButton(onClick = { togglePanel(PlayerSidePanel.SERVERS) }) {
                                Icon(
                                    Icons.Default.HighQuality,
                                    contentDescription = stringRes("player_sheets_qualities_title", "Qualities"),
                                    tint = if (activePanel == PlayerSidePanel.SERVERS) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        Color.White
                                    },
                                )
                            }
                        }

                        if (mergedChapters.isNotEmpty()) {
                            IconButton(onClick = { togglePanel(PlayerSidePanel.CHAPTERS) }) {
                                Icon(
                                    Icons.AutoMirrored.Filled.List,
                                    contentDescription = stringRes("player_sheets_chapters_title", "Chapters"),
                                    tint = if (activePanel == PlayerSidePanel.CHAPTERS) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        Color.White
                                    },
                                )
                            }
                        }

                        IconButton(onClick = { togglePanel(PlayerSidePanel.AUDIO) }) {
                            Icon(
                                Icons.Default.Audiotrack,
                                contentDescription = stringRes("pref_player_audio", "Audio"),
                                tint = if (activePanel == PlayerSidePanel.AUDIO) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    Color.White
                                },
                            )
                        }
                        IconButton(onClick = { togglePanel(PlayerSidePanel.SUBTITLES) }) {
                            Icon(
                                Icons.Default.Subtitles,
                                contentDescription = stringRes("pref_player_subtitle", "Subtitles"),
                                tint = if (activePanel == PlayerSidePanel.SUBTITLES) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    Color.White
                                },
                            )
                        }
                        IconButton(onClick = { captureScreenshotPreview(screenshotIncludeSubs) }) {
                            Icon(
                                Icons.Default.CameraAlt,
                                contentDescription = stringRes("desktop_screenshot_preview", "Screenshot"),
                                tint = if (activePanel == PlayerSidePanel.SCREENSHOT) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    Color.White
                                },
                            )
                        }
                        IconButton(
                            onClick = {
                                val next = appState.toggleAlwaysOnTop()
                                val stateLbl = if (next) {
                                    strings.getOrDefault("on", "ON")
                                } else {
                                    strings.getOrDefault("off", "OFF")
                                }
                                showOsd("${strings.getOrDefault("desktop_always_on_top", "Always on top")}: $stateLbl")
                            },
                        ) {
                            Icon(
                                Icons.Default.PictureInPictureAlt,
                                contentDescription = stringRes("desktop_always_on_top", "Always on top"),
                                tint = if (alwaysOnTop) MaterialTheme.colorScheme.primary else Color.White,
                            )
                        }
                        IconButton(
                            onClick = {
                                val v = activeVideo
                                if (v != null) {
                                    CastSessionManager.applySettings(settings)
                                    val queue = sortedEpisodes.map { ep ->
                                        CastQueueItem(
                                            id = "${entry.id}:${ep.id}",
                                            title = "${entry.effectiveTitle} - ${ep.name}",
                                            subtitle = if (ep.id == currentEpisode.id) v.videoTitle else "",
                                            episodeId = ep.id,
                                            entryId = entry.id,
                                            coverUrl = entry.customCoverPath ?: entry.thumbnailUrl,
                                            video = if (ep.id == currentEpisode.id) v else null,
                                            alternateVideos = if (ep.id == currentEpisode.id) videos else emptyList(),
                                        )
                                    }.filter { it.video != null }
                                    if (queue.isNotEmpty()) {
                                        CastSessionManager.enqueue(queue, replace = true)
                                    }
                                }
                                showCastDialog = true
                            },
                        ) {
                            Icon(
                                Icons.Default.Cast,
                                contentDescription = stringRes("desktop_cast_devices", "Cast / DLNA"),
                                tint = Color.White,
                            )
                        }
                        IconButton(onClick = { togglePanel(PlayerSidePanel.SHORTCUTS) }) {
                            Icon(
                                Icons.Default.Keyboard,
                                contentDescription = stringRes("desktop_shortcuts", "Shortcuts"),
                                tint = if (activePanel == PlayerSidePanel.SHORTCUTS) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    Color.White
                                },
                            )
                        }
                        IconButton(onClick = { togglePanel(PlayerSidePanel.MORE) }) {
                            Icon(
                                Icons.Default.MoreVert,
                                contentDescription = stringRes("player_sheets_more_title", "More"),
                                tint = if (activePanel == PlayerSidePanel.MORE) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    Color.White
                                },
                            )
                        }
                        IconButton(
                            onClick = {
                                runMpv { setPaused(true) }
                                appState.openVideoPicker(entry, currentEpisode, allEpisodes)
                            },
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = stringRes("pref_category_external_player", "External"),
                                tint = Color.White,
                            )
                        }
                        IconButton(onClick = { appState.setFullscreen(!isFullscreen) }) {
                            Icon(
                                if (isFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                                contentDescription = stringRes(
                                    if (isFullscreen) "desktop_exit_fullscreen" else "desktop_fullscreen",
                                    "Fullscreen",
                                ),
                                tint = Color.White,
                            )
                        }
                    }
                }
            }

            // Center Row: SwingPanel on left + DOCKED side panel on right (ZERO z-order overlap!)
            Row(modifier = Modifier.weight(1f).fillMaxWidth().background(Color.Black)) {
                Box(modifier = Modifier.weight(1f).fillMaxHeight().background(Color.Black)) {
                    if (engineInitError != null) {
                        Column(
                            modifier = Modifier.align(Alignment.Center).padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = engineInitError.orEmpty(),
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Button(onClick = { appState.openVideoPicker(entry, currentEpisode, allEpisodes) }) {
                                Text(stringRes("pref_category_external_player", "External player"))
                            }
                        }
                    } else {
                        SwingPanel(
                            factory = { videoCanvas },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }

                val panel = activePanel
                if (panel != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(
                            alpha = (settings.playerPanelOpacity.coerceIn(40, 100) / 100f),
                        ),
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        tonalElevation = 1.dp,
                        modifier = Modifier.width(370.dp).fillMaxHeight(),
                    ) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = panel.localizedTitle(strings),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                IconButton(onClick = { activePanel = null }) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = stringRes("action_close", "Close"),
                                        tint = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                LazyColumn(
                                    state = panelListState,
                                    modifier = Modifier.fillMaxSize().padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    when (panel) {
                                        PlayerSidePanel.SERVERS -> {
                                            if (videoError != null) {
                                                item {
                                                    Text(
                                                        videoError.orEmpty(),
                                                        color = MaterialTheme.colorScheme.error,
                                                        fontSize = 13.sp,
                                                    )
                                                }
                                            }
                                            item {
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    OutlinedButton(
                                                        onClick = {
                                                            failedVideoIndices.clear()
                                                            reloadNonce++
                                                        },
                                                    ) {
                                                        Icon(
                                                            Icons.Default.Refresh,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(16.dp),
                                                        )
                                                        Spacer(Modifier.width(4.dp))
                                                        Text(stringRes("action_webview_refresh", "Reload"))
                                                    }
                                                    OutlinedButton(
                                                        onClick = {
                                                            runMpv { setPaused(true) }
                                                            appState.openVideoPicker(entry, currentEpisode, allEpisodes)
                                                        },
                                                    ) {
                                                        Text(stringRes("pref_category_external_player", "External"))
                                                    }
                                                }
                                            }
                                            items(videos.indices.toList(), key = { "srv_$it" }) { idx ->
                                                val v = videos.getOrNull(idx) ?: return@items
                                                val failed = failedVideoIndices[idx] == true
                                                Surface(
                                                    color = if (idx == selectedVideoIdx) {
                                                        MaterialTheme.colorScheme.primaryContainer
                                                    } else {
                                                        MaterialTheme.colorScheme.surfaceContainer
                                                    },
                                                    shape = RoundedCornerShape(10.dp),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable {
                                                            failedVideoIndices.remove(idx)
                                                            videoError = null
                                                            selectedVideoIdx = idx
                                                        },
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(12.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    ) {
                                                        RadioButton(
                                                            selected = idx == selectedVideoIdx,
                                                            onClick = {
                                                                failedVideoIndices.remove(idx)
                                                                videoError = null
                                                                selectedVideoIdx = idx
                                                            },
                                                        )
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(
                                                                v.videoTitle.ifBlank { "Stream #${idx + 1}" },
                                                                fontWeight = if (idx == selectedVideoIdx) {
                                                                    FontWeight.Bold
                                                                } else {
                                                                    FontWeight.Normal
                                                                },
                                                                color = if (idx == selectedVideoIdx) {
                                                                    MaterialTheme.colorScheme.onPrimaryContainer
                                                                } else {
                                                                    MaterialTheme.colorScheme.onSurface
                                                                },
                                                            )
                                                            if (failed) {
                                                                Text(
                                                                    stringRes("player_hoster_failed", "Failed"),
                                                                    fontSize = 11.sp,
                                                                    color = MaterialTheme.colorScheme.error,
                                                                )
                                                            }
                                                        }
                                                        if (entry.sourceId != 0L && v.videoTitle.isNotBlank()) {
                                                            IconButton(
                                                                onClick = {
                                                                    val keyName = v.videoTitle
                                                                        .substringBefore(" - ")
                                                                        .substringBefore(" (")
                                                                        .trim()
                                                                    val existing = settings
                                                                        .sourceHosterPriorities[entry.sourceId]
                                                                        .orEmpty()
                                                                        .filterNot {
                                                                            it.equals(keyName, ignoreCase = true)
                                                                        }
                                                                    val updated = listOf(keyName) + existing
                                                                    appState.settingsStore.update {
                                                                        it.copy(
                                                                            sourceHosterPriorities =
                                                                            it.sourceHosterPriorities +
                                                                                (entry.sourceId to updated),
                                                                        )
                                                                    }
                                                                    showOsd("#1: $keyName")
                                                                },
                                                            ) {
                                                                Icon(
                                                                    Icons.Default.KeyboardArrowUp,
                                                                    contentDescription = "Pin first",
                                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        PlayerSidePanel.EPISODES -> {
                                            items(sortedEpisodes, key = { it.id }) { baseEp ->
                                                val ep = episodeItems[baseEp.id] ?: baseEp
                                                val isCurrent = ep.id == currentEpisode.id
                                                val isDownloaded = ep.id in downloadedEpisodeIds
                                                Surface(
                                                    color = if (isCurrent) {
                                                        MaterialTheme.colorScheme.primaryContainer
                                                    } else {
                                                        MaterialTheme.colorScheme.surfaceContainer
                                                    },
                                                    shape = RoundedCornerShape(10.dp),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable { currentEpisode = ep },
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(
                                                            horizontal = 10.dp,
                                                            vertical = 8.dp,
                                                        ),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                    ) {
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            val baseColor = if (isCurrent) {
                                                                MaterialTheme.colorScheme.onPrimaryContainer
                                                            } else {
                                                                MaterialTheme.colorScheme.onSurface
                                                            }
                                                            Text(
                                                                ep.name,
                                                                fontWeight = if (isCurrent) {
                                                                    FontWeight.Bold
                                                                } else {
                                                                    FontWeight.Normal
                                                                },
                                                                color = if (ep.seen) {
                                                                    baseColor.copy(alpha = 0.6f)
                                                                } else {
                                                                    baseColor
                                                                },
                                                                maxLines = 2,
                                                                overflow = TextOverflow.Ellipsis,
                                                            )
                                                            Row(
                                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                            ) {
                                                                if (isDownloaded) {
                                                                    Icon(
                                                                        Icons.Default.DownloadDone,
                                                                        contentDescription = stringRes(
                                                                            "label_downloaded",
                                                                            "Downloaded",
                                                                        ),
                                                                        tint = MaterialTheme.colorScheme.primary,
                                                                        modifier = Modifier.size(14.dp),
                                                                    )
                                                                    Text(
                                                                        stringRes("label_downloaded", "Downloaded"),
                                                                        fontSize = 11.sp,
                                                                        color = MaterialTheme.colorScheme.primary,
                                                                    )
                                                                }
                                                                if (ep.fillermark) {
                                                                    Text(
                                                                        "Filler",
                                                                        fontSize = 11.sp,
                                                                        color = MaterialTheme.colorScheme.tertiary,
                                                                    )
                                                                }
                                                            }
                                                        }
                                                        IconButton(
                                                            onClick = {
                                                                val next = !ep.bookmark
                                                                appState.db.setEpisodeBookmark(ep.id, next)
                                                                episodeItems[ep.id] = ep.copy(bookmark = next)
                                                            },
                                                        ) {
                                                            Icon(
                                                                if (ep.bookmark) {
                                                                    Icons.Default.Bookmark
                                                                } else {
                                                                    Icons.Default.BookmarkBorder
                                                                },
                                                                contentDescription = stringRes(
                                                                    "action_bookmark",
                                                                    "Bookmark",
                                                                ),
                                                                tint = if (ep.bookmark) {
                                                                    MaterialTheme.colorScheme.primary
                                                                } else {
                                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                                },
                                                            )
                                                        }
                                                        IconButton(
                                                            onClick = {
                                                                val next = !ep.fillermark
                                                                appState.db.setEpisodeFillermark(ep.id, next)
                                                                episodeItems[ep.id] = ep.copy(fillermark = next)
                                                            },
                                                        ) {
                                                            Icon(
                                                                Icons.AutoMirrored.Filled.Label,
                                                                contentDescription = "Filler",
                                                                tint = if (ep.fillermark) {
                                                                    MaterialTheme.colorScheme.tertiary
                                                                } else {
                                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                                },
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        PlayerSidePanel.CHAPTERS -> {
                                            items(mergedChapters, key = { it.key }) { ch ->
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(MaterialTheme.colorScheme.surfaceContainer)
                                                        .clickable {
                                                            runMpv { seekAbsolute(ch.startSeconds) }
                                                            showOsd(ch.title)
                                                        }
                                                        .padding(12.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            ch.title,
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                        if (ch.isSkipSegment) {
                                                            Text(
                                                                ch.localizedKind(strings),
                                                                fontSize = 11.sp,
                                                                color = MaterialTheme.colorScheme.tertiary,
                                                            )
                                                        }
                                                    }
                                                    Text(
                                                        formatDuration(ch.startSeconds.toLong()),
                                                        fontSize = 12.sp,
                                                        color = MaterialTheme.colorScheme.primary,
                                                    )
                                                }
                                            }
                                            item {
                                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                                Spacer(Modifier.height(6.dp))
                                                SkipModeSelectorRow(
                                                    label = stringRes("desktop_skip_opening", "Opening skip mode"),
                                                    selected = settings.openingSkipMode,
                                                    options = listOf(
                                                        SkipMode.OFF,
                                                        SkipMode.BUTTON,
                                                        SkipMode.COUNTDOWN,
                                                        SkipMode.AUTO,
                                                    ),
                                                    onSelect = { m ->
                                                        appState.settingsStore.update { it.copy(openingSkipMode = m) }
                                                    },
                                                )
                                                Spacer(Modifier.height(6.dp))
                                                SkipModeSelectorRow(
                                                    label = stringRes("desktop_skip_ending", "Ending skip mode"),
                                                    selected = settings.endingSkipMode,
                                                    options = SkipMode.entries,
                                                    onSelect = { m ->
                                                        appState.settingsStore.update { it.copy(endingSkipMode = m) }
                                                    },
                                                )
                                                Spacer(Modifier.height(6.dp))
                                                SkipModeSelectorRow(
                                                    label = stringRes("desktop_skip_recap", "Recap skip mode"),
                                                    selected = settings.recapSkipMode,
                                                    options = listOf(
                                                        SkipMode.OFF,
                                                        SkipMode.BUTTON,
                                                        SkipMode.COUNTDOWN,
                                                        SkipMode.AUTO,
                                                    ),
                                                    onSelect = { m ->
                                                        appState.settingsStore.update { it.copy(recapSkipMode = m) }
                                                    },
                                                )
                                            }
                                        }

                                        PlayerSidePanel.AUDIO -> {
                                            item {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Text(
                                                        stringRes("pref_player_audio", "Audio"),
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                    )
                                                    if (settings.rememberedAudioTracks.containsKey(entry.id)) {
                                                        TextButton(
                                                            onClick = {
                                                                appState.settingsStore.update {
                                                                    it.copy(
                                                                        rememberedAudioTracks =
                                                                        it.rememberedAudioTracks - entry.id,
                                                                    )
                                                                }
                                                            },
                                                        ) {
                                                            Text(stringRes("action_reset", "Reset"))
                                                        }
                                                    }
                                                }
                                            }
                                            items(state.audioTracks, key = { "aud_${it.id}" }) { tr ->
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(
                                                            if (tr.selected) {
                                                                MaterialTheme.colorScheme.primaryContainer
                                                            } else {
                                                                MaterialTheme.colorScheme.surfaceContainer
                                                            },
                                                        )
                                                        .clickable {
                                                            runMpv { selectAudioTrack(tr.id) }
                                                            showOsd(tr.displayLabel)
                                                            if (directStreamVideo == null) {
                                                                val enc = RememberedTrack.of(tr).encode()
                                                                appState.settingsStore.update {
                                                                    it.copy(
                                                                        rememberedAudioTracks =
                                                                        it.rememberedAudioTracks + (entry.id to enc),
                                                                    )
                                                                }
                                                            }
                                                        }
                                                        .padding(10.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    RadioButton(
                                                        selected = tr.selected,
                                                        onClick = {
                                                            runMpv { selectAudioTrack(tr.id) }
                                                            showOsd(tr.displayLabel)
                                                            if (directStreamVideo == null) {
                                                                val enc = RememberedTrack.of(tr).encode()
                                                                appState.settingsStore.update {
                                                                    it.copy(
                                                                        rememberedAudioTracks =
                                                                        it.rememberedAudioTracks + (entry.id to enc),
                                                                    )
                                                                }
                                                            }
                                                        },
                                                    )
                                                    Text(
                                                        tr.displayLabel,
                                                        color = if (tr.selected) {
                                                            MaterialTheme.colorScheme.onPrimaryContainer
                                                        } else {
                                                            MaterialTheme.colorScheme.onSurface
                                                        },
                                                    )
                                                }
                                            }
                                            item {
                                                OutlinedButton(
                                                    onClick = {
                                                        pickFileAsync(
                                                            strings.getOrDefault(
                                                                "player_sheets_add_ext_audio",
                                                                "Add external audio",
                                                            ),
                                                            listOf("mp3", "aac", "mka", "flac", "ogg", "opus", "wav"),
                                                        ) { f ->
                                                            if (f != null) {
                                                                runMpv { addAudioFile(f.absolutePath) }
                                                                showOsd(f.name)
                                                            }
                                                        }
                                                    },
                                                ) {
                                                    Icon(Icons.Default.Add, contentDescription = null)
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(stringRes("player_sheets_add_ext_audio", "Add external audio"))
                                                }
                                            }
                                            item {
                                                val maxVol = settings.playerVolumeMax.coerceIn(100, 300)
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Text(
                                                        "${stringRes("pref_player_audio", "Volume")}: " +
                                                            "${state.volume}%",
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                    )
                                                    if (state.volume != 100) {
                                                        TextButton(onClick = { adjustVolumeWithOsd(100) }) {
                                                            Text("100%")
                                                        }
                                                    }
                                                }
                                                Slider(
                                                    value = state.volume.toFloat().coerceIn(0f, maxVol.toFloat()),
                                                    onValueChange = { adjustVolumeWithOsd(it.toInt()) },
                                                    valueRange = 0f..maxVol.toFloat(),
                                                )
                                            }
                                            item {
                                                Text(
                                                    "${stringRes("player_sheets_audio_delay_title", "Audio delay")}: " +
                                                        "$audioDelayMs ms",
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                )
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    OutlinedButton(
                                                        onClick = {
                                                            audioDelayMs -= 50
                                                            runMpv { setAudioDelayMs(audioDelayMs) }
                                                            showOsd("Audio ${audioDelayMs}ms")
                                                        },
                                                    ) { Text("-50ms") }
                                                    OutlinedButton(
                                                        onClick = {
                                                            audioDelayMs = 0
                                                            runMpv { setAudioDelayMs(0) }
                                                            showOsd("Audio 0ms")
                                                        },
                                                    ) { Text("0ms") }
                                                    OutlinedButton(
                                                        onClick = {
                                                            audioDelayMs += 50
                                                            runMpv { setAudioDelayMs(audioDelayMs) }
                                                            showOsd("Audio +${audioDelayMs}ms")
                                                        },
                                                    ) { Text("+50ms") }
                                                }
                                            }
                                            item {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Text(
                                                        stringRes(
                                                            "pref_player_audio_pitch_correction",
                                                            "Audio pitch correction",
                                                        ),
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        modifier = Modifier.weight(1f),
                                                    )
                                                    Switch(
                                                        checked = audioPitchCorrection,
                                                        onCheckedChange = {
                                                            audioPitchCorrection = it
                                                            runMpv { setAudioPitchCorrection(it) }
                                                        },
                                                    )
                                                }
                                            }
                                            item {
                                                Text(
                                                    stringRes("pref_audio_channels", "Audio channels"),
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                )
                                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    AUDIO_CHANNEL_OPTIONS.forEach { ch ->
                                                        FilterChip(
                                                            selected = audioChannels == ch,
                                                            onClick = {
                                                                audioChannels = ch
                                                                runMpv { setAudioChannels(ch) }
                                                            },
                                                            label = { Text(ch) },
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        PlayerSidePanel.SUBTITLES -> {
                                            item {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    OutlinedButton(
                                                        onClick = {
                                                            runMpv { selectSubtitleTrack(0) }
                                                            val subLbl = strings.getOrDefault(
                                                                "pref_player_subtitle",
                                                                "Sub",
                                                            )
                                                            val offLbl = strings.getOrDefault(
                                                                "player_sheets_tracks_off",
                                                                "Off",
                                                            )
                                                            showOsd("$subLbl: $offLbl")
                                                            if (directStreamVideo == null) {
                                                                val enc = RememberedTrack.OFF.encode()
                                                                appState.settingsStore.update {
                                                                    it.copy(
                                                                        rememberedSubTracks =
                                                                        it.rememberedSubTracks + (entry.id to enc),
                                                                    )
                                                                }
                                                            }
                                                        },
                                                    ) {
                                                        Text(stringRes("player_sheets_tracks_off", "Off") + " #1")
                                                    }
                                                    OutlinedButton(
                                                        onClick = {
                                                            pickFileAsync(
                                                                strings.getOrDefault(
                                                                    "player_sheets_add_ext_sub",
                                                                    "Add external subtitles",
                                                                ),
                                                                listOf("ass", "ssa", "srt", "vtt", "sub"),
                                                            ) { f ->
                                                                if (f != null) {
                                                                    runMpv { addSubtitleFile(f.absolutePath) }
                                                                    showOsd(f.name)
                                                                }
                                                            }
                                                        },
                                                    ) { Text(stringRes("action_add", "Add")) }
                                                }
                                            }
                                            items(state.subtitleTracks, key = { "sub_${it.id}" }) { tr ->
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(MaterialTheme.colorScheme.surfaceContainer)
                                                        .padding(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                ) {
                                                    Text(
                                                        tr.displayLabel,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        modifier = Modifier.weight(1f),
                                                        fontSize = 13.sp,
                                                    )
                                                    FilterChip(
                                                        selected = tr.selected,
                                                        onClick = {
                                                            val nextId = if (tr.selected) 0 else tr.id
                                                            runMpv { selectSubtitleTrack(nextId) }
                                                            showOsd(
                                                                if (nextId == 0) {
                                                                    strings.getOrDefault(
                                                                        "player_sheets_tracks_off",
                                                                        "Off",
                                                                    )
                                                                } else {
                                                                    tr.displayLabel
                                                                },
                                                            )
                                                            if (directStreamVideo == null) {
                                                                val enc = if (nextId == 0) {
                                                                    RememberedTrack.OFF.encode()
                                                                } else {
                                                                    RememberedTrack.of(tr).encode()
                                                                }
                                                                appState.settingsStore.update {
                                                                    it.copy(
                                                                        rememberedSubTracks =
                                                                        it.rememberedSubTracks + (entry.id to enc),
                                                                    )
                                                                }
                                                            }
                                                        },
                                                        label = { Text("#1", fontSize = 11.sp) },
                                                    )
                                                    FilterChip(
                                                        selected = state.secondarySubId == tr.id,
                                                        onClick = {
                                                            val next = if (state.secondarySubId == tr.id) 0 else tr.id
                                                            runMpv { selectSecondarySubtitleTrack(next) }
                                                        },
                                                        label = { Text("#2", fontSize = 11.sp) },
                                                    )
                                                }
                                            }
                                            item {
                                                val delayTitle = stringRes(
                                                    "player_sheets_sub_delay_title",
                                                    "Subtitle delay",
                                                )
                                                Text(
                                                    "$delayTitle: $subDelayMs ms",
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                )
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    OutlinedButton(
                                                        onClick = {
                                                            subDelayMs -= 50
                                                            runMpv { setSubDelayMs(subDelayMs) }
                                                            showOsd("Sub ${subDelayMs}ms")
                                                        },
                                                    ) { Text("-50ms") }
                                                    OutlinedButton(
                                                        onClick = {
                                                            subDelayMs = 0
                                                            runMpv { setSubDelayMs(0) }
                                                            showOsd("Sub 0ms")
                                                        },
                                                    ) { Text("0ms") }
                                                    OutlinedButton(
                                                        onClick = {
                                                            subDelayMs += 50
                                                            runMpv { setSubDelayMs(subDelayMs) }
                                                            showOsd("Sub +${subDelayMs}ms")
                                                        },
                                                    ) { Text("+50ms") }
                                                }
                                            }
                                            item {
                                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                                Spacer(Modifier.height(6.dp))
                                                SubtitleStyleSection(
                                                    subStyle = subStyle,
                                                    subFont = subFont,
                                                    subMarginY = subMarginY,
                                                    onChange = { updateSubStyle(it) },
                                                    onFontChange = { font ->
                                                        subFont = font
                                                        runMpv { setSubtitleFont(font) }
                                                        appState.settingsStore.update {
                                                            it.copy(playerSubFont = font)
                                                        }
                                                    },
                                                    onMarginYChange = { margin ->
                                                        subMarginY = margin
                                                        runMpv { setSubtitleMarginY(margin) }
                                                        appState.settingsStore.update {
                                                            it.copy(playerSubMarginY = margin)
                                                        }
                                                    },
                                                )
                                            }
                                        }

                                        PlayerSidePanel.SPEED -> {
                                            item {
                                                Text(
                                                    "${stringRes("player_sheets_speed_slider_label", "Speed")}: " +
                                                        "${String.format(Locale.US, "%.2f", state.speed)}x",
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    fontWeight = FontWeight.Bold,
                                                )
                                                Slider(
                                                    value = state.speed.toFloat().coerceIn(0.25f, 3.0f),
                                                    onValueChange = { adjustSpeedWithOsd(it.toDouble()) },
                                                    valueRange = 0.25f..3.0f,
                                                )
                                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    SPEED_OPTIONS.forEach { sp ->
                                                        FilterChip(
                                                            selected = abs(state.speed - sp) < 0.02,
                                                            onClick = { adjustSpeedWithOsd(sp) },
                                                            label = { Text("${sp}x") },
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        PlayerSidePanel.SCREENSHOT -> {
                                            item {
                                                if (screenshotCapturing) {
                                                    Box(
                                                        modifier = Modifier.fillMaxWidth().height(180.dp),
                                                        contentAlignment = Alignment.Center,
                                                    ) {
                                                        CircularProgressIndicator()
                                                    }
                                                } else if (screenshotPreviewBitmap != null) {
                                                    Image(
                                                        bitmap = screenshotPreviewBitmap!!,
                                                        contentDescription = stringRes(
                                                            "desktop_screenshot_preview",
                                                            "Screenshot preview",
                                                        ),
                                                        contentScale = ContentScale.Fit,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .aspectRatio(16f / 9f)
                                                            .clip(RoundedCornerShape(10.dp))
                                                            .background(Color.Black),
                                                    )
                                                }
                                                Spacer(Modifier.height(8.dp))
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Text(
                                                        stringRes("desktop_include_subtitles", "Include subtitles"),
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                    )
                                                    Switch(
                                                        checked = screenshotIncludeSubs,
                                                        onCheckedChange = { next ->
                                                            screenshotIncludeSubs = next
                                                            captureScreenshotPreview(next)
                                                        },
                                                    )
                                                }
                                                Spacer(Modifier.height(8.dp))
                                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    Button(
                                                        onClick = { savePreviewScreenshot(useDialog = false) },
                                                        enabled = screenshotPreviewFile != null,
                                                        modifier = Modifier.fillMaxWidth(),
                                                    ) {
                                                        Icon(
                                                            Icons.Default.Save,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(18.dp),
                                                        )
                                                        Spacer(Modifier.width(8.dp))
                                                        Text(stringRes("desktop_save_image", "Save image"))
                                                    }
                                                    OutlinedButton(
                                                        onClick = { savePreviewScreenshot(useDialog = true) },
                                                        enabled = screenshotPreviewFile != null,
                                                        modifier = Modifier.fillMaxWidth(),
                                                    ) {
                                                        Icon(
                                                            Icons.Default.Save,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(18.dp),
                                                        )
                                                        Spacer(Modifier.width(8.dp))
                                                        Text("${stringRes("action_save", "Save")}…")
                                                    }
                                                    OutlinedButton(
                                                        onClick = { copyPreviewScreenshotToClipboard() },
                                                        enabled = screenshotPreviewFile != null,
                                                        modifier = Modifier.fillMaxWidth(),
                                                    ) {
                                                        Icon(
                                                            Icons.Default.ContentCopy,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(18.dp),
                                                        )
                                                        Spacer(Modifier.width(8.dp))
                                                        Text(stringRes("desktop_copy_image", "Copy image"))
                                                    }
                                                    if (directStreamVideo == null) {
                                                        OutlinedButton(
                                                            onClick = {
                                                                applyPreviewScreenshotAsArt(asBackground = false)
                                                            },
                                                            enabled = screenshotPreviewFile != null,
                                                            modifier = Modifier.fillMaxWidth(),
                                                        ) {
                                                            Icon(
                                                                Icons.Default.Image,
                                                                contentDescription = null,
                                                                modifier = Modifier.size(18.dp),
                                                            )
                                                            Spacer(Modifier.width(8.dp))
                                                            Text(stringRes("desktop_set_as_cover", "Set as cover"))
                                                        }
                                                        OutlinedButton(
                                                            onClick = {
                                                                applyPreviewScreenshotAsArt(asBackground = true)
                                                            },
                                                            enabled = screenshotPreviewFile != null,
                                                            modifier = Modifier.fillMaxWidth(),
                                                        ) {
                                                            Icon(
                                                                Icons.Default.Wallpaper,
                                                                contentDescription = null,
                                                                modifier = Modifier.size(18.dp),
                                                            )
                                                            Spacer(Modifier.width(8.dp))
                                                            Text(
                                                                stringRes(
                                                                    "set_as_background",
                                                                    "Set as background",
                                                                ),
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        PlayerSidePanel.SHORTCUTS -> {
                                            val shortcuts = buildPlayerShortcutsList(strings)
                                            items(shortcuts, key = { it.first }) { (keys, desc) ->
                                                ShortcutRowItem(keys = keys, description = desc)
                                            }
                                        }

                                        PlayerSidePanel.MORE -> {
                                            item {
                                                Text(
                                                    stringRes("video_fit_screen", "Aspect ratio"),
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                )
                                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    PlayerAspectMode.entries.forEach { mode ->
                                                        FilterChip(
                                                            selected = state.aspectMode == mode &&
                                                                customAspectRatio == "no",
                                                            onClick = {
                                                                customAspectRatio = "no"
                                                                runMpv { applyAspectMode(mode) }
                                                                showOsd(mode.localizedLabel(strings))
                                                            },
                                                            label = { Text(mode.localizedLabel()) },
                                                        )
                                                    }
                                                }
                                                Spacer(Modifier.height(6.dp))
                                                Text(
                                                    stringRes("desktop_custom_aspect", "Custom aspect"),
                                                    fontSize = 12.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    CUSTOM_ASPECT_OPTIONS.forEach { ratio ->
                                                        FilterChip(
                                                            selected = customAspectRatio == ratio,
                                                            onClick = {
                                                                customAspectRatio = ratio
                                                                runMpv { setCustomAspectOverride(ratio) }
                                                                showOsd(
                                                                    if (ratio == "no") {
                                                                        strings.getOrDefault("label_default", "Auto")
                                                                    } else {
                                                                        ratio
                                                                    },
                                                                )
                                                            },
                                                            label = {
                                                                Text(
                                                                    if (ratio == "no") {
                                                                        stringRes("label_default", "Auto")
                                                                    } else {
                                                                        ratio
                                                                    },
                                                                )
                                                            },
                                                        )
                                                    }
                                                }
                                            }
                                            item {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Text(
                                                        "${stringRes("desktop_video_zoom", "Video zoom")}: " +
                                                            String.format(Locale.US, "%.2f", videoZoom),
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                    )
                                                    if (abs(videoZoom) > 0.01) {
                                                        TextButton(
                                                            onClick = {
                                                                videoZoom = 0.0
                                                                runMpv { setVideoZoom(0.0) }
                                                                showOsd(
                                                                    "${strings.getOrDefault("desktop_video_zoom", "Zoom")}: 0.00",
                                                                )
                                                            },
                                                        ) { Text(stringRes("action_reset", "Reset")) }
                                                    }
                                                }
                                                Slider(
                                                    value = videoZoom.toFloat().coerceIn(-0.5f, 1.5f),
                                                    onValueChange = { v ->
                                                        val rounded = kotlin.math.round(v * 20.0) / 20.0
                                                        videoZoom = rounded
                                                        runMpv { setVideoZoom(rounded) }
                                                    },
                                                    valueRange = -0.5f..1.5f,
                                                )
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Text(
                                                        "${stringRes("desktop_video_panscan", "Pan & scan")}: " +
                                                            "${(panScan * 100).toInt()}%",
                                                        fontSize = 12.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                    if (panScan > 0.01) {
                                                        TextButton(
                                                            onClick = {
                                                                panScan = 0.0
                                                                runMpv { setPanScan(0.0) }
                                                            },
                                                        ) { Text(stringRes("action_reset", "Reset")) }
                                                    }
                                                }
                                                Slider(
                                                    value = panScan.toFloat().coerceIn(0f, 1f),
                                                    onValueChange = { v ->
                                                        panScan = v.toDouble()
                                                        runMpv { setPanScan(v.toDouble()) }
                                                    },
                                                    valueRange = 0f..1f,
                                                )
                                            }
                                            item {
                                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                                Spacer(Modifier.height(6.dp))
                                                Text(
                                                    stringRes("desktop_ab_loop", "A-B Loop"),
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                )
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    OutlinedButton(
                                                        onClick = {
                                                            val pos = state.positionSeconds.coerceAtLeast(0.0)
                                                            abLoopA = pos
                                                            runMpv { setAbLoopA(pos) }
                                                            showOsd(
                                                                "${strings.getOrDefault("desktop_ab_loop_set_a", "A")}: " +
                                                                    formatDuration(pos.toLong()),
                                                            )
                                                        },
                                                        modifier = Modifier.weight(1f),
                                                    ) {
                                                        Text(
                                                            abLoopA?.let { "A ${formatDuration(it.toLong())}" }
                                                                ?: stringRes("desktop_ab_loop_set_a", "Set A"),
                                                            fontSize = 11.sp,
                                                        )
                                                    }
                                                    OutlinedButton(
                                                        onClick = {
                                                            val pos = state.positionSeconds.coerceAtLeast(0.0)
                                                            abLoopB = pos
                                                            runMpv { setAbLoopB(pos) }
                                                            showOsd(
                                                                "${strings.getOrDefault("desktop_ab_loop_set_b", "B")}: " +
                                                                    formatDuration(pos.toLong()),
                                                            )
                                                        },
                                                        modifier = Modifier.weight(1f),
                                                    ) {
                                                        Text(
                                                            abLoopB?.let { "B ${formatDuration(it.toLong())}" }
                                                                ?: stringRes("desktop_ab_loop_set_b", "Set B"),
                                                            fontSize = 11.sp,
                                                        )
                                                    }
                                                    OutlinedButton(
                                                        onClick = {
                                                            abLoopA = null
                                                            abLoopB = null
                                                            runMpv { clearAbLoop() }
                                                        },
                                                        enabled = abLoopA != null || abLoopB != null,
                                                    ) {
                                                        Icon(
                                                            Icons.Default.Repeat,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(14.dp),
                                                        )
                                                        Spacer(Modifier.width(4.dp))
                                                        Text(stringRes("desktop_ab_loop_clear", "Off"), fontSize = 11.sp)
                                                    }
                                                }
                                            }
                                            item {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Text(
                                                        stringRes("pref_deinterlace", "Deinterlace"),
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        modifier = Modifier.weight(1f),
                                                    )
                                                    Switch(
                                                        checked = deinterlaceEnabled,
                                                        onCheckedChange = { enabled ->
                                                            deinterlaceEnabled = enabled
                                                            runMpv { setDeinterlace(enabled) }
                                                            appState.settingsStore.update {
                                                                it.copy(playerDeinterlace = enabled)
                                                            }
                                                        },
                                                    )
                                                }
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Text(
                                                        stringRes(
                                                            "pref_interpolation",
                                                            "Smooth motion (Interpolation)",
                                                        ),
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        modifier = Modifier.weight(1f),
                                                    )
                                                    Switch(
                                                        checked = interpolationEnabled,
                                                        onCheckedChange = { enabled ->
                                                            interpolationEnabled = enabled
                                                            runMpv { setInterpolation(enabled) }
                                                            appState.settingsStore.update {
                                                                it.copy(playerInterpolation = enabled)
                                                            }
                                                        },
                                                    )
                                                }
                                            }
                                            item {
                                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                                Spacer(Modifier.height(6.dp))
                                                Text(
                                                    stringRes("desktop_cast_lan_url", "Cast / LAN URL"),
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                )
                                                val relayUrl = lanRelayUrl
                                                if (relayUrl == null) {
                                                    Button(
                                                        onClick = {
                                                            val target = activeVideo ?: return@Button
                                                            scope.launch {
                                                                lanRelayError = null
                                                                val res = withContext(Dispatchers.IO) {
                                                                    lanRelay.start(target)
                                                                }
                                                                res.onSuccess { url ->
                                                                    lanRelayUrl = url
                                                                    showOsd(
                                                                        "${strings.getOrDefault("desktop_cast_lan_url", "LAN Cast")}: " +
                                                                            strings.getOrDefault("on", "ON"),
                                                                    )
                                                                }.onFailure { err ->
                                                                    lanRelayError = err.message ?: "Relay error"
                                                                }
                                                            }
                                                        },
                                                        enabled = activeVideo != null,
                                                        modifier = Modifier.fillMaxWidth(),
                                                    ) {
                                                        Icon(
                                                            Icons.Default.Cast,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(16.dp),
                                                        )
                                                        Spacer(Modifier.width(6.dp))
                                                        Text(stringRes("desktop_cast_lan_url", "Cast / LAN URL"))
                                                    }
                                                } else {
                                                    Surface(
                                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                        shape = RoundedCornerShape(8.dp),
                                                        modifier = Modifier.fillMaxWidth(),
                                                    ) {
                                                        Text(
                                                            text = relayUrl,
                                                            fontFamily = FontFamily.Monospace,
                                                            fontSize = 11.sp,
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                            modifier = Modifier.padding(10.dp),
                                                        )
                                                    }
                                                    Spacer(Modifier.height(6.dp))
                                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                        OutlinedButton(
                                                            onClick = {
                                                                runCatching {
                                                                    Toolkit.getDefaultToolkit()
                                                                        .systemClipboard
                                                                        .setContents(StringSelection(relayUrl), null)
                                                                }
                                                                val copied = strings.getOrDefault(
                                                                    "action_copy_link",
                                                                    "Copied",
                                                                )
                                                                appState.showMessage(copied)
                                                                showOsd(copied)
                                                            },
                                                            modifier = Modifier.weight(1f),
                                                        ) {
                                                            Icon(
                                                                Icons.Default.ContentCopy,
                                                                contentDescription = null,
                                                                modifier = Modifier.size(15.dp),
                                                            )
                                                            Spacer(Modifier.width(4.dp))
                                                            Text(stringRes("copy", "Copy"))
                                                        }
                                                        OutlinedButton(
                                                            onClick = {
                                                                scope.launch(Dispatchers.IO) {
                                                                    runCatching { lanRelay.stop() }
                                                                }
                                                                lanRelayUrl = null
                                                                showOsd(
                                                                    "${strings.getOrDefault("desktop_cast_lan_url", "LAN Cast")}: " +
                                                                        strings.getOrDefault("off", "OFF"),
                                                                )
                                                            },
                                                            modifier = Modifier.weight(1f),
                                                        ) {
                                                            Icon(
                                                                Icons.Default.Stop,
                                                                contentDescription = null,
                                                                modifier = Modifier.size(15.dp),
                                                            )
                                                            Spacer(Modifier.width(4.dp))
                                                            Text(stringRes("action_stop", "Stop"))
                                                        }
                                                    }
                                                }
                                                lanRelayError?.let { err ->
                                                    Text(
                                                        err,
                                                        color = MaterialTheme.colorScheme.error,
                                                        fontSize = 11.sp,
                                                    )
                                                }
                                            }
                                            item {
                                                Text(
                                                    stringRes("pref_player_decoder", "Decoder"),
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                )
                                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    DecoderMode.entries.forEach { dec ->
                                                        FilterChip(
                                                            selected = state.hwDec == dec,
                                                            onClick = { runMpv { applyDecoderMode(dec) } },
                                                            label = { Text(dec.localizedLabel()) },
                                                        )
                                                    }
                                                }
                                            }
                                            item {
                                                Text(
                                                    stringRes("desktop_debanding", "Debanding"),
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                )
                                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    DebandMode.entries.forEach { deb ->
                                                        FilterChip(
                                                            selected = state.debandMode == deb,
                                                            onClick = { runMpv { applyDebandMode(deb) } },
                                                            label = { Text(deb.localizedLabel()) },
                                                        )
                                                    }
                                                }
                                            }
                                            if (customButtons.isNotEmpty()) {
                                                item {
                                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                                    Spacer(Modifier.height(6.dp))
                                                    Text(
                                                        stringRes(
                                                            "player_sheets_custom_buttons_title",
                                                            "Custom buttons",
                                                        ),
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                    )
                                                    CustomButtonsFlowRow(
                                                        buttons = customButtons,
                                                        onRunCommands = { script ->
                                                            runMpv {
                                                                script.lineSequence()
                                                                    .map { it.trim() }
                                                                    .filter { it.isNotEmpty() && !it.startsWith("#") }
                                                                    .forEach { executeCommandString(it) }
                                                            }
                                                        },
                                                    )
                                                }
                                            }
                                            item {
                                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                                Spacer(Modifier.height(6.dp))
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Text(
                                                        stringRes("player_sheets_filters_title", "Filters"),
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                    )
                                                    TextButton(
                                                        onClick = {
                                                            val reset = VideoFilterSettings()
                                                            videoFilters = reset
                                                            runMpv { applyVideoFilters(reset) }
                                                        },
                                                    ) { Text(stringRes("action_reset", "Reset")) }
                                                }
                                                FilterSlider(
                                                    stringRes("player_sheets_filters_brightness", "Brightness"),
                                                    videoFilters.brightness,
                                                ) { v ->
                                                    lastSavedBrightness = v
                                                    val next = videoFilters.copy(brightness = v)
                                                    videoFilters = next
                                                    runMpv { applyVideoFilters(next) }
                                                }
                                                FilterSlider(
                                                    stringRes("player_sheets_filters_contrast", "Contrast"),
                                                    videoFilters.contrast,
                                                ) { v ->
                                                    val next = videoFilters.copy(contrast = v)
                                                    videoFilters = next
                                                    runMpv { applyVideoFilters(next) }
                                                }
                                                FilterSlider(
                                                    stringRes("player_sheets_filters_Saturation", "Saturation"),
                                                    videoFilters.saturation,
                                                ) { v ->
                                                    val next = videoFilters.copy(saturation = v)
                                                    videoFilters = next
                                                    runMpv { applyVideoFilters(next) }
                                                }
                                                FilterSlider(
                                                    stringRes("player_sheets_filters_gamma", "Gamma"),
                                                    videoFilters.gamma,
                                                ) { v ->
                                                    val next = videoFilters.copy(gamma = v)
                                                    videoFilters = next
                                                    runMpv { applyVideoFilters(next) }
                                                }
                                                FilterSlider(
                                                    stringRes("player_sheets_filters_hue", "Hue"),
                                                    videoFilters.hue,
                                                ) { v ->
                                                    val next = videoFilters.copy(hue = v)
                                                    videoFilters = next
                                                    runMpv { applyVideoFilters(next) }
                                                }
                                            }
                                            item {
                                                Text(
                                                    stringRes("timer_title", "Sleep Timer"),
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                )
                                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    SLEEP_TIMER_OPTIONS.forEach { mins ->
                                                        FilterChip(
                                                            selected = sleepMinutes == mins,
                                                            onClick = { sleepMinutes = mins },
                                                            label = {
                                                                Text(
                                                                    if (mins == 0) {
                                                                        stringRes("player_sheets_tracks_off", "Off")
                                                                    } else {
                                                                        "${mins}m"
                                                                    },
                                                                )
                                                            },
                                                        )
                                                    }
                                                }
                                            }
                                            item {
                                                FlowRow(
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                                ) {
                                                    OutlinedButton(
                                                        onClick = {
                                                            statsEnabled = !statsEnabled
                                                            runMpv { toggleStatsOverlay() }
                                                        },
                                                    ) {
                                                        val statsLbl = stringRes("desktop_mpv_stats", "MPV Stats")
                                                        val toggleLbl = if (statsEnabled) {
                                                            stringRes("action_hide", "Hide")
                                                        } else {
                                                            ""
                                                        }
                                                        Text(if (toggleLbl.isNotBlank()) "$toggleLbl $statsLbl" else statsLbl)
                                                    }
                                                    OutlinedButton(
                                                        onClick = { captureScreenshotPreview(screenshotIncludeSubs) },
                                                    ) {
                                                        Icon(
                                                            Icons.Default.CameraAlt,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(16.dp),
                                                        )
                                                        Spacer(Modifier.width(4.dp))
                                                        Text(stringRes("desktop_screenshot_preview", "Screenshot"))
                                                    }
                                                    OutlinedButton(
                                                        onClick = { showMpvConfigEditor = true },
                                                    ) {
                                                        Icon(
                                                            Icons.Default.Settings,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(16.dp),
                                                        )
                                                        Spacer(Modifier.width(4.dp))
                                                        Text(stringRes("desktop_mpv_config_editor", "mpv.conf"))
                                                    }
                                                    OutlinedButton(
                                                        onClick = { showCastDialog = true },
                                                    ) {
                                                        Icon(
                                                            Icons.Default.Cast,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(16.dp),
                                                        )
                                                        Spacer(Modifier.width(4.dp))
                                                        Text(stringRes("desktop_cast_devices", "Cast / DLNA"))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                DesktopVerticalScrollbar(panelListState)
                            }
                        }
                    }
                }
            }

            // Skip Intro / Ending / Recap bar driven by ChapterSkipPlanner (strictly outside SwingPanel)
            val visibleSkipAction = skipAction.takeIf {
                it is ChapterSkipPlanner.Action.ShowSkipButton || it is ChapterSkipPlanner.Action.CountingDown
            }
            AnimatedVisibility(visible = !barsHidden && visibleSkipAction != null, enter = barEnter, exit = barExit) {
                visibleSkipAction?.let { act ->
                    val ch = when (act) {
                        is ChapterSkipPlanner.Action.ShowSkipButton -> act.chapter
                        is ChapterSkipPlanner.Action.CountingDown -> act.chapter
                        else -> null
                    } ?: return@let
                    val chLabel = when (ch.kind) {
                        "opening" -> stringRes("player_chapter_type_opening", "Opening")
                        "ending" -> stringRes("player_chapter_type_ending", "Ending")
                        "recap" -> stringRes("player_chapter_type_recap", "Recap")
                        else -> ch.title
                    }
                    Surface(
                        color = Color(0xFF1F2430),
                        contentColor = Color.White,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.End,
                        ) {
                            if (act is ChapterSkipPlanner.Action.CountingDown) {
                                Text(
                                    text = if (act.playNext) {
                                        "${stringRes("desktop_skip_play_next", "Play next")} (${act.secondsLeft}s)"
                                    } else {
                                        strings.getOrDefault(
                                            "player_aniskip_dontskip_toast",
                                            "Skipping %1\$s in %2\$d seconds",
                                            chLabel,
                                            act.secondsLeft,
                                        )
                                    },
                                    fontSize = 13.sp,
                                    color = Color.White,
                                )
                                Spacer(Modifier.width(8.dp))
                                OutlinedButton(
                                    onClick = {
                                        skipAction = skipPlanner.cancelCountdown(
                                            state.positionSeconds,
                                            state.durationSeconds,
                                            plannerChapters,
                                        )
                                    },
                                ) { Text(stringRes("player_aniskip_dontskip", "Don't skip")) }
                                Spacer(Modifier.width(8.dp))
                            }
                            Button(onClick = { performIntroSkip() }) {
                                Icon(
                                    Icons.Default.FastForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(strings.getOrDefault("player_skip_action", "Skip %1\$s", chLabel))
                            }
                        }
                    }
                }
            }

            // Bottom Animetail controls bar (strictly outside SwingPanel)
            AnimatedVisibility(visible = !barsHidden, enter = barEnter, exit = barExit) {
                Surface(
                    color = Color(0xFF141418),
                    contentColor = Color.White,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                        val duration = state.durationSeconds.coerceAtLeast(0.0)
                        val displayPos = if (isDraggingSeek) dragSeekSeconds else state.positionSeconds
                        val currentChapter = mergedChapters.firstOrNull { ch ->
                            displayPos >= ch.startSeconds &&
                                (ch.endSeconds <= ch.startSeconds || displayPos < ch.endSeconds)
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = formatDuration(displayPos.toLong()),
                                fontSize = 12.sp,
                                color = Color.White.copy(alpha = 0.9f),
                            )
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.Center,
                            ) {
                                Slider(
                                    value = if (duration > 0) {
                                        (displayPos / duration).toFloat().coerceIn(0f, 1f)
                                    } else {
                                        0f
                                    },
                                    onValueChange = { fraction ->
                                        registerActivity()
                                        isDraggingSeek = true
                                        dragSeekSeconds = fraction * duration
                                    },
                                    onValueChangeFinished = {
                                        val target = dragSeekSeconds
                                        isDraggingSeek = false
                                        runMpv { seekAbsolute(target) }
                                    },
                                    colors = SliderDefaults.colors(
                                        thumbColor = MaterialTheme.colorScheme.primary,
                                        activeTrackColor = MaterialTheme.colorScheme.primary,
                                    ),
                                    enabled = duration > 0,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                if (duration > 0 && (mergedChapters.isNotEmpty() || abLoopA != null || abLoopB != null)) {
                                    val skipHighlight = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)
                                    val loopHighlight = MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)
                                    Canvas(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(14.dp)
                                            .padding(horizontal = 10.dp),
                                    ) {
                                        val w = size.width
                                        val trackY = size.height / 2f
                                        val loopA = abLoopA
                                        val loopB = abLoopB
                                        if (loopA != null && loopB != null && loopB > loopA) {
                                            val af = (loopA / duration).toFloat().coerceIn(0f, 1f)
                                            val bf = (loopB / duration).toFloat().coerceIn(af, 1f)
                                            drawRect(
                                                color = loopHighlight,
                                                topLeft = Offset(af * w, trackY - 4.dp.toPx()),
                                                size = Size((bf - af) * w, 8.dp.toPx()),
                                            )
                                        }
                                        if (loopA != null) {
                                            val af = (loopA / duration).toFloat().coerceIn(0f, 1f)
                                            drawLine(
                                                color = Color(0xFFFFD54F),
                                                start = Offset(af * w, trackY - 6.dp.toPx()),
                                                end = Offset(af * w, trackY + 6.dp.toPx()),
                                                strokeWidth = 2.5.dp.toPx(),
                                            )
                                        }
                                        if (loopB != null) {
                                            val bf = (loopB / duration).toFloat().coerceIn(0f, 1f)
                                            drawLine(
                                                color = Color(0xFFFFD54F),
                                                start = Offset(bf * w, trackY - 6.dp.toPx()),
                                                end = Offset(bf * w, trackY + 6.dp.toPx()),
                                                strokeWidth = 2.5.dp.toPx(),
                                            )
                                        }
                                        mergedChapters.forEach { ch ->
                                            val startFrac = (ch.startSeconds / duration).toFloat().coerceIn(0f, 1f)
                                            val endFrac = (ch.endSeconds / duration).toFloat().coerceIn(startFrac, 1f)
                                            if (ch.isSkipSegment && endFrac > startFrac) {
                                                drawRect(
                                                    color = skipHighlight,
                                                    topLeft = Offset(startFrac * w, trackY - 3.dp.toPx()),
                                                    size = Size((endFrac - startFrac) * w, 6.dp.toPx()),
                                                )
                                            }
                                            if (startFrac > 0.005f) {
                                                drawLine(
                                                    color = Color.White.copy(alpha = 0.8f),
                                                    start = Offset(startFrac * w, trackY - 5.dp.toPx()),
                                                    end = Offset(startFrac * w, trackY + 5.dp.toPx()),
                                                    strokeWidth = 2.dp.toPx(),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            Text(
                                text = if (invertDuration && duration > 0) {
                                    "-${formatDuration((duration - displayPos).coerceAtLeast(0.0).toLong())}"
                                } else {
                                    formatDuration(duration.toLong())
                                },
                                fontSize = 12.sp,
                                color = Color.White.copy(alpha = 0.9f),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .clickable { invertDuration = !invertDuration }
                                    .padding(horizontal = 4.dp, vertical = 2.dp),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                IconButton(
                                    onClick = { prevEp?.let { currentEpisode = it } },
                                    enabled = prevEp != null,
                                ) {
                                    Icon(
                                        Icons.Default.SkipPrevious,
                                        contentDescription = stringRes("action_previous_episode", "Previous"),
                                        tint = Color.White,
                                    )
                                }
                                IconButton(onClick = { seekWithOsd(-10.0) }) {
                                    Icon(Icons.Default.Replay10, contentDescription = "-10s", tint = Color.White)
                                }
                                FilledIconButton(onClick = { runMpv { togglePause() } }) {
                                    Icon(
                                        if (state.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = stringRes(
                                            if (state.isPlaying) "action_pause" else "action_play",
                                            "Play/Pause",
                                        ),
                                    )
                                }
                                IconButton(onClick = { seekWithOsd(10.0) }) {
                                    Icon(Icons.Default.Forward10, contentDescription = "+10s", tint = Color.White)
                                }
                                IconButton(
                                    onClick = { nextEp?.let { currentEpisode = it } },
                                    enabled = nextEp != null,
                                ) {
                                    Icon(
                                        Icons.Default.SkipNext,
                                        contentDescription = stringRes("action_next_episode", "Next"),
                                        tint = Color.White,
                                    )
                                }
                                OutlinedButton(onClick = { performIntroSkip() }) {
                                    Icon(
                                        Icons.Default.FastForward,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text("+${settings.playerSkipIntroLength.takeIf { it > 0 } ?: 85}s")
                                }
                                if (currentChapter != null) {
                                    Surface(
                                        color = Color.Black.copy(alpha = 0.55f),
                                        shape = RoundedCornerShape(25),
                                        modifier = Modifier.clickable { togglePanel(PlayerSidePanel.CHAPTERS) },
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Icon(
                                                Icons.Default.Bookmarks,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.tertiary,
                                                modifier = Modifier.size(14.dp),
                                            )
                                            Text(
                                                text = formatDuration(currentChapter.startSeconds.toLong()),
                                                color = MaterialTheme.colorScheme.tertiary,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                            )
                                            Text("•", color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp)
                                            Text(
                                                text = currentChapter.title,
                                                color = Color.White,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val modes = PlayerAspectMode.entries
                                        val next = modes[(modes.indexOf(state.aspectMode) + 1) % modes.size]
                                        runMpv { applyAspectMode(next) }
                                        showOsd(next.localizedLabel(strings))
                                    },
                                ) {
                                    Icon(
                                        Icons.Default.AspectRatio,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(state.aspectMode.localizedLabel(), fontSize = 11.sp)
                                }
                                OutlinedButton(onClick = { togglePanel(PlayerSidePanel.SPEED) }) {
                                    Icon(
                                        Icons.Default.Speed,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        "${String.format(Locale.US, "%.2f", state.speed).trimEnd('0').trimEnd('.')}x",
                                        fontSize = 11.sp,
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        runMpv { toggleMute() }
                                        showOsd(
                                            if (state.muted) {
                                                "${state.volume}%"
                                            } else {
                                                strings.getOrDefault("player_sheets_tracks_off", "Muted")
                                            },
                                        )
                                    },
                                ) {
                                    Icon(
                                        if (state.muted || state.volume == 0) {
                                            Icons.AutoMirrored.Filled.VolumeOff
                                        } else {
                                            Icons.AutoMirrored.Filled.VolumeUp
                                        },
                                        contentDescription = stringRes("pref_player_audio", "Audio"),
                                        tint = Color.White,
                                    )
                                }
                                val maxVol = settings.playerVolumeMax.coerceIn(100, 300).toFloat()
                                Slider(
                                    value = state.volume.toFloat().coerceIn(0f, maxVol),
                                    onValueChange = { vol -> adjustVolumeWithOsd(vol.toInt()) },
                                    valueRange = 0f..maxVol,
                                    modifier = Modifier.width(105.dp),
                                )
                                if (settings.playerDisplayVolumePercent) {
                                    Text(
                                        text = "${state.volume}%",
                                        fontSize = 11.sp,
                                        color = Color.White.copy(alpha = 0.75f),
                                        modifier = Modifier.width(36.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCastDialog) {
        val targetVideo = activeVideo
        CastPickerAndQueueDialog(
            onDismiss = { showCastDialog = false },
            onStartRelayForCurrent = if (targetVideo != null) {
                { withContext(Dispatchers.IO) { CastSessionManager.startRelayOnly(targetVideo) } }
            } else {
                null
            },
            onCopyText = { text ->
                runCatching {
                    Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(text), null)
                }
                val copied = strings.getOrDefault("action_copy_link", "Link copied")
                appState.showMessage(copied)
                showOsd(copied)
            },
        )
    }

    if (showMpvConfigEditor) {
        val configDir = MpvConfigManager.mpvConfigDir(appState.paths.rootDir)
        MpvConfigEditorDialog(
            initialMpvConf = settings.mpvConfContent,
            initialInputConf = settings.mpvInputConfContent,
            mpvConfEnabled = settings.mpvConfEnabled,
            configDir = configDir,
            onDismiss = { showMpvConfigEditor = false },
            onSave = { mpvConf, inputConf, enabled ->
                appState.settingsStore.update {
                    it.copy(
                        mpvConfContent = mpvConf,
                        mpvInputConfContent = inputConf,
                        mpvConfEnabled = enabled,
                    )
                }
                scope.launch(Dispatchers.IO) {
                    MpvConfigManager.saveConfigs(appState.paths.rootDir, mpvConf, inputConf)
                }
                showMpvConfigEditor = false
                appState.showMessage(strings.getOrDefault("action_save", "Saved"))
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SubtitleStyleSection(
    subStyle: SubtitleStyleSettings,
    subFont: String,
    subMarginY: Int,
    onChange: (SubtitleStyleSettings) -> Unit,
    onFontChange: (String) -> Unit,
    onMarginYChange: (Int) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringRes("player_sheets_subtitles_settings_title", "Subtitles settings"),
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        TextButton(
            onClick = {
                onChange(SubtitleStyleSettings())
                onFontChange("")
                onMarginYChange(22)
            },
        ) {
            Text(stringRes("action_reset", "Reset"))
        }
    }
    Text(
        stringRes("desktop_sub_font", "Subtitle font"),
        fontSize = 12.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        SUB_FONT_PRESETS.forEach { preset ->
            FilterChip(
                selected = subFont.equals(preset, ignoreCase = true),
                onClick = { onFontChange(preset) },
                label = {
                    Text(
                        preset.ifBlank { stringRes("label_default", "Default") },
                        fontSize = 11.sp,
                    )
                },
            )
        }
    }
    Text(
        "${stringRes("desktop_sub_margin_y", "Vertical margin")}: $subMarginY",
        fontSize = 12.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Slider(
        value = subMarginY.toFloat().coerceIn(0f, 150f),
        onValueChange = { onMarginYChange(it.toInt()) },
        valueRange = 0f..150f,
    )
    Text(
        "${stringRes("player_sheets_sub_typography_font_size", "Font size")}: ${subStyle.fontSize}",
        fontSize = 12.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Slider(
        value = subStyle.fontSize.toFloat(),
        onValueChange = { onChange(subStyle.copy(fontSize = it.toInt())) },
        valueRange = 20f..100f,
    )
    Text(
        "${stringRes("player_sheets_sub_position", "Position")}: ${subStyle.pos}",
        fontSize = 12.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Slider(
        value = subStyle.pos.toFloat(),
        onValueChange = { onChange(subStyle.copy(pos = it.toInt())) },
        valueRange = 50f..120f,
    )
    Text(
        "${stringRes("player_sheets_sub_typography_border_size", "Border size")}: ${subStyle.borderSize}",
        fontSize = 12.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Slider(
        value = subStyle.borderSize.toFloat(),
        onValueChange = { onChange(subStyle.copy(borderSize = it.toInt())) },
        valueRange = 0f..10f,
    )
    Text(
        "${stringRes("desktop_sub_shadow", "Shadow offset")}: ${subStyle.shadowOffset}",
        fontSize = 12.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Slider(
        value = subStyle.shadowOffset.toFloat().coerceIn(0f, 10f),
        onValueChange = { onChange(subStyle.copy(shadowOffset = it.toInt())) },
        valueRange = 0f..10f,
    )
    val bgPct = subStyle.backgroundAlpha * 100 / 255
    Text(
        "${stringRes("desktop_sub_bg_alpha", "Background box opacity")}: $bgPct%",
        fontSize = 12.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Slider(
        value = subStyle.backgroundAlpha.toFloat(),
        onValueChange = { onChange(subStyle.copy(backgroundAlpha = it.toInt())) },
        valueRange = 0f..255f,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = subStyle.bold,
            onClick = { onChange(subStyle.copy(bold = !subStyle.bold)) },
            label = {
                Text(
                    stringRes("desktop_subtitles_bold", "Bold"),
                    fontWeight = FontWeight.Bold,
                )
            },
        )
        FilterChip(
            selected = subStyle.italic,
            onClick = { onChange(subStyle.copy(italic = !subStyle.italic)) },
            label = {
                Text(
                    stringRes("desktop_subtitles_italic", "Italic"),
                    fontStyle = FontStyle.Italic,
                )
            },
        )
    }
    Spacer(Modifier.height(8.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringRes("desktop_sub_override_ass", "Override ASS/SSA styles"),
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = subStyle.overrideAss,
            onCheckedChange = { onChange(subStyle.copy(overrideAss = it)) },
        )
    }
    Spacer(Modifier.height(8.dp))
    Text(
        stringRes("player_sheets_subtitles_color_text", "Text"),
        fontSize = 12.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(4.dp))
    ColorSwatchRow(
        presets = SUB_TEXT_COLOR_PRESETS,
        selectedHex = subStyle.colorHex,
        onSelect = { hex -> onChange(subStyle.copy(colorHex = hex)) },
    )
    Spacer(Modifier.height(8.dp))
    Text(
        stringRes("desktop_sub_border_color", "Border color"),
        fontSize = 12.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(4.dp))
    ColorSwatchRow(
        presets = SUB_BORDER_COLOR_PRESETS,
        selectedHex = subStyle.borderColorHex,
        onSelect = { hex -> onChange(subStyle.copy(borderColorHex = hex)) },
    )
}

@Composable
private fun ShortcutRowItem(keys: String, description: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = description,
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = RoundedCornerShape(6.dp),
        ) {
            Text(
                text = keys,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
        }
    }
}

private fun buildPlayerShortcutsList(strings: DesktopStrings): List<Pair<String, String>> {
    val speedLabel = strings.getOrDefault("player_sheets_speed_slider_label", "Speed")
    val volLabel = strings.getOrDefault("pref_player_audio", "Volume")
    return listOf(
        "Space / K / Click" to "${strings.getOrDefault("action_play", "Play")} / ${strings.getOrDefault("action_pause", "Pause")}",
        "Double-click / F" to strings.getOrDefault("desktop_fullscreen", "Fullscreen"),
        "← / →" to "-5s / +5s",
        "J / L" to "-10s / +10s",
        ", / ." to "-1 / +1 frame",
        "S" to strings.getOrDefault("player_skip_action", "Skip %1\$s", "OP/ED"),
        "G" to strings.getOrDefault("desktop_ab_loop", "A-B Loop"),
        "↑ / ↓ / Wheel" to "$volLabel ±5%",
        "Ctrl + Wheel" to "Seek ±5s",
        "Shift + Wheel / [ ]" to "$speedLabel ±0.1x",
        "Backspace" to "$speedLabel 1.0x",
        "M" to strings.getOrDefault("player_sheets_tracks_off", "Mute"),
        "T" to strings.getOrDefault("desktop_always_on_top", "Always on top"),
        "P" to strings.getOrDefault("desktop_screenshot_preview", "Screenshot"),
        "H" to strings.getOrDefault("action_hide", "Hide bars"),
        "I" to strings.getOrDefault("desktop_mpv_stats", "MPV Stats"),
        "PgUp / PgDn" to "${strings.getOrDefault("action_previous_episode", "Prev")} / ${strings.getOrDefault("action_next_episode", "Next")}",
        "? / F1" to strings.getOrDefault("desktop_shortcuts", "Shortcuts"),
        "Esc" to strings.getOrDefault("action_close", "Close"),
    )
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun CustomButtonsFlowRow(
    buttons: List<CustomButtonItem>,
    onRunCommands: (String) -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        buttons.forEach { btn ->
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.combinedClickable(
                    onClick = { onRunCommands(btn.content) },
                    onLongClick = {
                        if (btn.longPressContent.isNotBlank()) onRunCommands(btn.longPressContent)
                    },
                ),
            ) {
                Text(
                    text = btn.name,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun ColorSwatchRow(
    presets: List<SubColorPreset>,
    selectedHex: String,
    onSelect: (String) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        presets.forEach { preset ->
            val selected = selectedHex.equals(preset.hex, ignoreCase = true)
            val isDarkSwatch = preset.color.red + preset.color.green + preset.color.blue < 1.2f
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(preset.color)
                    .border(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.6f),
                        shape = CircleShape,
                    )
                    .clickable { onSelect(preset.hex) },
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Icon(
                        Icons.Default.Check,
                        contentDescription = null,
                        tint = if (isDarkSwatch) Color.White else Color.Black,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SkipModeSelectorRow(
    label: String,
    selected: SkipMode,
    options: List<SkipMode>,
    onSelect: (SkipMode) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            options.forEach { mode ->
                FilterChip(
                    selected = selected == mode,
                    onClick = { onSelect(mode) },
                    label = { Text(mode.localizedLabel(), fontSize = 11.sp) },
                )
            }
        }
    }
}

@Composable
private fun FilterSlider(label: String, value: Int, onChange: (Int) -> Unit) {
    Column {
        Text("$label: $value", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange(it.toInt()) },
            valueRange = -100f..100f,
        )
    }
}

private fun mergeChapters(
    mpvChapters: List<MpvChapter>,
    videoTimestamps: List<TimeStamp>,
    externalTimestamps: List<TimeStamp>,
    durationSeconds: Double,
): List<MergedChapter> {
    val result = mutableListOf<MergedChapter>()
    mpvChapters.forEach { ch ->
        val end = if (ch.endSeconds > ch.startSeconds) ch.endSeconds else durationSeconds
        result.add(MergedChapter(ch.title, ch.startSeconds, end, ch.type))
    }
    (videoTimestamps + externalTimestamps).forEach { ts ->
        val kind = when (ts.type) {
            ChapterType.Opening, ChapterType.MixedOp -> "opening"
            ChapterType.Ending -> "ending"
            ChapterType.Recap -> "recap"
            ChapterType.Other -> "other"
        }
        val dup = result.any { abs(it.startSeconds - ts.start) < 3.0 && it.kind == kind }
        if (!dup && ts.end > ts.start) {
            result.add(
                MergedChapter(
                    title = ts.name.ifBlank { kind.replaceFirstChar { it.uppercase(Locale.ROOT) } },
                    startSeconds = ts.start,
                    endSeconds = ts.end,
                    kind = kind,
                ),
            )
        }
    }
    return result.sortedBy { it.startSeconds }
}
