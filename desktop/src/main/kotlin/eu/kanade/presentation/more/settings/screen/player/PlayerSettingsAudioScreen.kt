package eu.kanade.presentation.more.settings.screen.player

import androidx.compose.runtime.Composable
import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.more.settings.Preference
import eu.kanade.presentation.more.settings.PreferenceScaffold

/**
 * 1:1 Android `PlayerSettingsAudioScreen` (exact 5 items & order).
 */
@Composable
fun PlayerSettingsAudioScreen(
    appState: DesktopAppState,
    settings: AppSettings,
    onBack: () -> Unit,
) {
    PreferenceScaffold(
        titleKey = "pref_player_audio",
        defaultTitle = "Audio",
        onBackPressed = onBack,
        itemsProvider = { playerSettingsAudioItems(appState, settings) },
    )
}

@Composable
internal fun playerSettingsAudioItems(
    appState: DesktopAppState,
    settings: AppSettings,
): List<Preference> {
    val defaultLangEntries = mapOf(
        "" to stringRes("label_default", "Default"),
        "jpn" to "Japanese",
        "spa" to "Spanish",
        "eng" to "English",
        "fra" to "French",
        "deu" to "German",
        "ita" to "Italian",
        "por" to "Portuguese",
    )
    val channelEntries = mapOf(
        "auto-safe" to "Auto-safe",
        "auto" to "Auto",
        "mono" to "Mono",
        "stereo" to "Stereo",
        "5.1" to "5.1 Surround",
        "7.1" to "7.1 Surround",
    )
    return listOf(
        Preference.PreferenceItem.ListPreference(
            value = settings.playerAudioDefaultLanguage,
            entries = defaultLangEntries,
            title = stringRes("pref_player_audio_default_language", "Default audio language"),
            subtitleProvider = { value, entries ->
                val lbl = entries[value] ?: value.ifBlank { stringRes("label_default", "Default") }
                "$lbl\n${stringRes(
                    "pref_player_audio_default_language_summary",
                    "Preferred default track when available",
                )}"
            },
            onValueChanged = { v ->
                appState.settingsStore.update {
                    it.copy(playerExtra = it.playerExtra.copy(playerAudioDefaultLanguage = v))
                }
                true
            },
        ),
        Preference.PreferenceItem.EditTextInfoPreference(
            value = settings.playerPreferredAudioLang,
            dialogSubtitle = stringRes(
                "pref_player_audio_lang_info",
                "Comma-separated ISO 639-1/639-2 language codes (e.g. jpn, es, en)",
            ),
            title = stringRes("pref_player_audio_lang", "Preferred languages"),
            validate = ::validateLanguageTags,
            errorMessage = { input -> languageTagErrorMessage(input) },
            onValueChanged = { v ->
                appState.settingsStore.update {
                    it.copy(playerExtra = it.playerExtra.copy(playerPreferredAudioLang = v.trim()))
                }
                true
            },
        ),
        rememberSwitchPref(
            key = "pref_player_audio_pitch_correction",
            checked = settings.playerAudioPitchCorrection,
            title = stringRes("pref_player_audio_pitch_correction", "Enable pitch correction"),
            subtitle = stringRes(
                "pref_player_audio_pitch_correction_summary",
                "Prevent high-pitched audio when playing at faster speeds",
            ),
            onSet = { v ->
                appState.settingsStore.update {
                    it.copy(playerExtra = it.playerExtra.copy(playerAudioPitchCorrection = v))
                }
            },
        ),
        Preference.PreferenceItem.ListPreference(
            value = settings.playerAudioChannels,
            entries = channelEntries,
            title = stringRes("pref_player_audio_channels", "Audio channels"),
            onValueChanged = { v ->
                appState.settingsStore.update {
                    it.copy(playerExtra = it.playerExtra.copy(playerAudioChannels = v))
                }
                true
            },
        ),
        Preference.PreferenceItem.SliderPreference(
            value = settings.playerVolumeMax.coerceIn(0, 200),
            valueRange = 0..200,
            title = stringRes("pref_player_audio_boost_cap", "Volume boost cap"),
            subtitle = "${settings.playerVolumeMax}%",
            onValueChanged = { v ->
                appState.settingsStore.update {
                    it.copy(playerExtra = it.playerExtra.copy(playerVolumeMax = v))
                }
                true
            },
        ),
    )
}
