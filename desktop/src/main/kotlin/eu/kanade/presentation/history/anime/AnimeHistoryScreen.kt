package eu.kanade.presentation.history.anime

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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.animetail.desktop.data.getChapterItems
import com.animetail.desktop.data.getEpisodeItems
import com.animetail.desktop.data.setFavoriteByEntry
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
import eu.kanade.presentation.history.HistoryDeleteAllDialog
import eu.kanade.presentation.history.HistoryDeleteDialog
import eu.kanade.presentation.history.anime.components.AnimeHistoryItem
import eu.kanade.presentation.history.manga.components.MangaHistoryItem
import eu.kanade.presentation.history.manga.MangaHistoryRow
import eu.kanade.presentation.library.anime.SecretCategoryLock
import java.util.Calendar
import java.util.Locale

@Composable
fun HistoryScreen(appState: DesktopAppState) {
    val strings = LocalStrings.current
    val dbVersion by appState.sqlDelight.changes.collectAsState()
    val settings by appState.settingsStore.settings.collectAsState()
    var activeType by remember { mutableStateOf(MediaType.ANIME) }
    var searchQuery by remember { mutableStateOf("") }
    var deleteTarget by remember { mutableStateOf<HistoryItem?>(null) }
    var showClearAllDialog by remember { mutableStateOf(false) }

    val allHistory = remember(dbVersion) { appState.sqlDelight.getHistory(limit = 500, extrasStore = appState.extrasStore) }
    val secretUnlocked by SecretCategoryLock.unlocked.collectAsState()
    val secretCategoryIds = remember(dbVersion, activeType) {
        runCatching { appState.sqlDelight.getSecretCategoryIds(activeType) }.getOrDefault(emptySet())
    }
    LaunchedEffect(Unit) {
        SecretCategoryLock.onHomeTabShown("HISTORY")
    }
    val entriesMap = remember(dbVersion, allHistory) {
        allHistory.map { it.mediaType to it.entryId }.distinct().mapNotNull { (type, id) ->
            appState.sqlDelight.getEntryById(id, type, appState.extrasStore)?.let { (type to id) to it }
        }.toMap()
    }

    val filtered = remember(allHistory, entriesMap, activeType, searchQuery, secretUnlocked, secretCategoryIds) {
        val q = searchQuery.trim().lowercase(Locale.ROOT)
        allHistory.filter { h ->
            if (h.mediaType != activeType) return@filter false
            val entry = entriesMap[h.mediaType to h.entryId]
            if (!secretUnlocked && entry != null && SecretCategoryLock.isEntryLocked(entry, secretCategoryIds)) {
                return@filter false
            }
            if (q.isEmpty()) return@filter true
            val title = entry?.effectiveTitle ?: h.entryTitle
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
                            val entry = entriesMap[h.mediaType to h.entryId]
                            val displayTitle = entry?.effectiveTitle ?: h.entryTitle
                            val displayCover = entry?.effectiveCoverUrl ?: h.thumbnailUrl
                            val openDetail: () -> Unit = {
                                val target = entry ?: appState.sqlDelight.getEntryById(h.entryId, h.mediaType, appState.extrasStore)
                                if (target != null) appState.push(DesktopRoute.Detail(target))
                            }
                            val resume: () -> Unit = {
                                val target = entry ?: appState.sqlDelight.getEntryById(h.entryId, h.mediaType, appState.extrasStore)
                                if (target != null) {
                                    if (h.mediaType == MediaType.ANIME) {
                                        val eps = appState.sqlDelight.getEpisodeItems(target.id)
                                        val ep = eps.firstOrNull { it.id == h.itemId }
                                        if (ep != null) {
                                            appState.openPlayer(target, ep, eps)
                                        } else {
                                            appState.push(DesktopRoute.Detail(target))
                                        }
                                    } else {
                                        val chs = appState.sqlDelight.getChapterItems(target.id)
                                        val ch = chs.firstOrNull { it.id == h.itemId }
                                        if (ch != null) {
                                            appState.push(DesktopRoute.Reader(target, ch, chs))
                                        } else {
                                            appState.push(DesktopRoute.Detail(target))
                                        }
                                    }
                                }
                            }
                            val addToLibrary: () -> Unit = {
                                if (entry != null) {
                                    appState.sqlDelight.setFavoriteByEntry(entry, true)
                                    val inLib = strings.getOrDefault("in_library", "In library")
                                    appState.showMessage("${entry.effectiveTitle} · $inLib")
                                }
                            }
                            val deleteSingle: () -> Unit = {
                                appState.sqlDelight.resetHistoryById(h.mediaType, h.id)
                                appState.showMessage(strings.getOrDefault("action_delete", "Delete"))
                            }
                            val deleteSeries: () -> Unit = {
                                allHistory
                                    .filter { it.mediaType == h.mediaType && it.entryId == h.entryId }
                                    .forEach { appState.sqlDelight.resetHistoryById(it.mediaType, it.id) }
                                appState.showMessage("$displayTitle · ${strings.getOrDefault("action_delete", "Delete")}")
                            }

                            if (h.mediaType == MediaType.ANIME) {
                                AnimeHistoryItem(
                                    item = h,
                                    displayTitle = displayTitle,
                                    displayCover = displayCover,
                                    showAddToLibrary = entry != null && !entry.favorite,
                                    timeFormat = settings.timeFormat,
                                    onResume = resume,
                                    onOpenDetail = openDetail,
                                    onAddToLibrary = addToLibrary,
                                    onDeleteClick = { deleteTarget = h },
                                    onDeleteSingleImmediate = deleteSingle,
                                    onDeleteSeriesImmediate = deleteSeries,
                                )
                            } else {
                                MangaHistoryItem(
                                    item = h,
                                    displayTitle = displayTitle,
                                    displayCover = displayCover,
                                    showAddToLibrary = entry != null && !entry.favorite,
                                    timeFormat = settings.timeFormat,
                                    onResume = resume,
                                    onOpenDetail = openDetail,
                                    onAddToLibrary = addToLibrary,
                                    onDeleteClick = { deleteTarget = h },
                                    onDeleteSingleImmediate = deleteSingle,
                                    onDeleteSeriesImmediate = deleteSeries,
                                )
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
        val displayTitle = entriesMap[pendingDelete.mediaType to pendingDelete.entryId]?.effectiveTitle
            ?: pendingDelete.entryTitle
        HistoryDeleteDialog(
            displayTitle = displayTitle,
            itemName = pendingDelete.itemName,
            isAnime = pendingDelete.mediaType == MediaType.ANIME,
            onDismissRequest = { deleteTarget = null },
            onDelete = { removeAllForEntry ->
                if (removeAllForEntry) {
                    allHistory
                        .filter { it.mediaType == pendingDelete.mediaType && it.entryId == pendingDelete.entryId }
                        .forEach { appState.sqlDelight.resetHistoryById(it.mediaType, it.id) }
                    appState.showMessage("$displayTitle · ${strings.getOrDefault("action_delete", "Delete")}")
                } else {
                    appState.sqlDelight.resetHistoryById(pendingDelete.mediaType, pendingDelete.id)
                    appState.showMessage(strings.getOrDefault("action_delete", "Delete"))
                }
            },
        )
    }

    if (showClearAllDialog) {
        HistoryDeleteAllDialog(
            onDismissRequest = { showClearAllDialog = false },
            onDeleteAll = {
                appState.sqlDelight.clearHistory()
                appState.showMessage(strings.getOrDefault("desktop_clear", "Clear"))
            },
        )
    }
}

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
