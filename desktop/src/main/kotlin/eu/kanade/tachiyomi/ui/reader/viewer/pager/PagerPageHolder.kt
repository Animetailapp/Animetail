package eu.kanade.tachiyomi.ui.reader.viewer.pager

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.ui.reader.model.ReaderPage
import eu.kanade.tachiyomi.ui.reader.viewer.ReaderPageImageView

@Composable
fun PagerPageHolder(
    page: ReaderPage,
    contentScale: ContentScale,
    cropBorders: Boolean,
    splitTallImages: Boolean,
    colorFilter: ColorFilter?,
    networkHelper: NetworkHelper?,
    modifier: Modifier = Modifier,
) {
    val data = page.data ?: return
    ReaderPageImageView(
        page = data,
        contentScale = contentScale,
        cropBorders = cropBorders,
        splitTallImages = splitTallImages,
        colorFilter = colorFilter,
        networkHelper = networkHelper,
        modifier = modifier,
    )
}
