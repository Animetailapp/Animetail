package aniyomi.util

import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder

/**
 * Pure-JVM desktop image DataSaver proxies (BandwidthHero, wsrv.nl, reSmush.it).
 */
interface DataSaver {

    fun compress(imageUrl: String): String

    companion object {
        val NoOp: DataSaver = object : DataSaver {
            override fun compress(imageUrl: String): String = imageUrl
        }
    }
}

class BandwidthHeroDataSaver(
    private val serverUrl: String,
    private val ignoreJpeg: Boolean = false,
    private val ignoreGif: Boolean = true,
    private val outputJpeg: Boolean = true,
    private val quality: Int = 80,
    private val grayscale: Boolean = false,
) : DataSaver {
    override fun compress(imageUrl: String): String {
        val base = serverUrl.trimEnd('/')
        if (base.isBlank() || imageUrl.contains(base)) return imageUrl
        if (shouldSkip(imageUrl, ignoreJpeg, ignoreGif)) return imageUrl
        val escaped = URLEncoder.encode(imageUrl, Charsets.UTF_8.name())
        val jpg = if (outputJpeg) "1" else "0"
        val bw = if (grayscale) "1" else "0"
        return "$base/?jpg=$jpg&l=$quality&bw=$bw&url=$escaped"
    }
}

class WsrvNlDataSaver(
    private val ignoreJpeg: Boolean = false,
    private val ignoreGif: Boolean = true,
    private val outputJpeg: Boolean = false,
    private val quality: Int = 80,
) : DataSaver {
    override fun compress(imageUrl: String): String {
        if (shouldSkip(imageUrl, ignoreJpeg, ignoreGif)) return imageUrl
        val animated = imageUrl.contains(".webp", true) || imageUrl.contains(".gif", true)
        return if (animated) {
            if (!outputJpeg) {
                "https://wsrv.nl/?url=$imageUrl&q=$quality&n=-1"
            } else {
                "https://wsrv.nl/?url=$imageUrl&output=jpg&q=$quality&n=-1"
            }
        } else {
            val out = if (outputJpeg) "jpg" else "webp"
            "https://wsrv.nl/?url=$imageUrl&output=$out&q=$quality"
        }
    }
}

class ReSmushItDataSaver(
    private val client: OkHttpClient,
    private val ignoreJpeg: Boolean = false,
    private val ignoreGif: Boolean = true,
    private val quality: Int = 80,
) : DataSaver {
    override fun compress(imageUrl: String): String {
        if (shouldSkip(imageUrl, ignoreJpeg, ignoreGif)) return imageUrl
        return runCatching {
            val request = Request.Builder()
                .url("http://api.resmush.it/ws.php?img=$imageUrl&qlty=$quality")
                .build()
            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return@use imageUrl
                val body = resp.body.string()
                body.substringAfter("\"dest\":\"").substringBefore("\",").ifBlank { imageUrl }
            }
        }.getOrDefault(imageUrl)
    }
}

private fun shouldSkip(url: String, ignoreJpeg: Boolean, ignoreGif: Boolean): Boolean {
    if (ignoreJpeg && (url.contains(".jpeg", true) || url.contains(".jpg", true))) return true
    if (ignoreGif && url.contains(".gif", true)) return true
    return false
}
