package eu.kanade.tachiyomi.ui.reader.viewer

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput

fun Modifier.readerTapGestures(
    key: Any?,
    onTap: (Offset) -> Unit,
    onDoubleTap: (Offset) -> Unit = {},
    onLongTap: (Offset) -> Unit = {},
): Modifier = pointerInput(key) {
    detectTapGestures(
        onTap = onTap,
        onDoubleTap = onDoubleTap,
        onLongPress = onLongTap,
    )
}
