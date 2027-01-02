package eu.kanade.presentation.history.components

import android.os.Build
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.memory.MemoryCache
import coil3.request.ImageRequest
import coil3.request.crossfade
import eu.kanade.domain.history.HistoryBannerArt
import eu.kanade.tachiyomi.data.coil.useBackground

/** Blur only renders from Android 12; older versions get a darker scrim from the caller instead. */
val isArtworkBlurSupported: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

/**
 * Fills its bounds with [art]. A cover is stretched well past its size to fill a wide box, so it is blurred by
 * [coverBlur]; a backdrop is already wide and only blurred by [backdropBlur]. A backdrop that fails to load falls back
 * to the blurred cover of the same title. When [art] changes, the previous image stays until the new one loads and
 * then crossfades into it over [crossfadeMillis].
 */
@Composable
fun HistoryArtwork(
    art: HistoryBannerArt,
    coverBlur: Dp,
    modifier: Modifier = Modifier,
    backdropBlur: Dp = 0.dp,
    alignment: Alignment = Alignment.Center,
    crossfadeMillis: Int = DEFAULT_CROSSFADE_MILLIS,
) {
    val context = LocalContext.current
    var backdropFailed by remember(art) { mutableStateOf(false) }
    var shownImage by remember { mutableStateOf<MemoryCache.Key?>(null) }
    val showBackdrop = art is HistoryBannerArt.Backdrop && !backdropFailed
    val request = remember(art, showBackdrop) {
        ImageRequest.Builder(context)
            .data(art.data)
            .useBackground(showBackdrop)
            .placeholderMemoryCacheKey(shownImage)
            .crossfade(crossfadeMillis)
            .build()
    }
    AsyncImage(
        model = request,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        alignment = alignment,
        onSuccess = { shownImage = it.result.memoryCacheKey },
        onError = { if (showBackdrop) backdropFailed = true },
        modifier = modifier
            .clipToBounds()
            .fillMaxSize()
            .blur(if (showBackdrop) backdropBlur else coverBlur),
    )
}

private const val DEFAULT_CROSSFADE_MILLIS = 300
