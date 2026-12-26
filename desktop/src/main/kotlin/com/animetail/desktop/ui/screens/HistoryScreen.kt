package com.animetail.desktop.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.VisibilityOff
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.animetail.desktop.data.HistoryItem
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.i18n.LocalStrings
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.ui.DesktopAppState
import com.animetail.desktop.ui.DesktopRoute
import com.animetail.desktop.ui.components.DesktopVerticalScrollbar
import com.animetail.desktop.ui.components.EmptyState
import com.animetail.desktop.ui.components.ListGroupHeader
import com.animetail.desktop.ui.components.SearchTopAppBar
import eu.kanade.presentation.history.HistoryDeleteAllDialog
import eu.kanade.presentation.history.HistoryDeleteDialog
import eu.kanade.presentation.history.anime.AnimeHistoryRow
import eu.kanade.presentation.history.anime.groupHistoryByDay
import eu.kanade.presentation.history.manga.MangaHistoryRow
import java.util.Locale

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
    val secretUnlocked by SecretCategoryLock.unlocked.collectAsState()
    val secretCategoryIds = remember(dbVersion) {
        runCatching { appState.db.getSecretCategoryIds() }.getOrDefault(emptySet())
    }
    LaunchedEffect(Unit) {
        SecretCategoryLock.onHomeTabShown("HISTORY")
    }
    val entriesMap = remember(dbVersion, allHistory) {
        allHistory.map { it.entryId }.distinct().mapNotNull { id ->
            appState.db.getEntryById(id)?.let { id to it }
        }.toMap()
    }

    val filtered = remember(allHistory, entriesMap, activeType, searchQuery, secretUnlocked, secretCategoryIds) {
        val q = searchQuery.trim().lowercase(Locale.ROOT)
        allHistory.filter { h ->
            if (h.mediaType != activeType) return@filter false
            val entry = entriesMap[h.entryId]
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
                            val entry = entriesMap[h.entryId]
                            val displayTitle = entry?.effectiveTitle ?: h.entryTitle
                            val displayCover = entry?.effectiveCoverUrl ?: h.thumbnailUrl
                            val openDetail: () -> Unit = {
                                val target = entry ?: appState.db.getEntryById(h.entryId)
                                if (target != null) appState.push(DesktopRoute.Detail(target))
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
                            val addToLibrary: () -> Unit = {
                                if (entry != null) {
                                    appState.db.setFavorite(entry.id, true)
                                    val inLib = strings.getOrDefault("in_library", "In library")
                                    appState.showMessage("${entry.effectiveTitle} · $inLib")
                                }
                            }
                            val deleteSingle: () -> Unit = {
                                appState.db.deleteHistoryItem(h.id)
                                appState.showMessage(strings.getOrDefault("action_delete", "Delete"))
                            }
                            val deleteSeries: () -> Unit = {
                                allHistory
                                    .filter { it.entryId == h.entryId }
                                    .forEach { appState.db.deleteHistoryItem(it.id) }
                                appState.showMessage("$displayTitle · ${strings.getOrDefault("action_delete", "Delete")}")
                            }

                            if (h.mediaType == MediaType.ANIME) {
                                AnimeHistoryRow(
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
                                MangaHistoryRow(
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
        val displayTitle = entriesMap[pendingDelete.entryId]?.effectiveTitle ?: pendingDelete.entryTitle
        HistoryDeleteDialog(
            displayTitle = displayTitle,
            itemName = pendingDelete.itemName,
            isAnime = pendingDelete.mediaType == MediaType.ANIME,
            onDismissRequest = { deleteTarget = null },
            onDelete = { removeAllForEntry ->
                if (removeAllForEntry) {
                    allHistory
                        .filter { it.entryId == pendingDelete.entryId }
                        .forEach { appState.db.deleteHistoryItem(it.id) }
                    appState.showMessage("$displayTitle · ${strings.getOrDefault("action_delete", "Delete")}")
                } else {
                    appState.db.deleteHistoryItem(pendingDelete.id)
                    appState.showMessage(strings.getOrDefault("action_delete", "Delete"))
                }
            },
        )
    }

    if (showClearAllDialog) {
        HistoryDeleteAllDialog(
            onDismissRequest = { showClearAllDialog = false },
            onDeleteAll = {
                appState.db.clearHistory()
                appState.showMessage(strings.getOrDefault("desktop_clear", "Clear"))
            },
        )
    }
}
