package eu.kanade.tachiyomi.data.coil

import java.awt.image.BufferedImage
import java.io.InputStream
import javax.imageio.ImageIO

object DesktopImageDecoder {
    fun decode(input: InputStream): BufferedImage? = runCatching {
        input.use { ImageIO.read(it) }
    }.getOrNull()

    fun isAnimatedGif(header: ByteArray): Boolean {
        if (header.size < 6) return false
        val sig = String(header, 0, 6, Charsets.US_ASCII)
        return sig == "GIF87a" || sig == "GIF89a"
    }
}
