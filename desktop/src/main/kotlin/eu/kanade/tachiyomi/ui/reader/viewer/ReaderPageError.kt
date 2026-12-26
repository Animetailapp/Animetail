package eu.kanade.tachiyomi.ui.reader.viewer

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import eu.kanade.presentation.reader.ReaderError

@Composable
fun ReaderPageError(
    message: String,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier) {
        ReaderError(message = message)
    }
}
