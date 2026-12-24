package android.graphics

import java.io.InputStream
import java.io.OutputStream

class Bitmap(val width: Int = 1, val height: Int = 1) {
    enum class CompressFormat {
        JPEG,
        PNG,
        WEBP,
        WEBP_LOSSY,
        WEBP_LOSSLESS,
    }

    enum class Config {
        ALPHA_8,
        RGB_565,
        ARGB_4444,
        ARGB_8888,
        RGBA_F16,
        HARDWARE,
    }

    fun compress(format: CompressFormat, quality: Int, stream: OutputStream): Boolean = false
    fun recycle() = Unit
}

object BitmapFactory {
    @JvmStatic fun decodeStream(isStream: InputStream?): Bitmap? = null

    @JvmStatic fun decodeByteArray(data: ByteArray, offset: Int, length: Int): Bitmap? = null
}
