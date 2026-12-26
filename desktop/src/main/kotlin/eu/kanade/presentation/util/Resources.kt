package eu.kanade.presentation.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.toComposeImageBitmap
import javax.imageio.ImageIO

/**
 * Loads a classpath raster image as a [BitmapPainter] for desktop resources.
 */
@Composable
fun rememberResourceBitmapPainter(resourcePath: String): BitmapPainter? = remember(resourcePath) {
    val stream = Thread.currentThread().contextClassLoader?.getResourceAsStream(resourcePath)
        ?: object {}.javaClass.classLoader?.getResourceAsStream(resourcePath)
        ?: return@remember null
    runCatching {
        stream.use { input ->
            ImageIO.read(input)?.toComposeImageBitmap()?.let(::BitmapPainter)
        }
    }.getOrNull()
}
