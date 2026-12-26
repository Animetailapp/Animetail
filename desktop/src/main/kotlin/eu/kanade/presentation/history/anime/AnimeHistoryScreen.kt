package eu.kanade.presentation.history.anime

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.data.HistoryItem
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.i18n.DesktopStrings
import com.animetail.desktop.i18n.LocalStrings
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.i18n.tr
import com.animetail.desktop.ui.components.DotSeparatorText
import com.animetail.desktop.ui.components.ItemCoverBook
import com.animetail.desktop.ui.components.formatDuration
import com.animetail.desktop.ui.theme.DISABLED_ALPHA
import com.animetail.desktop.ui.theme.SECONDARY_ALPHA
import java.util.Calendar

data class HistoryDayGroup(
    val dayKey: Long,
    val label: String,
    val items: List<HistoryItem>,
)

fun groupHistoryByDay(
    items: List<HistoryItem>,
    settings: AppSettings,
    strings: DesktopStrings,
): List<HistoryDayGroup> {
    if (items.isEmpty()) return emptyList()
    return items
        .groupBy { item ->
            val c = Calendar.getInstance().apply {
                timeInMillis = item.lastReadAt
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            c.timeInMillis
        }
        .entries
        .sortedByDescending { it.key }
        .map { (dayStart, dayItems) ->
            val label = strings.formatRelativeDate(
                timestampMillis = dayStart,
                dateFormat = settings.dateFormat,
                relativeEnabled = settings.relativeTimestamps,
            )
            HistoryDayGroup(dayKey = dayStart, label = label, items = dayItems)
        }
}

@Composable
fun AnimeHistoryRow(
    item: HistoryItem,
    displayTitle: String,
    displayCover: String?,
    showAddToLibrary: Boolean,
    timeFormat: String,
    onResume: () -> Unit,
    onOpenDetail: () -> Unit,
    onAddToLibrary: () -> Unit,
    onDeleteClick: () -> Unit,
    onDeleteSingleImmediate: () -> Unit,
    onDeleteSeriesImmediate: () -> Unit,
) {
    val strings = LocalStrings.current
    val interaction = remember { MutableInteractionSource() }
    val isHovered by interaction.collectIsHoveredAsState()
    var menuExpanded by remember { mutableStateOf(false) }

    val progressText = if (item.mediaType == MediaType.ANIME && item.progressTotal > 0) {
        "${formatDuration(item.progressCurrent)} / ${formatDuration(item.progressTotal)}"
    } else if (item.mediaType == MediaType.MANGA) {
        if (item.completed) {
            strings.getOrDefault("completed", "Completed")
        } else {
            strings.getOrDefault(
                "chapter_progress",
                "Page: %1\$d",
                (item.progressCurrent + 1).toInt(),
            )
        }
    } else {
        if (item.completed) {
            strings.getOrDefault("completed", "Completed")
        } else {
            strings.getOrDefault("desktop_resume", "Resume")
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(92.dp)
            .background(
                if (isHovered) {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
                } else {
                    Color.Transparent
                },
            )
            .hoverable(interaction)
            .pointerInput(item.id) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.type == PointerEventType.Press && event.buttons.isSecondaryPressed) {
                            menuExpanded = true
                        }
                    }
                }
            }
            .clickable { onResume() }
            .padding(start = 16.dp, top = 8.dp, end = 20.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ItemCoverBook(
            url = displayCover,
            contentDescription = displayTitle,
            modifier = Modifier
                .size(width = 52.dp, height = 76.dp)
                .clickable { onOpenDetail() },
        )
        Spacer(Modifier.width(16.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = displayTitle,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "${item.itemName} - ${strings.formatTime(item.lastReadAt, timeFormat = timeFormat)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = SECONDARY_ALPHA),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                DotSeparatorText(
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = DISABLED_ALPHA),
                )
                Text(
                    text = progressText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = DISABLED_ALPHA),
                    maxLines = 1,
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        FilledTonalIconButton(
            onClick = onResume,
            modifier = Modifier.size(36.dp),
        ) {
            Icon(
                imageVector = if (item.mediaType == MediaType.ANIME) {
                    Icons.Default.PlayArrow
                } else {
                    Icons.AutoMirrored.Filled.MenuBook
                },
                contentDescription = tr("desktop_resume"),
                modifier = Modifier.size(18.dp),
            )
        }
        if (showAddToLibrary) {
            IconButton(onClick = onAddToLibrary) {
                Icon(
                    Icons.Default.FavoriteBorder,
                    contentDescription = stringRes("add_to_library", "Add to library"),
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
        IconButton(onClick = onDeleteClick) {
            Icon(
                Icons.Default.Delete,
                contentDescription = stringRes("action_delete", "Delete"),
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }
        Box {
            IconButton(
                onClick = { menuExpanded = true },
                modifier = Modifier
                    .size(34.dp)
                    .alpha(if (isHovered || menuExpanded) 1f else 0.45f),
            ) {
                Icon(
                    Icons.Default.MoreVert,
                    contentDescription = stringRes("action_menu", "Menu"),
                    modifier = Modifier.size(18.dp),
                )
            }
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
            ) {
                DropdownMenuItem(
                    text = { Text(tr("desktop_resume")) },
                    leadingIcon = {
                        Icon(
                            if (item.mediaType == MediaType.ANIME) {
                                Icons.Default.PlayArrow
                            } else {
                                Icons.AutoMirrored.Filled.MenuBook
                            },
                            contentDescription = null,
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onResume()
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringRes("action_open_in_browser", "Open")) },
                    leadingIcon = {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null)
                    },
                    onClick = {
                        menuExpanded = false
                        onOpenDetail()
                    },
                )
                if (showAddToLibrary) {
                    DropdownMenuItem(
                        text = { Text(stringRes("add_to_library", "Add to library")) },
                        leadingIcon = {
                            Icon(Icons.Default.FavoriteBorder, contentDescription = null)
                        },
                        onClick = {
                            menuExpanded = false
                            onAddToLibrary()
                        },
                    )
                }
                HorizontalDivider()
                DropdownMenuItem(
                    text = { Text(stringRes("action_delete", "Delete")) },
                    leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null) },
                    onClick = {
                        menuExpanded = false
                        onDeleteSingleImmediate()
                    },
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            tr("desktop_delete_series_history"),
                            color = MaterialTheme.colorScheme.error,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Default.DeleteSweep,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onDeleteSeriesImmediate()
                    },
                )
            }
        }
    }
}
