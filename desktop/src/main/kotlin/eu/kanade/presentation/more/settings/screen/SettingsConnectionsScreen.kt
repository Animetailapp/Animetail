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
import eu.kanade.presentation.components.ConnectionsLogoIcon
import eu.kanade.presentation.more.settings.screen.about.AboutSettingsPane
import eu.kanade.presentation.more.settings.screen.debug.buildDebugInfoText
import eu.kanade.presentation.more.settings.screen.debug.WorkerInfoDialog
import eu.kanade.presentation.more.settings.screen.debug.WorkerStatusCard

@Composable
internal fun ConnectionsSettingsPane(
    appState: DesktopAppState,
    settings: AppSettings,
    highlightedKey: String?,
) {
    val isConnected by appState.discordRpc.isConnected.collectAsState()
    val strings = LocalStrings.current

    HighlightableSection("discord_rpc", highlightedKey) {
        Column {
            PreferenceGroupHeader(stringRes("pref_discord_rpc", "Discord Rich Presence"))
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ConnectionsLogoIcon(
                    serviceName = "Discord",
                    logoColor = Color(0xFF5865F2),
                    icon = SimpleIcons.Discord,
                    modifier = Modifier.size(32.dp),
                )
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(if (isConnected) Color(0xFF4CAF50) else Color(0xFF9E9E9E)),
                )
                Text(
                    text = if (isConnected) {
                        stringRes("desktop_discord_connected", "Discord IPC: Connected")
                    } else {
                        stringRes("desktop_discord_disconnected", "Discord IPC: Disconnected")
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isConnected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
            SwitchPreferenceWidget(
                title = stringRes("pref_discord_rpc", "Discord Rich Presence"),
                checked = settings.discordRpcEnabled,
                onCheckedChanged = { v ->
                    appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(discordRpcEnabled = v)) }
                    if (!v) appState.discordRpc.clear()
                },
            )
            SwitchPreferenceWidget(
                title = stringRes("chapters", "Show chapter / episode title"),
                checked = settings.discordUseChapterTitle,
                onCheckedChanged = { v -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(discordUseChapterTitle = v)) } },
            )
            SwitchPreferenceWidget(
                title = stringRes("pref_discord_show_progress", "Show progress"),
                checked = settings.discordShowProgress,
                onCheckedChanged = { v -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(discordShowProgress = v)) } },
            )
            SwitchPreferenceWidget(
                title = stringRes("desktop_discord_show_timestamps", "Show timestamps"),
                checked = settings.discordShowTimestamps,
                onCheckedChanged = { v -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(discordShowTimestamps = v)) } },
            )
            SwitchPreferenceWidget(
                title = stringRes("pref_discord_incognito", "Discord incognito mode"),
                checked = settings.discordIncognito,
                onCheckedChanged = { v ->
                    appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(discordIncognito = v)) }
                    if (v) appState.discordRpc.clear()
                },
            )
            EditTextPreferenceWidget(
                title = stringRes("pref_discord_custom_message", "Custom message"),
                value = settings.discordCustomMessage,
                onValueConfirm = { msg ->
                    appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(discordCustomMessage = msg.trim())) }
                },
            )
            ListPreferenceWidget(
                title = stringRes("desktop_discord_activity_type", "Activity type"),
                selectedValue = settings.discordActivityType,
                entries = listOf(
                    3 to stringRes("desktop_discord_watching", "Watching"),
                    0 to stringRes("desktop_discord_playing", "Playing"),
                    2 to stringRes("desktop_discord_listening", "Listening"),
                    5 to stringRes("desktop_discord_competing", "Competing"),
                ),
                onValueSelected = { t ->
                    appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(discordActivityType = t)) }
                },
            )
            EditTextPreferenceWidget(
                title = stringRes("desktop_discord_button_label", "Custom button label"),
                value = settings.discordButtonLabel,
                placeholder = "Animetail",
                onValueConfirm = { lbl ->
                    appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(discordButtonLabel = lbl.trim())) }
                },
            )
            EditTextPreferenceWidget(
                title = stringRes("desktop_discord_button_url", "Custom button URL"),
                value = settings.discordButtonUrl,
                placeholder = "https://github.com/Animetailapp/Animetail",
                onValueConfirm = { url ->
                    appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(discordButtonUrl = url.trim())) }
                },
            )

            // Discord Multi-Account Manager (SettingsDiscordAccountsScreen parity)
            HorizontalDivider()
            HighlightableSection("discord_accounts", highlightedKey) {
                Column {
                    PreferenceGroupHeader(stringRes("desktop_discord_accounts", "Discord accounts"))
                    var newAccountName by remember { mutableStateOf("") }
                    var newAccountToken by remember { mutableStateOf("") }
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedTextField(
                                value = newAccountName,
                                onValueChange = { newAccountName = it },
                                label = { Text(stringRes("name", "Account name")) },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = newAccountToken,
                                onValueChange = { newAccountToken = it },
                                label = { Text(stringRes("desktop_api_key", "Token (optional)")) },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                modifier = Modifier.weight(1f),
                            )
                            Button(
                                enabled = newAccountName.isNotBlank(),
                                onClick = {
                                    val cleanName = newAccountName.trim()
                                    val accountId = "acc_${System.currentTimeMillis()}"
                                    val account = DiscordAccountProfile(
                                        id = accountId,
                                        name = cleanName,
                                        token = newAccountToken.trim(),
                                        customMessage = settings.discordCustomMessage,
                                        activityType = settings.discordActivityType,
                                        buttonLabel = settings.discordButtonLabel,
                                        buttonUrl = settings.discordButtonUrl,
                                        useChapterTitle = settings.discordUseChapterTitle,
                                        showProgress = settings.discordShowProgress,
                                        showTimestamps = settings.discordShowTimestamps,
                                        incognito = settings.discordIncognito,
                                    )
                                    appState.settingsStore.update { cur ->
                                        cur.copy(appExtra = cur.appExtra.copy(discordAccounts = cur.discordAccounts + account, discordActiveAccountId = accountId))
                                    }
                                    newAccountName = ""
                                    newAccountToken = ""
                                    appState.showMessage(
                                        "${strings.getOrDefault("desktop_discord_profile_saved", "Saved")}: $cleanName",
                                    )
                                },
                            ) { Text(stringRes("desktop_discord_add_account", "Add")) }
                        }

                        if (settings.discordAccounts.isEmpty()) {
                            Text(
                                text = stringRes("empty_screen", "No accounts configured yet"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            settings.discordAccounts.forEach { acc ->
                                val isActive = acc.id == settings.discordActiveAccountId
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isActive) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainer
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            appState.settingsStore.update {
                                                it.copy(appExtra = it.appExtra.copy(discordActiveAccountId = acc.id, discordActivityType = acc.activityType, discordCustomMessage = acc.customMessage, discordButtonLabel = acc.buttonLabel, discordButtonUrl = acc.buttonUrl, discordUseChapterTitle = acc.useChapterTitle, discordShowProgress = acc.showProgress, discordShowTimestamps = acc.showTimestamps, discordIncognito = acc.incognito))
                                            }
                                            appState.showMessage(
                                                "${strings.getOrDefault("desktop_discord_profile_applied", "Active")}: ${acc.name}",
                                            )
                                        },
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                Text(
                                                    text = acc.name,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                )
                                                if (isActive) {
                                                    Surface(
                                                        color = MaterialTheme.colorScheme.primary,
                                                        contentColor = MaterialTheme.colorScheme.onPrimary,
                                                        shape = RoundedCornerShape(6.dp),
                                                    ) {
                                                        Text(
                                                            text = stringRes("desktop_discord_active", "Active"),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            modifier = Modifier.padding(
                                                                horizontal = 6.dp,
                                                                vertical = 2.dp,
                                                            ),
                                                        )
                                                    }
                                                }
                                            }
                                            val summary = listOfNotNull(
                                                acc.customMessage.takeIf { it.isNotBlank() },
                                                acc.buttonLabel.takeIf { it.isNotBlank() },
                                                if (acc.incognito) {
                                                    stringRes("pref_discord_incognito", "Incognito")
                                                } else {
                                                    null
                                                },
                                            ).joinToString(" • ")
                                            if (summary.isNotBlank()) {
                                                Text(
                                                    text = summary,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                        if (!isActive) {
                                            TextButton(
                                                onClick = {
                                                    appState.settingsStore.update {
                                                        it.copy(appExtra = it.appExtra.copy(discordActiveAccountId = acc.id, discordActivityType = acc.activityType, discordCustomMessage = acc.customMessage, discordButtonLabel = acc.buttonLabel, discordButtonUrl = acc.buttonUrl, discordUseChapterTitle = acc.useChapterTitle, discordShowProgress = acc.showProgress, discordShowTimestamps = acc.showTimestamps, discordIncognito = acc.incognito))
                                                    }
                                                },
                                            ) {
                                                Text(stringRes("desktop_discord_switch", "Switch"))
                                            }
                                        }
                                        IconButton(
                                            onClick = {
                                                appState.settingsStore.update { cur ->
                                                    val remaining = cur.discordAccounts.filterNot { it.id == acc.id }
                                                    cur.copy(appExtra = cur.appExtra.copy(discordAccounts = remaining, discordActiveAccountId = if (isActive) {
                                                            remaining.firstOrNull()?.id.orEmpty()
                                                        } else {
                                                            cur.discordActiveAccountId
                                                        }))
                                                }
                                            },
                                        ) {
                                            Icon(
                                                Icons.Default.Delete,
                                                contentDescription = stringRes("action_delete", "Delete"),
                                                tint = MaterialTheme.colorScheme.error,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Legacy saved profiles
            if (settings.discordSavedProfiles.isNotEmpty()) {
                HorizontalDivider()
                PreferenceGroupHeader(stringRes("desktop_discord_profiles", "Saved Discord profiles"))
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    settings.discordSavedProfiles.forEach { encoded ->
                        val parts = encoded.split("|")
                        val profileName = parts.getOrNull(0).orEmpty().ifBlank { encoded }
                        val actType = parts.getOrNull(1)?.toIntOrNull() ?: 3
                        val customMsg = parts.getOrNull(2).orEmpty()
                        val btnLbl = parts.getOrNull(3).orEmpty()
                        val btnUrl = parts.getOrNull(4).orEmpty()
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    appState.settingsStore.update {
                                        it.copy(appExtra = it.appExtra.copy(discordActivityType = actType, discordCustomMessage = customMsg, discordButtonLabel = btnLbl, discordButtonUrl = btnUrl))
                                    }
                                    appState.showMessage(
                                        "${strings.getOrDefault("desktop_discord_profile_applied", "Applied")}: $profileName",
                                    )
                                },
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = profileName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    val summary = listOfNotNull(
                                        customMsg.takeIf { it.isNotBlank() },
                                        btnLbl.takeIf { it.isNotBlank() },
                                    ).joinToString(" • ")
                                    if (summary.isNotBlank()) {
                                        Text(
                                            text = summary,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        appState.settingsStore.update { cur ->
                                            cur.copy(appExtra = cur.appExtra.copy(discordSavedProfiles = cur.discordSavedProfiles - encoded))
                                        }
                                    },
                                ) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = stringRes("action_delete", "Delete"),
                                        tint = MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}


