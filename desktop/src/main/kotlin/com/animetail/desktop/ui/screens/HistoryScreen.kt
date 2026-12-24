package com.animetail.desktop.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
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
import com.animetail.desktop.ui.DesktopAppState
import com.animetail.desktop.ui.DesktopRoute
import com.animetail.desktop.ui.components.DesktopVerticalScrollbar
import com.animetail.desktop.ui.components.DotSeparatorText
import com.animetail.desktop.ui.components.EmptyState
import com.animetail.desktop.ui.components.ItemCoverBook
import com.animetail.desktop.ui.components.ListGroupHeader
import com.animetail.desktop.ui.components.SearchTopAppBar
import com.animetail.desktop.ui.components.formatDuration
import com.animetail.desktop.ui.theme.DISABLED_ALPHA
import com.animetail.desktop.ui.theme.SECONDARY_ALPHA
import java.util.Calendar
import java.util.Locale

private data class HistoryDayGroup(
    val dayKey: Long,
    val label: String,
    val items: List<HistoryItem>,
)

@Composable
fun HistoryScreen(appState: DesktopAppState) {
    val strings = LocalStrings.current
    val dbVersion by appState.db.changes.collectAsState()
    val settings by appState.settingsStore.settings.collectAsState()
    var activeType by remember { mutableStateOf(MediaType.ANIME) }
    var searchQuery by remember { mutableStateOf("") }
    var deleteTarget by remember { mutableStateOf<HistoryItem?>(null) }
    var showClearAllDialog by remember { mutableStateOf(false) }

    val allHistory = remember(dbVersion) { appState.db.getHistory(500) }
    val entriesMap = remember(dbVersion, allHistory) {
        allHistory.map { it.entryId }.distinct().mapNotNull { id ->
            appState.db.getEntryById(id)?.let { id to it }
        }.toMap()
    }

    val filtered = remember(allHistory, entriesMap, activeType, searchQuery) {
        val q = searchQuery.trim().lowercase(Locale.ROOT)
        allHistory.filter { h ->
            if (h.mediaType != activeType) return@filter false
            if (q.isEmpty()) return@filter true
            val title = entriesMap[h.entryId]?.effectiveTitle ?: h.entryTitle
            title.lowercase(Locale.ROOT).contains(q) || h.itemName.lowercase(Locale.ROOT).contains(q)
        }
    }

    val grouped = remember(filtered, settings.dateFormat, settings.relativeTimestamps, strings) {
        groupHistoryByDay(filtered, settings, strings)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SearchTopAppBar(
            title = stringRes("label_recent_manga", "History"),
            searchQuery = searchQuery,
            onSearchQueryChange = { searchQuery = it },
            searchPlaceholder = "${stringRes("action_search", "Search")}…",
            actions = {
                if (allHistory.isNotEmpty()) {
                    IconButton(onClick = { showClearAllDialog = true }) {
                        Icon(
                            Icons.Default.DeleteSweep,
                            contentDescription = stringRes("action_remove_everything", "Remove everything"),
                        )
                    }
                }
            },
        )
        PrimaryTabRow(
            selectedTabIndex = if (activeType == MediaType.ANIME) 0 else 1,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Tab(
                selected = activeType == MediaType.ANIME,
                onClick = { activeType = MediaType.ANIME },
                text = { Text(stringRes("label_anime", "Anime")) },
            )
            Tab(
                selected = activeType == MediaType.MANGA,
                onClick = { activeType = MediaType.MANGA },
                text = { Text(stringRes("label_manga", "Manga")) },
            )
        }

        AnimatedVisibility(visible = settings.incognitoMode) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.VisibilityOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(20.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringRes("pref_incognito_mode", "Incognito mode"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                        Text(
                            text = stringRes("pref_incognito_mode_summary", "Pauses your history"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f),
                        )
                    }
                    OutlinedButton(
                        onClick = { appState.settingsStore.update { it.copy(incognitoMode = false) } },
                    ) {
                        Text(stringRes("notification_incognito_text", "Disable incognito mode"))
                    }
                }
            }
        }

        if (grouped.isEmpty()) {
            EmptyState(
                icon = Icons.Default.History,
                title = if (searchQuery.isNotBlank()) {
                    stringRes("no_results_found", "No results found")
                } else if (activeType == MediaType.ANIME) {
                    stringRes("information_no_recent_anime", "Nothing watched recently")
                } else {
                    stringRes("information_no_recent", "Nothing read recently")
                },
            )
        } else {
            val listState = rememberLazyListState()
            Box(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                ) {
                    grouped.forEach { group ->
                        stickyHeader(key = "day_${group.dayKey}") {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                ListGroupHeader(text = group.label)
                            }
                        }
                        items(group.items, key = { "${it.mediaType}_${it.id}" }) { h ->
                            val entry = entriesMap[h.entryId]
                            val displayTitle = entry?.effectiveTitle ?: h.entryTitle
                            val displayCover = entry?.effectiveCoverUrl ?: h.thumbnailUrl
                            val interaction = remember { MutableInteractionSource() }
                            val isHovered by interaction.collectIsHoveredAsState()
                            var menuExpanded by remember { mutableStateOf(false) }

                            val openDetail: () -> Unit = {
                                val target = entry ?: appState.db.getEntryById(h.entryId)
                                if (target != null) {
                                    appState.push(DesktopRoute.Detail(target))
                                }
                            }
                            val resume: () -> Unit = {
                                val target = entry ?: appState.db.getEntryById(h.entryId)
                                if (target != null) {
                                    if (h.mediaType == MediaType.ANIME) {
                                        val eps = appState.db.getEpisodes(target.id)
                                        val ep = eps.firstOrNull { it.id == h.itemId }
                                        if (ep != null) {
                                            appState.openPlayer(target, ep, eps)
                                        } else {
                                            appState.push(DesktopRoute.Detail(target))
                                        }
                                    } else {
                                        val chs = appState.db.getChapters(target.id)
                                        val ch = chs.firstOrNull { it.id == h.itemId }
                                        if (ch != null) {
                                            appState.push(DesktopRoute.Reader(target, ch, chs))
                                        } else {
                                            appState.push(DesktopRoute.Detail(target))
                                        }
                                    }
                                }
                            }

                            val progressText = if (h.mediaType == MediaType.ANIME && h.progressTotal > 0) {
                                "${formatDuration(h.progressCurrent)} / ${formatDuration(h.progressTotal)}"
                            } else if (h.mediaType == MediaType.MANGA) {
                                if (h.completed) {
                                    strings.getOrDefault("completed", "Completed")
                                } else {
                                    strings.getOrDefault(
                                        "chapter_progress",
                                        "Page: %1\$d",
                                        (h.progressCurrent + 1).toInt(),
                                    )
                                }
                            } else {
                                if (h.completed) {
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
                                    .pointerInput(h.id) {
                                        awaitPointerEventScope {
                                            while (true) {
                                                val event = awaitPointerEvent()
                                                if (
                                                    event.type == PointerEventType.Press &&
                                                    event.buttons.isSecondaryPressed
                                                ) {
                                                    menuExpanded = true
                                                }
                                            }
                                        }
                                    }
                                    .clickable { resume() }
                                    .padding(start = 16.dp, top = 8.dp, end = 20.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                ItemCoverBook(
                                    url = displayCover,
                                    contentDescription = displayTitle,
                                    modifier = Modifier
                                        .size(width = 52.dp, height = 76.dp)
                                        .clickable { openDetail() },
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
                                            text = "${h.itemName} - ${strings.formatTime(h.lastReadAt, timeFormat = settings.timeFormat)}",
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
                                    onClick = resume,
                                    modifier = Modifier.size(36.dp),
                                ) {
                                    Icon(
                                        imageVector = if (h.mediaType == MediaType.ANIME) {
                                            Icons.Default.PlayArrow
                                        } else {
                                            Icons.AutoMirrored.Filled.MenuBook
                                        },
                                        contentDescription = tr("desktop_resume"),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                if (entry != null && !entry.favorite) {
                                    IconButton(
                                        onClick = {
                                            appState.db.setFavorite(entry.id, true)
                                            val inLib = strings.getOrDefault("in_library", "In library")
                                            appState.showMessage("${entry.effectiveTitle} · $inLib")
                                        },
                                    ) {
                                        Icon(
                                            Icons.Default.FavoriteBorder,
                                            contentDescription = stringRes("add_to_library", "Add to library"),
                                            tint = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                                IconButton(onClick = { deleteTarget = h }) {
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
                                                    if (h.mediaType == MediaType.ANIME) {
                                                        Icons.Default.PlayArrow
                                                    } else {
                                                        Icons.AutoMirrored.Filled.MenuBook
                                                    },
                                                    contentDescription = null,
                                                )
                                            },
                                            onClick = {
                                                menuExpanded = false
                                                resume()
                                            },
                                        )
                                        DropdownMenuItem(
                                            text = { Text(stringRes("action_open_in_browser", "Open")) },
                                            leadingIcon = {
                                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null)
                                            },
                                            onClick = {
                                                menuExpanded = false
                                                openDetail()
                                            },
                                        )
                                        if (entry != null && !entry.favorite) {
                                            DropdownMenuItem(
                                                text = { Text(stringRes("add_to_library", "Add to library")) },
                                                leadingIcon = {
                                                    Icon(Icons.Default.FavoriteBorder, contentDescription = null)
                                                },
                                                onClick = {
                                                    menuExpanded = false
                                                    appState.db.setFavorite(entry.id, true)
                                                    val inLib = strings.getOrDefault("in_library", "In library")
                                                    appState.showMessage("${entry.effectiveTitle} · $inLib")
                                                },
                                            )
                                        }
                                        HorizontalDivider()
                                        DropdownMenuItem(
                                            text = { Text(stringRes("action_delete", "Delete")) },
                                            leadingIcon = {
                                                Icon(Icons.Default.Delete, contentDescription = null)
                                            },
                                            onClick = {
                                                menuExpanded = false
                                                appState.db.deleteHistoryItem(h.id)
                                                appState.showMessage(strings.getOrDefault("action_delete", "Delete"))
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
                                                allHistory
                                                    .filter { it.entryId == h.entryId }
                                                    .forEach { appState.db.deleteHistoryItem(it.id) }
                                                appState.showMessage(
                                                    "$displayTitle · ${strings.getOrDefault("action_delete", "Delete")}",
                                                )
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                DesktopVerticalScrollbar(listState)
            }
        }
    }

    val pendingDelete = deleteTarget
    if (pendingDelete != null) {
        val displayTitle = entriesMap[pendingDelete.entryId]?.effectiveTitle ?: pendingDelete.entryTitle
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text(stringRes("action_remove", "Remove")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringRes(
                            "dialog_with_checkbox_remove_description",
                            "Remove \"%s\" from history?",
                            displayTitle,
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        text = "$displayTitle · ${pendingDelete.itemName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(4.dp))
                    OutlinedButton(
                        onClick = {
                            appState.db.deleteHistoryItem(pendingDelete.id)
                            deleteTarget = null
                            appState.showMessage(strings.getOrDefault("action_delete", "Delete"))
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringRes("action_delete", "Delete"))
                    }
                    Button(
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        onClick = {
                            allHistory
                                .filter { it.entryId == pendingDelete.entryId }
                                .forEach { appState.db.deleteHistoryItem(it.id) }
                            deleteTarget = null
                            appState.showMessage(
                                "$displayTitle · ${strings.getOrDefault("action_delete", "Delete")}",
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(tr("desktop_delete_series_history"))
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text(stringRes("action_cancel", "Cancel")) }
            },
        )
    }

    if (showClearAllDialog) {
        AlertDialog(
            onDismissRequest = { showClearAllDialog = false },
            title = { Text(stringRes("action_remove_everything", "Remove everything")) },
            text = {
                Text(stringRes("clear_history_confirmation", "Are you sure? All history will be lost."))
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        appState.db.clearHistory()
                        showClearAllDialog = false
                        appState.showMessage(strings.getOrDefault("desktop_clear", "Clear"))
                    },
                ) { Text(stringRes("action_ok", "OK")) }
            },
            dismissButton = {
                TextButton(onClick = { showClearAllDialog = false }) { Text(stringRes("action_cancel", "Cancel")) }
            },
        )
    }
}

private fun groupHistoryByDay(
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
