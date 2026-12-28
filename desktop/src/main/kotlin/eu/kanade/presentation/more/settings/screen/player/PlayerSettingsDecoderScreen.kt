package eu.kanade.presentation.more.settings.screen.player

import androidx.compose.runtime.Composable
import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.core.DebandMode
import com.animetail.desktop.core.DecoderMode
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.more.settings.Preference
import eu.kanade.presentation.more.settings.PreferenceScaffold

/**
 * 1:1 Android `PlayerSettingsDecoderScreen` (exact 4 items & order).
 */
@Composable
fun PlayerSettingsDecoderScreen(
    appState: DesktopAppState,
    settings: AppSettings,
    onBack: () -> Unit,
) {
    PreferenceScaffold(
        titleKey = "pref_player_decoder",
        defaultTitle = "Decoder",
        onBackPressed = onBack,
        itemsProvider = { playerSettingsDecoderItems(appState, settings) },
    )
}

@Composable
internal fun playerSettingsDecoderItems(
    appState: DesktopAppState,
    settings: AppSettings,
): List<Preference> {
    return listOf(
        rememberSwitchPref(
            key = "pref_try_hw",
            checked = settings.playerTryHw,
            title = stringRes("pref_try_hw", "Try hardware decoding"),
            onSet = { v ->
                appState.settingsStore.update {
                    it.copy(
                        playerExtra = it.playerExtra.copy(
                            playerTryHw = v,
                            playerHwDec = if (v) DecoderMode.AUTO_SAFE else DecoderMode.SW,
                        ),
                    )
                }
            },
        ),
        rememberSwitchPref(
            key = "pref_gpu_next_title",
            checked = settings.playerGpuNext,
            title = stringRes("pref_gpu_next_title", "Enable gpu-next"),
            subtitle = stringRes("pref_gpu_next_subtitle", "A new video rendering backend"),
            onSet = { v ->
                appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerGpuNext = v)) }
            },
        ),
        Preference.PreferenceItem.ListPreference(
            value = settings.playerDeband,
            entries = DebandMode.entries.associateWith { it.name },
            title = stringRes("pref_debanding_title", "Debanding"),
            onValueChanged = { mode ->
                appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerDeband = mode)) }
                true
            },
        ),
        rememberSwitchPref(
            key = "pref_use_yuv420p_title",
            checked = settings.playerUseYuv420p,
            title = stringRes("pref_use_yuv420p_title", "Use YUV420P pixel format"),
            subtitle = stringRes("pref_use_yuv420p_subtitle", "May fix black screens on some video codecs"),
            onSet = { v ->
                appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerUseYuv420p = v)) }
            },
        ),
    )
}
