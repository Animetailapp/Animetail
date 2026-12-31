/*
 * Copyright 2024 Abdallah Mehiz
 * https://github.com/abdallahmehiz/mpvKt
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package eu.kanade.tachiyomi.ui.player.controls

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import dev.vivvvek.seeker.Segment
import eu.kanade.tachiyomi.animesource.model.Hoster
import eu.kanade.tachiyomi.data.subtitle.SubtitleQuery
import eu.kanade.tachiyomi.data.subtitle.SubtitleResult
import eu.kanade.tachiyomi.ui.player.ArtType
import eu.kanade.tachiyomi.ui.player.Decoder
import eu.kanade.tachiyomi.ui.player.Panels
import eu.kanade.tachiyomi.ui.player.PlayerViewModel.VideoTrack
import eu.kanade.tachiyomi.ui.player.Sheets
import eu.kanade.tachiyomi.ui.player.controls.components.sheets.AudioTracksSheet
import eu.kanade.tachiyomi.ui.player.controls.components.sheets.ChaptersSheet
import eu.kanade.tachiyomi.ui.player.controls.components.sheets.HosterPrioritySheet
import eu.kanade.tachiyomi.ui.player.controls.components.sheets.HosterState
import eu.kanade.tachiyomi.ui.player.controls.components.sheets.MoreSheet
import eu.kanade.tachiyomi.ui.player.controls.components.sheets.OnlineSubtitlesSheet
import eu.kanade.tachiyomi.ui.player.controls.components.sheets.OnlineSubtitlesState
import eu.kanade.tachiyomi.ui.player.controls.components.sheets.PlaybackSpeedSheet
import eu.kanade.tachiyomi.ui.player.controls.components.sheets.PriorityChoice
import eu.kanade.tachiyomi.ui.player.controls.components.sheets.QualitySheet
import eu.kanade.tachiyomi.ui.player.controls.components.sheets.ScreenshotSheet
import eu.kanade.tachiyomi.ui.player.controls.components.sheets.SubtitlesSheet
import eu.kanade.tachiyomi.ui.player.controls.components.sheets.VideoDownloadState
import eu.kanade.tachiyomi.ui.player.controls.components.sheets.priorityNames
import eu.kanade.tachiyomi.ui.player.controls.components.sheets.videoOptionNames
import eu.kanade.tachiyomi.ui.player.loader.HosterPriority
import eu.kanade.tachiyomi.ui.watchparty.player.PlayerPartyPanel
import `is`.xyz.mpv.MPV
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import mihon.app.di.appGraph
import tachiyomi.domain.custombuttons.model.CustomButton
import java.io.InputStream

@Composable
fun PlayerSheets(
    mpv: MPV,
    sheetShown: Sheets,

    // subtitles sheet
    subtitles: ImmutableList<VideoTrack>,
    selectedSubtitles: ImmutableList<Int>,
    onAddSubtitle: (Uri) -> Unit,
    onSelectSubtitle: (Int) -> Unit,

    // online subtitles sheet
    onlineSubtitles: OnlineSubtitlesState,
    onOpenOnlineSubtitles: () -> Unit,
    onSearchOnlineSubtitles: (SubtitleQuery) -> Unit,
    onPickOnlineSubtitle: (SubtitleResult) -> Unit,
    onOpenOnlineSubtitleSettings: () -> Unit,

    // audio sheet
    audioTracks: ImmutableList<VideoTrack>,
    selectedAudio: Int,
    onAddAudio: (Uri) -> Unit,
    onSelectAudio: (Int) -> Unit,

    // video sheet
    isLoadingHosters: Boolean,
    hosterState: List<HosterState>,
    expandedState: List<Boolean>,
    selectedVideoIndex: Pair<Int, Int>,
    onClickHoster: (Int) -> Unit,
    onReloadHoster: (Int) -> Unit,
    onClickVideo: (Int, Int) -> Unit,
    onDownloadVideo: (Int, Int) -> Unit,
    onCheckVideo: (Int, Int) -> Unit,
    videoDownload: VideoDownloadState?,
    onCancelDownload: () -> Unit,
    onReloadHosters: () -> Unit,
    onEditHosterPriority: () -> Unit,
    prioritySourceName: String?,
    prioritySourceId: Long?,
    disabledHosters: Set<String>,
    videoOptionOrder: List<String>,
    disabledVideoOptions: Set<String>,
    onSaveHosterPriority: (PriorityChoice) -> Unit,
    onCancelHosterPriority: () -> Unit,
    displayHosters: Pair<Boolean, Boolean>,

    // chapters sheet
    chapter: Segment?,
    chapters: ImmutableList<Segment>,
    onSeekToChapter: (Int) -> Unit,

    // Decoders sheet
    decoder: Decoder,
    onUpdateDecoder: (Decoder) -> Unit,

    // Speed sheet
    speed: Float,
    onSpeedChange: (Float) -> Unit,

    // More sheet
    sleepTimerTimeRemaining: Int,
    onStartSleepTimer: (Int) -> Unit,
    onOpenWatchParty: () -> Unit,
    buttons: ImmutableList<CustomButton>,
    showScreenshotButton: Boolean,
    onOpenScreenshot: () -> Unit,

    // Screenshot sheet
    isLocalSource: Boolean,
    showSubtitles: Boolean,
    onToggleShowSubtitles: (Boolean) -> Unit,
    cachePath: String,
    onSetAsArt: (ArtType, (() -> InputStream)) -> Unit,
    onShare: (() -> InputStream) -> Unit,
    onSave: (() -> InputStream) -> Unit,
    takeScreenshot: (String, Boolean) -> InputStream?,
    onDismissScreenshot: () -> Unit,

    onOpenPanel: (Panels) -> Unit,
    onDismissRequest: () -> Unit,
    dismissSheet: Boolean,
) {
    when (sheetShown) {
        Sheets.None -> {}

        Sheets.SubtitleTracks -> {
            val subtitlesPicker = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocument(),
            ) {
                if (it == null) return@rememberLauncherForActivityResult
                onAddSubtitle(it)
            }
            SubtitlesSheet(
                tracks = subtitles.toImmutableList(),
                selectedTracks = selectedSubtitles,
                onSelect = onSelectSubtitle,
                onAddSubtitle = { subtitlesPicker.launch(arrayOf("*/*")) },
                onSearchOnline = onOpenOnlineSubtitles,
                onOpenSubtitleSettings = { onOpenPanel(Panels.SubtitleSettings) },
                onOpenSubtitleDelay = { onOpenPanel(Panels.SubtitleDelay) },
                onDismissRequest = onDismissRequest,
            )
        }

        Sheets.OnlineSubtitles -> {
            OnlineSubtitlesSheet(
                state = onlineSubtitles,
                onSearch = onSearchOnlineSubtitles,
                onPick = onPickOnlineSubtitle,
                onKeySaved = onOpenOnlineSubtitles,
                onOpenSettings = onOpenOnlineSubtitleSettings,
                onDismissRequest = onDismissRequest,
                dismissSheet = dismissSheet,
            )
        }

        Sheets.AudioTracks -> {
            val audioPicker = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocument(),
            ) {
                if (it == null) return@rememberLauncherForActivityResult
                onAddAudio(it)
            }
            AudioTracksSheet(
                tracks = audioTracks,
                selectedId = selectedAudio,
                onSelect = onSelectAudio,
                onAddAudioTrack = { audioPicker.launch(arrayOf("*/*")) },
                onOpenDelayPanel = { onOpenPanel(Panels.AudioDelay) },
                onDismissRequest = onDismissRequest,
            )
        }

        Sheets.QualityTracks -> {
            QualitySheet(
                isLoadingHosters = isLoadingHosters,
                hosterState = hosterState,
                expandedState = expandedState,
                selectedVideoIndex = selectedVideoIndex,
                onClickHoster = onClickHoster,
                onReloadHoster = onReloadHoster,
                onClickVideo = onClickVideo,
                onDownloadVideo = onDownloadVideo,
                onCheckVideo = onCheckVideo,
                videoDownload = videoDownload,
                onCancelDownload = onCancelDownload,
                onReload = onReloadHosters,
                onEditPriority = onEditHosterPriority,
                displayHosters = displayHosters,
                onDismissRequest = onDismissRequest,
                dismissSheet = dismissSheet,
            )
        }

        Sheets.HosterPriority -> {
            HosterPrioritySheet(
                initial = PriorityChoice(
                    hosters = hosterState.priorityNames(),
                    disabledHosters = disabledHosters,
                    options = hosterState.videoOptionNames(videoOptionOrder),
                    disabledOptions = disabledVideoOptions,
                ),
                sourceName = prioritySourceName,
                sourceId = prioritySourceId,
                variants = hosterState.filterIsInstance<HosterState.Ready>().flatMap { hoster ->
                    hoster.videoList.map { video ->
                        val parent = if (hoster.name == Hoster.NO_HOSTER_LIST) {
                            HosterPriority.serverName(video.videoTitle)
                        } else {
                            hoster.name
                        }
                        parent.lowercase() to video.videoTitle
                    }
                }.groupBy({ it.first }, { it.second }),
                onSave = onSaveHosterPriority,
                onCancel = onCancelHosterPriority,
                onDismissRequest = onDismissRequest,
                dismissSheet = dismissSheet,
            )
        }

        Sheets.Chapters -> {
            if (chapter == null) return
            ChaptersSheet(
                chapters = chapters,
                currentChapter = chapter,
                onClick = { onSeekToChapter(chapters.indexOf(it)) },
                onDismissRequest = onDismissRequest,
                dismissSheet = dismissSheet,
            )
        }

        Sheets.More -> {
            MoreSheet(
                mpv = mpv,
                selectedDecoder = decoder,
                onSelectDecoder = onUpdateDecoder,
                remainingTime = sleepTimerTimeRemaining,
                onStartTimer = onStartSleepTimer,
                onDismissRequest = onDismissRequest,
                onEnterFiltersPanel = { onOpenPanel(Panels.VideoFilters) },
                customButtons = buttons,
                showScreenshotButton = showScreenshotButton,
                onOpenScreenshot = onOpenScreenshot,
                onOpenWatchParty = onOpenWatchParty,
            )
        }

        Sheets.PlaybackSpeed -> {
            PlaybackSpeedSheet(
                mpv = mpv,
                speed = speed,
                onSpeedChange = onSpeedChange,
                onDismissRequest = onDismissRequest,
            )
        }

        Sheets.WatchParty -> {
            PlayerPartyPanel(LocalContext.current.appGraph.watchPartyManager, onDismissRequest)
        }

        Sheets.Screenshot -> {
            ScreenshotSheet(
                isLocalSource = isLocalSource,
                hasSubTracks = subtitles.isNotEmpty(),
                showSubtitles = showSubtitles,
                onToggleShowSubtitles = onToggleShowSubtitles,
                cachePath = cachePath,
                onSetAsArt = onSetAsArt,
                onShare = onShare,
                onSave = onSave,
                takeScreenshot = takeScreenshot,
                onDismissRequest = onDismissScreenshot,
            )
        }
    }
}
