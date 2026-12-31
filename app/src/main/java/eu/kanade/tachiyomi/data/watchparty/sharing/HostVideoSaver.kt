package eu.kanade.tachiyomi.data.watchparty.sharing

import com.hippo.unifile.UniFile
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.data.watchparty.room.WatchedContent
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.util.storage.DiskUtil
import kotlinx.coroutines.ensureActive
import okhttp3.Request
import tachiyomi.core.common.util.lang.withIOContext
import tachiyomi.domain.storage.service.StorageManager
import java.io.IOException
import java.text.DecimalFormat
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext

/** Copies the file of the host to the local source, where whoever doesn't have its extension can still watch it. */
@Inject
class HostVideoSaver(
    private val storageManager: StorageManager,
    private val networkHelper: NetworkHelper,
) {
    /** @throws IOException when it can't be copied whole, and then nothing is left behind. */
    suspend fun save(video: HostVideo.Available, content: WatchedContent, onProgress: (percentage: Int) -> Unit) =
        withIOContext {
            val folderName = DiskUtil.buildValidFilename(content.folderName())
            val folder = storageManager.getLocalAnimeSourceDirectory()?.createDirectory(folderName)
                ?: throw IOException("There is no folder for the local source")
            val name = DiskUtil.buildValidFilename(content.fileName())
            val partial = folder.createFile("$name.part") ?: throw IOException("The file can't be created")
            try {
                val extension = copy(video.request.url, partial, onProgress)
                if (!partial.renameTo(folder.freeName(name, extension))) throw IOException("The file can't be renamed")
            } catch (e: Throwable) {
                partial.delete()
                // Or the local source would show an anime without episodes.
                if (folder.listFiles().isNullOrEmpty()) folder.delete()
                throw e
            }
        }

    /** @return the extension its bytes say it has. */
    private suspend fun copy(url: String, target: UniFile, onProgress: (Int) -> Unit): String {
        // Its cache would keep a second copy.
        val client = networkHelper.client.newBuilder().callTimeout(0, TimeUnit.MILLISECONDS).cache(null).build()
        client.newCall(Request.Builder().url(url).build()).execute().use { response ->
            if (!response.isSuccessful) throw IOException("The host answered ${response.code}")
            val length = response.body.contentLength()
            val source = response.body.source()
            val extension = if (source.request(MKV_START.size.toLong()) &&
                startsLikeMkv(source.peek().readByteArray(4))
            ) {
                "mkv"
            } else {
                "mp4"
            }
            var copied = 0L
            var toldPercentage = 0
            target.openOutputStream().use { output ->
                val buffer = ByteArray(BUFFER_BYTES)
                while (true) {
                    coroutineContext.ensureActive()
                    val read = source.read(buffer)
                    if (read == -1) break
                    output.write(buffer, 0, read)
                    copied += read
                    val percentage = if (length > 0) (copied * 100 / length).toInt() else 0
                    if (percentage != toldPercentage) {
                        toldPercentage = percentage
                        onProgress(percentage)
                    }
                }
            }
            if (length > 0 && copied != length) throw IOException("Only $copied of $length bytes arrived")
            return extension
        }
    }

    /** The folder may already have an episode of the user with that name. */
    private fun UniFile.freeName(name: String, extension: String): String =
        generateSequence(1) { it + 1 }
            .map { if (it == 1) "$name.$extension" else "$name ($it).$extension" }
            .first { findFile(it) == null }

    private fun startsLikeMkv(start: ByteArray) = start.contentEquals(MKV_START)

    private fun WatchedContent.folderName() = title

    private fun WatchedContent.fileName() =
        if (episodeNumber >= 0) "Episode ${DecimalFormat("#.###").format(episodeNumber)}" else episodeName

    private companion object {
        val MKV_START = byteArrayOf(0x1A, 0x45, 0xDF.toByte(), 0xA3.toByte())
        const val BUFFER_BYTES = 256 * 1024
    }
}
