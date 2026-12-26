package eu.kanade.tachiyomi.ui.history

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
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
import com.animetail.desktop.i18n.stringRes
import eu.kanade.tachiyomi.ui.history.anime.AnimeHistoryTab
import eu.kanade.tachiyomi.ui.history.anime.AnimeHistoryViewModel
import eu.kanade.tachiyomi.ui.history.manga.MangaHistoryTab
import eu.kanade.tachiyomi.ui.history.manga.MangaHistoryViewModel

object HistoriesTab {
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
