package eu.kanade.presentation.more.settings.screen.player

import androidx.compose.runtime.Composable
import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.core.PlayerTapAction
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.more.settings.Preference
import eu.kanade.presentation.more.settings.PreferenceScaffold

/**
 * 1:1 Android `PlayerSettingsGesturesScreen` (exact 4 groups & item order).
 */
@Composable
fun PlayerSettingsGesturesScreen(
    appState: DesktopAppState,
    settings: AppSettings,
    onBack: () -> Unit,
) {
    PreferenceScaffold(
        titleKey = "pref_player_gestures",
        defaultTitle = "Gestures",
        onBackPressed = onBack,
        itemsProvider = { playerSettingsGesturesItems(appState, settings) },
    )
}

@Composable
internal fun playerSettingsGesturesItems(
    appState: DesktopAppState,
    settings: AppSettings,
): List<Preference> {
    val tapEntries = mapOf(
        PlayerTapAction.NONE to stringRes("off", "None"),
        PlayerTapAction.SEEK_BACK to stringRes("desktop_action_seek_back", "Seek back"),
        PlayerTapAction.PLAY_PAUSE to stringRes("single_action_playpause", "Play/Pause"),
        PlayerTapAction.SEEK_FORWARD to stringRes("desktop_action_seek_forward", "Seek forward"),
        PlayerTapAction.PREV_EPISODE to stringRes("action_previous_episode", "Previous episode"),
        PlayerTapAction.NEXT_EPISODE to stringRes("action_next_episode", "Next episode"),
    )
    val skipLengthEntries = mapOf(
        30 to stringRes("pref_skip_30", "30 seconds"),
        20 to stringRes("pref_skip_20", "20 seconds"),
        10 to stringRes("pref_skip_10", "10 seconds"),
        5 to stringRes("pref_skip_5", "5 seconds"),
        3 to stringRes("pref_skip_3", "3 seconds"),
        0 to stringRes("pref_skip_disable", "Disabled"),
    )
    return listOf(
        Preference.PreferenceGroup(
            title = stringRes("pref_category_player_seeking", "Seeking"),
            preferenceItems = listOf(
                Preference.PreferenceItem.SliderPreference(
                    value = settings.playerSkipIntroLength.coerceIn(30, 150),
                    valueRange = 30..150,
                    steps = 11,
                    title = stringRes("pref_default_intro_length", "Default intro skip length"),
                    subtitle = "${settings.playerSkipIntroLength}s",
                    onValueChanged = { v ->
                        appState.settingsStore.update {
                            it.copy(playerExtra = it.playerExtra.copy(playerSkipIntroLength = v))
                        }
                        true
                    },
                ),
                Preference.PreferenceItem.ListPreference(
                    value = settings.playerSkipLengthSec,
                    entries = skipLengthEntries,
                    title = stringRes("pref_skip_length", "Double-tap skip length"),
                    onValueChanged = { v ->
                        appState.settingsStore.update {
                            it.copy(playerExtra = it.playerExtra.copy(playerSkipLengthSec = v))
                        }
                        true
                    },
                ),
                rememberSwitchPref(
                    key = "pref_player_smooth_seek",
                    checked = settings.playerSmoothSeek,
                    title = stringRes("pref_player_smooth_seek", "Use exact seeking"),
                    subtitle = stringRes(
                        "pref_player_smooth_seek_summary",
                        "Seek to exact frames instead of keyframes (slower)",
                    ),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(playerExtra = it.playerExtra.copy(playerSmoothSeek = v))
                        }
                    },
                ),
            ),
        ),
        Preference.PreferenceGroup(
            title = stringRes("pref_category_double_tap", "Double tap"),
            preferenceItems = listOf(
                Preference.PreferenceItem.ListPreference(
                    value = settings.playerLeftDoubleTap,
                    entries = tapEntries,
                    title = stringRes("pref_left_double_tap", "Left"),
                    onValueChanged = { act ->
                        appState.settingsStore.update {
                            it.copy(playerExtra = it.playerExtra.copy(playerLeftDoubleTap = act))
                        }
                        true
                    },
                ),
                Preference.PreferenceItem.ListPreference(
                    value = settings.playerCenterDoubleTap,
                    entries = tapEntries,
                    title = stringRes("pref_center_double_tap", "Center"),
                    onValueChanged = { act ->
                        appState.settingsStore.update {
                            it.copy(playerExtra = it.playerExtra.copy(playerCenterDoubleTap = act))
                        }
                        true
                    },
                ),
                Preference.PreferenceItem.ListPreference(
                    value = settings.playerRightDoubleTap,
                    entries = tapEntries,
                    title = stringRes("pref_right_double_tap", "Right"),
                    onValueChanged = { act ->
                        appState.settingsStore.update {
                            it.copy(playerExtra = it.playerExtra.copy(playerRightDoubleTap = act))
                        }
                        true
                    },
                ),
                Preference.PreferenceItem.InfoPreference(
                    stringRes("pref_double_tap_info", "Double-tap actions apply inside the video player viewport."),
                ),
            ),
        ),
        Preference.PreferenceGroup(
            title = stringRes("pref_category_media_controls", "Media controls"),
            preferenceItems = listOf(
                Preference.PreferenceItem.ListPreference(
                    value = settings.playerMediaPrevAction,
                    entries = tapEntries,
                    title = stringRes("pref_media_previous", "Previous"),
                    onValueChanged = { act ->
                        appState.settingsStore.update {
                            it.copy(playerExtra = it.playerExtra.copy(playerMediaPrevAction = act))
                        }
                        true
                    },
                ),
                Preference.PreferenceItem.ListPreference(
                    value = settings.playerMediaPlayPauseAction,
                    entries = tapEntries,
                    title = stringRes("pref_media_playpause", "Play / Pause"),
                    onValueChanged = { act ->
                        appState.settingsStore.update {
                            it.copy(playerExtra = it.playerExtra.copy(playerMediaPlayPauseAction = act))
                        }
                        true
                    },
                ),
                Preference.PreferenceItem.ListPreference(
                    value = settings.playerMediaNextAction,
                    entries = tapEntries,
                    title = stringRes("pref_media_next", "Next"),
                    onValueChanged = { act ->
                        appState.settingsStore.update {
                            it.copy(playerExtra = it.playerExtra.copy(playerMediaNextAction = act))
                        }
                        true
                    },
                ),
                Preference.PreferenceItem.InfoPreference(
                    stringRes("pref_media_info", "Controls hardware media keys while Animetail is active."),
                ),
            ),
        ),
    )
}
