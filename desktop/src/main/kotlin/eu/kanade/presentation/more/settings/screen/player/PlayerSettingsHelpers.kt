package eu.kanade.presentation.more.settings.screen.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import com.animetail.desktop.i18n.stringRes
import eu.kanade.presentation.more.settings.Preference
import kotlinx.coroutines.flow.MutableStateFlow
import java.util.Locale
import java.util.MissingResourceException

@Composable
internal fun rememberSwitchPref(
    key: String,
    checked: Boolean,
    title: String,
    subtitle: String? = null,
    enabled: Boolean = true,
    onValueChanged: suspend (Boolean) -> Boolean = { true },
    onSet: (Boolean) -> Unit,
): Preference.PreferenceItem.SwitchPreference {
    val flow = remember(key) { MutableStateFlow(checked) }
    SideEffect {
        if (flow.value != checked) flow.value = checked
    }
    return Preference.PreferenceItem.SwitchPreference(
        value = flow,
        onSet = { newValue ->
            flow.value = newValue
            onSet(newValue)
        },
        title = title,
        subtitle = subtitle,
        enabled = enabled,
        onValueChanged = onValueChanged,
    )
}

internal fun validateLanguageTags(input: String): Boolean {
    val langs = input.split(",").map(String::trim).filter(String::isNotEmpty)
    for (tag in langs) {
        try {
            val locale = Locale.forLanguageTag(tag)
            if (locale.isO3Language == locale.language &&
                locale.language == locale.getDisplayName(Locale.ENGLISH)
            ) {
                return false
            }
        } catch (_: MissingResourceException) {
            return false
        }
    }
    return true
}

@Composable
internal fun languageTagErrorMessage(input: String): String {
    val invalidTag = input.split(",").map(String::trim).filter(String::isNotEmpty).firstOrNull { tag ->
        try {
            val locale = Locale.forLanguageTag(tag)
            locale.isO3Language == locale.language &&
                locale.language == locale.getDisplayName(Locale.ENGLISH)
        } catch (_: MissingResourceException) {
            true
        }
    } ?: return ""
    return stringRes("pref_player_subtitle_invalid_lang", "Invalid language: %s", invalidTag)
}
