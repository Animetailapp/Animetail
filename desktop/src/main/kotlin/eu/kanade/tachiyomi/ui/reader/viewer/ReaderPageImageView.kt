package eu.kanade.tachiyomi.ui.reader.viewer

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import com.animetail.desktop.extensions.ReaderPageData
import eu.kanade.tachiyomi.network.NetworkHelper

@Composable
fun ReaderPageImageView(
    page: ReaderPageData,
    contentScale: ContentScale,
    cropBorders: Boolean,
    splitTallImages: Boolean,
    colorFilter: ColorFilter?,
    networkHelper: NetworkHelper?,
    modifier: Modifier = Modifier,
    dualPageSplitSide: Int? = null,
    onWideDetected: ((Boolean) -> Unit)? = null,
    fillMaxWidth: Boolean = false,
) {
    Box(modifier = modifier) {
        ReaderPageImage(
            page = page,
            contentScale = contentScale,
            cropBorders = cropBorders,
            colorFilter = colorFilter,
            networkHelper = networkHelper,
            fillMaxWidth = fillMaxWidth,
            splitTallImages = splitTallImages,
            dualPageSplitSide = dualPageSplitSide,
            onWideDetected = onWideDetected,
        )
    }
}
