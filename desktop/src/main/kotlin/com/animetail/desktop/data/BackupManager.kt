package com.animetail.desktop.data

import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.core.SettingsStore
import eu.kanade.tachiyomi.animesource.model.AnimeUpdateStrategy
import eu.kanade.tachiyomi.animesource.model.FetchType
import eu.kanade.tachiyomi.data.backup.models.Backup
import eu.kanade.tachiyomi.data.backup.models.BackupAnime
import eu.kanade.tachiyomi.data.backup.models.BackupAnimeHistory
import eu.kanade.tachiyomi.data.backup.models.BackupAnimeSource
import eu.kanade.tachiyomi.data.backup.models.BackupAnimeTracking
import eu.kanade.tachiyomi.data.backup.models.BackupCategory
import eu.kanade.tachiyomi.data.backup.models.BackupChapter
import eu.kanade.tachiyomi.data.backup.models.BackupCustomButtons
import eu.kanade.tachiyomi.data.backup.models.BackupEpisode
import eu.kanade.tachiyomi.data.backup.models.BackupExtension
import eu.kanade.tachiyomi.data.backup.models.BackupExtensionStore
import eu.kanade.tachiyomi.data.backup.models.BackupHistory
import eu.kanade.tachiyomi.data.backup.models.BackupManga
import eu.kanade.tachiyomi.data.backup.models.BackupPreference
import eu.kanade.tachiyomi.data.backup.models.BackupSource
import eu.kanade.tachiyomi.data.backup.models.BackupSourcePreferences
import eu.kanade.tachiyomi.data.backup.models.BackupTracking
import eu.kanade.tachiyomi.data.backup.models.BooleanPreferenceValue
import eu.kanade.tachiyomi.data.backup.models.FloatPreferenceValue
import eu.kanade.tachiyomi.data.backup.models.IntPreferenceValue
import eu.kanade.tachiyomi.data.backup.models.LegacyBackup
import eu.kanade.tachiyomi.data.backup.models.LongPreferenceValue
import eu.kanade.tachiyomi.data.backup.models.PreferenceValue
import eu.kanade.tachiyomi.data.backup.models.StringPreferenceValue
import eu.kanade.tachiyomi.data.backup.models.StringSetPreferenceValue
import eu.kanade.tachiyomi.source.model.UpdateStrategy
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.decodeFromByteArray
import kotlinx.serialization.encodeToByteArray
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.protobuf.ProtoBuf
import kotlinx.serialization.protobuf.ProtoNumber
import org.json.JSONArray
import org.json.JSONObject
import tachiyomi.core.common.preference.Preference
import java.io.ByteArrayInputStream
import java.io.File
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import eu.kanade.tachiyomi.data.backup.create.BackupOptions as AndroidBackupOptions
import eu.kanade.tachiyomi.data.backup.restore.RestoreOptions as AndroidRestoreOptions

/**
 * Desktop-compatible wrapper matching Android's 12-field [AndroidBackupOptions] defaults 1:1,
 * while preserving named parameter compatibility (`episodesAndChapters`, `extensionRepos`,
 * `customButtons`, `sourcePreferences`) for legacy call sites.
 */
data class BackupOptions(
    val libraryEntries: Boolean = true,
    val categories: Boolean = true,
    val chapters: Boolean = true,
    val tracking: Boolean = true,
    val history: Boolean = true,
    val readEntries: Boolean = true,
    val appSettings: Boolean = true,
    val extensionStores: Boolean = true,
    val customButton: Boolean = true,
    val sourceSettings: Boolean = true,
    val privateSettings: Boolean = false,
    val extensions: Boolean = false,
    val episodesAndChapters: Boolean = chapters,
    val extensionRepos: Boolean = extensionStores,
    val customButtons: Boolean = customButton,
    val sourcePreferences: Boolean = sourceSettings,
) {
    fun toAndroid(): AndroidBackupOptions = AndroidBackupOptions(
        libraryEntries = libraryEntries,
        categories = categories,
        chapters = episodesAndChapters,
        tracking = tracking,
        history = history,
        readEntries = readEntries,
        appSettings = appSettings,
        extensionStores = extensionRepos,
        customButton = customButtons,
        sourceSettings = sourcePreferences,
        privateSettings = privateSettings,
        extensions = extensions,
    )

    fun asBooleanArray(): BooleanArray = toAndroid().asBooleanArray()

    fun canCreate(): Boolean = toAndroid().canCreate()

    companion object {
        fun fromAndroid(android: AndroidBackupOptions): BackupOptions = BackupOptions(
            libraryEntries = android.libraryEntries,
            categories = android.categories,
            chapters = android.chapters,
            tracking = android.tracking,
            history = android.history,
            readEntries = android.readEntries,
            appSettings = android.appSettings,
            extensionStores = android.extensionStores,
            customButton = android.customButton,
            sourceSettings = android.sourceSettings,
            privateSettings = android.privateSettings,
            extensions = android.extensions,
        )
    }
}

/**
 * Desktop-compatible wrapper matching Android's 7-field [AndroidRestoreOptions] defaults 1:1,
 * while preserving granular named parameter compatibility (`episodesAndChapters`, `tracking`,
 * `history`, `extensionRepos`, `sourcePreferences`) for legacy call sites.
 */
data class RestoreOptions(
    val libraryEntries: Boolean = true,
    val categories: Boolean = true,
    val appSettings: Boolean = true,
    val extensionStores: Boolean = true,
    val customButtons: Boolean = true,
    val sourceSettings: Boolean = true,
    val extensions: Boolean = false,
    val episodesAndChapters: Boolean = libraryEntries,
    val tracking: Boolean = libraryEntries,
    val history: Boolean = libraryEntries,
    val extensionRepos: Boolean = extensionStores,
    val sourcePreferences: Boolean = sourceSettings,
) {
    fun toAndroid(): AndroidRestoreOptions = AndroidRestoreOptions(
        libraryEntries = libraryEntries,
        categories = categories,
        appSettings = appSettings,
        extensionStores = extensionRepos,
        customButtons = customButtons,
        sourceSettings = sourcePreferences,
        extensions = extensions,
    )

    fun asBooleanArray(): BooleanArray = toAndroid().asBooleanArray()

    fun canRestore(): Boolean = toAndroid().canRestore()

    companion object {
        fun fromAndroid(android: AndroidRestoreOptions): RestoreOptions = RestoreOptions(
            libraryEntries = android.libraryEntries,
            categories = android.categories,
            appSettings = android.appSettings,
            extensionStores = android.extensionStores,
            customButtons = android.customButtons,
            sourceSettings = android.sourceSettings,
            extensions = android.extensions,
        )
    }
}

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
    val extensionsImported: Int = 0,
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
    val extensionsExported: Int = 0,
)

/**
 * Fallback wire models solely for decoding pre-migration desktop `.tachibk` files that wrote
 * field 2 of `BackupPreference` as a plain UTF-8 string instead of Android's sealed
 * [PreferenceValue] message. New exports ALWAYS write Android's exact [Backup] schema.
 */
@Serializable
private data class LegacyDesktopStringPreference(
    @ProtoNumber(1) val key: String = "",
    @ProtoNumber(2) val value: String = "",
)

@Serializable
private data class LegacyDesktopStringSourcePreferences(
    @ProtoNumber(1) val sourceKey: String = "",
    @ProtoNumber(2) val prefs: List<LegacyDesktopStringPreference> = emptyList(),
)

@Serializable
private data class LegacyDesktopStringBackup(
    @ProtoNumber(1) val backupManga: List<BackupManga> = emptyList(),
    @ProtoNumber(2) val backupCategories: List<BackupCategory> = emptyList(),
    @ProtoNumber(101) val backupSources: List<BackupSource> = emptyList(),
    @ProtoNumber(104) val backupPreferences: List<LegacyDesktopStringPreference> = emptyList(),
    @ProtoNumber(105) val backupSourcePreferences: List<LegacyDesktopStringSourcePreferences> = emptyList(),
    @ProtoNumber(106) val backupMangaExtensionStore: List<BackupExtensionStore> = emptyList(),
    @ProtoNumber(500) val isLegacy: Boolean = true,
    @ProtoNumber(501) val backupAnime: List<BackupAnime> = emptyList(),
    @ProtoNumber(502) val backupAnimeCategories: List<BackupCategory> = emptyList(),
    @ProtoNumber(503) val backupAnimeSources: List<BackupAnimeSource> = emptyList(),
    @ProtoNumber(504) val backupExtensions: List<BackupExtension> = emptyList(),
    @ProtoNumber(505) val backupAnimeExtensionStore: List<BackupExtensionStore> = emptyList(),
    @ProtoNumber(506) val backupCustomButton: List<BackupCustomButtons> = emptyList(),
) {
    fun toAndroidBackup(): Backup = Backup(
        backupManga = backupManga,
        backupCategories = backupCategories,
        backupSources = backupSources,
        backupPreferences = backupPreferences.map { BackupPreference(it.key, StringPreferenceValue(it.value)) },
        backupSourcePreferences = backupSourcePreferences.map { sp ->
            BackupSourcePreferences(
                sourceKey = sp.sourceKey,
                prefs = sp.prefs.map { BackupPreference(it.key, StringPreferenceValue(it.value)) },
            )
        },
        backupMangaExtensionStore = backupMangaExtensionStore,
        isLegacy = isLegacy,
        backupAnime = backupAnime,
        backupAnimeCategories = backupAnimeCategories,
        backupAnimeSources = backupAnimeSources,
        backupExtensions = backupExtensions,
        backupAnimeExtensionStore = backupAnimeExtensionStore,
        backupCustomButton = backupCustomButton,
    )
}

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

    /**
     * Decodes a `.tachibk` / `.proto.gz` payload directly into Android's original [Backup] model,
     * supporting modern Android backups, legacy Aniyomi/Mihon backups (`isLegacy == true`), and
     * pre-migration desktop backups that wrote plain-string field 2 preferences.
     */
    fun decodeBackupBytes(rawBytes: ByteArray): Backup {
        val unzipped = if (rawBytes.size >= 2 && rawBytes[0] == 0x1f.toByte() && rawBytes[1] == 0x8b.toByte()) {
            GZIPInputStream(ByteArrayInputStream(rawBytes)).use { it.readBytes() }
        } else {
            rawBytes
        }
        return try {
            val modern = protoBuf.decodeFromByteArray<Backup>(unzipped)
            if (modern.isLegacy) {
                protoBuf.decodeFromByteArray<LegacyBackup>(unzipped).toBackup()
            } else {
                modern
            }
        } catch (primaryError: Exception) {
            if (primaryError !is SerializationException && primaryError !is IllegalArgumentException) {
                throw primaryError
            }
            runCatching {
                protoBuf.decodeFromByteArray<LegacyDesktopStringBackup>(unzipped).toAndroidBackup()
            }.getOrElse {
                throw primaryError
            }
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
            hasAppSettings = payload.backupPreferences.isNotEmpty(),
            sourcePreferencesCount = payload.backupSourcePreferences.size,
            extensionsCount = payload.backupExtensions.size,
        )
    }

    /**
     * Canonical Android 1:1 restore overload accepting [AndroidRestoreOptions] (7 flags).
     */
    fun importBackup(
        file: File,
        sqlDelight: AndroidSqlDelightStore,
        extrasStore: DesktopExtrasStore? = null,
        options: AndroidRestoreOptions,
        settingsStore: SettingsStore? = null,
        extensionPrefsDir: File? = null,
        extensionsDir: File? = null,
    ): BackupImportSummary = importBackup(
        file = file,
        sqlDelight = sqlDelight,
        extrasStore = extrasStore,
        options = RestoreOptions.fromAndroid(options),
        settingsStore = settingsStore,
        extensionPrefsDir = extensionPrefsDir,
        extensionsDir = extensionsDir,
    )

    fun importBackup(
        file: File,
        sqlDelight: AndroidSqlDelightStore,
        extrasStore: DesktopExtrasStore? = null,
        options: RestoreOptions = RestoreOptions(),
        settingsStore: SettingsStore? = null,
        extensionPrefsDir: File? = null,
        extensionsDir: File? = null,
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
                val mappedFetchType = if (backupAnime.fetchType == FetchType.Seasons) "SEASONS" else "EPISODES"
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
                if (backupAnime.viewer_flags != 0 || backupAnime.updateStrategy != AnimeUpdateStrategy.ALWAYS_UPDATE) {
                    sqlDelight.updateAnimeRowById(
                        animeId = entryId,
                        viewerFlags = backupAnime.viewer_flags.takeIf { it != 0 }?.toLong(),
                        updateStrategy = backupAnime.updateStrategy.takeIf { it != AnimeUpdateStrategy.ALWAYS_UPDATE },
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
                    @Suppress("DEPRECATION")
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
                                startDate = tr.startedWatchingDate,
                                finishDate = tr.finishedWatchingDate,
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
                if (backupManga.updateStrategy != UpdateStrategy.ALWAYS_UPDATE) {
                    sqlDelight.updateEntryUpdateStrategy(
                        MediaType.MANGA,
                        backupManga.source,
                        backupManga.url,
                        backupManga.updateStrategy.ordinal,
                    )
                }
                if (backupManga.excludedScanlators.isNotEmpty()) {
                    sqlDelight.setExcludedScanlators(entryId, backupManga.excludedScanlators.toSet())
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
                    @Suppress("DEPRECATION")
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
                            sqlDelight.upsertMangaHistoryByChapterId(ch.id, hist.lastRead, hist.readDuration)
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
            val rawPref = payload.backupPreferences
                .firstOrNull { it.key == DESKTOP_APP_SETTINGS_KEY }
                ?.value
            val raw = (rawPref as? StringPreferenceValue)?.value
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

        var extensionsImported = 0
        if (options.extensions && extensionsDir != null && payload.backupExtensions.isNotEmpty()) {
            extensionsDir.mkdirs()
            payload.backupExtensions.forEach { ext ->
                val pkg = ext.pkgName.trim()
                if (pkg.isNotEmpty() && !pkg.contains("..") && !pkg.contains('/') && !pkg.contains('\\') &&
                    ext.apk.isNotEmpty()
                ) {
                    runCatching {
                        File(extensionsDir, "$pkg.apk").writeBytes(ext.apk)
                        extensionsImported++
                    }
                }
            }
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
            extensionsImported = extensionsImported,
        )
    }

    /**
     * Canonical Android 1:1 export overload accepting [AndroidBackupOptions] (12 flags).
     */
    fun exportBackup(
        targetFile: File,
        sqlDelight: AndroidSqlDelightStore,
        extrasStore: DesktopExtrasStore? = null,
        options: AndroidBackupOptions,
        settingsStore: SettingsStore? = null,
        extensionPrefsDir: File? = null,
    ): BackupExportSummary = exportBackup(
        targetFile = targetFile,
        sqlDelight = sqlDelight,
        extrasStore = extrasStore,
        options = BackupOptions.fromAndroid(options),
        settingsStore = settingsStore,
        extensionPrefsDir = extensionPrefsDir,
    )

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
            val lib = sqlDelight.getLibraryEntries(MediaType.ANIME, extrasStore)
            if (options.readEntries) {
                val libIds = lib.mapTo(hashSetOf()) { it.id }
                val nonLibWatched = sqlDelight.getWatchedAnimeNotInLibrary()
                    .filter { it._id !in libIds }
                    .mapNotNull { sqlDelight.getEntryById(it._id, MediaType.ANIME, extrasStore) }
                lib + nonLibWatched
            } else {
                lib
            }
        } else {
            emptyList()
        }
        val mangaList = if (options.libraryEntries) {
            val lib = sqlDelight.getLibraryEntries(MediaType.MANGA, extrasStore)
            if (options.readEntries) {
                val libIds = lib.mapTo(hashSetOf()) { it.id }
                val nonLibRead = sqlDelight.getReadMangaNotInLibrary()
                    .filter { it.id !in libIds }
                    .mapNotNull { sqlDelight.getEntryById(it.id, MediaType.MANGA, extrasStore) }
                lib + nonLibRead
            } else {
                lib
            }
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
        val animeRowsById = sqlDelight.getAllAnimeRows().associateBy { it._id }
        val mangaRowsById = sqlDelight.getAllMangaRows().associateBy { it.id }

        val historyByEntry = if (options.history) {
            sqlDelight.getHistory(null, limit = 5000, extrasStore = extrasStore).groupBy { it.mediaType to it.entryId }
        } else {
            emptyMap()
        }

        val exportedPreferences = if (options.appSettings && settingsStore != null) {
            val sanitizedSettings = if (options.privateSettings) {
                settingsStore.current
            } else {
                scrubPrivateSettings(settingsStore.current)
            }
            listOf(
                BackupPreference(
                    key = DESKTOP_APP_SETTINGS_KEY,
                    value = StringPreferenceValue(settingsJson.encodeToString(sanitizedSettings)),
                ),
            )
        } else {
            emptyList()
        }

        val exportedSourcePrefs = if (options.sourcePreferences && extensionPrefsDir != null) {
            collectSourcePreferences(extensionPrefsDir, includePrivate = options.privateSettings)
        } else {
            emptyList()
        }

        val exportedExtensions = if (options.extensions && extrasStore != null) {
            extrasStore.getInstalledExtensions().mapNotNull { ext ->
                val apkFile = File(ext.apkPath)
                if (apkFile.isFile) {
                    runCatching { BackupExtension(pkgName = ext.pkgName, apk = apkFile.readBytes()) }.getOrNull()
                } else {
                    null
                }
            }
        } else {
            emptyList()
        }

        val payload = Backup(
            isLegacy = false,
            backupPreferences = exportedPreferences,
            backupSourcePreferences = exportedSourcePrefs,
            backupExtensions = exportedExtensions,
            backupAnimeCategories = animeCategories.map {
                BackupCategory(name = it.name, order = it.order, id = it.id, flags = it.flags)
            },
            backupCategories = mangaCategories.map {
                BackupCategory(name = it.name, order = it.order, id = it.id, flags = it.flags)
            },
            backupAnimeExtensionStore = animeRepos.map {
                BackupExtensionStore(
                    indexUrl = it.indexUrl,
                    name = it.name,
                    badgeLabel = null,
                    signingKey = "",
                    contactWebsite = it.baseUrl,
                    contactDiscord = null,
                    isLegacy = true,
                )
            },
            backupMangaExtensionStore = mangaRepos.map {
                BackupExtensionStore(
                    indexUrl = it.indexUrl,
                    name = it.name,
                    badgeLabel = null,
                    signingKey = "",
                    contactWebsite = it.baseUrl,
                    contactDiscord = null,
                    isLegacy = true,
                )
            },
            backupCustomButton = customButtons.map {
                BackupCustomButtons(
                    name = it.name,
                    isFavorite = it.isFavorite,
                    sortIndex = it.sortIndex,
                    content = it.content,
                    longPressContent = it.longPressContent,
                    onStartup = it.onStartup,
                )
            },
            backupAnime = animeList.map { anime ->
                val row = animeRowsById[anime.id]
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
                BackupAnime(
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
                    viewer_flags = row?.viewer?.toInt() ?: 0,
                    updateStrategy = row?.update_strategy ?: AnimeUpdateStrategy.ALWAYS_UPDATE,
                    notes = anime.notes,
                    parentId = anime.parentId,
                    id = anime.id,
                    seasonNumber = anime.seasonNumber,
                    fetchType = if (anime.fetchType.equals("SEASONS", ignoreCase = true)) {
                        FetchType.Seasons
                    } else {
                        FetchType.Episodes
                    },
                    audioLanguage = anime.audioLanguage,
                    categories = if (options.categories) {
                        anime.categoryIds.mapNotNull { animeCatOrderById[it] }
                    } else {
                        emptyList()
                    },
                    episodes = if (options.episodesAndChapters) {
                        eps.map { ep ->
                            BackupEpisode(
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
                        BackupAnimeTracking(
                            syncId = tr.trackerId.toInt(),
                            libraryId = tr.libraryId ?: 0L,
                            mediaId = tr.remoteId,
                            trackingUrl = tr.remoteUrl,
                            title = tr.title,
                            lastEpisodeSeen = tr.progress.toFloat(),
                            totalEpisodes = tr.totalCount.toInt(),
                            score = tr.score.toFloat(),
                            status = tr.status.toInt(),
                            startedWatchingDate = tr.startDate,
                            finishedWatchingDate = tr.finishDate,
                            private = tr.isPrivate,
                        )
                    },
                    history = hist.mapNotNull { h ->
                        val url = epUrlById[h.itemId] ?: return@mapNotNull null
                        BackupAnimeHistory(url = url, lastRead = h.lastReadAt)
                    },
                )
            },
            backupManga = mangaList.map { manga ->
                val row = mangaRowsById[manga.id]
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
                val excludedScanlators = sqlDelight.getExcludedScanlators(manga.id).sorted()
                BackupManga(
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
                    viewer_flags = row?.user_reader_flags?.toInt()?.takeIf { it != 0 },
                    updateStrategy = row?.remote_update_strategy ?: UpdateStrategy.ALWAYS_UPDATE,
                    excludedScanlators = excludedScanlators,
                    initialized = manga.initialized,
                    notes = manga.notes,
                    categories = if (options.categories) {
                        manga.categoryIds.mapNotNull { mangaCatOrderById[it] }
                    } else {
                        emptyList()
                    },
                    chapters = if (options.episodesAndChapters) {
                        chs.map { ch ->
                            BackupChapter(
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
                        BackupTracking(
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
                        BackupHistory(url = url, lastRead = h.lastReadAt)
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
            extensionsExported = exportedExtensions.size,
        )
    }

    private fun scrubPrivateSettings(settings: AppSettings): AppSettings = settings.copy(
        playerExtra = settings.playerExtra.copy(
            torrentServerPassword = "",
        ),
        appExtra = settings.appExtra.copy(
            tmdbApiKey = "",
            appLockPinHash = "",
            syncYomiApiKey = "",
            googleDriveToken = "",
            discordAccounts = emptyList(),
            anilistToken = "",
            malAccessToken = "",
            malRefreshToken = "",
            kitsuToken = "",
            shikimoriToken = "",
            bangumiToken = "",
            mangaUpdatesToken = "",
            simklToken = "",
            traktToken = "",
            hikkaToken = "",
            comickToken = "",
            mangaBakaToken = "",
            komgaPassword = "",
            kavitaApiKey = "",
            suwayomiPassword = "",
            jellyfinApiKey = "",
        ),
    )

    private fun toPreferenceValue(raw: Any?): PreferenceValue = when (raw) {
        is Boolean -> BooleanPreferenceValue(raw)

        is Int -> IntPreferenceValue(raw)

        is Long -> LongPreferenceValue(raw)

        is Float -> FloatPreferenceValue(raw)

        is Double -> FloatPreferenceValue(raw.toFloat())

        is JSONArray -> {
            val set = buildSet {
                for (i in 0 until raw.length()) {
                    add(raw.optString(i))
                }
            }
            StringSetPreferenceValue(set)
        }

        else -> StringPreferenceValue(raw?.toString().orEmpty())
    }

    private fun fromPreferenceValue(value: PreferenceValue): Any = when (value) {
        is IntPreferenceValue -> value.value
        is LongPreferenceValue -> value.value
        is FloatPreferenceValue -> value.value
        is StringPreferenceValue -> value.value
        is BooleanPreferenceValue -> value.value
        is StringSetPreferenceValue -> JSONArray(value.value.toList())
    }

    private fun collectSourcePreferences(
        extensionPrefsDir: File,
        includePrivate: Boolean,
    ): List<BackupSourcePreferences> {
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
                                if (!includePrivate && Preference.isPrivate(k)) continue
                                add(BackupPreference(key = k, value = toPreferenceValue(obj.opt(k))))
                            }
                        }
                    }.getOrElse {
                        listOf(BackupPreference(key = RAW_SOURCE_PREF_KEY, value = StringPreferenceValue(raw)))
                    }
                } else {
                    listOf(BackupPreference(key = RAW_SOURCE_PREF_KEY, value = StringPreferenceValue(raw)))
                }
                if (prefs.isEmpty()) null else BackupSourcePreferences(sourceKey = file.name, prefs = prefs)
            }.getOrNull()
        }
    }

    private fun restoreSourcePreferences(
        items: List<BackupSourcePreferences>,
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
                if (rawPref != null && rawPref.value is StringPreferenceValue) {
                    targetFile.writeText((rawPref.value as StringPreferenceValue).value, Charsets.UTF_8)
                } else {
                    val obj = JSONObject()
                    item.prefs.forEach { pref ->
                        if (pref.key.isNotBlank()) obj.put(pref.key, fromPreferenceValue(pref.value))
                    }
                    targetFile.writeText(obj.toString(2), Charsets.UTF_8)
                }
                restored++
            }
        }
        return restored
    }
}
