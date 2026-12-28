package eu.kanade.presentation.more.settings.screen.player

import androidx.compose.runtime.Composable
import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.more.settings.Preference
import eu.kanade.presentation.more.settings.PreferenceScaffold

/**
 * 1:1 Android `PlayerSettingsSubtitleScreen` (exact 4 items & order).
 */
@Composable
fun PlayerSettingsSubtitleScreen(
    appState: DesktopAppState,
    settings: AppSettings,
    onBack: () -> Unit,
) {
    PreferenceScaffold(
        titleKey = "pref_player_subtitle",
        defaultTitle = "Subtitle",
        onBackPressed = onBack,
        itemsProvider = { playerSettingsSubtitleItems(appState, settings) },
    )
}

@Composable
internal fun playerSettingsSubtitleItems(
    appState: DesktopAppState,
    settings: AppSettings,
): List<Preference> {
    return listOf(
        Preference.PreferenceItem.EditTextInfoPreference(
            value = settings.playerPreferredSubLang,
            dialogSubtitle = stringRes(
                "pref_player_subtitle_lang_info",
                "Comma-separated ISO 639-1/639-2 language codes (e.g. es, en)",
            ),
            title = stringRes("pref_player_subtitle_lang", "Preferred languages"),
            validate = ::validateLanguageTags,
            errorMessage = { input -> languageTagErrorMessage(input) },
            onValueChanged = { v ->
                appState.settingsStore.update {
                    it.copy(playerExtra = it.playerExtra.copy(playerPreferredSubLang = v.trim()))
                }
                true
            },
        ),
        Preference.PreferenceItem.EditTextInfoPreference(
            value = settings.playerSubWhitelist,
            dialogSubtitle = stringRes(
                "pref_player_subtitle_whitelist_info",
                "Comma-separated substrings to prefer in subtitle titles",
            ),
            title = stringRes("pref_player_subtitle_whitelist", "Whitelist"),
            onValueChanged = { v ->
                appState.settingsStore.update {
                    it.copy(playerExtra = it.playerExtra.copy(playerSubWhitelist = v.trim()))
                }
                true
            },
        ),
        Preference.PreferenceItem.EditTextInfoPreference(
            value = settings.playerSubBlacklist,
            dialogSubtitle = stringRes(
                "pref_player_subtitle_blacklist_info",
                "Comma-separated substrings to ignore in subtitle titles",
            ),
            title = stringRes("pref_player_subtitle_blacklist", "Blacklist"),
            onValueChanged = { v ->
                appState.settingsStore.update {
                    it.copy(playerExtra = it.playerExtra.copy(playerSubBlacklist = v.trim()))
                }
                true
            },
        ),
        rememberSwitchPref(
            key = "pref_player_subtitle_black_bars",
            checked = settings.playerSubBlackBars,
            title = stringRes("pref_player_subtitle_black_bars", "Render subtitles on black bars"),
            subtitle = stringRes(
                "pref_player_subtitle_black_bars_summary",
                "Allow subtitles to render in letterbox areas",
            ),
            onSet = { v ->
                appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerSubBlackBars = v)) }
            },
        ),
    )
}
