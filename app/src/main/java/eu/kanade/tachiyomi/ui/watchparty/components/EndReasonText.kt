package eu.kanade.tachiyomi.ui.watchparty.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.LinkOff
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PersonOff
import androidx.compose.material.icons.outlined.WifiFind
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.ui.graphics.vector.ImageVector
import dev.icerock.moko.resources.StringResource
import eu.kanade.tachiyomi.data.watchparty.EndReason
import tachiyomi.i18n.tail.TLMR

/** @param text why it was, or what can be done about it. */
internal class EndMessage(val icon: ImageVector, val title: StringResource, val text: StringResource)

internal fun EndReason.message(): EndMessage = when (this) {
    EndReason.Refused -> EndMessage(
        Icons.Outlined.PersonOff,
        TLMR.strings.watch_party_end_refused_title,
        TLMR.strings.watch_party_end_refused,
    )

    EndReason.RoomFull -> EndMessage(
        Icons.Outlined.Groups,
        TLMR.strings.watch_party_end_full_title,
        TLMR.strings.watch_party_end_full,
    )

    EndReason.RoomLocked -> EndMessage(
        Icons.Outlined.Lock,
        TLMR.strings.watch_party_end_locked_title,
        TLMR.strings.watch_party_end_locked,
    )

    EndReason.Expelled -> EndMessage(
        Icons.Outlined.Block,
        TLMR.strings.watch_party_end_expelled_title,
        TLMR.strings.watch_party_end_expelled,
    )

    EndReason.RoomClosed -> EndMessage(
        Icons.Outlined.EventBusy,
        TLMR.strings.watch_party_end_closed_title,
        TLMR.strings.watch_party_end_closed,
    )

    EndReason.WrongPassword -> EndMessage(
        Icons.Outlined.Lock,
        TLMR.strings.watch_party_end_password_title,
        TLMR.strings.watch_party_end_password,
    )

    EndReason.WrongHost -> EndMessage(
        Icons.Outlined.LinkOff,
        TLMR.strings.watch_party_end_host_title,
        TLMR.strings.watch_party_end_host,
    )

    EndReason.NoDirectConnection -> EndMessage(
        Icons.Outlined.LinkOff,
        TLMR.strings.watch_party_end_direct_title,
        TLMR.strings.watch_party_end_direct,
    )

    EndReason.OnlyNearby -> EndMessage(
        Icons.Outlined.WifiFind,
        TLMR.strings.watch_party_end_nearby_title,
        TLMR.strings.watch_party_end_nearby,
    )

    EndReason.NoConnection -> EndMessage(
        Icons.Outlined.WifiOff,
        TLMR.strings.watch_party_end_connection_title,
        TLMR.strings.watch_party_end_connection,
    )

    EndReason.LostConnection -> EndMessage(
        Icons.Outlined.WifiOff,
        TLMR.strings.watch_party_end_lost_title,
        TLMR.strings.watch_party_end_lost,
    )

    EndReason.NotHosted -> EndMessage(
        Icons.Outlined.WifiOff,
        TLMR.strings.watch_party_end_not_hosted_title,
        TLMR.strings.watch_party_end_not_hosted,
    )
}
