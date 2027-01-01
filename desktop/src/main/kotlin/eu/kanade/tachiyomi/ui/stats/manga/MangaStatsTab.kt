package eu.kanade.tachiyomi.ui.stats.manga

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.animetail.desktop.i18n.stringRes
import eu.kanade.presentation.more.stats.MangaStatsScreenContent
import eu.kanade.presentation.more.stats.StatsScreenState
import tachiyomi.presentation.core.screens.LoadingScreen

object MangaStatsTab {
    @Composable
    fun title(): String = stringRes("label_stats", "Statistics")

    @Composable
    fun Content(
        viewModel: MangaStatsViewModel,
        contentPadding: PaddingValues = PaddingValues(),
    ) {
        val state by viewModel.state.collectAsState()
        val totalPagesRead by viewModel.totalPagesRead.collectAsState()
        when (val current = state) {
            is StatsScreenState.SuccessManga -> MangaStatsScreenContent(
                state = current,
                paddingValues = contentPadding,
                totalPagesRead = totalPagesRead,
            )

            else -> LoadingScreen()
        }
    }
}
