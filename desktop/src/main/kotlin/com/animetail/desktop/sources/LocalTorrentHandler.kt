package com.animetail.desktop.sources

import aniyomi.core.common.torrent.DisabledTorrServerException
import aniyomi.core.common.torrent.TorrentFileIndex
import aniyomi.core.common.torrent.TorrentFileSelector
import aniyomi.core.common.torrent.TorrentHelpers
import aniyomi.core.common.torrent.TorrentServerApi
import aniyomi.core.common.torrent.bencode.BencodeParser
import aniyomi.core.common.torrent.bencode.BencodeValue
import aniyomi.core.common.torrent.model.FileStats
import aniyomi.core.common.torrent.model.Torrent
import com.animetail.desktop.i18n.LocaleManager
import com.animetail.desktop.player.TorrentServerConfig
import com.animetail.desktop.player.TorrentStreamService
import eu.kanade.tachiyomi.animesource.model.Video
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.Headers
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.net.URI
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.concurrent.TimeUnit

data class ResolvedLocalTorrent(
    val metadata: Torrent,
    val hash: String,
    val fileIndex: Int,
    val fileName: String,
    val streamUrl: String,
)

/**
 * Local `.torrent` file handler matching Android's `LocalAnimeSource` + `PlayerActivity.torrentLinkHandler`.
 *
 * Reuses Android's pure-JVM `aniyomi.core.common.torrent` stack ([BencodeParser], [TorrentHelpers],
 * [TorrentFileSelector], [TorrentServerApi], [DisabledTorrServerException]) to parse local `.torrent`
 * metadata, enforce the TorrServer enabled guard, upload local `.torrent` bytes to TorrServer's
 * `/torrent/upload` endpoint, and build a playable HTTP `/stream` URL for libmpv.
 */
object LocalTorrentHandler {

    private val TORRENT_MEDIA_TYPE = "application/x-bittorrent".toMediaType()
    private val VIDEO_EXTENSIONS = setOf("mkv", "mp4", "avi", "webm", "mov", "m4v", "ts", "wmv", "flv")

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    private val defaultClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    /**
     * Returns true when [urlOrPath] syntactically points to a local `.torrent` file
     * (excluding `http://`, `https://`, and `magnet:` URLs).
     */
    fun isLocalTorrentPath(urlOrPath: String): Boolean {
        val trimmed = urlOrPath.trim()
        if (trimmed.isEmpty()) return false
        val lower = trimmed.lowercase(Locale.ROOT)
        if (lower.startsWith("http://") || lower.startsWith("https://") || lower.startsWith("magnet:")) {
            return false
        }
        return lower.substringBefore('?').substringBefore('#').endsWith(".torrent")
    }

    /**
     * Returns true when [urlOrPath] resolves to an existing local `.torrent` file on disk.
     */
    fun isLocalTorrentFile(urlOrPath: String): Boolean {
        if (!isLocalTorrentPath(urlOrPath)) return false
        val file = toLocalFile(urlOrPath) ?: return false
        return file.exists() && file.isFile
    }

    fun toLocalFile(urlOrPath: String): File? {
        val trimmed = urlOrPath.trim()
        if (trimmed.isEmpty()) return null
        return if (trimmed.startsWith("file:", ignoreCase = true)) {
            runCatching { File(URI(trimmed)) }.getOrNull()
        } else {
            File(trimmed)
        }
    }

    /**
     * Parses a local `.torrent` file into Android's [Torrent] model using [BencodeParser] and [TorrentHelpers].
     */
    fun parseMetadata(torrentFile: File): Torrent {
        if (!torrentFile.exists() || !torrentFile.isFile) {
            throw IOException("Torrent file not found: ${torrentFile.absolutePath}")
        }
        return parseMetadata(torrentFile.readBytes())
    }

    /**
     * Parses raw bencoded `.torrent` bytes into Android's [Torrent] model using [BencodeParser] and [TorrentHelpers].
     */
    fun parseMetadata(rawBytes: ByteArray): Torrent {
        if (rawBytes.isEmpty()) throw IllegalArgumentException("Empty .torrent file")
        // Validate top-level bencode structure via Android's BencodeParser first
        val root = BencodeParser.parse(ByteArrayInputStream(rawBytes)) as? BencodeValue.Dictionary
            ?: throw IllegalArgumentException("Invalid .torrent bencode dictionary")
        if (root.getByString("info") !is BencodeValue.Dictionary) {
            throw IllegalArgumentException("Missing info dictionary in .torrent file")
        }
        return TorrentHelpers.parseTorrentDetailsFromTorrentFileContent(ByteArrayInputStream(rawBytes))
    }

    /**
     * Selects the 1-based TorrServer file index using Android's [TorrentFileSelector] when files carry
     * server IDs, falling back to largest video file or `1` for single-file torrents.
     */
    fun selectFileIndex(
        torrent: Torrent,
        videoTitle: String = "",
        preferredIndex: TorrentFileIndex? = null,
    ): Int {
        val stats = torrent.fileStats.orEmpty()
        if (stats.isEmpty()) return preferredIndex?.fallbackId ?: 1

        // Prefer video files when selecting among multi-file torrents (skip NFO/subs/sample extras)
        val normalizedStats = stats.mapIndexed { idx, fs ->
            if (fs.id != null) fs else fs.copy(id = idx + 1)
        }
        val videoStats = normalizedStats.filter { fs ->
            val ext = fs.path.substringAfterLast('.', "").lowercase(Locale.ROOT)
            ext in VIDEO_EXTENSIONS
        }
        val candidates = videoStats.ifEmpty { normalizedStats }
        return TorrentFileSelector.select(candidates, preferredIndex, videoTitle)
            ?: preferredIndex?.fallbackId
            ?: candidates.maxByOrNull { it.length }?.id
            ?: 1
    }

    /**
     * Builds a canonical `magnet:` link from parsed [Torrent] metadata (infohash + name + trackers).
     */
    fun toMagnetLink(torrent: Torrent, extraTrackers: List<String> = emptyList()): String {
        val hash = torrent.hash?.trim().orEmpty()
        require(hash.isNotBlank()) { "Torrent metadata missing infohash" }
        val encodedName = URLEncoder.encode(torrent.title, StandardCharsets.UTF_8)
        val allTrackers = (torrent.trackers.orEmpty() + extraTrackers)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
        return buildString {
            append("magnet:?xt=urn:btih:")
            append(hash)
            if (torrent.title.isNotBlank()) {
                append("&dn=")
                append(encodedName)
            }
            allTrackers.forEach { tr ->
                append("&tr=")
                append(URLEncoder.encode(tr, StandardCharsets.UTF_8))
            }
        }
    }

    /**
     * Resolves a local `.torrent` file through TorrServer matching Android's `PlayerActivity.torrentLinkHandler`:
     * 1. Enforces TorrServer enabled guard via [DisabledTorrServerException].
     * 2. Parses `.torrent` metadata via [BencodeParser] / [TorrentHelpers].
     * 3. Uploads `.torrent` bytes to TorrServer `POST /torrent/upload` (via [torrentServerApi] when targeting
     *    default local loopback without custom auth, or via [client] with full [TorrentServerConfig] support).
     * 4. Selects the playable file via [TorrentFileSelector] and builds the `/stream` playback URL.
     */
    suspend fun resolveLocalTorrent(
        torrentFile: File,
        config: TorrentServerConfig,
        videoTitle: String = "",
        torrentServerApi: TorrentServerApi? = null,
        client: OkHttpClient = defaultClient,
    ): Result<ResolvedLocalTorrent> = withContext(Dispatchers.IO) {
        runCatching {
            if (!config.enabled) {
                throw DisabledTorrServerException()
            }
            val parsed = parseMetadata(torrentFile)
            val title = videoTitle.ifBlank { parsed.title.ifBlank { torrentFile.nameWithoutExtension } }

            val uploaded: Torrent = if (
                torrentServerApi != null &&
                config.authHeader() == null &&
                config.baseUrl.startsWith("http://127.0.0.1:")
            ) {
                torrentServerApi.setPort(config.port.coerceIn(1, 65535))
                torrentFile.inputStream().use { input ->
                    torrentServerApi.uploadTorrent(input, title, save = false)
                }
            } else {
                uploadViaHttp(torrentFile, title, config, client)
            }

            val resolvedHash = uploaded.hash?.trim()?.takeIf { it.isNotBlank() }
                ?: parsed.hash?.trim()?.takeIf { it.isNotBlank() }
                ?: error(
                    LocaleManager.trOrDefault(
                        "desktop_torrent_resolve_fail",
                        "TorrServer returned no torrent hash",
                    ),
                )

            val mergedTorrent = uploaded.copy(
                title = uploaded.title.ifBlank { parsed.title },
                hash = resolvedHash,
                torrentSize = uploaded.torrentSize ?: parsed.torrentSize,
                trackers = uploaded.trackers?.takeIf { it.isNotEmpty() } ?: parsed.trackers,
                fileStats = uploaded.fileStats?.takeIf { it.isNotEmpty() } ?: parsed.fileStats,
            )

            val fileIndex = selectFileIndex(mergedTorrent, videoTitle)
            val chosenFile: FileStats? = mergedTorrent.fileStats
                ?.mapIndexed { idx, fs -> if (fs.id != null) fs else fs.copy(id = idx + 1) }
                ?.firstOrNull { it.id == fileIndex }
            val fileName = chosenFile?.path?.substringAfterLast('/')?.ifBlank { mergedTorrent.title }
                ?: mergedTorrent.title.ifBlank { "video.mp4" }

            val streamUrl = TorrentStreamService.buildStreamUrl(
                config = config,
                hash = resolvedHash,
                index = fileIndex,
                title = fileName,
                play = true,
            )

            if (config.preloadEnabled) {
                runCatching {
                    val preloadUrl = TorrentStreamService.buildStreamUrl(
                        config = config,
                        hash = resolvedHash,
                        index = fileIndex,
                        title = fileName,
                        play = false,
                        preload = true,
                    )
                    val reqBuilder = Request.Builder().url(preloadUrl).get()
                    config.authHeader()?.let { reqBuilder.header("Authorization", it) }
                    client.newCall(reqBuilder.build()).execute().close()
                }
            }

            ResolvedLocalTorrent(
                metadata = mergedTorrent,
                hash = resolvedHash,
                fileIndex = fileIndex,
                fileName = fileName,
                streamUrl = streamUrl,
            )
        }
    }

    /**
     * Resolves a [Video] whose [Video.videoUrl] points to a local `.torrent` file into a streamable HTTP [Video].
     */
    suspend fun resolveVideo(
        config: TorrentServerConfig,
        video: Video,
        torrentServerApi: TorrentServerApi? = null,
        client: OkHttpClient = defaultClient,
    ): Result<Video> {
        val file = toLocalFile(video.videoUrl)
            ?: return Result.failure(IOException("Invalid local torrent path: ${video.videoUrl}"))
        return resolveLocalTorrent(
            torrentFile = file,
            config = config,
            videoTitle = video.videoTitle,
            torrentServerApi = torrentServerApi,
            client = client,
        ).map { resolved ->
            val headersBuilder = video.headers?.newBuilder() ?: Headers.Builder()
            config.authHeader()?.let { auth -> headersBuilder.set("Authorization", auth) }
            video.copy(
                videoUrl = resolved.streamUrl,
                headers = headersBuilder.build(),
            )
        }
    }

    private fun uploadViaHttp(
        torrentFile: File,
        title: String,
        config: TorrentServerConfig,
        client: OkHttpClient,
    ): Torrent {
        val bytes = torrentFile.readBytes()
        val requestBody = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("file", torrentFile.name, bytes.toRequestBody(TORRENT_MEDIA_TYPE))
            .addFormDataPart("save", "false")
            .addFormDataPart("title", title)
            .build()

        val reqBuilder = Request.Builder()
            .url("${config.baseUrl}/torrent/upload")
            .post(requestBody)
        config.authHeader()?.let { reqBuilder.header("Authorization", it) }

        return client.newCall(reqBuilder.build()).execute().use { resp ->
            val body = resp.body.string()
            if (!resp.isSuccessful) {
                throw IOException(
                    LocaleManager.trOrDefault(
                        "desktop_torrent_resolve_fail",
                        "TorrServer error (HTTP ${resp.code}): $body",
                    ),
                )
            }
            runCatching { json.decodeFromString<Torrent>(body) }.getOrElse {
                val obj = JSONObject(body)
                Torrent(
                    title = obj.optString("title", title),
                    hash = obj.optString("hash").takeIf { it.isNotBlank() },
                    torrentSize = obj.optLong("torrent_size", 0L).takeIf { it > 0L },
                )
            }
        }
    }
}
