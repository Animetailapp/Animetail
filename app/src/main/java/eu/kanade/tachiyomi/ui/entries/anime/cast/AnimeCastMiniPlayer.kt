package eu.kanade.tachiyomi.ui.entries.anime.cast

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import eu.kanade.tachiyomi.ui.player.cast.CastMiniController

@Composable
fun AnimeCastMiniPlayer(controller: AnimeCastController) {
    CastMiniController(
        castManager = controller.castManager,
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant),
    )
}
