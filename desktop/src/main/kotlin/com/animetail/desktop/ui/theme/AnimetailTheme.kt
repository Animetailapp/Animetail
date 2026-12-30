package com.animetail.desktop.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.animetail.desktop.core.DesktopColorTheme
import com.animetail.desktop.core.DesktopThemeMode
import com.animetail.desktop.core.ThemeStyle
import eu.kanade.presentation.theme.colorscheme.CloudflareColorScheme
import eu.kanade.presentation.theme.colorscheme.CottoncandyColorScheme
import eu.kanade.presentation.theme.colorscheme.DoomColorScheme
import eu.kanade.presentation.theme.colorscheme.GreenAppleColorScheme
import eu.kanade.presentation.theme.colorscheme.LavenderColorScheme
import eu.kanade.presentation.theme.colorscheme.MatrixColorScheme
import eu.kanade.presentation.theme.colorscheme.MidnightDuskColorScheme
import eu.kanade.presentation.theme.colorscheme.MochaColorScheme
import eu.kanade.presentation.theme.colorscheme.MonochromeColorScheme
import eu.kanade.presentation.theme.colorscheme.NordColorScheme
import eu.kanade.presentation.theme.colorscheme.SapphireColorScheme
import eu.kanade.presentation.theme.colorscheme.StrawberryColorScheme
import eu.kanade.presentation.theme.colorscheme.TachiyomiColorScheme
import eu.kanade.presentation.theme.colorscheme.TakoColorScheme
import eu.kanade.presentation.theme.colorscheme.TealTurqoiseColorScheme
import eu.kanade.presentation.theme.colorscheme.TidalWaveColorScheme
import eu.kanade.presentation.theme.colorscheme.TokyoNightColorScheme
import eu.kanade.presentation.theme.colorscheme.YinYangColorScheme
import eu.kanade.presentation.theme.colorscheme.YotsubaColorScheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URI
import java.util.Collections
import javax.imageio.ImageIO
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

const val DISABLED_ALPHA = 0.38f
const val SECONDARY_ALPHA = 0.78f

val ColorScheme.active: Color
    get() = if (background.luminance() < 0.5f) Color(255, 235, 59) else Color(255, 193, 7)

fun ColorScheme.palerSurface(): Color {
    val hsl = colorToHsl(surface)
    val delta = if (background.luminance() < 0.5f) -0.05f else 0.02f
    return hslToColor(hsl[0], hsl[1], (hsl[2] + delta).coerceIn(0f, 1f))
}

private fun applyAmoled(scheme: ColorScheme): ColorScheme = scheme.copy(
    background = Color.Black,
    onBackground = Color.White,
    surface = Color.Black,
    onSurface = Color.White,
    surfaceVariant = Color(0xFF0C0C0C),
    surfaceContainerLowest = Color(0xFF0C0C0C),
    surfaceContainerLow = Color(0xFF0C0C0C),
    surfaceContainer = Color(0xFF0C0C0C),
    surfaceContainerHigh = Color(0xFF131313),
    surfaceContainerHighest = Color(0xFF1B1B1B),
)

private fun hslToColor(h: Float, s: Float, l: Float): Color {
    val hue = ((h % 360f) + 360f) % 360f
    val sat = s.coerceIn(0f, 1f)
    val lig = l.coerceIn(0f, 1f)
    val c = (1f - abs(2f * lig - 1f)) * sat
    val x = c * (1f - abs((hue / 60f) % 2f - 1f))
    val m = lig - c / 2f
    val (r1, g1, b1) = when {
        hue < 60f -> Triple(c, x, 0f)
        hue < 120f -> Triple(x, c, 0f)
        hue < 180f -> Triple(0f, c, x)
        hue < 240f -> Triple(0f, x, c)
        hue < 300f -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    return Color(
        red = (r1 + m).coerceIn(0f, 1f),
        green = (g1 + m).coerceIn(0f, 1f),
        blue = (b1 + m).coerceIn(0f, 1f),
        alpha = 1f,
    )
}

private fun colorToHsl(color: Color): FloatArray {
    val r = color.red
    val g = color.green
    val b = color.blue
    val maxC = max(r, max(g, b))
    val minC = min(r, min(g, b))
    val delta = maxC - minC
    val l = (maxC + minC) / 2f
    val s = if (delta == 0f) 0f else delta / (1f - abs(2f * l - 1f))
    val h = when {
        delta == 0f -> 0f
        maxC == r -> 60f * (((g - b) / delta) % 6f)
        maxC == g -> 60f * (((b - r) / delta) + 2f)
        else -> 60f * (((r - g) / delta) + 4f)
    }
    return floatArrayOf(((h % 360f) + 360f) % 360f, s, l)
}

fun generateSeedColorScheme(
    seed: Color,
    isDark: Boolean,
    amoled: Boolean = false,
    style: ThemeStyle = ThemeStyle.TONAL_SPOT,
): ColorScheme {
    val hsl = colorToHsl(seed)
    val baseH = hsl[0]
    val rawS = hsl[1]
    val (h, s, secondaryH, secondarySMul, tertiaryH, tertiarySMul, neutralS) = when (style) {
        ThemeStyle.NEUTRAL -> StyleParams(
            baseH,
            rawS.coerceIn(0.10f, 0.25f),
            baseH,
            0.6f,
            (baseH + 30f) % 360f,
            0.5f,
            0.03f,
        )

        ThemeStyle.VIBRANT -> StyleParams(
            baseH,
            rawS.coerceIn(0.60f, 0.98f),
            (baseH + 18f) % 360f,
            0.75f,
            (baseH + 48f) % 360f,
            0.80f,
            0.12f,
        )

        ThemeStyle.EXPRESSIVE -> StyleParams(
            baseH,
            rawS.coerceIn(0.55f, 0.92f),
            (baseH + 120f) % 360f,
            0.55f,
            (baseH + 240f) % 360f,
            0.70f,
            0.10f,
        )

        ThemeStyle.RAINBOW -> StyleParams(
            baseH,
            rawS.coerceIn(0.50f, 0.88f),
            (baseH + 60f) % 360f,
            0.65f,
            (baseH + 180f) % 360f,
            0.70f,
            0.02f,
        )

        ThemeStyle.FRUIT_SALAD -> StyleParams(
            baseH,
            rawS.coerceIn(0.55f, 0.92f),
            (baseH + 30f) % 360f,
            0.70f,
            (baseH + 300f) % 360f,
            0.75f,
            0.08f,
        )

        ThemeStyle.MONOCHROME -> StyleParams(baseH, 0f, baseH, 0f, baseH, 0f, 0f)

        ThemeStyle.FIDELITY -> StyleParams(
            baseH,
            rawS.coerceIn(0.15f, 0.98f),
            (baseH + 12f) % 360f,
            0.65f,
            (baseH + 36f) % 360f,
            0.70f,
            (rawS * 0.16f).coerceIn(0.03f, 0.16f),
        )

        ThemeStyle.CONTENT -> StyleParams(
            baseH,
            rawS.coerceIn(0.18f, 0.95f),
            baseH,
            0.55f,
            (baseH + 45f) % 360f,
            0.60f,
            (
                rawS *
                    0.18f
                ).coerceIn(0.04f, 0.18f),
        )

        ThemeStyle.TONAL_SPOT -> StyleParams(
            baseH,
            rawS.coerceIn(0.28f, 0.85f),
            (baseH + 24f) % 360f,
            0.55f,
            (baseH + 60f) % 360f,
            0.65f,
            (rawS * 0.14f).coerceIn(0.04f, 0.14f),
        )
    }

    val base = if (isDark) {
        darkColorScheme(
            primary = hslToColor(h, s, 0.78f),
            onPrimary = hslToColor(h, s, 0.16f),
            primaryContainer = hslToColor(h, (s * 0.9f), 0.28f),
            onPrimaryContainer = hslToColor(h, s, 0.90f),
            inversePrimary = hslToColor(h, s, 0.42f),
            secondary = hslToColor(secondaryH, s * secondarySMul, 0.78f),
            onSecondary = hslToColor(secondaryH, s * secondarySMul, 0.18f),
            secondaryContainer = hslToColor(secondaryH, s * (secondarySMul * 0.9f), 0.28f),
            onSecondaryContainer = hslToColor(secondaryH, s * secondarySMul, 0.90f),
            tertiary = hslToColor(tertiaryH, s * tertiarySMul, 0.76f),
            onTertiary = hslToColor(tertiaryH, s * tertiarySMul, 0.16f),
            tertiaryContainer = hslToColor(tertiaryH, s * (tertiarySMul * 0.85f), 0.28f),
            onTertiaryContainer = hslToColor(tertiaryH, s * tertiarySMul, 0.90f),
            background = hslToColor(h, neutralS, 0.08f),
            onBackground = hslToColor(h, neutralS, 0.90f),
            surface = hslToColor(h, neutralS, 0.08f),
            onSurface = hslToColor(h, neutralS, 0.90f),
            surfaceVariant = hslToColor(h, neutralS * 1.4f, 0.18f),
            onSurfaceVariant = hslToColor(h, neutralS * 1.1f, 0.78f),
            surfaceTint = hslToColor(h, s, 0.78f),
            inverseSurface = hslToColor(h, neutralS, 0.90f),
            inverseOnSurface = hslToColor(h, neutralS, 0.12f),
            outline = hslToColor(h, neutralS * 1.2f, 0.56f),
            outlineVariant = hslToColor(h, neutralS * 1.2f, 0.28f),
            surfaceContainerLowest = hslToColor(h, neutralS, 0.05f),
            surfaceContainerLow = hslToColor(h, neutralS, 0.10f),
            surfaceContainer = hslToColor(h, neutralS, 0.13f),
            surfaceContainerHigh = hslToColor(h, neutralS, 0.17f),
            surfaceContainerHighest = hslToColor(h, neutralS, 0.21f),
        )
    } else {
        lightColorScheme(
            primary = hslToColor(h, s, 0.40f),
            onPrimary = Color.White,
            primaryContainer = hslToColor(h, s, 0.90f),
            onPrimaryContainer = hslToColor(h, s, 0.12f),
            inversePrimary = hslToColor(h, s, 0.78f),
            secondary = hslToColor(secondaryH, s * secondarySMul, 0.42f),
            onSecondary = Color.White,
            secondaryContainer = hslToColor(secondaryH, s * secondarySMul, 0.90f),
            onSecondaryContainer = hslToColor(secondaryH, s * secondarySMul, 0.14f),
            tertiary = hslToColor(tertiaryH, s * tertiarySMul, 0.40f),
            onTertiary = Color.White,
            tertiaryContainer = hslToColor(tertiaryH, s * tertiarySMul, 0.90f),
            onTertiaryContainer = hslToColor(tertiaryH, s * tertiarySMul, 0.14f),
            background = hslToColor(h, neutralS, 0.98f),
            onBackground = hslToColor(h, neutralS, 0.11f),
            surface = hslToColor(h, neutralS, 0.98f),
            onSurface = hslToColor(h, neutralS, 0.11f),
            surfaceVariant = hslToColor(h, neutralS * 1.4f, 0.92f),
            onSurfaceVariant = hslToColor(h, neutralS * 1.2f, 0.30f),
            surfaceTint = hslToColor(h, s, 0.40f),
            inverseSurface = hslToColor(h, neutralS, 0.19f),
            inverseOnSurface = hslToColor(h, neutralS, 0.94f),
            outline = hslToColor(h, neutralS * 1.2f, 0.46f),
            outlineVariant = hslToColor(h, neutralS * 1.2f, 0.80f),
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = hslToColor(h, neutralS, 0.96f),
            surfaceContainer = hslToColor(h, neutralS, 0.94f),
            surfaceContainerHigh = hslToColor(h, neutralS, 0.91f),
            surfaceContainerHighest = hslToColor(h, neutralS, 0.88f),
        )
    }
    return if (isDark && amoled) applyAmoled(base) else base
}

private data class StyleParams(
    val h: Float,
    val s: Float,
    val secondaryH: Float,
    val secondarySMul: Float,
    val tertiaryH: Float,
    val tertiarySMul: Float,
    val neutralS: Float,
)

private fun blendColor(base: Color, overlay: Color, ratio: Float): Color {
    val r = ratio.coerceIn(0f, 1f)
    return Color(
        red = base.red * (1f - r) + overlay.red * r,
        green = base.green * (1f - r) + overlay.green * r,
        blue = base.blue * (1f - r) + overlay.blue * r,
        alpha = 1f,
    )
}

/**
 * Ensures every Android theme has a cohesive Material 3 surfaceContainer* elevation hierarchy
 * derived from its own surface & primary tint (skipping themes that already define distinct tones).
 */
private fun ensureSurfaceHierarchy(scheme: ColorScheme, isDark: Boolean): ColorScheme {
    if (scheme.surfaceContainerLowest != scheme.surfaceContainer &&
        scheme.surfaceContainer != scheme.surfaceContainerHighest
    ) {
        return scheme
    }
    val tint = scheme.primary
    val on = scheme.onSurface
    val s = scheme.surface
    return if (isDark) {
        val lowest = blendColor(s, Color.Black, 0.30f)
        val low = blendColor(blendColor(s, on, 0.03f), tint, 0.02f)
        val mid = blendColor(blendColor(s, on, 0.06f), tint, 0.03f)
        val high = blendColor(blendColor(s, on, 0.09f), tint, 0.04f)
        val highest = blendColor(blendColor(s, on, 0.13f), tint, 0.05f)
        scheme.copy(
            surfaceContainerLowest = lowest,
            surfaceContainerLow = low,
            surfaceContainer = mid,
            surfaceContainerHigh = high,
            surfaceContainerHighest = highest,
        )
    } else {
        val lowest = Color.White
        val low = blendColor(blendColor(s, on, 0.02f), tint, 0.015f)
        val mid = blendColor(blendColor(s, on, 0.04f), tint, 0.025f)
        val high = blendColor(blendColor(s, on, 0.065f), tint, 0.035f)
        val highest = blendColor(blendColor(s, on, 0.09f), tint, 0.045f)
        scheme.copy(
            surfaceContainerLowest = lowest,
            surfaceContainerLow = low,
            surfaceContainer = mid,
            surfaceContainerHigh = high,
            surfaceContainerHighest = highest,
        )
    }
}

fun resolveColorScheme(
    colorTheme: DesktopColorTheme,
    isDark: Boolean,
    amoledDark: Boolean = false,
    customThemeColorHex: Long = 0xFF2979FF,
    customThemeStyle: ThemeStyle = ThemeStyle.TONAL_SPOT,
): ColorScheme {
    if (colorTheme == DesktopColorTheme.CUSTOM) {
        return generateSeedColorScheme(
            Color(customThemeColorHex),
            isDark,
            amoledDark,
            customThemeStyle,
        )
    }
    val androidScheme = when (colorTheme) {
        DesktopColorTheme.DEFAULT -> TachiyomiColorScheme
        DesktopColorTheme.CLOUDFLARE -> CloudflareColorScheme
        DesktopColorTheme.COTTONCANDY -> CottoncandyColorScheme
        DesktopColorTheme.DOOM -> DoomColorScheme
        DesktopColorTheme.GREEN_APPLE -> GreenAppleColorScheme
        DesktopColorTheme.LAVENDER -> LavenderColorScheme
        DesktopColorTheme.MATRIX -> MatrixColorScheme
        DesktopColorTheme.MIDNIGHT_DUSK -> MidnightDuskColorScheme
        DesktopColorTheme.MOCHA -> MochaColorScheme
        DesktopColorTheme.MONOCHROME -> MonochromeColorScheme
        DesktopColorTheme.NORD -> NordColorScheme
        DesktopColorTheme.SAPPHIRE -> SapphireColorScheme
        DesktopColorTheme.STRAWBERRY -> StrawberryColorScheme
        DesktopColorTheme.TAKO -> TakoColorScheme
        DesktopColorTheme.TEAL_TURQUOISE -> TealTurqoiseColorScheme
        DesktopColorTheme.TIDAL_WAVE -> TidalWaveColorScheme
        DesktopColorTheme.TOKYO_NIGHT -> TokyoNightColorScheme
        DesktopColorTheme.YIN_YANG -> YinYangColorScheme
        DesktopColorTheme.YOTSUBA -> YotsubaColorScheme
        DesktopColorTheme.CUSTOM -> error("Handled above")
    }
    val resolved = androidScheme.getColorScheme(
        isDark = isDark,
        isAmoled = amoledDark,
        overrideDarkSurfaceContainers = true,
    )
    return if (isDark && amoledDark) resolved else ensureSurfaceHierarchy(resolved, isDark)
}

@Composable
fun AnimetailTheme(
    colorTheme: DesktopColorTheme,
    themeMode: DesktopThemeMode,
    amoledDark: Boolean = false,
    customThemeColorHex: Long = 0xFF2979FF,
    customThemeStyle: ThemeStyle = ThemeStyle.TONAL_SPOT,
    systemIsDark: Boolean = true,
    content: @Composable () -> Unit,
) {
    val isDark = themeMode.isDark(systemIsDark)
    val finalScheme = resolveColorScheme(
        colorTheme = colorTheme,
        isDark = isDark,
        amoledDark = amoledDark,
        customThemeColorHex = customThemeColorHex,
        customThemeStyle = customThemeStyle,
    )
    MaterialTheme(
        colorScheme = finalScheme,
        content = content,
    )
}

private val dominantColorCache: MutableMap<String, Color?> = Collections.synchronizedMap(
    object : LinkedHashMap<String, Color?>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Color?>?): Boolean = size > 128
    },
)

private fun extractDominantColor(coverUrl: String): Color? {
    if (dominantColorCache.containsKey(coverUrl)) return dominantColorCache[coverUrl]
    val extracted = runCatching {
        val image = when {
            coverUrl.startsWith("http://", ignoreCase = true) || coverUrl.startsWith("https://", ignoreCase = true) -> {
                val conn = URI(coverUrl).toURL().openConnection()
                conn.connectTimeout = 4000
                conn.readTimeout = 4000
                conn.setRequestProperty("User-Agent", "AnimetailDesktop/1.0")
                conn.getInputStream().use { ImageIO.read(it) }
            }

            coverUrl.startsWith("file://", ignoreCase = true) -> {
                ImageIO.read(File(URI(coverUrl)))
            }

            else -> {
                val f = File(coverUrl)
                if (f.exists()) ImageIO.read(f) else null
            }
        } ?: return@runCatching null

        val w = image.width
        val h = image.height
        val stepX = max(1, w / 32)
        val stepY = max(1, h / 32)
        var bestHueScore = 0f
        val hueBuckets = FloatArray(36)
        val rSum = FloatArray(36)
        val gSum = FloatArray(36)
        val bSum = FloatArray(36)
        val counts = IntArray(36)

        var y = 0
        while (y < h) {
            var x = 0
            while (x < w) {
                val argb = image.getRGB(x, y)
                val a = (argb ushr 24) and 0xFF
                if (a >= 128) {
                    val r = ((argb ushr 16) and 0xFF) / 255f
                    val g = ((argb ushr 8) and 0xFF) / 255f
                    val b = (argb and 0xFF) / 255f
                    val hsl = colorToHsl(Color(r, g, b))
                    val sat = hsl[1]
                    val lig = hsl[2]
                    if (sat > 0.22f && lig in 0.16f..0.84f) {
                        val bucket = ((hsl[0] / 10f).toInt()).coerceIn(0, 35)
                        val weight = sat * (1f - abs(lig - 0.5f) * 1.4f)
                        hueBuckets[bucket] += weight
                        rSum[bucket] += r * weight
                        gSum[bucket] += g * weight
                        bSum[bucket] += b * weight
                        counts[bucket]++
                    }
                }
                x += stepX
            }
            y += stepY
        }

        var bestBucket = -1
        for (i in 0 until 36) {
            if (hueBuckets[i] > bestHueScore && counts[i] > 0) {
                bestHueScore = hueBuckets[i]
                bestBucket = i
            }
        }
        if (bestBucket < 0) return@runCatching null
        val totalWeight = hueBuckets[bestBucket]
        Color(
            red = (rSum[bestBucket] / totalWeight).coerceIn(0f, 1f),
            green = (gSum[bestBucket] / totalWeight).coerceIn(0f, 1f),
            blue = (bSum[bestBucket] / totalWeight).coerceIn(0f, 1f),
        )
    }.getOrNull()
    dominantColorCache[coverUrl] = extracted
    return extracted
}

@Composable
fun CoverBasedTheme(
    coverUrl: String?,
    enabled: Boolean,
    isDark: Boolean,
    amoled: Boolean,
    style: ThemeStyle = ThemeStyle.TONAL_SPOT,
    content: @Composable () -> Unit,
) {
    var seedColor by remember(coverUrl, enabled) {
        mutableStateOf(if (enabled && !coverUrl.isNullOrBlank()) dominantColorCache[coverUrl] else null)
    }

    LaunchedEffect(coverUrl, enabled) {
        if (enabled && !coverUrl.isNullOrBlank() && seedColor == null) {
            seedColor = withContext(Dispatchers.IO) {
                extractDominantColor(coverUrl)
            }
        }
    }

    val currentSeed = seedColor
    if (enabled && currentSeed != null) {
        val scheme = remember(currentSeed, isDark, amoled, style) {
            generateSeedColorScheme(currentSeed, isDark, amoled, style)
        }
        MaterialTheme(
            colorScheme = scheme,
            content = content,
        )
    } else {
        content()
    }
}
