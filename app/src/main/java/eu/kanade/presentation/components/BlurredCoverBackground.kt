package eu.kanade.presentation.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage

/**
 * Card background made of the cover itself: blurred and darkened over the whole area, with the sharp
 * cover on the end side fading into it. Meant for cards that draw light text on top.
 *
 * @param coverData anything Coil can load.
 * @param sharpFraction share of the width taken by the sharp cover.
 */
@Composable
fun BlurredCoverBackground(
    coverData: Any?,
    modifier: Modifier = Modifier,
    sharpFraction: Float = 0.45f,
) {
    Box(modifier = modifier.fillMaxSize()) {
        BlurredCover(coverData, scrim = Color.Black.copy(alpha = 0.55f), modifier = Modifier.fillMaxSize())
        AsyncImage(
            model = coverData,
            contentDescription = null,
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(sharpFraction)
                .align(Alignment.CenterEnd)
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    drawRect(
                        brush = Brush.horizontalGradient(0f to Color.Transparent, 0.35f to Color.Black),
                        blendMode = BlendMode.DstIn,
                    )
                },
            contentScale = ContentScale.Crop,
        )
    }
}

/** The cover blurred over the whole area, under a [scrim] that keeps what is drawn on top readable. */
@Composable
fun BlurredCover(coverData: Any?, scrim: Color, modifier: Modifier = Modifier) {
    Box(modifier = modifier) {
        // Below API 31 there is no blur; the scrim alone keeps the text readable.
        val blur = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Modifier.blur(32.dp) else Modifier
        AsyncImage(
            model = coverData,
            contentDescription = null,
            modifier = Modifier.fillMaxSize().then(blur),
            contentScale = ContentScale.Crop,
        )
        Box(modifier = Modifier.fillMaxSize().background(scrim))
    }
}
