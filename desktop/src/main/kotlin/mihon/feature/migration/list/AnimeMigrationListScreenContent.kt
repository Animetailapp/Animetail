package mihon.feature.migration.list

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.i18n.stringRes
import mihon.feature.migration.list.models.MigratingAnime
import tachiyomi.presentation.core.components.ScrollbarLazyColumn
import tachiyomi.presentation.core.screens.EmptyScreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnimeMigrationListScreenContent(
    items: List<MigratingAnime>,
    migrationComplete: Boolean,
    finishedCount: Int,
    onItemClick: (MediaEntry) -> Unit,
    onSearchManually: (MigratingAnime) -> Unit,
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
                items(items, key = { it.anime.id }) { item ->
                    AnimeMigrationListRow(
                        item = item,
                        onItemClick = onItemClick,
                        onSearchManually = { onSearchManually(item) },
                        onSkip = { onSkip(item.anime.id) },
                        onMigrate = { onMigrate(item.anime.id) },
                        onCopy = { onCopy(item.anime.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun AnimeMigrationListRow(
    item: MigratingAnime,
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
                entry = item.anime,
                sourceName = item.source,
                count = item.episodeCount,
                latest = item.latestEpisode,
                onClick = { onItemClick(item.anime) },
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                when (val result = searchResult) {
                    MigratingAnime.SearchResult.Searching -> {
                        CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.5.dp)
                    }

                    MigratingAnime.SearchResult.NotFound -> {
                        Text(
                            text = stringRes("migrationListScreen.noMatchFoundText", "No alternatives found"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    is MigratingAnime.SearchResult.Success -> {
                        MigrationEntryThumbnail(
                            entry = result.anime,
                            sourceName = result.source,
                            count = result.episodeCount,
                            latest = result.latestEpisode,
                            onClick = { onItemClick(result.anime) },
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
                    if (searchResult is MigratingAnime.SearchResult.Success) {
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

@Composable
internal fun MigrationEntryThumbnail(
    entry: MediaEntry,
    sourceName: String,
    count: Int,
    latest: Double?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(48.dp)
                .height(68.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        ) {
            if (!entry.thumbnailUrl.isNullOrBlank()) {
                AsyncImage(
                    model = entry.thumbnailUrl,
                    contentDescription = entry.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entry.title,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = sourceName,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val latestText = latest?.let { num ->
                if (num % 1.0 == 0.0) num.toInt().toString() else num.toString()
            } ?: stringRes("migrationListScreen.unknownLatestChapter", "Unknown")
            Text(
                text = "$count • $latestText",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
            )
        }
    }
}
