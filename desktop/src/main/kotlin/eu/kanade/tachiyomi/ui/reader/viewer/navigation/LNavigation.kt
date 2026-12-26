package eu.kanade.tachiyomi.ui.reader.viewer.navigation

import eu.kanade.tachiyomi.ui.reader.viewer.TapAction

object LNavigation {
    fun getAction(nx: Float, ny: Float): TapAction = when {
        ny < 0.33f -> TapAction.PREV
        ny >= 0.66f -> TapAction.NEXT
        nx < 0.33f -> TapAction.PREV
        nx >= 0.66f -> TapAction.NEXT
        else -> TapAction.MENU
    }
}
