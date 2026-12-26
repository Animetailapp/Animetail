package eu.kanade.presentation.theme.colorscheme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import com.animetail.desktop.core.ThemeStyle
import com.animetail.desktop.ui.theme.generateSeedColorScheme
import java.awt.Toolkit

internal class MonetColorScheme(
    seedColor: Color? = detectDesktopAccentColor(),
) : BaseColorScheme() {

    private val monet: BaseColorScheme = if (seedColor != null) {
        MonetCompatColorScheme(seedColor)
    } else {
        TachiyomiColorScheme
    }

    override val darkScheme: ColorScheme
        get() = monet.darkScheme

    override val lightScheme: ColorScheme
        get() = monet.lightScheme

    companion object {
        fun detectDesktopAccentColor(): Color? = runCatching {
            val raw = Toolkit.getDefaultToolkit().getDesktopProperty("win.dwm.colorizationColor")
            when (raw) {
                is java.awt.Color -> Color(raw.red, raw.green, raw.blue)
                is Number -> Color(raw.toInt() or 0xFF000000.toInt())
                else -> null
            }
        }.getOrNull()
    }
}

internal class MonetCompatColorScheme(seed: Color) : BaseColorScheme() {
    override val lightScheme: ColorScheme = generateColorSchemeFromSeed(seed = seed, dark = false)
    override val darkScheme: ColorScheme = generateColorSchemeFromSeed(seed = seed, dark = true)

    companion object {
        fun generateColorSchemeFromSeed(seed: Color, dark: Boolean): ColorScheme =
            generateSeedColorScheme(
                seed = seed,
                isDark = dark,
                amoled = false,
                style = ThemeStyle.EXPRESSIVE,
            )
    }
}
