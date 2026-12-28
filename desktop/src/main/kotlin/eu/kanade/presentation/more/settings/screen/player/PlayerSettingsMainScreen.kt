package eu.kanade.presentation.more.settings.screen.player

import androidx.compose.animation.animateColorAsState
import mihon.icons.simpleicons.Discord
import mihon.icons.simpleicons.Github
import mihon.icons.simpleicons.SimpleIcons
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.Cookie
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.core.CastSendMode
import com.animetail.desktop.core.DataSaverMode
import com.animetail.desktop.core.DebandMode
import com.animetail.desktop.core.DecoderMode
import com.animetail.desktop.core.DesktopColorTheme
import com.animetail.desktop.core.DesktopThemeMode
import com.animetail.desktop.core.DiscordAccountProfile
import com.animetail.desktop.core.DohProviderOption
import com.animetail.desktop.core.LibraryDisplayMode
import com.animetail.desktop.core.LibraryGroupMode
import com.animetail.desktop.core.LibraryProgressBannerStyle
import com.animetail.desktop.core.PlayerAspectMode
import com.animetail.desktop.core.PlayerTapAction
import com.animetail.desktop.core.ReaderBackground
import com.animetail.desktop.core.ReaderMode
import com.animetail.desktop.core.ReaderScaleType
import com.animetail.desktop.core.SkipMode
import com.animetail.desktop.core.SwipeAction
import com.animetail.desktop.core.ThemeStyle
import com.animetail.desktop.core.TorrentProxyMode
import com.animetail.desktop.data.BackupManager
import com.animetail.desktop.data.BackupOptions
import com.animetail.desktop.data.BackupPreview
import com.animetail.desktop.data.CategoryItem
import com.animetail.desktop.data.CustomButtonItem
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.data.RestoreOptions
import com.animetail.desktop.download.DownloadStatus
import com.animetail.desktop.i18n.DesktopStrings
import com.animetail.desktop.i18n.LocalStrings
import com.animetail.desktop.i18n.LocaleManager
import com.animetail.desktop.i18n.rememberSupportedAppLanguages
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.network.LibraryCsvExporter
import com.animetail.desktop.network.testFlareSolverr
import com.animetail.desktop.player.LibMpvLoader
import com.animetail.desktop.player.MpvConfigEditorDialog
import com.animetail.desktop.player.MpvConfigManager
import com.animetail.desktop.player.TorrentServerConfig
import com.animetail.desktop.player.TorrentStreamService
import com.animetail.desktop.ui.AppUpdateRelease
import com.animetail.desktop.ui.DesktopAppState
import com.animetail.desktop.ui.DesktopRoute
import com.animetail.desktop.ui.components.DesktopVerticalScrollbar
import com.animetail.desktop.ui.components.EditTextPreferenceWidget
import com.animetail.desktop.ui.components.ListPreferenceWidget
import com.animetail.desktop.ui.components.LogoHeader
import com.animetail.desktop.ui.components.PreferenceGroupHeader
import com.animetail.desktop.ui.components.SliderPreferenceWidget
import com.animetail.desktop.ui.components.SwitchPreferenceWidget
import com.animetail.desktop.ui.components.TextPreferenceWidget
import com.animetail.desktop.ui.components.formatRelativeDateTime
import com.animetail.desktop.ui.components.openUrlInBrowser
import com.animetail.desktop.ui.components.pickDirectoryAsync
import com.animetail.desktop.ui.components.pickFileAsync
import com.animetail.desktop.ui.theme.palerSurface
import com.animetail.desktop.ui.theme.resolveColorScheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.io.File
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt


import eu.kanade.presentation.more.settings.screen.HighlightableSection
import eu.kanade.presentation.more.settings.screen.SettingsCategory
import eu.kanade.presentation.more.settings.screen.SettingsGroupBlock
import eu.kanade.presentation.more.settings.screen.formatBytes
import eu.kanade.presentation.more.settings.screen.buildSettingsSearchIndex
import eu.kanade.presentation.more.settings.screen.SettingsSearchEntry
import eu.kanade.presentation.more.settings.screen.AppearanceSettingsPane
import eu.kanade.presentation.more.settings.screen.appearance.AppLanguagePickerDialog
import eu.kanade.presentation.more.settings.screen.appearance.CustomThemeColorPickerDialog
import eu.kanade.presentation.more.settings.screen.LibrarySettingsPane
import eu.kanade.presentation.more.settings.screen.formatCategoryFilterSummary
import eu.kanade.presentation.more.settings.screen.CategoryIncludeExcludeDialog
import eu.kanade.presentation.more.settings.screen.player.PlayerSettingsPane
import eu.kanade.presentation.more.settings.screen.player.HosterPriorityDialog
import eu.kanade.presentation.more.settings.screen.player.custombuttons.CustomButtonsManagerDialog
import eu.kanade.presentation.more.settings.screen.player.editor.PlayerSettingsEditorScreen
import eu.kanade.presentation.more.settings.screen.ReaderSettingsPane
import eu.kanade.presentation.more.settings.screen.DownloadsSettingsPane
import eu.kanade.presentation.more.settings.screen.TrackersSettingsPane
import eu.kanade.presentation.more.settings.screen.TrackerStatusRow
import eu.kanade.presentation.more.settings.screen.TokenTrackerSection
import eu.kanade.presentation.more.settings.screen.ConnectionsSettingsPane
import eu.kanade.presentation.more.settings.screen.BrowseSettingsPane
import eu.kanade.presentation.more.settings.screen.DataSettingsPane
import eu.kanade.presentation.more.settings.screen.BackupCheckRow
import eu.kanade.presentation.more.settings.screen.debug.BackupSchemaViewerDialog
import eu.kanade.presentation.more.settings.screen.SecuritySettingsPane
import eu.kanade.presentation.more.settings.screen.AdvancedSettingsPane
import eu.kanade.presentation.more.settings.screen.advanced.ClearDatabaseDialog
import eu.kanade.presentation.more.settings.screen.about.AboutSettingsPane
import eu.kanade.presentation.more.settings.screen.debug.buildDebugInfoText
import eu.kanade.presentation.more.settings.screen.debug.WorkerInfoDialog
import eu.kanade.presentation.more.settings.screen.debug.WorkerStatusCard

@Composable
internal fun PlayerSettingsPane(
    appState: DesktopAppState,
    settings: AppSettings,
    highlightedKey: String?,
) {
    val scope = rememberCoroutineScope()
    val strings = LocalStrings.current
    val libMpvStatus = remember { LibMpvLoader.load() }
    val detected = remember(settings.mpvPath) { appState.mpvController.detectPlayerBinary(settings.mpvPath) }
    var showMpvConfigEditor by remember { mutableStateOf(false) }
    var showCustomButtonsDialog by remember { mutableStateOf(false) }
    var showHosterPriorityDialog by remember { mutableStateOf(false) }
    val hosterPriorityFile = remember(appState.paths.rootDir) {
        java.io.File(appState.paths.rootDir, "hoster_priority.txt")
    }
    var hosterPriorityList by remember(hosterPriorityFile) {
        mutableStateOf(
            if (hosterPriorityFile.isFile) {
                hosterPriorityFile.readLines(Charsets.UTF_8).map { it.trim() }.filter { it.isNotEmpty() }
            } else {
                emptyList()
            },
        )
    }
    var hosterCacheRefresh by remember { mutableIntStateOf(0) }
    var torrentTestResult by remember { mutableStateOf("") }
    var testingTorrent by remember { mutableStateOf(false) }
    val totalHosterCacheBytes = remember(hosterCacheRefresh) {
        appState.extensionManager.hosterCache.totalSizeBytes()
    }

    Column {
        PreferenceGroupHeader("libmpv")
        HighlightableSection("player_decoder", highlightedKey) {
            Column {
                TextPreferenceWidget(
                    title = "libmpv",
                    subtitle = libMpvStatus.fold(
                        onSuccess = { "${it.version} (${it.source})" },
                        onFailure = { it.message ?: "Unavailable" },
                    ),
                    onClick = {},
                )
                ListPreferenceWidget(
                    title = stringRes("desktop_player_hwdec", "Hardware decoder"),
                    selectedValue = settings.playerHwDec,
                    entries = DecoderMode.entries.map { it to it.localizedLabel() },
                    onValueSelected = { mode -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerHwDec = mode)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_gpu_next_title", "Enable gpu-next"),
                    subtitle = stringRes("pref_gpu_next_subtitle", "A new video rendering backend"),
                    checked = settings.playerGpuNext,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerGpuNext = v)) } },
                )
                ListPreferenceWidget(
                    title = stringRes("pref_debanding_title", "Debanding"),
                    selectedValue = settings.playerDeband,
                    entries = DebandMode.entries.map { it to it.localizedLabel() },
                    onValueSelected = { mode -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerDeband = mode)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_deinterlace", "Deinterlace"),
                    checked = settings.playerDeinterlace,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerDeinterlace = v) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_interpolation", "Smooth motion (interpolation)"),
                    checked = settings.playerInterpolation,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerInterpolation = v) } },
                )
                ListPreferenceWidget(
                    title = stringRes("desktop_player_aspect_ratio", "Default aspect ratio"),
                    selectedValue = settings.playerAspect,
                    entries = PlayerAspectMode.entries.map { it to it.localizedLabel() },
                    onValueSelected = { mode -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerAspect = mode)) } },
                )
                ListPreferenceWidget(
                    title = stringRes("pref_hoster_cache_duration", "Hoster link cache duration"),
                    selectedValue = settings.hosterCacheDurationHours,
                    entries = listOf(
                        0 to stringRes("off", "Off"),
                        1 to "1h",
                        6 to "6h",
                        12 to "12h",
                        24 to "24h",
                        72 to "3d",
                        168 to "7d",
                    ),
                    onValueSelected = { h ->
                        appState.settingsStore.update { it.copy(hosterCacheDurationHours = h) }
                    },
                )
                TextPreferenceWidget(
                    title = stringRes("desktop_clear_hoster_cache", "Clear all link cache"),
                    subtitle = formatBytes(totalHosterCacheBytes),
                    onClick = {
                        appState.extensionManager.hosterCache.clearAll()
                        hosterCacheRefresh++
                        appState.showMessage(strings.getOrDefault("desktop_clear", "Cleared"))
                    },
                )
            }
        }
        HorizontalDivider()

        PreferenceGroupHeader("AniSkip & Playback")
        HighlightableSection("player_aniskip", highlightedKey) {
            Column {
                SwitchPreferenceWidget(
                    title = stringRes("desktop_autoplay_next", "Auto-play next episode"),
                    checked = settings.playerAutoPlayNext,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerAutoPlayNext = v)) } },
                )
                SliderPreferenceWidget(
                    title = stringRes("pref_progress_mark_as_seen", "Mark episode as seen at"),
                    value = settings.playerMarkSeenPercent.toFloat(),
                    valueRange = 50f..100f,
                    steps = 9,
                    valueLabel = "${settings.playerMarkSeenPercent}%",
                    onValueChange = { v ->
                        appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerMarkSeenPercent = v.toInt())) }
                    },
                )
                SliderPreferenceWidget(
                    title = stringRes("pref_intro_length", "Manual intro skip length"),
                    value = settings.playerSkipIntroLength.toFloat(),
                    valueRange = 30f..150f,
                    steps = 11,
                    valueLabel = "${settings.playerSkipIntroLength}s",
                    onValueChange = { v ->
                        appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerSkipIntroLength = v.toInt())) }
                    },
                )
                SwitchPreferenceWidget(
                    title = "AniSkip",
                    checked = settings.aniSkipEnabled,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(aniSkipEnabled = v)) } },
                )
                ListPreferenceWidget(
                    title = stringRes("desktop_skip_opening", "Opening skip mode"),
                    selectedValue = settings.openingSkipMode,
                    entries = SkipMode.entries.map { it to it.localizedLabel() },
                    onValueSelected = { mode -> appState.settingsStore.update { it.copy(openingSkipMode = mode) } },
                )
                ListPreferenceWidget(
                    title = stringRes("desktop_skip_ending", "Ending skip mode"),
                    selectedValue = settings.endingSkipMode,
                    entries = SkipMode.entries.map { it to it.localizedLabel() },
                    onValueSelected = { mode -> appState.settingsStore.update { it.copy(endingSkipMode = mode) } },
                )
                ListPreferenceWidget(
                    title = stringRes("desktop_skip_recap", "Recap skip mode"),
                    selectedValue = settings.recapSkipMode,
                    entries = SkipMode.entries.map { it to it.localizedLabel() },
                    onValueSelected = { mode -> appState.settingsStore.update { it.copy(recapSkipMode = mode) } },
                )
                SliderPreferenceWidget(
                    title = stringRes("desktop_skip_countdown", "Skip countdown"),
                    value = settings.skipCountdownSec.toFloat(),
                    valueRange = 1f..15f,
                    steps = 13,
                    valueLabel = "${settings.skipCountdownSec}s",
                    onValueChange = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(skipCountdownSec = v.toInt())) } },
                )
            }
        }
        HorizontalDivider()

        PreferenceGroupHeader("Cast / DLNA")
        HighlightableSection("player_cast", highlightedKey) {
            Column {
                SwitchPreferenceWidget(
                    title = stringRes("desktop_always_play_cast", "Always play on cast device"),
                    checked = settings.alwaysPlayOnCast,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(alwaysPlayOnCast = v)) } },
                )
                SliderPreferenceWidget(
                    title = stringRes("desktop_cast_default_speed", "Default cast playback speed"),
                    value = settings.castDefaultSpeed,
                    valueRange = 0.5f..2.0f,
                    steps = 5,
                    valueLabel = String.format(Locale.US, "%.2fx", settings.castDefaultSpeed),
                    onValueChange = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(castDefaultSpeed = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_cast_skip_av1_videos", "Avoid AV1 videos"),
                    checked = settings.castSkipAv1Videos,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(castSkipAv1Videos = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_cast_retry_other_server", "Retry episodes that fail"),
                    checked = settings.castRetryOtherServer,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(castRetryOtherServer = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_cast_queue_autoplay", "Auto-play cast queue"),
                    checked = settings.castQueueAutoplay,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(castQueueAutoplay = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_dlna_autoplay_next", "Auto-play next queued episode on DLNA"),
                    checked = settings.dlnaAutoplayNext,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(dlnaAutoplayNext = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_cast_tapped_episodes", "Cast tapped episodes"),
                    checked = settings.castTappedEpisodes,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(castTappedEpisodes = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_cast_keep_queue_on_drop", "Keep queue when connection drops"),
                    checked = settings.castKeepQueueOnDrop,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(castKeepQueueOnDrop = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_cast_remember_speed", "Remember cast speed"),
                    checked = settings.castRememberSpeed,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(castRememberSpeed = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_cast_server_auto_stop", "Stop local server when unused"),
                    checked = settings.castServerAutoStop,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(castServerAutoStop = v)) } },
                )
                ListPreferenceWidget(
                    title = stringRes("cast_send_current_video", "Cast send mode"),
                    selectedValue = settings.castSendMode,
                    entries = CastSendMode.entries.map { it to it.localizedLabel() },
                    onValueSelected = { mode -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(castSendMode = mode)) } },
                )
                EditTextPreferenceWidget(
                    title = stringRes("pref_cast_server_port", "Cast Server Port"),
                    value = settings.castServerPort.toString(),
                    onValueConfirm = { v ->
                        val p = v.filter { it.isDigit() }.toIntOrNull()?.coerceIn(0, 65535) ?: 0
                        appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(castServerPort = p)) }
                    },
                )
            }
        }
        HorizontalDivider()

        PreferenceGroupHeader(stringRes("desktop_subtitles", "Audio & Subtitles"))
        HighlightableSection("player_subs", highlightedKey) {
            Column {
                EditTextPreferenceWidget(
                    title = stringRes("desktop_preferred_audio", "Preferred audio languages"),
                    value = settings.playerPreferredAudioLang,
                    onValueConfirm = { v ->
                        appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerPreferredAudioLang = v.trim())) }
                    },
                )
                EditTextPreferenceWidget(
                    title = stringRes("desktop_preferred_subtitles", "Preferred subtitle languages"),
                    value = settings.playerPreferredSubLang,
                    onValueConfirm = { v ->
                        appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerPreferredSubLang = v.trim())) }
                    },
                )
                EditTextPreferenceWidget(
                    title = stringRes("desktop_sub_font", "Subtitle font"),
                    value = settings.playerSubFont,
                    placeholder = stringRes("label_default", "Default"),
                    onValueConfirm = { v ->
                        appState.settingsStore.update { it.copy(playerSubFont = v.trim()) }
                    },
                )
                SliderPreferenceWidget(
                    title = stringRes("desktop_subtitles_size", "Subtitle size"),
                    value = settings.playerSubSize.toFloat(),
                    valueRange = 20f..100f,
                    valueLabel = "${settings.playerSubSize}",
                    onValueChange = { v -> appState.settingsStore.update { it.copy(playerSubSize = v.toInt()) } },
                )
                SliderPreferenceWidget(
                    title = stringRes("desktop_sub_margin_y", "Subtitle vertical margin"),
                    value = settings.playerSubMarginY.toFloat(),
                    valueRange = 0f..100f,
                    valueLabel = "${settings.playerSubMarginY}px",
                    onValueChange = { v ->
                        appState.settingsStore.update { it.copy(playerSubMarginY = v.toInt()) }
                    },
                )
                SwitchPreferenceWidget(
                    title = stringRes("desktop_subtitles_bold", "Bold subtitles"),
                    checked = settings.playerSubBold,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerSubBold = v) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("desktop_subtitles_italic", "Italic subtitles"),
                    checked = settings.playerSubItalic,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerSubItalic = v) } },
                )
                SliderPreferenceWidget(
                    title = stringRes("desktop_subtitles_pos", "Vertical position"),
                    value = settings.playerSubPos.toFloat(),
                    valueRange = 50f..100f,
                    valueLabel = "${settings.playerSubPos}%",
                    onValueChange = { v -> appState.settingsStore.update { it.copy(playerSubPos = v.toInt()) } },
                )
                SliderPreferenceWidget(
                    title = stringRes("desktop_subtitles_border", "Border size"),
                    value = settings.playerSubBorderSize.toFloat(),
                    valueRange = 0f..8f,
                    steps = 7,
                    valueLabel = "${settings.playerSubBorderSize}",
                    onValueChange = { v -> appState.settingsStore.update { it.copy(playerSubBorderSize = v.toInt()) } },
                )
                EditTextPreferenceWidget(
                    title = stringRes("desktop_custom_color_hex", "Subtitle text color (#AARRGGBB)"),
                    value = settings.playerSubColor,
                    onValueConfirm = { v ->
                        appState.settingsStore.update { it.copy(playerSubColor = v.trim().ifBlank { "#FFFFFFFF" }) }
                    },
                )
                EditTextPreferenceWidget(
                    title = stringRes("desktop_sub_border_color", "Border color"),
                    value = settings.playerSubBorderColor,
                    onValueConfirm = { v ->
                        appState.settingsStore.update {
                            it.copy(playerSubBorderColor = v.trim().ifBlank { "#FF000000" })
                        }
                    },
                )
                SliderPreferenceWidget(
                    title = stringRes("desktop_sub_bg_alpha", "Background box opacity"),
                    value = settings.playerSubBgAlpha.toFloat(),
                    valueRange = 0f..255f,
                    valueLabel = "${(settings.playerSubBgAlpha * 100 / 255)}%",
                    onValueChange = { v -> appState.settingsStore.update { it.copy(playerSubBgAlpha = v.toInt()) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("desktop_sub_override_ass", "Override ASS/SSA styles"),
                    checked = settings.playerSubOverrideAss,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerSubOverrideAss = v) } },
                )
                EditTextPreferenceWidget(
                    title = stringRes("pref_audio_channels", "Audio channels"),
                    value = settings.playerAudioChannels,
                    onValueConfirm = { v ->
                        val clean = v.trim().ifBlank { "auto-safe" }
                        appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerAudioChannels = clean)) }
                    },
                )
                SliderPreferenceWidget(
                    title = stringRes("desktop_audio_volume_max", "Max volume boost"),
                    value = settings.playerVolumeMax.toFloat(),
                    valueRange = 100f..200f,
                    steps = 9,
                    valueLabel = "${settings.playerVolumeMax}%",
                    onValueChange = { v ->
                        appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerVolumeMax = v.toInt())) }
                    },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_audio_pitch_correction_title", "Audio pitch correction"),
                    checked = settings.playerAudioPitchCorrection,
                    onCheckedChanged = { v ->
                        appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerAudioPitchCorrection = v)) }
                    },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_player_subtitle_black_bars", "Render subtitles on black bars"),
                    checked = settings.playerSubBlackBars,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerSubBlackBars = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_preserve_watching_position", "Preserve watch position on seen episodes"),
                    checked = settings.preserveWatchingPosition,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(preserveWatchingPosition = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_remember_volume", "Remember volume"),
                    checked = settings.rememberPlayerVolume,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(rememberPlayerVolume = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_remember_track_choices", "Remember track choices"),
                    checked = settings.rememberTrackChoices,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(rememberTrackChoices = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("player_hoster_switching", "Switch hoster on error"),
                    checked = settings.hostersSwitchOnError,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(hostersSwitchOnError = v)) } },
                )
                SwitchPreferenceWidget(
                    title = "${stringRes("no_hosters", "Hosters")} (${stringRes("label_library_update_errors", "Errors")})",
                    checked = settings.hostersShowFailure,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(hostersShowFailure = v)) } },
                )
                SwitchPreferenceWidget(
                    title = "${stringRes("no_hosters", "Hosters")} (Empty)",
                    checked = settings.hostersShowEmpty,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(hostersShowEmpty = v)) } },
                )
                SliderPreferenceWidget(
                    title = stringRes("pref_video_cache_size", "Video cache size (MB)"),
                    value = settings.videoCacheSizeMb.toFloat(),
                    valueRange = 64f..2048f,
                    valueLabel = "${settings.videoCacheSizeMb} MB",
                    onValueChange = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(videoCacheSizeMb = v.toInt())) } },
                )
                SliderPreferenceWidget(
                    title = stringRes("pref_player_time_to_disappear", "Hide controls delay (s)"),
                    value = settings.playerTimeToDisappearSec.toFloat(),
                    valueRange = 1f..10f,
                    steps = 8,
                    valueLabel = "${settings.playerTimeToDisappearSec}s",
                    onValueChange = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerTimeToDisappearSec = v.toInt())) } },
                )
                EditTextPreferenceWidget(
                    title = stringRes("pref_player_audio_default_language", "Default audio language"),
                    value = settings.playerAudioDefaultLanguage,
                    onValueConfirm = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerAudioDefaultLanguage = v.trim())) } },
                )
                EditTextPreferenceWidget(
                    title = "${stringRes("pref_player_subtitle", "Subtitles")} (whitelist)",
                    value = settings.playerSubWhitelist,
                    onValueConfirm = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerSubWhitelist = v.trim())) } },
                )
                EditTextPreferenceWidget(
                    title = "${stringRes("pref_player_subtitle", "Subtitles")} (blacklist)",
                    value = settings.playerSubBlacklist,
                    onValueConfirm = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerSubBlacklist = v.trim())) } },
                )
                ListPreferenceWidget(
                    title = stringRes("pref_left_double_tap", "Double tap (left)"),
                    selectedValue = settings.playerLeftDoubleTap,
                    entries = PlayerTapAction.entries.map { it to it.localizedLabel() },
                    onValueSelected = { act -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerLeftDoubleTap = act)) } },
                )
                ListPreferenceWidget(
                    title = stringRes("pref_right_double_tap", "Double tap (right)"),
                    selectedValue = settings.playerRightDoubleTap,
                    entries = PlayerTapAction.entries.map { it to it.localizedLabel() },
                    onValueSelected = { act -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerRightDoubleTap = act)) } },
                )
                ListPreferenceWidget(
                    title = stringRes("pref_media_previous", "Media key: Previous"),
                    selectedValue = settings.playerMediaPrevAction,
                    entries = PlayerTapAction.entries.map { it to it.localizedLabel() },
                    onValueSelected = { act -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerMediaPrevAction = act)) } },
                )
                ListPreferenceWidget(
                    title = stringRes("pref_media_playpause", "Media key: Play / Pause"),
                    selectedValue = settings.playerMediaPlayPauseAction,
                    entries = PlayerTapAction.entries.map { it to it.localizedLabel() },
                    onValueSelected = { act -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerMediaPlayPauseAction = act)) } },
                )
                ListPreferenceWidget(
                    title = stringRes("pref_media_next", "Media key: Next"),
                    selectedValue = settings.playerMediaNextAction,
                    entries = PlayerTapAction.entries.map { it to it.localizedLabel() },
                    onValueSelected = { act -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerMediaNextAction = act)) } },
                )
                TextPreferenceWidget(
                    title = stringRes("pref_mpv_user_files", "Use user MPV files"),
                    subtitle = settings.playerMpvUserFilesDir.ifBlank { stringRes("pref_mpv_user_files_summary", "Select mpv-config folder") },
                    onClick = {
                        pickDirectoryAsync("mpv-config") { dir ->
                            if (dir != null) {
                                appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerMpvUserFilesDir = dir.absolutePath)) }
                            }
                        }
                    },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_remember_brightness", "Remember brightness"),
                    checked = settings.rememberPlayerBrightness,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(rememberPlayerBrightness = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_remember_last_video", "Remember last server of each episode"),
                    checked = settings.rememberLastVideo,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(rememberLastVideo = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_play_finished_download", "Play downloads once finished"),
                    checked = settings.playFinishedDownload,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playFinishedDownload = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_treat_early_end_as_error", "Treat early end as error"),
                    checked = settings.treatEarlyEndAsError,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(treatEarlyEndAsError = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_preload_next_episode", "Preload next episode"),
                    checked = settings.preloadNextEpisode,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(preloadNextEpisode = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_clear_video_cache_when_done", "Clear episode video cache when done"),
                    checked = settings.clearVideoCacheWhenDone,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(clearVideoCacheWhenDone = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_fast_video_start", "Fast video start"),
                    checked = settings.fastVideoStart,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(fastVideoStart = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_retry_failed_video_parts", "Retry failed video parts"),
                    checked = settings.retryFailedVideoParts,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(retryFailedVideoParts = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_prefetch_video_segments", "Prefetch HLS video segments"),
                    checked = settings.prefetchVideoSegments,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(prefetchVideoSegments = v)) } },
                )
                SliderPreferenceWidget(
                    title = stringRes("pref_player_buffer", "Memory buffer (MB)"),
                    value = settings.playerBufferMb.toFloat(),
                    valueRange = 16f..512f,
                    valueLabel = "${settings.playerBufferMb} MB",
                    onValueChange = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerBufferMb = v.toInt())) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_player_hide_controls", "Hide controls when opening player"),
                    checked = settings.playerHideControls,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerHideControls = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_controls_display_volume_percentage", "Display volume as percentage"),
                    checked = settings.playerDisplayVolumePercent,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerDisplayVolumePercent = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_reduce_motion", "Reduce player animation"),
                    checked = settings.playerReduceMotion,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerReduceMotion = v)) } },
                )
                SliderPreferenceWidget(
                    title = stringRes("pref_panel_opacity", "Panel opacity"),
                    value = settings.playerPanelOpacity.toFloat(),
                    valueRange = 40f..255f,
                    valueLabel = "${(settings.playerPanelOpacity * 100 / 255)}%",
                    onValueChange = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerPanelOpacity = v.toInt())) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_disable_aniskip_chapter", "Disable AniSkip if chapters exist"),
                    checked = settings.disableAniSkipWithChapters,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(disableAniSkipWithChapters = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_try_hw", "Try hardware decoding"),
                    checked = settings.playerTryHw,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerTryHw = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_use_yuv420p_title", "Use YUV420P pixel format"),
                    checked = settings.playerUseYuv420p,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerUseYuv420p = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_detect_op_ed", "Detect openings/endings (experimental)"),
                    checked = settings.playerDetectOpEd,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerDetectOpEd = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_player_smooth_seek", "Precise seeking"),
                    checked = settings.playerSmoothSeek,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerSmoothSeek = v)) } },
                )
                ListPreferenceWidget(
                    title = stringRes("pref_skip_length", "Double tap to skip length"),
                    selectedValue = settings.playerSkipLengthSec,
                    entries = listOf(3, 5, 10, 15, 20, 30).map { it to "${it}s" },
                    onValueSelected = { sec -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerSkipLengthSec = sec)) } },
                )
                ListPreferenceWidget(
                    title = stringRes("pref_center_double_tap", "Double tap (center)"),
                    selectedValue = settings.playerCenterDoubleTap,
                    entries = PlayerTapAction.entries.map { it to it.localizedLabel() },
                    onValueSelected = { act -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerCenterDoubleTap = act)) } },
                )
            }
        }
        HorizontalDivider()

        PreferenceGroupHeader(stringRes("desktop_mpv_config_editor", "mpv.conf & input.conf"))
        HighlightableSection("player_mpv_conf", highlightedKey) {
            Column {
                SwitchPreferenceWidget(
                    title = stringRes("pref_always_use_external_player", "Always use external player"),
                    checked = settings.useExternalPlayerByDefault,
                    onCheckedChanged = { v ->
                        appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(useExternalPlayerByDefault = v)) }
                    },
                )
                SwitchPreferenceWidget(
                    title = stringRes("desktop_mpv_conf_enable", "Apply mpv.conf & input.conf"),
                    checked = settings.mpvConfEnabled,
                    onCheckedChanged = { v ->
                        appState.settingsStore.update { it.copy(mpvConfEnabled = v) }
                    },
                )
                TextPreferenceWidget(
                    title = stringRes("desktop_mpv_config_editor", "mpv.conf / input.conf Editor"),
                    subtitle = appState.paths.rootDir.absolutePath,
                    icon = Icons.Default.Code,
                    onClick = { showMpvConfigEditor = true },
                )
                TextPreferenceWidget(
                    title = stringRes("pref_player_editor", "Script editor"),
                    subtitle = "mpv.conf / input.conf / .lua / .glsl",
                    icon = Icons.Default.Edit,
                    onClick = { appState.push(DesktopRoute.MpvEditor) },
                )
                TextPreferenceWidget(
                    title = stringRes("pref_player_custom_button", "Custom player buttons"),
                    onClick = { appState.push(DesktopRoute.CustomButtons) },
                )
                TextPreferenceWidget(
                    title = stringRes("pref_hosters_priority", "Hoster priority"),
                    subtitle = hosterPriorityList.joinToString(", ").ifBlank {
                        stringRes("none", "None")
                    },
                    onClick = { showHosterPriorityDialog = true },
                )
                TextPreferenceWidget(
                    title = stringRes("pref_external_player_preference", "External mpv executable"),
                    subtitle = settings.mpvPath.ifBlank { "${detected.kind.name} (${detected.executable ?: "PATH"})" },
                    onClick = {
                        pickFileAsync("mpv.exe", listOf("exe")) { f ->
                            if (f != null) {
                                appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(mpvPath = f.absolutePath)) }
                            }
                        }
                    },
                )
                EditTextPreferenceWidget(
                    title = "${stringRes("pref_mpv_conf", "mpv")} (args)",
                    value = settings.mpvExtraArgs,
                    onValueConfirm = { v -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(mpvExtraArgs = v.trim())) } },
                )
            }
        }
        HorizontalDivider()

        PreferenceGroupHeader(stringRes("pref_category_torrentserver", "TorrentServer Preferences"))
        HighlightableSection("player_torrent", highlightedKey) {
            Column {
                SwitchPreferenceWidget(
                    title = stringRes("pref_player_torrents_enable", "Enable TorrServer"),
                    checked = settings.torrentServerEnabled,
                    onCheckedChanged = { v ->
                        appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(torrentServerEnabled = v)) }
                    },
                )
                EditTextPreferenceWidget(
                    title = stringRes("desktop_torrent_host", "TorrServer host"),
                    value = settings.torrentServerHost,
                    placeholder = "http://127.0.0.1",
                    enabled = settings.torrentServerEnabled,
                    onValueConfirm = { v ->
                        appState.settingsStore.update {
                            it.copy(playerExtra = it.playerExtra.copy(torrentServerHost = v.trim().ifBlank { "http://127.0.0.1" }))
                        }
                    },
                )
                EditTextPreferenceWidget(
                    title = stringRes("pref_player_torrents_port", "TorrServer port"),
                    value = settings.torrentServerPort.toString(),
                    placeholder = "8090",
                    enabled = settings.torrentServerEnabled,
                    onValueConfirm = { v ->
                        val parsed = v.filter { it.isDigit() }.toIntOrNull()?.coerceIn(1, 65535) ?: 8090
                        appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(torrentServerPort = parsed)) }
                    },
                )
                EditTextPreferenceWidget(
                    title = stringRes("username", "Username"),
                    value = settings.torrentServerUsername,
                    enabled = settings.torrentServerEnabled,
                    onValueConfirm = { v ->
                        appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(torrentServerUsername = v.trim())) }
                    },
                )
                EditTextPreferenceWidget(
                    title = stringRes("password", "Password"),
                    value = settings.torrentServerPassword,
                    isPassword = true,
                    enabled = settings.torrentServerEnabled,
                    onValueConfirm = { v ->
                        appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(torrentServerPassword = v)) }
                    },
                )
                SliderPreferenceWidget(
                    title = stringRes("desktop_torrent_cache_mb", "Cache size (MB)"),
                    value = settings.torrentServerCacheSizeMb.toFloat(),
                    valueRange = 16f..512f,
                    valueLabel = "${settings.torrentServerCacheSizeMb} MB",
                    enabled = settings.torrentServerEnabled,
                    onValueChange = { v ->
                        appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(torrentServerCacheSizeMb = v.toInt())) }
                    },
                )
                SwitchPreferenceWidget(
                    title = stringRes("desktop_torrent_preload", "Preload torrent before playing"),
                    checked = settings.torrentServerPreloadEnabled,
                    enabled = settings.torrentServerEnabled,
                    onCheckedChanged = { v ->
                        appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(torrentServerPreloadEnabled = v)) }
                    },
                )
                SliderPreferenceWidget(
                    title = stringRes("desktop_torrent_preload_pct", "Preload percent"),
                    value = settings.torrentServerPreloadPercent.toFloat(),
                    valueRange = 1f..25f,
                    steps = 23,
                    valueLabel = "${settings.torrentServerPreloadPercent}%",
                    enabled = settings.torrentServerEnabled && settings.torrentServerPreloadEnabled,
                    onValueChange = { v ->
                        appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(torrentServerPreloadPercent = v.toInt())) }
                    },
                )
                EditTextPreferenceWidget(
                    title = stringRes("pref_torrent_trackers", "Torrent Trackers"),
                    value = settings.torrentTrackers,
                    enabled = settings.torrentServerEnabled,
                    onValueConfirm = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(torrentTrackers = v.trim())) } },
                )
                ListPreferenceWidget(
                    title = stringRes("pref_player_torrents_proxy_mode", "Proxy mode"),
                    selectedValue = settings.torrentProxyMode,
                    entries = TorrentProxyMode.entries.map { it to it.localizedLabel() },
                    enabled = settings.torrentServerEnabled,
                    onValueSelected = { mode -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(torrentProxyMode = mode)) } },
                )
                EditTextPreferenceWidget(
                    title = stringRes("pref_player_torrents_proxy_url", "Proxy URL"),
                    value = settings.torrentProxyUrl,
                    placeholder = "socks5://127.0.0.1:1080",
                    enabled = settings.torrentServerEnabled && settings.torrentProxyMode != TorrentProxyMode.NONE,
                    onValueConfirm = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(torrentProxyUrl = v.trim())) } },
                )
                TextPreferenceWidget(
                    title = if (testingTorrent) {
                        stringRes("loading", "Testing…")
                    } else {
                        stringRes("desktop_torrent_test_connection", "Test TorrServer connection")
                    },
                    subtitle = torrentTestResult.ifBlank {
                        TorrentServerConfig.fromSettings(settings).baseUrl
                    },
                    enabled = settings.torrentServerEnabled && !testingTorrent,
                    onClick = {
                        scope.launch {
                            testingTorrent = true
                            torrentTestResult = strings.getOrDefault("desktop_torrent_connecting", "Connecting…")
                            val cfg = TorrentServerConfig.fromSettings(settings)
                            val res = withContext(Dispatchers.IO) {
                                TorrentStreamService(appState.networkHelper.client).testConnection(cfg)
                            }
                            torrentTestResult = res.fold(
                                onSuccess = {
                                    "${strings.getOrDefault("desktop_torrent_test_ok", "Connected")}: $it"
                                },
                                onFailure = {
                                    "${strings.getOrDefault("desktop_torrent_test_fail", "Failed")}: ${it.message}"
                                },
                            )
                            testingTorrent = false
                        }
                    },
                )
            }
        }
    }

    if (showMpvConfigEditor) {
        PlayerSettingsEditorScreen(appState = appState, onDismiss = { showMpvConfigEditor = false })
    }

    if (showHosterPriorityDialog) {
        HosterPriorityDialog(
            initialPriorities = hosterPriorityList,
            onConfirm = { list ->
                hosterPriorityList = list
                runCatching {
                    hosterPriorityFile.parentFile?.mkdirs()
                    hosterPriorityFile.writeText(list.joinToString("\n"), Charsets.UTF_8)
                }
                showHosterPriorityDialog = false
            },
            onDismissRequest = { showHosterPriorityDialog = false },
        )
    }

    if (showCustomButtonsDialog) {
        CustomButtonsManagerDialog(appState) { showCustomButtonsDialog = false }
    }
}


