package eu.kanade.presentation.more.settings.screen

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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

    val dataSaverItems = buildList<Preference.PreferenceItem<*>> {
        add(
            Preference.PreferenceItem.ListPreference(
                value = settings.dataSaverMode,
                entries = dataSaverEntries,
                title = stringRes("data_saver", "Data saver"),
                onValueChanged = { mode ->
                    appState.settingsStore.update {
                        it.copy(appExtra = it.appExtra.copy(dataSaverMode = mode))
                    }
                    true
                },
            ),
        )
        if (settings.dataSaverMode != DataSaverMode.NONE) {
            if (settings.dataSaverMode == DataSaverMode.BANDWIDTH_HERO) {
                add(
                    Preference.PreferenceItem.EditTextPreference(
                        value = settings.dataSaverServerUrl,
                        title = "Bandwidth Hero URL",
                        canBeBlank = true,
                        onValueChanged = { u ->
                            appState.settingsStore.update {
                                it.copy(appExtra = it.appExtra.copy(dataSaverServerUrl = u.trim()))
                            }
                            true
                        },
                    ),
                )
            }
            add(
                Preference.PreferenceItem.SliderPreference(
                    value = settings.dataSaverQuality.coerceIn(20, 100),
                    valueRange = 20..100,
                    steps = 0,
                    title = stringRes("data_saver_image_quality", "Image quality"),
                    subtitle = "${settings.dataSaverQuality}%",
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
                    key = "data_saver_grayscale",
                    checked = settings.dataSaverGrayscale,
                    title = stringRes("pref_grayscale", "Grayscale"),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(appExtra = it.appExtra.copy(dataSaverGrayscale = v))
                        }
                    },
                ),
            )
            add(
                rememberSwitchPref(
                    key = "data_saver_downloader",
                    checked = settings.dataSaverDownloader,
                    title = stringRes("data_saver_downloader", "Use data saver in downloader"),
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
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(appExtra = it.appExtra.copy(dataSaverIgnoreGif = v))
                        }
                    },
                ),
            )
            add(
                rememberSwitchPref(
                    key = "data_saver_image_format",
                    checked = settings.dataSaverImageFormat,
                    title = stringRes("data_saver_image_format", "Compress to JPEG"),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(appExtra = it.appExtra.copy(dataSaverImageFormat = v))
                        }
                    },
                ),
            )
        }
    }

    val items = listOf(
        Preference.PreferenceGroup(
            title = stringRes("label_data", "Data"),
            preferenceItems = listOf(
                Preference.PreferenceItem.TextPreference(
                    title = stringRes("desktop_clear_cookies", "Clear cookies"),
                    subtitle = stringRes("pref_clear_cookies", "Remove all stored HTTP cookies"),
                    icon = Icons.Default.Cookie,
                    onClick = {
                        appState.networkHelper.cookieJar.removeAll()
                        appState.showMessage(cookiesClearedMsg)
                    },
                ),
                Preference.PreferenceItem.TextPreference(
                    title = stringRes("pref_clear_webview_data", "Clear WebView data"),
                    subtitle = stringRes("desktop_webview_data_cleared", "Cookies, cache & sessions"),
                    icon = Icons.Default.DeleteSweep,
                    onClick = {
                        scope.launch {
                            val freed = appState.clearWebViewData()
                            appState.showMessage("$webviewClearedMsg (${formatBytes(freed)})")
                        }
                    },
                ),
                Preference.PreferenceItem.TextPreference(
                    title = stringRes("pref_clear_chapter_cache", "Clear cache"),
                    subtitle = "${stringRes("pref_category_cache", "Cache")} (DEX / HTTP)",
                    icon = Icons.Default.DeleteSweep,
                    onClick = {
                        scope.launch {
                            val freed = withContext(Dispatchers.IO) { appState.clearDiskCachesInternal() }
                            appState.showMessage("$clearedMsg: ${formatBytes(freed)}")
                        }
                    },
                ),
                rememberSwitchPref(
                    key = "pref_auto_clear_chapter_cache",
                    checked = settings.autoClearChapterCache,
                    title = stringRes("pref_auto_clear_chapter_cache", "Clear cache on app launch"),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(appExtra = it.appExtra.copy(autoClearChapterCache = v))
                        }
                    },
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
                    key = "pref_disallow_non_ascii_filenames",
                    checked = settings.disallowNonAsciiFilenames,
                    title = stringRes("pref_disallow_non_ascii_filenames", "Disallow non-ASCII filenames"),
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
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(appExtra = it.appExtra.copy(enableChapterNameHash = v))
                        }
                    },
                ),
                Preference.PreferenceItem.TextPreference(
                    title = stringRes("ext_revoke_trust", "Revoke trusted unknown extensions"),
                    onClick = {
                        val revoked = appState.extensionManager.revokeAllExtensionTrust()
                        appState.showMessage("$clearedMsg: $revoked")
                    },
                ),
            ),
        ),
        Preference.PreferenceGroup(
            title = stringRes("desktop_debug_info", "Diagnostics"),
            preferenceItems = listOf(
                Preference.PreferenceItem.TextPreference(
                    title = stringRes("desktop_log_viewer", "Log viewer"),
                    subtitle = crashLogFile.name,
                    icon = Icons.Default.BugReport,
                    onClick = { showCrashLog = true },
                ),
                Preference.PreferenceItem.TextPreference(
                    title = stringRes("desktop_debug_info", "Debug info"),
                    subtitle = "${DesktopAppState.APP_VERSION} • ${System.getProperty("os.name")}",
                    icon = Icons.Default.Info,
                    onClick = { showDebugInfo = true },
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
                rememberSwitchPref(
                    key = "pref_verbose_logging",
                    checked = settings.verboseLogging,
                    title = stringRes("pref_verbose_logging", "Verbose logging"),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(appExtra = it.appExtra.copy(verboseLogging = v))
                        }
                    },
                ),
                rememberSwitchPref(
                    key = "pref_redact_sensitive_headers",
                    checked = settings.redactSensitiveHeaders,
                    title = stringRes("pref_redact_sensitive_headers", "Redact sensitive headers"),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(appExtra = it.appExtra.copy(redactSensitiveHeaders = v))
                        }
                    },
                ),
            ),
        ),
        Preference.PreferenceGroup(
            title = stringRes("label_network", "Networking"),
            preferenceItems = listOf(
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
                    key = "enable_flaresolverr",
                    checked = settings.enableFlareSolverr,
                    title = "FlareSolverr",
                    subtitle = stringRes("theme_cloudflare", "Cloudflare"),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(appExtra = it.appExtra.copy(enableFlareSolverr = v))
                        }
                    },
                ),
                Preference.PreferenceItem.EditTextPreference(
                    value = settings.flareSolverrUrl,
                    title = "FlareSolverr URL",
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
                Preference.PreferenceItem.EditTextPreference(
                    value = settings.flareSolverrTimeoutMs.toString(),
                    title = "FlareSolverr Timeout (ms)",
                    enabled = settings.enableFlareSolverr,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    onValueChanged = { t ->
                        val parsed = t.filter { it.isDigit() }.toIntOrNull()?.coerceAtLeast(10_000) ?: 30_000
                        appState.settingsStore.update {
                            it.copy(appExtra = it.appExtra.copy(flareSolverrTimeoutMs = parsed))
                        }
                        true
                    },
                ),
                Preference.PreferenceItem.TextPreference(
                    title = if (testingFs) stringRes("loading", "Testing…") else "Test FlareSolverr",
                    subtitle = fsTestResult.ifBlank { settings.flareSolverrUrl },
                    enabled = !testingFs && settings.flareSolverrUrl.isNotBlank(),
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
