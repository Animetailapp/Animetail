package eu.kanade.tachiyomi.ui.stats.anime

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.animetail.desktop.i18n.stringRes
import eu.kanade.presentation.more.stats.AnimeStatsScreenContent
import eu.kanade.presentation.more.stats.StatsScreenState
import tachiyomi.presentation.core.screens.LoadingScreen

object AnimeStatsTab {
    @Composable
    fun title(): String = stringRes("label_stats", "Statistics")

    @Composable
    fun Content(
        viewModel: AnimeStatsViewModel,
        contentPadding: PaddingValues = PaddingValues(),
    ) {
        val state by viewModel.state.collectAsState()
        when (val current = state) {
            is StatsScreenState.SuccessAnime -> AnimeStatsScreenContent(
                state = current,
                paddingValues = contentPadding,
            )

            else -> LoadingScreen()
        }
    }
}
