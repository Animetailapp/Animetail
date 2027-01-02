package eu.kanade.presentation.history.components.hero

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import eu.kanade.domain.history.HistoryBannerArt
import eu.kanade.domain.history.pageArtAlpha
import eu.kanade.presentation.history.components.HistoryArtwork
import eu.kanade.presentation.history.components.isArtworkBlurSupported

private const val CROSSFADE_MILLIS = 450
private val ArtBlur = 20.dp

// Without blur the art competes more with the text on it, so it is dimmed further.
private val ArtDim = Color.Black.copy(alpha = if (isArtworkBlurSupported) 0.3f else 0.42f)

/**
 * Blurred, dimmed art of the centered carousel title behind the status bar, top bar and hero, fading into the
 * surface at the bottom so the sharp cards stand out on it. It trails the scroll and fades with it, and fades with
 * [pageDistance] while the tab pager moves, so switching tabs crossfades the two pages' art.
 */
@Composable
fun HistoryHeroBackdrop(
    art: HistoryBannerArt,
    scroll: HeroScrollState,
    pageDistance: () -> Float,
    modifier: Modifier = Modifier,
) {
    val surface = MaterialTheme.colorScheme.surface
    val shade = remember(surface) {
        Brush.verticalGradient(
            0f to Color.Black.copy(alpha = 0.1f),
            0.4f to Color.Transparent,
            0.65f to surface.copy(alpha = 0.6f),
            1f to surface,
        )
    }
    Box(
        modifier.graphicsLayer {
            // No parallax: a lagging art would stay on screen as an empty blur below the hero that already left.
            translationY = -scroll.scrolled.toFloat()
            alpha = (1f - scroll.progress) * pageArtAlpha(pageDistance())
        },
    ) {
        HistoryArtwork(
            art = art,
            coverBlur = ArtBlur,
            backdropBlur = ArtBlur,
            alignment = Alignment.TopCenter,
            crossfadeMillis = CROSSFADE_MILLIS,
        )
        Box(Modifier.fillMaxSize().background(ArtDim).background(shade))
    }
}
