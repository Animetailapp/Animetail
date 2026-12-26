package eu.kanade.presentation.library.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.animetail.desktop.data.CategoryItem
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.ui.components.CountPill

/**
 * Desktop counterpart of Android `LibraryTabs.kt` rendering scrollable category tabs with optional counts & lock icons.
 */
@Composable
fun LibraryTabs(
    categories: List<CategoryItem>,
    entries: List<MediaEntry>,
    selectedCategoryId: Long?,
    showCategoryCounts: Boolean,
    secretCategoryIds: Set<Long> = emptySet(),
    onSelectCategory: (Long?) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (categories.isEmpty()) return
    val selectedTabIndex = if (selectedCategoryId == null) {
        0
    } else {
        val idx = categories.indexOfFirst { it.id == selectedCategoryId }
        if (idx >= 0) idx + 1 else 0
    }
    PrimaryScrollableTabRow(
        selectedTabIndex = selectedTabIndex,
        edgePadding = 0.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Tab(
            selected = selectedCategoryId == null,
            onClick = { onSelectCategory(null) },
            text = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(stringRes("all", "All"), maxLines = 1)
                    if (showCategoryCounts) {
                        CountPill(text = entries.size.toString(), fontSize = 10.sp)
                    }
                }
            },
        )
        categories.forEach { cat ->
            val count = entries.count { cat.id in it.categoryIds }
            Tab(
                selected = selectedCategoryId == cat.id,
                onClick = {
                    onSelectCategory(if (selectedCategoryId == cat.id) null else cat.id)
                },
                text = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (cat.hidden || cat.id in secretCategoryIds) {
                            Icon(
                                Icons.Default.Lock,
                                contentDescription = null,
                                modifier = Modifier.size(13.dp),
                            )
                        }
                        Text(cat.name, maxLines = 1)
                        if (showCategoryCounts) {
                            CountPill(text = count.toString(), fontSize = 10.sp)
                        }
                    }
                },
            )
        }
    }
}
