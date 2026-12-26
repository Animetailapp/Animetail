package eu.kanade.tachiyomi.ui.reader.viewer.navigation

import eu.kanade.tachiyomi.ui.reader.viewer.TapAction

object EdgeNavigation {
    fun getAction(nx: Float, ny: Float): TapAction = when {
        nx < 0.33f || nx >= 0.66f -> TapAction.NEXT
        ny >= 0.66f -> TapAction.PREV
        else -> TapAction.MENU
    }
}
