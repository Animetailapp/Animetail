package eu.kanade.presentation.home

import androidx.compose.runtime.Composable
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

/** The line under the title: the episode or chapter to continue with, the first genre or the format. */
@Composable
internal fun HomeItemData.subtitleText(): String {
    if (number == null) return subtitle.ifBlank { mediaType.formatLabel() }
    return when (mediaType) {
        MediaType.MOVIES -> mediaType.formatLabel()
        MediaType.SERIES -> "${mediaType.formatLabel()} • ${numberText()}"
        MediaType.MANGA -> stringResource(MR.strings.display_mode_chapter, number)
        else -> stringResource(AYMR.strings.display_mode_episode, number)
    }
}

/** The episode or chapter number in its short form, empty for items that have none. */
@Composable
internal fun HomeItemData.numberText(): String = when {
    number == null -> ""
    mediaType == MediaType.MANGA -> stringResource(MR.strings.history_chapter_number, number)
    else -> stringResource(AYMR.strings.history_episode_number, number)
}

/** The format of a single title, where [getLabel] names the whole group. */
@Composable
private fun MediaType.formatLabel(): String = when (this) {
    MediaType.MOVIES -> stringResource(MR.strings.movie_format)
    MediaType.SERIES -> stringResource(TLMR.strings.series_format)
    else -> getLabel()
}
