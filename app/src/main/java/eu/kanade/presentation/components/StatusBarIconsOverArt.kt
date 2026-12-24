package eu.kanade.presentation.components

import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/** Light status bar icons while [overArt], whatever the theme; the activity's own appearance comes back after. */
@Composable
fun StatusBarIconsOverArt(overArt: Boolean) {
    val view = LocalView.current
    if (view.isInEditMode) return
    DisposableEffect(view, overArt) {
        val window = (view.context as? Activity)?.window ?: return@DisposableEffect onDispose {}
        val controller = WindowCompat.getInsetsController(window, view)
        val themed = controller.isAppearanceLightStatusBars
        if (overArt) controller.isAppearanceLightStatusBars = false
        onDispose { controller.isAppearanceLightStatusBars = themed }
    }
}
