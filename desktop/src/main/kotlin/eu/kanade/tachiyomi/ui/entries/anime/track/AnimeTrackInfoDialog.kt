package eu.kanade.tachiyomi.ui.entries.anime.track

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.Note
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RemoveDone
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Slider
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.core.SwipeAction
import com.animetail.desktop.data.ChapterItem
import com.animetail.desktop.data.EpisodeItem
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.data.MediaStatus
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.data.TrackItem
import com.animetail.desktop.data.TrackerIds
import com.animetail.desktop.data.upsertTrackForEntry
import com.animetail.desktop.download.DownloadStatus
import com.animetail.desktop.download.DownloadTask
import com.animetail.desktop.i18n.DesktopStrings
import com.animetail.desktop.i18n.LocalStrings
import com.animetail.desktop.i18n.pluralRes
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.i18n.tr
import com.animetail.desktop.player.CastPickerAndQueueDialog
import com.animetail.desktop.player.CastQueueItem
import com.animetail.desktop.player.CastSessionManager
import com.animetail.desktop.player.ClipboardImageHelper
import com.animetail.desktop.track.CastMember
import com.animetail.desktop.track.DesktopTracker
import com.animetail.desktop.track.RelatedMediaItem
import com.animetail.desktop.track.TrackerSearchResult
import com.animetail.desktop.ui.DesktopAppState
import com.animetail.desktop.ui.DesktopRoute
import com.animetail.desktop.ui.components.DesktopVerticalScrollbar
import com.animetail.desktop.ui.components.DotSeparatorText
import com.animetail.desktop.ui.components.ItemCoverBook
import com.animetail.desktop.ui.components.LoadingState
import com.animetail.desktop.ui.components.MediaPosterCard
import com.animetail.desktop.ui.components.formatDuration
import com.animetail.desktop.ui.components.formatRelativeDate
import com.animetail.desktop.ui.components.openUrlInBrowser
import com.animetail.desktop.ui.components.pickFileAsync
import com.animetail.desktop.ui.theme.CoverBasedTheme
import com.animetail.desktop.ui.theme.DISABLED_ALPHA
import com.animetail.desktop.ui.theme.SECONDARY_ALPHA
import eu.kanade.presentation.entries.anime.copyToClipboard
import eu.kanade.presentation.track.TrackDateSelector
import eu.kanade.presentation.track.TrackItemSelector
import eu.kanade.presentation.track.TrackScoreSelector
import eu.kanade.presentation.track.TrackStatusSelector
import eu.kanade.presentation.track.anime.AnimeTrackInfoDialogHome
import eu.kanade.presentation.track.anime.AnimeTrackSearchItem
import eu.kanade.presentation.track.anime.AnimeTrackUiEntry
import eu.kanade.presentation.track.anime.AnimeTrackerSearch
import eu.kanade.presentation.track.components.TrackLogoIcon
import eu.kanade.presentation.track.manga.MangaTrackInfoDialogHome
import eu.kanade.presentation.track.manga.MangaTrackSearchItem
import eu.kanade.presentation.track.manga.MangaTrackUiEntry
import eu.kanade.presentation.track.manga.MangaTrackerSearch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.io.File
import java.net.URI
import java.text.SimpleDateFormat
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale
import kotlin.math.floor

@Composable
fun MultiTrackerDialog(
    appState: DesktopAppState,
    entry: MediaEntry,
    existingTracks: List<TrackItem>,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val strings = LocalStrings.current
    val supportedTrackers = remember(entry.mediaType) {
        appState.trackerManager.trackers.filter {
            if (entry.mediaType == MediaType.ANIME) it.supportsAnime else it.supportsManga
        }
    }
    val loggedInTrackers = remember(supportedTrackers, existingTracks) {
        supportedTrackers.filter { it.isLoggedIn || existingTracks.any { t -> t.trackerId == it.id } }
    }

    var searchTracker by remember { mutableStateOf<DesktopTracker?>(null) }
    var statusDialogTarget by remember { mutableStateOf<Pair<DesktopTracker, TrackItem>?>(null) }
    var progressDialogTarget by remember { mutableStateOf<Pair<DesktopTracker, TrackItem>?>(null) }
    var scoreDialogTarget by remember { mutableStateOf<Pair<DesktopTracker, TrackItem>?>(null) }
    var dateDialogTarget by remember { mutableStateOf<Triple<DesktopTracker, TrackItem, Boolean>?>(null) }

    fun saveAndSync(tracker: DesktopTracker, updated: TrackItem) {
        appState.sqlDelight.upsertTrackForEntry(entry, updated)
        if (tracker.isLoggedIn) {
            scope.launch {
                val ok = tracker.syncProgress(
                    mediaType = entry.mediaType,
                    remoteId = updated.remoteId,
                    progress = updated.progress.toInt(),
                    status = updated.status,
                    score = updated.score,
                )
                appState.showMessage(
                    if (ok) {
                        strings.getOrDefault("desktop_tracker_synced", "%s synced", tracker.name)
                    } else {
                        strings.getOrDefault(
                            "desktop_tracker_saved_local",
                            "Saved locally (%s did not respond)",
                            tracker.name,
                        )
                    },
                )
            }
        }
    }

    fun removeTrack(tracker: DesktopTracker, track: TrackItem) {
        appState.sqlDelight.deleteTrackByEntryId(entry.mediaType, entry.id, tracker.id)
        if (tracker.isLoggedIn) {
            scope.launch {
                tracker.removeRemote(entry.mediaType, track.remoteId)
            }
        }
        appState.showMessage(
            strings.getOrDefault("desktop_tracker_removed", "Tracking removed from %s", tracker.name),
        )
    }

    val activeSearchTracker = searchTracker
    if (activeSearchTracker != null) {
        TrackerSearchDialog(
            tracker = activeSearchTracker,
            entry = entry,
            onBack = { searchTracker = null },
            onDismiss = onDismiss,
            onSelect = { item ->
                appState.sqlDelight.upsertTrackForEntry(
                    entry,
                    TrackItem(
                        mediaType = entry.mediaType,
                        entryId = entry.id,
                        trackerId = activeSearchTracker.id,
                        remoteId = item.remoteId,
                        title = item.title,
                        totalCount = item.totalCount,
                        status = 1L,
                        remoteUrl = item.siteUrl,
                    ),
                )
                searchTracker = null
                appState.showMessage(
                    strings.getOrDefault(
                        "desktop_tracker_linked",
                        "Linked on %1\$s: %2\$s",
                        activeSearchTracker.name,
                        item.title,
                    ),
                )
            },
        )
    } else {
        androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.width(520.dp).heightIn(max = 620.dp),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (loggedInTrackers.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Sync,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(36.dp),
                            )
                            Text(
                                text = stringRes("desktop_no_trackers_connected", "No trackers connected"),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = stringRes(
                                    "desktop_no_trackers_connected_desc",
                                    "Connect AniList, MyAnimeList, Kitsu or another service to sync your progress.",
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = SECONDARY_ALPHA),
                                textAlign = TextAlign.Center,
                            )
                            Button(
                                onClick = {
                                    onDismiss()
                                    appState.push(DesktopRoute.Settings("TRACKERS"))
                                },
                            ) {
                                Text(stringRes("pref_category_tracking", "Tracking"))
                            }
                            Spacer(Modifier.height(4.dp))
                            @OptIn(ExperimentalLayoutApi::class)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                supportedTrackers.forEach { tracker ->
                                    TrackerLogoSquare(
                                        tracker = tracker,
                                        size = 36.dp,
                                        onClick = {
                                            onDismiss()
                                            appState.push(DesktopRoute.Settings("TRACKERS"))
                                        },
                                    )
                                }
                            }
                        }
                    } else {
                        val dateFormatter = remember { DateTimeFormatter.ofPattern("yyyy-MM-dd") }
                        Box(modifier = Modifier.weight(1f, fill = false).fillMaxWidth()) {
                            if (entry.mediaType == MediaType.ANIME) {
                                val uiEntries = remember(loggedInTrackers, existingTracks) {
                                    loggedInTrackers.map { tracker ->
                                        val item = AnimeTrackItem(
                                            track = existingTracks.firstOrNull { it.trackerId == tracker.id },
                                            tracker = tracker,
                                        )
                                        val linked = item.track
                                        val statusLabel = linked?.let { t ->
                                            item.tracker.statusLabels(MediaType.ANIME)
                                                .firstOrNull { it.first == t.status }
                                                ?.second
                                                ?: strings.getOrDefault("desktop_watching_fallback", "In progress")
                                        }
                                        val scoreDisplay = linked?.takeIf { it.score > 0.0 }?.let { t ->
                                            if (t.score % 1.0 ==
                                                0.0
                                            ) {
                                                "${t.score.toInt()}/10"
                                            } else {
                                                "${"%.1f".format(t.score)}/10"
                                            }
                                        }
                                        AnimeTrackUiEntry(
                                            trackerId = item.tracker.id,
                                            trackerName = item.tracker.name,
                                            logoColor = trackerBrandStyle(item.tracker.id, item.tracker.name).first,
                                            track = linked,
                                            statusLabel = statusLabel,
                                            scoreDisplay = scoreDisplay,
                                        )
                                    }
                                }
                                AnimeTrackInfoDialogHome(
                                    trackItems = uiEntries,
                                    dateFormat = dateFormatter,
                                    onStatusClick = { ui ->
                                        val tracker =
                                            loggedInTrackers.firstOrNull { it.id == ui.trackerId }
                                                ?: return@AnimeTrackInfoDialogHome
                                        val track = ui.track ?: return@AnimeTrackInfoDialogHome
                                        statusDialogTarget = tracker to track
                                    },
                                    onEpisodeClick = { ui ->
                                        val tracker =
                                            loggedInTrackers.firstOrNull { it.id == ui.trackerId }
                                                ?: return@AnimeTrackInfoDialogHome
                                        val track = ui.track ?: return@AnimeTrackInfoDialogHome
                                        progressDialogTarget = tracker to track
                                    },
                                    onScoreClick = { ui ->
                                        val tracker =
                                            loggedInTrackers.firstOrNull { it.id == ui.trackerId }
                                                ?: return@AnimeTrackInfoDialogHome
                                        val track = ui.track ?: return@AnimeTrackInfoDialogHome
                                        scoreDialogTarget = tracker to track
                                    },
                                    onStartDateEdit = { ui ->
                                        val tracker =
                                            loggedInTrackers.firstOrNull { it.id == ui.trackerId }
                                                ?: return@AnimeTrackInfoDialogHome
                                        val track = ui.track ?: return@AnimeTrackInfoDialogHome
                                        dateDialogTarget = Triple(tracker, track, true)
                                    },
                                    onEndDateEdit = { ui ->
                                        val tracker =
                                            loggedInTrackers.firstOrNull { it.id == ui.trackerId }
                                                ?: return@AnimeTrackInfoDialogHome
                                        val track = ui.track ?: return@AnimeTrackInfoDialogHome
                                        dateDialogTarget = Triple(tracker, track, false)
                                    },
                                    onNewSearch = { ui ->
                                        searchTracker = loggedInTrackers.firstOrNull { it.id == ui.trackerId }
                                    },
                                    onOpenInBrowser = { ui ->
                                        ui.track?.remoteUrl?.takeIf { it.isNotBlank() }?.let(::openUrlInBrowser)
                                    },
                                    onRemoved = { ui ->
                                        val tracker =
                                            loggedInTrackers.firstOrNull { it.id == ui.trackerId }
                                                ?: return@AnimeTrackInfoDialogHome
                                        val track = ui.track ?: return@AnimeTrackInfoDialogHome
                                        removeTrack(tracker, track)
                                    },
                                    onCopyLink = { ui ->
                                        val url = ui.track?.remoteUrl.orEmpty()
                                        if (url.isNotBlank()) {
                                            copyToClipboard(url)
                                            appState.showMessage(
                                                strings.getOrDefault("action_copy_to_clipboard", "Copied"),
                                            )
                                        }
                                    },
                                    onTogglePrivate = { ui ->
                                        val tracker =
                                            loggedInTrackers.firstOrNull { it.id == ui.trackerId }
                                                ?: return@AnimeTrackInfoDialogHome
                                        val track = ui.track ?: return@AnimeTrackInfoDialogHome
                                        saveAndSync(tracker, track.copy(isPrivate = !track.isPrivate))
                                    },
                                )
                            } else {
                                val uiEntries = remember(loggedInTrackers, existingTracks) {
                                    loggedInTrackers.map { tracker ->
                                        val item = eu.kanade.tachiyomi.ui.entries.manga.track.MangaTrackItem(
                                            track = existingTracks.firstOrNull { it.trackerId == tracker.id },
                                            tracker = tracker,
                                        )
                                        val linked = item.track
                                        val statusLabel = linked?.let { t ->
                                            item.tracker.statusLabels(MediaType.MANGA)
                                                .firstOrNull { it.first == t.status }
                                                ?.second
                                                ?: strings.getOrDefault("reading", "Reading")
                                        }
                                        val scoreDisplay = linked?.takeIf { it.score > 0.0 }?.let { t ->
                                            if (t.score % 1.0 ==
                                                0.0
                                            ) {
                                                "${t.score.toInt()}/10"
                                            } else {
                                                "${"%.1f".format(t.score)}/10"
                                            }
                                        }
                                        MangaTrackUiEntry(
                                            trackerId = item.tracker.id,
                                            trackerName = item.tracker.name,
                                            logoColor = trackerBrandStyle(item.tracker.id, item.tracker.name).first,
                                            track = linked,
                                            statusLabel = statusLabel,
                                            scoreDisplay = scoreDisplay,
                                        )
                                    }
                                }
                                MangaTrackInfoDialogHome(
                                    trackItems = uiEntries,
                                    dateFormat = dateFormatter,
                                    onStatusClick = { ui ->
                                        val tracker =
                                            loggedInTrackers.firstOrNull { it.id == ui.trackerId }
                                                ?: return@MangaTrackInfoDialogHome
                                        val track = ui.track ?: return@MangaTrackInfoDialogHome
                                        statusDialogTarget = tracker to track
                                    },
                                    onChapterClick = { ui ->
                                        val tracker =
                                            loggedInTrackers.firstOrNull { it.id == ui.trackerId }
                                                ?: return@MangaTrackInfoDialogHome
                                        val track = ui.track ?: return@MangaTrackInfoDialogHome
                                        progressDialogTarget = tracker to track
                                    },
                                    onScoreClick = { ui ->
                                        val tracker =
                                            loggedInTrackers.firstOrNull { it.id == ui.trackerId }
                                                ?: return@MangaTrackInfoDialogHome
                                        val track = ui.track ?: return@MangaTrackInfoDialogHome
                                        scoreDialogTarget = tracker to track
                                    },
                                    onStartDateEdit = { ui ->
                                        val tracker =
                                            loggedInTrackers.firstOrNull { it.id == ui.trackerId }
                                                ?: return@MangaTrackInfoDialogHome
                                        val track = ui.track ?: return@MangaTrackInfoDialogHome
                                        dateDialogTarget = Triple(tracker, track, true)
                                    },
                                    onEndDateEdit = { ui ->
                                        val tracker =
                                            loggedInTrackers.firstOrNull { it.id == ui.trackerId }
                                                ?: return@MangaTrackInfoDialogHome
                                        val track = ui.track ?: return@MangaTrackInfoDialogHome
                                        dateDialogTarget = Triple(tracker, track, false)
                                    },
                                    onNewSearch = { ui ->
                                        searchTracker = loggedInTrackers.firstOrNull { it.id == ui.trackerId }
                                    },
                                    onOpenInBrowser = { ui ->
                                        ui.track?.remoteUrl?.takeIf { it.isNotBlank() }?.let(::openUrlInBrowser)
                                    },
                                    onRemoved = { ui ->
                                        val tracker =
                                            loggedInTrackers.firstOrNull { it.id == ui.trackerId }
                                                ?: return@MangaTrackInfoDialogHome
                                        val track = ui.track ?: return@MangaTrackInfoDialogHome
                                        removeTrack(tracker, track)
                                    },
                                    onCopyLink = { ui ->
                                        val url = ui.track?.remoteUrl.orEmpty()
                                        if (url.isNotBlank()) {
                                            copyToClipboard(url)
                                            appState.showMessage(
                                                strings.getOrDefault("action_copy_to_clipboard", "Copied"),
                                            )
                                        }
                                    },
                                    onTogglePrivate = { ui ->
                                        val tracker =
                                            loggedInTrackers.firstOrNull { it.id == ui.trackerId }
                                                ?: return@MangaTrackInfoDialogHome
                                        val track = ui.track ?: return@MangaTrackInfoDialogHome
                                        saveAndSync(tracker, track.copy(isPrivate = !track.isPrivate))
                                    },
                                )
                            }
                        }
                    }
                    HorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (loggedInTrackers.isNotEmpty()) {
                            TextButton(
                                onClick = {
                                    onDismiss()
                                    appState.push(DesktopRoute.Settings("TRACKERS"))
                                },
                            ) {
                                Text(stringRes("pref_category_tracking", "Tracking"))
                            }
                        } else {
                            Spacer(Modifier.width(1.dp))
                        }
                        TextButton(onClick = onDismiss) { Text(stringRes("action_close", "Close")) }
                    }
                }
            }
        }
    }

    statusDialogTarget?.let { (tracker, track) ->
        val statuses = remember(tracker.id, entry.mediaType) {
            tracker.statusLabels(entry.mediaType).associate { it.first to it.second }
        }
        var selection by remember(track.id) { mutableStateOf(track.status) }
        androidx.compose.ui.window.Dialog(onDismissRequest = { statusDialogTarget = null }) {
            TrackStatusSelector(
                selection = selection,
                onSelectionChange = { selection = it },
                selections = statuses,
                onConfirm = {
                    saveAndSync(tracker, track.copy(status = selection))
                    statusDialogTarget = null
                },
                onDismissRequest = { statusDialogTarget = null },
            )
        }
    }

    progressDialogTarget?.let { (tracker, track) ->
        val maxVal = if (track.totalCount >
            0
        ) {
            track.totalCount.toInt()
        } else {
            (track.progress.toInt() + 200).coerceAtLeast(500)
        }
        var selection by remember(track.id) { mutableIntStateOf(track.progress.toInt().coerceIn(0, maxVal)) }
        androidx.compose.ui.window.Dialog(onDismissRequest = { progressDialogTarget = null }) {
            TrackItemSelector(
                selection = selection,
                onSelectionChange = { selection = it },
                range = 0..maxVal,
                onConfirm = {
                    saveAndSync(tracker, track.copy(progress = selection.toDouble()))
                    progressDialogTarget = null
                },
                onDismissRequest = { progressDialogTarget = null },
                isManga = entry.mediaType == MediaType.MANGA,
            )
        }
    }

    scoreDialogTarget?.let { (tracker, track) ->
        val scores = remember { listOf("-", "1", "2", "3", "4", "5", "6", "7", "8", "9", "10") }
        val initial = remember(track.id) {
            if (track.score <= 0.0) "-" else track.score.toInt().coerceIn(1, 10).toString()
        }
        var selection by remember(track.id) { mutableStateOf(initial) }
        androidx.compose.ui.window.Dialog(onDismissRequest = { scoreDialogTarget = null }) {
            TrackScoreSelector(
                selection = selection,
                onSelectionChange = { selection = it },
                selections = scores,
                onConfirm = {
                    val parsed = if (selection == "-") 0.0 else (selection.toDoubleOrNull() ?: 0.0)
                    saveAndSync(tracker, track.copy(score = parsed))
                    scoreDialogTarget = null
                },
                onDismissRequest = { scoreDialogTarget = null },
            )
        }
    }

    dateDialogTarget?.let { (tracker, track, isStart) ->
        val currentMs = if (isStart) track.startDate else track.finishDate
        val title = if (isStart) {
            stringRes("track_started_reading_date", "Start date")
        } else {
            stringRes("track_finished_reading_date", "Finish date")
        }
        @OptIn(ExperimentalMaterial3Api::class)
        androidx.compose.ui.window.Dialog(onDismissRequest = { dateDialogTarget = null }) {
            TrackDateSelector(
                title = title,
                initialSelectedDateMillis = currentMs.takeIf { it > 0L },
                selectableDates = object : SelectableDates {},
                onConfirm = { selectedMs ->
                    val updated = if (isStart) {
                        track.copy(startDate = selectedMs)
                    } else {
                        track.copy(finishDate = selectedMs)
                    }
                    saveAndSync(tracker, updated)
                },
                onRemoveButtonClick = if (currentMs > 0L) {
                    {
                        val updated = if (isStart) {
                            track.copy(startDate = 0L)
                        } else {
                            track.copy(finishDate = 0L)
                        }
                        saveAndSync(tracker, updated)
                        dateDialogTarget = null
                    }
                } else {
                    null
                },
                onDismissRequest = { dateDialogTarget = null },
            )
        }
    }
}

@Composable
fun AndroidStyleTrackInfoItem(
    tracker: DesktopTracker,
    track: TrackItem,
    mediaType: MediaType,
    onStatusClick: () -> Unit,
    onProgressClick: () -> Unit,
    onScoreClick: () -> Unit,
    onStartDateClick: () -> Unit,
    onFinishDateClick: () -> Unit,
    onTogglePrivate: () -> Unit,
    onNewSearch: () -> Unit,
    onOpenInBrowser: () -> Unit,
    onCopyLink: () -> Unit,
    onRemove: () -> Unit,
) {
    val strings = LocalStrings.current
    val statuses = remember(tracker.id, mediaType) { tracker.statusLabels(mediaType) }
    val statusText = statuses.firstOrNull { it.first == track.status }?.second
        ?: stringRes("desktop_watching_fallback", "In progress")
    val progressText = if (track.totalCount > 0) {
        "${track.progress.toInt()} / ${track.totalCount}"
    } else {
        track.progress.toInt().toString()
    }
    val scoreText = if (track.score > 0.0) {
        if (track.score % 1.0 == 0.0) "${track.score.toInt()}/10" else "${"%.1f".format(track.score)}/10"
    } else {
        null
    }
    val dateFormat = remember { SimpleDateFormat("yyyy-MM-dd", Locale.ROOT) }
    val startDateText = if (track.startDate > 0L) dateFormat.format(Date(track.startDate)) else null
    val finishDateText = if (track.finishDate > 0L) dateFormat.format(Date(track.finishDate)) else null
    var menuExpanded by remember { mutableStateOf(false) }

    Column {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            TrackerLogoSquare(
                tracker = tracker,
                isPrivate = track.isPrivate,
                onClick = if (track.remoteUrl.isNotBlank()) onOpenInBrowser else onNewSearch,
            )
            Box(
                modifier = Modifier
                    .height(48.dp)
                    .weight(1f)
                    .clickable(onClick = onNewSearch)
                    .padding(start = 16.dp, end = 8.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(
                    text = track.title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            VerticalDivider(modifier = Modifier.height(32.dp))
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(
                        Icons.Default.MoreVert,
                        contentDescription = stringRes("action_menu_overflow_description", "More options"),
                    )
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    if (track.remoteUrl.isNotBlank()) {
                        DropdownMenuItem(
                            text = { Text(stringRes("action_open_in_browser", "Open in browser")) },
                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onOpenInBrowser()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringRes("action_copy_to_clipboard", "Copy to clipboard")) },
                            leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onCopyLink()
                            },
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(stringRes("action_search", "Search")) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onNewSearch()
                        },
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                if (track.isPrivate) {
                                    stringRes("action_toggle_private_off", "Track publicly")
                                } else {
                                    stringRes("action_toggle_private_on", "Track privately")
                                },
                            )
                        },
                        leadingIcon = {
                            Icon(
                                if (track.isPrivate) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                contentDescription = null,
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onTogglePrivate()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringRes("action_delete", "Delete")) },
                        leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onRemove()
                        },
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .padding(top = 12.dp)
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                .padding(4.dp)
                .clip(RoundedCornerShape(6.dp)),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                    TrackDetailsCell(
                        text = statusText,
                        onClick = onStatusClick,
                        modifier = Modifier.weight(1f),
                    )
                    VerticalDivider()
                    TrackDetailsCell(
                        text = progressText,
                        onClick = onProgressClick,
                        modifier = Modifier.weight(1f),
                    )
                    VerticalDivider()
                    TrackDetailsCell(
                        text = scoreText,
                        placeholder = stringRes("score", "Score"),
                        onClick = onScoreClick,
                        modifier = Modifier.weight(1f),
                    )
                }
                HorizontalDivider()
                Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                    TrackDetailsCell(
                        text = startDateText,
                        placeholder = stringRes("track_started_reading_date", "Start date"),
                        onClick = onStartDateClick,
                        modifier = Modifier.weight(1f),
                    )
                    VerticalDivider()
                    TrackDetailsCell(
                        text = finishDateText,
                        placeholder = stringRes("track_finished_reading_date", "Finish date"),
                        onClick = onFinishDateClick,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
fun TrackDetailsCell(
    text: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
) {
    Box(
        modifier = modifier
            .clickable(onClick = onClick)
            .fillMaxHeight()
            .padding(12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text ?: placeholder,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (text == null) 0.5f else 1f),
        )
    }
}

@Composable
fun TrackerLogoSquare(
    tracker: DesktopTracker,
    onClick: () -> Unit,
    size: androidx.compose.ui.unit.Dp = 48.dp,
    isPrivate: Boolean = false,
) {
    val (bg, _) = trackerBrandStyle(tracker.id, tracker.name)
    Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
        TrackLogoIcon(
            name = tracker.name,
            logoColor = bg,
            trackerId = tracker.id,
            size = size,
            onClick = onClick,
        )
        if (isPrivate) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.7f))
                    .padding(2.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.VisibilityOff,
                    contentDescription = stringRes("action_toggle_private_on", "Track privately"),
                    tint = Color.White,
                    modifier = Modifier.size(12.dp),
                )
            }
        }
    }
}

fun trackerBrandStyle(trackerId: Long, fallbackName: String): Pair<Color, String> = when (trackerId) {
    TrackerIds.ANILIST -> Color(0xFF02A9FF) to "AL"
    TrackerIds.MY_ANIME_LIST -> Color(0xFF2E51A2) to "MAL"
    TrackerIds.KITSU -> Color(0xFF332532) to "K"
    TrackerIds.SHIKIMORI -> Color(0xFF282A2F) to "SH"
    TrackerIds.BANGUMI -> Color(0xFFF09199) to "BGM"
    TrackerIds.KOMGA -> Color(0xFF005ED3) to "KM"
    TrackerIds.MANGA_UPDATES -> Color(0xFF1A1A1A) to "MU"
    TrackerIds.KAVITA -> Color(0xFF4AC694) to "KV"
    TrackerIds.SUWAYOMI -> Color(0xFF1976D2) to "SW"
    TrackerIds.HIKKA -> Color(0xFF1E1E2E) to "HK"
    TrackerIds.COMICK -> Color(0xFF3B82F6) to "CK"
    TrackerIds.MANGA_BAKA -> Color(0xFFE11D48) to "MB"
    TrackerIds.SIMKL -> Color(0xFF141414) to "SK"
    TrackerIds.JELLYFIN -> Color(0xFF00A4DC) to "JF"
    TrackerIds.TMDB -> Color(0xFF01B4E4) to "TMDB"
    TrackerIds.TRAKT -> Color(0xFFED1C24) to "TK"
    else -> Color(0xFF455A64) to fallbackName.take(2).uppercase(Locale.ROOT)
}

@Composable
fun TrackerSearchDialog(
    tracker: DesktopTracker,
    entry: MediaEntry,
    onBack: () -> Unit,
    onDismiss: () -> Unit,
    onSelect: (TrackerSearchResult) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var query by remember(tracker.id) { mutableStateOf(entry.effectiveTitle) }
    var results by remember(tracker.id) { mutableStateOf<Result<List<TrackerSearchResult>>?>(null) }
    var selectedResult by remember(tracker.id) { mutableStateOf<TrackerSearchResult?>(null) }

    fun runSearch() {
        val q = query.trim()
        if (q.isEmpty()) return
        scope.launch {
            results = null
            selectedResult = null
            results = runCatching { tracker.search(entry.mediaType, q) }
        }
    }

    LaunchedEffect(tracker.id) {
        if (tracker.isLoggedIn && query.isNotBlank()) {
            runSearch()
        } else {
            results = Result.success(emptyList())
        }
    }

    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.width(560.dp).height(620.dp),
        ) {
            if (entry.mediaType == MediaType.ANIME) {
                val mappedResults = results?.map { list ->
                    list.map {
                        AnimeTrackSearchItem(
                            remoteId = it.remoteId,
                            title = it.title,
                            coverUrl = it.coverUrl.orEmpty(),
                            trackingUrl = it.siteUrl,
                            totalEpisodes = it.totalCount,
                        )
                    }
                }
                val selectedAnime = selectedResult?.let {
                    AnimeTrackSearchItem(
                        remoteId = it.remoteId,
                        title = it.title,
                        coverUrl = it.coverUrl.orEmpty(),
                        trackingUrl = it.siteUrl,
                        totalEpisodes = it.totalCount,
                    )
                }
                AnimeTrackerSearch(
                    query = query,
                    onQueryChange = { query = it },
                    onDispatchQuery = ::runSearch,
                    queryResult = mappedResults,
                    selected = selectedAnime,
                    onSelectedChange = { item ->
                        selectedResult = results?.getOrNull()?.firstOrNull { it.remoteId == item.remoteId }
                    },
                    onConfirmSelection = { _ ->
                        selectedResult?.let(onSelect)
                    },
                    onDismissRequest = onBack,
                    onOpenInBrowser = { url -> if (url.isNotBlank()) openUrlInBrowser(url) },
                )
            } else {
                val mappedResults = results?.map { list ->
                    list.map {
                        MangaTrackSearchItem(
                            remoteId = it.remoteId,
                            title = it.title,
                            coverUrl = it.coverUrl.orEmpty(),
                            trackingUrl = it.siteUrl,
                            totalChapters = it.totalCount,
                        )
                    }
                }
                val selectedManga = selectedResult?.let {
                    MangaTrackSearchItem(
                        remoteId = it.remoteId,
                        title = it.title,
                        coverUrl = it.coverUrl.orEmpty(),
                        trackingUrl = it.siteUrl,
                        totalChapters = it.totalCount,
                    )
                }
                MangaTrackerSearch(
                    query = query,
                    onQueryChange = { query = it },
                    onDispatchQuery = ::runSearch,
                    queryResult = mappedResults,
                    selected = selectedManga,
                    onSelectedChange = { item ->
                        selectedResult = results?.getOrNull()?.firstOrNull { it.remoteId == item.remoteId }
                    },
                    onConfirmSelection = { _ ->
                        selectedResult?.let(onSelect)
                    },
                    onDismissRequest = onBack,
                    onOpenInBrowser = { url -> if (url.isNotBlank()) openUrlInBrowser(url) },
                )
            }
        }
    }
}
