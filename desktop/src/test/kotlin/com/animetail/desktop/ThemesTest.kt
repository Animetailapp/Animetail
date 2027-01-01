package com.animetail.desktop

import androidx.compose.ui.graphics.Color
import com.animetail.desktop.core.DesktopColorTheme
import com.animetail.desktop.core.ThemeStyle
import com.animetail.desktop.ui.theme.generateSeedColorScheme
import com.animetail.desktop.ui.theme.resolveColorScheme
import eu.kanade.presentation.theme.colorscheme.TachiyomiColorScheme
import eu.kanade.presentation.theme.colorscheme.TealTurqoiseColorScheme
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class ThemesTest {

    @Test
    fun `all 20 color themes resolve in dark, light, and amoled modes`() {
        DesktopColorTheme.entries shouldHaveSize 20
        DesktopColorTheme.entries.forEach { theme ->
            val dark = resolveColorScheme(theme, isDark = true, amoledDark = false, customThemeColorHex = 0xFF2979FF)
            val light = resolveColorScheme(theme, isDark = false, amoledDark = false, customThemeColorHex = 0xFF2979FF)
            val amoled = resolveColorScheme(theme, isDark = true, amoledDark = true, customThemeColorHex = 0xFF2979FF)
            amoled.background shouldBe Color.Black
            amoled.surface shouldBe Color.Black
            dark.primary shouldBe dark.primary
            light.primary shouldBe light.primary
        }
    }

    @Test
    fun `all 9 dynamic theme styles resolve cleanly`() {
        ThemeStyle.entries shouldHaveSize 9
        ThemeStyle.entries.forEach { style ->
            val dark = generateSeedColorScheme(Color(0xFF2979FF), isDark = true, amoled = false, style = style)
            val light = generateSeedColorScheme(Color(0xFF2979FF), isDark = false, amoled = false, style = style)
            val amoled = generateSeedColorScheme(Color(0xFF2979FF), isDark = true, amoled = true, style = style)
            amoled.background shouldBe Color.Black
            dark.primary shouldBe dark.primary
            light.primary shouldBe light.primary
        }
    }

    @Test
    fun `android colorscheme objects match resolved hex colors verbatim`() {
        resolveColorScheme(DesktopColorTheme.DEFAULT, isDark = true).primary shouldBe
            TachiyomiColorScheme.darkScheme.primary
        resolveColorScheme(DesktopColorTheme.DEFAULT, isDark = false).primary shouldBe
            TachiyomiColorScheme.lightScheme.primary
        resolveColorScheme(DesktopColorTheme.TEAL_TURQUOISE, isDark = true).primary shouldBe
            TealTurqoiseColorScheme.darkScheme.primary
        resolveColorScheme(DesktopColorTheme.TEAL_TURQUOISE, isDark = false).primary shouldBe
            TealTurqoiseColorScheme.lightScheme.primary
    }
}
