package eu.kanade.tachiyomi.ui.player.controls

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.animetail.desktop.core.DecoderMode
import com.animetail.desktop.data.CustomButtonItem
import eu.kanade.tachiyomi.ui.player.Sheets
import eu.kanade.tachiyomi.ui.player.controls.components.sheets.MoreSheet
import eu.kanade.tachiyomi.ui.player.controls.components.sheets.PlaybackSpeedSheetContent

@Composable
fun PlayerSheets(
    sheetShown: Sheets,
    speed: Double,
    speedOptions: List<Double>,
    onSpeedChange: (Double) -> Unit,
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
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (sheetShown) {
        Sheets.PlaybackSpeed -> PlaybackSpeedSheetContent(
            speed = speed,
            options = speedOptions,
            onSpeedChange = onSpeedChange,
            modifier = modifier,
        )
        Sheets.More -> MoreSheet(
            selectedDecoder = selectedDecoder,
            onSelectDecoder = onSelectDecoder,
            statisticsPage = statisticsPage,
            onSelectStatisticsPage = onSelectStatisticsPage,
            audioChannels = audioChannels,
            audioChannelOptions = audioChannelOptions,
            onSelectAudioChannels = onSelectAudioChannels,
            remainingTimeSeconds = remainingTimeSeconds,
            onStartTimer = onStartTimer,
            onEnterFiltersPanel = onEnterFiltersPanel,
            customButtons = customButtons,
            onRunCustomButton = onRunCustomButton,
            onDismissRequest = onDismiss,
            modifier = modifier,
        )
        else -> Unit
    }
}
