package mihon.feature.migration.list

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.animetail.desktop.data.MediaEntry
import mihon.feature.migration.list.components.MigrationEntryDialog
import mihon.feature.migration.list.components.MigrationExitDialog
import mihon.feature.migration.list.components.MigrationProgressDialog
import mihon.feature.migration.list.models.MigratingManga

@Composable
fun MangaMigrationListScreen(
    viewModel: MangaMigrationListViewModel,
    onItemClick: (MediaEntry) -> Unit,
    onSearchManually: (MigratingManga) -> Unit,
    onExit: () -> Unit,
) {
    val state by viewModel.state.collectAsState()
    var showExitDialog by remember { mutableStateOf(false) }
    var pendingBatchCopy by remember { mutableStateOf<Boolean?>(null) }

    MangaMigrationListScreenContent(
        items = state.items,
        migrationComplete = state.isMigrationComplete,
        finishedCount = state.finishedCount,
        onItemClick = onItemClick,
        onSearchManually = onSearchManually,
        onSkip = viewModel::skipEntry,
        onMigrate = { id -> viewModel.migrateSingle(id, copy = false) },
        onCopy = { id -> viewModel.migrateSingle(id, copy = true) },
        onMigrateAll = { pendingBatchCopy = false },
        onCopyAll = { pendingBatchCopy = true },
        onNavigateUp = {
            if (state.isMigrationComplete || state.items.isEmpty()) {
                onExit()
            } else {
                showExitDialog = true
            }
        },
    )

    val batchCopy = pendingBatchCopy
    if (batchCopy != null) {
        val matchedCount = state.items.count { it.searchResult.value is MigratingManga.SearchResult.Success }
        val skippedCount = (state.items.size - matchedCount).coerceAtLeast(0)
        MigrationEntryDialog(
            onDismissRequest = { pendingBatchCopy = null },
            copy = batchCopy,
            totalCount = matchedCount,
            skippedCount = skippedCount,
            onMigrate = {
                pendingBatchCopy = null
                viewModel.migrateAll(copy = batchCopy)
            },
        )
    }

    if (showExitDialog) {
        MigrationExitDialog(
            onDismissRequest = { showExitDialog = false },
            exitMigration = {
                showExitDialog = false
                viewModel.dispose()
                onExit()
            },
        )
    }

    if (state.isMigrating) {
        MigrationProgressDialog(
            progress = state.migrationProgress,
            exitMigration = {
                viewModel.dispose()
                onExit()
            },
        )
    }
}
