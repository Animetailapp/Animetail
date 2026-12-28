package eu.kanade.presentation.more.settings.screen.player

import androidx.compose.runtime.Composable
import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.player.MpvConfigManager
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.more.settings.Preference
import eu.kanade.presentation.more.settings.PreferenceScaffold

/**
 * 1:1 Android `PlayerSettingsAdvancedScreen` (exact 4 items & order).
 */
@Composable
fun PlayerSettingsAdvancedScreen(
    appState: DesktopAppState,
    settings: AppSettings,
    onBack: () -> Unit,
) {
    PreferenceScaffold(
        titleKey = "pref_player_advanced",
        defaultTitle = "Advanced",
        onBackPressed = onBack,
        itemsProvider = { playerSettingsAdvancedItems(appState, settings) },
    )
}

@Composable
internal fun playerSettingsAdvancedItems(
    appState: DesktopAppState,
    settings: AppSettings,
): List<Preference> {
    val configDir = MpvConfigManager.mpvConfigDir(appState.paths.rootDir)
    return listOf(
        rememberSwitchPref(
            key = "pref_mpv_user_files",
            checked = settings.mpvConfEnabled,
            title = stringRes("pref_mpv_user_files", "Use user MPV files"),
            subtitle = stringRes("pref_mpv_user_files_summary", "Load custom mpv.conf and input.conf files"),
            onSet = { v ->
                appState.settingsStore.update { it.copy(mpvConfEnabled = v) }
            },
        ),
        Preference.PreferenceItem.MultiLineEditTextPreference(
            value = settings.mpvConfContent,
            title = stringRes("pref_mpv_conf", "mpv.conf"),
            subtitle = settings.mpvConfContent.lines().take(2).joinToString(
                separator = "\n",
                postfix = if (settings.mpvConfContent.lines().size > 2) "\n..." else "",
            ),
            canBeBlank = true,
            onValueChanged = { content ->
                appState.settingsStore.update { it.copy(mpvConfContent = content) }
                runCatching { MpvConfigManager.saveMpvConf(configDir, content) }
                true
            },
        ),
        Preference.PreferenceItem.MultiLineEditTextPreference(
            value = settings.mpvInputConfContent,
            title = stringRes("pref_mpv_input", "input.conf"),
            subtitle = settings.mpvInputConfContent.lines().take(2).joinToString(
                separator = "\n",
                postfix = if (settings.mpvInputConfContent.lines().size > 2) "\n..." else "",
            ),
            canBeBlank = true,
            onValueChanged = { content ->
                appState.settingsStore.update { it.copy(mpvInputConfContent = content) }
                runCatching { MpvConfigManager.saveInputConf(configDir, content) }
                true
            },
        ),
        rememberSwitchPref(
            key = "pref_detect_op_ed",
            checked = settings.playerDetectOpEd,
            title = stringRes("pref_detect_op_ed", "Detect openings and endings"),
            subtitle = stringRes(
                "pref_detect_op_ed_summary",
                "Analyze episode audio locally to detect OP/ED segments",
            ),
            onSet = { v ->
                appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerDetectOpEd = v)) }
            },
        ),
    )
}
