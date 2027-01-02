package eu.kanade.presentation.updates.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage

private const val SEEN_COVER_ALPHA = 0.5f

/** Hairline that separates a card from the background in both themes. */
internal fun Modifier.updateCardBorder(shape: Shape): Modifier =
    border(1.dp, Color.White.copy(alpha = 0.08f), shape)

/**
 * Cover filling the whole card, with a scrim at the bottom where the text sits. Dimmed when the update is
 * [seen].
 */
@Composable
internal fun UpdateFeatureBackground(
    cover: Any?,
    seen: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        AsyncImage(
            model = cover,
            contentDescription = null,
            modifier = Modifier
                .fillMaxSize()
                .alpha(if (seen) SEEN_COVER_ALPHA else 1f),
            contentScale = ContentScale.Crop,
            // Covers are portrait and wide cards crop most of the height; faces sit near the top.
            alignment = Alignment.TopCenter,
        )
        UpdateCoverScrim(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .fillMaxHeight(0.75f),
            bottomAlpha = 0.9f,
        )
    }
}
