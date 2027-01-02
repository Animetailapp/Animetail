package eu.kanade.tachiyomi.ui.watchparty.poll

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Coffee
import androidx.compose.material.icons.outlined.FastForward
import androidx.compose.material.icons.outlined.FormatListNumbered
import androidx.compose.material.icons.outlined.Mood
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material.icons.outlined.ThumbsUpDown
import androidx.compose.ui.graphics.vector.ImageVector
import dev.icerock.moko.resources.StringResource
import tachiyomi.i18n.tail.TLMR

/** Polls that are asked often. Without answers when they are the titles of the anime to choose from. */
internal enum class PollTemplate(
    val icon: ImageVector,
    val question: StringResource,
    val answers: List<StringResource>,
    val allowsSeveral: Boolean = false,
) {
    WhatToWatch(
        Icons.Outlined.Movie,
        TLMR.strings.watch_party_pick,
        emptyList(),
    ),
    Genre(
        Icons.Outlined.Category,
        TLMR.strings.watch_party_poll_genre,
        listOf(
            TLMR.strings.watch_party_poll_genre_action,
            TLMR.strings.watch_party_poll_genre_comedy,
            TLMR.strings.watch_party_poll_genre_romance,
            TLMR.strings.watch_party_poll_genre_fantasy,
            TLMR.strings.watch_party_poll_genre_horror,
            TLMR.strings.watch_party_poll_genre_calm,
        ),
        allowsSeveral = true,
    ),
    Ready(
        Icons.Outlined.Checklist,
        TLMR.strings.watch_party_poll_ready,
        listOf(
            TLMR.strings.watch_party_poll_ready_yes,
            TLMR.strings.watch_party_poll_ready_wait,
            TLMR.strings.watch_party_poll_ready_without,
        ),
    ),
    AnotherEpisode(
        Icons.Outlined.SkipNext,
        TLMR.strings.watch_party_poll_another,
        listOf(
            TLMR.strings.watch_party_poll_another_yes,
            TLMR.strings.watch_party_poll_another_last,
            TLMR.strings.watch_party_poll_another_no,
        ),
    ),
    HowMany(
        Icons.Outlined.FormatListNumbered,
        TLMR.strings.watch_party_poll_many,
        listOf(
            TLMR.strings.watch_party_poll_many_one,
            TLMR.strings.watch_party_poll_many_two,
            TLMR.strings.watch_party_poll_many_three,
            TLMR.strings.watch_party_poll_many_all,
        ),
    ),
    Language(
        Icons.Outlined.Subtitles,
        TLMR.strings.watch_party_poll_language,
        listOf(
            TLMR.strings.watch_party_poll_language_sub,
            TLMR.strings.watch_party_poll_language_dub,
            TLMR.strings.watch_party_poll_language_any,
        ),
    ),
    Break(
        Icons.Outlined.Coffee,
        TLMR.strings.watch_party_poll_break,
        listOf(
            TLMR.strings.watch_party_poll_break_five,
            TLMR.strings.watch_party_poll_break_ten,
            TLMR.strings.watch_party_poll_break_no,
        ),
    ),
    Opening(
        Icons.Outlined.FastForward,
        TLMR.strings.watch_party_poll_opening,
        listOf(
            TLMR.strings.watch_party_poll_opening_skip,
            TLMR.strings.watch_party_poll_opening_watch,
        ),
    ),
    Keep(
        Icons.Outlined.ThumbsUpDown,
        TLMR.strings.watch_party_poll_keep,
        listOf(
            TLMR.strings.watch_party_poll_keep_yes,
            TLMR.strings.watch_party_poll_keep_chance,
            TLMR.strings.watch_party_poll_keep_no,
        ),
    ),
    Opinion(
        Icons.Outlined.Mood,
        TLMR.strings.watch_party_poll_opinion,
        listOf(
            TLMR.strings.watch_party_poll_opinion_loved,
            TLMR.strings.watch_party_poll_opinion_good,
            TLMR.strings.watch_party_poll_opinion_regular,
            TLMR.strings.watch_party_poll_opinion_bad,
        ),
    ),
    Score(
        Icons.Outlined.StarOutline,
        TLMR.strings.watch_party_poll_score,
        listOf(
            TLMR.strings.watch_party_poll_score_top,
            TLMR.strings.watch_party_poll_score_high,
            TLMR.strings.watch_party_poll_score_mid,
            TLMR.strings.watch_party_poll_score_low,
        ),
    ),
    NextTime(
        Icons.Outlined.CalendarMonth,
        TLMR.strings.watch_party_poll_next,
        listOf(
            TLMR.strings.watch_party_poll_next_tomorrow,
            TLMR.strings.watch_party_poll_next_weekend,
            TLMR.strings.watch_party_poll_next_week,
            TLMR.strings.watch_party_poll_next_later,
        ),
    ),
}
