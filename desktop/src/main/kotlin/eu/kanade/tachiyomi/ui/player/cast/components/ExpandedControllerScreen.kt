package eu.kanade.tachiyomi.ui.player.cast.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import eu.kanade.tachiyomi.ui.player.cast.CastControlsScreen

@Composable
fun ExpandedControllerScreen(
    onSeek: (Double) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    CastControlsScreen(onSeek = onSeek, modifier = modifier)
}
