package eu.kanade.tachiyomi.ui.player.cast.dlna

import androidx.compose.runtime.Composable
import eu.kanade.tachiyomi.ui.player.cast.direct.ui.DirectCastTopBar

/** The DLNA controls' top bar: the direct cast one, without subtitle settings. */
@Composable
internal fun DlnaCastTopBar(
    deviceName: String,
    queueCount: Int,
    onShowQueue: () -> Unit,
    onMinimize: () -> Unit,
    onDisconnect: () -> Unit,
    disconnected: Boolean,
) {
    DirectCastTopBar(
        deviceName = deviceName,
        queueCount = queueCount,
        onShowQueue = onShowQueue,
        onMinimize = onMinimize,
        onSubtitleSettings = null,
        onDisconnect = onDisconnect,
        disconnected = disconnected,
    )
}
