package eu.kanade.presentation.more.settings

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import eu.kanade.tachiyomi.data.track.Tracker
import kotlinx.coroutines.flow.StateFlow

sealed class Preference {
    abstract val title: String
    abstract val enabled: Boolean

    sealed class PreferenceItem<T> : Preference() {
        abstract val subtitle: String?
        abstract val icon: ImageVector?
        abstract val onValueChanged: suspend (value: T) -> Boolean

        data class TextPreference(
            override val title: String,
            override val subtitle: String? = null,
            override val icon: ImageVector? = null,
            override val enabled: Boolean = true,
            val widget: @Composable (() -> Unit)? = null,
            val onClick: (() -> Unit)? = null,
        ) : PreferenceItem<String>() {
            override val onValueChanged: suspend (value: String) -> Boolean = { true }
        }

        data class SwitchPreference(
            val value: StateFlow<Boolean>,
            val onSet: (Boolean) -> Unit,
            override val title: String,
            override val subtitle: String? = null,
            override val icon: ImageVector? = null,
            override val enabled: Boolean = true,
            override val onValueChanged: suspend (value: Boolean) -> Boolean = { true },
        ) : PreferenceItem<Boolean>()

        data class SliderPreference(
            val value: Int,
            override val title: String,
            val valueRange: IntProgression = 0..1,
            val steps: Int = (valueRange.last - valueRange.first - 1).coerceAtLeast(0),
            override val subtitle: String? = null,
            override val icon: ImageVector? = null,
            override val enabled: Boolean = true,
            override val onValueChanged: suspend (value: Int) -> Boolean = { true },
        ) : PreferenceItem<Int>()

        data class ListPreference<T>(
            val value: T,
            val entries: Map<T, String>,
            override val title: String,
            override val subtitle: String? = "%s",
            override val icon: ImageVector? = null,
            override val enabled: Boolean = true,
            val subtitleProvider: @Composable (value: T, entries: Map<T, String>) -> String? =
                { v, e -> subtitle?.let { fmt -> e[v]?.let { lbl -> fmt.format(lbl) } } },
            override val onValueChanged: suspend (value: T) -> Boolean = { true },
        ) : PreferenceItem<T>()

        data class MultiSelectListPreference<T>(
            val values: Set<T>,
            val entries: Map<T, String>,
            override val title: String,
            override val subtitle: String? = null,
            override val icon: ImageVector? = null,
            override val enabled: Boolean = true,
            override val onValueChanged: suspend (value: Set<T>) -> Boolean = { true },
        ) : PreferenceItem<Set<T>>()

        data class EditTextPreference(
            val value: String,
            override val title: String,
            override val subtitle: String? = "%s",
            override val icon: ImageVector? = null,
            override val enabled: Boolean = true,
            val singleLine: Boolean = true,
            val canBeBlank: Boolean = false,
            val validate: (String) -> Boolean = { true },
            val keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
            override val onValueChanged: suspend (value: String) -> Boolean = { true },
        ) : PreferenceItem<String>()

        data class EditTextInfoPreference(
            val value: String,
            val dialogSubtitle: String?,
            val validate: (String) -> Boolean = { true },
            val errorMessage: @Composable ((String) -> String)? = null,
            val keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
            override val title: String,
            override val subtitle: String? = "%s",
            override val icon: ImageVector? = null,
            override val enabled: Boolean = true,
            override val onValueChanged: suspend (value: String) -> Boolean = { true },
        ) : PreferenceItem<String>()

        data class MultiLineEditTextPreference(
            val value: String,
            val canBeBlank: Boolean = false,
            override val title: String,
            override val subtitle: String? = "%s",
            override val icon: ImageVector? = null,
            override val enabled: Boolean = true,
            override val onValueChanged: suspend (value: String) -> Boolean = { true },
        ) : PreferenceItem<String>()

        data class TrackerPreference(
            val tracker: Tracker,
            val isLoggedIn: Boolean = tracker.isLoggedIn,
            val displayUsername: String = tracker.getDisplayUsername(),
            val isRefreshing: Boolean = false,
            val isEnhanced: Boolean = false,
            val login: () -> Unit,
            val logout: () -> Unit,
            val onRefresh: (() -> Unit)? = null,
        ) : PreferenceItem<String>() {
            override val title: String = tracker.name
            override val enabled: Boolean = true
            override val subtitle: String? = null
            override val icon: ImageVector? = null
            override val onValueChanged: suspend (value: String) -> Boolean = { true }
        }

        data class ConnectionsPreference(
            override val title: String,
            override val subtitle: String? = null,
            val isLoggedIn: Boolean = false,
            val logo: @Composable () -> Unit,
            val onClick: () -> Unit,
        ) : PreferenceItem<String>() {
            override val enabled: Boolean = true
            override val icon: ImageVector? = null
            override val onValueChanged: suspend (value: String) -> Boolean = { true }
        }

        data class InfoPreference(
            override val title: String,
            override val enabled: Boolean = true,
        ) : PreferenceItem<String>() {
            override val subtitle: String? = null
            override val icon: ImageVector? = null
            override val onValueChanged: suspend (value: String) -> Boolean = { true }
        }

        data class CustomPreference(
            override val title: String,
            override val enabled: Boolean = true,
            val content: @Composable () -> Unit,
        ) : PreferenceItem<Unit>() {
            override val subtitle: String? = null
            override val icon: ImageVector? = null
            override val onValueChanged: suspend (value: Unit) -> Boolean = { true }
        }
    }

    data class PreferenceGroup(
        override val title: String,
        override val enabled: Boolean = true,
        val preferenceItems: List<PreferenceItem<*>>,
    ) : Preference()
}
