package mihon.data.extension.service

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.extension.manga.model.MangaExtension
import eu.kanade.tachiyomi.network.GET
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.network.awaitSuccess
import kotlinx.serialization.decodeFromByteArray
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.okio.decodeFromBufferedSource
import kotlinx.serialization.protobuf.ProtoBuf
import logcat.LogPriority
import mihon.data.extension.model.NetworkExtensionStore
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
class MangaExtensionStoreService(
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
                        json.decodeFromBufferedSource<NetworkExtensionStore>(source)
                    }

                    else -> protoBuf.decodeFromByteArray<NetworkExtensionStore>(source.readByteArray())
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

    suspend fun getExtensions(store: ExtensionStore): Result<List<MangaExtension.Available>> {
        return try {
            val extensions = if (store.extensionListUrl != null) {
                val response = network.client.newCall(GET(store.extensionListUrl!!)).awaitSuccess()
                response.body.source().decompressIfGzipped().use { source ->
                    source.stripBom()
                    when (source.peek().readByte()) {
                        // "{..."
                        0x7B.toByte() -> json.decodeFromBufferedSource<NetworkExtensionStore.ExtensionList>(source)

                        else -> protoBuf.decodeFromByteArray<NetworkExtensionStore.ExtensionList>(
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
                        0x7B.toByte() -> json.decodeFromBufferedSource<NetworkExtensionStore>(source)

                        else -> protoBuf.decodeFromByteArray<NetworkExtensionStore>(source.readByteArray())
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
                        .filter { isMangaPackage(it.pkg) }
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
        extensionList: NetworkExtensionStore.ExtensionList,
        store: ExtensionStore,
    ): List<MangaExtension.Available> {
        return extensionList.extensions
            .filter { isMangaPackage(it.packageName) }
            .map { extension ->
                val lang = extension.sources.map { it.language }.toSet()
                MangaExtension.Available(
                    name = extension.name,
                    pkgName = extension.packageName,
                    apkUrl = extension.resources.apkUrl,
                    iconUrl = extension.resources.iconUrl,
                    libVersion = extension.extensionLib.toDouble(),
                    versionCode = extension.versionCode,
                    versionName = extension.versionName,
                    lang = if (lang.size == 1) lang.first() else "all",
                    contentWarning = when (extension.contentWarning) {
                        NetworkExtensionStore.ContentWarning.SAFE -> DomainContentWarning.SAFE
                        NetworkExtensionStore.ContentWarning.MIXED -> DomainContentWarning.MIXED
                        NetworkExtensionStore.ContentWarning.NSFW -> DomainContentWarning.NSFW
                        else -> DomainContentWarning.SAFE
                    },
                    sources = extension.sources.map { source ->
                        MangaExtension.Available.MangaSource(
                            id = source.id,
                            name = source.name,
                            lang = source.language,
                            baseUrl = source.homeUrl,
                        )
                    },
                    store = store,
                    signatureHash = "NO_SIGNING_KEY", // Will be filled/verified on load/trust
                    repoName = store.name,
                )
            }
    }

    private fun toAvailableExtension(
        netExt: NetworkLegacyExtension,
        store: ExtensionStore,
        storeBaseUrl: String,
    ): MangaExtension.Available {
        return MangaExtension.Available(
            name = netExt.name.substringAfter("Tachiyomi: "),
            pkgName = netExt.pkg,
            apkUrl = "$storeBaseUrl/apk/${netExt.apk}",
            iconUrl = "$storeBaseUrl/icon/${netExt.pkg}.png",
            libVersion = netExt.version.substringBeforeLast('.').toDouble(),
            versionCode = netExt.code,
            versionName = netExt.version,
            lang = netExt.lang,
            contentWarning = if (netExt.nsfw == 1) DomainContentWarning.NSFW else DomainContentWarning.SAFE,
            sources = run {
                val sources = netExt.sources
                if (sources.isNullOrEmpty()) {
                    listOf(
                        MangaExtension.Available.MangaSource(
                            id = 0,
                            name = netExt.name,
                            lang = netExt.lang,
                            baseUrl = "",
                        ),
                    )
                } else {
                    sources.map { source ->
                        MangaExtension.Available.MangaSource(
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

    private fun isMangaPackage(pkgName: String): Boolean {
        return !pkgName.contains("animeextension") && !pkgName.contains(".anime.")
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
