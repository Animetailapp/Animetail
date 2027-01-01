package eu.kanade.tachiyomi.ui.storage.manga

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.animetail.desktop.i18n.stringRes
import eu.kanade.presentation.more.storage.StorageScreenContent
import eu.kanade.presentation.more.storage.StorageScreenState
import tachiyomi.presentation.core.screens.LoadingScreen

object MangaStorageTab {
    @Composable
    fun title(): String = stringRes("label_storage", "Storage")

    @Composable
    fun Content(
        viewModel: MangaStorageViewModel,
        contentPadding: PaddingValues = PaddingValues(),
    ) {
        val state by viewModel.state.collectAsState()
        when (val current = state) {
            is StorageScreenState.Success -> StorageScreenContent(
                state = current,
                isManga = true,
                contentPadding = contentPadding,
                onCategorySelected = viewModel::setSelectedCategory,
                onDelete = viewModel::delete,
            )

            StorageScreenState.Loading -> LoadingScreen()
        }
    }
}
