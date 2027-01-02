package mihon.data.extension.service

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.extension.anime.model.AnimeExtension
import eu.kanade.tachiyomi.network.GET
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.network.awaitSuccess
import kotlinx.serialization.decodeFromByteArray
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.okio.decodeFromBufferedSource
import kotlinx.serialization.protobuf.ProtoBuf
import logcat.LogPriority
import mihon.data.extension.model.NetworkAnimeExtensionStore
import mihon.data.extension.model.NetworkLegacyExtension
import mihon.data.extension.model.NetworkLegacyExtensionRepo
import mihon.domain.extension.model.ExtensionStore
import okio.buffer
import okio.gzip
import tachiyomi.core.common.util.lang.withIOContext
import tachiyomi.core.common.util.system.logcat
import kotlin.coroutines.cancellation.CancellationException
import mihon.domain.extension.model.ContentWarning as DomainContentWarning

@Inject
@SingleIn(AppScope::class)
class AnimeExtensionStoreService(
    private val network: NetworkHelper,
    private val json: Json,
    private val protoBuf: ProtoBuf,
) {
    suspend fun fetch(indexUrl: String): Result<ExtensionStore> {
        // A store can list hundreds of extensions, too much to decode on the caller's thread.
        return withIOContext { fetch(indexUrl, forceV2 = false) }
    }

    private suspend fun fetch(indexUrl: String, forceV2: Boolean): Result<ExtensionStore> {
        var updatedIndexUrl: String = indexUrl
        return try {
            val response = network.client.newCall(GET(indexUrl)).awaitSuccess()
            val store = response.body.source().decompressIfGzipped().use { source ->
                source.stripBom()
                val networkStore = when (source.peek().readByte()) {
                    // "[..."
                    0x5B.toByte() -> run {
                        if (!indexUrl.endsWith("/index.min.json")) {
                            throw IllegalArgumentException("Provided legacy store url is not valid")
                        }
                        updatedIndexUrl = indexUrl.replace("/index.min.json", "/repo.json")
                        network.client.newCall(
                            GET(updatedIndexUrl),
                        ).awaitSuccess().body.source().decompressIfGzipped().use {
                            it.stripBom()
                            json.decodeFromBufferedSource<NetworkLegacyExtensionRepo>(it)
                        }
                    }

                    // "{..."
                    0x7B.toByte() -> try {
                        json.decodeFromBufferedSource<NetworkLegacyExtensionRepo>(source.peek())
                    } catch (_: Exception) {
                        json.decodeFromBufferedSource<NetworkAnimeExtensionStore>(source)
                    }

                    else -> protoBuf.decodeFromByteArray<NetworkAnimeExtensionStore>(source.readByteArray())
                }

                if (networkStore is NetworkLegacyExtensionRepo) {
                    val indexV2 = networkStore.indexV2
                    if (indexV2 != null) {
                        return fetch(indexV2, forceV2 = true)
                    }
                }

                networkStore.toExtensionStore(updatedIndexUrl)
            }
            Result.success(store)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, e) {
                "Failed to add extension store '$updatedIndexUrl'"
            }
            Result.failure(e)
        }
    }

    suspend fun getExtensions(store: ExtensionStore): Result<List<AnimeExtension.Available>> {
        return try {
            val extensions = if (store.extensionListUrl != null) {
                val response = network.client.newCall(GET(store.extensionListUrl!!)).awaitSuccess()
                response.body.source().decompressIfGzipped().use { source ->
                    source.stripBom()
                    when (source.peek().readByte()) {
                        // "{..."
                        0x7B.toByte() -> json.decodeFromBufferedSource<NetworkAnimeExtensionStore.ExtensionList>(source)

                        else -> protoBuf.decodeFromByteArray<NetworkAnimeExtensionStore.ExtensionList>(
                            source.readByteArray(),
                        )
                    }
                        .let { toAvailableExtensions(it, store) }
                }
            } else if (!store.isLegacy) {
                val response = network.client.newCall(GET(store.indexUrl)).awaitSuccess()
                response.body.source().decompressIfGzipped().use { source ->
                    source.stripBom()
                    val netStore = when (source.peek().readByte()) {
                        // "{..."
                        0x7B.toByte() -> json.decodeFromBufferedSource<NetworkAnimeExtensionStore>(source)

                        else -> protoBuf.decodeFromByteArray<NetworkAnimeExtensionStore>(source.readByteArray())
                    }
                    val extensionList = netStore.extensionList
                    if (extensionList != null) {
                        toAvailableExtensions(extensionList, store)
                    } else {
                        emptyList()
                    }
                }
            } else {
                val storeBaseUrl = store.indexUrl.removeSuffix("/repo.json")
                val response = network.client.newCall(GET("$storeBaseUrl/index.min.json")).awaitSuccess()
                response.body.source().use { source ->
                    source.stripBom()
                    json.decodeFromBufferedSource<List<NetworkLegacyExtension>>(source)
                        .filter { isAnimePackage(it.pkg) }
                        .map { toAvailableExtension(it, store, storeBaseUrl) }
                }
            }
            Result.success(extensions)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun toAvailableExtensions(
        extensionList: NetworkAnimeExtensionStore.ExtensionList,
        store: ExtensionStore,
    ): List<AnimeExtension.Available> {
        return extensionList.extensions
            .filter { isAnimePackage(it.packageName) }
            .map { extension ->
                val lang = extension.sources.map { it.language }.toSet()
                AnimeExtension.Available(
                    name = extension.name.substringAfter(
                        "Aniyomi: ",
                    ).substringAfter("Animetail: ").substringAfter("Tachiyomi: "),
                    pkgName = extension.packageName,
                    apkUrl = extension.resources.apkUrl,
                    iconUrl = extension.resources.iconUrl,
                    libVersion = extension.extensionLib.toDoubleOrNull() ?: 0.0,
                    versionCode = extension.versionCode,
                    versionName = extension.versionName,
                    lang = if (lang.size == 1) lang.first() else "all",
                    contentWarning = when (extension.contentWarning) {
                        NetworkAnimeExtensionStore.ContentWarning.SAFE -> DomainContentWarning.SAFE
                        NetworkAnimeExtensionStore.ContentWarning.MIXED -> DomainContentWarning.MIXED
                        NetworkAnimeExtensionStore.ContentWarning.NSFW -> DomainContentWarning.NSFW
                        else -> DomainContentWarning.SAFE
                    },
                    isTorrent = extension.isTorrent,
                    sources = extension.sources.map { source ->
                        AnimeExtension.Available.AnimeSource(
                            id = source.id,
                            name = source.name,
                            lang = source.language,
                            baseUrl = source.homeUrl,
                        )
                    },
                    store = store,
                    signatureHash = "NO_SIGNING_KEY",
                    repoName = store.name,
                )
            }
    }

    private fun toAvailableExtension(
        netExt: NetworkLegacyExtension,
        store: ExtensionStore,
        storeBaseUrl: String,
    ): AnimeExtension.Available {
        return AnimeExtension.Available(
            name = netExt.name.substringAfter("Aniyomi: ").substringAfter("Animetail: ").substringAfter("Tachiyomi: "),
            pkgName = netExt.pkg,
            apkUrl = "$storeBaseUrl/apk/${netExt.apk}",
            iconUrl = "$storeBaseUrl/icon/${netExt.pkg}.png",
            libVersion = runCatching { netExt.version.substringBeforeLast('.').toDouble() }.getOrElse {
                runCatching { netExt.version.substringBefore('.').toDouble() }.getOrDefault(0.0)
            },
            versionCode = netExt.code,
            versionName = netExt.version,
            lang = netExt.lang,
            contentWarning = if (netExt.nsfw == 1) DomainContentWarning.NSFW else DomainContentWarning.SAFE,
            isTorrent = netExt.torrent == 1,
            sources = run {
                val sources = netExt.sources
                if (sources.isNullOrEmpty()) {
                    listOf(
                        AnimeExtension.Available.AnimeSource(
                            id = 0,
                            name = netExt.name,
                            lang = netExt.lang,
                            baseUrl = "",
                        ),
                    )
                } else {
                    sources.map { source ->
                        AnimeExtension.Available.AnimeSource(
                            id = source.id,
                            name = source.name,
                            lang = source.lang,
                            baseUrl = source.baseUrl,
                        )
                    }
                }
            },
            store = store,
            signatureHash = "NO_SIGNING_KEY",
            repoName = store.name,
        )
    }

    private fun isAnimePackage(pkgName: String): Boolean {
        return pkgName.contains("animeextension") || pkgName.contains(".anime.")
    }
}

private fun okio.BufferedSource.decompressIfGzipped(): okio.BufferedSource {
    val isGzip = peek().use { peeked ->
        try {
            peeked.readShort().toInt() == 0x1f8b
        } catch (_: Exception) {
            false
        }
    }

    return if (isGzip) gzip().buffer() else this
}

private fun okio.BufferedSource.stripBom() {
    val bom = okio.ByteString.of(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte())
    if (rangeEquals(0, bom)) {
        skip(bom.size.toLong())
    }
}
