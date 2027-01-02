package eu.kanade.presentation.history.components.hero

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import eu.kanade.domain.history.HistoryBannerArt
import eu.kanade.domain.history.HistoryMedia
import eu.kanade.domain.history.heroScrollProgress
import eu.kanade.presentation.history.LocalHistoryTopBar
import eu.kanade.presentation.history.SharedHero

/** Scroll position of the hero, the first item of [listState]. Read it in layout or draw lambdas to skip recomposing. */
@Stable
class HeroScrollState(private val listState: LazyListState) {
    var heroHeight by mutableIntStateOf(0)

    /** Pixels of the hero above the top of the list. */
    val scrolled: Int
        get() = if (listState.firstVisibleItemIndex == 0) listState.firstVisibleItemScrollOffset else heroHeight

    val progress: Float
        get() = heroScrollProgress(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset, heroHeight)
}

@Composable
fun rememberHeroScrollState(listState: LazyListState): HeroScrollState = remember(listState) {
    HeroScrollState(listState)
}

/** Lets the tabbed chrome follow this page's hero and draw [art] behind it while the hero is shown. */
@Composable
fun ShareHero(media: HistoryMedia, scroll: HeroScrollState, art: () -> HistoryBannerArt) {
    val topBar = LocalHistoryTopBar.current ?: return
    val currentArt by rememberUpdatedState(art)
    DisposableEffect(topBar, media, scroll) {
        topBar.attachHero(media, SharedHero(scroll) { currentArt() })
        onDispose { topBar.detachHero(media) }
    }
}

/** Lets the tabbed chrome expose this page's list: sent back to the top when its tab is tapped, scrolled by drags on the tabs. */
@Composable
fun ShareScrollToTop(media: HistoryMedia, listState: LazyListState) {
    val topBar = LocalHistoryTopBar.current ?: return
    DisposableEffect(topBar, media, listState) {
        topBar.attachList(media, listState)
        onDispose { topBar.detachList(media) }
    }
}
