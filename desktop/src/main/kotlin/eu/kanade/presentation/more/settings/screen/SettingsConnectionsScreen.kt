package eu.kanade.presentation.more.settings.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.core.DiscordAccountProfile
import com.animetail.desktop.i18n.LocalStrings
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.ui.DesktopAppState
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

    if (showDiscordSettings) {
        DiscordSettingsSubscreen(
            appState = appState,
            settings = settings,
            isConnected = isConnected,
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
    onBack: () -> Unit,
) {
    val strings = LocalStrings.current
    val activityEntries = mapOf(
        3 to stringRes("desktop_discord_watching", "Watching"),
        0 to stringRes("desktop_discord_playing", "Playing"),
        2 to stringRes("desktop_discord_listening", "Listening"),
        5 to stringRes("desktop_discord_competing", "Competing"),
    )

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
            ConnectionsLogoIcon(
                serviceName = "Discord",
                logoColor = Color(0xFF5865F2),
                icon = SimpleIcons.Discord,
                modifier = Modifier.size(32.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Discord",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = if (isConnected) {
                        stringRes("desktop_discord_connected", "Discord IPC: Connected")
                    } else {
                        stringRes("desktop_discord_disconnected", "Discord IPC: Disconnected")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isConnected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        HorizontalDivider()

        val items = listOf(
            Preference.PreferenceGroup(
                title = stringRes("pref_discord_rpc", "Discord Rich Presence"),
                preferenceItems = listOf(
                    rememberSwitchPref(
                        key = "pref_discord_rpc",
                        checked = settings.discordRpcEnabled,
                        title = stringRes("pref_discord_rpc", "Discord Rich Presence"),
                        onSet = { v ->
                            appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(discordRpcEnabled = v)) }
                            if (!v) appState.discordRpc.clear()
                        },
                    ),
                    rememberSwitchPref(
                        key = "discord_chapter_title",
                        checked = settings.discordUseChapterTitle,
                        title = stringRes("chapters", "Show chapter / episode title"),
                        onSet = { v ->
                            appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(discordUseChapterTitle = v)) }
                        },
                    ),
                    rememberSwitchPref(
                        key = "pref_discord_show_progress",
                        checked = settings.discordShowProgress,
                        title = stringRes("pref_discord_show_progress", "Show progress"),
                        onSet = { v ->
                            appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(discordShowProgress = v)) }
                        },
                    ),
                    rememberSwitchPref(
                        key = "desktop_discord_show_timestamps",
                        checked = settings.discordShowTimestamps,
                        title = stringRes("desktop_discord_show_timestamps", "Show timestamps"),
                        onSet = { v ->
                            appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(discordShowTimestamps = v)) }
                        },
                    ),
                    rememberSwitchPref(
                        key = "pref_discord_incognito",
                        checked = settings.discordIncognito,
                        title = stringRes("pref_discord_incognito", "Discord incognito mode"),
                        onSet = { v ->
                            appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(discordIncognito = v)) }
                            if (v) appState.discordRpc.clear()
                        },
                    ),
                    Preference.PreferenceItem.EditTextPreference(
                        value = settings.discordCustomMessage,
                        title = stringRes("pref_discord_custom_message", "Custom message"),
                        canBeBlank = true,
                        onValueChanged = { msg ->
                            appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(discordCustomMessage = msg.trim())) }
                            true
                        },
                    ),
                    Preference.PreferenceItem.ListPreference(
                        value = settings.discordActivityType,
                        entries = activityEntries,
                        title = stringRes("desktop_discord_activity_type", "Activity type"),
                        onValueChanged = { t ->
                            appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(discordActivityType = t)) }
                            true
                        },
                    ),
                    Preference.PreferenceItem.EditTextPreference(
                        value = settings.discordButtonLabel,
                        title = stringRes("desktop_discord_button_label", "Custom button label"),
                        canBeBlank = true,
                        onValueChanged = { lbl ->
                            appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(discordButtonLabel = lbl.trim())) }
                            true
                        },
                    ),
                    Preference.PreferenceItem.EditTextPreference(
                        value = settings.discordButtonUrl,
                        title = stringRes("desktop_discord_button_url", "Custom button URL"),
                        canBeBlank = true,
                        onValueChanged = { url ->
                            appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(discordButtonUrl = url.trim())) }
                            true
                        },
                    ),
                ),
            ),
            Preference.PreferenceGroup(
                title = stringRes("desktop_discord_accounts", "Discord accounts"),
                preferenceItems = listOf(
                    Preference.PreferenceItem.CustomPreference(
                        title = "discord_accounts",
                        content = {
                            DiscordAccountsSection(appState = appState, settings = settings, strings = strings)
                        },
                    ),
                ),
            ),
        )

        PreferenceScreen(items = items)
    }
}

@Composable
private fun DiscordAccountsSection(
    appState: DesktopAppState,
    settings: AppSettings,
    strings: com.animetail.desktop.i18n.DesktopStrings,
) {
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
                        cur.copy(
                            appExtra = cur.appExtra.copy(
                                discordAccounts = cur.discordAccounts + account,
                                discordActiveAccountId = accountId,
                            ),
                        )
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
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                            val summary = listOfNotNull(
                                acc.customMessage.takeIf { it.isNotBlank() },
                                acc.buttonLabel.takeIf { it.isNotBlank() },
                                if (acc.incognito) stringRes("pref_discord_incognito", "Incognito") else null,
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
                            ) { Text(stringRes("desktop_discord_switch", "Switch")) }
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
