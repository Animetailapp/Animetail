package eu.kanade.presentation.more.settings.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.core.DiscordAccountProfile
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.ui.DesktopAppState
import com.animetail.desktop.ui.components.openUrlInBrowser
import eu.kanade.presentation.components.ConnectionsLogoIcon
import eu.kanade.presentation.more.settings.Preference
import eu.kanade.presentation.more.settings.PreferenceScreen
import eu.kanade.presentation.more.settings.screen.player.rememberSwitchPref
import mihon.icons.simpleicons.Discord
import mihon.icons.simpleicons.SimpleIcons

/**
 * 1:1 Android `SettingsConnectionsScreen` on `PreferenceScreen`.
 * Clicking the Discord row pushes into the Discord RPC + multi-account subscreen
 * (matching `navigator.push(SettingsDiscordScreen)` in Android).
 */
@Composable
internal fun ConnectionsSettingsPane(
    appState: DesktopAppState,
    settings: AppSettings,
    highlightedKey: String?,
) {
    val isConnected by appState.discordRpc.isConnected.collectAsState()
    var showDiscordSettings by remember(highlightedKey) {
        mutableStateOf(highlightedKey == "discord_rpc" || highlightedKey == "discord_accounts")
    }
    var showDiscordAccounts by remember(highlightedKey) {
        mutableStateOf(highlightedKey == "discord_accounts")
    }

    if (showDiscordAccounts) {
        DiscordAccountsSubscreen(
            appState = appState,
            settings = settings,
            onBack = {
                showDiscordAccounts = false
                if (highlightedKey == "discord_accounts") showDiscordSettings = true
            },
        )
        return
    }

    if (showDiscordSettings) {
        DiscordSettingsSubscreen(
            appState = appState,
            settings = settings,
            isConnected = isConnected,
            onOpenAccounts = { showDiscordAccounts = true },
            onBack = { showDiscordSettings = false },
        )
        return
    }

    val statusText = if (isConnected) {
        stringRes("desktop_discord_connected", "Discord IPC: Connected")
    } else if (settings.discordRpcEnabled) {
        stringRes("desktop_discord_disconnected", "Discord IPC: Disconnected")
    } else {
        ""
    }

    val items = listOf(
        Preference.PreferenceGroup(
            title = stringRes("special_services", "Special Services"),
            preferenceItems = listOf(
                Preference.PreferenceItem.ConnectionsPreference(
                    title = "Discord",
                    subtitle = statusText,
                    isLoggedIn = isConnected || settings.discordRpcEnabled,
                    logo = {
                        ConnectionsLogoIcon(
                            serviceName = "Discord",
                            logoColor = Color(0xFF5865F2),
                            icon = SimpleIcons.Discord,
                        )
                    },
                    onClick = { showDiscordSettings = true },
                ),
                Preference.PreferenceItem.InfoPreference(
                    stringRes(
                        "connections_discord_info",
                        "This Discord Service works through token logging. Use at your own risk. " +
                            "Your token is stored locally and Animetail does not share it anywhere else",
                    ),
                ),
                Preference.PreferenceItem.InfoPreference(
                    stringRes(
                        "connections_info",
                        "Special Services that are unique to Animetail and enhance the way you use the app",
                    ),
                ),
            ),
        ),
    )

    PreferenceScreen(
        items = items,
    )
}

@Composable
private fun DiscordSettingsSubscreen(
    appState: DesktopAppState,
    settings: AppSettings,
    isConnected: Boolean,
    onOpenAccounts: () -> Unit,
    onBack: () -> Unit,
) {
    val dbVersion by appState.sqlDelight.changes.collectAsState()
    val allAnimeCategories = remember(dbVersion) {
        appState.sqlDelight.getCategories(MediaType.ANIME)
    }
    val enableDRPC = settings.discordRpcEnabled
    val showButtons = settings.discordShowButtons

    var showCustomMessageDialog by remember { mutableStateOf(false) }
    var tempCustomMessage by remember(settings.discordCustomMessage) {
        mutableStateOf(settings.discordCustomMessage)
    }
    var showCategoriesDialog by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }

    if (showCustomMessageDialog) {
        AlertDialog(
            onDismissRequest = {
                showCustomMessageDialog = false
                tempCustomMessage = settings.discordCustomMessage
            },
            title = { Text(stringRes("pref_discord_custom_message", "Custom Message")) },
            text = {
                Column {
                    OutlinedTextField(
                        value = tempCustomMessage,
                        onValueChange = { tempCustomMessage = it },
                        label = {
                            Text(
                                stringRes(
                                    "pref_discord_custom_message_summary",
                                    "Custom message that will be displayed on Discord",
                                ),
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                    TextButton(
                        onClick = {
                            appState.settingsStore.update {
                                it.copy(appExtra = it.appExtra.copy(discordCustomMessage = ""))
                            }
                            tempCustomMessage = ""
                        },
                        modifier = Modifier.align(Alignment.End),
                    ) {
                        Text(stringRes("action_reset", "Reset"))
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        appState.settingsStore.update {
                            it.copy(appExtra = it.appExtra.copy(discordCustomMessage = tempCustomMessage))
                        }
                        showCustomMessageDialog = false
                    },
                ) {
                    Text(stringRes("action_ok", "OK"))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showCustomMessageDialog = false
                        tempCustomMessage = settings.discordCustomMessage
                    },
                ) {
                    Text(stringRes("action_cancel", "Cancel"))
                }
            },
        )
    }

    if (showCategoriesDialog) {
        var selected by remember(settings.discordIncognitoCategories) {
            mutableStateOf(settings.discordIncognitoCategories)
        }
        AlertDialog(
            onDismissRequest = { showCategoriesDialog = false },
            title = { Text(stringRes("general_categories", "Categories")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringRes(
                            "pref_discord_incognito_categories_details",
                            "Entries in included categories will not be displayed in Discord",
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (allAnimeCategories.isEmpty()) {
                        Text(
                            text = stringRes("information_empty_category", "No categories"),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    } else {
                        allAnimeCategories.forEach { cat ->
                            val idStr = cat.id.toString()
                            val checked = idStr in selected
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selected = if (checked) selected - idStr else selected + idStr
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Checkbox(checked = checked, onCheckedChange = null)
                                Text(cat.name)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        appState.settingsStore.update {
                            it.copy(appExtra = it.appExtra.copy(discordIncognitoCategories = selected))
                        }
                        showCategoriesDialog = false
                    },
                ) { Text(stringRes("action_ok", "OK")) }
            },
            dismissButton = {
                TextButton(onClick = { showCategoriesDialog = false }) {
                    Text(stringRes("action_cancel", "Cancel"))
                }
            },
        )
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text(stringRes("logout_title", "Log out from %s?", "Discord")) },
            confirmButton = {
                TextButton(
                    onClick = {
                        appState.settingsStore.update {
                            it.copy(
                                appExtra = it.appExtra.copy(
                                    discordRpcEnabled = false,
                                    discordActiveAccountId = "",
                                ),
                            )
                        }
                        appState.discordRpc.clear()
                        showLogoutDialog = false
                    },
                ) { Text(stringRes("logout", "Log out")) }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text(stringRes("action_cancel", "Cancel"))
                }
            },
        )
    }

    val statusEntries = mapOf(
        -1 to stringRes("pref_discord_dnd", "⛔ Do Not Disturb"),
        0 to stringRes("pref_discord_idle", "🌙 Idle"),
        1 to stringRes("pref_discord_online", "🟢 Online"),
    )

    val noneLabel = stringRes("none", "None")
    val includedLabel = remember(allAnimeCategories, settings.discordIncognitoCategories, noneLabel) {
        if (settings.discordIncognitoCategories.isEmpty()) {
            noneLabel
        } else {
            allAnimeCategories
                .filter { it.id.toString() in settings.discordIncognitoCategories }
                .joinToString { it.name }
                .ifBlank { noneLabel }
        }
    }

    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringRes("action_bar_up_description", "Navigate up"),
                )
            }
            Text(
                text = stringRes("pref_category_connections", "Connections"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { openUrlInBrowser("https://tachiyomi.org/help/guides/tracking/") }) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                    contentDescription = stringRes("tracking_guide", "Tracking guide"),
                )
            }
        }
        HorizontalDivider()

        val items = listOf(
            Preference.PreferenceItem.TextPreference(
                title = stringRes("discord_accounts", "Discord Accounts"),
                onClick = onOpenAccounts,
            ),
            Preference.PreferenceGroup(
                title = stringRes("connections_discord", "Discord"),
                preferenceItems = listOf(
                    rememberSwitchPref(
                        key = "pref_enable_discord_rpc",
                        checked = enableDRPC,
                        title = stringRes("pref_enable_discord_rpc", "Enable Discord Rich Presence"),
                        onSet = { v ->
                            appState.settingsStore.update {
                                it.copy(appExtra = it.appExtra.copy(discordRpcEnabled = v))
                            }
                            if (!v) appState.discordRpc.clear()
                        },
                    ),
                    rememberSwitchPref(
                        key = "show_chapters_titles_title",
                        checked = settings.discordUseChapterTitle,
                        enabled = enableDRPC,
                        title = stringRes("show_chapters_titles_title", "Show Episodes/Chapters Titles"),
                        subtitle = stringRes(
                            "show_chapters_titles_subtitle",
                            "Show the title of the episode/chapter you are reading",
                        ),
                        onSet = { v ->
                            appState.settingsStore.update {
                                it.copy(appExtra = it.appExtra.copy(discordUseChapterTitle = v))
                            }
                        },
                    ),
                    Preference.PreferenceItem.ListPreference(
                        value = settings.discordRpcStatus,
                        title = stringRes("pref_discord_status", "Discord Status"),
                        entries = statusEntries,
                        enabled = enableDRPC,
                        onValueChanged = { s ->
                            appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(discordRpcStatus = s)) }
                            true
                        },
                    ),
                ),
            ),
            Preference.PreferenceGroup(
                title = stringRes("general_categories", "Categories"),
                enabled = enableDRPC,
                preferenceItems = listOf(
                    rememberSwitchPref(
                        key = "pref_discord_incognito",
                        checked = settings.discordIncognito,
                        title = stringRes("pref_discord_incognito", "Discord Incognito mode"),
                        subtitle = stringRes(
                            "pref_discord_incognito_summary",
                            "Overridden when Incognito Mode is enabled",
                        ),
                        onSet = { v ->
                            appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(discordIncognito = v)) }
                            if (v) appState.discordRpc.clear()
                        },
                    ),
                    Preference.PreferenceItem.TextPreference(
                        title = stringRes("general_categories", "Categories"),
                        subtitle = includedLabel,
                        onClick = { showCategoriesDialog = true },
                    ),
                    Preference.PreferenceItem.InfoPreference(
                        stringRes(
                            "pref_discord_incognito_categories_details",
                            "Entries in included categories will not be displayed in Discord",
                        ),
                    ),
                ),
            ),
            Preference.PreferenceGroup(
                title = stringRes("pref_category_discord_customization", "Discord Customization"),
                enabled = enableDRPC,
                preferenceItems = listOf(
                    Preference.PreferenceItem.TextPreference(
                        title = stringRes("pref_discord_custom_message", "Custom Message"),
                        subtitle = stringRes(
                            "pref_discord_custom_message_summary",
                            "Custom message that will be displayed on Discord",
                        ),
                        onClick = { showCustomMessageDialog = true },
                    ),
                    rememberSwitchPref(
                        key = "pref_discord_show_progress",
                        checked = settings.discordShowProgress,
                        title = stringRes("pref_discord_show_progress", "Show Progress"),
                        subtitle = stringRes(
                            "pref_discord_show_progress_summary",
                            "Display the current episode/chapter progress",
                        ),
                        onSet = { v ->
                            appState.settingsStore.update {
                                it.copy(appExtra = it.appExtra.copy(discordShowProgress = v))
                            }
                        },
                    ),
                    rememberSwitchPref(
                        key = "pref_discord_show_timestamp",
                        checked = settings.discordShowTimestamps,
                        title = stringRes("pref_discord_show_timestamp", "Show Time"),
                        subtitle = stringRes("pref_discord_show_timestamp_summary", "Display elapsed/remaining time"),
                        onSet = { v ->
                            appState.settingsStore.update {
                                it.copy(appExtra = it.appExtra.copy(discordShowTimestamps = v))
                            }
                        },
                    ),
                    rememberSwitchPref(
                        key = "pref_discord_show_buttons",
                        checked = settings.discordShowButtons,
                        title = stringRes("pref_discord_show_buttons", "Show Buttons"),
                        subtitle = stringRes(
                            "pref_discord_show_buttons_summary",
                            "Display buttons to download the app or join the Discord server",
                        ),
                        onSet = { v ->
                            appState.settingsStore.update {
                                it.copy(appExtra = it.appExtra.copy(discordShowButtons = v))
                            }
                        },
                    ),
                    rememberSwitchPref(
                        key = "pref_discord_show_download_button",
                        checked = settings.discordShowDownloadButton,
                        enabled = showButtons,
                        title = stringRes("pref_discord_show_download_button", "Show Download Button"),
                        subtitle = stringRes(
                            "pref_discord_show_download_button_summary",
                            "Displays a button to download the app",
                        ),
                        onSet = { v ->
                            appState.settingsStore.update {
                                it.copy(appExtra = it.appExtra.copy(discordShowDownloadButton = v))
                            }
                        },
                    ),
                    rememberSwitchPref(
                        key = "pref_discord_show_discord_button",
                        checked = settings.discordShowDiscordButton,
                        enabled = showButtons,
                        title = stringRes("pref_discord_show_discord_button", "Show Discord Button"),
                        subtitle = stringRes(
                            "pref_discord_show_discord_button_summary",
                            "Displays a button to join the Discord server",
                        ),
                        onSet = { v ->
                            appState.settingsStore.update {
                                it.copy(appExtra = it.appExtra.copy(discordShowDiscordButton = v))
                            }
                        },
                    ),
                ),
            ),
            Preference.PreferenceItem.TextPreference(
                title = stringRes("logout", "Log out"),
                onClick = { showLogoutDialog = true },
            ),
        )

        PreferenceScreen(items = items)
    }
}

@Composable
private fun DiscordAccountsSubscreen(
    appState: DesktopAppState,
    settings: AppSettings,
    onBack: () -> Unit,
) {
    var showAddDialog by remember { mutableStateOf(false) }

    if (showAddDialog) {
        var name by remember { mutableStateOf("") }
        var token by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(stringRes("discord_accounts", "Discord Accounts")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(stringRes("name", "Username")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = token,
                        onValueChange = { token = it },
                        label = { Text(stringRes("desktop_api_key", "Token")) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = name.isNotBlank(),
                    onClick = {
                        val accountId = "acc_${System.currentTimeMillis()}"
                        val account = DiscordAccountProfile(
                            id = accountId,
                            name = name.trim(),
                            token = token.trim(),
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
                            cur.copy(
                                appExtra = cur.appExtra.copy(
                                    discordAccounts = cur.discordAccounts + account,
                                    discordActiveAccountId = accountId,
                                ),
                            )
                        }
                        showAddDialog = false
                    },
                ) { Text(stringRes("action_add", "Add")) }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text(stringRes("action_cancel", "Cancel"))
                }
            },
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringRes("action_bar_up_description", "Navigate up"),
                )
            }
            Text(
                text = stringRes("discord_accounts", "Discord Accounts"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { showAddDialog = true }) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = stringRes("action_add", "Add"),
                )
            }
        }
        HorizontalDivider()

        Box(modifier = Modifier.fillMaxSize()) {
            if (settings.discordAccounts.isEmpty()) {
                Text(
                    text = stringRes("no_accounts_found", "No accounts found"),
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(16.dp),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(16.dp),
                ) {
                    items(settings.discordAccounts, key = { it.id }) { acc ->
                        val isActive = acc.id == settings.discordActiveAccountId
                        Card(
                            onClick = {
                                appState.settingsStore.update {
                                    it.copy(
                                        appExtra = it.appExtra.copy(
                                            discordActiveAccountId = acc.id,
                                            discordActivityType = acc.activityType,
                                            discordCustomMessage = acc.customMessage,
                                            discordButtonLabel = acc.buttonLabel,
                                            discordButtonUrl = acc.buttonUrl,
                                            discordUseChapterTitle = acc.useChapterTitle,
                                            discordShowProgress = acc.showProgress,
                                            discordShowTimestamps = acc.showTimestamps,
                                            discordIncognito = acc.incognito,
                                        ),
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                ConnectionsLogoIcon(
                                    serviceName = "Discord",
                                    logoColor = Color(0xFF5865F2),
                                    icon = SimpleIcons.Discord,
                                    modifier = Modifier.size(40.dp),
                                )
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 16.dp),
                                ) {
                                    Text(
                                        text = acc.name,
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                    if (isActive) {
                                        Text(
                                            text = stringRes("active_account", "Active Account"),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        appState.settingsStore.update { cur ->
                                            val remaining = cur.discordAccounts.filterNot { it.id == acc.id }
                                            cur.copy(
                                                appExtra = cur.appExtra.copy(
                                                    discordAccounts = remaining,
                                                    discordActiveAccountId = if (isActive) {
                                                        remaining.firstOrNull()?.id.orEmpty()
                                                    } else {
                                                        cur.discordActiveAccountId
                                                    },
                                                ),
                                            )
                                        }
                                    },
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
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
