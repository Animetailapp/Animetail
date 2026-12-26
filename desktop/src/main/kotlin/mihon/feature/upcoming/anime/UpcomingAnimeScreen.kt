package mihon.feature.upcoming.anime

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.animetail.desktop.ui.DesktopAppState
import com.animetail.desktop.ui.DesktopRoute

@Composable
fun UpcomingAnimeScreen(
    appState: DesktopAppState,
    modifier: Modifier = Modifier,
) {
    val viewModel = remember(appState) { UpcomingAnimeViewModel(appState) }
    val state by viewModel.state.collectAsState()

    UpcomingAnimeScreenContent(
        state = state,
        onPreviousMonth = viewModel::previousMonth,
        onNextMonth = viewModel::nextMonth,
        onDateClick = viewModel::selectDate,
        onEntryClick = { entry -> appState.push(DesktopRoute.Detail(entry)) },
        modifier = modifier,
    )
}
