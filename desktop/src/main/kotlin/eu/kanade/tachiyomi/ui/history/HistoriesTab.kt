package eu.kanade.tachiyomi.ui.history

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.animetail.desktop.data.HistoryItem
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.i18n.stringRes
import eu.kanade.tachiyomi.ui.history.anime.AnimeHistoryTab
import eu.kanade.tachiyomi.ui.history.anime.AnimeHistoryViewModel
import eu.kanade.tachiyomi.ui.history.manga.MangaHistoryTab
import eu.kanade.tachiyomi.ui.history.manga.MangaHistoryViewModel

object HistoriesTab {
    @Composable
    fun Content(
        activeType: MediaType,
        onSelectType: (MediaType) -> Unit,
        banner: @Composable () -> Unit = {},
        animeContent: @Composable () -> Unit,
        mangaContent: @Composable () -> Unit,
        modifier: Modifier = Modifier,
    ) {
        Column(modifier = modifier.fillMaxSize()) {
            PrimaryTabRow(
                selectedTabIndex = if (activeType == MediaType.ANIME) 0 else 1,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Tab(
                    selected = activeType == MediaType.ANIME,
                    onClick = { onSelectType(MediaType.ANIME) },
                    text = { Text(stringRes("label_anime", "Anime")) },
                )
                Tab(
                    selected = activeType == MediaType.MANGA,
                    onClick = { onSelectType(MediaType.MANGA) },
                    text = { Text(stringRes("label_manga", "Manga")) },
                )
            }
            banner()
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (activeType == MediaType.ANIME) {
                    animeContent()
                } else {
                    mangaContent()
                }
            }
        }
    }

    @Composable
    fun Content(
        animeViewModel: AnimeHistoryViewModel,
        mangaViewModel: MangaHistoryViewModel,
        onResume: (HistoryItem) -> Unit,
        onOpenDetail: (HistoryItem) -> Unit,
    ) {
        var selectedTab by remember { mutableIntStateOf(0) }
        Column(modifier = Modifier.fillMaxSize()) {
            PrimaryTabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text(stringRes("label_anime", "Anime")) },
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text(stringRes("label_manga", "Manga")) },
                )
            }
            if (selectedTab == 0) {
                AnimeHistoryTab.Content(
                    viewModel = animeViewModel,
                    onResume = onResume,
                    onOpenDetail = onOpenDetail,
                )
            } else {
                MangaHistoryTab.Content(
                    viewModel = mangaViewModel,
                    onResume = onResume,
                    onOpenDetail = onOpenDetail,
                )
            }
        }
    }
}
