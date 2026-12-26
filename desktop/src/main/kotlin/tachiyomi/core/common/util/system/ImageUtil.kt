package tachiyomi.core.common.util.system

import logcat.LogPriority
import okio.Buffer
import okio.BufferedSource
import java.awt.Color
import java.awt.Graphics2D
import java.awt.geom.AffineTransform
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import javax.imageio.ImageIO
import kotlin.math.max

/**
 * Pure-JVM desktop implementation of Android `ImageUtil` backed by magic-byte header
 * sniffing and `javax.imageio.ImageIO` / `BufferedImage`.
 */
object ImageUtil {

    enum class ImageType(val mime: String, val extension: String) {
        AVIF("image/avif", "avif"),
        GIF("image/gif", "gif"),
        HEIF("image/heif", "heif"),
        JPEG("image/jpeg", "jpg"),
        JXL("image/jxl", "jxl"),
        PNG("image/png", "png"),
        WEBP("image/webp", "webp"),
        JP2("image/jp2", "jp2"),
        JPX("image/jpx", "jpx"),
    }

    enum class Side {
        RIGHT,
        LEFT,
    }

    fun isImage(name: String?, openStream: (() -> InputStream)? = null): Boolean {
        if (name == null) return false
        val extension = name.substringAfterLast('.', "").lowercase()
        return ImageType.entries.any { it.extension == extension } ||
            openStream?.let { findImageType(it) } != null
    }

    fun findImageType(openStream: () -> InputStream): ImageType? {
        return openStream().use { findImageType(it) }
    }

    fun findImageType(stream: InputStream): ImageType? {
        return try {
            val header = ByteArray(32)
            val read = stream.read(header)
            if (read <= 0) return null
            detectImageType(header, read)
        } catch (e: Exception) {
            logcat(LogPriority.ERROR) { "findImageType: ${e.message}" }
            null
        }
    }

    private fun detectImageType(b: ByteArray, len: Int): ImageType? {
        fun u(i: Int): Int = b[i].toInt() and 0xFF
        if (len >= 3 && u(0) == 0xFF && u(1) == 0xD8 && u(2) == 0xFF) return ImageType.JPEG
        if (len >= 8 && u(0) == 0x89 && u(1) == 0x50 && u(2) == 0x4E && u(3) == 0x47) return ImageType.PNG
        if (len >= 6 && b[0] == 'G'.code.toByte() && b[1] == 'I'.code.toByte() && b[2] == 'F'.code.toByte()) {
            return ImageType.GIF
        }
        if (len >= 12 &&
            String(b, 0, 4, Charsets.US_ASCII) == "RIFF" &&
            String(b, 8, 4, Charsets.US_ASCII) == "WEBP"
        ) {
            return ImageType.WEBP
        }
        if (len >= 12 && String(b, 4, 4, Charsets.US_ASCII) == "ftyp") {
            val brand = String(b, 8, 4, Charsets.US_ASCII).lowercase()
            return when (brand) {
                "avif", "avis" -> ImageType.AVIF
                "heic", "heix", "hevc", "hevx", "heim", "heis", "mif1", "msf1" -> ImageType.HEIF
                "jpx ", "jpxb" -> ImageType.JPX
                "jp2 " -> ImageType.JP2
                else -> null
            }
        }
        if (len >= 2 && u(0) == 0xFF && u(1) == 0x0A) return ImageType.JXL
        if (len >= 12 && u(0) == 0x00 && u(1) == 0x00 && u(2) == 0x00 && u(3) == 0x0C &&
            String(b, 4, 4, Charsets.US_ASCII) == "JXL "
        ) {
            return ImageType.JXL
        }
        if (len >= 12 && u(0) == 0x00 && u(1) == 0x00 && u(2) == 0x00 && u(3) == 0x0C &&
            String(b, 4, 4, Charsets.US_ASCII) == "jP  "
        ) {
            return ImageType.JP2
        }
        return null
    }

    fun getExtensionFromMimeType(mime: String?, openStream: () -> InputStream): String {
        val type = mime?.let { m -> ImageType.entries.find { it.mime == m } } ?: findImageType(openStream)
        return type?.extension ?: "jpg"
    }

    fun isAnimatedAndSupported(source: BufferedSource): Boolean {
        return try {
            findImageType(source.peek().inputStream()) == ImageType.GIF
        } catch (e: Exception) {
            logcat(LogPriority.ERROR) { "isAnimatedAndSupported: ${e.message}" }
            false
        }
    }

    fun isWideImage(imageSource: BufferedSource): Boolean {
        val image = ImageIO.read(imageSource.peek().inputStream()) ?: return false
        return image.width > image.height
    }

    fun splitInHalf(imageSource: BufferedSource, side: Side, sidePadding: Int = 0): BufferedSource {
        val src = ImageIO.read(imageSource.peek().inputStream()) ?: return imageSource
        val halfWidth = src.width / 2
        val x = when (side) {
            Side.LEFT -> 0
            Side.RIGHT -> src.width - halfWidth
        }
        val destWidth = halfWidth + sidePadding
        val result = BufferedImage(destWidth, src.height, BufferedImage.TYPE_INT_RGB)
        val g: Graphics2D = result.createGraphics()
        g.color = Color.WHITE
        g.fillRect(0, 0, destWidth, src.height)
        val drawX = if (side == Side.LEFT) sidePadding else 0
        g.drawImage(src, drawX, 0, drawX + halfWidth, src.height, x, 0, x + halfWidth, src.height, null)
        g.dispose()
        return encodeJpeg(result)
    }

    fun rotateImage(imageSource: InputStream, degrees: Float): BufferedSource {
        val bytes = imageSource.readBytes()
        val src = ImageIO.read(ByteArrayInputStream(bytes)) ?: return Buffer().write(bytes)
        val rad = Math.toRadians(degrees.toDouble())
        val sin = kotlin.math.abs(kotlin.math.sin(rad))
        val cos = kotlin.math.abs(kotlin.math.cos(rad))
        val newW = (src.width * cos + src.height * sin).toInt().coerceAtLeast(1)
        val newH = (src.height * cos + src.width * sin).toInt().coerceAtLeast(1)
        val result = BufferedImage(newW, newH, BufferedImage.TYPE_INT_RGB)
        val g = result.createGraphics()
        g.color = Color.WHITE
        g.fillRect(0, 0, newW, newH)
        val at = AffineTransform()
        at.translate((newW - src.width) / 2.0, (newH - src.height) / 2.0)
        at.rotate(rad, src.width / 2.0, src.height / 2.0)
        g.drawRenderedImage(src, at)
        g.dispose()
        return encodeJpeg(result)
    }

    fun splitAndMerge(imageSource: InputStream, upperSide: Side): BufferedSource {
        val bytes = imageSource.readBytes()
        val src = ImageIO.read(ByteArrayInputStream(bytes)) ?: return Buffer().write(bytes)
        val halfW = src.width / 2
        val result = BufferedImage(halfW, src.height * 2, BufferedImage.TYPE_INT_RGB)
        val g = result.createGraphics()
        val firstX = if (upperSide == Side.LEFT) 0 else halfW
        val secondX = if (upperSide == Side.LEFT) halfW else 0
        g.drawImage(src, 0, 0, halfW, src.height, firstX, 0, firstX + halfW, src.height, null)
        g.drawImage(src, 0, src.height, halfW, src.height * 2, secondX, 0, secondX + halfW, src.height, null)
        g.dispose()
        return encodeJpeg(result)
    }

    fun mergeBitmaps(imageBitmap: BufferedImage, imageBitmap2: BufferedImage): BufferedSource {
        val maxHeight = max(imageBitmap.height, imageBitmap2.height)
        val result = BufferedImage(imageBitmap.width + imageBitmap2.width, maxHeight, BufferedImage.TYPE_INT_RGB)
        val g = result.createGraphics()
        g.color = Color.WHITE
        g.fillRect(0, 0, result.width, result.height)
        g.drawImage(imageBitmap, 0, 0, null)
        g.drawImage(imageBitmap2, imageBitmap.width, 0, null)
        g.dispose()
        return encodeJpeg(result)
    }

    private fun encodeJpeg(image: BufferedImage): BufferedSource {
        val out = ByteArrayOutputStream()
        ImageIO.write(image, "jpg", out)
        return Buffer().write(out.toByteArray())
    }
}
