package eu.kanade.tachiyomi.ui.download.library

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.animetail.desktop.download.DownloadedTitleSummary
import eu.kanade.presentation.download.library.catalog.DownloadMediaTabs
import eu.kanade.presentation.download.library.catalog.DownloadedTitlesGrid
import eu.kanade.presentation.download.library.catalog.DownloadedTitlesSearchBar
import eu.kanade.presentation.download.library.components.DownloadsCastMiniPlayer

/**
 * 1:1 desktop port of Android's `DownloadedTitlesScreen`, wired to [DownloadedTitlesGrid].
 */
@Composable
fun DownloadedTitlesScreen(
    animeTitles: List<DownloadedTitleSummary>,
    mangaTitles: List<DownloadedTitleSummary>,
    sourceNameResolver: (Long) -> String,
    storagePath: String?,
    volumeTotalBytes: Long,
    volumeFreeBytes: Long,
    onOpenTitle: (Long) -> Unit,
    onOpenCastSheet: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var animeSelected by remember { mutableStateOf(true) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    val activeTitles = if (animeSelected) animeTitles else mangaTitles

    Column(modifier = modifier.fillMaxSize()) {
        DownloadedTitlesSearchBar(
            query = searchQuery,
            onQueryChange = { searchQuery = it },
        )
        DownloadMediaTabs(
            selectedTab = if (animeSelected) 0 else 1,
            animeCount = animeTitles.size,
            mangaCount = mangaTitles.size,
            onSelectTab = { index ->
                animeSelected = index == 0
                selectedIds = emptySet()
            },
        )
        DownloadedTitlesGrid(
            titles = activeTitles,
            sourceNameResolver = sourceNameResolver,
            anime = animeSelected,
            search = searchQuery,
            storagePath = storagePath,
            volumeTotalBytes = volumeTotalBytes,
            volumeFreeBytes = volumeFreeBytes,
            selected = selectedIds,
            onTitle = onOpenTitle,
            onToggleSelect = { id ->
                selectedIds = if (id in selectedIds) selectedIds - id else selectedIds + id
            },
            modifier = Modifier.weight(1f),
        )
        DownloadsCastMiniPlayer(onOpenCastSheet = onOpenCastSheet)
    }
}
