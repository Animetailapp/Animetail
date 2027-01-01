package eu.kanade.presentation.reader

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import eu.kanade.tachiyomi.ui.reader.viewer.TapZoneMode

@Composable
fun ReaderNavigationOverlay(
    mode: TapZoneMode,
    visible: Boolean,
    modifier: Modifier = Modifier,
) {
    if (!visible || mode == TapZoneMode.DISABLED) return
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val prevColor = Color(0x284CAF50)
        val nextColor = Color(0x282196F3)
        val menuColor = Color(0x28FFFFFF)
        val borderColor = Color(0x66FFFFFF)

        when (mode) {
            TapZoneMode.L_SHAPED -> {
                drawRect(prevColor, Offset.Zero, Size(w, h * 0.33f))
                drawRect(prevColor, Offset(0f, h * 0.33f), Size(w * 0.33f, h * 0.33f))
                drawRect(menuColor, Offset(w * 0.33f, h * 0.33f), Size(w * 0.34f, h * 0.33f))
                drawRect(nextColor, Offset(w * 0.67f, h * 0.33f), Size(w * 0.33f, h * 0.33f))
                drawRect(nextColor, Offset(0f, h * 0.66f), Size(w, h * 0.34f))
            }

            TapZoneMode.EDGE -> {
                drawRect(nextColor, Offset.Zero, Size(w * 0.33f, h))
                drawRect(menuColor, Offset(w * 0.33f, 0f), Size(w * 0.34f, h * 0.66f))
                drawRect(prevColor, Offset(w * 0.33f, h * 0.66f), Size(w * 0.34f, h * 0.34f))
                drawRect(nextColor, Offset(w * 0.67f, 0f), Size(w * 0.33f, h))
            }

            TapZoneMode.RIGHT_AND_LEFT -> {
                drawRect(prevColor, Offset.Zero, Size(w * 0.33f, h))
                drawRect(menuColor, Offset(w * 0.33f, 0f), Size(w * 0.34f, h))
                drawRect(nextColor, Offset(w * 0.67f, 0f), Size(w * 0.33f, h))
            }

            TapZoneMode.KINDLISH -> {
                drawRect(menuColor, Offset.Zero, Size(w, h * 0.33f))
                drawRect(prevColor, Offset(0f, h * 0.33f), Size(w * 0.33f, h * 0.67f))
                drawRect(nextColor, Offset(w * 0.33f, h * 0.33f), Size(w * 0.67f, h * 0.67f))
            }

            TapZoneMode.DISABLED -> Unit
        }
        drawLine(borderColor, Offset(w * 0.33f, 0f), Offset(w * 0.33f, h), strokeWidth = 1.5f)
        drawLine(borderColor, Offset(w * 0.67f, 0f), Offset(w * 0.67f, h), strokeWidth = 1.5f)
    }
}
