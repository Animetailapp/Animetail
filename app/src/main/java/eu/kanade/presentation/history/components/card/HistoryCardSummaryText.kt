package eu.kanade.presentation.history.components.card

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import eu.kanade.domain.history.HistoryCardSummary
import eu.kanade.domain.history.HistoryMedia
import eu.kanade.presentation.history.components.supportingLine
import eu.kanade.tachiyomi.util.lang.toTimestampString
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource
import java.time.format.DateTimeFormatter
import java.util.Date

/** "3 episodes · last opened 4:46 PM" under a card's title. */
@Composable
fun historySummaryText(
    summary: HistoryCardSummary,
    media: HistoryMedia,
    timeFormatter: DateTimeFormatter,
): String {
    val count = when (media) {
        HistoryMedia.Anime -> pluralStringResource(
            AYMR.plurals.anime_num_episodes,
            summary.itemCount,
            summary.itemCount,
        )

        HistoryMedia.Manga -> pluralStringResource(MR.plurals.manga_num_chapters, summary.itemCount, summary.itemCount)
    }
    val lastTime = remember(summary.lastViewedAt, timeFormatter) {
        Date(summary.lastViewedAt).toTimestampString(timeFormatter)
    }
    return supportingLine(count, stringResource(MR.strings.history_last_opened, lastTime))
}
