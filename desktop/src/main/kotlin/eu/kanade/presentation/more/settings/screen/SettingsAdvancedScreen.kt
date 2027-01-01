package eu.kanade.presentation.more.settings.screen

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cookie
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.core.DataSaverMode
import com.animetail.desktop.core.DohProviderOption
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.i18n.LocalStrings
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.network.testFlareSolverr
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.more.settings.Preference
import eu.kanade.presentation.more.settings.PreferenceScreen
import eu.kanade.presentation.more.settings.screen.advanced.ClearAnimeDatabaseDialog
import eu.kanade.presentation.more.settings.screen.advanced.ClearDatabaseDialog
import eu.kanade.presentation.more.settings.screen.debug.LogViewerScreen
import eu.kanade.presentation.more.settings.screen.debug.WorkerInfoDialog
import eu.kanade.presentation.more.settings.screen.debug.buildDebugInfoText
import eu.kanade.presentation.more.settings.screen.player.rememberSwitchPref
import eu.kanade.tachiyomi.util.CrashLogUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.BugReport
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.io.File

/**
 * 1:1 Android `SettingsAdvancedScreen` on `PreferenceScreen`.
 */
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

    val dohEntries = DohProviderOption.entries.associateWith {
        if (it == DohProviderOption.CUSTOM) "Custom" else it.localizedLabel()
    }
    val dataSaverEntries = DataSaverMode.entries.associateWith { it.localizedLabel() }
    val cookiesClearedMsg = strings.getOrDefault("desktop_clear_cookies_done", "Cookies cleared")
    val webviewClearedMsg = strings.getOrDefault("webview_data_deleted", "Cleared")
    val clearedMsg = strings.getOrDefault("desktop_clear", "Cleared")
    val resetMsg = strings.getOrDefault("pref_reset_viewer_flags_success", "Reset")
    val savedMsg = strings.getOrDefault("action_save", "Saved")
    val testingMsg = strings.getOrDefault("loading", "Testing…")

    val flareSolverrTimeoutEntries = mapOf(
        10_000 to "10s",
        30_000 to "30s",
        60_000 to "1m",
        90_000 to "1.5m",
        120_000 to "2m",
    )
    val dataSaverQualityEntries = listOf(10, 20, 40, 50, 70, 80, 90, 95).associateWith { "$it%" }
    val dataSaverItems = buildList<Preference.PreferenceItem<*>> {
        add(
            Preference.PreferenceItem.ListPreference(
                value = settings.dataSaverMode,
                entries = dataSaverEntries,
                title = stringRes("data_saver", "Data saver"),
                subtitle = stringRes("data_saver_summary", "Compress images via proxy service"),
                onValueChanged = { mode ->
                    appState.settingsStore.update {
                        it.copy(appExtra = it.appExtra.copy(dataSaverMode = mode))
                    }
                    true
                },
            ),
        )
        add(
            Preference.PreferenceItem.EditTextPreference(
                value = settings.dataSaverServerUrl,
                title = stringRes("bandwidth_data_saver_server", "Bandwidth Hero URL"),
                subtitle = stringRes("data_saver_server_summary", settings.dataSaverServerUrl),
                enabled = settings.dataSaverMode == DataSaverMode.BANDWIDTH_HERO,
                canBeBlank = true,
                onValueChanged = { u ->
                    appState.settingsStore.update {
                        it.copy(appExtra = it.appExtra.copy(dataSaverServerUrl = u.trim()))
                    }
                    true
                },
            ),
        )
        add(
            rememberSwitchPref(
                key = "data_saver_downloader",
                checked = settings.dataSaverDownloader,
                title = stringRes("data_saver_downloader", "Use data saver in downloader"),
                enabled = settings.dataSaverMode != DataSaverMode.NONE,
                onSet = { v ->
                    appState.settingsStore.update {
                        it.copy(appExtra = it.appExtra.copy(dataSaverDownloader = v))
                    }
                },
            ),
        )
        add(
            rememberSwitchPref(
                key = "data_saver_ignore_jpeg",
                checked = settings.dataSaverIgnoreJpeg,
                title = stringRes("data_saver_ignore_jpeg", "Ignore JPEG images"),
                enabled = settings.dataSaverMode != DataSaverMode.NONE,
                onSet = { v ->
                    appState.settingsStore.update {
                        it.copy(appExtra = it.appExtra.copy(dataSaverIgnoreJpeg = v))
                    }
                },
            ),
        )
        add(
            rememberSwitchPref(
                key = "data_saver_ignore_gif",
                checked = settings.dataSaverIgnoreGif,
                title = stringRes("data_saver_ignore_gif", "Ignore GIF animations"),
                enabled = settings.dataSaverMode != DataSaverMode.NONE,
                onSet = { v ->
                    appState.settingsStore.update {
                        it.copy(appExtra = it.appExtra.copy(dataSaverIgnoreGif = v))
                    }
                },
            ),
        )
        add(
            Preference.PreferenceItem.ListPreference(
                value = settings.dataSaverQuality.let { q ->
                    dataSaverQualityEntries.keys.minByOrNull { kotlin.math.abs(it - q) } ?: 80
                },
                entries = dataSaverQualityEntries,
                title = stringRes("data_saver_image_quality", "Image quality"),
                subtitle = stringRes("data_saver_image_quality_summary", "${settings.dataSaverQuality}%"),
                enabled = settings.dataSaverMode != DataSaverMode.NONE,
                onValueChanged = { v ->
                    appState.settingsStore.update {
                        it.copy(appExtra = it.appExtra.copy(dataSaverQuality = v))
                    }
                    true
                },
            ),
        )
        add(
            rememberSwitchPref(
                key = "data_saver_image_format",
                checked = settings.dataSaverImageFormat,
                title = stringRes("data_saver_image_format", "Compress to JPEG"),
                subtitle = if (settings.dataSaverImageFormat) {
                    stringRes("data_saver_image_format_summary_on", "Use JPEG format")
                } else {
                    stringRes("data_saver_image_format_summary_off", "Use WebP format")
                },
                enabled =
                settings.dataSaverMode != DataSaverMode.NONE && settings.dataSaverMode != DataSaverMode.RESMUSH_IT,
                onSet = { v ->
                    appState.settingsStore.update {
                        it.copy(appExtra = it.appExtra.copy(dataSaverImageFormat = v))
                    }
                },
            ),
        )
        add(
            rememberSwitchPref(
                key = "data_saver_color_bw",
                checked = settings.dataSaverGrayscale,
                title = stringRes("data_saver_color_bw", "Grayscale"),
                enabled = settings.dataSaverMode == DataSaverMode.BANDWIDTH_HERO,
                onSet = { v ->
                    appState.settingsStore.update {
                        it.copy(appExtra = it.appExtra.copy(dataSaverGrayscale = v))
                    }
                },
            ),
        )
    }

    val reindexedMsg = strings.getOrDefault("download_cache_invalidated", "Reindexed")
    val items = listOf(
        // Top-level diagnostics (exact Android order)
        Preference.PreferenceItem.TextPreference(
            title = stringRes("pref_dump_crash_logs", "Dump crash logs"),
            subtitle = stringRes("pref_dump_crash_logs_summary", "Saves error logs to a file"),
            icon = MaterialSymbols.Rounded.BugReport,
            onClick = {
                scope.launch {
                    runCatching {
                        withContext(Dispatchers.IO) {
                            CrashLogUtil(appState.paths.logsDir).dumpLogs()
                        }
                    }.onSuccess { target ->
                        appState.showMessage(target.name)
                    }.onFailure { err ->
                        appState.showMessage("Error: ${err.message}")
                    }
                }
            },
        ),
        Preference.PreferenceItem.TextPreference(
            title = stringRes("pref_log_viewer", "Log viewer"),
            subtitle = stringRes("pref_log_viewer_summary", crashLogFile.name),
            icon = MaterialSymbols.Rounded.BugReport,
            onClick = { showCrashLog = true },
        ),
        rememberSwitchPref(
            key = "pref_verbose_logging",
            checked = settings.verboseLogging,
            title = stringRes("pref_verbose_logging", "Verbose logging"),
            subtitle = stringRes("pref_verbose_logging_summary", "Print verbose logs to file"),
            onSet = { v ->
                logcat.LogcatBridge.minPriority = if (v) {
                    logcat.LogPriority.VERBOSE
                } else {
                    logcat.LogPriority.INFO
                }
                appState.settingsStore.update {
                    it.copy(appExtra = it.appExtra.copy(verboseLogging = v))
                }
            },
        ),
        rememberSwitchPref(
            key = "pref_redact_sensitive_headers",
            checked = settings.redactSensitiveHeaders,
            title = stringRes("pref_redact_sensitive_headers", "Redact sensitive headers"),
            subtitle = stringRes("pref_redact_sensitive_headers_summary", "Hide auth headers and cookies in logs"),
            onSet = { v ->
                appState.settingsStore.update {
                    it.copy(appExtra = it.appExtra.copy(redactSensitiveHeaders = v))
                }
            },
        ),
        Preference.PreferenceItem.TextPreference(
            title = stringRes("pref_debug_info", "Debug info"),
            subtitle = "${DesktopAppState.APP_VERSION} • ${System.getProperty("os.name")}",
            icon = Icons.Default.Info,
            onClick = { showDebugInfo = true },
        ),
        Preference.PreferenceItem.TextPreference(
            title = stringRes("pref_onboarding_guide", "Onboarding guide"),
            onClick = {
                appState.settingsStore.update { it.copy(onboardingCompleted = false) }
            },
        ),
        Preference.PreferenceItem.TextPreference(
            title = stringRes("desktop_worker_info", "Background jobs"),
            subtitle = stringRes(
                "desktop_worker_info_summary",
                "Library updater, downloads, backup, sync & RPC status",
            ),
            icon = Icons.Default.Schedule,
            onClick = { showWorkerInfo = true },
        ),
        // Group 1: Data
        Preference.PreferenceGroup(
            title = stringRes("label_data", "Data"),
            preferenceItems = listOf(
                Preference.PreferenceItem.TextPreference(
                    title = stringRes("pref_invalidate_download_cache", "Invalidate download index"),
                    subtitle = stringRes(
                        "pref_invalidate_download_cache_summary",
                        "Force app to recheck downloaded chapters and episodes",
                    ),
                    icon = Icons.Default.Refresh,
                    onClick = {
                        appState.downloadManager.invalidateDownloadCache()
                        appState.showMessage(reindexedMsg)
                    },
                ),
                Preference.PreferenceItem.TextPreference(
                    title = stringRes("pref_clear_manga_database", "Clear Manga database"),
                    subtitle = stringRes(
                        "pref_clear_manga_database_summary",
                        "Delete history for manga that are not saved in your library",
                    ),
                    icon = Icons.Default.Delete,
                    onClick = { clearDbDialogType = MediaType.MANGA },
                ),
                Preference.PreferenceItem.TextPreference(
                    title = stringRes("pref_clear_anime_database", "Clear Anime database"),
                    subtitle = stringRes(
                        "pref_clear_anime_database_summary",
                        "Delete history for anime that are not saved in your library",
                    ),
                    icon = Icons.Default.Delete,
                    onClick = { clearDbDialogType = MediaType.ANIME },
                ),
            ),
        ),
        // Group 2: Networking
        Preference.PreferenceGroup(
            title = stringRes("label_network", "Networking"),
            preferenceItems = listOf(
                Preference.PreferenceItem.TextPreference(
                    title = stringRes("pref_clear_cookies", "Clear cookies"),
                    icon = Icons.Default.Cookie,
                    onClick = {
                        appState.networkHelper.cookieJar.removeAll()
                        appState.showMessage(cookiesClearedMsg)
                    },
                ),
                Preference.PreferenceItem.TextPreference(
                    title = stringRes("pref_clear_webview_data", "Clear WebView data"),
                    icon = Icons.Default.DeleteSweep,
                    onClick = {
                        scope.launch {
                            val freed = appState.clearWebViewData()
                            appState.showMessage("$webviewClearedMsg (${formatBytes(freed)})")
                        }
                    },
                ),
                Preference.PreferenceItem.ListPreference(
                    value = settings.dohProvider,
                    entries = dohEntries,
                    title = stringRes("pref_dns_over_https", "DNS over HTTPS (DoH)"),
                    onValueChanged = { opt ->
                        appState.settingsStore.update {
                            it.copy(appExtra = it.appExtra.copy(dohProvider = opt))
                        }
                        true
                    },
                ),
                Preference.PreferenceItem.EditTextPreference(
                    value = settings.dohCustomUrl,
                    title = stringRes("pref_doh_custom_url", "Custom DoH URL"),
                    subtitle = settings.dohCustomUrl.ifBlank { "https://dns.example/dns-query" },
                    enabled = settings.dohProvider == DohProviderOption.CUSTOM,
                    canBeBlank = true,
                    onValueChanged = { u ->
                        appState.settingsStore.update {
                            it.copy(appExtra = it.appExtra.copy(dohCustomUrl = u.trim()))
                        }
                        true
                    },
                ),
                Preference.PreferenceItem.EditTextPreference(
                    value = settings.dohCustomBootstrap,
                    title = stringRes("pref_doh_custom_bootstrap", "Custom DoH bootstrap hosts"),
                    subtitle = settings.dohCustomBootstrap.ifBlank { "1.1.1.1,8.8.8.8" },
                    enabled = settings.dohProvider == DohProviderOption.CUSTOM,
                    canBeBlank = true,
                    onValueChanged = { b ->
                        appState.settingsStore.update {
                            it.copy(appExtra = it.appExtra.copy(dohCustomBootstrap = b.trim()))
                        }
                        true
                    },
                ),
                Preference.PreferenceItem.EditTextPreference(
                    value = settings.customUserAgent,
                    title = stringRes("pref_user_agent_string", "Default user agent string"),
                    subtitle = settings.customUserAgent.ifBlank { stringRes("label_default", "Default") },
                    canBeBlank = true,
                    onValueChanged = { ua ->
                        appState.settingsStore.update {
                            it.copy(appExtra = it.appExtra.copy(customUserAgent = ua.trim()))
                        }
                        appState.showMessage(savedMsg)
                        true
                    },
                ),
                Preference.PreferenceItem.TextPreference(
                    title = stringRes("pref_reset_user_agent_string", "Reset default user agent string"),
                    enabled = settings.customUserAgent.isNotBlank(),
                    onClick = {
                        appState.settingsStore.update {
                            it.copy(appExtra = it.appExtra.copy(customUserAgent = ""))
                        }
                        appState.showMessage(resetMsg)
                    },
                ),
                rememberSwitchPref(
                    key = "pref_enable_flare_solverr",
                    checked = settings.enableFlareSolverr,
                    title = stringRes("pref_enable_flare_solverr", "Enable FlareSolverr"),
                    subtitle = stringRes("theme_cloudflare", "Cloudflare"),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(appExtra = it.appExtra.copy(enableFlareSolverr = v))
                        }
                    },
                ),
                Preference.PreferenceItem.EditTextPreference(
                    value = settings.flareSolverrUrl,
                    title = stringRes("pref_flare_solverr_url", "FlareSolverr URL"),
                    subtitle = settings.flareSolverrUrl.ifBlank { "http://localhost:8191/v1" },
                    enabled = settings.enableFlareSolverr,
                    canBeBlank = true,
                    onValueChanged = { u ->
                        appState.settingsStore.update {
                            it.copy(appExtra = it.appExtra.copy(flareSolverrUrl = u.trim()))
                        }
                        true
                    },
                ),
                Preference.PreferenceItem.ListPreference(
                    value = settings.flareSolverrTimeoutMs.let { ms ->
                        flareSolverrTimeoutEntries.keys.minByOrNull { kotlin.math.abs(it - ms) } ?: 30_000
                    },
                    entries = flareSolverrTimeoutEntries,
                    title = stringRes("pref_flare_solverr_timeout", "FlareSolverr timeout"),
                    enabled = settings.enableFlareSolverr,
                    onValueChanged = { parsed ->
                        appState.settingsStore.update {
                            it.copy(appExtra = it.appExtra.copy(flareSolverrTimeoutMs = parsed))
                        }
                        true
                    },
                ),
                Preference.PreferenceItem.TextPreference(
                    title = if (testingFs) {
                        stringRes("loading", "Testing…")
                    } else {
                        stringRes("pref_test_flare_solverr_and_update_user_agent", "Test FlareSolverr")
                    },
                    subtitle = fsTestResult.ifBlank { settings.flareSolverrUrl },
                    enabled = !testingFs && settings.enableFlareSolverr && settings.flareSolverrUrl.isNotBlank(),
                    onClick = {
                        scope.launch {
                            testingFs = true
                            fsTestResult = testingMsg
                            val res = testFlareSolverr(settings.flareSolverrUrl.trim(), appState.networkHelper.client)
                            fsTestResult = res.fold(
                                onSuccess = { "OK: $it" },
                                onFailure = { "Error: ${it.message}" },
                            )
                            testingFs = false
                        }
                    },
                ),
            ),
        ),
        // Group 3: Library
        Preference.PreferenceGroup(
            title = stringRes("label_library", "Library"),
            preferenceItems = listOf(
                Preference.PreferenceItem.TextPreference(
                    title = stringRes("pref_refresh_library_covers", "Refresh library covers"),
                    icon = Icons.Default.Refresh,
                    onClick = {
                        scope.launch {
                            val count = appState.refreshAllLibraryCovers()
                            appState.showMessage(
                                strings.getOrDefault("desktop_covers_refreshed", "Covers refreshed: %d", count),
                            )
                        }
                    },
                ),
                Preference.PreferenceItem.TextPreference(
                    title = stringRes("pref_reset_viewer_flags", "Reset per-series reader settings"),
                    subtitle = stringRes(
                        "pref_reset_viewer_flags_summary",
                        "Resets reading mode and orientation of all series",
                    ),
                    icon = Icons.Default.Refresh,
                    onClick = {
                        appState.resetViewerFlags()
                        appState.showMessage(resetMsg)
                    },
                ),
                rememberSwitchPref(
                    key = "pref_update_library_manga_titles",
                    checked = settings.updateLibraryMangaTitles,
                    title = stringRes("pref_update_library_manga_titles", "Update titles to match source"),
                    subtitle = stringRes(
                        "pref_update_library_manga_titles_summary",
                        "Overwrites custom or outdated titles on library refresh",
                    ),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(appExtra = it.appExtra.copy(updateLibraryMangaTitles = v))
                        }
                    },
                ),
                rememberSwitchPref(
                    key = "pref_disallow_non_ascii_filenames",
                    checked = settings.disallowNonAsciiFilenames,
                    title = stringRes("pref_disallow_non_ascii_filenames", "Disallow non-ASCII filenames"),
                    subtitle = stringRes(
                        "pref_disallow_non_ascii_filenames_details",
                        "Ensures compatibility with strict filesystems",
                    ),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(appExtra = it.appExtra.copy(disallowNonAsciiFilenames = v))
                        }
                    },
                ),
                rememberSwitchPref(
                    key = "pref_enable_chapter_name_hash",
                    checked = settings.enableChapterNameHash,
                    title = stringRes("pref_enable_chapter_name_hash", "Enable chapter name hash suffix"),
                    subtitle = stringRes(
                        "pref_enable_chapter_name_hash_details",
                        "Avoids collisions between similarly named chapters",
                    ),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(appExtra = it.appExtra.copy(enableChapterNameHash = v))
                        }
                    },
                ),
            ),
        ),
        // Group 4: Reader
        Preference.PreferenceGroup(
            title = stringRes("pref_category_reader", "Reader"),
            preferenceItems = listOf(
                rememberSwitchPref(
                    key = "pref_high_quality_renderer",
                    checked = settings.highQualityRenderer,
                    title = stringRes("pref_high_quality_renderer", "High quality renderer"),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(appExtra = it.appExtra.copy(highQualityRenderer = v))
                        }
                    },
                ),
            ),
        ),
        // Group 5: Extensions
        Preference.PreferenceGroup(
            title = stringRes("label_extensions", "Extensions"),
            preferenceItems = listOf(
                Preference.PreferenceItem.TextPreference(
                    title = stringRes("ext_revoke_trust", "Revoke trusted unknown extensions"),
                    onClick = {
                        val revoked = appState.extensionManager.revokeAllExtensionTrust()
                        appState.showMessage("$clearedMsg: $revoked")
                    },
                ),
            ),
        ),
        // Group 6: Data saver
        Preference.PreferenceGroup(
            title = stringRes("data_saver", "Data saver"),
            preferenceItems = dataSaverItems,
        ),
    )

    PreferenceScreen(items = items)

    clearDbDialogType?.let { type ->
        if (type == MediaType.ANIME) {
            ClearAnimeDatabaseDialog(appState = appState) { clearDbDialogType = null }
        } else {
            ClearDatabaseDialog(appState = appState, initialType = type) { clearDbDialogType = null }
        }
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
        LogViewerScreen(appState = appState, onDismiss = { showCrashLog = false })
    }
}
