package eu.kanade.presentation.more.storage

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.animetail.desktop.i18n.stringRes
import tachiyomi.domain.category.model.Category
import tachiyomi.presentation.core.components.ScrollbarLazyColumn
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.screens.EmptyScreen

@Composable
fun StorageScreenContent(
    state: StorageScreenState.Success,
    isManga: Boolean,
    contentPadding: PaddingValues,
    onCategorySelected: (Category) -> Unit,
    onDelete: (Long) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
    ) {
        SelectStorageCategory(
            selectedCategory = state.selectedCategory,
            categories = state.categories,
            onCategorySelected = onCategorySelected,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = MaterialThemePadding, vertical = 8.dp),
        )
        if (state.items.isEmpty()) {
            EmptyScreen(
                message = stringRes("information_empty_library", "No downloaded items"),
                modifier = Modifier.weight(1f),
            )
        } else {
            ScrollbarLazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                item(key = "cumulative_header") {
                    CumulativeStorage(
                        items = state.items,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                    )
                    HorizontalDivider(modifier = Modifier.padding(bottom = 8.dp))
                }
                items(state.items, key = { it.id }) { item ->
                    StorageItem(
                        item = item,
                        isManga = isManga,
                        modifier = Modifier.fillMaxWidth(),
                        onDelete = onDelete,
                    )
                }
            }
        }
    }
}

private val MaterialThemePadding = 16.dp
