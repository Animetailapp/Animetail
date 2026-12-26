package eu.kanade.tachiyomi.ui.category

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
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.tachiyomi.ui.category.anime.AnimeCategoryTab
import eu.kanade.tachiyomi.ui.category.manga.MangaCategoryTab

object CategoriesTab {
    @Composable
    fun Content(appState: DesktopAppState) {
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
                AnimeCategoryTab.Content(appState = appState)
            } else {
                MangaCategoryTab.Content(appState = appState)
            }
        }
    }
}
