package eu.kanade.tachiyomi.ui.player.controls

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.animetail.desktop.core.DecoderMode
import com.animetail.desktop.data.CustomButtonItem
import com.animetail.desktop.player.MpvTrack
import eu.kanade.tachiyomi.animesource.model.Video
import eu.kanade.tachiyomi.ui.player.Sheets
import eu.kanade.tachiyomi.ui.player.controls.components.sheets.AudioTracksSheetList
import eu.kanade.tachiyomi.ui.player.controls.components.sheets.HosterPrioritySheetDialog
import eu.kanade.tachiyomi.ui.player.controls.components.sheets.MoreSheet
import eu.kanade.tachiyomi.ui.player.controls.components.sheets.PlaybackSpeedSheetContent
import eu.kanade.tachiyomi.ui.player.controls.components.sheets.QualitySheetRow
import eu.kanade.tachiyomi.ui.player.controls.components.sheets.ScreenshotSheetActions
import eu.kanade.tachiyomi.ui.player.controls.components.sheets.SubtitleTrackDualRow

/**
 * 1:1 desktop port of Android's `PlayerSheets` dispatcher covering every [Sheets] mode.
 */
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
    videos: List<Video> = emptyList(),
    selectedVideoIndex: Int = 0,
    failedVideoIndices: Map<Int, Boolean> = emptyMap(),
    onSelectVideoIndex: (Int) -> Unit = {},
    audioTracks: List<MpvTrack> = emptyList(),
    onSelectAudioTrack: (MpvTrack) -> Unit = {},
    subtitleTracks: List<MpvTrack> = emptyList(),
    secondarySubtitleId: Int = 0,
    onTogglePrimarySubtitle: (MpvTrack) -> Unit = {},
    onToggleSecondarySubtitle: (MpvTrack) -> Unit = {},
    screenshotIncludeSubtitles: Boolean = true,
    screenshotEnabled: Boolean = false,
    onToggleScreenshotSubtitles: (Boolean) -> Unit = {},
    onSaveScreenshot: () -> Unit = {},
    onSaveScreenshotAs: () -> Unit = {},
    onCopyScreenshot: () -> Unit = {},
    hosterOrder: List<String> = emptyList(),
    hosterDisabled: Set<String> = emptySet(),
    onSaveHosterPriority: (order: List<String>, disabled: Set<String>) -> Unit = { _, _ -> },
    extraContent: @Composable () -> Unit = {},
) {
    when (sheetShown) {
        Sheets.QualityTracks -> {
            Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                videos.forEachIndexed { idx, video ->
                    QualitySheetRow(
                        video = video,
                        index = idx,
                        selected = idx == selectedVideoIndex,
                        failed = failedVideoIndices[idx] == true,
                        onClick = { onSelectVideoIndex(idx) },
                    )
                }
                extraContent()
            }
        }

        Sheets.AudioTracks -> {
            Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AudioTracksSheetList(
                    tracks = audioTracks,
                    onSelectTrack = onSelectAudioTrack,
                )
                extraContent()
            }
        }

        Sheets.SubtitleTracks -> {
            Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                subtitleTracks.forEach { track ->
                    SubtitleTrackDualRow(
                        track = track,
                        isSecondary = secondarySubtitleId == track.id,
                        onTogglePrimary = { onTogglePrimarySubtitle(track) },
                        onToggleSecondary = { onToggleSecondarySubtitle(track) },
                    )
                }
                extraContent()
            }
        }

        Sheets.PlaybackSpeed -> PlaybackSpeedSheetContent(
            speed = speed,
            options = speedOptions,
            onSpeedChange = onSpeedChange,
            modifier = modifier,
        )

        Sheets.Screenshot -> {
            Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ScreenshotSheetActions(
                    includeSubtitles = screenshotIncludeSubtitles,
                    enabled = screenshotEnabled,
                    onToggleSubtitles = onToggleScreenshotSubtitles,
                    onSave = onSaveScreenshot,
                    onSaveAs = onSaveScreenshotAs,
                    onCopy = onCopyScreenshot,
                )
                extraContent()
            }
        }

        Sheets.HosterPriority -> HosterPrioritySheetDialog(
            initialOrder = hosterOrder,
            initialDisabled = hosterDisabled,
            onSave = onSaveHosterPriority,
            onDismiss = onDismiss,
        )

        Sheets.Chapters -> {
            Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                extraContent()
            }
        }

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

        Sheets.None -> Unit
    }
}
