package eu.kanade.tachiyomi.ui.player.cast.components.sheet

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import eu.kanade.tachiyomi.ui.player.cast.direct.ui.LostDeviceCard
import eu.kanade.tachiyomi.ui.player.cast.openControls
import eu.kanade.tachiyomi.ui.player.cast.reconnect
import eu.kanade.tachiyomi.ui.player.cast.rememberLostCast
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

/** The device that was lost while casting, on top of a cast sheet's device list; nothing when there is none. */
@Composable
internal fun LostCastCard(onControlsOpened: () -> Unit) {
    val context = LocalContext.current
    val lost = rememberLostCast()?.takeUnless { it.connecting } ?: return
    LostDeviceCard(
        deviceName = lost.deviceName,
        onReconnect = { lost.reconnect(context) },
        secondaryAction = stringResource(TLMR.strings.cast_open_controls),
        onSecondaryAction = {
            lost.openControls(context)
            onControlsOpened()
        },
    )
}
