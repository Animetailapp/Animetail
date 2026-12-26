package eu.kanade.tachiyomi.ui.reader.viewer.webgpu

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import eu.kanade.presentation.reader.PageIndicatorText

@Composable
fun ReaderChromePages(
    pageLabel: String,
    modifier: Modifier = Modifier,
) {
    PageIndicatorText(label = pageLabel, modifier = modifier)
}
