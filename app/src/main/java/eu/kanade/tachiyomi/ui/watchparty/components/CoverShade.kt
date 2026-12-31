package eu.kanade.tachiyomi.ui.watchparty.components

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/** Behind the text over a cover. White is readable over any of them with it, in both themes. */
internal val CoverShade = Brush.verticalGradient(0f to Color.Transparent, 1f to Color.Black.copy(alpha = .85f))
