package eu.kanade.domain.ui.model

enum class ThemeMode {
    LIGHT,
    DARK,
    SYSTEM,
}

fun setAppCompatDelegateThemeMode(@Suppress("UNUSED_PARAMETER") themeMode: ThemeMode) {
    // Desktop theme switching is driven reactively by Compose `AnimetailTheme`.
}
