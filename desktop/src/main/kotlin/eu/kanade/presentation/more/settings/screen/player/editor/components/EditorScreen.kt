package eu.kanade.presentation.more.settings.screen.player.editor.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.animetail.desktop.i18n.stringRes
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.FloatingActionAddButton
import eu.kanade.presentation.more.settings.screen.player.editor.PlayerEditorFileItem
import eu.kanade.presentation.more.settings.screen.player.editor.PlayerEditorScreenState
import tachiyomi.presentation.core.components.ScrollbarLazyColumn
import tachiyomi.presentation.core.screens.EmptyScreen
import tachiyomi.presentation.core.screens.LoadingScreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(
    state: PlayerEditorScreenState,
    onSelectType: (EditorFileType) -> Unit,
    onClickCreate: () -> Unit,
    onClickFile: (PlayerEditorFileItem) -> Unit,
    onClickDelete: (PlayerEditorFileItem) -> Unit,
    navigateUp: () -> Unit,
) {
    Scaffold(
        topBar = {
            AppBar(
                title = stringRes("pref_player_editor", "Script editor"),
                navigateUp = navigateUp,
                actions = {
                    if (state is PlayerEditorScreenState.Success) {
                        EditorTypeDropdown(
                            selectedType = state.selectedType,
                            onTypeSelected = onSelectType,
                        )
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionAddButton(onClick = onClickCreate)
        },
    ) { contentPadding ->
        when (state) {
            PlayerEditorScreenState.Loading -> LoadingScreen(modifier = Modifier.padding(contentPadding))

            is PlayerEditorScreenState.Success -> {
                val filtered = state.files.filter { it.type == state.selectedType }
                if (filtered.isEmpty()) {
                    EmptyScreen(
                        message = stringRes("no_results_found", "No config files found"),
                        modifier = Modifier.padding(contentPadding),
                    )
                } else {
                    ScrollbarLazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            top = contentPadding.calculateTopPadding() + 8.dp,
                            bottom = contentPadding.calculateBottomPadding() + 80.dp,
                            start = 16.dp,
                            end = 16.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(filtered, key = { it.file.absolutePath }) { item ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onClickFile(item) },
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.file.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${item.file.length()} B",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    IconButton(onClick = { onClickDelete(item) }) {
                                        Icon(
                                            imageVector = Icons.Outlined.Delete,
                                            contentDescription = stringRes("action_delete", "Delete"),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
