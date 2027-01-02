package eu.kanade.tachiyomi.ui.watchparty.components

import android.text.format.DateUtils
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Login
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.FastForward
import androidx.compose.material.icons.outlined.FastRewind
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.LinkOff
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Poll
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.StopCircle
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import eu.kanade.tachiyomi.data.watchparty.activity.PartyActivity
import eu.kanade.tachiyomi.data.watchparty.room.WatchedContent
import eu.kanade.tachiyomi.data.watchparty.room.fullTitle
import tachiyomi.domain.items.episode.model.Episode
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import java.text.DecimalFormat

internal fun Long.asPlayerTime(): String = DateUtils.formatElapsedTime(this / 1000)

/** The number of the episode, and its name when it says more than the number. */
@Composable
internal fun WatchedContent.episodeText(): String = episodeText(episodeNumber, episodeName)

@Composable
internal fun Episode.partyText(): String = episodeText(episodeNumber, name)

@Composable
private fun episodeText(episodeNumber: Double, episodeName: String): String {
    if (episodeNumber < 0) return episodeName
    val number = DecimalFormat("#.###").format(episodeNumber)
    val numbered = stringResource(TLMR.strings.watch_party_episode, number)
    val saysMore = episodeName.filterNot(Char::isDigit).filter(Char::isLetter).lowercase() !in GENERIC_NAMES
    return if (saysMore) "$numbered · $episodeName" else numbered
}

internal fun PartyActivity.icon(): ImageVector = when (this) {
    is PartyActivity.Joined, is PartyActivity.CameBack -> Icons.AutoMirrored.Outlined.Login
    is PartyActivity.Left, is PartyActivity.LeftPlayer -> Icons.AutoMirrored.Outlined.Logout
    is PartyActivity.LostConnection -> Icons.Outlined.LinkOff
    is PartyActivity.Reconnected -> Icons.Outlined.Link
    is PartyActivity.Renamed -> Icons.Outlined.Edit
    is PartyActivity.Opened, is PartyActivity.Planned -> Icons.Outlined.Movie
    is PartyActivity.StoppedWatching -> Icons.Outlined.StopCircle
    is PartyActivity.StartedPoll -> Icons.Outlined.Poll
    is PartyActivity.EndedPoll -> Icons.Outlined.EmojiEvents
    is PartyActivity.Paused, is PartyActivity.PausedAlone -> Icons.Outlined.Pause
    is PartyActivity.Resumed, is PartyActivity.CaughtUp -> Icons.Outlined.PlayArrow
    is PartyActivity.MovedForward -> Icons.Outlined.FastForward
    is PartyActivity.MovedBack -> Icons.Outlined.FastRewind
    is PartyActivity.ChangedSpeed -> Icons.Outlined.Speed
    is PartyActivity.OnlyHostMoves -> Icons.Outlined.Info
}

@Composable
internal fun PartyActivity.text(): String = when (this) {
    is PartyActivity.Joined -> stringResource(TLMR.strings.watch_party_activity_joined, name)

    is PartyActivity.Left -> stringResource(TLMR.strings.watch_party_activity_left, name)

    is PartyActivity.LostConnection -> stringResource(TLMR.strings.watch_party_activity_lost, name)

    is PartyActivity.Reconnected -> stringResource(TLMR.strings.watch_party_activity_reconnected, name)

    is PartyActivity.Renamed -> stringResource(TLMR.strings.watch_party_activity_renamed, previousName, name)

    is PartyActivity.Opened ->
        stringResource(TLMR.strings.watch_party_activity_opened, name, content.fullTitle(), content.episodeText())

    is PartyActivity.Planned -> stringResource(TLMR.strings.watch_party_activity_planned, name, title)

    is PartyActivity.StoppedWatching -> stringResource(TLMR.strings.watch_party_activity_stopped, name)

    is PartyActivity.StartedPoll -> stringResource(TLMR.strings.watch_party_activity_poll, name, question)

    is PartyActivity.EndedPoll -> stringResource(
        if (winners.size ==
            1
        ) {
            TLMR.strings.watch_party_activity_poll_won
        } else {
            TLMR.strings.watch_party_activity_poll_tied
        },
        winners.joinToString(", "),
    )

    is PartyActivity.Paused ->
        stringResource(TLMR.strings.watch_party_activity_paused, name, positionMillis.asPlayerTime())

    is PartyActivity.Resumed ->
        stringResource(TLMR.strings.watch_party_activity_resumed, name, positionMillis.asPlayerTime())

    is PartyActivity.MovedForward ->
        stringResource(TLMR.strings.watch_party_activity_forward, name, positionMillis.asPlayerTime())

    is PartyActivity.MovedBack ->
        stringResource(TLMR.strings.watch_party_activity_back, name, positionMillis.asPlayerTime())

    is PartyActivity.ChangedSpeed ->
        stringResource(TLMR.strings.watch_party_activity_speed, name, DecimalFormat("#.##").format(speed))

    is PartyActivity.LeftPlayer -> stringResource(TLMR.strings.watch_party_activity_left_player, name)

    is PartyActivity.CameBack -> stringResource(TLMR.strings.watch_party_activity_came_back, name)

    is PartyActivity.PausedAlone -> stringResource(TLMR.strings.watch_party_activity_paused_alone, name)

    is PartyActivity.CaughtUp -> stringResource(TLMR.strings.watch_party_activity_caught_up, name)

    is PartyActivity.OnlyHostMoves -> stringResource(TLMR.strings.watch_party_activity_only_host, name)
}

private val GENERIC_NAMES = setOf("", "episode", "episodio", "capitulo", "capítulo", "ep", "cap")
