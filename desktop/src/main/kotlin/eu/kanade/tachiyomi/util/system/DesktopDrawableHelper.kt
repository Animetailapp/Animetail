package eu.kanade.tachiyomi.util.system

import java.awt.image.BufferedImage

object DesktopDrawableHelper {
    fun tint(image: BufferedImage, argb: Int): BufferedImage {
        val out = BufferedImage(image.width, image.height, BufferedImage.TYPE_INT_ARGB)
        val tintR = (argb ushr 16) and 0xFF
        val tintG = (argb ushr 8) and 0xFF
        val tintB = argb and 0xFF
        for (y in 0 until image.height) {
            for (x in 0 until image.width) {
                val a = (image.getRGB(x, y) ushr 24) and 0xFF
                out.setRGB(x, y, (a shl 24) or (tintR shl 16) or (tintG shl 8) or tintB)
            }
        }
        return out
    }
}
