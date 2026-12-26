package eu.kanade.presentation.reader

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import com.animetail.desktop.core.AppSettings
import eu.kanade.presentation.reader.settings.ReaderColorPreset
import eu.kanade.tachiyomi.ui.reader.viewer.toComposeBlendMode

@Composable
fun ReaderContentOverlay(
    settings: AppSettings,
    effectiveColorPreset: ReaderColorPreset,
    modifier: Modifier = Modifier,
) {
    val effectiveBrightness = when (effectiveColorPreset) {
        ReaderColorPreset.NIGHT -> (settings.readerCustomBrightness - 35).coerceIn(-75, 100)
        else -> settings.readerCustomBrightness
    }
    if (effectiveBrightness < 0) {
        val dimAlpha = (-effectiveBrightness / 100f).coerceIn(0f, 0.75f)
        Box(modifier = modifier.fillMaxSize().background(Color.Black.copy(alpha = dimAlpha)))
    } else if (effectiveBrightness > 0) {
        val brightAlpha = (effectiveBrightness / 100f * 0.55f).coerceIn(0f, 0.55f)
        Box(modifier = modifier.fillMaxSize().background(Color.White.copy(alpha = brightAlpha)))
    }
    if (effectiveColorPreset == ReaderColorPreset.SEPIA) {
        Canvas(modifier = modifier.fillMaxSize()) {
            drawRect(color = Color(0x45D4A36A), blendMode = BlendMode.Multiply)
        }
    }
    if (settings.readerColorFilterEnabled) {
        val tint = Color(
            red = settings.readerColorFilterR.coerceIn(0, 255) / 255f,
            green = settings.readerColorFilterG.coerceIn(0, 255) / 255f,
            blue = settings.readerColorFilterB.coerceIn(0, 255) / 255f,
            alpha = settings.readerColorFilterA.coerceIn(0, 255) / 255f,
        )
        val blend = settings.readerColorFilterBlend.toComposeBlendMode()
        Canvas(modifier = modifier.fillMaxSize()) {
            drawRect(color = tint, blendMode = blend)
        }
    }
}
