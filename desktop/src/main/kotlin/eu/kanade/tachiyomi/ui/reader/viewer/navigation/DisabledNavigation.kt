package eu.kanade.tachiyomi.ui.reader.viewer.navigation

import eu.kanade.tachiyomi.ui.reader.viewer.TapAction

object DisabledNavigation {
    fun getAction(nx: Float, ny: Float): TapAction = TapAction.MENU
}
