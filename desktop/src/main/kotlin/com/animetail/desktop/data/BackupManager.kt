package com.animetail.desktop.data

import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.core.SettingsStore
import eu.kanade.tachiyomi.animesource.model.AnimeUpdateStrategy
import kotlinx.serialization.decodeFromByteArray
import kotlinx.serialization.encodeToByteArray
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.protobuf.ProtoBuf
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.File
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

data class BackupOptions(
    val libraryEntries: Boolean = true,
    val categories: Boolean = true,
    val episodesAndChapters: Boolean = true,
    val tracking: Boolean = true,
    val history: Boolean = true,
    val extensionRepos: Boolean = true,
    val customButtons: Boolean = true,
    val appSettings: Boolean = false,
    val sourcePreferences: Boolean = true,
)

data class RestoreOptions(
    val libraryEntries: Boolean = true,
    val categories: Boolean = true,
    val episodesAndChapters: Boolean = true,
    val tracking: Boolean = true,
    val history: Boolean = true,
    val extensionRepos: Boolean = true,
    val customButtons: Boolean = true,
    val appSettings: Boolean = false,
    val sourcePreferences: Boolean = true,
)

data class BackupPreview(
    val animeCount: Int,
    val mangaCount: Int,
    val categoriesCount: Int,
    val tracksCount: Int,
    val historyCount: Int,
    val reposCount: Int,
    val customButtonsCount: Int,
    val hasAppSettings: Boolean = false,
    val sourcePreferencesCount: Int = 0,
    val extensionsCount: Int = 0,
)

data class BackupImportSummary(
    val animeImported: Int,
    val mangaImported: Int,
    val episodesImported: Int,
    val chaptersImported: Int,
    val categoriesImported: Int,
    val tracksImported: Int,
    val historyImported: Int,
    val reposImported: Int = 0,
    val customButtonsImported: Int = 0,
    val settingsRestored: Boolean = false,
    val sourcePreferencesImported: Int = 0,
)

data class BackupExportSummary(
    val animeExported: Int,
    val mangaExported: Int,
    val categoriesExported: Int,
    val outputFile: File,
    val reposExported: Int = 0,
    val customButtonsExported: Int = 0,
    val settingsExported: Boolean = false,
    val sourcePreferencesExported: Int = 0,
)

object BackupManager {

    private const val DESKTOP_APP_SETTINGS_KEY = "desktop_app_settings_json"
    private const val RAW_SOURCE_PREF_KEY = "__raw_content__"

    private val protoBuf = ProtoBuf {
        encodeDefaults = false
    }

    private val settingsJson = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        coerceInputValues = true
    }

    fun decodeBackupBytes(rawBytes: ByteArray): BackupPayload {
        val unzipped = if (rawBytes.size >= 2 && rawBytes[0] == 0x1f.toByte() && rawBytes[1] == 0x8b.toByte()) {
            GZIPInputStream(ByteArrayInputStream(rawBytes)).use { it.readBytes() }
        } else {
            rawBytes
        }
        val modern = protoBuf.decodeFromByteArray<BackupPayload>(unzipped)
        return if (modern.isLegacy) {
            protoBuf.decodeFromByteArray<LegacyBackupPayload>(unzipped).toBackupPayload()
        } else {
            modern
        }
    }

    fun inspectBackup(file: File): BackupPreview {
        val payload = decodeBackupBytes(file.readBytes())
        return BackupPreview(
            animeCount = payload.backupAnime.size,
            mangaCount = payload.backupManga.size,
            categoriesCount = payload.backupAnimeCategories.size + payload.backupCategories.size,
            tracksCount = payload.backupAnime.sumOf { it.tracking.size } +
                payload.backupManga.sumOf { it.tracking.size },
            historyCount = payload.backupAnime.sumOf { it.history.size } +
                payload.backupManga.sumOf { it.history.size },
            reposCount = payload.backupAnimeExtensionStore.size + payload.backupMangaExtensionStore.size,
            customButtonsCount = payload.backupCustomButton.size,
            hasAppSettings = payload.backupPreferences.any { it.key == DESKTOP_APP_SETTINGS_KEY },
            sourcePreferencesCount = payload.backupSourcePreferences.size,
            extensionsCount = payload.backupExtensions.size,
        )
    }

    fun importBackup(
        file: File,
        sqlDelight: AndroidSqlDelightStore,
        extrasStore: DesktopExtrasStore? = null,
        options: RestoreOptions = RestoreOptions(),
        settingsStore: SettingsStore? = null,
        extensionPrefsDir: File? = null,
    ): BackupImportSummary {
        val payload = decodeBackupBytes(file.readBytes())

        var categoriesCount = 0
        val animeCategoryMap = mutableMapOf<Long, Long>()
        val mangaCategoryMap = mutableMapOf<Long, Long>()

        if (options.categories) {
            payload.backupAnimeCategories.forEach { cat ->
                if (cat.name.isBlank()) return@forEach
                val newId = sqlDelight.upsertCategory(MediaType.ANIME, cat.name, cat.order, cat.flags)
                animeCategoryMap[cat.order] = newId
                if (cat.id != 0L) animeCategoryMap[cat.id] = newId
                categoriesCount++
            }

            payload.backupCategories.forEach { cat ->
                if (cat.name.isBlank()) return@forEach
                val newId = sqlDelight.upsertCategory(MediaType.MANGA, cat.name, cat.order, cat.flags)
                mangaCategoryMap[cat.order] = newId
                if (cat.id != 0L) mangaCategoryMap[cat.id] = newId
                categoriesCount++
            }
        }

        var episodesCount = 0
        var tracksCount = 0
        var historyCount = 0
        var animeCount = 0
        var mangaCount = 0
        var chaptersCount = 0

        if (options.libraryEntries) {
            val backupAnimeIdMap = mutableMapOf<Long, Long>()
            val pendingParentLinks = mutableListOf<Pair<Long, Long>>()
            payload.backupAnime.forEach { backupAnime ->
                animeCount++
                val mappedFetchType = if (backupAnime.fetchType == 0) "SEASONS" else "EPISODES"
                val entryId = sqlDelight.upsertEntry(
                    MediaEntry(
                        mediaType = MediaType.ANIME,
                        sourceId = backupAnime.source,
                        url = backupAnime.url,
                        title = backupAnime.customTitle?.takeIf { it.isNotBlank() } ?: backupAnime.title,
                        artist = backupAnime.customArtist ?: backupAnime.artist,
                        author = backupAnime.customAuthor ?: backupAnime.author,
                        description = backupAnime.customDescription ?: backupAnime.description,
                        genres = backupAnime.customGenre ?: backupAnime.genre,
                        status = backupAnime.customStatus.takeIf { it != 0 } ?: backupAnime.status,
                        thumbnailUrl = backupAnime.thumbnailUrl,
                        backgroundUrl = backupAnime.backgroundUrl,
                        favorite = backupAnime.favorite,
                        dateAdded = backupAnime.dateAdded,
                        lastModifiedAt = backupAnime.lastModifiedAt,
                        initialized = backupAnime.episodes.isNotEmpty(),
                        notes = backupAnime.notes,
                        fetchType = mappedFetchType,
                        seasonNumber = backupAnime.seasonNumber,
                        audioLanguage = backupAnime.audioLanguage,
                    ),
                )
                backupAnime.id?.takeIf { it != 0L }?.let { backupAnimeIdMap[it] = entryId }
                backupAnime.parentId?.takeIf { it != 0L }?.let { pendingParentLinks += entryId to it }
                if (backupAnime.viewer_flags != 0 || backupAnime.updateStrategy != 0) {
                    sqlDelight.updateAnimeRowById(
                        animeId = entryId,
                        viewerFlags = backupAnime.viewer_flags.takeIf { it != 0 }?.toLong(),
                        updateStrategy = backupAnime.updateStrategy.takeIf { it != 0 }?.let { ord ->
                            AnimeUpdateStrategy.entries.getOrElse(ord) { AnimeUpdateStrategy.ALWAYS_UPDATE }
                        },
                    )
                }

                if (options.categories) {
                    val mappedCats = backupAnime.categories.mapNotNull { animeCategoryMap[it] }
                    if (mappedCats.isNotEmpty()) {
                        sqlDelight.setEntryCategoriesById(MediaType.ANIME, entryId, mappedCats)
                    }
                }

                if (options.episodesAndChapters && backupAnime.episodes.isNotEmpty()) {
                    val epItems = backupAnime.episodes.map { ep ->
                        EpisodeItem(
                            animeId = entryId,
                            url = ep.url,
                            name = ep.name,
                            episodeNumber = ep.episodeNumber.toDouble(),
                            scanlator = ep.scanlator,
                            summary = ep.summary,
                            previewUrl = ep.previewUrl,
                            seen = ep.seen,
                            bookmark = ep.bookmark,
                            fillermark = ep.fillermark,
                            lastSecondSeen = ep.lastSecondSeen,
                            totalSeconds = ep.totalSeconds,
                            dateFetch = ep.dateFetch,
                            dateUpload = ep.dateUpload,
                            dateUploadOverride = ep.dateUploadOverride,
                            sourceOrder = ep.sourceOrder,
                        )
                    }
                    sqlDelight.upsertEpisodesByAnimeId(entryId, epItems)
                    episodesCount += epItems.size
                }

                if (options.tracking) {
                    backupAnime.tracking.forEach { tr ->
                        val remoteId = if (tr.mediaId != 0L) tr.mediaId else tr.mediaIdInt.toLong()
                        sqlDelight.upsertAnimeTrackByEntryId(
                            TrackItem(
                                mediaType = MediaType.ANIME,
                                entryId = entryId,
                                trackerId = tr.syncId.toLong(),
                                remoteId = remoteId,
                                libraryId = tr.libraryId.takeIf { it != 0L },
                                title = tr.title,
                                progress = tr.lastEpisodeSeen.toDouble(),
                                totalCount = tr.totalEpisodes.toLong(),
                                status = tr.status.toLong(),
                                score = tr.score.toDouble(),
                                remoteUrl = tr.trackingUrl,
                                startDate = tr.startedReadingDate,
                                finishDate = tr.finishedReadingDate,
                                isPrivate = tr.private,
                            ),
                        )
                        tracksCount++
                    }
                }

                if (options.history) {
                    backupAnime.history.forEach { hist ->
                        val ep = sqlDelight.getEpisodeByUrlAndAnimeId(hist.url, entryId)
                        if (ep != null) {
                            sqlDelight.upsertAnimeHistoryByEpisodeId(ep._id, hist.lastRead)
                            historyCount++
                        }
                    }
                }
            }

            pendingParentLinks.forEach { (childEntryId, backupParentId) ->
                val mappedParentId = backupAnimeIdMap[backupParentId]
                if (mappedParentId != null && mappedParentId != childEntryId) {
                    sqlDelight.updateAnimeParentId(childEntryId, mappedParentId)
                }
            }

            payload.backupManga.forEach { backupManga ->
                mangaCount++
                val entryId = sqlDelight.upsertEntry(
                    MediaEntry(
                        mediaType = MediaType.MANGA,
                        sourceId = backupManga.source,
                        url = backupManga.url,
                        title = backupManga.customTitle?.takeIf { it.isNotBlank() } ?: backupManga.title,
                        artist = backupManga.customArtist ?: backupManga.artist,
                        author = backupManga.customAuthor ?: backupManga.author,
                        description = backupManga.customDescription ?: backupManga.description,
                        genres = backupManga.customGenre ?: backupManga.genre,
                        status = backupManga.customStatus.takeIf { it != 0 } ?: backupManga.status,
                        thumbnailUrl = backupManga.thumbnailUrl,
                        favorite = backupManga.favorite,
                        dateAdded = backupManga.dateAdded,
                        lastModifiedAt = backupManga.lastModifiedAt,
                        initialized = backupManga.initialized || backupManga.chapters.isNotEmpty(),
                        notes = backupManga.notes,
                    ),
                )
                val resolvedMangaViewerFlags = backupManga.viewer_flags ?: backupManga.viewer
                if (resolvedMangaViewerFlags != 0) {
                    sqlDelight.updateMangaRowById(
                        mangaId = entryId,
                        userReaderFlags = resolvedMangaViewerFlags.toLong(),
                    )
                }
                if (backupManga.updateStrategy != 0) {
                    sqlDelight.updateEntryUpdateStrategy(
                        MediaType.MANGA,
                        backupManga.source,
                        backupManga.url,
                        backupManga.updateStrategy,
                    )
                }

                if (options.categories) {
                    val mappedCats = backupManga.categories.mapNotNull { mangaCategoryMap[it] }
                    if (mappedCats.isNotEmpty()) {
                        sqlDelight.setEntryCategoriesById(MediaType.MANGA, entryId, mappedCats)
                    }
                }

                if (options.episodesAndChapters && backupManga.chapters.isNotEmpty()) {
                    val chItems = backupManga.chapters.map { ch ->
                        ChapterItem(
                            mangaId = entryId,
                            url = ch.url,
                            name = ch.name,
                            chapterNumber = ch.chapterNumber.toDouble(),
                            scanlator = ch.scanlator,
                            read = ch.read,
                            bookmark = ch.bookmark,
                            lastPageRead = ch.lastPageRead,
                            dateFetch = ch.dateFetch,
                            dateUpload = ch.dateUpload,
                            dateUploadOverride = ch.dateUploadOverride,
                            sourceOrder = ch.sourceOrder,
                        )
                    }
                    sqlDelight.upsertChaptersByMangaId(entryId, chItems)
                    chaptersCount += chItems.size
                }

                if (options.tracking) {
                    backupManga.tracking.forEach { tr ->
                        val remoteId = if (tr.mediaId != 0L) tr.mediaId else tr.mediaIdInt.toLong()
                        sqlDelight.upsertMangaTrackByEntryId(
                            TrackItem(
                                mediaType = MediaType.MANGA,
                                entryId = entryId,
                                trackerId = tr.syncId.toLong(),
                                remoteId = remoteId,
                                libraryId = tr.libraryId.takeIf { it != 0L },
                                title = tr.title,
                                progress = tr.lastChapterRead.toDouble(),
                                totalCount = tr.totalChapters.toLong(),
                                status = tr.status.toLong(),
                                score = tr.score.toDouble(),
                                remoteUrl = tr.trackingUrl,
                                startDate = tr.startedReadingDate,
                                finishDate = tr.finishedReadingDate,
                                isPrivate = tr.private,
                            ),
                        )
                        tracksCount++
                    }
                }

                if (options.history) {
                    backupManga.history.forEach { hist ->
                        val ch = sqlDelight.getChapterByUrlAndMangaId(hist.url, entryId)
                        if (ch != null) {
                            sqlDelight.upsertMangaHistoryByChapterId(ch.id, hist.lastRead)
                            historyCount++
                        }
                    }
                }
            }
        }

        var reposCount = 0
        if (options.extensionRepos) {
            payload.backupAnimeExtensionStore.forEach { store ->
                if (store.indexUrl.isNotBlank()) {
                    val base = store.indexUrl.substringBeforeLast('/', store.indexUrl)
                    sqlDelight.upsertExtensionRepo(
                        ExtensionRepo(
                            mediaType = MediaType.ANIME,
                            name = store.name.ifBlank { store.badgeLabel ?: "Repo" },
                            baseUrl = base,
                            indexUrl = store.indexUrl,
                        ),
                    )
                    reposCount++
                }
            }
            payload.backupMangaExtensionStore.forEach { store ->
                if (store.indexUrl.isNotBlank()) {
                    val base = store.indexUrl.substringBeforeLast('/', store.indexUrl)
                    sqlDelight.upsertExtensionRepo(
                        ExtensionRepo(
                            mediaType = MediaType.MANGA,
                            name = store.name.ifBlank { store.badgeLabel ?: "Repo" },
                            baseUrl = base,
                            indexUrl = store.indexUrl,
                        ),
                    )
                    reposCount++
                }
            }
        }

        var buttonsCount = 0
        if (options.customButtons) {
            val existingNames = sqlDelight.getCustomButtons().mapTo(hashSetOf()) { it.name.lowercase() }
            payload.backupCustomButton.forEach { btn ->
                if (btn.name.isNotBlank() && btn.name.lowercase() !in existingNames) {
                    sqlDelight.upsertCustomButton(
                        CustomButtonItem(
                            name = btn.name,
                            isFavorite = btn.isFavorite,
                            sortIndex = btn.sortIndex,
                            content = btn.content,
                            longPressContent = btn.longPressContent,
                            onStartup = btn.onStartup,
                        ),
                    )
                    existingNames.add(btn.name.lowercase())
                    buttonsCount++
                }
            }
        }

        var settingsRestored = false
        if (options.appSettings && settingsStore != null) {
            val raw = payload.backupPreferences
                .firstOrNull { it.key == DESKTOP_APP_SETTINGS_KEY }
                ?.value
            if (!raw.isNullOrBlank()) {
                runCatching {
                    val decoded = settingsJson.decodeFromString<AppSettings>(raw)
                    settingsStore.update { decoded }
                    settingsRestored = true
                }
            }
        }

        var sourcePrefsImported = 0
        if (options.sourcePreferences && extensionPrefsDir != null && payload.backupSourcePreferences.isNotEmpty()) {
            sourcePrefsImported = restoreSourcePreferences(payload.backupSourcePreferences, extensionPrefsDir)
        }

        sqlDelight.triggerRefresh()
        return BackupImportSummary(
            animeImported = animeCount,
            mangaImported = mangaCount,
            episodesImported = episodesCount,
            chaptersImported = chaptersCount,
            categoriesImported = categoriesCount,
            tracksImported = tracksCount,
            historyImported = historyCount,
            reposImported = reposCount,
            customButtonsImported = buttonsCount,
            settingsRestored = settingsRestored,
            sourcePreferencesImported = sourcePrefsImported,
        )
    }

    fun exportBackup(
        targetFile: File,
        sqlDelight: AndroidSqlDelightStore,
        extrasStore: DesktopExtrasStore? = null,
        options: BackupOptions = BackupOptions(),
        settingsStore: SettingsStore? = null,
        extensionPrefsDir: File? = null,
    ): BackupExportSummary {
        val animeCategories = if (options.categories) {
            sqlDelight.getCategories(MediaType.ANIME).filter { it.id > 0L }
        } else {
            emptyList()
        }
        val mangaCategories = if (options.categories) {
            sqlDelight.getCategories(MediaType.MANGA).filter { it.id > 0L }
        } else {
            emptyList()
        }
        val animeList = if (options.libraryEntries) {
            sqlDelight.getLibraryEntries(MediaType.ANIME, extrasStore)
        } else {
            emptyList()
        }
        val mangaList = if (options.libraryEntries) {
            sqlDelight.getLibraryEntries(MediaType.MANGA, extrasStore)
        } else {
            emptyList()
        }
        val animeRepos = if (options.extensionRepos) {
            sqlDelight.getExtensionRepos(MediaType.ANIME, extrasStore)
        } else {
            emptyList()
        }
        val mangaRepos = if (options.extensionRepos) {
            sqlDelight.getExtensionRepos(MediaType.MANGA, extrasStore)
        } else {
            emptyList()
        }
        val customButtons = if (options.customButtons) sqlDelight.getCustomButtons() else emptyList()

        val animeCatOrderById = animeCategories.associate { it.id to it.order }
        val mangaCatOrderById = mangaCategories.associate { it.id to it.order }
        val animeViewerFlags = sqlDelight.getFavoriteAnimeRows().associate { it._id to it.viewer.toInt() }
        val mangaViewerFlags = sqlDelight.getFavoriteMangaRows().associate { it.id to it.user_reader_flags.toInt() }
        val animeUpdateStrategies = sqlDelight.getEntryUpdateStrategies(MediaType.ANIME)
        val mangaUpdateStrategies = sqlDelight.getEntryUpdateStrategies(MediaType.MANGA)

        val historyByEntry = if (options.history) {
            sqlDelight.getHistory(null, limit = 5000, extrasStore = extrasStore).groupBy { it.mediaType to it.entryId }
        } else {
            emptyMap()
        }

        val exportedPreferences = if (options.appSettings && settingsStore != null) {
            listOf(
                BackupPreferenceItem(
                    key = DESKTOP_APP_SETTINGS_KEY,
                    value = settingsJson.encodeToString(settingsStore.current),
                ),
            )
        } else {
            emptyList()
        }

        val exportedSourcePrefs = if (options.sourcePreferences && extensionPrefsDir != null) {
            collectSourcePreferences(extensionPrefsDir)
        } else {
            emptyList()
        }

        val payload = BackupPayload(
            isLegacy = false,
            backupPreferences = exportedPreferences,
            backupSourcePreferences = exportedSourcePrefs,
            backupAnimeCategories = animeCategories.map {
                BackupCategoryItem(name = it.name, order = it.order, id = it.id, flags = it.flags)
            },
            backupCategories = mangaCategories.map {
                BackupCategoryItem(name = it.name, order = it.order, id = it.id, flags = it.flags)
            },
            backupAnimeExtensionStore = animeRepos.map {
                BackupExtensionStoreItem(
                    indexUrl = it.indexUrl,
                    name = it.name,
                    contactWebsite = it.baseUrl,
                )
            },
            backupMangaExtensionStore = mangaRepos.map {
                BackupExtensionStoreItem(
                    indexUrl = it.indexUrl,
                    name = it.name,
                    contactWebsite = it.baseUrl,
                )
            },
            backupCustomButton = customButtons.map {
                BackupCustomButtonItem(
                    name = it.name,
                    isFavorite = it.isFavorite,
                    sortIndex = it.sortIndex,
                    content = it.content,
                    longPressContent = it.longPressContent,
                    onStartup = it.onStartup,
                )
            },
            backupAnime = animeList.map { anime ->
                val eps = if (options.episodesAndChapters || options.history) {
                    sqlDelight.getEpisodesByAnimeId(anime.id)
                } else {
                    emptyList()
                }
                val tracks = if (options.tracking) {
                    sqlDelight.getTracksByEntryId(MediaType.ANIME, anime.id)
                } else {
                    emptyList()
                }
                val hist = historyByEntry[MediaType.ANIME to anime.id].orEmpty()
                val epUrlById = eps.associate { it._id to it.url }
                BackupAnimeItem(
                    source = anime.sourceId,
                    url = anime.url,
                    title = anime.title,
                    artist = anime.artist,
                    author = anime.author,
                    description = anime.description,
                    genre = anime.genres,
                    status = anime.status,
                    thumbnailUrl = anime.thumbnailUrl,
                    backgroundUrl = anime.backgroundUrl,
                    dateAdded = anime.dateAdded,
                    lastModifiedAt = anime.lastModifiedAt,
                    favorite = anime.favorite,
                    viewer_flags = animeViewerFlags[anime.id] ?: 0,
                    updateStrategy = animeUpdateStrategies[anime.id] ?: 0,
                    notes = anime.notes,
                    parentId = anime.parentId,
                    id = anime.id,
                    seasonNumber = anime.seasonNumber,
                    fetchType = if (anime.fetchType.equals("SEASONS", ignoreCase = true)) 0 else 1,
                    audioLanguage = anime.audioLanguage,
                    categories = if (options.categories) {
                        anime.categoryIds.mapNotNull {
                            animeCatOrderById[it]
                        }
                    } else {
                        emptyList()
                    },
                    episodes = if (options.episodesAndChapters) {
                        eps.map { ep ->
                            BackupEpisodeItem(
                                url = ep.url,
                                name = ep.name,
                                scanlator = ep.scanlator,
                                seen = ep.seen,
                                bookmark = ep.bookmark,
                                fillermark = ep.fillermark,
                                lastSecondSeen = ep.last_second_seen,
                                totalSeconds = ep.total_seconds,
                                episodeNumber = ep.episode_number.toFloat(),
                                dateFetch = ep.date_fetch,
                                dateUpload = ep.date_upload,
                                dateUploadOverride = ep.date_upload_override,
                                sourceOrder = ep.source_order,
                                summary = ep.summary,
                                previewUrl = ep.preview_url,
                            )
                        }
                    } else {
                        emptyList()
                    },
                    tracking = tracks.map { tr ->
                        BackupAnimeTrackItem(
                            syncId = tr.trackerId.toInt(),
                            libraryId = tr.libraryId ?: 0L,
                            mediaId = tr.remoteId,
                            trackingUrl = tr.remoteUrl,
                            title = tr.title,
                            lastEpisodeSeen = tr.progress.toFloat(),
                            totalEpisodes = tr.totalCount.toInt(),
                            score = tr.score.toFloat(),
                            status = tr.status.toInt(),
                            startedReadingDate = tr.startDate,
                            finishedReadingDate = tr.finishDate,
                            private = tr.isPrivate,
                        )
                    },
                    history = hist.mapNotNull { h ->
                        val url = epUrlById[h.itemId] ?: return@mapNotNull null
                        BackupHistoryItem(url = url, lastRead = h.lastReadAt)
                    },
                )
            },
            backupManga = mangaList.map { manga ->
                val chs = if (options.episodesAndChapters || options.history) {
                    sqlDelight.getChaptersByMangaId(manga.id)
                } else {
                    emptyList()
                }
                val tracks = if (options.tracking) {
                    sqlDelight.getTracksByEntryId(MediaType.MANGA, manga.id)
                } else {
                    emptyList()
                }
                val hist = historyByEntry[MediaType.MANGA to manga.id].orEmpty()
                val chUrlById = chs.associate { it.id to it.remote_url }
                BackupMangaItem(
                    source = manga.sourceId,
                    url = manga.url,
                    title = manga.title,
                    artist = manga.artist,
                    author = manga.author,
                    description = manga.description,
                    genre = manga.genres,
                    status = manga.status,
                    thumbnailUrl = manga.thumbnailUrl,
                    dateAdded = manga.dateAdded,
                    lastModifiedAt = manga.lastModifiedAt,
                    favorite = manga.favorite,
                    viewer_flags = mangaViewerFlags[manga.id]?.takeIf { it != 0 },
                    updateStrategy = mangaUpdateStrategies[manga.id] ?: 0,
                    initialized = manga.initialized,
                    notes = manga.notes,
                    categories = if (options.categories) {
                        manga.categoryIds.mapNotNull {
                            mangaCatOrderById[it]
                        }
                    } else {
                        emptyList()
                    },
                    chapters = if (options.episodesAndChapters) {
                        chs.map { ch ->
                            BackupChapterItem(
                                url = ch.remote_url,
                                name = ch.remote_name,
                                scanlator = ch.remote_scanlator,
                                read = ch.user_read,
                                bookmark = ch.user_bookmark,
                                lastPageRead = ch.user_last_page_read,
                                chapterNumber = ch.remote_chapter_number.toFloat(),
                                dateFetch = ch.state_date_fetch,
                                dateUpload = ch.remote_date_upload,
                                dateUploadOverride = ch.user_date_upload_override,
                                sourceOrder = ch.remote_order,
                            )
                        }
                    } else {
                        emptyList()
                    },
                    tracking = tracks.map { tr ->
                        BackupMangaTrackItem(
                            syncId = tr.trackerId.toInt(),
                            libraryId = tr.libraryId ?: 0L,
                            mediaId = tr.remoteId,
                            trackingUrl = tr.remoteUrl,
                            title = tr.title,
                            lastChapterRead = tr.progress.toFloat(),
                            totalChapters = tr.totalCount.toInt(),
                            score = tr.score.toFloat(),
                            status = tr.status.toInt(),
                            startedReadingDate = tr.startDate,
                            finishedReadingDate = tr.finishDate,
                            private = tr.isPrivate,
                        )
                    },
                    history = hist.mapNotNull { h ->
                        val url = chUrlById[h.itemId] ?: return@mapNotNull null
                        BackupHistoryItem(url = url, lastRead = h.lastReadAt)
                    },
                )
            },
        )

        targetFile.parentFile?.mkdirs()
        val encoded = protoBuf.encodeToByteArray(payload)
        GZIPOutputStream(targetFile.outputStream()).use { out ->
            out.write(encoded)
        }
        return BackupExportSummary(
            animeExported = animeList.size,
            mangaExported = mangaList.size,
            categoriesExported = animeCategories.size + mangaCategories.size,
            outputFile = targetFile,
            reposExported = animeRepos.size + mangaRepos.size,
            customButtonsExported = customButtons.size,
            settingsExported = exportedPreferences.isNotEmpty(),
            sourcePreferencesExported = exportedSourcePrefs.size,
        )
    }

    private fun collectSourcePreferences(extensionPrefsDir: File): List<BackupSourcePreferencesItem> {
        if (!extensionPrefsDir.isDirectory) return emptyList()
        val files = extensionPrefsDir.listFiles { file ->
            file.isFile &&
                file.name.startsWith("source_") &&
                (file.extension.equals("json", ignoreCase = true) || file.extension.equals("xml", ignoreCase = true))
        }?.sortedBy { it.name }.orEmpty()

        return files.mapNotNull { file ->
            runCatching {
                val raw = file.readText(Charsets.UTF_8)
                val prefs = if (file.extension.equals("json", ignoreCase = true)) {
                    runCatching {
                        val obj = JSONObject(raw)
                        buildList {
                            val keys = obj.keys()
                            while (keys.hasNext()) {
                                val k = keys.next()
                                add(BackupPreferenceItem(key = k, value = obj.opt(k)?.toString().orEmpty()))
                            }
                        }
                    }.getOrElse {
                        listOf(BackupPreferenceItem(key = RAW_SOURCE_PREF_KEY, value = raw))
                    }
                } else {
                    listOf(BackupPreferenceItem(key = RAW_SOURCE_PREF_KEY, value = raw))
                }
                BackupSourcePreferencesItem(sourceKey = file.name, prefs = prefs)
            }.getOrNull()
        }
    }

    private fun restoreSourcePreferences(
        items: List<BackupSourcePreferencesItem>,
        extensionPrefsDir: File,
    ): Int {
        extensionPrefsDir.mkdirs()
        var restored = 0
        items.forEach { item ->
            val key = item.sourceKey.trim()
            if (key.isEmpty() || key.contains("..") || key.contains('/') || key.contains('\\')) return@forEach
            val targetName = when {
                key.endsWith(".json", ignoreCase = true) || key.endsWith(".xml", ignoreCase = true) -> key
                else -> "$key.json"
            }
            val targetFile = File(extensionPrefsDir, targetName)
            runCatching {
                val rawPref = item.prefs.singleOrNull { it.key == RAW_SOURCE_PREF_KEY }
                if (rawPref != null) {
                    targetFile.writeText(rawPref.value, Charsets.UTF_8)
                } else {
                    val obj = JSONObject()
                    item.prefs.forEach { pref ->
                        if (pref.key.isNotBlank()) obj.put(pref.key, pref.value)
                    }
                    targetFile.writeText(obj.toString(2), Charsets.UTF_8)
                }
                restored++
            }
        }
        return restored
    }
}
