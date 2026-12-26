package eu.kanade.tachiyomi.ui.reader.viewer.webtoon

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.ui.reader.model.ReaderPage

@Composable
fun WebtoonPageHolder(
    page: ReaderPage,
    cropBorders: Boolean,
    splitTallImages: Boolean,
    colorFilter: ColorFilter?,
    networkHelper: NetworkHelper?,
    modifier: Modifier = Modifier,
) {
    val data = page.data ?: return
    WebtoonBaseHolder(modifier = modifier) {
        WebtoonStripImageView(
            page = data,
            contentScale = ContentScale.FillWidth,
            cropBorders = cropBorders,
            splitTallImages = splitTallImages,
            colorFilter = colorFilter,
            networkHelper = networkHelper,
        )
    }
}
