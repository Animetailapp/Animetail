package eu.kanade.presentation.more.settings.screen.player

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.more.settings.Preference
import eu.kanade.presentation.more.settings.screen.SearchableSettings
import eu.kanade.presentation.player.components.WyzieKeySetup
import eu.kanade.tachiyomi.ui.player.settings.SubtitlePreferences
import kotlinx.serialization.Serializable
import mihon.app.di.appGraph
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState
import java.util.Locale
import java.util.MissingResourceException
import tachiyomi.core.common.preference.Preference as PreferenceData

@Serializable
data object PlayerSettingsSubtitleScreen : SearchableSettings {

    @ReadOnlyComposable
    @Composable
    override fun getTitleRes() = AYMR.strings.pref_player_subtitle

    @Composable
    override fun getPreferences(): List<Preference> {
        val context = LocalContext.current
        val subtitlePreferences = remember { context.appGraph.subtitlePreferences }

        val langPref = subtitlePreferences.preferredSubLanguages()
        val whitelist = subtitlePreferences.subtitleWhitelist()
        val blacklist = subtitlePreferences.subtitleBlacklist()
        val blackBars = subtitlePreferences.subtitleBlackBars()

        return listOf(
            Preference.PreferenceItem.EditTextInfoPreference(
                preference = langPref,
                dialogSubtitle = stringResource(AYMR.strings.pref_player_subtitle_lang_info),
                title = stringResource(AYMR.strings.pref_player_subtitle_lang),
                validate = { pref ->
                    val langs = pref.split(",").filter(String::isNotEmpty).map(String::trim)
                    langs.forEach {
                        try {
                            val locale = Locale.forLanguageTag(it)
                            if (locale.isO3Language == locale.language &&
                                locale.language == locale.getDisplayName(Locale.ENGLISH)
                            ) {
                                throw MissingResourceException("", "", "")
                            }
                        } catch (_: MissingResourceException) {
                            return@EditTextInfoPreference false
                        }
                    }

                    true
                },
                errorMessage = { pref ->
                    val langs = pref.split(",").filter(String::isNotEmpty).map(String::trim)
                    langs.forEach {
                        try {
                            val locale = Locale.forLanguageTag(it)
                            if (locale.isO3Language == locale.language &&
                                locale.language == locale.getDisplayName(Locale.ENGLISH)
                            ) {
                                throw MissingResourceException("", "", "")
                            }
                        } catch (_: MissingResourceException) {
                            return@EditTextInfoPreference stringResource(
                                AYMR.strings.pref_player_subtitle_invalid_lang,
                                it,
                            )
                        }
                    }
                    ""
                },
            ),
            Preference.PreferenceItem.EditTextInfoPreference(
                preference = whitelist,
                dialogSubtitle = stringResource(AYMR.strings.pref_player_subtitle_whitelist_info),
                title = stringResource(AYMR.strings.pref_player_subtitle_whitelist),
            ),
            Preference.PreferenceItem.EditTextInfoPreference(
                preference = blacklist,
                dialogSubtitle = stringResource(AYMR.strings.pref_player_subtitle_blacklist_info),
                title = stringResource(AYMR.strings.pref_player_subtitle_blacklist),
            ),
            Preference.PreferenceItem.SwitchPreference(
                preference = blackBars,
                title = stringResource(AYMR.strings.pref_player_subtitle_black_bars),
                subtitle = stringResource(AYMR.strings.pref_player_subtitle_black_bars_summary),
            ),
            getOnlineSubtitlesGroup(subtitlePreferences),
        )
    }

    @Composable
    private fun getOnlineSubtitlesGroup(preferences: SubtitlePreferences): Preference.PreferenceGroup {
        return Preference.PreferenceGroup(
            title = stringResource(TLMR.strings.online_subtitles),
            preferenceItems = listOf(
                Preference.PreferenceItem.CustomPreference(title = stringResource(TLMR.strings.pref_wyzie_key)) {
                    WyzieKeySetup(Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                },
                secretPreference(
                    preference = preferences.wyzieApiKey(),
                    title = stringResource(TLMR.strings.pref_wyzie_key),
                    info = stringResource(TLMR.strings.pref_wyzie_key_info),
                ),
                secretPreference(
                    preference = preferences.openSubtitlesApiKey(),
                    title = stringResource(TLMR.strings.pref_opensubtitles_key),
                    info = stringResource(TLMR.strings.pref_opensubtitles_key_info),
                ),
                Preference.PreferenceItem.EditTextInfoPreference(
                    preference = preferences.openSubtitlesUsername(),
                    dialogSubtitle = stringResource(TLMR.strings.pref_opensubtitles_account_info),
                    title = stringResource(TLMR.strings.pref_opensubtitles_username),
                ),
                secretPreference(
                    preference = preferences.openSubtitlesPassword(),
                    title = stringResource(TLMR.strings.pref_opensubtitles_password),
                    info = stringResource(TLMR.strings.pref_opensubtitles_account_info),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = preferences.downloadOnlineSubtitles(),
                    title = stringResource(TLMR.strings.pref_download_online_subtitles),
                    subtitle = stringResource(TLMR.strings.pref_download_online_subtitles_summary),
                ),
            ),
        )
    }

    /** Shows whether [preference] is set, but not its value. */
    @Composable
    private fun secretPreference(
        preference: PreferenceData<String>,
        title: String,
        info: String,
    ): Preference.PreferenceItem.EditTextInfoPreference {
        val value by preference.collectAsState()
        return Preference.PreferenceItem.EditTextInfoPreference(
            preference = preference,
            dialogSubtitle = info,
            title = title,
            subtitle = stringResource(
                if (value.isBlank()) {
                    TLMR.strings.online_subtitles_key_not_set
                } else {
                    TLMR.strings.online_subtitles_key_set
                },
            ),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        )
    }
}
