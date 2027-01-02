package eu.kanade.tachiyomi.ui.watchparty.room

import androidx.compose.runtime.Composable
import eu.kanade.tachiyomi.data.watchparty.WatchPartyState
import eu.kanade.tachiyomi.data.watchparty.connection.WayIn
import eu.kanade.tachiyomi.data.watchparty.connection.syncplay.SyncplayRoom
import eu.kanade.tachiyomi.data.watchparty.room.Participant
import eu.kanade.tachiyomi.data.watchparty.room.WatchPartyRoom
import eu.kanade.tachiyomi.data.watchparty.room.WatchedContent
import eu.kanade.tachiyomi.data.watchparty.room.fullTitle
import eu.kanade.tachiyomi.data.watchparty.sync.PersonState
import eu.kanade.tachiyomi.data.watchparty.sync.millisBehind
import eu.kanade.tachiyomi.data.watchparty.sync.state
import eu.kanade.tachiyomi.ui.watchparty.components.asPlayerTime
import eu.kanade.tachiyomi.ui.watchparty.components.episodeText
import eu.kanade.tachiyomi.ui.watchparty.servers.nameOfUser
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import kotlin.math.abs

/** Someone of the room as they are right now. */
internal class Person(val participant: Participant, val state: PersonState, val millisBehind: Long?)

/** @param hostMillis the clock of the host, null until it's known. */
internal fun WatchPartyRoom.person(participant: Participant, hostMillis: Long?): Person {
    val millisBehind = hostMillis?.let { millisBehind(participant, it) }
    return Person(participant, participant.state(millisBehind), millisBehind)
}

@Composable
internal fun Person.stateText(): String {
    val apart = abs(millisBehind ?: 0).asPlayerTime()
    return when (state) {
        PersonState.Disconnected -> stringResource(TLMR.strings.watch_party_status_disconnected)

        PersonState.Playing -> stringResource(TLMR.strings.watch_party_status_playing)

        PersonState.Paused -> stringResource(TLMR.strings.watch_party_status_paused)

        PersonState.PausedAlone -> stringResource(TLMR.strings.watch_party_status_paused_alone)

        PersonState.Loading -> stringResource(TLMR.strings.watch_party_status_loading)

        PersonState.WatchingOther -> stringResource(TLMR.strings.watch_party_status_other)

        PersonState.InSync -> stringResource(TLMR.strings.watch_party_in_sync)

        PersonState.Behind -> stringResource(TLMR.strings.watch_party_behind, apart)

        PersonState.Ahead -> stringResource(TLMR.strings.watch_party_ahead, apart)

        PersonState.NotWatching -> if (SyncplayRoom.isFromSyncplay(participant.id)) {
            stringResource(TLMR.strings.watch_party_status_syncplay)
        } else {
            stringResource(TLMR.strings.watch_party_status_not_watching)
        }
    }
}

/** Where they are in the video, null when it isn't known. */
internal fun Participant.positionIn(room: WatchPartyRoom, hostMillis: Long?): Long? {
    if (!isConnected || hostMillis == null) return null
    val position = positionAt(hostMillis, room.playback?.speed ?: 1f) ?: return null
    return position.coerceAtMost(room.content?.durationMillis ?: Long.MAX_VALUE)
}

/** Null when it isn't known, or it's private. */
internal fun Participant.watchedContent(room: WatchPartyRoom): WatchedContent? {
    if (!isConnected) return null
    // Only those who watch what the room does tell where they are.
    return otherContent ?: room.content.takeIf { positionMillis != null }
}

/** A long title gets cut, and the episode is what changes. */
@Composable
internal fun WatchedContent.episodeAndTitle(): String = "${episodeText()} · ${fullTitle()}"

@Composable
internal fun Participant.sourceText(): String? {
    if (!isConnected) return null
    val downloaded = stringResource(TLMR.strings.watch_party_downloaded).takeIf { isDownloaded }
    return listOfNotNull(sourceName, downloaded).joinToString(" · ").ifEmpty { null }
}

/** Only the host knows it. */
@Composable
internal fun Participant.wayText(state: WatchPartyState.InRoom): String? =
    when (val way = state.waysIn[id]?.takeIf { isConnected }) {
        null -> null
        is WayIn.SameNetwork -> stringResource(TLMR.strings.watch_party_way_network)
        is WayIn.Direct -> stringResource(TLMR.strings.watch_party_way_direct)
        is WayIn.Through -> way.server.nameOfUser()
    }
