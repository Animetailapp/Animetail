package eu.kanade.presentation.history

import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateMapOf
import eu.kanade.domain.history.HistoryBannerArt
import eu.kanade.domain.history.HistoryMedia
import eu.kanade.domain.history.heroBarOpacity
import eu.kanade.domain.history.heroTabsDrop
import eu.kanade.presentation.history.components.hero.HeroScrollState

/** A page's "continue" hero as the shared chrome sees it: how far it scrolled and the centered title's art. */
class SharedHero(val scroll: HeroScrollState, val art: () -> HistoryBannerArt)

/**
 * The heroes of the history pages, shared with the tabbed chrome drawn over them. The top bar is see-through while a
 * page's hero sits under it and opaque once the hero scrolled away or when the page has none; the tabs ride the
 * bottom of the hero until they pin under the bar. The art is drawn behind both pages rather than inside each, so
 * switching tabs crossfades it by [pageDistance] instead of sliding it.
 */
@Stable
class HistoryTopBarState(val pageDistance: (HistoryMedia) -> Float) {
    val heroes = mutableStateMapOf<HistoryMedia, SharedHero>()
    private val lists = mutableStateMapOf<HistoryMedia, LazyListState>()

    fun opacity(media: HistoryMedia): Float = heroes[media]?.scroll?.let { heroBarOpacity(it.progress) } ?: 1f

    fun tabsDrop(media: HistoryMedia): Float =
        heroes[media]?.scroll?.let { heroTabsDrop(it.heroHeight, it.scrolled) } ?: 0f

    fun attachHero(media: HistoryMedia, hero: SharedHero) {
        heroes[media] = hero
    }

    fun detachHero(media: HistoryMedia) {
        heroes.remove(media)
    }

    fun attachList(media: HistoryMedia, listState: LazyListState) {
        lists[media] = listState
    }

    fun detachList(media: HistoryMedia) {
        lists.remove(media)
    }

    suspend fun scrollToTop(media: HistoryMedia) {
        lists[media]?.animateScrollToItem(0)
    }

    /** The page's list as a scroll target, so drags on the chrome over it can move it. */
    fun scrollState(media: HistoryMedia): ScrollableState? = lists[media]
}

val LocalHistoryTopBar = compositionLocalOf<HistoryTopBarState?> { null }
