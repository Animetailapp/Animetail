package eu.kanade.tachiyomi.ui.player.cast.components

import androidx.compose.runtime.Composable
import eu.kanade.tachiyomi.ui.player.CastManager
import eu.kanade.tachiyomi.ui.player.PlayerViewModel
import eu.kanade.tachiyomi.ui.player.cast.CastBackend
import eu.kanade.tachiyomi.ui.player.cast.components.google.GoogleCastSheet
import eu.kanade.tachiyomi.ui.player.cast.components.sheet.DirectCastDeviceSheet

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
    if (castManager.backend == CastBackend.DIRECT) {
        DirectCastDeviceSheet(castManager, viewModel, onDismissRequest)
    } else {
        GoogleCastSheet(castManager, viewModel, onDismissRequest)
    }
}
