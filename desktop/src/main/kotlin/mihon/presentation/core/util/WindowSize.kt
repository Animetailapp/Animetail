package mihon.presentation.core.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo

private const val TABLET_UI_REQUIRED_SCREEN_WIDTH_DP = 720

fun isTabletUiForWidthDp(widthDp: Float): Boolean = widthDp >= TABLET_UI_REQUIRED_SCREEN_WIDTH_DP

@Composable
@ReadOnlyComposable
fun isTabletUi(): Boolean {
    val density = LocalDensity.current
    val widthPx = LocalWindowInfo.current.containerSize.width
    val widthDp = with(density) { widthPx.toDp().value }
    return isTabletUiForWidthDp(widthDp)
}
