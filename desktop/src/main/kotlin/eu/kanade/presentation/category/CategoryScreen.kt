package eu.kanade.presentation.category

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Deselect
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadForOffline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Numbers
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SortByAlpha
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Stream
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.VerticalAlignTop
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.LocalLibrary
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.animetail.desktop.data.CategoryItem
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.data.MediaStatus
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.download.DownloadStatus
import com.animetail.desktop.download.DownloadTask
import com.animetail.desktop.download.DownloadedTitleSummary
import com.animetail.desktop.extensions.MigrationCandidate
import com.animetail.desktop.extensions.MigrationFlags
import com.animetail.desktop.i18n.LocalStrings
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.player.TorrentServerConfig
import com.animetail.desktop.player.TorrentStreamService
import com.animetail.desktop.ui.DesktopAppState
import com.animetail.desktop.ui.DesktopRoute
import com.animetail.desktop.ui.components.DesktopVerticalScrollbar
import com.animetail.desktop.ui.components.EmptyState
import com.animetail.desktop.ui.components.ItemCoverBook
import com.animetail.desktop.ui.components.LogoHeader
import com.animetail.desktop.ui.components.SwitchPreferenceWidget
import com.animetail.desktop.ui.components.TextPreferenceWidget
import com.animetail.desktop.ui.components.formatRelativeDateTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.util.Locale

import eu.kanade.presentation.more.ToolTopBar
import eu.kanade.presentation.more.formatBytes
import eu.kanade.presentation.category.components.CategoryCreateDialog
import eu.kanade.presentation.category.components.CategoryDeleteDialog
import eu.kanade.presentation.category.components.CategoryFloatingActionButton
import eu.kanade.presentation.category.components.CategoryListItem
import eu.kanade.presentation.category.components.CategoryRenameDialog
import eu.kanade.presentation.more.formatWatchDuration
import eu.kanade.presentation.more.computeFolderBytes
import eu.kanade.presentation.more.copyTextToClipboard
import tachiyomi.presentation.core.components.material.TabText
import tachiyomi.presentation.core.util.shouldExpandFAB

@Composable
fun CategoriesManagerScreen(
    appState: DesktopAppState,
    initialType: MediaType = MediaType.ANIME,
    embedded: Boolean = false,
) {
    var activeType by remember(initialType) { mutableStateOf(initialType) }
    val dbVersion by appState.sqlDelight.changes.collectAsState()
    var showCreateDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<CategoryItem?>(null) }
    var deleteTarget by remember { mutableStateOf<CategoryItem?>(null) }
    val listState = rememberLazyListState()

    val categories = remember(dbVersion, activeType) {
        appState.sqlDelight.getCategories(activeType)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (!embedded) {
            ToolTopBar(
                title = stringRes("categories", "Categories"),
                onBack = { appState.pop() },
                actions = {
                    FilledTonalButton(onClick = { showCreateDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringRes("action_add", "Add"))
                    }
                },
            )
            PrimaryTabRow(selectedTabIndex = if (activeType == MediaType.ANIME) 0 else 1) {
                Tab(
                    selected = activeType == MediaType.ANIME,
                    onClick = { activeType = MediaType.ANIME },
                    text = {
                        TabText(
                            text = stringRes("label_anime", "Anime"),
                            badgeCount = if (activeType == MediaType.ANIME) categories.size else null,
                        )
                    },
                )
                Tab(
                    selected = activeType == MediaType.MANGA,
                    onClick = { activeType = MediaType.MANGA },
                    text = {
                        TabText(
                            text = stringRes("label_manga", "Manga"),
                            badgeCount = if (activeType == MediaType.MANGA) categories.size else null,
                        )
                    },
                )
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (categories.isEmpty()) {
                EmptyState(
                    icon = Icons.AutoMirrored.Filled.Label,
                    title = stringRes("information_empty_category", "No categories"),
                    subtitle = stringRes("action_add_category", "Add category"),
                )
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 24.dp, top = 24.dp, end = 24.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    itemsIndexed(categories, key = { _, cat -> cat.id }) { index, category ->
                        CategoryListItem(
                            category = category,
                            canMoveUp = index > 0,
                            canMoveDown = index < categories.lastIndex,
                            onMoveUp = { swapCategoryOrder(appState, categories, index, index - 1) },
                            onMoveDown = { swapCategoryOrder(appState, categories, index, index + 1) },
                            onToggleHidden = {
                                appState.sqlDelight.setCategoryHiddenById(activeType, category.id, !category.hidden)
                            },
                            onRename = { renameTarget = category },
                            onDelete = {
                                if (!category.isSystemCategory) {
                                    deleteTarget = category
                                }
                            },
                        )
                    }
                }
                DesktopVerticalScrollbar(listState)
            }
            CategoryFloatingActionButton(
                onCreate = { showCreateDialog = true },
                expanded = listState.shouldExpandFAB(),
                modifier = Modifier.align(Alignment.BottomEnd).padding(24.dp),
            )
        }
    }

    if (showCreateDialog) {
        CategoryCreateDialog(
            onDismissRequest = { showCreateDialog = false },
            onCreate = { name ->
                appState.sqlDelight.upsertCategory(activeType, name, order = categories.size.toLong())
            },
        )
    }

    renameTarget?.let { cat ->
        CategoryRenameDialog(
            currentName = cat.name,
            onDismissRequest = { renameTarget = null },
            onRename = { newName ->
                appState.sqlDelight.renameCategoryById(activeType, cat.id, newName)
            },
        )
    }

    deleteTarget?.let { cat ->
        CategoryDeleteDialog(
            categoryName = cat.name,
            onDismissRequest = { deleteTarget = null },
            onDelete = {
                appState.sqlDelight.deleteCategoryById(activeType, cat.id)
            },
        )
    }
}

@Composable
internal fun CategoryNameDialog(
    title: String,
    initialName: String,
    confirmLabel: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringRes("name", "Name")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringRes("action_cancel", "Cancel")) }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = { onConfirm(name.trim()) },
            ) {
                Text(confirmLabel, fontWeight = FontWeight.Bold)
            }
        },
    )
}

internal fun swapCategoryOrder(
    appState: DesktopAppState,
    categories: List<CategoryItem>,
    fromIndex: Int,
    toIndex: Int,
) {
    val reordered = categories.toMutableList()
    val item = reordered.removeAt(fromIndex)
    reordered.add(toIndex, item)
    val mediaType = reordered.firstOrNull()?.mediaType ?: return
    appState.sqlDelight.updateCategoryOrders(mediaType, reordered.map { it.id })
}
