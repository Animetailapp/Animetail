package com.animetail.desktop.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import com.animetail.desktop.core.DesktopColorTheme
import com.animetail.desktop.core.DesktopThemeMode
import com.animetail.desktop.core.ThemeStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URI
import java.util.Collections
import javax.imageio.ImageIO
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

private val DefaultDark = darkColorScheme(
    primary = Color(0xFFB0C6FF),
    onPrimary = Color(0xFF002D6E),
    primaryContainer = Color(0xFF00429B),
    onPrimaryContainer = Color(0xFFD9E2FF),
    inversePrimary = Color(0xFF0058CA),
    secondary = Color(0xFFB0C6FF),
    onSecondary = Color(0xFF002D6E),
    secondaryContainer = Color(0xFF00429B),
    onSecondaryContainer = Color(0xFFD9E2FF),
    tertiary = Color(0xFF7ADC77),
    onTertiary = Color(0xFF003909),
    tertiaryContainer = Color(0xFF005312),
    onTertiaryContainer = Color(0xFF95F990),
    background = Color(0xFF1B1B1F),
    onBackground = Color(0xFFE3E2E6),
    surface = Color(0xFF1B1B1F),
    onSurface = Color(0xFFE3E2E6),
    surfaceVariant = Color(0xFF211F26),
    onSurfaceVariant = Color(0xFFC5C6D0),
    surfaceTint = Color(0xFFB0C6FF),
    inverseSurface = Color(0xFFE3E2E6),
    inverseOnSurface = Color(0xFF1B1B1F),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF8F9099),
    outlineVariant = Color(0xFF44464F),
    surfaceContainerLowest = Color(0xFF1A181D),
    surfaceContainerLow = Color(0xFF1E1C22),
    surfaceContainer = Color(0xFF211F26),
    surfaceContainerHigh = Color(0xFF292730),
    surfaceContainerHighest = Color(0xFF302E38),
)

private val DefaultLight = lightColorScheme(
    primary = Color(0xFF0058CA),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD9E2FF),
    onPrimaryContainer = Color(0xFF001945),
    inversePrimary = Color(0xFFB0C6FF),
    secondary = Color(0xFF0058CA),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD9E2FF),
    onSecondaryContainer = Color(0xFF001945),
    tertiary = Color(0xFF006E1B),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFF95F990),
    onTertiaryContainer = Color(0xFF002203),
    background = Color(0xFFFEFBFF),
    onBackground = Color(0xFF1B1B1F),
    surface = Color(0xFFFEFBFF),
    onSurface = Color(0xFF1B1B1F),
    surfaceVariant = Color(0xFFF3EDF7),
    onSurfaceVariant = Color(0xFF44464F),
    surfaceTint = Color(0xFF0058CA),
    inverseSurface = Color(0xFF303034),
    inverseOnSurface = Color(0xFFF2F0F4),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    outline = Color(0xFF757780),
    outlineVariant = Color(0xFFC5C6D0),
    surfaceContainerLowest = Color(0xFFF5F1F8),
    surfaceContainerLow = Color(0xFFF7F2FA),
    surfaceContainer = Color(0xFFF3EDF7),
    surfaceContainerHigh = Color(0xFFFCF7FF),
    surfaceContainerHighest = Color(0xFFFCF7FF),
)

private val CloudflareDark = darkColorScheme(
    primary = Color(0xFFF38020),
    onPrimary = Color(0xFF1B1B22),
    primaryContainer = Color(0xFFF38020),
    onPrimaryContainer = Color(0xFF1B1B22),
    inversePrimary = Color(0xFFD6BAFF),
    secondary = Color(0xFFF38020),
    onSecondary = Color(0xFF1B1B22),
    secondaryContainer = Color(0xFFF38020),
    onSecondaryContainer = Color(0xFF1B1B22),
    tertiary = Color(0xFF1B1B22),
    onTertiary = Color(0xFFF38020),
    tertiaryContainer = Color(0xFF1B1B22),
    onTertiaryContainer = Color(0xFFF38020),
    background = Color(0xFF1B1B22),
    onBackground = Color(0xFFEFF2F5),
    surface = Color(0xFF1B1B22),
    onSurface = Color(0xFFEFF2F5),
    surfaceVariant = Color(0xFF3F3F46),
    onSurfaceVariant = Color(0xD8FFFFFF),
    surfaceTint = Color(0xFFF38020),
    inverseSurface = Color(0xFFF3EFF4),
    inverseOnSurface = Color(0xFF313033),
    outline = Color(0xFFF38020),
)

private val CloudflareLight = lightColorScheme(
    primary = Color(0xFFF38020),
    onPrimary = Color(0xFFEFF2F5),
    primaryContainer = Color(0xFFF38020),
    onPrimaryContainer = Color(0xFFEFF2F5),
    inversePrimary = Color(0xFFD6BAFF),
    secondary = Color(0xFFF38020),
    onSecondary = Color(0xFFEFF2F5),
    secondaryContainer = Color(0xFFF38020),
    onSecondaryContainer = Color(0xFFEFF2F5),
    tertiary = Color(0xFFEFF2F5),
    onTertiary = Color(0xFFF38020),
    tertiaryContainer = Color(0xFFEFF2F5),
    onTertiaryContainer = Color(0xFFF38020),
    background = Color(0xFFEFF2F5),
    onBackground = Color(0xFF1B1B22),
    surface = Color(0xFFEFF2F5),
    onSurface = Color(0xFF1B1B22),
    surfaceVariant = Color(0xFFB9B0CC),
    onSurfaceVariant = Color(0xD849454E),
    surfaceTint = Color(0xFFF38020),
    inverseSurface = Color(0xFF313033),
    inverseOnSurface = Color(0xFFF3EFF4),
    outline = Color(0xFFF38020),
)

private val CottoncandyDark = darkColorScheme(
    primary = Color(0xFFFFB1C1),
    onPrimary = Color(0xFF5F112B),
    primaryContainer = Color(0xFF7C2941),
    onPrimaryContainer = Color(0xFFFFD9DF),
    secondary = Color(0xFF64D3FF),
    onSecondary = Color(0xFF003546),
    secondaryContainer = Color(0xFF004D63),
    onSecondaryContainer = Color(0xFFBCE9FF),
    tertiary = Color(0xFFFFB1C1),
    onTertiary = Color(0xFF5F112B),
    tertiaryContainer = Color(0xFF7C2941),
    onTertiaryContainer = Color(0xFFFFD9DF),
    background = Color(0xFF201A1B),
    onBackground = Color(0xFFECE0E0),
    surface = Color(0xFF201A1B),
    onSurface = Color(0xFFECE0E0),
    surfaceVariant = Color(0xFF524345),
    onSurfaceVariant = Color(0xFFD6C2C4),
    surfaceTint = Color(0xFFFFB1C1),
    inverseSurface = Color(0xFFECE0E0),
    inverseOnSurface = Color(0xFF201A1B),
    outline = Color(0xFF9F8C8F),
    inversePrimary = Color(0xFF9A4058),
)

private val CottoncandyLight = lightColorScheme(
    primary = Color(0xFF9A4058),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFD9DF),
    onPrimaryContainer = Color(0xFF3F0017),
    secondary = Color(0xFF5BCEFA),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFBCE9FF),
    onSecondaryContainer = Color(0xFF001F2A),
    tertiary = Color(0xFF9A4058),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFD9DF),
    onTertiaryContainer = Color(0xFF3F0017),
    background = Color(0xFFFFFBFF),
    onBackground = Color(0xFF201A1B),
    surface = Color(0xFFFFFBFF),
    onSurface = Color(0xFF201A1B),
    surfaceVariant = Color(0xFFF3DDE0),
    onSurfaceVariant = Color(0xFF524345),
    surfaceTint = Color(0xFF9A4058),
    inverseSurface = Color(0xFF352F30),
    inverseOnSurface = Color(0xFFFAEEEF),
    outline = Color(0xFF847375),
    inversePrimary = Color(0xFFFFB1C1),
)

private val DoomDark = darkColorScheme(
    primary = Color(0xFFFF0000),
    onPrimary = Color(0xFFFAFAFA),
    primaryContainer = Color(0xFFFF0000),
    onPrimaryContainer = Color(0xFFFAFAFA),
    secondary = Color(0xFFFF0000),
    onSecondary = Color(0xFFFAFAFA),
    secondaryContainer = Color(0xFFFF0000),
    onSecondaryContainer = Color(0xFFFAFAFA),
    tertiary = Color(0xFFBFBFBF),
    onTertiary = Color(0xFFFF0000),
    tertiaryContainer = Color(0xFFBFBFBF),
    onTertiaryContainer = Color(0xFFFF0000),
    background = Color(0xFF1B1B1B),
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF1B1B1B),
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF303030),
    onSurfaceVariant = Color(0xD8FFFFFF),
    surfaceTint = Color(0xFFFF0000),
    inverseSurface = Color(0xFFFAFAFA),
    inverseOnSurface = Color(0xFF313131),
    outline = Color(0xFFFF0000),
    inversePrimary = Color(0xFF6D0D0B),
)

private val DoomLight = lightColorScheme(
    primary = Color(0xFFFF0000),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFF0000),
    onPrimaryContainer = Color(0xFFFFFFFF),
    inversePrimary = Color(0xFF6D0D0B),
    secondary = Color(0xFFFF0000),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFF0000),
    onSecondaryContainer = Color(0xFFFFFFFF),
    tertiary = Color(0xFFBFBFBF),
    onTertiary = Color(0xFFFF0000),
    tertiaryContainer = Color(0xFFBFBFBF),
    onTertiaryContainer = Color(0xFFFF0000),
    background = Color(0xFF212121),
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF212121),
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF4D4D4D),
    onSurfaceVariant = Color(0xD849454E),
    surfaceTint = Color(0xFFFF0000),
    inverseSurface = Color(0xFF424242),
    inverseOnSurface = Color(0xFFFAFAFA),
    outline = Color(0xFFFF0000),
)

private val GreenAppleDark = darkColorScheme(
    primary = Color(0xFF7ADB8F),
    onPrimary = Color(0xFF003917),
    primaryContainer = Color(0xFF017737),
    onPrimaryContainer = Color(0xFFFFFFFF),
    secondary = Color(0xFF7ADB8F),
    onSecondary = Color(0xFF003917),
    secondaryContainer = Color(0xFF017737),
    onSecondaryContainer = Color(0xFFFFFFFF),
    tertiary = Color(0xFFFFB3AC),
    onTertiary = Color(0xFF680008),
    tertiaryContainer = Color(0xFFC7282A),
    onTertiaryContainer = Color(0xFFFFFFFF),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF0F1510),
    onBackground = Color(0xFFDFE4DB),
    surface = Color(0xFF0F1510),
    onSurface = Color(0xFFDFE4DB),
    surfaceVariant = Color(0xFF3F493F),
    onSurfaceVariant = Color(0xFFBECABC),
    outline = Color(0xFF889487),
    outlineVariant = Color(0xFF3F493F),
    scrim = Color(0xFF000000),
    inverseSurface = Color(0xFFDFE4DB),
    inverseOnSurface = Color(0xFF2C322C),
    inversePrimary = Color(0xFF006D32),
    surfaceDim = Color(0xFF0F1510),
    surfaceBright = Color(0xFF353B35),
    surfaceContainerLowest = Color(0xFF0A0F0B),
    surfaceContainerLow = Color(0xFF181D18),
    surfaceContainer = Color(0xFF1C211C),
    surfaceContainerHigh = Color(0xFF262B26),
    surfaceContainerHighest = Color(0xFF313630),
)

private val GreenAppleLight = lightColorScheme(
    primary = Color(0xFF005927),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF188140),
    onPrimaryContainer = Color(0xFFFFFFFF),
    secondary = Color(0xFF005927),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFF97F7A9),
    onSecondaryContainer = Color(0xFF000000),
    tertiary = Color(0xFF9D0012),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD33131),
    onTertiaryContainer = Color(0xFFFFFFFF),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFF6FBF2),
    onBackground = Color(0xFF181D18),
    surface = Color(0xFFF6FBF2),
    onSurface = Color(0xFF181D18),
    surfaceVariant = Color(0xFFDAE6D7),
    onSurfaceVariant = Color(0xFF3F493F),
    outline = Color(0xFF6F7A6E),
    outlineVariant = Color(0xFFBECABC),
    scrim = Color(0xFF000000),
    inverseSurface = Color(0xFF2C322C),
    inverseOnSurface = Color(0xFFEDF2E9),
    inversePrimary = Color(0xFF7ADB8F),
    surfaceDim = Color(0xFFD6DCD3),
    surfaceBright = Color(0xFFF6FBF2),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF0F5EC),
    surfaceContainer = Color(0xFFEAEFE6),
    surfaceContainerHigh = Color(0xFFE4EAE1),
    surfaceContainerHighest = Color(0xFFDFE4DB),
)

private val LavenderDark = darkColorScheme(
    primary = Color(0xFFA177FF),
    onPrimary = Color(0xFF3D0090),
    primaryContainer = Color(0xFFA177FF),
    onPrimaryContainer = Color(0xFFFFFFFF),
    secondary = Color(0xFFA177FF),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFF423271),
    onSecondaryContainer = Color(0xFFA177FF),
    tertiary = Color(0xFFCDBDFF),
    onTertiary = Color(0xFF360096),
    tertiaryContainer = Color(0xFF5512D8),
    onTertiaryContainer = Color(0xFFEFE6FF),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF111129),
    onBackground = Color(0xFFE7E0EC),
    surface = Color(0xFF111129),
    onSurface = Color(0xFFE7E0EC),
    surfaceVariant = Color(0xFF3D2F6B),
    onSurfaceVariant = Color(0xFFCBC3D6),
    outline = Color(0xFF958E9F),
    outlineVariant = Color(0xFF4A4453),
    scrim = Color(0xFF000000),
    inverseSurface = Color(0xFFE7E0EC),
    inverseOnSurface = Color(0xFF322F38),
    inversePrimary = Color(0xFF6D41C8),
    surfaceDim = Color(0xFF111129),
    surfaceBright = Color(0xFF3B3841),
    surfaceContainerLowest = Color(0xFF15132D),
    surfaceContainerLow = Color(0xFF171531),
    surfaceContainer = Color(0xFF1D193B),
    surfaceContainerHigh = Color(0xFF241F41),
    surfaceContainerHighest = Color(0xFF282446),
)

private val LavenderLight = lightColorScheme(
    primary = Color(0xFF6D41C8),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF7B46AF),
    onPrimaryContainer = Color(0xFF130038),
    secondary = Color(0xFF7B46AF),
    onSecondary = Color(0xFFEDE2FF),
    secondaryContainer = Color(0xFFC9B0E6),
    onSecondaryContainer = Color(0xFF7B46AF),
    tertiary = Color(0xFFEDE2FF),
    onTertiary = Color(0xFF7B46AF),
    tertiaryContainer = Color(0xFF6D3BF0),
    onTertiaryContainer = Color(0xFFFFFFFF),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFEDE2FF),
    onBackground = Color(0xFF1D1A22),
    surface = Color(0xFFEDE2FF),
    onSurface = Color(0xFF1D1A22),
    surfaceVariant = Color(0xFFE4D5F8),
    onSurfaceVariant = Color(0xFF4A4453),
    outline = Color(0xFF7B7485),
    outlineVariant = Color(0xFFCBC3D6),
    scrim = Color(0xFF000000),
    inverseSurface = Color(0xFF322F38),
    inverseOnSurface = Color(0xFFF5EEFA),
    inversePrimary = Color(0xFFA177FF),
    surfaceDim = Color(0xFFDED7E3),
    surfaceBright = Color(0xFFEDE2FF),
    surfaceContainerLowest = Color(0xFFDACCEC),
    surfaceContainerLow = Color(0xFFDED0F1),
    surfaceContainer = Color(0xFFE4D5F8),
    surfaceContainerHigh = Color(0xFFEADCFD),
    surfaceContainerHighest = Color(0xFFEEE2FF),
)

private val MatrixDark = darkColorScheme(
    primary = Color(0xFF00FF00),
    onPrimary = Color(0xFFFAFAFA),
    primaryContainer = Color(0xFF00FF00),
    onPrimaryContainer = Color(0xFFFAFAFA),
    secondary = Color(0xFF00FF00),
    onSecondary = Color(0xFFFAFAFA),
    secondaryContainer = Color(0xFF00FF00),
    onSecondaryContainer = Color(0xFFFAFAFA),
    tertiary = Color(0xFFFFFFFF),
    onTertiary = Color(0xFF00FF00),
    tertiaryContainer = Color(0xFFFFFFFF),
    onTertiaryContainer = Color(0xFF00FF00),
    background = Color(0xFF111111),
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF111111),
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF212121),
    onSurfaceVariant = Color(0xD8FFFFFF),
    surfaceTint = Color(0xFF00FF00),
    inverseSurface = Color(0xFFFAFAFA),
    inverseOnSurface = Color(0xFF313131),
    outline = Color(0xFF00FF00),
    inversePrimary = Color(0xFF007700),
)

private val MatrixLight = lightColorScheme(
    primary = Color(0xFF00FF00),
    onPrimary = Color(0xFF000000),
    primaryContainer = Color(0xFF00FF00),
    onPrimaryContainer = Color(0xFF000000),
    secondary = Color(0xFF00FF00),
    onSecondary = Color(0xFF000000),
    secondaryContainer = Color(0xFF00FF00),
    onSecondaryContainer = Color(0xFF000000),
    tertiary = Color(0xFF000000),
    onTertiary = Color(0xFF00FF00),
    tertiaryContainer = Color(0xFF000000),
    onTertiaryContainer = Color(0xFF00FF00),
    background = Color(0xFF000000),
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF000000),
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF111111),
    onSurfaceVariant = Color(0xD849454E),
    surfaceTint = Color(0xFF00FF00),
    inverseSurface = Color(0xFF424242),
    inverseOnSurface = Color(0xFFFAFAFA),
    outline = Color(0xFF00FF00),
    inversePrimary = Color(0xFF007700),
)

private val MidnightDuskDark = darkColorScheme(
    primary = Color(0xFFF02475),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFBD1C5C),
    onPrimaryContainer = Color(0xFFFFFFFF),
    inversePrimary = Color(0xFFF02475),
    secondary = Color(0xFFF02475),
    onSecondary = Color(0xFF16151D),
    secondaryContainer = Color(0xFF66183C),
    onSecondaryContainer = Color(0xFFF02475),
    tertiary = Color(0xFF55971C),
    onTertiary = Color(0xFF16151D),
    tertiaryContainer = Color(0xFF386412),
    onTertiaryContainer = Color(0xFFE5E1E5),
    background = Color(0xFF16151D),
    onBackground = Color(0xFFE5E1E5),
    surface = Color(0xFF16151D),
    onSurface = Color(0xFFE5E1E5),
    surfaceVariant = Color(0xFF281624),
    onSurfaceVariant = Color(0xFFD6C1C4),
    surfaceTint = Color(0xFFF02475),
    inverseSurface = Color(0xFF333043),
    inverseOnSurface = Color(0xFFFFFFFF),
    outline = Color(0xFF9F8C8F),
    surfaceContainerLowest = Color(0xFF221320),
    surfaceContainerLow = Color(0xFF251522),
    surfaceContainer = Color(0xFF281624),
    surfaceContainerHigh = Color(0xFF2D1C2A),
    surfaceContainerHighest = Color(0xFF2F1F2C),
)

private val MidnightDuskLight = lightColorScheme(
    primary = Color(0xFFBB0054),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFD9E1),
    onPrimaryContainer = Color(0xFF3F0017),
    inversePrimary = Color(0xFFFFB1C4),
    secondary = Color(0xFFBB0054),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFEFBAD4),
    onSecondaryContainer = Color(0xFFD1377C),
    tertiary = Color(0xFF006638),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFF00894B),
    onTertiaryContainer = Color(0xFF2D1600),
    background = Color(0xFFFFFBFF),
    onBackground = Color(0xFF1C1B1F),
    surface = Color(0xFFFFFBFF),
    onSurface = Color(0xFF1C1B1F),
    surfaceVariant = Color(0xFFF9E6F1),
    onSurfaceVariant = Color(0xFF524346),
    surfaceTint = Color(0xFFBB0054),
    inverseSurface = Color(0xFF313033),
    inverseOnSurface = Color(0xFFF4F0F4),
    outline = Color(0xFF847376),
    surfaceContainerLowest = Color(0xFFDAC0CD),
    surfaceContainerLow = Color(0xFFE8D1DD),
    surfaceContainer = Color(0xFFF9E6F1),
    surfaceContainerHigh = Color(0xFFFCF3F8),
    surfaceContainerHighest = Color(0xFFFEF9FC),
)

private val MochaDark = darkColorScheme(
    primary = Color(0xFFEBC248),
    onPrimary = Color(0xFF3D2F00),
    primaryContainer = Color(0xFF584400),
    onPrimaryContainer = Color(0xFFFFE08D),
    secondary = Color(0xFFEBC248),
    onSecondary = Color(0xFF3D2F00),
    secondaryContainer = Color(0xFF584400),
    onSecondaryContainer = Color(0xFFFFE08D),
    tertiary = Color(0xFFADCFAD),
    onTertiary = Color(0xFF19361F),
    tertiaryContainer = Color(0xFF304D34),
    onTertiaryContainer = Color(0xFFC9ECC8),
    background = Color(0xFF1E1B16),
    onBackground = Color(0xFFE8E1D9),
    surface = Color(0xFF1E1B16),
    onSurface = Color(0xFFE8E1D9),
    surfaceVariant = Color(0xFF4C4639),
    onSurfaceVariant = Color(0xFFCFC5B4),
    surfaceTint = Color(0xFFEBC248),
    inverseSurface = Color(0xFFEDE0DD),
    inverseOnSurface = Color(0xFF211A18),
    outline = Color(0xFF989080),
    inversePrimary = Color(0xFFAE3200),
)

private val MochaLight = lightColorScheme(
    primary = Color(0xFF745B00),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFE08D),
    onPrimaryContainer = Color(0xFF241A00),
    secondary = Color(0xFF745B00),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFE08D),
    onSecondaryContainer = Color(0xFF241A00),
    tertiary = Color(0xFF47664A),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFC9ECC8),
    onTertiaryContainer = Color(0xFF04210B),
    background = Color(0xFFFFFBFF),
    onBackground = Color(0xFF1E1B16),
    surface = Color(0xFFFFFBFF),
    onSurface = Color(0xFF1E1B16),
    surfaceVariant = Color(0xFFEBE1CF),
    onSurfaceVariant = Color(0xFF4C4639),
    surfaceTint = Color(0xFF745B00),
    inverseSurface = Color(0xFF362F2D),
    inverseOnSurface = Color(0xFFFBEAEB),
    outline = Color(0xFF7E7667),
    inversePrimary = Color(0xFFFFB59D),
)

private val MonochromeDark = darkColorScheme(
    primary = Color(0xFFFFFFFF),
    onPrimary = Color(0xFF000000),
    primaryContainer = Color(0xFFFFFFFF),
    onPrimaryContainer = Color(0xFF000000),
    secondary = Color(0xFFFFFFFF),
    onSecondary = Color(0xFF000000),
    secondaryContainer = Color(0xFF777777),
    onSecondaryContainer = Color(0xFF000000),
    tertiary = Color(0xFF777777),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFFFFF),
    onTertiaryContainer = Color(0xFF000000),
    error = Color(0xFFFFFFFF),
    onError = Color(0xFF000000),
    errorContainer = Color(0xFFFFFFFF),
    onErrorContainer = Color(0xFF000000),
    background = Color(0xFF000000),
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF000000),
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF000000),
    onSurfaceVariant = Color(0xFFFFFFFF),
    outline = Color(0xFFFFFFFF),
    outlineVariant = Color(0xFFFFFFFF),
    scrim = Color(0xFF000000),
    inverseSurface = Color(0xFFFFFFFF),
    inverseOnSurface = Color(0xFF000000),
    inversePrimary = Color(0xFF000000),
    surfaceDim = Color(0xFF000000),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF000000),
    surfaceContainer = Color(0xFF000000),
    surfaceContainerHigh = Color(0xFF000000),
    surfaceContainerHighest = Color(0xFF000000),
)

private val MonochromeLight = lightColorScheme(
    primary = Color(0xFF000000),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF000000),
    onPrimaryContainer = Color(0xFFFFFFFF),
    secondary = Color(0xFF000000),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFF888888),
    onSecondaryContainer = Color(0xFFFFFFFF),
    tertiary = Color(0xFF888888),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFF000000),
    onTertiaryContainer = Color(0xFFFFFFFF),
    error = Color(0xFF000000),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFF000000),
    onErrorContainer = Color(0xFFFFFFFF),
    background = Color(0xFFFFFFFF),
    onBackground = Color(0xFF000000),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF000000),
    surfaceVariant = Color(0xFFFFFFFF),
    onSurfaceVariant = Color(0xFF000000),
    outline = Color(0xFF000000),
    outlineVariant = Color(0xFF000000),
    scrim = Color(0xFF000000),
    inverseSurface = Color(0xFF000000),
    inverseOnSurface = Color(0xFFFFFFFF),
    inversePrimary = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFFFFFFF),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFFFFFFF),
    surfaceContainerHighest = Color(0xFFFFFFFF),
)

private val NordDark = darkColorScheme(
    primary = Color(0xFF88C0D0),
    onPrimary = Color(0xFF2E3440),
    primaryContainer = Color(0xFF88C0D0),
    onPrimaryContainer = Color(0xFF2E3440),
    inversePrimary = Color(0xFF397E91),
    secondary = Color(0xFF81A1C1),
    onSecondary = Color(0xFF2E3440),
    secondaryContainer = Color(0xFF506275),
    onSecondaryContainer = Color(0xFF88C0D0),
    tertiary = Color(0xFF5E81AC),
    onTertiary = Color(0xFF000000),
    tertiaryContainer = Color(0xFF5E81AC),
    onTertiaryContainer = Color(0xFF000000),
    background = Color(0xFF2E3440),
    onBackground = Color(0xFFECEFF4),
    surface = Color(0xFF2E3440),
    onSurface = Color(0xFFECEFF4),
    surfaceVariant = Color(0xFF414C5C),
    onSurfaceVariant = Color(0xFFECEFF4),
    surfaceTint = Color(0xFF88C0D0),
    inverseSurface = Color(0xFFD8DEE9),
    inverseOnSurface = Color(0xFF2E3440),
    outline = Color(0xFF6D717B),
    outlineVariant = Color(0xFF90939A),
    onError = Color(0xFF2E3440),
    errorContainer = Color(0xFFBF616A),
    onErrorContainer = Color(0xFF000000),
    surfaceContainerLowest = Color(0xFF373F4D),
    surfaceContainerLow = Color(0xFF3E4756),
    surfaceContainer = Color(0xFF414C5C),
    surfaceContainerHigh = Color(0xFF4E5766),
    surfaceContainerHighest = Color(0xFF505968),
)

private val NordLight = lightColorScheme(
    primary = Color(0xFF5E81AC),
    onPrimary = Color(0xFF000000),
    primaryContainer = Color(0xFF5E81AC),
    onPrimaryContainer = Color(0xFF000000),
    inversePrimary = Color(0xFF8CA8CD),
    secondary = Color(0xFF81A1C1),
    onSecondary = Color(0xFF2E3440),
    secondaryContainer = Color(0xFF91B4D7),
    onSecondaryContainer = Color(0xFF2E3440),
    tertiary = Color(0xFF88C0D0),
    onTertiary = Color(0xFF2E3440),
    tertiaryContainer = Color(0xFF88C0D0),
    onTertiaryContainer = Color(0xFF2E3440),
    background = Color(0xFFECEFF4),
    onBackground = Color(0xFF2E3440),
    surface = Color(0xFFE5E9F0),
    onSurface = Color(0xFF2E3440),
    surfaceVariant = Color(0xFFDAE0EA),
    onSurfaceVariant = Color(0xFF2E3440),
    surfaceTint = Color(0xFF5E81AC),
    inverseSurface = Color(0xFF3B4252),
    inverseOnSurface = Color(0xFFECEFF4),
    outline = Color(0xFF2E3440),
    outlineVariant = Color(0xFFD8DEE9),
    onError = Color(0xFFECEFF4),
    errorContainer = Color(0xFFBF616A),
    onErrorContainer = Color(0xFF000000),
    surfaceContainerLowest = Color(0xFFD1D7E0),
    surfaceContainerLow = Color(0xFFD6DCE6),
    surfaceContainer = Color(0xFFDAE0EA),
    surfaceContainerHigh = Color(0xFFE9EDF3),
    surfaceContainerHighest = Color(0xFFF2F4F8),
)

private val SapphireDark = darkColorScheme(
    primary = Color(0xFF1E88E5),
    onPrimary = Color(0xFFFAFAFA),
    primaryContainer = Color(0xFF1E88E5),
    onPrimaryContainer = Color(0xFFFAFAFA),
    inversePrimary = Color(0xFF2979FF),
    secondary = Color(0xFF1E88E5),
    onSecondary = Color(0xFFFAFAFA),
    secondaryContainer = Color(0xFF1E88E5),
    onSecondaryContainer = Color(0xFFFAFAFA),
    tertiary = Color(0xFF212121),
    onTertiary = Color(0xFF1E88E5),
    tertiaryContainer = Color(0xFF212121),
    onTertiaryContainer = Color(0xFF1E88E5),
    background = Color(0xFF212121),
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF212121),
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF424242),
    onSurfaceVariant = Color(0xD8FFFFFF),
    surfaceTint = Color(0xFF1E88E5),
    inverseSurface = Color(0xFFFAFAFA),
    inverseOnSurface = Color(0xFF313131),
    outline = Color(0xFF1E88E5),
)

private val SapphireLight = lightColorScheme(
    primary = Color(0xFF1E88E5),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF1E88E5),
    onPrimaryContainer = Color(0xFFFFFFFF),
    inversePrimary = Color(0xFF2979FF),
    secondary = Color(0xFF1E88E5),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFF1E88E5),
    onSecondaryContainer = Color(0xFFFFFFFF),
    tertiary = Color(0xFFE1F5FE),
    onTertiary = Color(0xFF1E88E5),
    tertiaryContainer = Color(0xFFE1F5FE),
    onTertiaryContainer = Color(0xFF1E88E5),
    background = Color(0xFFFFFFFF),
    onBackground = Color(0xFF212121),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF212121),
    surfaceVariant = Color(0xFFB3E5FC),
    onSurfaceVariant = Color(0xD849454E),
    surfaceTint = Color(0xFF1E88E5),
    inverseSurface = Color(0xFF424242),
    inverseOnSurface = Color(0xFFFAFAFA),
    outline = Color(0xFF1E88E5),
)

private val StrawberryDark = darkColorScheme(
    primary = Color(0xFFFFB2B8),
    onPrimary = Color(0xFF67001D),
    primaryContainer = Color(0xFFD53855),
    onPrimaryContainer = Color(0xFFFFFFFF),
    secondary = Color(0xFFED4A65),
    onSecondary = Color(0xFF201A1A),
    secondaryContainer = Color(0xFF91002A),
    onSecondaryContainer = Color(0xFFFFFFFF),
    tertiary = Color(0xFFE8C08E),
    onTertiary = Color(0xFF201A1A),
    tertiaryContainer = Color(0xFF775930),
    onTertiaryContainer = Color(0xFFFFF7F1),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF201A1A),
    onBackground = Color(0xFFF7DCDD),
    surface = Color(0xFF201A1A),
    onSurface = Color(0xFFF7DCDD),
    surfaceVariant = Color(0xFF322727),
    onSurfaceVariant = Color(0xFFE1BEC0),
    outline = Color(0xFFA9898B),
    outlineVariant = Color(0xFF594042),
    scrim = Color(0xFF000000),
    inverseSurface = Color(0xFFF7DCDD),
    inverseOnSurface = Color(0xFF3D2C2D),
    inversePrimary = Color(0xFFB61F40),
    surfaceDim = Color(0xFF1D1011),
    surfaceBright = Color(0xFF463536),
    surfaceContainerLowest = Color(0xFF2C2222),
    surfaceContainerLow = Color(0xFF302525),
    surfaceContainer = Color(0xFF322727),
    surfaceContainerHigh = Color(0xFF3C2F2F),
    surfaceContainerHighest = Color(0xFF463737),
)

private val StrawberryLight = lightColorScheme(
    primary = Color(0xFFA10833),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD53855),
    onPrimaryContainer = Color(0xFFFFFFFF),
    secondary = Color(0xFFA10833),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD53855),
    onSecondaryContainer = Color(0xFFF6EAED),
    tertiary = Color(0xFF5F441D),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFF87683D),
    onTertiaryContainer = Color(0xFFFFFFFF),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFFAFAFA),
    onBackground = Color(0xFF261819),
    surface = Color(0xFFFAFAFA),
    onSurface = Color(0xFF261819),
    surfaceVariant = Color(0xFFF6EAED),
    onSurfaceVariant = Color(0xFF594042),
    outline = Color(0xFF8D7071),
    outlineVariant = Color(0xFFE1BEC0),
    scrim = Color(0xFF000000),
    inverseSurface = Color(0xFF3D2C2D),
    inverseOnSurface = Color(0xFFFFECED),
    inversePrimary = Color(0xFFFFB2B8),
    surfaceDim = Color(0xFFEED4D5),
    surfaceBright = Color(0xFFFFF8F7),
    surfaceContainerLowest = Color(0xFFF7DCDD),
    surfaceContainerLow = Color(0xFFFDE2E3),
    surfaceContainer = Color(0xFFF6EAED),
    surfaceContainerHigh = Color(0xFFFFF0F0),
    surfaceContainerHighest = Color(0xFFFFFFFF),
)

private val TakoDark = darkColorScheme(
    primary = Color(0xFFF3B375),
    onPrimary = Color(0xFF38294E),
    primaryContainer = Color(0xFFF3B375),
    onPrimaryContainer = Color(0xFF38294E),
    inversePrimary = Color(0xFF84531E),
    secondary = Color(0xFFF3B375),
    onSecondary = Color(0xFF38294E),
    secondaryContainer = Color(0xFF5C4D4B),
    onSecondaryContainer = Color(0xFFF3B375),
    tertiary = Color(0xFF66577E),
    onTertiary = Color(0xFFF3B375),
    tertiaryContainer = Color(0xFF4E4065),
    onTertiaryContainer = Color(0xFFEDDCFF),
    background = Color(0xFF21212E),
    onBackground = Color(0xFFE3E0F2),
    surface = Color(0xFF21212E),
    onSurface = Color(0xFFE3E0F2),
    surfaceVariant = Color(0xFF2A2A3C),
    onSurfaceVariant = Color(0xFFCBC4CE),
    surfaceTint = Color(0xFF66577E),
    inverseSurface = Color(0xFFE5E1E6),
    inverseOnSurface = Color(0xFF1B1B1E),
    outline = Color(0xFF958F99),
    surfaceContainerLowest = Color(0xFF20202E),
    surfaceContainerLow = Color(0xFF262636),
    surfaceContainer = Color(0xFF2A2A3C),
    surfaceContainerHigh = Color(0xFF303044),
    surfaceContainerHighest = Color(0xFF36364D),
)

private val TakoLight = lightColorScheme(
    primary = Color(0xFF66577E),
    onPrimary = Color(0xFFF3B375),
    primaryContainer = Color(0xFF66577E),
    onPrimaryContainer = Color(0xFFF3B375),
    inversePrimary = Color(0xFFD6BAFF),
    secondary = Color(0xFF66577E),
    onSecondary = Color(0xFFF3B375),
    secondaryContainer = Color(0xFFC8BED0),
    onSecondaryContainer = Color(0xFF66577E),
    tertiary = Color(0xFFF3B375),
    onTertiary = Color(0xFF574360),
    tertiaryContainer = Color(0xFFFDD6B0),
    onTertiaryContainer = Color(0xFF221437),
    background = Color(0xFFF7F5FF),
    onBackground = Color(0xFF1B1B22),
    surface = Color(0xFFF7F5FF),
    onSurface = Color(0xFF1B1B22),
    surfaceVariant = Color(0xFFE8E0EB),
    onSurfaceVariant = Color(0xFF49454E),
    surfaceTint = Color(0xFF66577E),
    inverseSurface = Color(0xFF313033),
    inverseOnSurface = Color(0xFFF3EFF4),
    outline = Color(0xFF7A757E),
    surfaceContainerLowest = Color(0xFFD7D0DA),
    surfaceContainerLow = Color(0xFFDFD8E2),
    surfaceContainer = Color(0xFFE8E0EB),
    surfaceContainerHigh = Color(0xFFEEE6F1),
    surfaceContainerHighest = Color(0xFFF7EEFA),
)

private val TealTurquoiseDark = darkColorScheme(
    primary = Color(0xFF40E0D0),
    onPrimary = Color(0xFF000000),
    primaryContainer = Color(0xFF40E0D0),
    onPrimaryContainer = Color(0xFF000000),
    inversePrimary = Color(0xFF008080),
    secondary = Color(0xFF40E0D0),
    onSecondary = Color(0xFF000000),
    secondaryContainer = Color(0xFF18544E),
    onSecondaryContainer = Color(0xFF40E0D0),
    tertiary = Color(0xFFBF1F2F),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFF200508),
    onTertiaryContainer = Color(0xFFBF1F2F),
    background = Color(0xFF202125),
    onBackground = Color(0xFFDFDEDA),
    surface = Color(0xFF202125),
    onSurface = Color(0xFFDFDEDA),
    surfaceVariant = Color(0xFF233133),
    onSurfaceVariant = Color(0xFFDFDEDA),
    surfaceTint = Color(0xFF40E0D0),
    inverseSurface = Color(0xFFDFDEDA),
    inverseOnSurface = Color(0xFF202125),
    outline = Color(0xFF899391),
    surfaceContainerLowest = Color(0xFF202C2E),
    surfaceContainerLow = Color(0xFF222F31),
    surfaceContainer = Color(0xFF233133),
    surfaceContainerHigh = Color(0xFF28383A),
    surfaceContainerHighest = Color(0xFF2F4244),
)

private val TealTurquoiseLight = lightColorScheme(
    primary = Color(0xFF008080),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF008080),
    onPrimaryContainer = Color(0xFFFFFFFF),
    inversePrimary = Color(0xFF40E0D0),
    secondary = Color(0xFF008080),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCFE5E4),
    onSecondaryContainer = Color(0xFF008080),
    tertiary = Color(0xFFFF7F7F),
    onTertiary = Color(0xFF000000),
    tertiaryContainer = Color(0xFF2A1616),
    onTertiaryContainer = Color(0xFFFF7F7F),
    background = Color(0xFFFAFAFA),
    onBackground = Color(0xFF050505),
    surface = Color(0xFFFAFAFA),
    onSurface = Color(0xFF050505),
    surfaceVariant = Color(0xFFEBF3F1),
    onSurfaceVariant = Color(0xFF050505),
    surfaceTint = Color(0xFFBFDFDF),
    inverseSurface = Color(0xFF050505),
    inverseOnSurface = Color(0xFFFAFAFA),
    outline = Color(0xFF6F7977),
    surfaceContainerLowest = Color(0xFFE1E9E7),
    surfaceContainerLow = Color(0xFFE6EEEC),
    surfaceContainer = Color(0xFFEBF3F1),
    surfaceContainerHigh = Color(0xFFF0F8F6),
    surfaceContainerHighest = Color(0xFFF7FFFD),
)

private val TidalWaveDark = darkColorScheme(
    primary = Color(0xFF5ED4FC),
    onPrimary = Color(0xFF003544),
    primaryContainer = Color(0xFF004D61),
    onPrimaryContainer = Color(0xFFB8EAFF),
    inversePrimary = Color(0xFFA12B03),
    secondary = Color(0xFF5ED4FC),
    onSecondary = Color(0xFF003544),
    secondaryContainer = Color(0xFF004D61),
    onSecondaryContainer = Color(0xFFB8EAFF),
    tertiary = Color(0xFF92F7BC),
    onTertiary = Color(0xFF001C3B),
    tertiaryContainer = Color(0xFFC3FADA),
    onTertiaryContainer = Color(0xFF78FFD6),
    background = Color(0xFF001C3B),
    onBackground = Color(0xFFD5E3FF),
    surface = Color(0xFF001C3B),
    onSurface = Color(0xFFD5E3FF),
    surfaceVariant = Color(0xFF082B4B),
    onSurfaceVariant = Color(0xFFBFC8CC),
    surfaceTint = Color(0xFF5ED4FC),
    inverseSurface = Color(0xFFFFE3C4),
    inverseOnSurface = Color(0xFF001C3B),
    outline = Color(0xFF8A9296),
    surfaceContainerLowest = Color(0xFF072642),
    surfaceContainerLow = Color(0xFF072947),
    surfaceContainer = Color(0xFF082B4B),
    surfaceContainerHigh = Color(0xFF093257),
    surfaceContainerHighest = Color(0xFF0A3861),
)

private val TidalWaveLight = lightColorScheme(
    primary = Color(0xFF006780),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFB4D4DF),
    onPrimaryContainer = Color(0xFF001F28),
    inversePrimary = Color(0xFFFF987F),
    secondary = Color(0xFF006780),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFF9AE1FF),
    onSecondaryContainer = Color(0xFF001F28),
    tertiary = Color(0xFF92F7BC),
    onTertiary = Color(0xFF001C3B),
    tertiaryContainer = Color(0xFFC3FADA),
    onTertiaryContainer = Color(0xFF78FFD6),
    background = Color(0xFFFDFBFF),
    onBackground = Color(0xFF001C3B),
    surface = Color(0xFFFDFBFF),
    onSurface = Color(0xFF001C3B),
    surfaceVariant = Color(0xFFE8EFF5),
    onSurfaceVariant = Color(0xFF40484C),
    surfaceTint = Color(0xFF006780),
    inverseSurface = Color(0xFF020400),
    inverseOnSurface = Color(0xFFFFE3C4),
    outline = Color(0xFF70787C),
    surfaceContainerLowest = Color(0xFFE2E8EC),
    surfaceContainerLow = Color(0xFFE5ECF1),
    surfaceContainer = Color(0xFFE8EFF5),
    surfaceContainerHigh = Color(0xFFEDF4FA),
    surfaceContainerHighest = Color(0xFFF5FAFF),
)

private val TokyoNightDark = darkColorScheme(
    primary = Color(0xFF82AAFF),
    onPrimary = Color(0xFF1B1D2B),
    primaryContainer = Color(0xFF444A73),
    onPrimaryContainer = Color(0xFF9AB8FF),
    secondary = Color(0xFF86E1FC),
    onSecondary = Color(0xFF1B1D2B),
    secondaryContainer = Color(0xFF444A73),
    onSecondaryContainer = Color(0xFFB2EBFF),
    tertiary = Color(0xFFC099FF),
    onTertiary = Color(0xFF1B1D2B),
    tertiaryContainer = Color(0xFF444A73),
    onTertiaryContainer = Color(0xFFCAABFF),
    error = Color(0xFFFF757F),
    onError = Color(0xFF1B1D2B),
    errorContainer = Color(0xFFC53B53),
    onErrorContainer = Color(0xFFFF8D94),
    background = Color(0xFF222436),
    onBackground = Color(0xFFC8D3F5),
    surface = Color(0xFF222436),
    onSurface = Color(0xFFC8D3F5),
    surfaceVariant = Color(0xFF444A73),
    onSurfaceVariant = Color(0xFF828BB8),
    outline = Color(0xFF828BB8),
    outlineVariant = Color(0xFF444A73),
    scrim = Color(0xFF000000),
    inverseSurface = Color(0xFFC8D3F5),
    inverseOnSurface = Color(0xFF222436),
    inversePrimary = Color(0xFF3D5C9E),
    surfaceContainerLowest = Color(0xFF1E202F),
    surfaceDim = Color(0xFF222436),
    surfaceContainerLow = Color(0xFF292C44),
    surfaceContainer = Color(0xFF2D304B),
    surfaceContainerHigh = Color(0xFF363B5D),
    surfaceContainerHighest = Color(0xFF3F466F),
    surfaceBright = Color(0xFF434A77),
)

private val TokyoNightLight = lightColorScheme(
    primary = Color(0xFF2E7DE9),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF92A6D5),
    onPrimaryContainer = Color(0xFF15386A),
    inversePrimary = Color(0xFF7890DD),
    secondary = Color(0xFF007197),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFA9C6D3),
    onSecondaryContainer = Color(0xFF006A83),
    tertiary = Color(0xFF9854F1),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFCFBFEA),
    onTertiaryContainer = Color(0xFF7847BD),
    background = Color(0xFFE1E2E7),
    onBackground = Color(0xFF3760BF),
    surface = Color(0xFFE1E2E7),
    onSurface = Color(0xFF3760BF),
    surfaceVariant = Color(0xFFC4C8DA),
    onSurfaceVariant = Color(0xFF6172B0),
    surfaceTint = Color(0xFF2E7DE9),
    inverseSurface = Color(0xFF3760BF),
    inverseOnSurface = Color(0xFFE1E2E7),
    outline = Color(0xFF68709A),
    outlineVariant = Color(0xFFA8AECB),
    error = Color(0xFFF52A65),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFE6B4C7),
    onErrorContainer = Color(0xFF6E132D),
    surfaceDim = Color(0xFF9195B1),
    surfaceBright = Color(0xFFE1E2E7),
    surfaceContainerLowest = Color(0xFFE4E5E9),
    surfaceContainerLow = Color(0xFFD0D5E3),
    surfaceContainer = Color(0xFFC1C9DF),
    surfaceContainerHigh = Color(0xFFC4C8DA),
    surfaceContainerHighest = Color(0xFFA1A6C5),
)

private val YinYangDark = darkColorScheme(
    primary = Color(0xFFFFFFFF),
    onPrimary = Color(0xFF5A5A5A),
    primaryContainer = Color(0xFFFFFFFF),
    onPrimaryContainer = Color(0xFF000000),
    inversePrimary = Color(0xFFCECECE),
    secondary = Color(0xFFFFFFFF),
    onSecondary = Color(0xFF5A5A5A),
    secondaryContainer = Color(0xFF717171),
    onSecondaryContainer = Color(0xFFE4E4E4),
    tertiary = Color(0xFF000000),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFF00419E),
    onTertiaryContainer = Color(0xFFD8E2FF),
    background = Color(0xFF1E1E1E),
    onBackground = Color(0xFFE6E6E6),
    surface = Color(0xFF1E1E1E),
    onSurface = Color(0xFFE6E6E6),
    surfaceVariant = Color(0xFF313131),
    onSurfaceVariant = Color(0xFFD1D1D1),
    surfaceTint = Color(0xFFFFFFFF),
    inverseSurface = Color(0xFFE6E6E6),
    inverseOnSurface = Color(0xFF1E1E1E),
    outline = Color(0xFF999999),
    surfaceContainerLowest = Color(0xFF2A2A2A),
    surfaceContainerLow = Color(0xFF2D2D2D),
    surfaceContainer = Color(0xFF313131),
    surfaceContainerHigh = Color(0xFF383838),
    surfaceContainerHighest = Color(0xFF3F3F3F),
)

private val YinYangLight = lightColorScheme(
    primary = Color(0xFF000000),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF000000),
    onPrimaryContainer = Color(0xFFFFFFFF),
    inversePrimary = Color(0xFFA6A6A6),
    secondary = Color(0xFF000000),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDDDDDD),
    onSecondaryContainer = Color(0xFF0C0C0C),
    tertiary = Color(0xFFFFFFFF),
    onTertiary = Color(0xFF000000),
    tertiaryContainer = Color(0xFFD8E2FF),
    onTertiaryContainer = Color(0xFF001947),
    background = Color(0xFFFDFDFD),
    onBackground = Color(0xFF222222),
    surface = Color(0xFFFDFDFD),
    onSurface = Color(0xFF222222),
    surfaceVariant = Color(0xFFE8E8E8),
    onSurfaceVariant = Color(0xFF515151),
    surfaceTint = Color(0xFF000000),
    inverseSurface = Color(0xFF333333),
    inverseOnSurface = Color(0xFFF4F4F4),
    outline = Color(0xFF838383),
    surfaceContainerLowest = Color(0xFFCFCFCF),
    surfaceContainerLow = Color(0xFFDADADA),
    surfaceContainer = Color(0xFFE8E8E8),
    surfaceContainerHigh = Color(0xFFECECEC),
    surfaceContainerHighest = Color(0xFFEFEFEF),
)

private val YotsubaDark = darkColorScheme(
    primary = Color(0xFFFFB59D),
    onPrimary = Color(0xFF5F1600),
    primaryContainer = Color(0xFF862200),
    onPrimaryContainer = Color(0xFFFFDBCF),
    inversePrimary = Color(0xFFAE3200),
    secondary = Color(0xFFFFB59D),
    onSecondary = Color(0xFF5F1600),
    secondaryContainer = Color(0xFF862200),
    onSecondaryContainer = Color(0xFFFFDBCF),
    tertiary = Color(0xFFD7C68D),
    onTertiary = Color(0xFF3A2F05),
    tertiaryContainer = Color(0xFF524619),
    onTertiaryContainer = Color(0xFFF5E2A7),
    background = Color(0xFF211A18),
    onBackground = Color(0xFFEDE0DD),
    surface = Color(0xFF211A18),
    onSurface = Color(0xFFEDE0DD),
    surfaceVariant = Color(0xFF332723),
    onSurfaceVariant = Color(0xFFD8C2BC),
    surfaceTint = Color(0xFFFFB59D),
    inverseSurface = Color(0xFFEDE0DD),
    inverseOnSurface = Color(0xFF211A18),
    outline = Color(0xFFA08C87),
    surfaceContainerLowest = Color(0xFF2E221F),
    surfaceContainerLow = Color(0xFF312521),
    surfaceContainer = Color(0xFF332723),
    surfaceContainerHigh = Color(0xFF413531),
    surfaceContainerHighest = Color(0xFF4C403D),
)

private val YotsubaLight = lightColorScheme(
    primary = Color(0xFFAE3200),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFDBCF),
    onPrimaryContainer = Color(0xFF3B0A00),
    inversePrimary = Color(0xFFFFB59D),
    secondary = Color(0xFFAE3200),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFEBCDC2),
    onSecondaryContainer = Color(0xFF3B0A00),
    tertiary = Color(0xFF6B5E2F),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF5E2A7),
    onTertiaryContainer = Color(0xFF231B00),
    background = Color(0xFFFCFCFC),
    onBackground = Color(0xFF211A18),
    surface = Color(0xFFFCFCFC),
    onSurface = Color(0xFF211A18),
    surfaceVariant = Color(0xFFF6EBE7),
    onSurfaceVariant = Color(0xFF53433F),
    surfaceTint = Color(0xFFAE3200),
    inverseSurface = Color(0xFF362F2D),
    inverseOnSurface = Color(0xFFFBEEEB),
    outline = Color(0xFF85736E),
    surfaceContainerLowest = Color(0xFFECE3E0),
    surfaceContainerLow = Color(0xFFF1E7E4),
    surfaceContainer = Color(0xFFF6EBE7),
    surfaceContainerHigh = Color(0xFFFAF4F2),
    surfaceContainerHighest = Color(0xFFFBF6F4),
)

const val DISABLED_ALPHA = 0.38f
const val SECONDARY_ALPHA = 0.78f

val ColorScheme.active: Color
    get() = if (background.luminance() < 0.5f) Color(255, 235, 59) else Color(255, 193, 7)

fun ColorScheme.palerSurface(): Color {
    val hsl = colorToHsl(surface)
    val delta = if (background.luminance() < 0.5f) -0.05f else 0.02f
    return hslToColor(hsl[0], hsl[1], (hsl[2] + delta).coerceIn(0f, 1f))
}

val Typography.header: TextStyle
    get() = bodyMedium.copy(fontWeight = FontWeight.SemiBold)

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
        ThemeStyle.NEUTRAL -> StyleParams(baseH, rawS.coerceIn(0.10f, 0.25f), baseH, 0.6f, (baseH + 30f) % 360f, 0.5f, 0.03f)
        ThemeStyle.VIBRANT -> StyleParams(baseH, rawS.coerceIn(0.60f, 0.98f), (baseH + 18f) % 360f, 0.75f, (baseH + 48f) % 360f, 0.80f, 0.12f)
        ThemeStyle.EXPRESSIVE -> StyleParams(baseH, rawS.coerceIn(0.55f, 0.92f), (baseH + 120f) % 360f, 0.55f, (baseH + 240f) % 360f, 0.70f, 0.10f)
        ThemeStyle.RAINBOW -> StyleParams(baseH, rawS.coerceIn(0.50f, 0.88f), (baseH + 60f) % 360f, 0.65f, (baseH + 180f) % 360f, 0.70f, 0.02f)
        ThemeStyle.FRUIT_SALAD -> StyleParams(baseH, rawS.coerceIn(0.55f, 0.92f), (baseH + 30f) % 360f, 0.70f, (baseH + 300f) % 360f, 0.75f, 0.08f)
        ThemeStyle.MONOCHROME -> StyleParams(baseH, 0f, baseH, 0f, baseH, 0f, 0f)
        ThemeStyle.FIDELITY -> StyleParams(baseH, rawS.coerceIn(0.15f, 0.98f), (baseH + 12f) % 360f, 0.65f, (baseH + 36f) % 360f, 0.70f, (rawS * 0.16f).coerceIn(0.03f, 0.16f))
        ThemeStyle.CONTENT -> StyleParams(baseH, rawS.coerceIn(0.18f, 0.95f), baseH, 0.55f, (baseH + 45f) % 360f, 0.60f, (rawS * 0.18f).coerceIn(0.04f, 0.18f))
        ThemeStyle.TONAL_SPOT -> StyleParams(baseH, rawS.coerceIn(0.28f, 0.85f), (baseH + 24f) % 360f, 0.55f, (baseH + 60f) % 360f, 0.65f, (rawS * 0.14f).coerceIn(0.04f, 0.14f))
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
    val base = when (colorTheme) {
        DesktopColorTheme.DEFAULT -> if (isDark) DefaultDark else DefaultLight
        DesktopColorTheme.CUSTOM -> generateSeedColorScheme(
            Color(customThemeColorHex),
            isDark,
            amoledDark,
            customThemeStyle,
        )
        DesktopColorTheme.CLOUDFLARE -> if (isDark) CloudflareDark else CloudflareLight
        DesktopColorTheme.COTTONCANDY -> if (isDark) CottoncandyDark else CottoncandyLight
        DesktopColorTheme.DOOM -> if (isDark) DoomDark else DoomLight
        DesktopColorTheme.GREEN_APPLE -> if (isDark) GreenAppleDark else GreenAppleLight
        DesktopColorTheme.LAVENDER -> if (isDark) LavenderDark else LavenderLight
        DesktopColorTheme.MATRIX -> if (isDark) MatrixDark else MatrixLight
        DesktopColorTheme.MIDNIGHT_DUSK -> if (isDark) MidnightDuskDark else MidnightDuskLight
        DesktopColorTheme.MOCHA -> if (isDark) MochaDark else MochaLight
        DesktopColorTheme.MONOCHROME -> if (isDark) MonochromeDark else MonochromeLight
        DesktopColorTheme.NORD -> if (isDark) NordDark else NordLight
        DesktopColorTheme.SAPPHIRE -> if (isDark) SapphireDark else SapphireLight
        DesktopColorTheme.STRAWBERRY -> if (isDark) StrawberryDark else StrawberryLight
        DesktopColorTheme.TAKO -> if (isDark) TakoDark else TakoLight
        DesktopColorTheme.TEAL_TURQUOISE -> if (isDark) TealTurquoiseDark else TealTurquoiseLight
        DesktopColorTheme.TIDAL_WAVE -> if (isDark) TidalWaveDark else TidalWaveLight
        DesktopColorTheme.TOKYO_NIGHT -> if (isDark) TokyoNightDark else TokyoNightLight
        DesktopColorTheme.YIN_YANG -> if (isDark) YinYangDark else YinYangLight
        DesktopColorTheme.YOTSUBA -> if (isDark) YotsubaDark else YotsubaLight
    }
    return if (isDark && amoledDark && colorTheme != DesktopColorTheme.CUSTOM) {
        applyAmoled(base)
    } else if (colorTheme != DesktopColorTheme.CUSTOM) {
        ensureSurfaceHierarchy(base, isDark)
    } else {
        base
    }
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
