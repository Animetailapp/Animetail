package android.util

import java.util.Base64 as JavaBase64

object Base64 {
    const val DEFAULT: Int = 0
    const val NO_PADDING: Int = 1
    const val NO_WRAP: Int = 2
    const val CRLF: Int = 4
    const val URL_SAFE: Int = 8
    const val NO_CLOSE: Int = 16

    @JvmStatic
    fun encodeToString(input: ByteArray, flags: Int): String {
        val encoder = when {
            (flags and URL_SAFE) != 0 -> JavaBase64.getUrlEncoder()
            (flags and NO_WRAP) != 0 -> JavaBase64.getEncoder()
            else -> JavaBase64.getMimeEncoder(76, byteArrayOf('\n'.code.toByte()))
        }
        val finalEncoder = if ((flags and NO_PADDING) != 0) encoder.withoutPadding() else encoder
        return finalEncoder.encodeToString(input)
    }

    @JvmStatic
    fun encode(input: ByteArray, flags: Int): ByteArray =
        encodeToString(input, flags).toByteArray(Charsets.US_ASCII)

    @JvmStatic
    fun decode(str: String, flags: Int): ByteArray {
        val cleaned = str.replace("\n", "").replace("\r", "").trim()
        val decoder = if ((flags and URL_SAFE) != 0) {
            JavaBase64.getUrlDecoder()
        } else {
            JavaBase64.getDecoder()
        }
        return decoder.decode(cleaned)
    }

    @JvmStatic
    fun decode(input: ByteArray, flags: Int): ByteArray =
        decode(String(input, Charsets.US_ASCII), flags)
}
