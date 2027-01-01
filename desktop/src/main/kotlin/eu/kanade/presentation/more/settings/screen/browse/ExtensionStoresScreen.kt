package eu.kanade.presentation.more.settings.screen.browse

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import eu.kanade.presentation.more.settings.screen.browse.components.ExtensionStoreCreateDialog
import eu.kanade.presentation.more.settings.screen.browse.components.ExtensionStoreDeleteDialog
import eu.kanade.presentation.more.settings.screen.browse.components.ExtensionStoresScreen as ExtensionStoresContentScreen

@Composable
fun ExtensionStoresScreen(
    viewModel: ExtensionStoresViewModel,
    onOpenWebsite: (ExtensionStoreEntry) -> Unit,
    navigateUp: () -> Unit,
) {
    val state by viewModel.state.collectAsState()

    ExtensionStoresContentScreen(
        state = state,
        onClickCreate = { viewModel.showDialog(ExtensionStoreDialog.Create) },
        onOpenWebsite = onOpenWebsite,
        onClickDelete = { store -> viewModel.showDialog(ExtensionStoreDialog.Delete(store)) },
        navigateUp = navigateUp,
    )

    val successState = state as? ExtensionStoresScreenState.Success
    val dialog = successState?.dialog
    when (dialog) {
        ExtensionStoreDialog.Create -> {
            ExtensionStoreCreateDialog(
                onDismissRequest = viewModel::dismissDialog,
                onCreate = { url -> viewModel.addStore(url) },
                storeIndexUrls = successState.stores.map { it.baseUrl }.toSet(),
            )
        }

        is ExtensionStoreDialog.Delete -> {
            ExtensionStoreDeleteDialog(
                store = dialog.store,
                onDismissRequest = viewModel::dismissDialog,
                onDelete = { viewModel.deleteStore(dialog.store.baseUrl) },
            )
        }

        null -> Unit
    }
}
