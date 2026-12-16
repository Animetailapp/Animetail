package eu.kanade.presentation.download.library.components

import android.text.format.DateUtils
import dev.icerock.moko.resources.StringResource
import eu.kanade.tachiyomi.ui.download.library.model.DownloadedItem
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR

/**
 * The wording that changes between episodes and chapters, picked once with [downloadedItemTexts] so the screens
 * don't branch on the media type for every label.
 */
internal class DownloadedItemTexts(
    val finished: StringResource,
    val unfinished: StringResource,
    val finishedCount: StringResource,
    val itemsHeading: StringResource,
    val viewLabel: StringResource,
    val itemsPerRow: StringResource,
    val markFinished: StringResource,
    val markUnfinished: StringResource,
    val bookmark: StringResource,
    val removeBookmark: StringResource,
    val openAction: StringResource,
    val resumeLabel: StringResource,
    private val resumeArgument: (Long) -> Any,
) {
    /** Where the item was left, as the argument of [resumeLabel]. */
    fun resumePosition(position: Long): Any = resumeArgument(position)

    /** The status of an item that isn't being resumed. */
    fun statusOf(item: DownloadedItem): StringResource = when {
        item.finished -> finished
        item.started -> TLMR.strings.downloads_in_progress
        else -> unfinished
    }
}

private val AnimeTexts = DownloadedItemTexts(
    finished = TLMR.strings.downloads_watched,
    unfinished = AYMR.strings.action_filter_unseen,
    finishedCount = TLMR.strings.downloads_watched_count,
    itemsHeading = AYMR.strings.downloaded_episodes,
    viewLabel = TLMR.strings.downloads_episode_view,
    itemsPerRow = TLMR.strings.downloads_episodes_per_row,
    markFinished = AYMR.strings.action_mark_as_seen,
    markUnfinished = AYMR.strings.action_mark_as_unseen,
    bookmark = AYMR.strings.action_bookmark_episode,
    removeBookmark = AYMR.strings.action_remove_bookmark_episode,
    openAction = AYMR.strings.action_play,
    resumeLabel = TLMR.strings.downloads_watch_position,
    resumeArgument = { position -> DateUtils.formatElapsedTime(position / 1000) },
)

private val MangaTexts = DownloadedItemTexts(
    finished = TLMR.strings.downloads_read,
    unfinished = MR.strings.action_filter_unread,
    finishedCount = TLMR.strings.downloads_read_count,
    itemsHeading = MR.strings.downloaded_chapters,
    viewLabel = TLMR.strings.downloads_chapter_view,
    itemsPerRow = TLMR.strings.downloads_chapters_per_row,
    markFinished = MR.strings.action_mark_as_read,
    markUnfinished = MR.strings.action_mark_as_unread,
    bookmark = MR.strings.action_bookmark,
    removeBookmark = MR.strings.action_remove_bookmark,
    openAction = MR.strings.action_read_now,
    resumeLabel = TLMR.strings.downloads_read_position,
    resumeArgument = { position -> position + 1 },
)

internal fun downloadedItemTexts(anime: Boolean): DownloadedItemTexts = if (anime) AnimeTexts else MangaTexts
