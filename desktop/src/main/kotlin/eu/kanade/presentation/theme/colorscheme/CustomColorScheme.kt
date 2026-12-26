package eu.kanade.presentation.theme.colorscheme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import com.animetail.desktop.core.ThemeStyle
import com.animetail.desktop.ui.theme.generateSeedColorScheme

internal class CustomColorScheme(
    seed: Int,
    style: ThemeStyle = ThemeStyle.FIDELITY,
) : BaseColorScheme() {

    private val custom = CustomCompatColorScheme(seed, style)

    override val darkScheme: ColorScheme
        get() = custom.darkScheme

    override val lightScheme: ColorScheme
        get() = custom.lightScheme
}

internal class CustomCompatColorScheme(
    seed: Int,
    style: ThemeStyle = ThemeStyle.FIDELITY,
) : BaseColorScheme() {

    override val lightScheme: ColorScheme = generateColorSchemeFromSeed(
        seed = Color(seed),
        dark = false,
        style = style,
    )
    override val darkScheme: ColorScheme = generateColorSchemeFromSeed(
        seed = Color(seed),
        dark = true,
        style = style,
    )

    companion object {
        fun generateColorSchemeFromSeed(
            seed: Color,
            dark: Boolean,
            style: ThemeStyle = ThemeStyle.FIDELITY,
        ): ColorScheme = generateSeedColorScheme(
            seed = seed,
            isDark = dark,
            amoled = false,
            style = style,
        )
    }
}
