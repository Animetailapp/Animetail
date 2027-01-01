package eu.kanade.presentation.track.manga

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.animetail.desktop.data.TrackItem
import com.animetail.desktop.i18n.stringRes
import eu.kanade.presentation.track.components.TrackLogoIcon
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

data class MangaTrackUiEntry(
    val trackerId: Long,
    val trackerName: String,
    val logoColor: Color,
    val track: TrackItem?,
    val statusLabel: String? = null,
    val scoreDisplay: String? = null,
    val supportsScoring: Boolean = true,
    val supportsReadingDates: Boolean = true,
    val supportsPrivateTracking: Boolean = false,
)

@Composable
fun MangaTrackInfoDialogHome(
    trackItems: List<MangaTrackUiEntry>,
    dateFormat: DateTimeFormatter,
    onStatusClick: (MangaTrackUiEntry) -> Unit,
    onChapterClick: (MangaTrackUiEntry) -> Unit,
    onScoreClick: (MangaTrackUiEntry) -> Unit,
    onStartDateEdit: (MangaTrackUiEntry) -> Unit,
    onEndDateEdit: (MangaTrackUiEntry) -> Unit,
    onNewSearch: (MangaTrackUiEntry) -> Unit,
    onOpenInBrowser: (MangaTrackUiEntry) -> Unit,
    onRemoved: (MangaTrackUiEntry) -> Unit,
    onCopyLink: (MangaTrackUiEntry) -> Unit,
    onTogglePrivate: (MangaTrackUiEntry) -> Unit,
) {
    val zoneId = ZoneId.systemDefault()
    Column(
        modifier = Modifier
            .animateContentSize()
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        trackItems.forEach { item ->
            val track = item.track
            val chaptersText = if (track != null) {
                val read = track.progress.toInt()
                if (track.totalCount > 0) "$read / ${track.totalCount}" else "$read"
            } else {
                ""
            }
            val startDateText = track?.startDate?.takeIf { item.supportsReadingDates && it > 0L }?.let { millis ->
                dateFormat.format(Instant.ofEpochMilli(millis).atZone(zoneId).toLocalDate())
            }
            val finishDateText = track?.finishDate?.takeIf { item.supportsReadingDates && it > 0L }?.let { millis ->
                dateFormat.format(Instant.ofEpochMilli(millis).atZone(zoneId).toLocalDate())
            }
            TrackInfoEntryCard(
                trackerName = item.trackerName,
                logoColor = item.logoColor,
                title = track?.title,
                status = item.statusLabel,
                progressLabel = stringRes("chapters", "Chapters"),
                progressValue = chaptersText,
                score = item.scoreDisplay.takeIf { item.supportsScoring && (track?.score ?: 0.0) != 0.0 },
                startDate = startDateText,
                endDate = finishDateText,
                isPrivate = false,
                supportsPrivate = item.supportsPrivateTracking,
                onStatusClick = { onStatusClick(item) },
                onProgressClick = { onChapterClick(item) },
                onScoreClick = if (item.supportsScoring) {
                    { onScoreClick(item) }
                } else {
                    null
                },
                onStartDateClick = if (item.supportsReadingDates) {
                    { onStartDateEdit(item) }
                } else {
                    null
                },
                onEndDateClick = if (item.supportsReadingDates) {
                    { onEndDateEdit(item) }
                } else {
                    null
                },
                onNewSearch = { onNewSearch(item) },
                onOpenInBrowser = { onOpenInBrowser(item) },
                onRemoved = { onRemoved(item) },
                onCopyLink = { onCopyLink(item) },
                onTogglePrivate = { onTogglePrivate(item) },
            )
        }
    }
}

@Composable
internal fun TrackInfoEntryCard(
    trackerName: String,
    logoColor: Color,
    title: String?,
    status: String?,
    progressLabel: String,
    progressValue: String,
    score: String?,
    startDate: String?,
    endDate: String?,
    isPrivate: Boolean,
    supportsPrivate: Boolean,
    onStatusClick: () -> Unit,
    onProgressClick: () -> Unit,
    onScoreClick: (() -> Unit)?,
    onStartDateClick: (() -> Unit)?,
    onEndDateClick: (() -> Unit)?,
    onNewSearch: () -> Unit,
    onOpenInBrowser: () -> Unit,
    onRemoved: () -> Unit,
    onCopyLink: () -> Unit,
    onTogglePrivate: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TrackLogoIcon(name = trackerName, logoColor = logoColor)
            if (title == null) {
                TextButton(onClick = onNewSearch) {
                    Text(text = stringRes("action_add", "Add"))
                }
            } else {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (isPrivate) {
                            Icon(
                                imageVector = Icons.Filled.VisibilityOff,
                                contentDescription = stringRes("tracked_privately", "Tracked privately"),
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Text(
                        text = trackerName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TrackInfoItemMenu(
                    supportsPrivate = supportsPrivate,
                    isPrivate = isPrivate,
                    onNewSearch = onNewSearch,
                    onOpenInBrowser = onOpenInBrowser,
                    onCopyLink = onCopyLink,
                    onTogglePrivate = onTogglePrivate,
                    onRemoved = onRemoved,
                )
            }
        }
        if (title != null) {
            HorizontalDivider()
            Row(modifier = Modifier.height(IntrinsicSize.Min)) {
                TrackDetailsItem(
                    label = stringRes("status", "Status"),
                    value = status ?: stringRes("unknown", "Unknown"),
                    onClick = onStatusClick,
                    modifier = Modifier.weight(1f),
                )
                VerticalDivider()
                TrackDetailsItem(
                    label = progressLabel,
                    value = progressValue.ifBlank { "0" },
                    onClick = onProgressClick,
                    modifier = Modifier.weight(1f),
                )
                if (onScoreClick != null) {
                    VerticalDivider()
                    TrackDetailsItem(
                        label = stringRes("score", "Score"),
                        value = score ?: "-",
                        onClick = onScoreClick,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            if (onStartDateClick != null || onEndDateClick != null) {
                HorizontalDivider()
                Row(modifier = Modifier.height(IntrinsicSize.Min)) {
                    if (onStartDateClick != null) {
                        TrackDetailsItem(
                            label = stringRes("track_started_reading_date", "Start date"),
                            value = startDate ?: "-",
                            onClick = onStartDateClick,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (onStartDateClick != null && onEndDateClick != null) {
                        VerticalDivider()
                    }
                    if (onEndDateClick != null) {
                        TrackDetailsItem(
                            label = stringRes("track_finished_reading_date", "Finish date"),
                            value = endDate ?: "-",
                            onClick = onEndDateClick,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun TrackDetailsItem(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .combinedClickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun TrackInfoItemMenu(
    supportsPrivate: Boolean,
    isPrivate: Boolean,
    onNewSearch: () -> Unit,
    onOpenInBrowser: () -> Unit,
    onCopyLink: () -> Unit,
    onTogglePrivate: () -> Unit,
    onRemoved: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(
                imageVector = Icons.Filled.MoreVert,
                contentDescription = stringRes("label_more", "More"),
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            DropdownMenuItem(
                text = { Text(stringRes("action_open_in_browser", "Open in browser")) },
                onClick = {
                    expanded = false
                    onOpenInBrowser()
                },
            )
            DropdownMenuItem(
                text = { Text(stringRes("action_copy_to_clipboard", "Copy link")) },
                onClick = {
                    expanded = false
                    onCopyLink()
                },
            )
            DropdownMenuItem(
                text = { Text(stringRes("action_edit", "Edit")) },
                onClick = {
                    expanded = false
                    onNewSearch()
                },
            )
            if (supportsPrivate) {
                DropdownMenuItem(
                    text = {
                        Text(
                            if (isPrivate) {
                                stringRes("action_toggle_private_off", "Track publicly")
                            } else {
                                stringRes("action_toggle_private_on", "Track privately")
                            },
                        )
                    },
                    onClick = {
                        expanded = false
                        onTogglePrivate()
                    },
                )
            }
            DropdownMenuItem(
                text = { Text(stringRes("action_remove", "Remove")) },
                onClick = {
                    expanded = false
                    onRemoved()
                },
            )
        }
    }
}
