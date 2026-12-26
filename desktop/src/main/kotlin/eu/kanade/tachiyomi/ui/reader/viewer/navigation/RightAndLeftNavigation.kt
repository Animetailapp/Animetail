package eu.kanade.tachiyomi.ui.reader.viewer.navigation

import eu.kanade.tachiyomi.ui.reader.viewer.TapAction

object RightAndLeftNavigation {
    fun getAction(nx: Float, ny: Float): TapAction = when {
        nx < 0.33f -> TapAction.LEFT
        nx >= 0.66f -> TapAction.RIGHT
        else -> TapAction.MENU
    }
}
