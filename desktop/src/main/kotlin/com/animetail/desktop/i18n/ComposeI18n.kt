package com.animetail.desktop.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

val LocalStrings = staticCompositionLocalOf<DesktopStrings> {
    LocaleManager.forLanguage("")
}

@Composable
fun ProvideDesktopStrings(
    languageTag: String,
    content: @Composable () -> Unit,
) {
    val strings = remember(languageTag) {
        LocaleManager.setLanguage(languageTag)
    }
    CompositionLocalProvider(
        LocalStrings provides strings,
        LocalLayoutDirection provides if (strings.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
    ) {
        content()
    }
}

@Composable
@ReadOnlyComposable
fun tr(key: String, vararg args: Any): String = LocalStrings.current.get(key, *args)

@Composable
@ReadOnlyComposable
fun stringRes(key: String, fallback: String, vararg args: Any): String =
    LocalStrings.current.getOrDefault(key, fallback, *args)

@Composable
@ReadOnlyComposable
fun pluralRes(key: String, quantity: Int, vararg args: Any): String =
    LocalStrings.current.plural(key, quantity, *args)

@Composable
fun rememberSupportedAppLanguages(): List<AppLanguageOption> {
    val strings = LocalStrings.current
    return remember(strings.languageTag, strings.locale) {
        LocaleManager.supportedAppLanguages(strings.locale)
    }
}
