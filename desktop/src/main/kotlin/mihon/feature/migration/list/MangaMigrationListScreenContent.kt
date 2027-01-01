package mihon.feature.migration.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.i18n.stringRes
import mihon.feature.migration.list.models.MigratingManga
import tachiyomi.presentation.core.components.ScrollbarLazyColumn
import tachiyomi.presentation.core.screens.EmptyScreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MangaMigrationListScreenContent(
    items: List<MigratingManga>,
    migrationComplete: Boolean,
    finishedCount: Int,
    onItemClick: (MediaEntry) -> Unit,
    onSearchManually: (MigratingManga) -> Unit,
    onSkip: (Long) -> Unit,
    onMigrate: (Long) -> Unit,
    onCopy: (Long) -> Unit,
    onMigrateAll: () -> Unit,
    onCopyAll: () -> Unit,
    onNavigateUp: () -> Unit,
) {
    val title = if (items.isNotEmpty() && !migrationComplete) {
        stringRes("migrationListScreenTitleWithProgress", "Migration (%1\$d/%2\$d)")
            .format(finishedCount, items.size)
    } else {
        stringRes("migrationListScreenTitle", "Migration")
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = title) },
                navigationIcon = {
                    IconButton(onClick = onNavigateUp) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringRes("action_cancel", "Cancel"),
                        )
                    }
                },
                actions = {
                    IconButton(
                        enabled = migrationComplete && items.isNotEmpty(),
                        onClick = onCopyAll,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = stringRes("migrationListScreen.copyActionLabel", "Copy"),
                        )
                    }
                    IconButton(
                        enabled = migrationComplete && items.isNotEmpty(),
                        onClick = onMigrateAll,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DoneAll,
                            contentDescription = stringRes("migrationListScreen.migrateActionLabel", "Migrate"),
                        )
                    }
                },
            )
        },
    ) { contentPadding ->
        if (items.isEmpty()) {
            EmptyScreen(
                message = stringRes("no_results_found", "No results found"),
                modifier = Modifier.padding(contentPadding),
            )
        } else {
            ScrollbarLazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = contentPadding.calculateTopPadding() + 8.dp,
                    bottom = contentPadding.calculateBottomPadding() + 16.dp,
                    start = 16.dp,
                    end = 16.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(items, key = { it.manga.id }) { item ->
                    MangaMigrationListRow(
                        item = item,
                        onItemClick = onItemClick,
                        onSearchManually = { onSearchManually(item) },
                        onSkip = { onSkip(item.manga.id) },
                        onMigrate = { onMigrate(item.manga.id) },
                        onCopy = { onCopy(item.manga.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun MangaMigrationListRow(
    item: MigratingManga,
    onItemClick: (MediaEntry) -> Unit,
    onSearchManually: () -> Unit,
    onSkip: () -> Unit,
    onMigrate: () -> Unit,
    onCopy: () -> Unit,
) {
    val searchResult by item.searchResult.collectAsState()
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(14.dp),
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            MigrationEntryThumbnail(
                entry = item.manga,
                sourceName = item.source,
                count = item.chapterCount,
                latest = item.latestChapter,
                onClick = { onItemClick(item.manga) },
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                when (val result = searchResult) {
                    MigratingManga.SearchResult.Searching -> {
                        CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.5.dp)
                    }

                    MigratingManga.SearchResult.NotFound -> {
                        Text(
                            text = stringRes("migrationListScreen.noMatchFoundText", "No alternatives found"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    is MigratingManga.SearchResult.Success -> {
                        MigrationEntryThumbnail(
                            entry = result.manga,
                            sourceName = result.source,
                            count = result.chapterCount,
                            latest = result.latestChapter,
                            onClick = { onItemClick(result.manga) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(
                        imageVector = Icons.Outlined.MoreVert,
                        contentDescription = stringRes("label_more", "More"),
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                ) {
                    DropdownMenuItem(
                        text = { Text(stringRes("migrationListScreen.searchManuallyActionLabel", "Search manually")) },
                        onClick = {
                            menuExpanded = false
                            onSearchManually()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringRes("migrationListScreen.skipActionLabel", "Don't migrate")) },
                        leadingIcon = { Icon(Icons.Outlined.Close, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onSkip()
                        },
                    )
                    if (searchResult is MigratingManga.SearchResult.Success) {
                        DropdownMenuItem(
                            text = { Text(stringRes("migrationListScreen.migrateNowActionLabel", "Migrate now")) },
                            onClick = {
                                menuExpanded = false
                                onMigrate()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringRes("migrationListScreen.copyNowActionLabel", "Copy now")) },
                            onClick = {
                                menuExpanded = false
                                onCopy()
                            },
                        )
                    }
                }
            }
        }
    }
}
