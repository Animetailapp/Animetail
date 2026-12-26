package eu.kanade.presentation.more.settings.screen.browse.components

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import com.animetail.desktop.i18n.stringRes
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.FloatingActionAddButton
import eu.kanade.presentation.more.settings.screen.browse.ExtensionStoreEntry
import eu.kanade.presentation.more.settings.screen.browse.ExtensionStoresScreenState
import tachiyomi.presentation.core.screens.LoadingScreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExtensionStoresScreen(
    state: ExtensionStoresScreenState,
    onClickCreate: () -> Unit,
    onOpenWebsite: (ExtensionStoreEntry) -> Unit,
    onClickDelete: (ExtensionStoreEntry) -> Unit,
    navigateUp: () -> Unit,
) {
    Scaffold(
        topBar = {
            AppBar(
                title = stringRes("extensionStoresScreen.addStore.title", "Extension stores"),
                navigateUp = navigateUp,
            )
        },
        floatingActionButton = {
            FloatingActionAddButton(onClick = onClickCreate)
        },
    ) { contentPadding ->
        when (state) {
            ExtensionStoresScreenState.Loading -> LoadingScreen()
            is ExtensionStoresScreenState.Success -> {
                ExtensionStoresContent(
                    stores = state.stores,
                    paddingValues = contentPadding,
                    onOpenWebsite = onOpenWebsite,
                    onDeleteClick = onClickDelete,
                )
            }
        }
    }
}
