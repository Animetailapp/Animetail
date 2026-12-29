package eu.kanade.tachiyomi.ui.player.cast

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import eu.kanade.tachiyomi.ui.player.cast.direct.ui.CastPlaybackStatus
import eu.kanade.tachiyomi.ui.player.cast.direct.ui.label
import tachiyomi.presentation.core.i18n.stringResource

/** The mini player of a [lost] cast: the video it was playing, and connecting again or giving it up. */
@Composable
internal fun LostCastMiniPlayer(lost: LostCast, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val status = if (lost.connecting) CastPlaybackStatus.CONNECTING else CastPlaybackStatus.DISCONNECTED
    CastMiniBar(
        title = lost.title,
        subtitle = listOf(stringResource(status.label), lost.subtitle).filter { it.isNotEmpty() }.joinToString(" • "),
        thumbnail = lost.imageUrl,
        isPlaying = false,
        positionSeconds = lost.positionSeconds,
        durationSeconds = lost.durationSeconds,
        onClick = { lost.openControls(context) },
        onPrevious = {},
        onSeekBack = {},
        onTogglePlay = {},
        onSeekForward = {},
        onNext = {},
        modifier = modifier,
        lostDeviceActions = {
            LostCastMiniActions(
                connecting = lost.connecting,
                onReconnect = { lost.reconnect(context) },
                onClose = { lost.close(context) },
            )
        },
    )
}
