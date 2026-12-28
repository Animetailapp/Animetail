package eu.kanade.tachiyomi.ui.player.controls.components.sheets

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardAlt
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.animetail.desktop.core.DecoderMode
import com.animetail.desktop.data.CustomButtonItem
import com.animetail.desktop.i18n.stringRes
import eu.kanade.presentation.player.components.CustomButtonsFlowRow
import eu.kanade.presentation.player.components.DockedPlayerSheet
import eu.kanade.presentation.player.components.SwitchPreference
import eu.kanade.tachiyomi.ui.player.controls.components.dialogs.IntegerPickerDialog

/**
 * 1:1 desktop port of Android's `MoreSheet`.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MoreSheet(
    selectedDecoder: DecoderMode,
    onSelectDecoder: (DecoderMode) -> Unit,
    statisticsPage: Int,
    onSelectStatisticsPage: (Int) -> Unit,
    audioChannels: String,
    audioChannelOptions: List<Pair<String, String>>,
    onSelectAudioChannels: (String) -> Unit,
    remainingTimeSeconds: Int,
    onStartTimer: (Int) -> Unit,
    onEnterFiltersPanel: () -> Unit,
    customButtons: List<CustomButtonItem>,
    onRunCustomButton: (String) -> Unit,
    onDismissRequest: () -> Unit,
    opacity: Int = 95,
    modifier: Modifier = Modifier,
) {
    var isSleepTimerDialogShown by remember { mutableStateOf(false) }
    var isCustomTimerPickerShown by remember { mutableStateOf(false) }

    DockedPlayerSheet(
        title = stringRes("player_sheets_more_title", "More"),
        opacity = opacity,
        onClose = onDismissRequest,
    ) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = { isSleepTimerDialogShown = true }) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(imageVector = Icons.Outlined.Timer, contentDescription = null)
                        Text(
                            text = if (remainingTimeSeconds <= 0) {
                                stringRes("timer_title", "Sleep timer")
                            } else {
                                stringRes(
                                    "timer_remaining",
                                    "Timer: %s",
                                    formatElapsedTimer(remainingTimeSeconds),
                                )
                            },
                        )
                    }
                }
                TextButton(onClick = { isCustomTimerPickerShown = true }) {
                    Text(text = stringRes("action_edit", "Minutes"))
                }
                TextButton(onClick = onEnterFiltersPanel) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(imageVector = Icons.Default.Tune, contentDescription = null)
                        Text(text = stringRes("player_sheets_filters_title", "Filters"))
                    }
                }
            }

            if (isSleepTimerDialogShown) {
                TimePickerDialog(
                    remainingTime = remainingTimeSeconds,
                    onDismissRequest = { isSleepTimerDialogShown = false },
                    onTimeSelect = onStartTimer,
                )
            }
            if (isCustomTimerPickerShown) {
                IntegerPickerDialog(
                    title = stringRes("timer_title", "Sleep timer"),
                    initialValue = (remainingTimeSeconds / 60).coerceIn(1, 240),
                    min = 1,
                    max = 240,
                    step = 5,
                    suffix = "min",
                    onConfirm = { mins ->
                        isCustomTimerPickerShown = false
                        onStartTimer(mins)
                    },
                    onDismiss = { isCustomTimerPickerShown = false },
                )
            }
            SwitchPreference(
                value = statisticsPage > 0,
                onValueChange = { enabled -> onSelectStatisticsPage(if (enabled) 1 else 0) },
                content = {
                    Text(
                        text = stringRes("player_sheets_stats_page_title", "Statistics"),
                        style = MaterialTheme.typography.titleSmall,
                    )
                },
            )

            Text(
                text = stringRes("player_hwdec_mode", "Hardware decoder"),
                style = MaterialTheme.typography.titleSmall,
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(DecoderMode.entries) { decoder ->
                    FilterChip(
                        selected = decoder == selectedDecoder,
                        onClick = { onSelectDecoder(decoder) },
                        label = { Text(decoder.localizedLabel()) },
                    )
                }
            }

            Text(
                text = stringRes("player_sheets_stats_page_title", "Statistics"),
                style = MaterialTheme.typography.titleSmall,
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(6) { page ->
                    FilterChip(
                        selected = statisticsPage == page,
                        onClick = { onSelectStatisticsPage(page) },
                        label = {
                            Text(
                                if (page == 0) {
                                    stringRes("player_sheets_tracks_off", "Off")
                                } else {
                                    stringRes("player_sheets_stats_page_chip", "Page %d", page)
                                },
                            )
                        },
                    )
                }
            }

            if (customButtons.isNotEmpty()) {
                Text(
                    text = stringRes("player_sheets_custom_buttons_title", "Custom buttons"),
                    style = MaterialTheme.typography.titleSmall,
                )
                CustomButtonsFlowRow(
                    buttons = customButtons,
                    onRunCommands = onRunCustomButton,
                )
            }

            if (audioChannelOptions.isNotEmpty()) {
                Text(
                    text = stringRes("pref_audio_channels", "Audio channels"),
                    style = MaterialTheme.typography.titleSmall,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(audioChannelOptions) { (value, label) ->
                        FilterChip(
                            selected = audioChannels == value,
                            onClick = { onSelectAudioChannels(value) },
                            label = { Text(label) },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimePickerDialog(
    onDismissRequest: () -> Unit,
    onTimeSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    remainingTime: Int = 0,
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surface,
            modifier = modifier.padding(16.dp),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .width(IntrinsicSize.Max)
                    .animateContentSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                var currentLayoutType by rememberSaveable { mutableIntStateOf(0) }
                Text(
                    text = if (currentLayoutType == 1) {
                        stringRes("timer_picker_pick_time", "Pick time")
                    } else {
                        stringRes("timer_picker_enter_timer", "Enter timer")
                    },
                    style = MaterialTheme.typography.titleMedium,
                )

                val state = rememberTimePickerState(
                    initialHour = (remainingTime / 3600).coerceIn(0, 23),
                    initialMinute = ((remainingTime % 3600) / 60).coerceIn(0, 59),
                    is24Hour = true,
                )
                Box(contentAlignment = Alignment.Center) {
                    if (currentLayoutType == 1) {
                        TimePicker(state = state)
                    } else {
                        TimeInput(state = state)
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    IconButton(onClick = { currentLayoutType = if (currentLayoutType == 0) 1 else 0 }) {
                        Icon(
                            imageVector = if (currentLayoutType == 0) {
                                Icons.Outlined.Schedule
                            } else {
                                Icons.Default.KeyboardAlt
                            },
                            contentDescription = null,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (remainingTime > 0) {
                            TextButton(
                                onClick = {
                                    onTimeSelect(0)
                                    onDismissRequest()
                                },
                            ) {
                                Text(stringRes("timer_cancel_timer", "Cancel timer"))
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        TextButton(
                            onClick = {
                                onTimeSelect(state.hour * 3600 + state.minute * 60)
                                onDismissRequest()
                            },
                        ) {
                            Text(stringRes("action_ok", "OK"))
                        }
                    }
                }
            }
        }
    }
}

private fun formatElapsedTimer(totalSeconds: Int): String {
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%02d:%02d".format(minutes, seconds)
    }
}
