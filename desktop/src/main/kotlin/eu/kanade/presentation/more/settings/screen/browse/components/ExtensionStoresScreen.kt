package eu.kanade.presentation.more.settings.screen.browse.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.animetail.desktop.i18n.stringRes
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.FloatingActionAddButton
import eu.kanade.presentation.more.settings.screen.browse.ExtensionStoreEntry
import eu.kanade.presentation.more.settings.screen.browse.ExtensionStoresScreenState
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Refresh
import tachiyomi.presentation.core.screens.EmptyScreen
import tachiyomi.presentation.core.screens.LoadingScreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExtensionStoresScreen(
    state: ExtensionStoresScreenState,
    onClickCreate: () -> Unit,
    onOpenWebsite: (ExtensionStoreEntry) -> Unit,
    onClickDelete: (ExtensionStoreEntry) -> Unit,
    navigateUp: () -> Unit,
    onClickRefresh: (() -> Unit)? = null,
) {
    Scaffold(
        topBar = {
            AppBar(
                title = stringRes("extensionStores", "Extension stores"),
                navigateUp = navigateUp,
                actions = {
                    if (onClickRefresh != null) {
                        IconButton(onClick = onClickRefresh) {
                            Icon(
                                imageVector = MaterialSymbols.Rounded.Refresh,
                                contentDescription = stringRes("action_webview_refresh", "Refresh"),
                            )
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionAddButton(onClick = onClickCreate)
        },
    ) { contentPadding ->
        when (state) {
            ExtensionStoresScreenState.Loading -> LoadingScreen()

            is ExtensionStoresScreenState.Success -> {
                if (state.stores.isEmpty()) {
                    EmptyScreen(
                        message = stringRes(
                            "extensionStoresScreen.emptyLabel",
                            "You haven't added an extension store yet",
                        ),
                        modifier = Modifier.padding(contentPadding),
                    )
                } else {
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
}
