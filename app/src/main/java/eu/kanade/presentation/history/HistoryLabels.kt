package eu.kanade.presentation.history

import androidx.compose.runtime.Composable
import dev.icerock.moko.resources.StringResource
import eu.kanade.domain.history.HistoryEntry
import eu.kanade.domain.history.HistoryMedia
import eu.kanade.domain.history.HistoryProgress
import eu.kanade.domain.history.distinctItemName
import eu.kanade.domain.history.remainingTime
import eu.kanade.presentation.util.formatEpisodeNumber
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.i18n.stringResource

/** "Ep. 5" or "Ch. 12", or null when the source gave no number. */
@Composable
fun HistoryMedia.numberLabel(entry: HistoryEntry): String? {
    if (!entry.hasNumber) return null
    val number = formatEpisodeNumber(entry.number)
    return when (this) {
        HistoryMedia.Anime -> stringResource(AYMR.strings.history_episode_number, number)
        HistoryMedia.Manga -> stringResource(MR.strings.history_chapter_number, number)
    }
}

/** "Episode 9" or "Chapter 9"; unnumbered items fall back to their name, then to the title. */
@Composable
fun HistoryMedia.itemLabel(entry: HistoryEntry): String {
    if (!entry.hasNumber) return entry.distinctItemName() ?: entry.title
    val number = formatEpisodeNumber(entry.number)
    return when (this) {
        HistoryMedia.Anime -> stringResource(AYMR.strings.display_mode_episode, number)
        HistoryMedia.Manga -> stringResource(MR.strings.display_mode_chapter, number)
    }
}

/** "Episode 9 - The Return": the number in the app's language and the name the source gave it, when it has one. */
@Composable
fun HistoryMedia.itemTitle(entry: HistoryEntry): String {
    val name = entry.distinctItemName()?.takeIf { entry.hasNumber }
    return listOfNotNull(itemLabel(entry), name).joinToString(" - ")
}

/** "12 min left" for anime with a known length, "Page 14" for manga. */
@Composable
fun HistoryMedia.progressLabel(progress: HistoryProgress): String? {
    return when (this) {
        HistoryMedia.Anime -> progress.remaining?.takeIf { progress.position > 0 }?.let {
            stringResource(AYMR.strings.history_time_left, remainingTimeLabel(it))
        }

        HistoryMedia.Manga -> stringResource(MR.strings.history_page_number, (progress.position + 1).toString())
    }
}

@Composable
fun HistoryMedia.continueTitle(): String = when (this) {
    HistoryMedia.Anime -> stringResource(AYMR.strings.history_continue_watching)
    HistoryMedia.Manga -> stringResource(MR.strings.history_continue_reading)
}

@Composable
fun HistoryMedia.continueActionLabel(): String = when (this) {
    HistoryMedia.Anime -> stringResource(AYMR.strings.action_continue)
    HistoryMedia.Manga -> stringResource(MR.strings.history_continue_reading)
}

/** "Seen" / "Read": shown instead of progress once the item is finished. */
@Composable
fun HistoryMedia.finishedLabel(): String = when (this) {
    HistoryMedia.Anime -> stringResource(AYMR.strings.history_seen)
    HistoryMedia.Manga -> stringResource(MR.strings.history_read)
}

val HistoryMedia.emptyStateText: StringResource
    get() = when (this) {
        HistoryMedia.Anime -> AYMR.strings.information_no_recent_anime
        HistoryMedia.Manga -> MR.strings.information_no_recent_manga
    }

@Composable
private fun remainingTimeLabel(millis: Long): String {
    val time = remainingTime(millis)
    return when {
        time.isUnderMinute -> stringResource(AYMR.strings.history_remaining_under_minute)
        time.hours == 0 -> stringResource(AYMR.strings.history_remaining_minutes, time.minutes)
        else -> stringResource(AYMR.strings.history_remaining_hours, time.hours, time.minutes)
    }
}
