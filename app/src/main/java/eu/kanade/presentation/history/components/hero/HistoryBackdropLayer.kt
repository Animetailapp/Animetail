package eu.kanade.presentation.history.components.hero

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import eu.kanade.presentation.history.HistoryTopBarState

/** Art of every page's hero, stacked behind the pager and the chrome; each covers its hero and the [chromeHeight] above. */
@Composable
fun HistoryBackdropLayer(topBar: HistoryTopBarState, chromeHeight: Dp) {
    val density = LocalDensity.current
    topBar.heroes.forEach { (media, hero) ->
        key(media) {
            HistoryHeroBackdrop(
                art = hero.art(),
                scroll = hero.scroll,
                pageDistance = { topBar.pageDistance(media) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(chromeHeight + with(density) { hero.scroll.heroHeight.toDp() }),
            )
        }
    }
}
