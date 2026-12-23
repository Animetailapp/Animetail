package eu.kanade.presentation.history.components.card

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import eu.kanade.domain.history.HistoryBannerArt
import eu.kanade.presentation.history.components.HistoryArtwork
import eu.kanade.presentation.history.components.isArtworkBlurSupported

/** Artwork strip at the top of a title card, darkened slightly and fading into the card color. */
@Composable
fun HistoryTitleBanner(
    art: HistoryBannerArt,
    modifier: Modifier = Modifier,
) {
    val cardColor = MaterialTheme.colorScheme.surfaceContainerLow
    // A cover can't be blurred before Android 12, so it gets a stronger wash to hide the upscaling.
    val coverWash = art is HistoryBannerArt.BlurredCover && !isArtworkBlurSupported
    val shade = remember(cardColor, coverWash) {
        Brush.verticalGradient(
            0f to Color.Black.copy(alpha = 0.25f),
            0.5f to cardColor.copy(alpha = if (coverWash) 0.6f else 0.2f),
            1f to cardColor,
        )
    }
    Box(modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
        HistoryArtwork(art = art, coverBlur = 8.dp)
        Box(Modifier.fillMaxSize().background(shade))
    }
}
