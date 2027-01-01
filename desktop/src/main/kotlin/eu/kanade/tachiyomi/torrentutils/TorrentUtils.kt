package eu.kanade.tachiyomi.torrentutils

import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.player.TorrentServerConfig
import com.animetail.desktop.player.TorrentStreamService
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.torrentutils.model.DeadTorrentException
import eu.kanade.tachiyomi.torrentutils.model.TorrentFile
import eu.kanade.tachiyomi.torrentutils.model.TorrentInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import okhttp3.Request
import uy.kohesive.injekt.injectLazy
import java.io.ByteArrayOutputStream
import java.net.SocketTimeoutException
import java.security.MessageDigest

/**
 * Pure JVM port of Android's `TorrentUtils` supporting both magnet links (via TorrServer config)
 * and direct `.torrent` file metadata parsing (bencode info-dict + SHA-1 info_hash).
 */
object TorrentUtils {
    private val network: NetworkHelper by injectLazy()

    @Volatile
    var settingsProvider: (() -> AppSettings)? = null

    suspend fun getTorrentInfo(url: String, title: String): TorrentInfo = withContext(Dispatchers.IO) {
        if (url.startsWith("magnet:", ignoreCase = true)) {
            val hash = Regex("""xt=urn:btih:([A-Za-z0-9]+)""", RegexOption.IGNORE_CASE)
                .find(url)
                ?.groupValues
                ?.getOrNull(1)
                ?.lowercase()
                ?: throw DeadTorrentException("Invalid magnet URI: missing btih hash")
            val trackers = Regex("""[?&]tr=([^&]+)""", RegexOption.IGNORE_CASE)
                .findAll(url)
                .map { java.net.URLDecoder.decode(it.groupValues[1], "UTF-8") }
                .toList()
            val cfg = settingsProvider?.invoke()?.let { TorrentServerConfig.fromSettings(it) }
            if (cfg != null && cfg.enabled) {
                try {
                    TorrentStreamService().resolveToStreamUrl(cfg, url).getOrThrow()
                } catch (_: SocketTimeoutException) {
                    throw DeadTorrentException("TorrServer timed out")
                }
            }
            TorrentInfo(
                title = title,
                files = listOf(
                    TorrentFile(path = title, indexFile = 0, size = -1L, torrentHash = hash, trackers = trackers),
                ),
                hash = hash,
                size = -1L,
                trackers = trackers,
            )
        } else {
            val req = Request.Builder().url(url).get().build()
            network.client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) throw DeadTorrentException("HTTP ${resp.code} fetching .torrent")
                parseTorrentBytes(resp.body.bytes(), overrideTitle = title)
            }
        }
    }

    @Deprecated(
        message = "Binary compatibility shim for non-suspend fork signatures",
        level = DeprecationLevel.HIDDEN,
    )
    @JvmName("getTorrentInfo")
    fun blockingShimForGetTorrentInfo(url: String, title: String): TorrentInfo =
        runBlocking { getTorrentInfo(url, title) }

    /**
     * Parses raw bencoded `.torrent` bytes into [TorrentInfo] including exact SHA-1 `info_hash`.
     */
    fun parseTorrentBytes(bytes: ByteArray, overrideTitle: String? = null): TorrentInfo {
        val parser = BencodeReader(bytes)
        val root = parser.readValue() as? Map<*, *>
            ?: throw DeadTorrentException("Invalid .torrent root dictionary")
        val infoStart = parser.infoValueStart
        val infoEnd = parser.infoValueEnd
        val infoHash = if (infoStart >= 0 && infoEnd > infoStart) {
            MessageDigest.getInstance("SHA-1")
                .digest(bytes.copyOfRange(infoStart, infoEnd))
                .joinToString("") { "%02x".format(it) }
        } else {
            throw DeadTorrentException("Missing info dictionary in .torrent")
        }
        val info = root["info"] as? Map<*, *>
            ?: throw DeadTorrentException("Invalid info dictionary in .torrent")
        val name = (info["name"] as? ByteArray)?.toString(Charsets.UTF_8).orEmpty()
        val trackers = buildList {
            (root["announce"] as? ByteArray)?.toString(Charsets.UTF_8)?.takeIf { it.isNotBlank() }?.let(::add)
            (root["announce-list"] as? List<*>)?.forEach { tier ->
                (tier as? List<*>)?.forEach { tr ->
                    (tr as? ByteArray)?.toString(Charsets.UTF_8)?.takeIf { it.isNotBlank() }?.let(::add)
                }
            }
        }.distinct()

        val filesList = info["files"] as? List<*>
        val files = if (filesList != null) {
            filesList.mapIndexedNotNull { idx, raw ->
                val fMap = raw as? Map<*, *> ?: return@mapIndexedNotNull null
                val length = (fMap["length"] as? Long) ?: 0L
                val pathParts = (fMap["path"] as? List<*>)
                    ?.mapNotNull { (it as? ByteArray)?.toString(Charsets.UTF_8) }
                    .orEmpty()
                TorrentFile(
                    path = pathParts.joinToString("/").ifBlank { name },
                    indexFile = idx,
                    size = length,
                    torrentHash = infoHash,
                    trackers = trackers,
                )
            }
        } else {
            val length = (info["length"] as? Long) ?: -1L
            listOf(TorrentFile(path = name, indexFile = 0, size = length, torrentHash = infoHash, trackers = trackers))
        }
        val totalSize = files.filter { it.size > 0L }.sumOf { it.size }.takeIf { it > 0L } ?: -1L
        return TorrentInfo(
            title = overrideTitle?.takeIf { it.isNotBlank() } ?: name,
            files = files,
            hash = infoHash,
            size = totalSize,
            trackers = trackers,
        )
    }

    private class BencodeReader(private val data: ByteArray) {
        private var pos = 0
        var infoValueStart = -1
        var infoValueEnd = -1

        fun readValue(): Any? {
            if (pos >= data.size) return null
            return when (data[pos].toInt().toChar()) {
                'i' -> readInt()
                'l' -> readList()
                'd' -> readDict()
                in '0'..'9' -> readBytes()
                else -> throw DeadTorrentException("Unexpected bencode byte at $pos")
            }
        }

        private fun readInt(): Long {
            pos++ // 'i'
            val end = data.indexOf('e'.code.toByte(), pos)
            if (end < 0) throw DeadTorrentException("Unterminated bencode int")
            val num = data.copyOfRange(pos, end).toString(Charsets.US_ASCII).toLong()
            pos = end + 1
            return num
        }

        private fun readBytes(): ByteArray {
            val colon = data.indexOf(':'.code.toByte(), pos)
            if (colon < 0) throw DeadTorrentException("Unterminated bencode string length")
            val len = data.copyOfRange(pos, colon).toString(Charsets.US_ASCII).toInt()
            pos = colon + 1
            val out = data.copyOfRange(pos, (pos + len).coerceAtMost(data.size))
            pos += len
            return out
        }

        private fun readList(): List<Any?> {
            pos++ // 'l'
            val list = mutableListOf<Any?>()
            while (pos < data.size && data[pos] != 'e'.code.toByte()) {
                list.add(readValue())
            }
            pos++ // 'e'
            return list
        }

        private fun readDict(): Map<String, Any?> {
            pos++ // 'd'
            val map = LinkedHashMap<String, Any?>()
            while (pos < data.size && data[pos] != 'e'.code.toByte()) {
                val key = readBytes().toString(Charsets.UTF_8)
                val vStart = pos
                val value = readValue()
                if (key == "info" && infoValueStart < 0) {
                    infoValueStart = vStart
                    infoValueEnd = pos
                }
                map[key] = value
            }
            pos++ // 'e'
            return map
        }

        private fun ByteArray.indexOf(target: Byte, from: Int): Int {
            for (i in from until size) if (this[i] == target) return i
            return -1
        }
    }

    /** Utility used by tests and encoders to build simple bencoded payloads. */
    @Suppress("unused")
    internal fun bencodeBytes(bytes: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        out.write("${bytes.size}:".toByteArray(Charsets.US_ASCII))
        out.write(bytes)
        return out.toByteArray()
    }
}
