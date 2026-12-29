package eu.kanade.tachiyomi.ui.player.controls

import eu.kanade.tachiyomi.ui.player.controls.components.dialogs.EpisodeListDialog
import eu.kanade.tachiyomi.ui.player.controls.components.dialogs.EpisodeListEntry
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.animetail.desktop.i18n.LocalStrings
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.player.CastPickerAndQueueDialog
import com.animetail.desktop.player.CastQueueItem
import com.animetail.desktop.player.CastSessionManager
import com.animetail.desktop.player.TorrentServerConfig
import com.animetail.desktop.player.TorrentStreamService
import com.animetail.desktop.ui.ActiveVideoPicker
import com.animetail.desktop.ui.DesktopAppState
import com.animetail.desktop.ui.components.DesktopVerticalScrollbar
import com.animetail.desktop.ui.components.LoadingState
import com.animetail.desktop.ui.components.formatDuration
import eu.kanade.tachiyomi.animesource.model.Video
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection

@Composable
fun PlayerDialogs(
    showEpisodeList: Boolean,
    currentEpisodeId: Long,
    episodes: List<EpisodeListEntry>,
    onBookmarkClicked: (Long, Boolean) -> Unit,
    onFillermarkClicked: (Long, Boolean) -> Unit,
    onEpisodeClicked: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    if (showEpisodeList) {
        EpisodeListDialog(
            currentEpisodeId = currentEpisodeId,
            episodes = episodes,
            onBookmarkClicked = onBookmarkClicked,
            onFillermarkClicked = onFillermarkClicked,
            onEpisodeClicked = onEpisodeClicked,
            onDismissRequest = onDismiss,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlayerOverlayDialog(appState: DesktopAppState, picker: ActiveVideoPicker) {
    val strings = LocalStrings.current
    val session by appState.mpvController.session.collectAsState()
    val settings by appState.settingsStore.settings.collectAsState()

    var videos by remember(picker.episode.id) { mutableStateOf<List<Video>>(emptyList()) }
    var loading by remember(picker.episode.id) { mutableStateOf(true) }
    var errorMsg by remember(picker.episode.id) { mutableStateOf<String?>(null) }
    var selectedVideoIdx by remember(picker.episode.id) { mutableIntStateOf(0) }
    var selectedSubIdx by remember(picker.episode.id) { mutableIntStateOf(-1) }
    var selectedAudioIdx by remember(picker.episode.id) { mutableIntStateOf(-1) }
    var showCastDialog by remember { mutableStateOf(false) }
    val torrentService = remember { TorrentStreamService() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(picker.episode.id) {
        loading = true
        errorMsg = null
        runCatching {
            appState.extensionManager.fetchVideos(picker.entry, picker.episode)
        }.onSuccess { list ->
            videos = list
            val preferredIdx = list.indexOfFirst { it.preferred }
            selectedVideoIdx = if (preferredIdx >= 0) preferredIdx else 0
            val active = list.getOrNull(selectedVideoIdx)
            selectedSubIdx = if (active?.subtitleTracks?.isNotEmpty() == true) 0 else -1
            selectedAudioIdx = if (active?.audioTracks?.isNotEmpty() == true) 0 else -1
        }.onFailure { err ->
            errorMsg = err.message ?: strings.getOrDefault("player_hoster_failed", "Failed to load videos")
        }
        loading = false
    }

    val sortedEpisodes = remember(picker.allEpisodes) {
        picker.allEpisodes.sortedBy { it.episodeNumber }
    }
    val currentEpIdx = sortedEpisodes.indexOfFirst { it.id == picker.episode.id }
    val prevEp = if (currentEpIdx > 0) sortedEpisodes[currentEpIdx - 1] else null
    val nextEp = if (currentEpIdx >= 0 && currentEpIdx < sortedEpisodes.lastIndex) {
        sortedEpisodes[currentEpIdx + 1]
    } else {
        null
    }
    val scrollState = rememberScrollState()

    AlertDialog(
        onDismissRequest = { appState.closeVideoPicker() },
        title = {
            Column {
                Text(picker.entry.effectiveTitle, fontWeight = FontWeight.Bold)
                Text(
                    picker.episode.name,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        text = {
            Box(modifier = Modifier.width(520.dp).heightIn(max = 460.dp)) {
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(scrollState).padding(end = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    when {
                        loading -> LoadingState(stringRes("loading", "Loading…"))

                        errorMsg != null -> Text(errorMsg.orEmpty(), color = MaterialTheme.colorScheme.error)

                        videos.isEmpty() -> Text(stringRes("no_available_videos", "No available videos"))

                        else -> {
                            Text(
                                stringRes("player_sheets_qualities_title", "Qualities"),
                                style = MaterialTheme.typography.labelLarge,
                            )
                            videos.forEachIndexed { idx, v ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedVideoIdx = idx
                                            selectedSubIdx = if (v.subtitleTracks.isNotEmpty()) 0 else -1
                                            selectedAudioIdx = if (v.audioTracks.isNotEmpty()) 0 else -1
                                        }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    RadioButton(
                                        selected = idx == selectedVideoIdx,
                                        onClick = {
                                            selectedVideoIdx = idx
                                            selectedSubIdx = if (v.subtitleTracks.isNotEmpty()) 0 else -1
                                            selectedAudioIdx = if (v.audioTracks.isNotEmpty()) 0 else -1
                                        },
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            v.videoTitle.ifBlank { "Stream #${idx + 1}" },
                                            fontWeight = FontWeight.Medium,
                                        )
                                        Text(
                                            v.videoUrl.take(80),
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }

                            val activeVideo = videos.getOrNull(selectedVideoIdx)
                            if (activeVideo != null && activeVideo.audioTracks.isNotEmpty()) {
                                Text(
                                    stringRes("pref_player_audio", "Audio"),
                                    style = MaterialTheme.typography.labelLarge,
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    FilterChip(
                                        selected = selectedAudioIdx == -1,
                                        onClick = { selectedAudioIdx = -1 },
                                        label = { Text(stringRes("label_default", "Default")) },
                                    )
                                    activeVideo.audioTracks.forEachIndexed { aIdx, audio ->
                                        FilterChip(
                                            selected = selectedAudioIdx == aIdx,
                                            onClick = { selectedAudioIdx = aIdx },
                                            label = { Text(audio.lang.ifBlank { "Audio ${aIdx + 1}" }) },
                                        )
                                    }
                                }
                            }

                            if (activeVideo != null && activeVideo.subtitleTracks.isNotEmpty()) {
                                Text(
                                    stringRes("pref_player_subtitle", "Subtitles"),
                                    style = MaterialTheme.typography.labelLarge,
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    FilterChip(
                                        selected = selectedSubIdx == -1,
                                        onClick = { selectedSubIdx = -1 },
                                        label = { Text(stringRes("player_sheets_tracks_off", "Off")) },
                                    )
                                    activeVideo.subtitleTracks.forEachIndexed { sIdx, sub ->
                                        FilterChip(
                                            selected = selectedSubIdx == sIdx,
                                            onClick = { selectedSubIdx = sIdx },
                                            label = { Text(sub.lang.ifBlank { "Sub ${sIdx + 1}" }) },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (session.episodeId == picker.episode.id && session.statusMessage.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                                Text(session.statusMessage, fontWeight = FontWeight.SemiBold)
                                if (session.durationSeconds > 0) {
                                    Text(
                                        "${formatDuration(session.positionSeconds)} / " +
                                            formatDuration(session.durationSeconds),
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                prevEp?.let { appState.openVideoPicker(picker.entry, it, picker.allEpisodes) }
                            },
                            enabled = prevEp != null,
                        ) {
                            Icon(Icons.Default.SkipPrevious, contentDescription = null)
                            Text(stringRes("transition_previous", "Previous").trimEnd(':'))
                        }
                        OutlinedButton(
                            onClick = {
                                nextEp?.let { appState.openVideoPicker(picker.entry, it, picker.allEpisodes) }
                            },
                            enabled = nextEp != null,
                        ) {
                            Text(stringRes("transition_next", "Next").trimEnd(':'))
                            Icon(Icons.Default.SkipNext, contentDescription = null)
                        }
                    }
                }
                DesktopVerticalScrollbar(scrollState)
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val activeVideo = videos.getOrNull(selectedVideoIdx)
                if (activeVideo != null) {
                    OutlinedButton(
                        onClick = {
                            val clip = StringSelection(activeVideo.videoUrl)
                            Toolkit.getDefaultToolkit().systemClipboard.setContents(clip, null)
                            appState.showMessage(strings.getOrDefault("action_copy_link", "Link copied"))
                        },
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text(stringRes("action_copy_link", "Copy link"))
                    }
                    OutlinedButton(
                        onClick = {
                            val item = CastQueueItem(
                                id = "${picker.entry.id}:${picker.episode.id}:${selectedVideoIdx}",
                                title = "${picker.entry.effectiveTitle} - ${picker.episode.name}",
                                subtitle = activeVideo.videoTitle,
                                streamUrl = activeVideo.videoUrl,
                                episodeId = picker.episode.id,
                                entryId = picker.entry.id,
                                coverUrl = picker.entry.customCoverPath ?: picker.entry.thumbnailUrl,
                                video = activeVideo,
                                alternateVideos = videos,
                            )
                            CastSessionManager.applySettings(settings)
                            CastSessionManager.enqueue(listOf(item), replace = true, autoPlay = true)
                            showCastDialog = true
                        },
                    ) {
                        Icon(Icons.Default.Cast, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text(stringRes("desktop_cast_devices", "Cast"))
                    }
                    Button(
                        onClick = {
                            val subUrl = activeVideo.subtitleTracks.getOrNull(selectedSubIdx)?.url
                            val audioUrl = activeVideo.audioTracks.getOrNull(selectedAudioIdx)?.url
                            scope.launch {
                                val playable = if (TorrentStreamService.isTorrentUrl(activeVideo.videoUrl)) {
                                    val cfg = TorrentServerConfig.fromSettings(settings)
                                    val res = withContext(Dispatchers.IO) {
                                        torrentService.resolveVideo(cfg, activeVideo)
                                    }
                                    res.getOrElse { err ->
                                        appState.showMessage(
                                            err.message ?: strings.getOrDefault(
                                                "desktop_torrent_resolve_fail",
                                                "Failed to resolve torrent stream",
                                            ),
                                        )
                                        return@launch
                                    }
                                } else {
                                    activeVideo
                                }
                                val status = appState.mpvController.launchPlayback(
                                    configuredPath = settings.mpvPath,
                                    extraArgs = settings.mpvExtraArgs,
                                    video = playable,
                                    mediaTitle = "${picker.entry.effectiveTitle} - ${picker.episode.name}",
                                    episodeId = picker.episode.id,
                                    startSeconds = if (picker.episode.seen) 0 else picker.episode.lastSecondSeen,
                                    subtitleUrl = subUrl,
                                    audioUrl = audioUrl,
                                    markSeenPercent = settings.playerMarkSeenPercent,
                                    mpvConfEnabled = settings.mpvConfEnabled,
                                    mpvConfContent = settings.mpvConfContent,
                                    bufferMb = settings.playerBufferMb,
                                    tryHw = settings.playerTryHw,
                                    useYuv420p = settings.playerUseYuv420p,
                                    smoothSeek = settings.playerSmoothSeek,
                                    subBlackBars = settings.playerSubBlackBars,
                                    userFilesDir = settings.playerMpvUserFilesDir,
                                    onProgress = { pos, dur, finished ->
                                        appState.sqlDelight.updateEpisodeProgressById(
                                            episodeId = picker.episode.id,
                                            lastSecondSeen = pos,
                                            totalSeconds = dur,
                                            seen = finished || picker.episode.seen,
                                        )
                                        if (finished) {
                                            val num = picker.episode.episodeNumber.toInt()
                                            appState.syncTrackersAfterComplete(picker.entry, num)
                                        }
                                    },
                                )
                                appState.showMessage(status)
                            }
                        },
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("mpv")
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = { appState.closeVideoPicker() }) {
                Text(stringRes("action_close", "Close"))
            }
        },
    )

    if (showCastDialog) {
        val activeVideo = videos.getOrNull(selectedVideoIdx)
        CastPickerAndQueueDialog(
            onDismiss = { showCastDialog = false },
            onStartRelayForCurrent = if (activeVideo != null) {
                { withContext(Dispatchers.IO) { CastSessionManager.startRelayOnly(activeVideo) } }
            } else {
                null
            },
            onCopyText = { text ->
                runCatching {
                    Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(text), null)
                }
                appState.showMessage(strings.getOrDefault("action_copy_link", "Link copied"))
            },
        )
    }
}
