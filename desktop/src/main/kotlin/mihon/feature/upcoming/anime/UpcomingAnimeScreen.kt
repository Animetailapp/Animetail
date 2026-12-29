package mihon.feature.upcoming.anime

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.animetail.desktop.i18n.LocalStrings
import com.animetail.desktop.ui.DesktopAppState
import com.animetail.desktop.ui.DesktopRoute

@Composable
fun UpcomingAnimeScreen(
    appState: DesktopAppState,
    modifier: Modifier = Modifier,
) {
    val viewModel = remember(appState) { UpcomingAnimeViewModel(appState) }
    val state by viewModel.state.collectAsState()
    val dbVersion by appState.sqlDelight.changes.collectAsState()
    val strings = LocalStrings.current

    LaunchedEffect(dbVersion, strings.languageTag) {
        viewModel.refresh()
    }

    UpcomingAnimeScreenContent(
        state = state,
        onPreviousMonth = viewModel::previousMonth,
        onNextMonth = viewModel::nextMonth,
        onDateClick = viewModel::selectDate,
        onEntryClick = { entry -> appState.push(DesktopRoute.Detail(entry)) },
        locale = strings.locale,
        modifier = modifier,
    )
}
