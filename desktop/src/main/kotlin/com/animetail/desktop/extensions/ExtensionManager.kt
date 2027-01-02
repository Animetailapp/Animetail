package com.animetail.desktop.extensions

import com.animetail.desktop.core.AppPaths
import com.animetail.desktop.data.AndroidSqlDelightStore
import com.animetail.desktop.data.ChapterItem
import com.animetail.desktop.data.DesktopExtrasStore
import com.animetail.desktop.data.EpisodeItem
import com.animetail.desktop.data.InstalledExtensionRecord
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.i18n.LocaleManager
import com.animetail.desktop.track.CastMember
import com.animetail.desktop.track.RelatedMediaItem
import eu.kanade.tachiyomi.animesource.AnimeCatalogueSource
import eu.kanade.tachiyomi.animesource.AnimeSource
import eu.kanade.tachiyomi.animesource.model.AnimeFilterList
import eu.kanade.tachiyomi.animesource.model.FetchType
import eu.kanade.tachiyomi.animesource.model.SAnime
import eu.kanade.tachiyomi.animesource.model.SEpisode
import eu.kanade.tachiyomi.animesource.model.Video
import eu.kanade.tachiyomi.animesource.online.AnimeHttpSource
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.source.CatalogueSource
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga
import eu.kanade.tachiyomi.source.online.HttpSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import java.io.File
import java.util.concurrent.ConcurrentHashMap

data class DesktopSourceDescriptor(
    val id: Long,
    val name: String,
    val lang: String,
    val mediaType: MediaType,
    val isLocal: Boolean = false,
    val supportsLatest: Boolean = false,
    val iconPath: String? = null,
)

data class CatalogPage(
    val entries: List<MediaEntry>,
    val hasNextPage: Boolean,
)

sealed interface ReaderPageData {
    val index: Int

    data class Remote(
        override val index: Int,
        val imageUrl: String,
        val headers: Map<String, String> = emptyMap(),
    ) : ReaderPageData

    data class LocalFile(override val index: Int, val file: File) : ReaderPageData

    data class LocalZip(override val index: Int, val zipFile: File, val entryName: String) : ReaderPageData
}

class ExtensionManager(
    private val paths: AppPaths,
    private val sqlDelight: AndroidSqlDelightStore,
    private val extrasStore: DesktopExtrasStore,
    private val localAnimeDirProvider: () -> File,
    private val localMangaDirProvider: () -> File,
) {
    private val loader = ApkExtensionLoader(paths.dexCacheDir)
    private val networkHelper: NetworkHelper by lazy { Injekt.get() }
    val repoService: ExtensionRepoService by lazy { ExtensionRepoService(networkHelper.client) }
    val hosterCache: HosterCache = HosterCache(File(paths.rootDir, "cache/hosters"))

    private val reloadLock = Any()
    private val animeSourcesMap = mutableMapOf<Long, AnimeSource>()
    private val mangaSourcesMap = mutableMapOf<Long, Source>()

    // Serialize per-(mediaType, sourceId, url) update calls because newer extensions reject concurrent getMangaUpdate/getAnimeEpisodeUpdate on the same entry.
    private val entryUpdateLocks = ConcurrentHashMap<String, Mutex>()

    private suspend fun <T> withEntryUpdateLock(entry: MediaEntry, block: suspend () -> T): T {
        val key = "${entry.mediaType.name}:${entry.sourceId}:${entry.url}"
        val mutex = entryUpdateLocks.computeIfAbsent(key) { Mutex() }
        return mutex.withLock { block() }
    }

    private val _loadedExtensions = MutableStateFlow<List<LoadedApkExtension>>(emptyList())
    val loadedExtensions: StateFlow<List<LoadedApkExtension>> = _loadedExtensions.asStateFlow()

    private val _sources = MutableStateFlow<List<DesktopSourceDescriptor>>(emptyList())
    val sources: StateFlow<List<DesktopSourceDescriptor>> = _sources.asStateFlow()

    private val trustFile: File = File(paths.rootDir, "trusted_extensions.json")
    private val _trustedPkgs = MutableStateFlow<Set<String>>(loadTrustedPkgs())
    val trustedPkgs: StateFlow<Set<String>> = _trustedPkgs.asStateFlow()

    private fun loadTrustedPkgs(): Set<String> = runCatching {
        if (!trustFile.exists()) return@runCatching emptySet()
        val arr = JSONArray(trustFile.readText(Charsets.UTF_8))
        (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }.toSet()
    }.getOrDefault(emptySet())

    private fun saveTrustedPkgs(pkgs: Set<String>) {
        runCatching {
            trustFile.parentFile?.mkdirs()
            val arr = JSONArray()
            pkgs.sorted().forEach { arr.put(it) }
            trustFile.writeText(arr.toString(), Charsets.UTF_8)
        }
    }

    fun isExtensionTrusted(pkgName: String): Boolean = pkgName in _trustedPkgs.value

    fun trustExtension(pkgName: String) {
        if (pkgName.isBlank()) return
        val next = _trustedPkgs.value + pkgName
        _trustedPkgs.value = next
        saveTrustedPkgs(next)
    }

    fun untrustExtension(pkgName: String) {
        if (pkgName.isBlank()) return
        val next = _trustedPkgs.value - pkgName
        _trustedPkgs.value = next
        saveTrustedPkgs(next)
    }

    fun revokeAllExtensionTrust(): Int {
        val count = _trustedPkgs.value.size
        _trustedPkgs.value = emptySet()
        saveTrustedPkgs(emptySet())
        reloadAll()
        return count
    }

    fun reloadAll() = synchronized(reloadLock) {
        val loaded = mutableListOf<LoadedApkExtension>()
        animeSourcesMap.clear()
        mangaSourcesMap.clear()

        paths.animeExtensionsDir.listFiles { f -> f.extension.equals("apk", ignoreCase = true) }
            ?.sortedBy { it.name }
            ?.forEach { apk ->
                val ext = loader.loadApk(apk, MediaType.ANIME)
                loaded.add(ext)
                ext.animeSources.forEach { animeSourcesMap[it.id] = it }
            }

        paths.mangaExtensionsDir.listFiles { f -> f.extension.equals("apk", ignoreCase = true) }
            ?.sortedBy { it.name }
            ?.forEach { apk ->
                val ext = loader.loadApk(apk, MediaType.MANGA)
                loaded.add(ext)
                ext.mangaSources.forEach { mangaSourcesMap[it.id] = it }
            }

        _loadedExtensions.value = loaded

        val animeIcons = mutableMapOf<Long, String>()
        val mangaIcons = mutableMapOf<Long, String>()
        loaded.forEach { ext ->
            val icon = ext.iconPath
            if (!icon.isNullOrBlank()) {
                ext.animeSources.forEach { animeIcons[it.id] = icon }
                ext.mangaSources.forEach { mangaIcons[it.id] = icon }
            }
        }

        val descriptors = mutableListOf(
            DesktopSourceDescriptor(
                id = LocalSources.LOCAL_ANIME_SOURCE_ID,
                name = "Anime Local",
                lang = "local",
                mediaType = MediaType.ANIME,
                isLocal = true,
            ),
            DesktopSourceDescriptor(
                id = LocalSources.LOCAL_MANGA_SOURCE_ID,
                name = "Manga Local",
                lang = "local",
                mediaType = MediaType.MANGA,
                isLocal = true,
            ),
        )
        animeSourcesMap.values.sortedBy { it.name.lowercase() }.forEach { src ->
            descriptors.add(
                DesktopSourceDescriptor(
                    id = src.id,
                    name = src.name,
                    lang = src.lang,
                    mediaType = MediaType.ANIME,
                    supportsLatest = (src as? AnimeCatalogueSource)?.supportsLatest == true,
                    iconPath = animeIcons[src.id],
                ),
            )
        }
        mangaSourcesMap.values.sortedBy { it.name.lowercase() }.forEach { src ->
            descriptors.add(
                DesktopSourceDescriptor(
                    id = src.id,
                    name = src.name,
                    lang = src.lang,
                    mediaType = MediaType.MANGA,
                    supportsLatest = (src as? CatalogueSource)?.supportsLatest == true,
                    iconPath = mangaIcons[src.id],
                ),
            )
        }
        _sources.value = descriptors
    }

    suspend fun installLocalApk(apkFile: File, mediaType: MediaType): LoadedApkExtension = withContext(Dispatchers.IO) {
        val targetDir = if (mediaType == MediaType.ANIME) paths.animeExtensionsDir else paths.mangaExtensionsDir
        targetDir.mkdirs()
        val probed = loader.loadApk(apkFile, mediaType)
        val finalDir = if (probed.mediaType == MediaType.ANIME) paths.animeExtensionsDir else paths.mangaExtensionsDir
        finalDir.mkdirs()
        val dest = File(finalDir, "${probed.pkgName}.apk")
        apkFile.copyTo(dest, overwrite = true)

        extrasStore.upsertInstalledExtension(
            InstalledExtensionRecord(
                pkgName = probed.pkgName,
                mediaType = probed.mediaType,
                name = probed.name,
                versionName = probed.versionName,
                versionCode = probed.versionCode,
                lang = probed.animeSources.firstOrNull()?.lang ?: probed.mangaSources.firstOrNull()?.lang ?: "all",
                nsfw = probed.nsfw,
                apkPath = dest.absolutePath,
            ),
        )
        reloadAll()
        _loadedExtensions.value.firstOrNull { it.apkFile.absolutePath == dest.absolutePath } ?: probed
    }

    suspend fun installRemoteExtension(remote: RemoteExtensionWithRepo): LoadedApkExtension = withContext(
        Dispatchers.IO,
    ) {
        val targetDir = if (remote.repo.mediaType ==
            MediaType.ANIME
        ) {
            paths.animeExtensionsDir
        } else {
            paths.mangaExtensionsDir
        }
        val dest = File(targetDir, "${remote.entry.pkg}.apk")
        repoService.downloadApk(remote.apkUrl, dest)
        extrasStore.upsertInstalledExtension(
            InstalledExtensionRecord(
                pkgName = remote.entry.pkg,
                mediaType = remote.repo.mediaType,
                name = remote.entry.name,
                versionName = remote.entry.version,
                versionCode = remote.entry.code,
                lang = remote.entry.lang,
                nsfw = remote.entry.nsfw == 1,
                apkPath = dest.absolutePath,
                iconUrl = remote.iconUrl,
            ),
        )
        reloadAll()
        _loadedExtensions.value.firstOrNull { it.apkFile.absolutePath == dest.absolutePath }
            ?: loader.loadApk(dest, remote.repo.mediaType)
    }

    fun uninstallExtension(ext: LoadedApkExtension) {
        ext.apkFile.delete()
        extrasStore.deleteInstalledExtension(ext.pkgName, ext.mediaType)
        sqlDelight.triggerRefresh()
        reloadAll()
    }

    fun getAnimeSource(sourceId: Long): AnimeSource? = animeSourcesMap[sourceId]

    fun getMangaSource(sourceId: Long): Source? = mangaSourcesMap[sourceId]

    fun getFilterLists(source: DesktopSourceDescriptor): Pair<AnimeFilterList?, FilterList?> {
        if (source.isLocal) return null to null
        return if (source.mediaType == MediaType.ANIME) {
            val cat = animeSourcesMap[source.id] as? AnimeCatalogueSource
            val filters = cat?.let { runCatching { it.getFilterList() }.getOrNull() }
            filters to null
        } else {
            val cat = mangaSourcesMap[source.id] as? CatalogueSource
            val filters = cat?.let { runCatching { it.getFilterList() }.getOrNull() }
            null to filters
        }
    }

    suspend fun searchWithFilters(
        source: DesktopSourceDescriptor,
        query: String,
        page: Int,
        animeFilters: AnimeFilterList?,
        mangaFilters: FilterList?,
    ): CatalogPage = withContext(Dispatchers.IO) {
        if (source.isLocal) {
            val entries = if (source.mediaType == MediaType.ANIME) {
                LocalSources.scanLocalAnime(localAnimeDirProvider(), query)
            } else {
                LocalSources.scanLocalManga(localMangaDirProvider(), query)
            }
            return@withContext CatalogPage(entries, false)
        }
        if (source.mediaType == MediaType.ANIME) {
            val cat = animeSourcesMap[source.id] as? AnimeCatalogueSource
                ?: return@withContext CatalogPage(emptyList(), false)
            val filters = animeFilters ?: runCatching { cat.getFilterList() }.getOrDefault(AnimeFilterList())
            val res = cat.getSearchAnime(page, query, filters)
            CatalogPage(res.animes.map { it.toMediaEntry(source.id) }, res.hasNextPage)
        } else {
            val cat = mangaSourcesMap[source.id] as? CatalogueSource
                ?: return@withContext CatalogPage(emptyList(), false)
            val filters = mangaFilters ?: runCatching { cat.getFilterList() }.getOrDefault(FilterList())
            val res = cat.getSearchManga(page, query, filters)
            CatalogPage(res.mangas.map { it.toMediaEntry(source.id) }, res.hasNextPage)
        }
    }

    fun getSourceName(mediaType: MediaType, sourceId: Long): String {
        if (sourceId == 0L) return if (mediaType == MediaType.ANIME) "Anime Local" else "Manga Local"
        return if (mediaType == MediaType.ANIME) {
            animeSourcesMap[sourceId]?.name ?: LocaleManager.trOrDefault(
                "desktop_source_fallback",
                "Source #%d",
                sourceId,
            )
        } else {
            mangaSourcesMap[sourceId]?.name ?: LocaleManager.trOrDefault(
                "desktop_source_fallback",
                "Source #%d",
                sourceId,
            )
        }
    }

    suspend fun fetchPopular(source: DesktopSourceDescriptor, page: Int = 1): CatalogPage = withContext(
        Dispatchers.IO,
    ) {
        if (source.isLocal) {
            val entries = if (source.mediaType == MediaType.ANIME) {
                LocalSources.scanLocalAnime(localAnimeDirProvider())
            } else {
                LocalSources.scanLocalManga(localMangaDirProvider())
            }
            return@withContext CatalogPage(entries, false)
        }
        if (source.mediaType == MediaType.ANIME) {
            val cat =
                animeSourcesMap[source.id] as? AnimeCatalogueSource
                    ?: return@withContext CatalogPage(emptyList(), false)
            val res = cat.getPopularAnime(page)
            CatalogPage(res.animes.map { it.toMediaEntry(source.id) }, res.hasNextPage)
        } else {
            val cat =
                mangaSourcesMap[source.id] as? CatalogueSource ?: return@withContext CatalogPage(emptyList(), false)
            val res = cat.getPopularManga(page)
            CatalogPage(res.mangas.map { it.toMediaEntry(source.id) }, res.hasNextPage)
        }
    }

    suspend fun fetchLatest(source: DesktopSourceDescriptor, page: Int = 1): CatalogPage = withContext(Dispatchers.IO) {
        if (source.isLocal) return@withContext fetchPopular(source, page)
        if (source.mediaType == MediaType.ANIME) {
            val cat =
                animeSourcesMap[source.id] as? AnimeCatalogueSource
                    ?: return@withContext CatalogPage(emptyList(), false)
            val res = cat.getLatestUpdates(page)
            CatalogPage(res.animes.map { it.toMediaEntry(source.id) }, res.hasNextPage)
        } else {
            val cat =
                mangaSourcesMap[source.id] as? CatalogueSource ?: return@withContext CatalogPage(emptyList(), false)
            val res = cat.getLatestUpdates(page)
            CatalogPage(res.mangas.map { it.toMediaEntry(source.id) }, res.hasNextPage)
        }
    }

    suspend fun search(source: DesktopSourceDescriptor, query: String, page: Int = 1): CatalogPage = withContext(
        Dispatchers.IO,
    ) {
        if (source.isLocal) {
            val entries = if (source.mediaType == MediaType.ANIME) {
                LocalSources.scanLocalAnime(localAnimeDirProvider(), query)
            } else {
                LocalSources.scanLocalManga(localMangaDirProvider(), query)
            }
            return@withContext CatalogPage(entries, false)
        }
        if (source.mediaType == MediaType.ANIME) {
            val cat =
                animeSourcesMap[source.id] as? AnimeCatalogueSource
                    ?: return@withContext CatalogPage(emptyList(), false)
            val res = cat.getSearchAnime(page, query, AnimeFilterList())
            CatalogPage(res.animes.map { it.toMediaEntry(source.id) }, res.hasNextPage)
        } else {
            val cat =
                mangaSourcesMap[source.id] as? CatalogueSource ?: return@withContext CatalogPage(emptyList(), false)
            val res = cat.getSearchManga(page, query, FilterList())
            CatalogPage(res.mangas.map { it.toMediaEntry(source.id) }, res.hasNextPage)
        }
    }

    suspend fun refreshEntryDetails(entry: MediaEntry): MediaEntry = withContext(Dispatchers.IO) {
        if (entry.sourceId == 0L) {
            val details = LocalSources.parseDetailsJson(File(entry.url)) ?: return@withContext entry
            return@withContext entry.copy(
                title = details.title ?: entry.title,
                author = details.author ?: entry.author,
                artist = details.artist ?: entry.artist,
                description = details.description ?: entry.description,
                genres = details.genres.ifEmpty { entry.genres },
                status = if (details.status != 0) details.status else entry.status,
                initialized = true,
            )
        }
        if (entry.mediaType == MediaType.ANIME) {
            val src = animeSourcesMap[entry.sourceId] ?: return@withContext entry
            val updated = withEntryUpdateLock(entry) {
                src.getAnimeEpisodeUpdate(
                    anime = entry.toSAnime(),
                    episodes = emptyList(),
                    fetchDetails = true,
                    fetchEpisodes = false,
                ).anime
            }
            entry.copy(
                title = runCatching { updated.title }.getOrDefault(entry.title).ifBlank { entry.title },
                artist = updated.artist ?: entry.artist,
                author = updated.author ?: entry.author,
                description = updated.description ?: entry.description,
                genres = updated.getGenres()?.takeIf { it.isNotEmpty() } ?: entry.genres,
                status = if (updated.status != 0) updated.status else entry.status,
                thumbnailUrl = updated.thumbnail_url ?: entry.thumbnailUrl,
                backgroundUrl = updated.background_url ?: entry.backgroundUrl,
                fetchType = if (updated.fetch_type == FetchType.Seasons) "SEASONS" else "EPISODES",
                seasonNumber = if (updated.season_number >= 0.0) updated.season_number else entry.seasonNumber,
                initialized = true,
            )
        } else {
            val src = mangaSourcesMap[entry.sourceId] ?: return@withContext entry
            val updated = withEntryUpdateLock(entry) {
                src.getMangaUpdate(
                    manga = entry.toSManga(),
                    chapters = emptyList(),
                    fetchDetails = true,
                    fetchChapters = false,
                ).manga
            }
            entry.copy(
                title = runCatching { updated.title }.getOrDefault(entry.title).ifBlank { entry.title },
                artist = updated.artist ?: entry.artist,
                author = updated.author ?: entry.author,
                description = updated.description ?: entry.description,
                genres = updated.getGenres()?.takeIf { it.isNotEmpty() } ?: entry.genres,
                status = if (updated.status != 0) updated.status else entry.status,
                thumbnailUrl = updated.thumbnail_url ?: entry.thumbnailUrl,
                initialized = true,
            )
        }
    }

    suspend fun fetchEpisodes(entry: MediaEntry): List<EpisodeItem> = withContext(Dispatchers.IO) {
        if (entry.sourceId == LocalSources.LOCAL_ANIME_SOURCE_ID) {
            return@withContext LocalSources.scanLocalEpisodes(entry.url, entry.id)
        }
        val src = animeSourcesMap[entry.sourceId] ?: return@withContext emptyList()
        val list = withEntryUpdateLock(entry) {
            src.getAnimeEpisodeUpdate(
                anime = entry.toSAnime(),
                episodes = emptyList(),
                fetchDetails = false,
                fetchEpisodes = true,
            ).episodes
        }
        list.mapIndexed { idx, ep ->
            EpisodeItem(
                animeId = entry.id,
                url = ep.url,
                name = ep.name,
                episodeNumber = ep.episode_number.toDouble(),
                scanlator = ep.scanlator,
                summary = ep.summary,
                previewUrl = ep.preview_url,
                fillermark = ep.fillermark,
                dateUpload = ep.date_upload,
                sourceOrder = idx.toLong(),
            )
        }
    }

    suspend fun fetchVideos(
        entry: MediaEntry,
        episode: EpisodeItem,
        ttlHours: Int = 0,
    ): List<Video> = withContext(Dispatchers.IO) {
        if (entry.sourceId == LocalSources.LOCAL_ANIME_SOURCE_ID) {
            return@withContext listOf(
                Video(
                    videoUrl = episode.url,
                    videoTitle = LocaleManager.trOrDefault(
                        "desktop_local_file",
                        "Local file (%s)",
                        File(episode.url).extension.uppercase(),
                    ),
                    preferred = true,
                ),
            )
        }
        val src = animeSourcesMap[entry.sourceId] ?: return@withContext emptyList()
        runCatching { src.createHttpServer() }.getOrNull()?.let { server ->
            runCatching { eu.kanade.tachiyomi.data.player.service.HttpServerService.start(server) }
        }
        if (ttlHours > 0) {
            val cached = hosterCache.get(entry.sourceId, episode.url, ttlHours)
            val hasEphemeralLocalUrl = cached?.any {
                it.videoUrl.startsWith("http://127.0.0.1") || it.videoUrl.startsWith("http://localhost")
            } == true
            if (!cached.isNullOrEmpty() && !hasEphemeralLocalUrl) return@withContext cached
        }
        val sEp = SEpisode.create().apply {
            url = episode.url
            name = episode.name
            episode_number = episode.episodeNumber.toFloat()
            scanlator = episode.scanlator
            summary = episode.summary
            preview_url = episode.previewUrl
            date_upload = episode.dateUpload
        }
        var lastFetchError: Throwable? = null
        val httpSource = src as? AnimeHttpSource
        if (httpSource != null) {
            val hostersResult = withTimeoutOrNull(15_000L) {
                runCatching { httpSource.getHosterList(sEp) }
                    .onFailure { err ->
                        lastFetchError = err
                        logcat.LogcatBridge.emit(
                            logcat.LogPriority.WARN,
                            "FetchVideos",
                            "getHosterList failed for ${entry.title} (source=${entry.sourceId}): " +
                                (err.message ?: err.javaClass.simpleName),
                        )
                    }
                    .getOrDefault(emptyList())
            }
            if (hostersResult == null) {
                logcat.LogcatBridge.emit(
                    logcat.LogPriority.WARN,
                    "FetchVideos",
                    "getHosterList timed out (15s) for ${entry.title} (source=${entry.sourceId})",
                )
            }
            val hosters = hostersResult.orEmpty()
            logcat.LogcatBridge.emit(
                logcat.LogPriority.INFO,
                "FetchVideos",
                "getHosterList returned ${hosters.size} hoster(s) for ${entry.title} - ${episode.name} " +
                    "(source=${entry.sourceId}, epUrl=${episode.url})",
            )
            if (hosters.isNotEmpty()) {
                val sem = Semaphore(4)
                val fromHosters = coroutineScope {
                    hosters.map { hoster ->
                        async {
                            sem.withPermit {
                                val rawVideos = hoster.videoList ?: withTimeoutOrNull(12_000L) {
                                    runCatching { httpSource.getVideoList(hoster) }
                                        .onFailure { err ->
                                            lastFetchError = err
                                            logcat.LogcatBridge.emit(
                                                logcat.LogPriority.WARN,
                                                "FetchVideos",
                                                "getVideoList(hoster=${hoster.hosterName}) failed: " +
                                                    (err.message ?: err.javaClass.simpleName),
                                            )
                                        }
                                        .getOrDefault(emptyList())
                                }.orEmpty()
                                rawVideos.mapNotNull { v ->
                                    val resolved = withTimeoutOrNull(8_000L) {
                                        runCatching { httpSource.resolveVideo(v) }
                                            .onFailure { err ->
                                                logcat.LogcatBridge.emit(
                                                    logcat.LogPriority.WARN,
                                                    "FetchVideos",
                                                    "resolveVideo(title=${v.videoTitle}) failed: " +
                                                        (err.message ?: err.javaClass.simpleName),
                                                )
                                            }
                                            .getOrNull()
                                    } ?: v
                                    if (resolved.videoUrl.isBlank() || resolved.videoUrl == "null") {
                                        null
                                    } else if (resolved.videoTitle.isBlank() && hoster.hosterName.isNotBlank()) {
                                        resolved.copy(videoTitle = hoster.hosterName)
                                    } else {
                                        resolved
                                    }
                                }
                            }
                        }
                    }.awaitAll().flatten()
                }
                    .distinctBy { it.videoUrl }
                    .sortedByDescending { it.preferred }
                logcat.LogcatBridge.emit(
                    logcat.LogPriority.INFO,
                    "FetchVideos",
                    "fromHosters produced ${fromHosters.size} video(s) for ${entry.title} - ${episode.name}",
                )
                if (fromHosters.isNotEmpty()) {
                    if (ttlHours > 0) hosterCache.put(entry.sourceId, episode.url, fromHosters)
                    return@withContext fromHosters
                }
            }
        }
        val direct = withTimeoutOrNull(15_000L) {
            runCatching { src.getVideoList(sEp) }
                .onFailure { err ->
                    // Hoster-based extensions (AnimeHttpSource v2) do not override legacy videoListParse.
                    val isLegacyUnsupported = err is UnsupportedOperationException
                    if (!isLegacyUnsupported) {
                        lastFetchError = err
                        runCatching {
                            com.animetail.desktop.core.CrashLogger.log(paths, "FetchVideos", err)
                        }
                        logcat.LogcatBridge.emit(
                            logcat.LogPriority.ERROR,
                            "FetchVideos",
                            "getVideoList failed for ${entry.title} (source=${entry.sourceId}): " +
                                (err.message ?: err.javaClass.simpleName),
                        )
                    }
                }
                .getOrDefault(emptyList())
        }.orEmpty()
        val resolvedDirect = direct.mapNotNull { v ->
            val resolved = if (httpSource != null) {
                withTimeoutOrNull(8_000L) {
                    runCatching { httpSource.resolveVideo(v) }.getOrNull()
                } ?: v
            } else {
                v
            }
            resolved.takeIf { it.videoUrl.isNotBlank() && it.videoUrl != "null" }
        }
            .distinctBy { it.videoUrl }
            .sortedByDescending { it.preferred }
        if (ttlHours > 0 && resolvedDirect.isNotEmpty()) {
            hosterCache.put(entry.sourceId, episode.url, resolvedDirect)
        }
        if (resolvedDirect.isEmpty() && lastFetchError != null) {
            throw lastFetchError!!
        }
        resolvedDirect
    }

    suspend fun fetchChapters(entry: MediaEntry): List<ChapterItem> = withContext(Dispatchers.IO) {
        if (entry.sourceId == LocalSources.LOCAL_MANGA_SOURCE_ID) {
            return@withContext LocalSources.scanLocalChapters(entry.url, entry.id)
        }
        val src = mangaSourcesMap[entry.sourceId] ?: return@withContext emptyList()
        val list = withEntryUpdateLock(entry) {
            src.getMangaUpdate(
                manga = entry.toSManga(),
                chapters = emptyList(),
                fetchDetails = false,
                fetchChapters = true,
            ).chapters
        }
        list.mapIndexed { idx, ch ->
            ChapterItem(
                mangaId = entry.id,
                url = ch.url,
                name = ch.name,
                chapterNumber = ch.chapter_number.toDouble(),
                scanlator = ch.scanlator,
                dateUpload = ch.date_upload,
                sourceOrder = idx.toLong(),
            )
        }
    }

    /**
     * Fetches related entries directly from an installed source extension if it implements
     * `getRelatedAnimeList` / `getRelatedMangaList` (reflection-safe for older APK versions).
     */
    suspend fun fetchSourceRelated(entry: MediaEntry): List<RelatedMediaItem> = withContext(Dispatchers.IO) {
        if (entry.sourceId == 0L) return@withContext emptyList()
        val src: Any =
            (
                if (entry.mediaType ==
                    MediaType.ANIME
                ) {
                    animeSourcesMap[entry.sourceId]
                } else {
                    mangaSourcesMap[entry.sourceId]
                }
                )
                ?: return@withContext emptyList()
        val methodName = if (entry.mediaType == MediaType.ANIME) "getRelatedAnimeList" else "getRelatedMangaList"
        val arg = if (entry.mediaType == MediaType.ANIME) entry.toSAnime() else entry.toSManga()
        runCatching {
            val method = src.javaClass.methods.firstOrNull {
                it.name == methodName && it.parameterCount == 1
            } ?: return@runCatching emptyList()
            val raw = method.invoke(src, arg) as? List<*> ?: return@runCatching emptyList()
            buildList {
                var idx = 0
                raw.forEach { item ->
                    when (item) {
                        is SAnime -> add(
                            RelatedMediaItem(
                                id = -(++idx).toLong(),
                                title = item.title,
                                coverUrl = item.thumbnail_url,
                                relationLabel = "",
                                mediaType = MediaType.ANIME,
                            ),
                        )

                        is SManga -> add(
                            RelatedMediaItem(
                                id = -(++idx).toLong(),
                                title = item.title,
                                coverUrl = item.thumbnail_url,
                                relationLabel = "",
                                mediaType = MediaType.MANGA,
                            ),
                        )

                        else -> if (item != null) {
                            val relName = runCatching {
                                item.javaClass.getMethod("getName").invoke(item) as? String
                            }.getOrNull().orEmpty()
                            val listField = runCatching {
                                item.javaClass.getMethod("getAnimes").invoke(item) as? List<*>
                            }.getOrNull() ?: runCatching {
                                item.javaClass.getMethod("getMangas").invoke(item) as? List<*>
                            }.getOrNull()
                            listField?.forEach { sub ->
                                if (sub is SAnime) {
                                    add(
                                        RelatedMediaItem(
                                            id = -(++idx).toLong(),
                                            title = sub.title,
                                            coverUrl = sub.thumbnail_url,
                                            relationLabel = relName,
                                            mediaType = MediaType.ANIME,
                                        ),
                                    )
                                } else if (sub is SManga) {
                                    add(
                                        RelatedMediaItem(
                                            id = -(++idx).toLong(),
                                            title = sub.title,
                                            coverUrl = sub.thumbnail_url,
                                            relationLabel = relName,
                                            mediaType = MediaType.MANGA,
                                        ),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    /**
     * Reads cast/crew `Credit` metadata attached by a source extension on `SAnime`/`SManga`.
     */
    suspend fun fetchSourceCast(entry: MediaEntry): List<CastMember> = withContext(Dispatchers.IO) {
        if (entry.sourceId == 0L) {
            val ci = LocalSources.readComicInfo(File(entry.url)) ?: return@withContext emptyList()
            return@withContext listOfNotNull(
                ci.writer?.value?.let { CastMember(name = it, character = "Writer", imageUrl = null) },
                ci.penciller?.value?.let { CastMember(name = it, character = "Artist", imageUrl = null) },
                ci.translator?.value?.let { CastMember(name = it, character = "Translator", imageUrl = null) },
            )
        }
        runCatching {
            val credits = withEntryUpdateLock(entry) {
                if (entry.mediaType == MediaType.ANIME) {
                    animeSourcesMap[entry.sourceId]?.getAnimeEpisodeUpdate(
                        anime = entry.toSAnime(),
                        episodes = emptyList(),
                        fetchDetails = true,
                        fetchEpisodes = false,
                    )?.anime?.cast
                } else {
                    mangaSourcesMap[entry.sourceId]?.getMangaUpdate(
                        manga = entry.toSManga(),
                        chapters = emptyList(),
                        fetchDetails = true,
                        fetchChapters = false,
                    )?.manga?.cast
                }
            }.orEmpty()
            credits.map { c ->
                CastMember(
                    name = c.name,
                    character = c.character?.takeIf { it.isNotBlank() } ?: c.role.orEmpty(),
                    imageUrl = c.image_url,
                )
            }
        }.getOrDefault(emptyList())
    }

    suspend fun fetchReaderPages(entry: MediaEntry, chapter: ChapterItem): List<ReaderPageData> = withContext(
        Dispatchers.IO,
    ) {
        if (entry.sourceId == LocalSources.LOCAL_MANGA_SOURCE_ID) {
            return@withContext LocalSources.readLocalChapterPages(chapter.url).map { page ->
                when (page) {
                    is LocalMangaPage.FilePage -> ReaderPageData.LocalFile(page.index, page.file)
                    is LocalMangaPage.ZipPage -> ReaderPageData.LocalZip(page.index, page.zipFile, page.entryName)
                }
            }
        }
        val src = mangaSourcesMap[entry.sourceId] ?: return@withContext emptyList()
        val sCh = SChapter.create().apply {
            url = chapter.url
            name = chapter.name
            chapter_number = chapter.chapterNumber.toFloat()
            scanlator = chapter.scanlator
            date_upload = chapter.dateUpload
        }
        val pages = src.getPageList(sCh)
        val headersMap = (src as? HttpSource)?.headers?.toMap().orEmpty()
        pages.mapNotNull { page ->
            val resolvedUrl = resolvePageImageUrl(src, page) ?: return@mapNotNull null
            val pageHeaders = if (src is HttpSource) {
                runCatching { src.buildImageRequest(Page(page.index, page.url, resolvedUrl)).headers.toMap() }
                    .getOrDefault(headersMap)
            } else {
                headersMap
            }
            ReaderPageData.Remote(
                index = page.index,
                imageUrl = resolvedUrl,
                headers = pageHeaders,
            )
        }
    }

    private suspend fun resolvePageImageUrl(src: Source, page: Page): String? {
        if (!page.imageUrl.isNullOrBlank()) return page.imageUrl
        if (src is HttpSource && page.url.isNotBlank()) {
            return runCatching { src.getImageUrl(page) }.getOrNull()
        }
        return null
    }

    private fun SAnime.toMediaEntry(sourceId: Long) = MediaEntry(
        mediaType = MediaType.ANIME,
        sourceId = sourceId,
        url = url,
        title = title,
        artist = artist,
        author = author,
        description = description,
        genres = getGenres().orEmpty(),
        status = status,
        thumbnailUrl = thumbnail_url,
        backgroundUrl = background_url,
        fetchType = if (fetch_type == FetchType.Seasons) "SEASONS" else "EPISODES",
        seasonNumber = season_number,
        initialized = initialized,
    )

    private fun SManga.toMediaEntry(sourceId: Long) = MediaEntry(
        mediaType = MediaType.MANGA,
        sourceId = sourceId,
        url = url,
        title = title,
        artist = artist,
        author = author,
        description = description,
        genres = getGenres().orEmpty(),
        status = status,
        thumbnailUrl = thumbnail_url,
        initialized = initialized,
    )

    private fun MediaEntry.toSAnime(): SAnime = SAnime.create().also {
        it.url = url
        it.title = title
        it.artist = artist
        it.author = author
        it.description = description
        it.genre = genres.joinToString(", ").ifBlank { null }
        it.status = status
        it.thumbnail_url = thumbnailUrl
        it.background_url = backgroundUrl
        it.fetch_type = if (fetchType.equals("SEASONS", ignoreCase = true)) FetchType.Seasons else FetchType.Episodes
        it.season_number = seasonNumber
        it.initialized = initialized
    }

    private fun MediaEntry.toSManga(): SManga = SManga.create().also {
        it.url = url
        it.title = title
        it.artist = artist
        it.author = author
        it.description = description
        it.genre = genres.joinToString(", ").ifBlank { null }
        it.status = status
        it.thumbnail_url = thumbnailUrl
        it.initialized = initialized
    }
}
