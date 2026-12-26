package eu.kanade.presentation.download.library.catalog

import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.animetail.desktop.i18n.stringRes

@Composable
fun DownloadMediaTabs(
    selectedTab: Int,
    animeCount: Int,
    mangaCount: Int,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    PrimaryTabRow(selectedTabIndex = selectedTab, modifier = modifier) {
        Tab(
            selected = selectedTab == 0,
            onClick = { onSelectTab(0) },
            text = { Text("${stringRes("label_anime", "Anime")} ($animeCount)") },
        )
        Tab(
            selected = selectedTab == 1,
            onClick = { onSelectTab(1) },
            text = { Text("${stringRes("label_manga", "Manga")} ($mangaCount)") },
        )
    }
}
