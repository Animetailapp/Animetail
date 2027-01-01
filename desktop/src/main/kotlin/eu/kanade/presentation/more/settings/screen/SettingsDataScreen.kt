package eu.kanade.presentation.more.settings.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.core.DesktopSyncServiceType
import com.animetail.desktop.data.BackupManager
import com.animetail.desktop.data.BackupPreview
import com.animetail.desktop.i18n.LocalStrings
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.network.LibraryCsvExporter
import com.animetail.desktop.ui.DesktopAppState
import com.animetail.desktop.ui.DesktopRoute
import com.animetail.desktop.ui.components.formatRelativeDateTime
import com.animetail.desktop.ui.components.pickDirectoryAsync
import com.animetail.desktop.ui.components.pickFileAsync
import eu.kanade.presentation.more.settings.Preference
import eu.kanade.presentation.more.settings.PreferenceScreen
import eu.kanade.presentation.more.settings.screen.data.StorageInfo
import eu.kanade.presentation.more.settings.screen.data.SyncSettingsOption
import eu.kanade.presentation.more.settings.screen.data.SyncSettingsSelector
import eu.kanade.presentation.more.settings.screen.debug.BackupSchemaViewerDialog
import eu.kanade.presentation.more.settings.screen.player.rememberSwitchPref
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Code
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.io.File
import eu.kanade.tachiyomi.data.backup.create.BackupOptions as AndroidBackupOptions
import eu.kanade.tachiyomi.data.backup.restore.RestoreOptions as AndroidRestoreOptions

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

/**
 * 1:1 Android `SettingsDataScreen` on `PreferenceScreen`.
 */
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

    val backupFrequencyEntries = mapOf(
        0 to stringRes("off", "Off"),
        6 to stringRes("update_6hour", "Every 6 hours"),
        12 to stringRes("update_12hour", "Every 12 hours"),
        24 to stringRes("update_24hour", "Daily"),
        48 to stringRes("update_48hour", "Every 2 days"),
        168 to stringRes("update_weekly", "Weekly"),
    )
    val syncIntervalEntries = mapOf(
        0 to stringRes("off", "Off"),
        30 to stringRes("update_30min", "Every 30 minutes"),
        60 to stringRes("update_1hour", "Every hour"),
        180 to stringRes("update_3hour", "Every 3 hours"),
        360 to stringRes("update_6hour", "Every 6 hours"),
        720 to stringRes("update_12hour", "Every 12 hours"),
        1440 to stringRes("update_24hour", "Daily"),
        2880 to stringRes("update_48hour", "Every 2 days"),
        10080 to stringRes("update_weekly", "Weekly"),
    )
    val createBackupLabel = stringRes("pref_create_backup", "Create backup")
    val restoreBackupLabel = stringRes("pref_restore_backup", "Restore backup")
    val backupsLabel = stringRes("label_backup", "Backups")
    val exportCsvTitle = strings.getOrDefault("desktop_export_csv", "Export CSV")
    val reindexedMsg = strings.getOrDefault("pref_invalidate_download_cache", "Reindexed")
    val savedMsg = strings.getOrDefault("action_save", "Saved")
    val backupItems = buildList<Preference.PreferenceItem<*>> {
        add(
            Preference.PreferenceItem.CustomPreference(
                title = "backup_buttons",
                content = {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = { showCreateBackupDialog = true },
                            modifier = Modifier.weight(1f),
                        ) { Text(createBackupLabel) }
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
                        ) { Text(restoreBackupLabel) }
                    }
                },
            ),
        )
        if (backupStatus.isNotBlank()) {
            add(
                Preference.PreferenceItem.CustomPreference(
                    title = "backup_status",
                    content = {
                        Text(
                            backupStatus,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                        )
                    },
                ),
            )
        }
        add(
            Preference.PreferenceItem.ListPreference(
                value = settings.autoBackupIntervalHours,
                entries = backupFrequencyEntries,
                title = stringRes("pref_backup_interval", "Backup frequency"),
                onValueChanged = { h ->
                    appState.settingsStore.update {
                        it.copy(appExtra = it.appExtra.copy(autoBackupIntervalHours = h))
                    }
                    true
                },
            ),
        )
        add(
            Preference.PreferenceItem.TextPreference(
                title = createBackupLabel,
                subtitle = "$backupsLabel: ${autoBackups.size}",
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
            ),
        )
        if (autoBackups.isNotEmpty()) {
            add(
                Preference.PreferenceItem.CustomPreference(
                    title = "auto_backup_list",
                    content = {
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
                    },
                ),
            )
        }
    }

    val exportGroupItems = listOf(
        Preference.PreferenceItem.TextPreference(
            title = stringRes("desktop_export_csv", "Export library (CSV)"),
            subtitle = "animetail-library.csv",
            onClick = {
                pickFileAsync(
                    title = exportCsvTitle,
                    extensions = listOf("csv"),
                    saveMode = true,
                    defaultName = "animetail-library.csv",
                ) { file ->
                    if (file != null) {
                        scope.launch {
                            runCatching {
                                withContext(Dispatchers.IO) {
                                    val entries = appState.sqlDelight.getLibraryEntries(
                                        extrasStore = appState.extrasStore,
                                    )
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
        ),
        Preference.PreferenceItem.TextPreference(
            title = stringRes("desktop_backup_schema", "Backup schema"),
            subtitle = stringRes("desktop_backup_schema_summary", "Inspect protobuf backup structure"),
            icon = MaterialSymbols.Rounded.Code,
            onClick = { showBackupSchemaDialog = true },
        ),
    )

    val oauthLabel = stringRes("desktop_oauth_label", "OAuth")
    val apiKeyLabel = stringRes("desktop_api_key", "Token")
    val syncGdriveLabel = stringRes("desktop_sync_gdrive_now", "Sync with Google Drive")
    val purgeGdriveLabel = stringRes("pref_google_drive_purge_sync_data", "Clear Sync Data from Google Drive")

    val backupInfoText = stringRes(
        "backup_info",
        "You should keep copies of backups in other places as well. Backups may contain sensitive data including any stored passwords; be careful if sharing.",
    )
    val lastBackupTsText = if (settings.lastAutoBackupTimestamp > 0L) {
        formatRelativeDateTime(settings.lastAutoBackupTimestamp, settings)
    } else {
        autoBackups.firstOrNull()?.let { formatRelativeDateTime(it.lastModified(), settings) }
            ?: stringRes("none", "Never")
    }
    val lastBackupInfoText = stringRes("last_auto_backup_info", "Last automatically backed up: %s", lastBackupTsText)
    val lastSyncTsText = if (settings.lastSyncTimestamp > 0L) {
        formatRelativeDateTime(settings.lastSyncTimestamp, settings)
    } else {
        stringRes("none", "Never")
    }
    val syncServiceEntries = DesktopSyncServiceType.entries.associateWith {
        stringRes(it.stringKey, it.fallback)
    }
    val activeSyncService = when {
        settings.syncService != DesktopSyncServiceType.NONE -> settings.syncService
        settings.syncYomiUrl.isNotBlank() && settings.syncYomiApiKey.isNotBlank() -> DesktopSyncServiceType.SYNCYOMI
        settings.googleDriveToken.isNotBlank() -> DesktopSyncServiceType.GOOGLE_DRIVE
        else -> DesktopSyncServiceType.NONE
    }
    val syncServiceItems = buildList<Preference.PreferenceItem<*>> {
        add(
            Preference.PreferenceItem.ListPreference(
                value = activeSyncService,
                entries = syncServiceEntries,
                title = stringRes("pref_sync_service", "Service"),
                onValueChanged = { service ->
                    appState.settingsStore.update {
                        it.copy(appExtra = it.appExtra.copy(syncService = service))
                    }
                    true
                },
            ),
        )
        when (activeSyncService) {
            DesktopSyncServiceType.NONE -> Unit

            DesktopSyncServiceType.SYNCYOMI -> {
                add(
                    Preference.PreferenceItem.EditTextPreference(
                        value = settings.syncYomiUrl,
                        title = stringRes("pref_sync_host", "Host URL"),
                        subtitle = stringRes(
                            "pref_sync_host_summ",
                            settings.syncYomiUrl.ifBlank {
                                "http://localhost:8282"
                            },
                        ),
                        canBeBlank = true,
                        onValueChanged = { v ->
                            appState.settingsStore.update {
                                it.copy(appExtra = it.appExtra.copy(syncYomiUrl = v.trim().trimEnd('/')))
                            }
                            true
                        },
                    ),
                )
                add(
                    Preference.PreferenceItem.EditTextPreference(
                        value = settings.syncYomiApiKey,
                        title = stringRes("pref_sync_api_key", "API Key"),
                        subtitle = if (settings.syncYomiApiKey.isNotBlank()) {
                            "••••••"
                        } else {
                            stringRes(
                                "pref_sync_api_key_summ",
                                "",
                            )
                        },
                        canBeBlank = true,
                        onValueChanged = { v ->
                            appState.settingsStore.update {
                                it.copy(appExtra = it.appExtra.copy(syncYomiApiKey = v.trim()))
                            }
                            true
                        },
                    ),
                )
                add(
                    Preference.PreferenceItem.EditTextPreference(
                        value = settings.syncDeviceName,
                        title = stringRes("desktop_sync_device_name", "Device name"),
                        subtitle = settings.syncDeviceName.ifBlank { "Animetail Desktop" },
                        canBeBlank = true,
                        onValueChanged = { v ->
                            appState.settingsStore.update {
                                it.copy(
                                    appExtra = it.appExtra.copy(
                                        syncDeviceName = v.trim().ifBlank { "Animetail Desktop" },
                                    ),
                                )
                            }
                            true
                        },
                    ),
                )
            }

            DesktopSyncServiceType.GOOGLE_DRIVE -> {
                add(
                    Preference.PreferenceItem.CustomPreference(
                        title = "gdrive_sync",
                        content = {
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
                                    appState.settingsStore.update {
                                        it.copy(
                                            appExtra = it.appExtra.copy(googleDriveToken = "", googleDriveEmail = ""),
                                        )
                                    }
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    OutlinedTextField(
                                        value = gdriveTokenInput,
                                        onValueChange = { gdriveTokenInput = it },
                                        label = { Text("Google Drive $oauthLabel ($apiKeyLabel)") },
                                        singleLine = true,
                                        visualTransformation = PasswordVisualTransformation(),
                                        modifier = Modifier.weight(1f),
                                    )
                                    Button(
                                        enabled = gdriveTokenInput.isNotBlank(),
                                        onClick = {
                                            val tok = gdriveTokenInput.trim()
                                            gdriveTokenInput = ""
                                            appState.settingsStore.update {
                                                it.copy(appExtra = it.appExtra.copy(googleDriveToken = tok))
                                            }
                                            scope.launch {
                                                appState.gdriveSyncService.fetchAccountEmail(tok)
                                                    .onSuccess { email ->
                                                        appState.settingsStore.update {
                                                            it.copy(
                                                                appExtra = it.appExtra.copy(googleDriveEmail = email),
                                                            )
                                                        }
                                                        appState.showMessage("Google Drive: $email")
                                                    }
                                                    .onFailure {
                                                        appState.showMessage(savedMsg)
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
                                    Text(syncGdriveLabel)
                                }
                                if (settings.googleDriveToken.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = { showPurgeGDriveDialog = true },
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            contentColor = MaterialTheme.colorScheme.error,
                                        ),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(purgeGdriveLabel)
                                    }
                                }
                            }
                        },
                    ),
                )
            }
        }
    }
    val clearedMsg = strings.getOrDefault("desktop_clear", "Cleared")

    val items = buildList<Preference> {
        add(
            Preference.PreferenceItem.TextPreference(
                title = stringRes("pref_storage_location", "Storage location"),
                subtitle = appState.downloadManager.downloadRootDir().absolutePath,
                onClick = {
                    pickDirectoryAsync("Downloads") { dir ->
                        if (dir != null) {
                            appState.settingsStore.update { it.copy(downloadDir = dir.absolutePath) }
                        }
                    }
                },
            ),
        )
        add(
            Preference.PreferenceItem.InfoPreference(
                stringRes(
                    "pref_storage_location_info",
                    "Used for automatic backups, chapter downloads, and local source.",
                ),
            ),
        )
        add(
            Preference.PreferenceGroup(
                title = stringRes("label_backup", "Backup and restore"),
                preferenceItems = backupItems + Preference.PreferenceItem.InfoPreference(
                    "$backupInfoText\n\n$lastBackupInfoText",
                ),
            ),
        )
        add(
            Preference.PreferenceGroup(
                title = stringRes("pref_storage_usage", "Storage usage"),
                preferenceItems = listOf(
                    Preference.PreferenceItem.CustomPreference(
                        title = "storage_info",
                        content = { StorageInfo(path = appState.paths.rootDir.absolutePath) },
                    ),
                    rememberSwitchPref(
                        key = "pref_show_downloaded_episode_file_size",
                        checked = settings.showDownloadedEpisodeFileSize,
                        title = stringRes(
                            "pref_show_downloaded_episode_file_size",
                            "Show downloaded episode file size",
                        ),
                        onSet = { v ->
                            appState.settingsStore.update {
                                it.copy(appExtra = it.appExtra.copy(showDownloadedEpisodeFileSize = v))
                            }
                        },
                    ),
                    Preference.PreferenceItem.TextPreference(
                        title = stringRes("label_storage", "Storage"),
                        subtitle = "${formatBytes(storageBytes)} • ${appState.paths.rootDir.absolutePath}",
                        onClick = { appState.push(DesktopRoute.Storage) },
                    ),
                    Preference.PreferenceItem.TextPreference(
                        title = stringRes("pref_clear_chapter_cache", "Clear chapter cache"),
                        subtitle = "${stringRes("pref_category_cache", "Cache")} (DEX / HTTP)",
                        icon = Icons.Default.Refresh,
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
                        title = stringRes("label_downloaded", "Manage downloads"),
                        onClick = { appState.push(DesktopRoute.DownloadsLibrary) },
                    ),
                    Preference.PreferenceItem.TextPreference(
                        title = stringRes("pref_invalidate_download_cache", "Reindex downloads"),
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
                    ),
                ),
            ),
        )
        add(
            Preference.PreferenceGroup(
                title = stringRes("export", "Export"),
                preferenceItems = exportGroupItems,
            ),
        )
        add(
            Preference.PreferenceGroup(
                title = stringRes("pref_sync_service_category", "Sync"),
                preferenceItems = syncServiceItems,
            ),
        )
        if (activeSyncService != DesktopSyncServiceType.NONE) {
            add(
                Preference.PreferenceGroup(
                    title = stringRes("pref_sync_now_group_title", "Synchronize"),
                    preferenceItems = listOf(
                        Preference.PreferenceItem.TextPreference(
                            title = stringRes("pref_sync_options", "Sync trigger options"),
                            subtitle = stringRes("pref_sync_options_summ", "$enabledTriggerCount / 7"),
                            onClick = { showSyncTriggersDialog = true },
                        ),
                        Preference.PreferenceItem.TextPreference(
                            title = stringRes("pref_sync_now", "Sync now"),
                            subtitle = stringRes("pref_sync_now_subtitle", "Trigger synchronization immediately"),
                            icon = Icons.Default.Sync,
                            onClick = {
                                when (activeSyncService) {
                                    DesktopSyncServiceType.SYNCYOMI -> appState.launchSyncYomiNow()
                                    DesktopSyncServiceType.GOOGLE_DRIVE -> appState.launchGoogleDriveSyncNow()
                                    DesktopSyncServiceType.NONE -> Unit
                                }
                            },
                        ),
                    ),
                ),
            )
            add(
                Preference.PreferenceGroup(
                    title = stringRes("pref_sync_automatic_category", "Automatic sync"),
                    preferenceItems = listOf(
                        Preference.PreferenceItem.ListPreference(
                            value = settings.syncIntervalMinutes,
                            entries = syncIntervalEntries,
                            title = stringRes("pref_sync_interval", "Sync interval"),
                            onValueChanged = { m ->
                                appState.settingsStore.update {
                                    it.copy(appExtra = it.appExtra.copy(syncIntervalMinutes = m))
                                }
                                true
                            },
                        ),
                        Preference.PreferenceItem.InfoPreference(
                            stringRes("last_synchronization", "Last sync: %s", lastSyncTsText),
                        ),
                    ),
                ),
            )
        }
    }

    PreferenceScreen(items = items)

    if (showPurgeGDriveDialog) {
        AlertDialog(
            onDismissRequest = { showPurgeGDriveDialog = false },
            title = { Text(purgeGdriveLabel) },
            text = { Text(purgeGdriveLabel) },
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
                "sync_on_app_start",
                stringRes("sync_on_app_start", "Sync on app start"),
                settings.syncOnAppStart,
            ),
            SyncSettingsOption(
                "sync_on_app_resume",
                stringRes("sync_on_app_resume", "Sync on app resume"),
                settings.syncOnAppResume,
            ),
            SyncSettingsOption(
                "sync_on_chapter_read",
                stringRes("sync_on_chapter_read", "Sync on chapter read"),
                settings.syncOnChapterRead,
            ),
            SyncSettingsOption(
                "sync_on_episode_seen",
                stringRes("sync_on_episode_seen", "Sync on episode watched"),
                settings.syncOnEpisodeSeen,
            ),
            SyncSettingsOption(
                "sync_on_library_update",
                stringRes("sync_on_library_update", "Sync before library update"),
                settings.syncOnLibraryUpdate,
            ),
            SyncSettingsOption(
                "sync_after_library_update",
                stringRes("sync_after_library_update", "Sync after library update"),
                settings.syncAfterLibraryUpdate,
            ),
            SyncSettingsOption(
                "desktop_sync_on_backup",
                stringRes("desktop_sync_on_backup", "Sync on backup"),
                settings.syncOnBackup,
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
        var opts by remember { mutableStateOf(AndroidBackupOptions()) }
        AlertDialog(
            onDismissRequest = { showCreateBackupDialog = false },
            title = { Text(createBackupLabel) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        text = stringRes("label_library", "Library"),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 4.dp, bottom = 2.dp),
                    )
                    BackupCheckRow(
                        label = stringRes("entries", "Entries"),
                        checked = opts.libraryEntries,
                    ) { opts = opts.copy(libraryEntries = it) }
                    BackupCheckRow(
                        label = stringRes("chapters_episodes", "Chapters & Episodes"),
                        checked = opts.chapters,
                        enabled = opts.libraryEntries,
                    ) { opts = opts.copy(chapters = it) }
                    BackupCheckRow(
                        label = stringRes("track", "Tracking"),
                        checked = opts.tracking,
                        enabled = opts.libraryEntries,
                    ) { opts = opts.copy(tracking = it) }
                    BackupCheckRow(
                        label = stringRes("history", "History"),
                        checked = opts.history,
                        enabled = opts.libraryEntries,
                    ) { opts = opts.copy(history = it) }
                    BackupCheckRow(
                        label = stringRes("categories", "Categories"),
                        checked = opts.categories,
                    ) { opts = opts.copy(categories = it) }
                    BackupCheckRow(
                        label = stringRes("non_library_settings", "Read/watched entries not in library"),
                        checked = opts.readEntries,
                        enabled = opts.libraryEntries,
                    ) { opts = opts.copy(readEntries = it) }

                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringRes("label_settings", "Settings"),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 4.dp, bottom = 2.dp),
                    )
                    BackupCheckRow(
                        label = stringRes("app_settings", "App settings"),
                        checked = opts.appSettings,
                    ) { opts = opts.copy(appSettings = it) }
                    BackupCheckRow(
                        label = stringRes("extensionStores", "Extension stores"),
                        checked = opts.extensionStores,
                    ) { opts = opts.copy(extensionStores = it) }
                    BackupCheckRow(
                        label = stringRes("custom_button_settings", "Custom buttons"),
                        checked = opts.customButton,
                    ) { opts = opts.copy(customButton = it) }
                    BackupCheckRow(
                        label = stringRes("source_settings", "Source settings"),
                        checked = opts.sourceSettings,
                    ) { opts = opts.copy(sourceSettings = it) }
                    BackupCheckRow(
                        label = stringRes("private_settings", "Private settings"),
                        checked = opts.privateSettings,
                        enabled = opts.appSettings || opts.sourceSettings,
                    ) { opts = opts.copy(privateSettings = it) }

                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringRes("label_extensions", "Extensions"),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 4.dp, bottom = 2.dp),
                    )
                    BackupCheckRow(
                        label = stringRes("label_extensions", "Extensions"),
                        checked = opts.extensions,
                    ) { opts = opts.copy(extensions = it) }
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateBackupDialog = false }) { Text(stringRes("action_cancel", "Cancel")) }
            },
            confirmButton = {
                Button(
                    enabled = opts.canCreate(),
                    onClick = {
                        val chosen = opts
                        showCreateBackupDialog = false
                        pickFileAsync(
                            title = createBackupLabel,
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
                                                appState.sqlDelight,
                                                appState.extrasStore,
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
        var opts by remember(file) { mutableStateOf(AndroidRestoreOptions()) }
        AlertDialog(
            onDismissRequest = { restoreTarget = null },
            title = { Text(restoreBackupLabel) },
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
                    BackupCheckRow(
                        label = stringRes("label_library", "Library"),
                        checked = opts.libraryEntries,
                    ) { opts = opts.copy(libraryEntries = it) }
                    BackupCheckRow(
                        label = stringRes("categories", "Categories"),
                        checked = opts.categories,
                    ) { opts = opts.copy(categories = it) }
                    BackupCheckRow(
                        label = stringRes("app_settings", "App settings"),
                        checked = opts.appSettings,
                    ) { opts = opts.copy(appSettings = it) }
                    BackupCheckRow(
                        label = stringRes("extensionStores", "Extension stores"),
                        checked = opts.extensionStores,
                    ) { opts = opts.copy(extensionStores = it) }
                    BackupCheckRow(
                        label = stringRes("custom_button_settings", "Custom buttons"),
                        checked = opts.customButtons,
                    ) { opts = opts.copy(customButtons = it) }
                    BackupCheckRow(
                        label = stringRes("source_settings", "Source settings"),
                        checked = opts.sourceSettings,
                    ) { opts = opts.copy(sourceSettings = it) }
                    BackupCheckRow(
                        label = stringRes("label_extensions", "Extensions"),
                        checked = opts.extensions,
                    ) { opts = opts.copy(extensions = it) }
                }
            },
            dismissButton = {
                TextButton(onClick = { restoreTarget = null }) { Text(stringRes("action_cancel", "Cancel")) }
            },
            confirmButton = {
                Button(
                    enabled = opts.canRestore(),
                    onClick = {
                        val chosen = opts
                        restoreTarget = null
                        scope.launch {
                            backupStatus = strings.getOrDefault("loading", "Restoring…")
                            runCatching {
                                withContext(Dispatchers.IO) {
                                    BackupManager.importBackup(
                                        file,
                                        appState.sqlDelight,
                                        appState.extrasStore,
                                        chosen,
                                        appState.settingsStore,
                                        appState.paths.extensionPrefsDir,
                                        File(appState.paths.rootDir, "extensions"),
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
internal fun BackupCheckRow(
    label: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, enabled = enabled, onCheckedChange = onCheckedChange)
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (enabled) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
            },
        )
    }
}
