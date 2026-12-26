package eu.kanade.tachiyomi.ui.reader.viewer.navigation

import eu.kanade.tachiyomi.ui.reader.viewer.TapAction

object KindlishNavigation {
    fun getAction(nx: Float, ny: Float): TapAction = when {
        ny < 0.33f -> TapAction.MENU
        nx < 0.33f -> TapAction.PREV
        else -> TapAction.NEXT
    }
}
