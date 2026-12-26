package eu.kanade.presentation.reader.appbars

import androidx.compose.ui.graphics.Color

fun readerOverlayScrimColor(alpha: Float = 0.72f): Color = Color.Black.copy(alpha = alpha)

fun formatReaderPageIndicator(currentPage: Int, totalPages: Int, pairSecond: Int? = null): String = when {
    totalPages <= 0 -> "0 / 0"
    pairSecond != null -> "${currentPage + 1}-${pairSecond + 1} / $totalPages"
    else -> "${(currentPage + 1).coerceIn(1, totalPages)} / $totalPages"
}
