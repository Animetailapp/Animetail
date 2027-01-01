package eu.kanade.presentation.more.settings.screen.player.custombutton.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.animetail.desktop.i18n.stringRes
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.FloatingActionAddButton
import eu.kanade.presentation.more.settings.screen.player.custombutton.CustomButtonEntry
import eu.kanade.presentation.more.settings.screen.player.custombutton.CustomButtonScreenState
import tachiyomi.presentation.core.components.ScrollbarLazyColumn
import tachiyomi.presentation.core.screens.EmptyScreen
import tachiyomi.presentation.core.screens.LoadingScreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomButtonScreen(
    state: CustomButtonScreenState,
    onClickCreate: () -> Unit,
    onClickFavorite: (CustomButtonEntry) -> Unit,
    onClickEdit: (CustomButtonEntry) -> Unit,
    onClickDelete: (CustomButtonEntry) -> Unit,
    navigateUp: () -> Unit,
) {
    Scaffold(
        topBar = {
            AppBar(
                title = stringRes("pref_player_custom_button", "Custom buttons"),
                navigateUp = navigateUp,
            )
        },
        floatingActionButton = {
            FloatingActionAddButton(onClick = onClickCreate)
        },
    ) { contentPadding ->
        when (state) {
            CustomButtonScreenState.Loading -> LoadingScreen(modifier = Modifier.padding(contentPadding))

            is CustomButtonScreenState.Success -> {
                if (state.customButtons.isEmpty()) {
                    EmptyScreen(
                        message = stringRes("no_results_found", "No custom buttons configured"),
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
                        items(state.customButtons, key = { it.id }) { btn ->
                            CustomButtonListItem(
                                customButton = btn,
                                onToggleFavorite = { onClickFavorite(btn) },
                                onEdit = { onClickEdit(btn) },
                                onDelete = { onClickDelete(btn) },
                            )
                        }
                    }
                }
            }
        }
    }
}
