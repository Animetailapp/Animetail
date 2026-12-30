package com.animetail.desktop.extensions

import com.animetail.desktop.data.ExtensionRepo
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.i18n.LocaleManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromByteArray
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.protobuf.ProtoBuf
import kotlinx.serialization.protobuf.ProtoNumber
import okhttp3.CacheControl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.ByteArrayInputStream
import java.io.File
import java.util.zip.GZIPInputStream

@Serializable
data class RemoteExtensionEntry(
    val name: String = "",
    val pkg: String = "",
    val apk: String = "",
    val lang: String = "all",
    val code: Long = 0,
    val version: String = "",
    val nsfw: Int = 0,
    val sources: List<RemoteSourceInfo> = emptyList(),
    val iconUrl: String = "",
)

internal object FlexibleStringSerializer : KSerializer<String> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("FlexibleString", PrimitiveKind.STRING)

    override fun deserialize(decoder: Decoder): String {
        return if (decoder is JsonDecoder) {
            val element = decoder.decodeJsonElement()
            if (element is JsonPrimitive) element.contentOrNull.orEmpty() else element.toString()
        } else {
            decoder.decodeString()
        }
    }

    override fun serialize(encoder: Encoder, value: String) {
        encoder.encodeString(value)
    }
}

@Serializable
data class RemoteSourceInfo(
    val name: String = "",
    val lang: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    val id: String = "",
    val baseUrl: String = "",
)

data class RemoteExtensionWithRepo(
    val entry: RemoteExtensionEntry,
    val repo: ExtensionRepo,
    val apkUrl: String,
    val iconUrl: String,
)

@Serializable
internal data class ProtoStoreContact(
    @ProtoNumber(1) val website: String = "",
    @ProtoNumber(2) val discord: String? = null,
)

@Serializable
internal data class ProtoExtensionResources(
    @ProtoNumber(1) val apkUrl: String = "",
    @ProtoNumber(2) val iconUrl: String = "",
    @ProtoNumber(501) val jarUrl: String = "",
)

@Serializable
internal data class ProtoStoreSource(
    @ProtoNumber(1) val id: Long = 0L,
    @ProtoNumber(2) val name: String = "",
    @ProtoNumber(3) val language: String = "",
    @ProtoNumber(4) val homeUrl: String = "",
    @ProtoNumber(5) val mirrorUrls: List<String> = emptyList(),
    @ProtoNumber(6) val message: String? = null,
    @ProtoNumber(7) val messageAlt: String? = null,
)

@Serializable
internal data class ProtoMangaExtension(
    @ProtoNumber(1) val name: String = "",
    @ProtoNumber(2) val packageName: String = "",
    @ProtoNumber(3) val resources: ProtoExtensionResources = ProtoExtensionResources(),
    @ProtoNumber(4) val extensionLib: String = "",
    @ProtoNumber(5) val versionCode: Long = 0L,
    @ProtoNumber(6) val versionName: String = "",
    @ProtoNumber(7) val contentWarning: Int = 0,
    @ProtoNumber(8) val sources: List<ProtoStoreSource> = emptyList(),
)

@Serializable
internal data class ProtoMangaExtensionList(
    @ProtoNumber(1) val extensions: List<ProtoMangaExtension> = emptyList(),
)

@Serializable
internal data class ProtoMangaStoreIndex(
    @ProtoNumber(1) val name: String = "",
    @ProtoNumber(2) val badgeLabel: String = "",
    @ProtoNumber(3) val signingKey: String = "",
    @ProtoNumber(4) val contact: ProtoStoreContact? = null,
    @ProtoNumber(5) val iconUrl: String = "",
    @ProtoNumber(101) val extensionList: ProtoMangaExtensionList? = null,
    @ProtoNumber(102) val extensionListUrl: String? = null,
)

@Serializable
internal data class ProtoAnimeExtension(
    @ProtoNumber(1) val name: String = "",
    @ProtoNumber(2) val packageName: String = "",
    @ProtoNumber(3) val resources: ProtoExtensionResources = ProtoExtensionResources(),
    @ProtoNumber(4) val extensionLib: String = "",
    @ProtoNumber(5) val versionCode: Long = 0L,
    @ProtoNumber(6) val versionName: String = "",
    @ProtoNumber(7) val contentWarning: Int = 0,
    @ProtoNumber(8) val isTorrent: Boolean = false,
    @ProtoNumber(9) val sources: List<ProtoStoreSource> = emptyList(),
)

@Serializable
internal data class ProtoAnimeExtensionList(
    @ProtoNumber(1) val extensions: List<ProtoAnimeExtension> = emptyList(),
)

@Serializable
internal data class ProtoAnimeStoreIndex(
    @ProtoNumber(1) val name: String = "",
    @ProtoNumber(2) val badgeLabel: String = "",
    @ProtoNumber(3) val signingKey: String = "",
    @ProtoNumber(4) val contact: ProtoStoreContact? = null,
    @ProtoNumber(5) val iconUrl: String = "",
    @ProtoNumber(101) val extensionList: ProtoAnimeExtensionList? = null,
    @ProtoNumber(102) val extensionListUrl: String? = null,
)

@Serializable
private data class ProtoRepoIndex(
    @ProtoNumber(1) val extensions: List<ProtoExtensionEntry> = emptyList(),
)

@Serializable
private data class ProtoExtensionEntry(
    @ProtoNumber(1) val name: String = "",
    @ProtoNumber(2) val pkg: String = "",
    @ProtoNumber(3) val apk: String = "",
    @ProtoNumber(4) val lang: String = "all",
    @ProtoNumber(5) val code: Long = 0,
    @ProtoNumber(6) val version: String = "",
    @ProtoNumber(7) val nsfw: Int = 0,
    @ProtoNumber(8) val sources: List<ProtoSourceInfo> = emptyList(),
)

@Serializable
private data class ProtoSourceInfo(
    @ProtoNumber(1) val name: String = "",
    @ProtoNumber(2) val lang: String = "",
    @ProtoNumber(3) val id: String = "",
    @ProtoNumber(4) val baseUrl: String = "",
)

class ExtensionRepoService(
    private val client: OkHttpClient,
    private val json: Json = Json { ignoreUnknownKeys = true },
    private val protoBuf: ProtoBuf = ProtoBuf { encodeDefaults = false },
) {
    suspend fun fetchRepoExtensions(
        repo: ExtensionRepo,
        forceRefresh: Boolean = false,
    ): List<RemoteExtensionWithRepo> = withContext(Dispatchers.IO) {
        if (!repo.enabled) return@withContext emptyList()
        val entries = fetchEntriesFromUrl(
            url = repo.indexUrl,
            baseUrl = repo.baseUrl,
            mediaType = repo.mediaType,
            depth = 0,
            forceRefresh = forceRefresh,
        )
        val base = repo.baseUrl.trimEnd('/')
        entries.map { entry ->
            val apkUrl = if (entry.apk.startsWith("http://") || entry.apk.startsWith("https://")) {
                entry.apk
            } else {
                "$base/apk/${entry.apk}"
            }
            val iconUrl = entry.iconUrl.ifBlank { "$base/icon/${entry.pkg}.png" }
            RemoteExtensionWithRepo(
                entry = entry,
                repo = repo,
                apkUrl = apkUrl,
                iconUrl = iconUrl,
            )
        }
    }

    private fun fetchEntriesFromUrl(
        url: String,
        baseUrl: String,
        mediaType: MediaType,
        depth: Int,
        forceRefresh: Boolean,
    ): List<RemoteExtensionEntry> {
        if (depth > 2) {
            error(
                LocaleManager.trOrDefault(
                    "desktop_repo_too_many_redirects",
                    "Too many indexV2 redirects in repository %s",
                    url,
                ),
            )
        }
        val request = Request.Builder()
            .url(url)
            .apply { if (forceRefresh) cacheControl(CacheControl.FORCE_NETWORK) }
            .get()
            .build()
        return client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                error(
                    LocaleManager.trOrDefault(
                        "desktop_repo_http_error",
                        "HTTP error %1\$d reading repository %2\$s",
                        response.code,
                        url,
                    ),
                )
            }
            val rawBytes = response.body.bytes()
            decodeIndexBytes(
                rawBytes = rawBytes,
                url = url,
                baseUrl = baseUrl,
                mediaType = mediaType,
                depth = depth,
                followRedirect = { redirectUrl ->
                    fetchEntriesFromUrl(redirectUrl, baseUrl, mediaType, depth + 1, forceRefresh)
                },
            )
        }
    }

    internal fun decodeIndexBytesForTest(
        rawBytes: ByteArray,
        url: String,
        baseUrl: String,
        mediaType: MediaType,
        followRedirect: (String) -> List<RemoteExtensionEntry> = { emptyList() },
    ): List<RemoteExtensionEntry> = decodeIndexBytes(
        rawBytes = rawBytes,
        url = url,
        baseUrl = baseUrl,
        mediaType = mediaType,
        depth = 0,
        followRedirect = followRedirect,
    )

    private fun decodeIndexBytes(
        rawBytes: ByteArray,
        url: String,
        baseUrl: String,
        mediaType: MediaType,
        depth: Int,
        followRedirect: (String) -> List<RemoteExtensionEntry>,
    ): List<RemoteExtensionEntry> {
        val payload = decompressIfGzip(rawBytes)
        val cleaned = stripUtf8Bom(payload)
        if (cleaned.isEmpty()) return emptyList()

        val firstNonWs = cleaned.firstOrNull { b ->
            b != ' '.code.toByte() &&
                b != '\n'.code.toByte() &&
                b != '\r'.code.toByte() &&
                b != '\t'.code.toByte()
        } ?: return emptyList()

        return when (firstNonWs) {
            '['.code.toByte() -> {
                val text = cleaned.toString(Charsets.UTF_8)
                json.decodeFromString<List<RemoteExtensionEntry>>(text)
            }

            '{'.code.toByte() -> {
                val text = cleaned.toString(Charsets.UTF_8)
                decodeJsonObjectRepo(text, baseUrl, depth, followRedirect)
            }

            else -> decodeProtobufIndex(cleaned, url, baseUrl, followRedirect, mediaType)
        }
    }

    private fun resolveRedirectUrl(target: String, baseUrl: String): String {
        val trimmed = target.trim()
        return if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            trimmed
        } else {
            "${baseUrl.trimEnd('/')}/${trimmed.trimStart('/')}"
        }
    }

    private fun decodeJsonObjectRepo(
        text: String,
        baseUrl: String,
        depth: Int,
        followRedirect: (String) -> List<RemoteExtensionEntry>,
    ): List<RemoteExtensionEntry> {
        val obj = json.parseToJsonElement(text) as? JsonObject
            ?: error(
                LocaleManager.trOrDefault(
                    "desktop_repo_invalid_json",
                    "Invalid JSON format in repository index",
                ),
            )

        val redirectTarget = ((obj["index_v2"] ?: obj["indexV2"] ?: obj["extensionListUrl"]) as? JsonPrimitive)
            ?.contentOrNull
            ?.trim()
        if (!redirectTarget.isNullOrBlank()) {
            if (depth > 2) {
                error(
                    LocaleManager.trOrDefault(
                        "desktop_repo_too_many_redirects",
                        "Too many indexV2 redirects in repository %s",
                        redirectTarget,
                    ),
                )
            }
            return followRedirect(resolveRedirectUrl(redirectTarget, baseUrl))
        }

        val listEl = obj["extensionList"] as? JsonArray ?: obj["extensions"] as? JsonArray
        if (listEl != null) {
            return json.decodeFromString<List<RemoteExtensionEntry>>(listEl.toString())
        }

        val extListObj = obj["extensionList"] as? JsonObject
        val nestedExtensions = extListObj?.get("extensions") as? JsonArray
        if (nestedExtensions != null) {
            return json.decodeFromString<List<RemoteExtensionEntry>>(nestedExtensions.toString())
        }

        error(
            LocaleManager.trOrDefault(
                "desktop_repo_missing_index",
                "Repository JSON object is missing 'indexV2', 'extensionList', or 'extensions'",
            ),
        )
    }

    private fun deriveExtensionLang(pkgName: String, sources: List<ProtoStoreSource>): String {
        val distinctLangs = sources.map { it.language.trim() }.filter { it.isNotEmpty() }.distinct()
        if (distinctLangs.size == 1) return distinctLangs.first()
        val segments = pkgName.split('.')
        val extIdx = segments.indexOfFirst { it == "extension" || it == "animeextension" }
        if (extIdx >= 0 && extIdx + 1 < segments.size && segments[extIdx + 1].isNotBlank()) {
            return segments[extIdx + 1]
        }
        return "all"
    }

    private fun mapMangaExtension(ext: ProtoMangaExtension): RemoteExtensionEntry = RemoteExtensionEntry(
        name = ext.name,
        pkg = ext.packageName,
        apk = ext.resources.apkUrl,
        lang = deriveExtensionLang(ext.packageName, ext.sources),
        code = ext.versionCode,
        version = ext.versionName,
        nsfw = if (ext.contentWarning >= 3) 1 else 0,
        sources = ext.sources.map { src ->
            RemoteSourceInfo(
                name = src.name,
                lang = src.language,
                id = src.id.toString(),
                baseUrl = src.homeUrl,
            )
        },
        iconUrl = ext.resources.iconUrl,
    )

    private fun mapAnimeExtension(ext: ProtoAnimeExtension): RemoteExtensionEntry = RemoteExtensionEntry(
        name = ext.name,
        pkg = ext.packageName,
        apk = ext.resources.apkUrl,
        lang = deriveExtensionLang(ext.packageName, ext.sources),
        code = ext.versionCode,
        version = ext.versionName,
        nsfw = if (ext.contentWarning >= 3) 1 else 0,
        sources = ext.sources.map { src ->
            RemoteSourceInfo(
                name = src.name,
                lang = src.language,
                id = src.id.toString(),
                baseUrl = src.homeUrl,
            )
        },
        iconUrl = ext.resources.iconUrl,
    )

    private data class StoreDecodeResult(
        val entries: List<RemoteExtensionEntry>? = null,
        val redirectUrl: String? = null,
        val error: Throwable? = null,
    )

    private fun decodeMangaStore(bytes: ByteArray): StoreDecodeResult {
        var firstError: Throwable? = null
        val store = runCatching { protoBuf.decodeFromByteArray<ProtoMangaStoreIndex>(bytes) }
            .onFailure { firstError = it }
            .getOrNull()
        val exts = store?.extensionList?.extensions
        if (!exts.isNullOrEmpty()) {
            return StoreDecodeResult(entries = exts.map(::mapMangaExtension).filter { it.pkg.isNotBlank() })
        }
        if (!store?.extensionListUrl.isNullOrBlank()) {
            return StoreDecodeResult(redirectUrl = store.extensionListUrl)
        }
        val standalone = runCatching { protoBuf.decodeFromByteArray<ProtoMangaExtensionList>(bytes) }
            .onFailure { if (firstError == null) firstError = it }
            .getOrNull()
        if (!standalone?.extensions.isNullOrEmpty()) {
            return StoreDecodeResult(
                entries = standalone.extensions.map(::mapMangaExtension).filter {
                    it.pkg.isNotBlank()
                },
            )
        }
        return StoreDecodeResult(error = firstError)
    }

    private fun decodeAnimeStore(bytes: ByteArray): StoreDecodeResult {
        var firstError: Throwable? = null
        val store = runCatching { protoBuf.decodeFromByteArray<ProtoAnimeStoreIndex>(bytes) }
            .onFailure { firstError = it }
            .getOrNull()
        val exts = store?.extensionList?.extensions
        if (!exts.isNullOrEmpty()) {
            return StoreDecodeResult(entries = exts.map(::mapAnimeExtension).filter { it.pkg.isNotBlank() })
        }
        if (!store?.extensionListUrl.isNullOrBlank()) {
            return StoreDecodeResult(redirectUrl = store.extensionListUrl)
        }
        val standalone = runCatching { protoBuf.decodeFromByteArray<ProtoAnimeExtensionList>(bytes) }
            .onFailure { if (firstError == null) firstError = it }
            .getOrNull()
        if (!standalone?.extensions.isNullOrEmpty()) {
            return StoreDecodeResult(
                entries = standalone.extensions.map(::mapAnimeExtension).filter {
                    it.pkg.isNotBlank()
                },
            )
        }
        return StoreDecodeResult(error = firstError)
    }

    private fun decodeProtobufIndex(
        bytes: ByteArray,
        url: String,
        baseUrl: String,
        followRedirect: (String) -> List<RemoteExtensionEntry>,
        mediaType: MediaType,
    ): List<RemoteExtensionEntry> {
        val primary = if (mediaType == MediaType.MANGA) decodeMangaStore(bytes) else decodeAnimeStore(bytes)
        if (!primary.entries.isNullOrEmpty()) return primary.entries
        if (!primary.redirectUrl.isNullOrBlank()) {
            return followRedirect(
                resolveRedirectUrl(primary.redirectUrl, baseUrl),
            )
        }

        val secondary = if (mediaType == MediaType.MANGA) decodeAnimeStore(bytes) else decodeMangaStore(bytes)
        if (!secondary.entries.isNullOrEmpty()) return secondary.entries
        if (!secondary.redirectUrl.isNullOrBlank()) {
            return followRedirect(
                resolveRedirectUrl(secondary.redirectUrl, baseUrl),
            )
        }

        val decoded = runCatching {
            protoBuf.decodeFromByteArray<ProtoRepoIndex>(bytes)
        }.getOrElse { ex ->
            val detail = buildString {
                primary.error?.message?.takeIf { it.isNotBlank() }?.let {
                    append("store=")
                    append(it)
                    append("; ")
                }
                append(ex.message.orEmpty())
            }
            error(
                LocaleManager.trOrDefault(
                    "desktop_repo_protobuf_error",
                    "Could not decode protobuf index (%1\$s): unknown schema (%2\$s)",
                    url,
                    detail,
                ),
            )
        }
        val mapped = decoded.extensions.map { ext ->
            RemoteExtensionEntry(
                name = ext.name,
                pkg = ext.pkg,
                apk = ext.apk,
                lang = ext.lang,
                code = ext.code,
                version = ext.version,
                nsfw = ext.nsfw,
                sources = ext.sources.map { src ->
                    RemoteSourceInfo(
                        name = src.name,
                        lang = src.lang,
                        id = src.id,
                        baseUrl = src.baseUrl,
                    )
                },
            )
        }
        if (mapped.isEmpty() && bytes.size > 4) {
            error(
                LocaleManager.trOrDefault(
                    "desktop_repo_protobuf_empty",
                    "Protobuf index (%s) produced no extensions: incompatible or empty schema",
                    url,
                ),
            )
        }
        return mapped
    }

    private fun decompressIfGzip(bytes: ByteArray): ByteArray {
        if (bytes.size < 2) return bytes
        val isGzip = (bytes[0].toInt() and 0xFF) == 0x1F && (bytes[1].toInt() and 0xFF) == 0x8B
        if (!isGzip) return bytes
        return GZIPInputStream(ByteArrayInputStream(bytes)).use { it.readBytes() }
    }

    private fun stripUtf8Bom(bytes: ByteArray): ByteArray {
        if (bytes.size >= 3 &&
            (bytes[0].toInt() and 0xFF) == 0xEF &&
            (bytes[1].toInt() and 0xFF) == 0xBB &&
            (bytes[2].toInt() and 0xFF) == 0xBF
        ) {
            return bytes.copyOfRange(3, bytes.size)
        }
        return bytes
    }

    suspend fun downloadApk(url: String, targetFile: File): File = withContext(Dispatchers.IO) {
        targetFile.parentFile?.mkdirs()
        val request = Request.Builder().url(url).get().build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                error(
                    LocaleManager.trOrDefault(
                        "desktop_repo_download_error",
                        "HTTP error %1\$d downloading %2\$s",
                        response.code,
                        url,
                    ),
                )
            }
            val tmp = File(targetFile.parentFile, "${targetFile.name}.part")
            response.body.byteStream().use { input ->
                tmp.outputStream().use { output -> input.copyTo(output) }
            }
            if (!tmp.renameTo(targetFile)) {
                tmp.copyTo(targetFile, overwrite = true)
                tmp.delete()
            }
        }
        targetFile
    }

    companion object {
        fun normalizeRepo(indexUrl: String, mediaType: MediaType, name: String = ""): ExtensionRepo {
            val cleaned = indexUrl.trim()
            val base = when {
                cleaned.endsWith("/index.min.json") -> cleaned.removeSuffix("/index.min.json")
                cleaned.endsWith("/index.json") -> cleaned.removeSuffix("/index.json")
                cleaned.endsWith("/index.pb") -> cleaned.removeSuffix("/index.pb")
                else -> cleaned.trimEnd('/')
            }
            val finalIndex = if (cleaned.endsWith(".json") || cleaned.endsWith(".pb")) {
                cleaned
            } else {
                "$base/index.min.json"
            }
            val derivedName = name.ifBlank {
                val ghRegex = Regex("""https?://raw\.githubusercontent\.com/([^/]+)/([^/]+)/.+""")
                val ghMatch = ghRegex.find(finalIndex)
                if (ghMatch != null) {
                    "${ghMatch.groupValues[1]}/${ghMatch.groupValues[2]}"
                } else {
                    val last = base.substringAfterLast('/')
                    val fallbackRepoName = LocaleManager.trOrDefault("desktop_repo_default_name", "Repository")
                    if (last.equals("repo", ignoreCase = true)) {
                        base.substringBeforeLast('/').substringAfterLast('/').ifBlank { fallbackRepoName }
                    } else {
                        last.ifBlank { fallbackRepoName }
                    }
                }
            }
            return ExtensionRepo(
                mediaType = mediaType,
                name = derivedName,
                baseUrl = base,
                indexUrl = finalIndex,
                lastSyncedAt = System.currentTimeMillis(),
            )
        }
    }
}
