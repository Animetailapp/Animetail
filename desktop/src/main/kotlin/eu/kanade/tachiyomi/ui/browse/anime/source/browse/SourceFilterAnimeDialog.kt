package eu.kanade.tachiyomi.ui.browse.anime.source.browse

import androidx.compose.runtime.Composable
import com.animetail.desktop.ui.components.SourceFilterDialog
import eu.kanade.tachiyomi.animesource.model.AnimeFilterList

@Composable
fun SourceFilterAnimeDialog(
    sourceName: String,
    filters: AnimeFilterList,
    onApply: (AnimeFilterList) -> Unit,
    onSaveToFeed: ((String) -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    SourceFilterDialog(
        sourceName = sourceName,
        animeFilters = filters,
        mangaFilters = null,
        onApplyAnime = onApply,
        onApplyManga = {},
        onSaveToFeed = onSaveToFeed,
        onDismiss = onDismiss,
    )
}
