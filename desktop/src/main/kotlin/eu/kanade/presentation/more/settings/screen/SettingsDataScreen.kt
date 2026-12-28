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
import eu.kanade.presentation.more.settings.screen.BACKUP_PROTO_SCHEMA
import eu.kanade.presentation.more.settings.screen.buildSettingsSearchIndex
import eu.kanade.presentation.more.settings.screen.SettingsSearchEntry
import eu.kanade.presentation.more.settings.screen.AppearanceSettingsPane
import eu.kanade.presentation.more.settings.screen.appearance.AppLanguagePickerDialog
import eu.kanade.presentation.more.settings.screen.appearance.CustomThemeColorPickerDialog
import eu.kanade.presentation.more.settings.screen.LibrarySettingsPane
import eu.kanade.presentation.more.settings.screen.formatCategoryFilterSummary
import eu.kanade.presentation.more.settings.screen.CategoryIncludeExcludeDialog
import eu.kanade.presentation.more.settings.screen.player.custombuttons.CustomButtonsManagerDialog
import eu.kanade.presentation.more.settings.screen.ReaderSettingsPane
import eu.kanade.presentation.more.settings.screen.DownloadsSettingsPane
import eu.kanade.presentation.more.settings.screen.TrackersSettingsPane
import eu.kanade.presentation.more.settings.screen.ConnectionsSettingsPane
import eu.kanade.presentation.more.settings.screen.BrowseSettingsPane
import eu.kanade.presentation.more.settings.screen.DataSettingsPane
import eu.kanade.presentation.more.settings.screen.BackupCheckRow
import eu.kanade.presentation.more.settings.screen.data.StorageInfo
import eu.kanade.presentation.more.settings.screen.data.SyncSettingsOption
import eu.kanade.presentation.more.settings.screen.data.SyncSettingsSelector
import eu.kanade.presentation.more.settings.screen.debug.BackupSchemaViewerDialog
import eu.kanade.presentation.more.settings.screen.SecuritySettingsPane
import eu.kanade.presentation.more.settings.screen.AdvancedSettingsPane
import eu.kanade.presentation.more.settings.screen.advanced.ClearDatabaseDialog
import eu.kanade.presentation.more.settings.screen.about.AboutSettingsPane
import eu.kanade.presentation.more.settings.screen.debug.buildDebugInfoText
import eu.kanade.presentation.more.settings.screen.debug.WorkerInfoDialog
import eu.kanade.presentation.more.settings.screen.debug.WorkerStatusCard

@Composable
internal fun TrackerStatusRow(username: String?, onLogout: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = username ?: stringRes("off", "Not logged in"),
            fontWeight = FontWeight.SemiBold,
            color = if (username != null) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
        if (username != null) {
            OutlinedButton(onClick = onLogout) { Text(stringRes("logout", "Log out")) }
        }
    }
}

@Composable
internal fun DataSettingsPane(
    appState: DesktopAppState,
    settings: AppSettings,
    highlightedKey: String?,
) {
    val scope = rememberCoroutineScope()
    val strings = LocalStrings.current
    var backupStatus by remember { mutableStateOf("") }
    var autoBackups by remember { mutableStateOf(appState.autoBackupScheduler.listAutoBackups()) }
    var showCreateBackupDialog by remember { mutableStateOf(false) }
    var showBackupSchemaDialog by remember { mutableStateOf(false) }
    var showSyncTriggersDialog by remember { mutableStateOf(false) }
    var showPurgeGDriveDialog by remember { mutableStateOf(false) }
    var refreshingCovers by remember { mutableStateOf(false) }
    var restoreTarget by remember { mutableStateOf<Pair<File, BackupPreview>?>(null) }
    val storageBytes = remember { appState.downloadManager.totalDownloadStorageBytes() }

    val enabledTriggerCount = listOf(
        settings.syncOnAppStart,
        settings.syncOnAppResume,
        settings.syncOnChapterRead,
        settings.syncOnEpisodeSeen,
        settings.syncOnLibraryUpdate,
        settings.syncAfterLibraryUpdate,
        settings.syncOnBackup,
    ).count { it }

    Column {
        PreferenceGroupHeader(stringRes("label_backup", "Backup and restore"))
        HighlightableSection("data_backup", highlightedKey) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = { showCreateBackupDialog = true },
                        modifier = Modifier.weight(1f),
                    ) { Text(stringRes("pref_create_backup", "Create backup")) }

                    OutlinedButton(
                        onClick = {
                            pickFileAsync("Restore .tachibk", listOf("tachibk", "gz", "proto")) { file ->
                                if (file != null) {
                                    scope.launch {
                                        runCatching {
                                            withContext(Dispatchers.IO) { BackupManager.inspectBackup(file) }
                                        }.onSuccess { preview ->
                                            restoreTarget = file to preview
                                        }.onFailure { err ->
                                            backupStatus = "Error: ${err.message}"
                                        }
                                    }
                                }
                            }
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text(stringRes("pref_restore_backup", "Restore backup")) }
                }

                TextPreferenceWidget(
                    title = stringRes("desktop_export_csv", "Export library (CSV)"),
                    subtitle = "animetail-library.csv",
                    onClick = {
                        pickFileAsync(
                            title = strings.getOrDefault("desktop_export_csv", "Export CSV"),
                            extensions = listOf("csv"),
                            saveMode = true,
                            defaultName = "animetail-library.csv",
                        ) { file ->
                            if (file != null) {
                                scope.launch {
                                    runCatching {
                                        withContext(Dispatchers.IO) {
                                            val entries = appState.db.getLibraryEntries()
                                            LibraryCsvExporter.exportCsv(entries, file) {
                                                appState.resolveEntrySourceName(it)
                                            }
                                        }
                                    }.onSuccess { count ->
                                        backupStatus = "CSV: $count (${file.name})"
                                        appState.showMessage("CSV ($count)")
                                    }.onFailure { err ->
                                        backupStatus = "Error: ${err.message}"
                                    }
                                }
                            }
                        }
                    },
                )
            }
        }

        HighlightableSection("data_schema", highlightedKey) {
            TextPreferenceWidget(
                title = stringRes("desktop_backup_schema", "Backup schema"),
                subtitle = stringRes("desktop_backup_schema_summary", "Inspect protobuf backup structure"),
                icon = Icons.Default.Code,
                onClick = { showBackupSchemaDialog = true },
            )
        }

        if (backupStatus.isNotBlank()) {
            Text(
                backupStatus,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
        }

        HorizontalDivider()
        PreferenceGroupHeader(stringRes("pref_backup_interval", "Automatic backups"))
        HighlightableSection("data_autobackup", highlightedKey) {
            Column {
                ListPreferenceWidget(
                    title = stringRes("pref_backup_interval", "Backup frequency"),
                    selectedValue = settings.autoBackupIntervalHours,
                    entries = listOf(
                        0 to stringRes("off", "Off"),
                        6 to stringRes("update_6hour", "Every 6 hours"),
                        12 to stringRes("update_12hour", "Every 12 hours"),
                        24 to stringRes("update_24hour", "Daily"),
                        48 to stringRes("update_48hour", "Every 2 days"),
                    ),
                    onValueSelected = { h -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(autoBackupIntervalHours = h)) } },
                )
                TextPreferenceWidget(
                    title = stringRes("pref_create_backup", "Run automatic backup now"),
                    subtitle = "${stringRes("label_backup", "Backups")}: ${autoBackups.size}",
                    onClick = {
                        scope.launch {
                            runCatching {
                                withContext(Dispatchers.IO) { appState.autoBackupScheduler.runBackupNow() }
                            }.onSuccess { file ->
                                autoBackups = appState.autoBackupScheduler.listAutoBackups()
                                appState.showMessage("Backup: ${file.name}")
                            }.onFailure { err ->
                                appState.showMessage("Error: ${err.message}")
                            }
                        }
                    },
                )
                if (autoBackups.isNotEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        autoBackups.take(5).forEach { file ->
                            val tsText = formatRelativeDateTime(file.lastModified(), settings)
                            Text(
                                "${file.name}  •  ${formatBytes(file.length())}  •  $tsText",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider()
        PreferenceGroupHeader(stringRes("pref_sync_service_category", "SyncYomi"))
        HighlightableSection("data_syncyomi", highlightedKey) {
            Column {
                EditTextPreferenceWidget(
                    title = stringRes("pref_sync_host", "Host URL"),
                    value = settings.syncYomiUrl,
                    placeholder = "http://localhost:8282",
                    onValueConfirm = { v ->
                        appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(syncYomiUrl = v.trim().trimEnd('/'))) }
                    },
                )
                EditTextPreferenceWidget(
                    title = stringRes("pref_sync_api_key", "API Key"),
                    value = settings.syncYomiApiKey,
                    isPassword = true,
                    onValueConfirm = { v -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(syncYomiApiKey = v.trim())) } },
                )
                EditTextPreferenceWidget(
                    title = stringRes("desktop_sync_device_name", "Device name"),
                    value = settings.syncDeviceName,
                    placeholder = "Animetail Desktop",
                    onValueConfirm = { v ->
                        appState.settingsStore.update {
                            it.copy(appExtra = it.appExtra.copy(syncDeviceName = v.trim().ifBlank { "Animetail Desktop" }))
                        }
                    },
                )
                ListPreferenceWidget(
                    title = stringRes("pref_sync_interval", "Sync interval"),
                    selectedValue = settings.syncIntervalMinutes,
                    entries = listOf(
                        0 to stringRes("off", "Off"),
                        30 to stringRes("update_30min", "Every 30 minutes"),
                        60 to stringRes("update_1hour", "Every hour"),
                        180 to stringRes("update_3hour", "Every 3 hours"),
                        360 to stringRes("update_6hour", "Every 6 hours"),
                        720 to stringRes("update_12hour", "Every 12 hours"),
                        1440 to stringRes("update_24hour", "Daily"),
                        2880 to stringRes("update_48hour", "Every 2 days"),
                        10080 to stringRes("update_weekly", "Weekly"),
                    ),
                    onValueSelected = { m -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(syncIntervalMinutes = m)) } },
                )
                TextPreferenceWidget(
                    title = stringRes("pref_sync_options", "Sync trigger options"),
                    subtitle = "$enabledTriggerCount / 7",
                    onClick = { showSyncTriggersDialog = true },
                )
                TextPreferenceWidget(
                    title = stringRes("pref_sync_now", "Sync now"),
                    subtitle = stringRes("pref_sync_now_subtitle", "Trigger SyncYomi synchronization immediately"),
                    icon = Icons.Default.Sync,
                    onClick = { appState.launchSyncYomiNow() },
                )
            }
        }

        HorizontalDivider()
        PreferenceGroupHeader("Google Drive Sync")
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            var gdriveTokenInput by remember { mutableStateOf("") }
            TrackerStatusRow(
                settings.googleDriveEmail.ifBlank {
                    if (settings.googleDriveToken.isNotBlank()) "Google Drive" else null
                },
            ) {
                appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(googleDriveToken = "", googleDriveEmail = "")) }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = gdriveTokenInput,
                    onValueChange = { gdriveTokenInput = it },
                    label = { Text("Google Drive ${stringRes("desktop_oauth_label", "OAuth")} (${stringRes("desktop_api_key", "Token")})") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.weight(1f),
                )
                Button(
                    enabled = gdriveTokenInput.isNotBlank(),
                    onClick = {
                        val tok = gdriveTokenInput.trim()
                        gdriveTokenInput = ""
                        appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(googleDriveToken = tok)) }
                        scope.launch {
                            appState.gdriveSyncService.fetchAccountEmail(tok)
                                .onSuccess { email ->
                                    appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(googleDriveEmail = email)) }
                                    appState.showMessage("Google Drive: $email")
                                }
                                .onFailure {
                                    appState.showMessage(strings.getOrDefault("action_save", "Saved"))
                                }
                        }
                    },
                ) { Text(stringRes("action_save", "Save")) }
            }
            Button(
                onClick = { appState.launchGoogleDriveSyncNow() },
                enabled = settings.googleDriveToken.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringRes("desktop_sync_gdrive_now", "Sync with Google Drive"))
            }
            if (settings.googleDriveToken.isNotBlank()) {
                OutlinedButton(
                    onClick = { showPurgeGDriveDialog = true },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringRes("pref_google_drive_purge_sync_data", "Clear Sync Data from Google Drive"))
                }
            }
        }

        HorizontalDivider()
        PreferenceGroupHeader(stringRes("label_storage", "Storage"))
        HighlightableSection("data_storage", highlightedKey) {
            Column {
                StorageInfo(path = appState.paths.rootDir.absolutePath)
                TextPreferenceWidget(
                    title = stringRes("label_storage", "Storage usage"),
                    subtitle = "${formatBytes(storageBytes)} • ${appState.paths.rootDir.absolutePath}",
                    onClick = { appState.push(DesktopRoute.Storage) },
                )
                TextPreferenceWidget(
                    title = stringRes("label_downloaded", "Manage downloads"),
                    onClick = { appState.push(DesktopRoute.DownloadsLibrary) },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_show_downloaded_episode_file_size", "Show downloaded episode file size"),
                    checked = settings.showDownloadedEpisodeFileSize,
                    onCheckedChanged = { v ->
                        appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(showDownloadedEpisodeFileSize = v)) }
                    },
                )
                TextPreferenceWidget(
                    title = stringRes("pref_invalidate_download_cache", "Reindex downloads"),
                    subtitle = stringRes(
                        "pref_invalidate_download_cache_summary",
                        "Force app to recheck downloaded chapters and episodes",
                    ),
                    icon = Icons.Default.Refresh,
                    onClick = {
                        appState.downloadManager.invalidateDownloadCache()
                        appState.showMessage(strings.getOrDefault("pref_invalidate_download_cache", "Reindexed"))
                    },
                )
                TextPreferenceWidget(
                    title = if (refreshingCovers) {
                        stringRes("loading", "Refreshing…")
                    } else {
                        stringRes("desktop_refresh_covers", "Refresh all library covers")
                    },
                    enabled = !refreshingCovers,
                    icon = Icons.Default.Refresh,
                    onClick = {
                        scope.launch {
                            refreshingCovers = true
                            val count = appState.refreshAllLibraryCovers()
                            refreshingCovers = false
                            appState.showMessage(
                                strings.getOrDefault("desktop_covers_refreshed", "Covers refreshed: %d", count),
                            )
                        }
                    },
                )
            }
        }
    }

    if (showPurgeGDriveDialog) {
        AlertDialog(
            onDismissRequest = { showPurgeGDriveDialog = false },
            title = { Text(stringRes("pref_google_drive_purge_sync_data", "Clear Sync Data from Google Drive")) },
            text = { Text(stringRes("pref_google_drive_purge_sync_data", "Clear remote backup from appDataFolder?")) },
            dismissButton = {
                TextButton(onClick = { showPurgeGDriveDialog = false }) { Text(stringRes("action_cancel", "Cancel")) }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        showPurgeGDriveDialog = false
                        scope.launch {
                            appState.purgeGoogleDriveSyncData()
                                .onSuccess {
                                    appState.showMessage(strings.getOrDefault("desktop_clear", "Cleared"))
                                }
                                .onFailure { err ->
                                    appState.showMessage("Google Drive: ${err.message}")
                                }
                        }
                    },
                ) { Text(stringRes("action_delete", "Delete")) }
            },
        )
    }

    if (showBackupSchemaDialog) {
        BackupSchemaViewerDialog(
            onCopy = { schemaText ->
                runCatching {
                    Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(schemaText), null)
                }
                appState.showMessage(strings.getOrDefault("action_copy_to_clipboard", "Copied"))
            },
            onDismiss = { showBackupSchemaDialog = false },
        )
    }

    if (showSyncTriggersDialog) {
        val syncOptions = listOf(
            SyncSettingsOption(
                key = "sync_on_app_start",
                label = stringRes("sync_on_app_start", "Sync on app start"),
                enabled = settings.syncOnAppStart,
            ),
            SyncSettingsOption(
                key = "sync_on_app_resume",
                label = stringRes("sync_on_app_resume", "Sync on app resume"),
                enabled = settings.syncOnAppResume,
            ),
            SyncSettingsOption(
                key = "sync_on_chapter_read",
                label = stringRes("sync_on_chapter_read", "Sync on chapter read"),
                enabled = settings.syncOnChapterRead,
            ),
            SyncSettingsOption(
                key = "sync_on_episode_seen",
                label = stringRes("sync_on_episode_seen", "Sync on episode watched"),
                enabled = settings.syncOnEpisodeSeen,
            ),
            SyncSettingsOption(
                key = "sync_on_library_update",
                label = stringRes("sync_on_library_update", "Sync before library update"),
                enabled = settings.syncOnLibraryUpdate,
            ),
            SyncSettingsOption(
                key = "sync_after_library_update",
                label = stringRes("sync_after_library_update", "Sync after library update"),
                enabled = settings.syncAfterLibraryUpdate,
            ),
            SyncSettingsOption(
                key = "desktop_sync_on_backup",
                label = stringRes("desktop_sync_on_backup", "Sync on backup"),
                enabled = settings.syncOnBackup,
            ),
        )
        SyncSettingsSelector(
            options = syncOptions,
            onToggle = { key, enabled ->
                appState.settingsStore.update { cur ->
                    val extra = when (key) {
                        "sync_on_app_start" -> cur.appExtra.copy(syncOnAppStart = enabled)
                        "sync_on_app_resume" -> cur.appExtra.copy(syncOnAppResume = enabled)
                        "sync_on_chapter_read" -> cur.appExtra.copy(syncOnChapterRead = enabled)
                        "sync_on_episode_seen" -> cur.appExtra.copy(syncOnEpisodeSeen = enabled)
                        "sync_on_library_update" -> cur.appExtra.copy(syncOnLibraryUpdate = enabled)
                        "sync_after_library_update" -> cur.appExtra.copy(syncAfterLibraryUpdate = enabled)
                        "desktop_sync_on_backup" -> cur.appExtra.copy(syncOnBackup = enabled)
                        else -> cur.appExtra
                    }
                    cur.copy(appExtra = extra)
                }
            },
            onDismissRequest = { showSyncTriggersDialog = false },
        )
    }

    if (showCreateBackupDialog) {
        var opts by remember { mutableStateOf(BackupOptions()) }
        AlertDialog(
            onDismissRequest = { showCreateBackupDialog = false },
            title = { Text(stringRes("pref_create_backup", "Create backup")) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    BackupCheckRow(stringRes("label_library", "Library entries"), opts.libraryEntries) {
                        opts = opts.copy(libraryEntries = it)
                    }
                    BackupCheckRow(stringRes("categories", "Categories"), opts.categories) {
                        opts = opts.copy(categories = it)
                    }
                    BackupCheckRow(
                        "${stringRes("episodes", "Episodes")} / ${stringRes("chapters", "Chapters")}",
                        opts.episodesAndChapters,
                    ) {
                        opts = opts.copy(episodesAndChapters = it)
                    }
                    BackupCheckRow(stringRes("track", "Tracking"), opts.tracking) {
                        opts = opts.copy(tracking = it)
                    }
                    BackupCheckRow(stringRes("label_recent_manga", "History"), opts.history) {
                        opts = opts.copy(history = it)
                    }
                    BackupCheckRow(stringRes("extensionStores", "Extension stores"), opts.extensionRepos) {
                        opts = opts.copy(extensionRepos = it)
                    }
                    BackupCheckRow(stringRes("pref_player_custom_button", "Custom buttons"), opts.customButtons) {
                        opts = opts.copy(customButtons = it)
                    }
                    BackupCheckRow(stringRes("app_settings", "App settings"), opts.appSettings) {
                        opts = opts.copy(appSettings = it)
                    }
                    BackupCheckRow(stringRes("source_settings", "Source preferences"), opts.sourcePreferences) {
                        opts = opts.copy(sourcePreferences = it)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateBackupDialog = false }) { Text(stringRes("action_cancel", "Cancel")) }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val chosen = opts
                        showCreateBackupDialog = false
                        pickFileAsync(
                            title = strings.getOrDefault("pref_create_backup", "Create backup"),
                            extensions = listOf("tachibk"),
                            saveMode = true,
                            defaultName = "animetail-desktop-backup.tachibk",
                        ) { file ->
                            if (file != null) {
                                scope.launch {
                                    runCatching {
                                        withContext(Dispatchers.IO) {
                                            BackupManager.exportBackup(
                                                file,
                                                appState.db,
                                                chosen,
                                                appState.settingsStore,
                                                appState.paths.extensionPrefsDir,
                                            )
                                        }
                                    }.onSuccess { sum ->
                                        backupStatus = "Exported: ${sum.animeExported} anime, " +
                                            "${sum.mangaExported} manga, ${sum.reposExported} stores"
                                        appState.showMessage(strings.getOrDefault("backup_created", "Backup created"))
                                    }.onFailure { err ->
                                        backupStatus = "Error: ${err.message}"
                                    }
                                }
                            }
                        }
                    },
                ) { Text(stringRes("action_save", "Export")) }
            },
        )
    }

    restoreTarget?.let { (file, preview) ->
        var opts by remember(file) { mutableStateOf(RestoreOptions()) }
        AlertDialog(
            onDismissRequest = { restoreTarget = null },
            title = { Text(stringRes("pref_restore_backup", "Restore backup")) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        "${file.name}: ${preview.animeCount} anime, ${preview.mangaCount} manga, " +
                            "${preview.categoriesCount} cat., ${preview.reposCount} stores, " +
                            "${preview.customButtonsCount} buttons",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    BackupCheckRow(stringRes("label_library", "Library entries"), opts.libraryEntries) {
                        opts = opts.copy(libraryEntries = it)
                    }
                    BackupCheckRow(stringRes("categories", "Categories"), opts.categories) {
                        opts = opts.copy(categories = it)
                    }
                    BackupCheckRow(
                        "${stringRes("episodes", "Episodes")} / ${stringRes("chapters", "Chapters")}",
                        opts.episodesAndChapters,
                    ) {
                        opts = opts.copy(episodesAndChapters = it)
                    }
                    BackupCheckRow(stringRes("track", "Tracking"), opts.tracking) {
                        opts = opts.copy(tracking = it)
                    }
                    BackupCheckRow(stringRes("label_recent_manga", "History"), opts.history) {
                        opts = opts.copy(history = it)
                    }
                    BackupCheckRow(stringRes("extensionStores", "Extension stores"), opts.extensionRepos) {
                        opts = opts.copy(extensionRepos = it)
                    }
                    BackupCheckRow(stringRes("pref_player_custom_button", "Custom buttons"), opts.customButtons) {
                        opts = opts.copy(customButtons = it)
                    }
                    BackupCheckRow(stringRes("app_settings", "App settings"), opts.appSettings) {
                        opts = opts.copy(appSettings = it)
                    }
                    BackupCheckRow(stringRes("source_settings", "Source preferences"), opts.sourcePreferences) {
                        opts = opts.copy(sourcePreferences = it)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { restoreTarget = null }) { Text(stringRes("action_cancel", "Cancel")) }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val chosen = opts
                        restoreTarget = null
                        scope.launch {
                            backupStatus = strings.getOrDefault("loading", "Restoring…")
                            runCatching {
                                withContext(Dispatchers.IO) {
                                    BackupManager.importBackup(
                                        file,
                                        appState.db,
                                        chosen,
                                        appState.settingsStore,
                                        appState.paths.extensionPrefsDir,
                                    )
                                }
                            }.onSuccess { sum ->
                                backupStatus = "Restored: ${sum.animeImported} anime, ${sum.mangaImported} manga, " +
                                    "${sum.episodesImported} ep, ${sum.chaptersImported} ch"
                                appState.showMessage(strings.getOrDefault("restore_completed", "Restore completed"))
                            }.onFailure { err ->
                                backupStatus = "Error: ${err.message}"
                            }
                        }
                    },
                ) { Text(stringRes("action_restore", "Restore")) }
            },
        )
    }
}



@Composable
internal fun BackupCheckRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}


