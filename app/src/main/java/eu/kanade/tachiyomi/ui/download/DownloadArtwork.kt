package eu.kanade.tachiyomi.ui.download

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import eu.kanade.tachiyomi.data.coil.useBackground

internal val ArtworkForeground = Color(0xFFF8F7FC)

@Composable
internal fun DownloadArtwork(
    cover: Any,
    anime: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val base = if (anime) Color(0xFF09131E) else Color(0xFF1B1123)
    val shading = remember(base) {
        Brush.verticalGradient(
            0f to base.copy(alpha = 0.12f),
            0.40f to Color.Transparent,
            0.68f to base.copy(alpha = 0.73f),
            1f to base,
        )
    }
    Box(modifier.background(base)) {
        DownloadCover(cover, Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(shading))
        content()
    }
}

@Composable
internal fun DownloadHeroArtwork(
    title: DownloadedTitle,
    modifier: Modifier,
    contentScale: ContentScale = ContentScale.Fit,
) {
    val context = LocalContext.current
    val backdrop = title.backdrop
    val request = remember(context, backdrop) {
        backdrop?.let { ImageRequest.Builder(context).data(it).useBackground(true).build() }
    }
    // Saved so that the cover doesn't show up for a moment before the backdrop each time the screen comes back
    var backdropVisible by rememberSaveable(title.id) { mutableStateOf(false) }
    Box(modifier.clipToBounds()) {
        if (!backdropVisible) {
            AsyncImage(
                model = title.cover,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = contentScale,
            )
        }
        if (request != null) {
            AsyncImage(
                model = request,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = contentScale,
                onSuccess = { state ->
                    val image = state.result.image
                    backdropVisible = image.width > 1 && image.height > 1
                },
                onError = { backdropVisible = false },
            )
        }
    }
}

internal fun Modifier.downloadArtworkToolbar(gridState: LazyGridState, surface: Color): Modifier = drawBehind {
    val progress = if (gridState.firstVisibleItemIndex == 0) {
        (gridState.firstVisibleItemScrollOffset / (size.height + 24.dp.toPx())).coerceIn(0f, 1f)
    } else {
        1f
    }
    val topAlpha = 0.62f + 0.38f * progress
    val middleAlpha = 0.54f + 0.46f * progress
    drawRect(
        Brush.verticalGradient(
            0f to surface.copy(alpha = topAlpha),
            0.66f to surface.copy(alpha = middleAlpha),
            1f to surface.copy(alpha = progress),
            endY = size.height,
        ),
    )
}
