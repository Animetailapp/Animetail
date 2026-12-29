package eu.kanade.tachiyomi.ui.entries.anime.cast

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import eu.kanade.tachiyomi.ui.player.cast.CastMiniController
import eu.kanade.tachiyomi.ui.player.cast.LostCastMiniPlayer
import eu.kanade.tachiyomi.ui.player.cast.components.ConnectedCast
import eu.kanade.tachiyomi.ui.player.cast.dlna.DlnaMiniController

@Composable
fun AnimeCastMiniPlayer(controller: AnimeCastController) {
    val modifier = Modifier
        .fillMaxWidth()
        .background(MaterialTheme.colorScheme.surfaceVariant)
    val lostCast = controller.lostCast
    if (lostCast != null) {
        LostCastMiniPlayer(lostCast, modifier)
    } else if (controller.connected == ConnectedCast.DLNA) {
        DlnaMiniController(modifier)
    } else {
        CastMiniController(castManager = controller.castManager, modifier = modifier)
    }
}
