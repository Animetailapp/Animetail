package eu.kanade.presentation.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import com.animetail.desktop.core.ThemeStyle
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.ui.theme.CoverBasedTheme as DesktopCoverBasedTheme

@Composable
fun CoverBasedTheme(
    entry: MediaEntry,
    enabled: Boolean = true,
    isDark: Boolean = isSystemInDarkTheme(),
    amoled: Boolean = false,
    style: ThemeStyle = ThemeStyle.TONAL_SPOT,
    content: @Composable () -> Unit,
) {
    DesktopCoverBasedTheme(
        coverUrl = entry.thumbnailUrl,
        enabled = enabled,
        isDark = isDark,
        amoled = amoled,
        style = style,
        content = content,
    )
}

@Composable
fun CoverBasedTheme(
    thumbnailUrl: String?,
    enabled: Boolean = true,
    isDark: Boolean = isSystemInDarkTheme(),
    amoled: Boolean = false,
    style: ThemeStyle = ThemeStyle.TONAL_SPOT,
    content: @Composable () -> Unit,
) {
    DesktopCoverBasedTheme(
        coverUrl = thumbnailUrl,
        enabled = enabled,
        isDark = isDark,
        amoled = amoled,
        style = style,
        content = content,
    )
}
