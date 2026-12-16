package eu.kanade.tachiyomi.ui.player.cast.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import eu.kanade.tachiyomi.ui.player.CastManager
import eu.kanade.tachiyomi.ui.player.PlayerViewModel
import eu.kanade.tachiyomi.ui.player.cast.CastBackend
import eu.kanade.tachiyomi.ui.player.cast.components.google.GoogleCastSheet
import eu.kanade.tachiyomi.ui.player.cast.components.sheet.DirectCastDeviceSheet
import eu.kanade.tachiyomi.ui.player.cast.dlna.DlnaSheet

/**
 * Picks the cast device and, once connected, leads to its controls. Each backend has its own sheet.
 *
 * @param viewModel the player's, to send its video or another quality; null outside the player.
 */
@Composable
fun CastSheet(
    castManager: CastManager,
    viewModel: PlayerViewModel?,
    onDismissRequest: () -> Unit,
) {
    val dlnaEnabled = viewModel?.playerPreferences?.enableDlnaCast()?.get() == true
    var showDlna by rememberSaveable {
        mutableStateOf(dlnaEnabled && viewModel?.dlnaPlayback?.state?.value?.renderer != null)
    }
    val onOpenDlna: (() -> Unit)? = if (dlnaEnabled) ({ showDlna = true }) else null

    if (showDlna && dlnaEnabled && viewModel != null) {
        DlnaSheet(viewModel, onDismissRequest, onBack = { showDlna = false })
    } else if (castManager.backend == CastBackend.DIRECT) {
        DirectCastDeviceSheet(castManager, viewModel, onDismissRequest, onOpenDlna)
    } else {
        GoogleCastSheet(castManager, viewModel, onDismissRequest, onOpenDlna)
    }
}
