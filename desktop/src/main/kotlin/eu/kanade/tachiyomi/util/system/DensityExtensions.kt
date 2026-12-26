package eu.kanade.tachiyomi.util.system

import java.awt.GraphicsEnvironment
import java.awt.Toolkit

/**
 * Converts dp to px using the desktop display DPI scale (96 dpi = 1.0x baseline).
 */
val Int.dpToPx: Int
    get() {
        val density = try {
            if (GraphicsEnvironment.isHeadless()) {
                1f
            } else {
                (Toolkit.getDefaultToolkit().screenResolution / 96f).coerceAtLeast(1f)
            }
        } catch (_: Throwable) {
            1f
        }
        return (this * density).toInt()
    }
