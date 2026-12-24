package eu.kanade.tachiyomi.ui.player.loader

import eu.kanade.tachiyomi.animesource.model.Video
import eu.kanade.tachiyomi.ui.player.cache.isLoopbackUrl
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Headers
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException

/**
 * Asks the host for the first byte of [video], without playing it. Videos served by the extension
 * itself count as working, since their link was just made.
 */
suspend fun OkHttpClient.canOpen(video: Video, sourceHeaders: Headers): Boolean {
    val url = video.videoUrl.toHttpUrlOrNull() ?: return video.videoUrl.isNotEmpty()
    if (video.videoUrl.isLoopbackUrl() || video.usesHttpServer()) return true
    val request = Request.Builder()
        .url(url)
        .headers(video.headers ?: sourceHeaders)
        .header("Range", "bytes=0-0")
        .build()
    return withContext(Dispatchers.IO) {
        try {
            newCall(request).execute().use { it.isSuccessful }
        } catch (_: IOException) {
            false
        }
    }
}
