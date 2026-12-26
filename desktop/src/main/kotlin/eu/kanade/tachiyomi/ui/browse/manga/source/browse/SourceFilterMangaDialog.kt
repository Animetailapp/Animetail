package eu.kanade.tachiyomi.ui.browse.manga.source.browse

import androidx.compose.runtime.Composable
import com.animetail.desktop.ui.components.SourceFilterDialog
import eu.kanade.tachiyomi.source.model.FilterList

@Composable
fun SourceFilterMangaDialog(
    sourceName: String,
    filters: FilterList,
    onApply: (FilterList) -> Unit,
    onSaveToFeed: ((String) -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    SourceFilterDialog(
        sourceName = sourceName,
        animeFilters = null,
        mangaFilters = filters,
        onApplyAnime = {},
        onApplyManga = onApply,
        onSaveToFeed = onSaveToFeed,
        onDismiss = onDismiss,
    )
}
