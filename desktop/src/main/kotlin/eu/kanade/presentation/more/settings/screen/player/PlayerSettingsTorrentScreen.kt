package eu.kanade.presentation.more.settings.screen.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import aniyomi.core.common.torrent.TorrentPreferences
import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.core.TorrentProxyMode
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.player.TorrentServerConfig
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.more.settings.Preference
import eu.kanade.presentation.more.settings.PreferenceScaffold
import eu.kanade.tachiyomi.data.torrent.service.TorrentServerService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.net.URI

/**
 * 1:1 Android `PlayerSettingsTorrentScreen` (exact 6 items & order).
 */
@Composable
fun PlayerSettingsTorrentScreen(
    appState: DesktopAppState,
    settings: AppSettings,
    onBack: () -> Unit,
) {
    PreferenceScaffold(
        titleKey = "pref_player_torrents",
        defaultTitle = "Torrents",
        onBackPressed = onBack,
        itemsProvider = { playerSettingsTorrentItems(appState, settings) },
    )
}

@Composable
internal fun playerSettingsTorrentItems(
    appState: DesktopAppState,
    settings: AppSettings,
): List<Preference> {
    val enabled = settings.torrentServerEnabled
    val scope = rememberCoroutineScope()
    val androidTorrentPrefs = remember(appState) { TorrentPreferences(appState.preferenceStore) }
    val androidTrackersPref = remember(androidTorrentPrefs) { androidTorrentPrefs.torrServerTrackers() }
    val defaultTrackers = remember(androidTrackersPref) { androidTrackersPref.defaultValue() }
    val effectiveTrackers = settings.torrentTrackers.ifBlank { defaultTrackers }
    val shownNoticePref = remember(androidTorrentPrefs) {
        androidTorrentPrefs.torrServerShownNotice()
    }
    var isNoticeShown by rememberSaveable { mutableStateOf(false) }

    if (isNoticeShown) {
        AlertDialog(
            onDismissRequest = { isNoticeShown = false },
            title = { Text(stringRes("pref_player_torrents_notice", "Notice")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(
                        stringRes(
                            "pref_player_torrents_notice_text",
                            "Streaming torrents downloads and shares pieces peer-to-peer. Ensure you have permission to access the content you stream.",
                        ),
                    )
                    Text(
                        stringRes(
                            "pref_player_torrents_notice_footer",
                            "You are responsible for complying with local laws.",
                        ),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { isNoticeShown = false }) {
                    Text(text = stringRes("action_ok", "OK"))
                }
            },
        )
    }

    val proxyEntries = mapOf(
        TorrentProxyMode.NONE to stringRes("pref_player_torrents_proxy_mode_none", "None"),
        TorrentProxyMode.TRACKER to stringRes("pref_player_torrents_proxy_mode_tracker", "Tracker"),
        TorrentProxyMode.PEERS to stringRes("pref_player_torrents_proxy_mode_peers", "Peers"),
        TorrentProxyMode.FULL to stringRes("pref_player_torrents_proxy_mode_full", "Full"),
    )
    return listOf(
        rememberSwitchPref(
            key = "pref_player_torrents_enable",
            checked = enabled,
            title = stringRes("pref_player_torrents_enable", "Enable torrent server"),
            onSet = { v ->
                if (v && !shownNoticePref.get()) {
                    isNoticeShown = true
                    shownNoticePref.set(true)
                }
                appState.settingsStore.update {
                    it.copy(playerExtra = it.playerExtra.copy(torrentServerEnabled = v))
                }
                if (v) {
                    val enabledSettings = settings.copy(
                        playerExtra = settings.playerExtra.copy(torrentServerEnabled = true),
                    )
                    val cfg = TorrentServerConfig.fromSettings(enabledSettings)
                    scope.launch(Dispatchers.IO) {
                        TorrentServerService.ensureRunning(cfg)
                            .onFailure { err ->
                                appState.showMessage("TorrServer: ${err.message.orEmpty()}")
                            }
                    }
                } else {
                    scope.launch(Dispatchers.IO) {
                        TorrentServerService.stop()
                    }
                }
            },
        ),
        Preference.PreferenceItem.EditTextInfoPreference(
            value = settings.torrentServerPort.toString(),
            dialogSubtitle = stringRes("pref_player_torrents_port_summary", "Local port for TorrServer (0–65535)"),
            title = stringRes("pref_player_torrents_port", "Port"),
            enabled = enabled,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            validate = { raw -> raw.toIntOrNull()?.let { it in 0..65535 } == true },
            errorMessage = { _ -> stringRes("pref_player_torrents_port_error", "Invalid port (0–65535)") },
            onValueChanged = { raw ->
                val p = raw.toIntOrNull() ?: return@EditTextInfoPreference false
                appState.settingsStore.update {
                    it.copy(playerExtra = it.playerExtra.copy(torrentServerPort = p))
                }
                true
            },
        ),
        Preference.PreferenceItem.MultiLineEditTextPreference(
            value = effectiveTrackers,
            title = stringRes("pref_player_torrents_trackers", "Trackers"),
            subtitle = effectiveTrackers.lines().take(2).joinToString(
                separator = "\n",
                postfix = if (effectiveTrackers.lines().size > 2) "\n..." else "",
            ),
            canBeBlank = true,
            enabled = enabled,
            onValueChanged = { v ->
                androidTrackersPref.set(v)
                appState.settingsStore.update {
                    it.copy(playerExtra = it.playerExtra.copy(torrentTrackers = v))
                }
                true
            },
        ),
        Preference.PreferenceItem.TextPreference(
            title = stringRes("pref_player_torrents_trackers_reset", "Reset trackers"),
            enabled = enabled && effectiveTrackers != defaultTrackers,
            onClick = {
                androidTrackersPref.delete()
                appState.settingsStore.update {
                    it.copy(playerExtra = it.playerExtra.copy(torrentTrackers = defaultTrackers))
                }
            },
        ),
        Preference.PreferenceItem.ListPreference(
            value = settings.torrentProxyMode,
            entries = proxyEntries,
            title = stringRes("pref_player_torrents_proxy_mode", "Proxy mode"),
            enabled = enabled,
            onValueChanged = { mode ->
                appState.settingsStore.update {
                    it.copy(playerExtra = it.playerExtra.copy(torrentProxyMode = mode))
                }
                true
            },
        ),
        Preference.PreferenceItem.EditTextInfoPreference(
            value = settings.torrentProxyUrl,
            title = stringRes("pref_player_torrents_proxy_url", "Proxy URL"),
            dialogSubtitle = stringRes(
                "pref_player_torrents_proxy_url_dialog",
                "Supported schemes: http, https, socks4, socks4a, socks5, socks5h",
            ),
            enabled = enabled && settings.torrentProxyMode != TorrentProxyMode.NONE,
            validate = { raw ->
                val uri = runCatching { URI(raw.trim()) }.getOrNull() ?: return@EditTextInfoPreference false
                uri.scheme in setOf("http", "https", "socks4", "socks4a", "socks5", "socks5h") &&
                    !uri.host.isNullOrBlank()
            },
            errorMessage = { raw ->
                val uri = runCatching { URI(raw.trim()) }.getOrNull()
                when {
                    uri == null || uri.scheme.isNullOrBlank() || uri.host.isNullOrBlank() ->
                        stringRes("pref_player_torrents_proxy_url_invalid_uri", "Invalid URI")

                    else ->
                        stringRes(
                            "pref_player_torrents_proxy_url_invalid_protocol",
                            "Unsupported protocol: %s",
                            uri.scheme,
                        )
                }
            },
            onValueChanged = { v ->
                appState.settingsStore.update {
                    it.copy(playerExtra = it.playerExtra.copy(torrentProxyUrl = v.trim()))
                }
                true
            },
        ),
    )
}
