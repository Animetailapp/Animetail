package eu.kanade.tachiyomi.util.view

import java.awt.Frame
import java.awt.Window

object DesktopWindowHelper {
    fun setAlwaysOnTop(window: Window, enabled: Boolean) {
        runCatching { window.isAlwaysOnTop = enabled }
    }

    fun isMaximized(frame: Frame): Boolean = (frame.extendedState and Frame.MAXIMIZED_BOTH) != 0
}
