package eu.kanade.presentation.download.library.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import eu.kanade.tachiyomi.ui.entries.anime.cast.AnimeCastController
import eu.kanade.tachiyomi.ui.entries.anime.cast.AnimeCastMiniPlayer

/** The anime screen's cast mini player, kept above the navigation bar of the downloads screens. */
@Composable
internal fun DownloadsCastMiniPlayer(controller: AnimeCastController) {
    Box(Modifier.background(MaterialTheme.colorScheme.surfaceVariant).navigationBarsPadding()) {
        AnimeCastMiniPlayer(controller)
    }
}
