package eu.kanade.tachiyomi.ui.entries.anime.cast

import androidx.compose.runtime.Composable
import eu.kanade.presentation.entries.anime.components.cast.CastSendDialog
import eu.kanade.tachiyomi.ui.player.cast.components.CastPlayerDialog

@Composable
fun AnimeCastDialogs(controller: AnimeCastController) {
    CastSendDialog(controller.sendState)
    if (controller.showDirectControls) {
        CastPlayerDialog(castManager = controller.castManager, onDismiss = controller::dismissDirectControls)
    }
}
