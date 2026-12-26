package eu.kanade.presentation.more.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.structuralEqualityPolicy
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.more.settings.widget.EditTextPreferenceWidget
import eu.kanade.presentation.more.settings.widget.InfoWidget
import eu.kanade.presentation.more.settings.widget.ListPreferenceWidget
import eu.kanade.presentation.more.settings.widget.MultiSelectListPreferenceWidget
import eu.kanade.presentation.more.settings.widget.PrefsHorizontalPadding
import eu.kanade.presentation.more.settings.widget.PrefsVerticalPadding
import eu.kanade.presentation.more.settings.widget.SwitchPreferenceWidget
import eu.kanade.presentation.more.settings.widget.TextPreferenceWidget
import eu.kanade.presentation.more.settings.widget.TitleFontSize
import kotlinx.coroutines.launch
import tachiyomi.presentation.core.components.BaseSliderItem

val LocalPreferenceHighlighted = compositionLocalOf(structuralEqualityPolicy()) { false }
val LocalPreferenceMinHeight = compositionLocalOf(structuralEqualityPolicy()) { 56.dp }

@Composable
fun StatusWrapper(
    item: Preference.PreferenceItem<*>,
    highlightKey: String?,
    content: @Composable () -> Unit,
) {
    AnimatedVisibility(
        visible = item.enabled,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
    ) {
        CompositionLocalProvider(
            LocalPreferenceHighlighted provides (item.title == highlightKey),
            content = content,
        )
    }
}

@Composable
internal fun PreferenceItem(
    item: Preference.PreferenceItem<*>,
    highlightKey: String?,
) {
    val scope = rememberCoroutineScope()
    StatusWrapper(item = item, highlightKey = highlightKey) {
        when (item) {
            is Preference.PreferenceItem.TextPreference -> {
                TextPreferenceWidget(
                    title = item.title,
                    subtitle = item.subtitle,
                    icon = item.icon,
                    widget = item.widget,
                    enabled = item.enabled,
                    onPreferenceClick = item.onClick,
                )
            }
            is Preference.PreferenceItem.SwitchPreference -> {
                val checked by item.value.collectAsState()
                SwitchPreferenceWidget(
                    title = item.title,
                    subtitle = item.subtitle,
                    icon = item.icon,
                    checked = checked,
                    enabled = item.enabled,
                    onCheckedChanged = { newValue ->
                        scope.launch {
                            if (item.onValueChanged(newValue)) {
                                item.onSet(newValue)
                            }
                        }
                    },
                )
            }
            is Preference.PreferenceItem.SliderPreference -> {
                BaseSliderItem(
                    label = item.title,
                    value = item.value,
                    valueRange = item.valueRange,
                    valueText = item.subtitle?.takeIf { it.isNotBlank() } ?: item.value.toString(),
                    steps = item.steps,
                    labelStyle = MaterialTheme.typography.titleLarge.copy(fontSize = TitleFontSize),
                    onChange = { newValue ->
                        scope.launch { item.onValueChanged(newValue) }
                    },
                    modifier = Modifier.padding(
                        horizontal = PrefsHorizontalPadding,
                        vertical = PrefsVerticalPadding,
                    ),
                )
            }
            is Preference.PreferenceItem.ListPreference<*> -> {
                renderListPreference(item) { block -> scope.launch { block() } }
            }
            is Preference.PreferenceItem.MultiSelectListPreference<*> -> {
                renderMultiSelectPreference(item) { block -> scope.launch { block() } }
            }
            is Preference.PreferenceItem.EditTextPreference -> {
                EditTextPreferenceWidget(
                    title = item.title,
                    subtitle = item.subtitle,
                    icon = item.icon,
                    value = item.value,
                    singleLine = item.singleLine,
                    canBeBlank = item.canBeBlank,
                    validate = item.validate,
                    keyboardOptions = item.keyboardOptions,
                    onConfirm = { newValue -> item.onValueChanged(newValue) },
                )
            }
            is Preference.PreferenceItem.InfoPreference -> {
                InfoWidget(text = item.title)
            }
            is Preference.PreferenceItem.CustomPreference -> {
                item.content()
            }
        }
    }
}

@Composable
private fun <T> renderListPreference(
    item: Preference.PreferenceItem.ListPreference<T>,
    launch: (suspend () -> Unit) -> Unit,
) {
    val label = item.entries[item.value]
    ListPreferenceWidget(
        value = item.value,
        title = item.title,
        subtitle = item.subtitle?.let { fmt -> if (label != null) fmt.format(label) else null },
        icon = item.icon,
        entries = item.entries,
        onValueChange = { newValue ->
            launch { item.onValueChanged(newValue) }
        },
    )
}

@Composable
private fun <T> renderMultiSelectPreference(
    item: Preference.PreferenceItem.MultiSelectListPreference<T>,
    launch: (suspend () -> Unit) -> Unit,
) {
    val summary = item.subtitle ?: item.values.mapNotNull { item.entries[it] }.joinToString(", ").takeIf { it.isNotBlank() }
    MultiSelectListPreferenceWidget(
        values = item.values,
        title = item.title,
        subtitle = summary,
        icon = item.icon,
        entries = item.entries,
        onValuesChange = { newValues ->
            launch { item.onValueChanged(newValues) }
        },
    )
}
