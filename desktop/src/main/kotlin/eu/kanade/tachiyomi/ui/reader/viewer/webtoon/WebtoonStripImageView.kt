package eu.kanade.tachiyomi.ui.reader.viewer.webtoon

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import com.animetail.desktop.extensions.ReaderPageData
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.ui.reader.viewer.ReaderPageImageView

@Composable
fun WebtoonStripImageView(
    page: ReaderPageData,
    contentScale: ContentScale,
    cropBorders: Boolean,
    splitTallImages: Boolean,
    colorFilter: ColorFilter?,
    networkHelper: NetworkHelper?,
    modifier: Modifier = Modifier,
) {
    ReaderPageImageView(
        page = page,
        contentScale = contentScale,
        cropBorders = cropBorders,
        splitTallImages = splitTallImages,
        colorFilter = colorFilter,
        networkHelper = networkHelper,
        fillMaxWidth = true,
        modifier = modifier,
    )
}
