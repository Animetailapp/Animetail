package eu.kanade.tachiyomi.ui.base.delegate

import eu.kanade.domain.ui.model.ThemeMode

interface ThemingDelegate {
    fun resolveDarkTheme(mode: ThemeMode, systemDark: Boolean): Boolean = when (mode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
}

class ThemingDelegateImpl : ThemingDelegate
