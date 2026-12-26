package eu.kanade.presentation.more.settings.screen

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
import eu.kanade.presentation.more.settings.screen.player.custombuttons.CustomButtonsManagerDialog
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
internal fun AdvancedSettingsPane(
    appState: DesktopAppState,
    settings: AppSettings,
    highlightedKey: String?,
) {
    val scope = rememberCoroutineScope()
    val strings = LocalStrings.current
    var fsTestResult by remember { mutableStateOf("") }
    var testingFs by remember { mutableStateOf(false) }
    var showCrashLog by remember { mutableStateOf(false) }
    var clearDbDialogType by remember { mutableStateOf<MediaType?>(null) }
    var showDebugInfo by remember { mutableStateOf(false) }
    var showWorkerInfo by remember { mutableStateOf(false) }
    val crashLogFile = remember { File(appState.paths.logsDir, "crash.log") }

    Column {
        PreferenceGroupHeader(stringRes("label_data", "Data"))
        HighlightableSection("adv_cookies", highlightedKey) {
            Column {
                TextPreferenceWidget(
                    title = stringRes("desktop_clear_cookies", "Clear cookies"),
                    subtitle = stringRes("pref_clear_cookies", "Remove all stored HTTP cookies"),
                    icon = Icons.Default.Cookie,
                    onClick = {
                        appState.networkHelper.cookieJar.removeAll()
                        appState.showMessage(strings.getOrDefault("desktop_clear_cookies_done", "Cookies cleared"))
                    },
                )
                TextPreferenceWidget(
                    title = stringRes("pref_clear_webview_data", "Clear WebView data"),
                    subtitle = stringRes("desktop_webview_data_cleared", "Cookies, cache & sessions"),
                    icon = Icons.Default.DeleteSweep,
                    onClick = {
                        scope.launch {
                            val freed = appState.clearWebViewData()
                            appState.showMessage(
                                "${strings.getOrDefault("webview_data_deleted", "Cleared")} (${formatBytes(freed)})",
                            )
                        }
                    },
                )
            }
        }
        HighlightableSection("adv_cache", highlightedKey) {
            Column {
                TextPreferenceWidget(
                    title = stringRes("pref_clear_chapter_cache", "Clear cache"),
                    subtitle = "${stringRes("pref_category_cache", "Cache")} (DEX / HTTP)",
                    icon = Icons.Default.DeleteSweep,
                    onClick = {
                        scope.launch {
                            val freed = withContext(Dispatchers.IO) { appState.clearDiskCachesInternal() }
                            appState.showMessage(
                                "${strings.getOrDefault("desktop_clear", "Cleared")}: ${formatBytes(freed)}",
                            )
                        }
                    },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_auto_clear_chapter_cache", "Clear cache on app launch"),
                    checked = settings.autoClearChapterCache,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(autoClearChapterCache = v)) } },
                )
            }
        }
        HighlightableSection("adv_clear_db", highlightedKey) {
            Column {
                TextPreferenceWidget(
                    title = stringRes("pref_clear_anime_database", "Clear Anime database"),
                    subtitle = stringRes(
                        "pref_clear_anime_database_summary",
                        "Delete history for anime that are not saved in your library",
                    ),
                    icon = Icons.Default.Delete,
                    onClick = { clearDbDialogType = MediaType.ANIME },
                )
                TextPreferenceWidget(
                    title = stringRes("pref_clear_manga_database", "Clear Manga database"),
                    subtitle = stringRes(
                        "pref_clear_manga_database_summary",
                        "Delete history for manga that are not saved in your library",
                    ),
                    icon = Icons.Default.Delete,
                    onClick = { clearDbDialogType = MediaType.MANGA },
                )
                TextPreferenceWidget(
                    title = stringRes("pref_reset_viewer_flags", "Reset per-series reader settings"),
                    subtitle = stringRes(
                        "pref_reset_viewer_flags_summary",
                        "Resets reading mode and orientation of all series",
                    ),
                    icon = Icons.Default.Refresh,
                    onClick = {
                        appState.resetViewerFlags()
                        appState.showMessage(strings.getOrDefault("pref_reset_viewer_flags_success", "Reset"))
                    },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_disallow_non_ascii_filenames", "Disallow non-ASCII filenames"),
                    checked = settings.disallowNonAsciiFilenames,
                    onCheckedChanged = { v ->
                        appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(disallowNonAsciiFilenames = v)) }
                    },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_enable_chapter_name_hash", "Enable chapter name hash suffix"),
                    checked = settings.enableChapterNameHash,
                    onCheckedChanged = { v ->
                        appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(enableChapterNameHash = v)) }
                    },
                )
            }
        }

        HorizontalDivider()
        PreferenceGroupHeader(stringRes("desktop_debug_info", "Diagnostics"))
        HighlightableSection("adv_logs", highlightedKey) {
            Column {
                TextPreferenceWidget(
                    title = stringRes("desktop_log_viewer", "Log viewer"),
                    subtitle = crashLogFile.name,
                    icon = Icons.Default.BugReport,
                    onClick = { showCrashLog = true },
                )
                TextPreferenceWidget(
                    title = stringRes("desktop_debug_info", "Debug info"),
                    subtitle = "${DesktopAppState.APP_VERSION} • ${System.getProperty("os.name")}",
                    icon = Icons.Default.Info,
                    onClick = { showDebugInfo = true },
                )
                TextPreferenceWidget(
                    title = stringRes("desktop_worker_info", "Background jobs"),
                    subtitle = stringRes(
                        "desktop_worker_info_summary",
                        "Library updater, downloads, backup, sync & RPC status",
                    ),
                    icon = Icons.Default.Schedule,
                    onClick = { showWorkerInfo = true },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_verbose_logging", "Verbose logging"),
                    checked = settings.verboseLogging,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(verboseLogging = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_redact_sensitive_headers", "Redact sensitive headers"),
                    checked = settings.redactSensitiveHeaders,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(redactSensitiveHeaders = v)) } },
                )
            }
        }

        HorizontalDivider()
        PreferenceGroupHeader(stringRes("label_network", "Networking"))
        HighlightableSection("adv_network", highlightedKey) {
            Column {
                ListPreferenceWidget(
                    title = stringRes("pref_dns_over_https", "DNS over HTTPS (DoH)"),
                    selectedValue = settings.dohProvider,
                    entries = DohProviderOption.entries.map { it to it.localizedLabel() },
                    onValueSelected = { opt -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(dohProvider = opt)) } },
                )
                EditTextPreferenceWidget(
                    title = stringRes("pref_doh_custom_url", "Custom DoH URL"),
                    value = settings.dohCustomUrl,
                    placeholder = "https://dns.example/dns-query",
                    onValueConfirm = { u -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(dohCustomUrl = u.trim())) } },
                )
                EditTextPreferenceWidget(
                    title = stringRes("pref_doh_custom_bootstrap", "Custom DoH bootstrap hosts"),
                    value = settings.dohCustomBootstrap,
                    placeholder = "1.1.1.1,8.8.8.8",
                    onValueConfirm = { b -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(dohCustomBootstrap = b.trim())) } },
                )
                EditTextPreferenceWidget(
                    title = stringRes("pref_user_agent_string", "Default user agent string"),
                    value = settings.customUserAgent,
                    placeholder = stringRes("label_default", "Default"),
                    onValueConfirm = { ua ->
                        appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(customUserAgent = ua.trim())) }
                        appState.showMessage(strings.getOrDefault("action_save", "Saved"))
                    },
                )
                SwitchPreferenceWidget(
                    title = "FlareSolverr",
                    subtitle = stringRes("theme_cloudflare", "Cloudflare"),
                    checked = settings.enableFlareSolverr,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(enableFlareSolverr = v)) } },
                )
                EditTextPreferenceWidget(
                    title = "FlareSolverr URL",
                    value = settings.flareSolverrUrl,
                    placeholder = "http://localhost:8191/v1",
                    enabled = settings.enableFlareSolverr,
                    onValueConfirm = { u -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(flareSolverrUrl = u.trim())) } },
                )
                EditTextPreferenceWidget(
                    title = "FlareSolverr Timeout (ms)",
                    value = settings.flareSolverrTimeoutMs.toString(),
                    enabled = settings.enableFlareSolverr,
                    onValueConfirm = { t ->
                        val parsed = t.filter { it.isDigit() }.toIntOrNull()?.coerceAtLeast(10_000) ?: 30_000
                        appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(flareSolverrTimeoutMs = parsed)) }
                    },
                )
                TextPreferenceWidget(
                    title = if (testingFs) stringRes("loading", "Testing…") else "Test FlareSolverr",
                    subtitle = fsTestResult.ifBlank { settings.flareSolverrUrl },
                    enabled = !testingFs && settings.flareSolverrUrl.isNotBlank(),
                    onClick = {
                        scope.launch {
                            testingFs = true
                            fsTestResult = strings.getOrDefault("loading", "Testing…")
                            val res = testFlareSolverr(settings.flareSolverrUrl.trim(), appState.networkHelper.client)
                            fsTestResult = res.fold(
                                onSuccess = { "OK: $it" },
                                onFailure = { "Error: ${it.message}" },
                            )
                            testingFs = false
                        }
                    },
                )
            }
        }

        HorizontalDivider()
        PreferenceGroupHeader(stringRes("data_saver", "Data saver"))
        HighlightableSection("adv_datasaver", highlightedKey) {
            Column {
                ListPreferenceWidget(
                    title = stringRes("data_saver", "Data saver"),
                    selectedValue = settings.dataSaverMode,
                    entries = DataSaverMode.entries.map { it to it.localizedLabel() },
                    onValueSelected = { mode -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(dataSaverMode = mode)) } },
                )
                if (settings.dataSaverMode != DataSaverMode.NONE) {
                    if (settings.dataSaverMode == DataSaverMode.BANDWIDTH_HERO) {
                        EditTextPreferenceWidget(
                            title = "Bandwidth Hero URL",
                            value = settings.dataSaverServerUrl,
                            onValueConfirm = { u ->
                                appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(dataSaverServerUrl = u.trim())) }
                            },
                        )
                    }
                    SliderPreferenceWidget(
                        title = stringRes("data_saver_image_quality", "Image quality"),
                        value = settings.dataSaverQuality.toFloat(),
                        valueRange = 20f..100f,
                        valueLabel = "${settings.dataSaverQuality}%",
                        onValueChange = { v ->
                            appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(dataSaverQuality = v.toInt())) }
                        },
                    )
                    SwitchPreferenceWidget(
                        title = stringRes("pref_grayscale", "Grayscale"),
                        checked = settings.dataSaverGrayscale,
                        onCheckedChanged = { v -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(dataSaverGrayscale = v)) } },
                    )
                    SwitchPreferenceWidget(
                        title = stringRes("data_saver_downloader", "Use data saver in downloader"),
                        checked = settings.dataSaverDownloader,
                        onCheckedChanged = { v -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(dataSaverDownloader = v)) } },
                    )
                    SwitchPreferenceWidget(
                        title = stringRes("data_saver_ignore_jpeg", "Ignore JPEG images"),
                        checked = settings.dataSaverIgnoreJpeg,
                        onCheckedChanged = { v -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(dataSaverIgnoreJpeg = v)) } },
                    )
                    SwitchPreferenceWidget(
                        title = stringRes("data_saver_ignore_gif", "Ignore GIF animations"),
                        checked = settings.dataSaverIgnoreGif,
                        onCheckedChanged = { v -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(dataSaverIgnoreGif = v)) } },
                    )
                    SwitchPreferenceWidget(
                        title = stringRes("data_saver_image_format", "Compress to JPEG"),
                        checked = settings.dataSaverImageFormat,
                        onCheckedChanged = { v -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(dataSaverImageFormat = v)) } },
                    )
                }
            }
        }
    }

    clearDbDialogType?.let { type ->
        ClearDatabaseDialog(appState = appState, initialType = type) { clearDbDialogType = null }
    }

    if (showWorkerInfo) {
        WorkerInfoDialog(appState = appState, onDismiss = { showWorkerInfo = false })
    }

    if (showDebugInfo) {
        val infoText = remember(showDebugInfo) { buildDebugInfoText(appState) }
        AlertDialog(
            onDismissRequest = { showDebugInfo = false },
            title = { Text(stringRes("desktop_debug_info", "Debug info")) },
            text = {
                Text(
                    infoText,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                )
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        runCatching {
                            Toolkit.getDefaultToolkit().systemClipboard.setContents(
                                StringSelection(infoText),
                                null,
                            )
                        }
                        appState.showMessage(strings.getOrDefault("action_copy_to_clipboard", "Copied"))
                    },
                ) { Text(stringRes("action_copy_to_clipboard", "Copy")) }
            },
            confirmButton = {
                TextButton(onClick = { showDebugInfo = false }) { Text(stringRes("action_close", "Close")) }
            },
        )
    }

    if (showCrashLog) {
        var logFilter by remember { mutableStateOf("") }
        var logTick by remember { mutableIntStateOf(0) }
        val logScroll = rememberScrollState()
        val rawLog = remember(showCrashLog, logTick) {
            if (crashLogFile.exists()) {
                runCatching { crashLogFile.readText(Charsets.UTF_8).takeLast(30_000) }
                    .getOrDefault("Could not read crash.log")
            } else {
                "No crash.log at ${crashLogFile.absolutePath}"
            }
        }
        val displayedLog = remember(rawLog, logFilter) {
            val q = logFilter.trim().lowercase(Locale.ROOT)
            if (q.isEmpty()) {
                rawLog
            } else {
                rawLog.lineSequence().filter { it.lowercase(Locale.ROOT).contains(q) }.joinToString("\n")
                    .ifBlank { "(No matches)" }
            }
        }
        AlertDialog(
            onDismissRequest = { showCrashLog = false },
            title = { Text(stringRes("desktop_log_viewer", "Log viewer (crash.log)")) },
            text = {
                Column(
                    modifier = Modifier.width(620.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = logFilter,
                        onValueChange = { logFilter = it },
                        placeholder = { Text(stringRes("action_filter", "Filter…")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Box(modifier = Modifier.fillMaxWidth().height(340.dp)) {
                        Text(
                            text = displayedLog,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            modifier = Modifier.fillMaxSize().verticalScroll(logScroll).padding(end = 10.dp),
                        )
                        DesktopVerticalScrollbar(logScroll)
                    }
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = {
                            runCatching {
                                Toolkit.getDefaultToolkit().systemClipboard.setContents(
                                    StringSelection(rawLog),
                                    null,
                                )
                            }
                            appState.showMessage(strings.getOrDefault("action_copy_to_clipboard", "Copied"))
                        },
                    ) { Text(stringRes("action_copy_to_clipboard", "Copy")) }
                    TextButton(
                        onClick = {
                            pickFileAsync(
                                title = strings.getOrDefault("pref_dump_crash_logs", "Export log"),
                                extensions = listOf("txt", "log"),
                                saveMode = true,
                                defaultName = "animetail-crash.log",
                            ) { file ->
                                if (file != null) {
                                    runCatching { file.writeText(rawLog, Charsets.UTF_8) }
                                    appState.showMessage(strings.getOrDefault("action_save", "Saved"))
                                }
                            }
                        },
                    ) { Text(stringRes("action_save", "Export")) }
                    TextButton(
                        onClick = {
                            runCatching { if (crashLogFile.exists()) crashLogFile.delete() }
                            logTick++
                            appState.showMessage(strings.getOrDefault("desktop_clear", "Cleared"))
                        },
                    ) { Text(stringRes("desktop_clear", "Clear")) }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCrashLog = false }) { Text(stringRes("action_close", "Close")) }
            },
        )
    }
}


