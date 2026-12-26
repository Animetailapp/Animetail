package mihon.feature.upcoming.anime

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import eu.kanade.presentation.components.DayLabelStyle
import eu.kanade.presentation.components.calendar.rememberToday
import eu.kanade.presentation.components.dayLabelText
import eu.kanade.presentation.components.timeText
import eu.kanade.presentation.updates.components.rememberNow
import kotlinx.datetime.LocalDate
import mihon.domain.calendar.DayLabel
import mihon.domain.calendar.dayLabel
import mihon.domain.upcoming.anime.model.UpcomingAnime
import mihon.feature.upcoming.UpcomingUiModel
import mihon.feature.upcoming.components.NextEpisodeCard
import tachiyomi.domain.entries.anime.model.asAnimeCover
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.i18n.stringResource

/**
 * Card for the episode that airs next among the listed anime. Draws nothing when no listed anime has an
 * airing time still ahead.
 *
 * @param onClickDay scrolls the list to the given day.
 */
@Composable
fun NextEpisodeShortcut(
    items: List<UpcomingUiModel<UpcomingAnime>>,
    onClickDay: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val now = rememberNow()
    val today = rememberToday()
    val next = remember(items, now) {
        val animes = items.filterIsInstance<UpcomingUiModel.Item<UpcomingAnime>>().map { it.value.anime }
        nextAiring(animes, now)
    } ?: return

    val time = timeText(next.time)
    val whenText = when (val label = dayLabel(next.date, today)) {
        DayLabel.Today -> time
        else -> "${dayLabelText(label, DayLabelStyle.Short)} · $time"
    }
    NextEpisodeCard(
        modifier = modifier,
        coverData = next.anime.asAnimeCover(),
        whenText = whenText,
        title = next.anime.title,
        episodeText = stringResource(AYMR.strings.display_mode_episode, next.episode.toString()),
        onClick = { onClickDay(next.date) },
    )
}
