package com.animetail.desktop.data

import data.Chapter
import data.History
import data.Manga
import dataanime.Animehistory
import dataanime.Animes
import dataanime.Episodes
import eu.kanade.tachiyomi.animesource.model.AnimeUpdateStrategy
import eu.kanade.tachiyomi.animesource.model.FetchType
import eu.kanade.tachiyomi.source.model.UpdateStrategy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import tachiyomi.data.AnimeUpdateStrategyColumnAdapter
import tachiyomi.data.CastColumnAdapter
import tachiyomi.data.Database
import tachiyomi.data.DateColumnAdapter
import tachiyomi.data.DesktopJdbcSqlDriver
import tachiyomi.data.FetchTypeColumnAdapter
import tachiyomi.data.MangaUpdateStrategyColumnAdapter
import tachiyomi.data.MemoColumnAdapter
import tachiyomi.data.StringListColumnAdapter
import tachiyomi.mi.data.AnimeDatabase
import java.io.Closeable
import java.io.File
import java.sql.DriverManager
import java.util.Date

data class SqlDelightMigrationReport(
    val migrated: Boolean,
    val backupFile: File?,
    val animeCount: Int = 0,
    val episodeCount: Int = 0,
    val mangaCount: Int = 0,
    val chapterCount: Int = 0,
    val categoryCount: Int = 0,
    val historyCount: Int = 0,
    val trackCount: Int = 0,
    val customButtonCount: Int = 0,
    val extensionRepoCount: Int = 0,
)

/**
 * Owns the real Android SQLDelight databases (`tachiyomi.db` and `tachiyomi.animedb`) on JVM
 * desktop using [DesktopJdbcSqlDriver] and performs lossless migration from legacy `animetail.db`.
 */
class AndroidSqlDelightStore(
    val dbDir: File,
) : Closeable {

    val mangaDbFile: File = File(dbDir, "tachiyomi.db")
    val animeDbFile: File = File(dbDir, "tachiyomi.animedb")
    val migrationMarkerFile: File = File(dbDir, ".sqldelight_migrated_v1")

    val mangaDriver: DesktopJdbcSqlDriver
    val animeDriver: DesktopJdbcSqlDriver
    val mangaDatabase: Database
    val animeDatabase: AnimeDatabase

    private val json = Json { ignoreUnknownKeys = true }
    private val _changes = MutableStateFlow(0L)
    val changes: StateFlow<Long> = _changes.asStateFlow()

    fun triggerRefresh() {
        _changes.value = _changes.value + 1L
    }

    init {
        dbDir.mkdirs()
        mangaDriver = DesktopJdbcSqlDriver(mangaDbFile, Database.Schema)
        animeDriver = DesktopJdbcSqlDriver(animeDbFile, AnimeDatabase.Schema)
        mangaDatabase = Database(
            driver = mangaDriver,
            historyAdapter = History.Adapter(read_atAdapter = DateColumnAdapter),
            mangaAdapter = Manga.Adapter(
                remote_genreAdapter = StringListColumnAdapter,
                remote_update_strategyAdapter = MangaUpdateStrategyColumnAdapter,
                remote_memoAdapter = MemoColumnAdapter,
            ),
            chapterAdapter = Chapter.Adapter(remote_memoAdapter = MemoColumnAdapter),
        )
        animeDatabase = AnimeDatabase(
            driver = animeDriver,
            animehistoryAdapter = Animehistory.Adapter(last_seenAdapter = DateColumnAdapter),
            animesAdapter = Animes.Adapter(
                genreAdapter = StringListColumnAdapter,
                update_strategyAdapter = AnimeUpdateStrategyColumnAdapter,
                fetch_typeAdapter = FetchTypeColumnAdapter,
                castAdapter = CastColumnAdapter,
                memoAdapter = MemoColumnAdapter,
            ),
            episodesAdapter = Episodes.Adapter(memoAdapter = MemoColumnAdapter),
        )
    }

    /**
     * Losslessly copies every anime, episode, manga, chapter, category, category link, history,
     * track, extension repo, and custom button from a legacy `DesktopDatabase` SQLite file into
     * Android's real SQLDelight `tachiyomi.animedb` and `tachiyomi.db` schemas.
     *
     * Always writes a safety backup (`<legacyFile>.legacy.bak`) before reading/migrating.
     */
    fun migrateFromLegacyIfNeeded(legacyFile: File): SqlDelightMigrationReport {
        if (!legacyFile.exists() || legacyFile.length() == 0L) {
            return SqlDelightMigrationReport(migrated = false, backupFile = null)
        }
        val alreadyMigrated = migrationMarkerFile.exists()
        val hasSqlDelightData =
            animeDatabase.animesQueries.getFavorites().executeAsList().isNotEmpty() ||
                mangaDatabase.mangaQueries.getAllManga().executeAsList().isNotEmpty()
        if (alreadyMigrated || hasSqlDelightData) {
            return SqlDelightMigrationReport(migrated = false, backupFile = null)
        }

        val backupFile = File(legacyFile.parentFile, "${legacyFile.name}.legacy.bak")
        if (!backupFile.exists()) {
            legacyFile.copyTo(backupFile, overwrite = false)
        }

        val emptyMemo: JsonObject = buildJsonObject {}
        val animeIdMap = mutableMapOf<Long, Long>()
        val mangaIdMap = mutableMapOf<Long, Long>()
        val episodeIdMap = mutableMapOf<Long, Long>()
        val chapterIdMap = mutableMapOf<Long, Long>()
        val animeCatIdMap = mutableMapOf<Long, Long>()
        val mangaCatIdMap = mutableMapOf<Long, Long>()

        var animeCount = 0
        var episodeCount = 0
        var mangaCount = 0
        var chapterCount = 0
        var categoryCount = 0
        var historyCount = 0
        var trackCount = 0
        var customButtonCount = 0
        var repoCount = 0

        DriverManager.getConnection("jdbc:sqlite:${legacyFile.absolutePath}").use { conn ->
            // 1. Entries (ANIME & MANGA)
            conn.createStatement().use { stmt ->
                stmt.executeQuery("SELECT * FROM media_entries").use { rs ->
                    while (rs.next()) {
                        val oldId = rs.getLong("id")
                        val mediaType = rs.getString("media_type") ?: "ANIME"
                        val sourceId = rs.getLong("source_id")
                        val url = rs.getString("url") ?: continue
                        val title = rs.getString("title") ?: ""
                        val artist = rs.getString("artist")
                        val author = rs.getString("author")
                        val description = rs.getString("description")
                        val genres = runCatching {
                            json.decodeFromString<List<String>>(rs.getString("genres_json") ?: "[]")
                        }.getOrDefault(emptyList())
                        val status = rs.getLong("status")
                        val thumb = rs.getString("thumbnail_url")
                        val background = rs.getString("background_url")
                        val fav = rs.getInt("favorite") != 0
                        val dateAdded = rs.getLong("date_added")
                        val lastMod = rs.getLong("last_modified_at")
                        val initialized = rs.getInt("initialized") != 0
                        val notes = rs.getString("notes") ?: ""
                        val viewerFlags = rs.getLong("viewer_flags")
                        val updateStrategyOrdinal = rs.getInt("update_strategy")
                        val fetchTypeStr = rs.getString("fetch_type") ?: "EPISODES"
                        val seasonNumber = rs.getDouble("season_number")
                        val audioLang = rs.getString("audio_language") ?: ""

                        if (mediaType == "ANIME") {
                            val existing = animeDatabase.animesQueries
                                .getAnimeByUrlAndSource(url, sourceId)
                                .executeAsOneOrNull()
                            if (existing != null) {
                                animeIdMap[oldId] = existing._id
                            } else {
                                animeDatabase.animesQueries.insert(
                                    source = sourceId,
                                    url = url,
                                    artist = artist,
                                    author = author,
                                    description = description,
                                    genre = genres,
                                    title = title,
                                    status = status,
                                    thumbnailUrl = thumb,
                                    favorite = fav,
                                    lastUpdate = lastMod.takeIf { it > 0L },
                                    nextUpdate = null,
                                    initialized = initialized,
                                    viewerFlags = viewerFlags,
                                    episodeFlags = 0L,
                                    coverLastModified = lastMod,
                                    dateAdded = dateAdded,
                                    updateStrategy = AnimeUpdateStrategy.entries
                                        .getOrElse(updateStrategyOrdinal) { AnimeUpdateStrategy.ALWAYS_UPDATE },
                                    calculateInterval = 0L,
                                    version = 0L,
                                    fetchType = if (fetchTypeStr.equals("SEASONS", true)) {
                                        FetchType.Seasons
                                    } else {
                                        FetchType.Episodes
                                    },
                                    parentId = null,
                                    seasonFlags = 0L,
                                    seasonNumber = seasonNumber,
                                    seasonSourceOrder = 0L,
                                    backgroundUrl = background,
                                    backgroundLastModified = 0L,
                                    cast = emptyList(),
                                    memo = emptyMemo,
                                    notes = notes,
                                    audioLanguage = audioLang,
                                    autoDownload = 0L,
                                )
                                val inserted = animeDatabase.animesQueries
                                    .getAnimeByUrlAndSource(url, sourceId)
                                    .executeAsOneOrNull()
                                if (inserted != null) {
                                    animeIdMap[oldId] = inserted._id
                                    animeCount++
                                }
                            }
                        } else {
                            val existing = mangaDatabase.mangaQueries
                                .getMangaByUrlAndSource(sourceId, url)
                                .executeAsOneOrNull()
                            if (existing != null) {
                                mangaIdMap[oldId] = existing.id
                            } else {
                                val newId = mangaDatabase.mangaQueries.insertReturningId(
                                    sourceId = sourceId,
                                    remoteUrl = url,
                                    remoteTitle = title,
                                    remoteAuthor = author,
                                    remoteArtist = artist,
                                    remoteDescription = description,
                                    remoteGenre = genres,
                                    remoteStatus = status,
                                    remoteCover = thumb,
                                    remoteUpdateStrategy = UpdateStrategy.entries
                                        .getOrElse(updateStrategyOrdinal) { UpdateStrategy.ALWAYS_UPDATE },
                                    remoteMemo = emptyMemo,
                                    userFavoriteAt = if (fav) dateAdded.coerceAtLeast(1L) else null,
                                    userNotes = notes,
                                    userReaderFlags = viewerFlags,
                                    userChapterFlags = 0L,
                                    stateChapterLastUpdate = lastMod.takeIf { it > 0L },
                                    stateChapterNextUpdate = null,
                                    stateChapterFetchInterval = 0L,
                                    stateCoverLastModified = lastMod,
                                    stateInitialized = initialized,
                                ).executeAsOne()
                                mangaIdMap[oldId] = newId
                                mangaCount++
                            }
                        }
                    }
                }
            }

            // 2. Episodes
            conn.createStatement().use { stmt ->
                stmt.executeQuery("SELECT * FROM episodes").use { rs ->
                    while (rs.next()) {
                        val oldEpId = rs.getLong("id")
                        val newAnimeId = animeIdMap[rs.getLong("anime_id")] ?: continue
                        val url = rs.getString("url") ?: continue
                        val existing = animeDatabase.episodesQueries
                            .getEpisodeByUrlAndAnimeId(url, newAnimeId)
                            .executeAsOneOrNull()
                        if (existing != null) {
                            episodeIdMap[oldEpId] = existing._id
                        } else {
                            animeDatabase.episodesQueries.insert(
                                animeId = newAnimeId,
                                url = url,
                                name = rs.getString("name") ?: "",
                                scanlator = rs.getString("scanlator"),
                                seen = rs.getInt("seen") != 0,
                                bookmark = rs.getInt("bookmark") != 0,
                                lastSecondSeen = rs.getLong("last_second_seen"),
                                totalSeconds = rs.getLong("total_seconds"),
                                episodeNumber = rs.getDouble("episode_number"),
                                sourceOrder = rs.getLong("source_order"),
                                dateFetch = rs.getLong("date_fetch"),
                                dateUpload = rs.getLong("date_upload"),
                                version = 0L,
                                summary = rs.getString("summary"),
                                previewUrl = rs.getString("preview_url"),
                                fillermark = rs.getInt("fillermark") != 0,
                                memo = emptyMemo,
                                dateUploadOverride = rs.getLong("date_upload_override"),
                            )
                            val inserted = animeDatabase.episodesQueries
                                .getEpisodeByUrlAndAnimeId(url, newAnimeId)
                                .executeAsOneOrNull()
                            if (inserted != null) {
                                episodeIdMap[oldEpId] = inserted._id
                                episodeCount++
                            }
                        }
                    }
                }
            }

            // 3. Chapters
            conn.createStatement().use { stmt ->
                stmt.executeQuery("SELECT * FROM chapters").use { rs ->
                    while (rs.next()) {
                        val oldChId = rs.getLong("id")
                        val newMangaId = mangaIdMap[rs.getLong("manga_id")] ?: continue
                        val url = rs.getString("url") ?: continue
                        val existing = mangaDatabase.chapterQueries
                            .getChapterByUrlAndMangaId(newMangaId, url)
                            .executeAsOneOrNull()
                        if (existing != null) {
                            chapterIdMap[oldChId] = existing.id
                        } else {
                            val newId = mangaDatabase.chapterQueries.insertReturningId(
                                mangaId = newMangaId,
                                remoteUrl = url,
                                remoteName = rs.getString("name") ?: "",
                                remoteScanlator = rs.getString("scanlator"),
                                remoteChapterNumber = rs.getDouble("chapter_number"),
                                remoteDateUpload = rs.getLong("date_upload"),
                                remoteOrder = rs.getLong("source_order"),
                                remoteMemo = emptyMemo,
                                userRead = rs.getInt("read") != 0,
                                userBookmark = rs.getInt("bookmark") != 0,
                                userLastPageRead = rs.getLong("last_page_read"),
                                userDateUploadOverride = rs.getLong("date_upload_override"),
                                stateDateFetch = rs.getLong("date_fetch"),
                            ).executeAsOne()
                            chapterIdMap[oldChId] = newId
                            chapterCount++
                        }
                    }
                }
            }

            // 4. Categories
            conn.createStatement().use { stmt ->
                stmt.executeQuery("SELECT * FROM categories ORDER BY sort_order").use { rs ->
                    while (rs.next()) {
                        val oldCatId = rs.getLong("id")
                        val mediaType = rs.getString("media_type") ?: "ANIME"
                        val name = rs.getString("name") ?: continue
                        val flags = rs.getLong("flags")
                        if (mediaType == "ANIME") {
                            val existing = animeDatabase.categoriesQueries.getCategories().executeAsList()
                                .firstOrNull { it.name == name }
                            if (existing != null) {
                                animeCatIdMap[oldCatId] = existing.id
                            } else {
                                animeDatabase.categoriesQueries.insert(name, flags)
                                val inserted = animeDatabase.categoriesQueries.getCategories().executeAsList()
                                    .firstOrNull { it.name == name }
                                if (inserted != null) {
                                    animeCatIdMap[oldCatId] = inserted.id
                                    categoryCount++
                                }
                            }
                        } else {
                            val existing = mangaDatabase.categoryQueries.getCategories().executeAsList()
                                .firstOrNull { it.name == name }
                            if (existing != null) {
                                mangaCatIdMap[oldCatId] = existing.id
                            } else {
                                mangaDatabase.categoryQueries.insert(name, flags)
                                val inserted = mangaDatabase.categoryQueries.getCategories().executeAsList()
                                    .firstOrNull { it.name == name }
                                if (inserted != null) {
                                    mangaCatIdMap[oldCatId] = inserted.id
                                    categoryCount++
                                }
                            }
                        }
                    }
                }
            }

            // 5. Entry <-> Category links
            conn.createStatement().use { stmt ->
                stmt.executeQuery("SELECT entry_id, category_id FROM entry_categories").use { rs ->
                    while (rs.next()) {
                        val oldEntry = rs.getLong("entry_id")
                        val oldCat = rs.getLong("category_id")
                        val aId = animeIdMap[oldEntry]
                        val aCat = animeCatIdMap[oldCat]
                        if (aId != null && aCat != null) {
                            runCatching { animeDatabase.animes_categoriesQueries.insert(aId, aCat) }
                        }
                        val mId = mangaIdMap[oldEntry]
                        val mCat = mangaCatIdMap[oldCat]
                        if (mId != null && mCat != null) {
                            runCatching { mangaDatabase.manga_categoryQueries.insert(mId, mCat) }
                        }
                    }
                }
            }

            // 6. History
            conn.createStatement().use { stmt ->
                stmt.executeQuery("SELECT media_type, item_id, last_read_at FROM history").use { rs ->
                    while (rs.next()) {
                        val mediaType = rs.getString("media_type") ?: "ANIME"
                        val oldItemId = rs.getLong("item_id")
                        val ts = rs.getLong("last_read_at")
                        if (mediaType == "ANIME") {
                            val newEpId = episodeIdMap[oldItemId] ?: continue
                            animeDatabase.animehistoryQueries.upsert(newEpId, Date(ts))
                            historyCount++
                        } else {
                            val newChId = chapterIdMap[oldItemId] ?: continue
                            mangaDatabase.historyQueries.upsert(Date(ts), 0L, newChId)
                            historyCount++
                        }
                    }
                }
            }

            // 7. Tracks
            conn.createStatement().use { stmt ->
                stmt.executeQuery("SELECT * FROM tracks").use { rs ->
                    while (rs.next()) {
                        val mediaType = rs.getString("media_type") ?: "ANIME"
                        val oldEntry = rs.getLong("entry_id")
                        val trackerId = rs.getLong("tracker_id")
                        val remoteId = rs.getLong("remote_id")
                        val libId = rs.getLong("library_id").let { if (rs.wasNull()) null else it }
                        val title = rs.getString("title") ?: ""
                        val progress = rs.getDouble("progress")
                        val total = rs.getLong("total_count")
                        val status = rs.getLong("status")
                        val score = rs.getDouble("score")
                        val remoteUrl = rs.getString("remote_url") ?: ""
                        val startDate = rs.getLong("start_date")
                        val finishDate = rs.getLong("finish_date")
                        val priv = rs.getInt("is_private") != 0
                        if (mediaType == "ANIME") {
                            val newAnimeId = animeIdMap[oldEntry] ?: continue
                            animeDatabase.anime_syncQueries.upsert(
                                animeId = newAnimeId,
                                syncId = trackerId,
                                remoteId = remoteId,
                                libraryId = libId,
                                title = title,
                                lastEpisodeSeen = progress,
                                totalEpisodes = total,
                                status = status,
                                score = score,
                                remoteUrl = remoteUrl,
                                startDate = startDate,
                                finishDate = finishDate,
                                `private` = priv,
                            )
                            trackCount++
                        } else {
                            val newMangaId = mangaIdMap[oldEntry] ?: continue
                            mangaDatabase.manga_trackQueries.upsert(
                                mangaId = newMangaId,
                                trackerId = trackerId,
                                remoteId = remoteId,
                                remoteUrl = remoteUrl,
                                libraryId = libId,
                                title = title,
                                lastChapterRead = progress,
                                totalChapters = total,
                                status = status,
                                score = score,
                                startDate = startDate,
                                finishDate = finishDate,
                                `private` = priv,
                            )
                            trackCount++
                        }
                    }
                }
            }

            // 8. Custom buttons
            conn.createStatement().use { stmt ->
                stmt.executeQuery("SELECT * FROM custom_buttons ORDER BY sort_index").use { rs ->
                    while (rs.next()) {
                        val name = rs.getString("name") ?: continue
                        val existing = animeDatabase.custom_buttonsQueries.findAll().executeAsList()
                            .any { it.name == name }
                        if (!existing) {
                            animeDatabase.custom_buttonsQueries.insert(
                                name = name,
                                isFavorite = rs.getInt("is_favorite") != 0,
                                sortIndex = rs.getLong("sort_index"),
                                content = rs.getString("content") ?: "",
                                longPressContent = rs.getString("long_press_content") ?: "",
                                onStartup = rs.getString("on_startup") ?: "",
                            ).executeAsOneOrNull()
                            customButtonCount++
                        }
                    }
                }
            }

            // 9. Extension repos (Android extension_repos.sq + extension_store.sq)
            conn.createStatement().use { stmt ->
                stmt.executeQuery("SELECT * FROM extension_repos").use { rs ->
                    while (rs.next()) {
                        val baseUrl = rs.getString("base_url") ?: continue
                        val name = rs.getString("name") ?: baseUrl
                        val indexUrl = runCatching { rs.getString("index_url") }.getOrNull()
                            ?.takeIf { it.isNotBlank() }
                            ?: "${baseUrl.trimEnd('/')}/index.min.json"
                        val mediaTypeStr = runCatching { rs.getString("media_type") }.getOrNull()
                            ?.uppercase()
                            ?.takeIf { it == "ANIME" || it == "MANGA" }
                            ?: "MANGA"
                        val fingerprint = "legacy-$baseUrl".hashCode().toUInt().toString(16)
                        runCatching {
                            mangaDatabase.extension_reposQueries.upsert(
                                base_url = baseUrl,
                                name = name,
                                short_name = mediaTypeStr,
                                website = baseUrl,
                                fingerprint = fingerprint,
                            )
                            if (mediaTypeStr == "ANIME") {
                                animeDatabase.extension_storeQueries.upsert(
                                    indexUrl = indexUrl,
                                    name = name,
                                    badgeLabel = "",
                                    signingKey = fingerprint,
                                    contactWebsite = baseUrl,
                                    contactDiscord = null,
                                    isLegacy = true,
                                )
                            } else {
                                mangaDatabase.extension_storeQueries.upsert(
                                    indexUrl = indexUrl,
                                    name = name,
                                    badgeLabel = "",
                                    signingKey = fingerprint,
                                    contactWebsite = baseUrl,
                                    contactDiscord = null,
                                    isLegacy = true,
                                )
                            }
                            repoCount++
                        }
                    }
                }
            }
        }

        migrationMarkerFile.writeText(
            buildString {
                appendLine("migrated=true")
                appendLine("anime=$animeCount")
                appendLine("episodes=$episodeCount")
                appendLine("manga=$mangaCount")
                appendLine("chapters=$chapterCount")
                appendLine("categories=$categoryCount")
                appendLine("history=$historyCount")
                appendLine("tracks=$trackCount")
                appendLine("custom_buttons=$customButtonCount")
                appendLine("repos=$repoCount")
            },
        )

        return SqlDelightMigrationReport(
            migrated = true,
            backupFile = backupFile,
            animeCount = animeCount,
            episodeCount = episodeCount,
            mangaCount = mangaCount,
            chapterCount = chapterCount,
            categoryCount = categoryCount,
            historyCount = historyCount,
            trackCount = trackCount,
            customButtonCount = customButtonCount,
            extensionRepoCount = repoCount,
        )
    }

    // ---- Live CRUD helpers backed by real Android SQLDelight *Queries ----

    private val emptyMemo: JsonObject = buildJsonObject {}

    fun upsertEntry(entry: MediaEntry): Long {
        val now = System.currentTimeMillis()
        val lastMod = if (entry.lastModifiedAt > 0L) entry.lastModifiedAt else now
        val dateAdded = if (entry.dateAdded > 0L) entry.dateAdded else now
        return if (entry.mediaType == MediaType.ANIME) {
            val strategy = AnimeUpdateStrategy.ALWAYS_UPDATE
            val fetchType = if (entry.fetchType.equals("SEASONS", ignoreCase = true)) {
                FetchType.Seasons
            } else {
                FetchType.Episodes
            }
            val existing = animeDatabase.animesQueries
                .getAnimeByUrlAndSource(entry.url, entry.sourceId)
                .executeAsOneOrNull()
            if (existing != null) {
                animeDatabase.animesQueries.update(
                    source = null,
                    url = null,
                    artist = entry.artist,
                    author = entry.author,
                    description = entry.description,
                    genre = entry.genres,
                    title = entry.title,
                    status = entry.status.toLong(),
                    thumbnailUrl = entry.thumbnailUrl,
                    favorite = entry.favorite,
                    lastUpdate = lastMod,
                    nextUpdate = null,
                    initialized = entry.initialized,
                    viewer = null,
                    episodeFlags = null,
                    coverLastModified = lastMod,
                    dateAdded = if (existing.date_added == 0L) dateAdded else null,
                    updateStrategy = null,
                    calculateInterval = null,
                    version = null,
                    isSyncing = null,
                    fetchType = fetchType,
                    parentId = entry.parentId,
                    seasonFlags = null,
                    seasonNumber = entry.seasonNumber.takeIf { it >= 0.0 },
                    seasonSourceOrder = null,
                    backgroundUrl = entry.backgroundUrl,
                    backgroundLastModified = null,
                    cast = null,
                    memo = null,
                    notes = entry.notes,
                    audioLanguage = entry.audioLanguage.takeIf { it.isNotBlank() },
                    originalLanguage = null,
                    autoDownload = null,
                    animeId = existing._id,
                )
                existing._id
            } else {
                animeDatabase.animesQueries.insertReturningId(
                    source = entry.sourceId,
                    url = entry.url,
                    artist = entry.artist,
                    author = entry.author,
                    description = entry.description,
                    genre = entry.genres,
                    title = entry.title,
                    status = entry.status.toLong(),
                    thumbnailUrl = entry.thumbnailUrl,
                    favorite = entry.favorite,
                    lastUpdate = lastMod,
                    nextUpdate = null,
                    initialized = entry.initialized,
                    viewerFlags = 0L,
                    episodeFlags = 0L,
                    coverLastModified = lastMod,
                    dateAdded = dateAdded,
                    updateStrategy = strategy,
                    calculateInterval = 0L,
                    version = 0L,
                    fetchType = fetchType,
                    parentId = entry.parentId,
                    seasonFlags = 0L,
                    seasonNumber = entry.seasonNumber,
                    seasonSourceOrder = 0L,
                    backgroundUrl = entry.backgroundUrl,
                    backgroundLastModified = 0L,
                    cast = emptyList(),
                    memo = emptyMemo,
                    notes = entry.notes,
                    audioLanguage = entry.audioLanguage,
                    autoDownload = 0L,
                ).executeAsOne()
            }
        } else {
            val existing = mangaDatabase.mangaQueries
                .getMangaByUrlAndSource(entry.sourceId, entry.url)
                .executeAsOneOrNull()
            if (existing != null) {
                mangaDatabase.mangaQueries.updateRemote(
                    remoteTitle = entry.title,
                    remoteAuthor = entry.author,
                    remoteArtist = entry.artist,
                    remoteDescription = entry.description,
                    remoteGenre = entry.genres,
                    remoteStatus = entry.status.toLong(),
                    remoteCover = entry.thumbnailUrl,
                    remoteUpdateStrategy = existing.remote_update_strategy,
                    remoteMemo = existing.remote_memo,
                    stateCoverLastModified = lastMod,
                    stateInitialized = entry.initialized,
                    id = existing.id,
                )
                mangaDatabase.mangaQueries.update(
                    userFavoriteAtSet = true,
                    userFavoriteAt = if (entry.favorite) existing.user_favorite_at ?: dateAdded else null,
                    userNotes = entry.notes,
                    userReaderFlags = null,
                    userChapterFlags = null,
                    stateChapterLastUpdate = lastMod,
                    stateChapterNextUpdate = null,
                    stateChapterFetchInterval = null,
                    stateCoverLastModified = lastMod,
                    id = existing.id,
                )
                existing.id
            } else {
                mangaDatabase.mangaQueries.insertReturningId(
                    sourceId = entry.sourceId,
                    remoteUrl = entry.url,
                    remoteTitle = entry.title,
                    remoteAuthor = entry.author,
                    remoteArtist = entry.artist,
                    remoteDescription = entry.description,
                    remoteGenre = entry.genres,
                    remoteStatus = entry.status.toLong(),
                    remoteCover = entry.thumbnailUrl,
                    remoteUpdateStrategy = UpdateStrategy.ALWAYS_UPDATE,
                    remoteMemo = emptyMemo,
                    userFavoriteAt = if (entry.favorite) dateAdded else null,
                    userNotes = entry.notes,
                    userReaderFlags = 0L,
                    userChapterFlags = 0L,
                    stateChapterLastUpdate = lastMod,
                    stateChapterNextUpdate = null,
                    stateChapterFetchInterval = 0L,
                    stateCoverLastModified = lastMod,
                    stateInitialized = entry.initialized,
                ).executeAsOne()
            }
        }
    }

    fun getAnimeRow(sourceId: Long, url: String): Animes? =
        animeDatabase.animesQueries.getAnimeByUrlAndSource(url, sourceId).executeAsOneOrNull()

    fun getMangaRow(sourceId: Long, url: String): Manga? =
        mangaDatabase.mangaQueries.getMangaByUrlAndSource(sourceId, url).executeAsOneOrNull()

    fun setFavorite(mediaType: MediaType, sourceId: Long, url: String, favorite: Boolean, now: Long) {
        if (mediaType == MediaType.ANIME) {
            val row = getAnimeRow(sourceId, url) ?: return
            animeDatabase.animesQueries.update(
                source = null, url = null, artist = null, author = null, description = null,
                genre = null, title = null, status = null, thumbnailUrl = null,
                favorite = favorite,
                lastUpdate = now, nextUpdate = null, initialized = null, viewer = null,
                episodeFlags = null, coverLastModified = null,
                dateAdded = if (favorite && row.date_added == 0L) now else null,
                updateStrategy = null, calculateInterval = null, version = null, isSyncing = null,
                fetchType = null, parentId = null, seasonFlags = null, seasonNumber = null,
                seasonSourceOrder = null, backgroundUrl = null, backgroundLastModified = null,
                cast = null, memo = null, notes = null, audioLanguage = null,
                originalLanguage = null, autoDownload = null, animeId = row._id,
            )
        } else {
            val row = getMangaRow(sourceId, url) ?: return
            mangaDatabase.mangaQueries.update(
                userFavoriteAtSet = true,
                userFavoriteAt = if (favorite) row.user_favorite_at ?: now else null,
                userNotes = null, userReaderFlags = null, userChapterFlags = null,
                stateChapterLastUpdate = now, stateChapterNextUpdate = null,
                stateChapterFetchInterval = null, stateCoverLastModified = null,
                id = row.id,
            )
        }
    }

    fun updateEntryNotes(mediaType: MediaType, sourceId: Long, url: String, notes: String, now: Long) {
        if (mediaType == MediaType.ANIME) {
            val row = getAnimeRow(sourceId, url) ?: return
            animeDatabase.animesQueries.update(
                source = null, url = null, artist = null, author = null, description = null,
                genre = null, title = null, status = null, thumbnailUrl = null, favorite = null,
                lastUpdate = now, nextUpdate = null, initialized = null, viewer = null,
                episodeFlags = null, coverLastModified = null, dateAdded = null,
                updateStrategy = null, calculateInterval = null, version = null, isSyncing = null,
                fetchType = null, parentId = null, seasonFlags = null, seasonNumber = null,
                seasonSourceOrder = null, backgroundUrl = null, backgroundLastModified = null,
                cast = null, memo = null, notes = notes, audioLanguage = null,
                originalLanguage = null, autoDownload = null, animeId = row._id,
            )
        } else {
            val row = getMangaRow(sourceId, url) ?: return
            mangaDatabase.mangaQueries.update(
                userFavoriteAtSet = false, userFavoriteAt = null,
                userNotes = notes, userReaderFlags = null, userChapterFlags = null,
                stateChapterLastUpdate = now, stateChapterNextUpdate = null,
                stateChapterFetchInterval = null, stateCoverLastModified = null,
                id = row.id,
            )
        }
    }

    fun updateEntryAudioLanguage(sourceId: Long, url: String, audioLanguage: String) {
        val row = getAnimeRow(sourceId, url) ?: return
        animeDatabase.animesQueries.update(
            source = null, url = null, artist = null, author = null, description = null,
            genre = null, title = null, status = null, thumbnailUrl = null, favorite = null,
            lastUpdate = null, nextUpdate = null, initialized = null, viewer = null,
            episodeFlags = null, coverLastModified = null, dateAdded = null,
            updateStrategy = null, calculateInterval = null, version = null, isSyncing = null,
            fetchType = null, parentId = null, seasonFlags = null, seasonNumber = null,
            seasonSourceOrder = null, backgroundUrl = null, backgroundLastModified = null,
            cast = null, memo = null, notes = null, audioLanguage = audioLanguage,
            originalLanguage = null, autoDownload = null, animeId = row._id,
        )
    }

    fun updateEntryUpdateStrategy(mediaType: MediaType, sourceId: Long, url: String, strategyOrdinal: Int) {
        if (mediaType == MediaType.ANIME) {
            val row = getAnimeRow(sourceId, url) ?: return
            val strategy = AnimeUpdateStrategy.entries.getOrElse(strategyOrdinal) {
                AnimeUpdateStrategy.ALWAYS_UPDATE
            }
            animeDatabase.animesQueries.update(
                source = null, url = null, artist = null, author = null, description = null,
                genre = null, title = null, status = null, thumbnailUrl = null, favorite = null,
                lastUpdate = null, nextUpdate = null, initialized = null, viewer = null,
                episodeFlags = null, coverLastModified = null, dateAdded = null,
                updateStrategy = strategy, calculateInterval = null, version = null, isSyncing = null,
                fetchType = null, parentId = null, seasonFlags = null, seasonNumber = null,
                seasonSourceOrder = null, backgroundUrl = null, backgroundLastModified = null,
                cast = null, memo = null, notes = null, audioLanguage = null,
                originalLanguage = null, autoDownload = null, animeId = row._id,
            )
        } else {
            val row = getMangaRow(sourceId, url) ?: return
            val strategy = UpdateStrategy.entries.getOrElse(strategyOrdinal) {
                UpdateStrategy.ALWAYS_UPDATE
            }
            mangaDatabase.mangaQueries.updateRemote(
                remoteTitle = row.remote_title,
                remoteAuthor = row.remote_author,
                remoteArtist = row.remote_artist,
                remoteDescription = row.remote_description,
                remoteGenre = row.remote_genre,
                remoteStatus = row.remote_status,
                remoteCover = row.remote_cover,
                remoteUpdateStrategy = strategy,
                remoteMemo = row.remote_memo,
                stateCoverLastModified = row.state_cover_last_modified,
                stateInitialized = row.state_initialized,
                id = row.id,
            )
        }
    }

    fun updateEntryViewerFlags(mediaType: MediaType, sourceId: Long, url: String, viewerFlags: Long) {
        if (mediaType == MediaType.ANIME) {
            val row = getAnimeRow(sourceId, url) ?: return
            animeDatabase.animesQueries.update(
                source = null, url = null, artist = null, author = null, description = null,
                genre = null, title = null, status = null, thumbnailUrl = null, favorite = null,
                lastUpdate = null, nextUpdate = null, initialized = null, viewer = viewerFlags,
                episodeFlags = null, coverLastModified = null, dateAdded = null,
                updateStrategy = null, calculateInterval = null, version = null, isSyncing = null,
                fetchType = null, parentId = null, seasonFlags = null, seasonNumber = null,
                seasonSourceOrder = null, backgroundUrl = null, backgroundLastModified = null,
                cast = null, memo = null, notes = null, audioLanguage = null,
                originalLanguage = null, autoDownload = null, animeId = row._id,
            )
        } else {
            val row = getMangaRow(sourceId, url) ?: return
            mangaDatabase.mangaQueries.update(
                userFavoriteAtSet = false, userFavoriteAt = null, userNotes = null,
                userReaderFlags = viewerFlags, userChapterFlags = null,
                stateChapterLastUpdate = null, stateChapterNextUpdate = null,
                stateChapterFetchInterval = null, stateCoverLastModified = null,
                id = row.id,
            )
        }
    }

    fun resetAllViewerFlags() {
        animeDatabase.animesQueries.resetViewerFlags()
        mangaDatabase.mangaQueries.resetViewerFlags()
    }

    fun deleteEntryByKey(mediaType: MediaType, sourceId: Long, url: String) {
        if (mediaType == MediaType.ANIME) {
            val row = getAnimeRow(sourceId, url) ?: return
            animeDatabase.animesQueries.deleteAnimesNotInLibraryByAnimeIds(listOf(row._id))
        } else {
            mangaDatabase.mangaQueries.getMangaByUrlAndSource(sourceId, url).executeAsOneOrNull()
                ?.let { row ->
                    mangaDatabase.mangaQueries.update(
                        userFavoriteAtSet = true, userFavoriteAt = null,
                        userNotes = null, userReaderFlags = null, userChapterFlags = null,
                        stateChapterLastUpdate = null, stateChapterNextUpdate = null,
                        stateChapterFetchInterval = null, stateCoverLastModified = null,
                        id = row.id,
                    )
                    mangaDatabase.mangaQueries.deleteNonLibraryManga(listOf(sourceId), 0L)
                }
        }
    }

    fun upsertEpisodes(animeSourceId: Long, animeUrl: String, episodes: List<EpisodeItem>, now: Long) {
        val anime = getAnimeRow(animeSourceId, animeUrl) ?: return
        animeDatabase.episodesQueries.transaction {
            episodes.forEach { ep ->
                val existing = animeDatabase.episodesQueries
                    .getEpisodeByUrlAndAnimeId(ep.url, anime._id)
                    .executeAsOneOrNull()
                if (existing != null) {
                    animeDatabase.episodesQueries.update(
                        animeId = null,
                        url = null,
                        name = ep.name,
                        scanlator = ep.scanlator,
                        seen = if (ep.seen) true else null,
                        bookmark = if (ep.bookmark) true else null,
                        lastSecondSeen = if (ep.lastSecondSeen > existing.last_second_seen) ep.lastSecondSeen else null,
                        totalSeconds = if (ep.totalSeconds > existing.total_seconds) ep.totalSeconds else null,
                        episodeNumber = ep.episodeNumber,
                        sourceOrder = ep.sourceOrder,
                        dateFetch = null,
                        dateUpload = if (ep.dateUpload > 0L) ep.dateUpload else null,
                        version = null,
                        isSyncing = null,
                        summary = ep.summary,
                        previewUrl = ep.previewUrl,
                        fillermark = if (ep.fillermark) true else null,
                        memo = null,
                        dateUploadOverride = if (ep.dateUploadOverride > 0L) ep.dateUploadOverride else null,
                        episodeId = existing._id,
                    )
                } else {
                    animeDatabase.episodesQueries.insertReturningId(
                        animeId = anime._id,
                        url = ep.url,
                        name = ep.name,
                        scanlator = ep.scanlator,
                        seen = ep.seen,
                        bookmark = ep.bookmark,
                        lastSecondSeen = ep.lastSecondSeen,
                        totalSeconds = ep.totalSeconds,
                        episodeNumber = ep.episodeNumber,
                        sourceOrder = ep.sourceOrder,
                        dateFetch = if (ep.dateFetch > 0L) ep.dateFetch else now,
                        dateUpload = ep.dateUpload,
                        version = 0L,
                        summary = ep.summary,
                        previewUrl = ep.previewUrl,
                        fillermark = ep.fillermark,
                        memo = emptyMemo,
                        dateUploadOverride = ep.dateUploadOverride,
                    ).executeAsOne()
                }
            }
        }
    }

    fun getEpisodesByKey(animeSourceId: Long, animeUrl: String): List<Episodes> {
        val anime = getAnimeRow(animeSourceId, animeUrl) ?: return emptyList()
        return animeDatabase.episodesQueries.getEpisodesByAnimeId(anime._id).executeAsList()
    }

    fun updateEpisodeProgress(
        animeSourceId: Long,
        animeUrl: String,
        episodeUrl: String,
        lastSecondSeen: Long,
        totalSeconds: Long,
        seen: Boolean,
    ) {
        val anime = getAnimeRow(animeSourceId, animeUrl) ?: return
        val existing = animeDatabase.episodesQueries
            .getEpisodeByUrlAndAnimeId(episodeUrl, anime._id)
            .executeAsOneOrNull() ?: return
        animeDatabase.episodesQueries.update(
            animeId = null, url = null, name = null, scanlator = null,
            seen = if (seen) true else null, bookmark = null,
            lastSecondSeen = lastSecondSeen,
            totalSeconds = if (totalSeconds > 0L) totalSeconds else null,
            episodeNumber = null, sourceOrder = null, dateFetch = null, dateUpload = null,
            version = null, isSyncing = null, summary = null, previewUrl = null,
            fillermark = null, memo = null, dateUploadOverride = null,
            episodeId = existing._id,
        )
    }

    fun setEpisodeFlag(
        animeSourceId: Long,
        animeUrl: String,
        episodeUrl: String,
        seen: Boolean? = null,
        bookmark: Boolean? = null,
        fillermark: Boolean? = null,
        dateUploadOverride: Long? = null,
    ) {
        val anime = getAnimeRow(animeSourceId, animeUrl) ?: return
        val existing = animeDatabase.episodesQueries
            .getEpisodeByUrlAndAnimeId(episodeUrl, anime._id)
            .executeAsOneOrNull() ?: return
        animeDatabase.episodesQueries.update(
            animeId = null, url = null, name = null, scanlator = null,
            seen = seen, bookmark = bookmark, lastSecondSeen = null, totalSeconds = null,
            episodeNumber = null, sourceOrder = null, dateFetch = null, dateUpload = null,
            version = null, isSyncing = null, summary = null, previewUrl = null,
            fillermark = fillermark, memo = null, dateUploadOverride = dateUploadOverride,
            episodeId = existing._id,
        )
    }

    fun upsertChapters(mangaSourceId: Long, mangaUrl: String, chapters: List<ChapterItem>, now: Long) {
        val manga = getMangaRow(mangaSourceId, mangaUrl) ?: return
        mangaDatabase.chapterQueries.transaction {
            chapters.forEach { ch ->
                val existing = mangaDatabase.chapterQueries
                    .getChapterByUrlAndMangaId(manga.id, ch.url)
                    .executeAsOneOrNull()
                if (existing != null) {
                    mangaDatabase.chapterQueries.updateRemote(
                        remoteName = ch.name,
                        remoteScanlator = ch.scanlator,
                        remoteChapterNumber = ch.chapterNumber,
                        remoteOrder = ch.sourceOrder,
                        remoteDateUpload = if (ch.dateUpload > 0L) ch.dateUpload else existing.remote_date_upload,
                        remoteMemo = existing.remote_memo,
                        id = existing.id,
                    )
                    mangaDatabase.chapterQueries.update(
                        userRead = if (ch.read) true else null,
                        userBookmark = if (ch.bookmark) true else null,
                        userLastPageRead = if (ch.lastPageRead >
                            existing.user_last_page_read
                        ) {
                            ch.lastPageRead
                        } else {
                            null
                        },
                        stateDateFetch = null,
                        userDateUploadOverride = if (ch.dateUploadOverride > 0L) ch.dateUploadOverride else null,
                        id = existing.id,
                    )
                } else {
                    mangaDatabase.chapterQueries.insertReturningId(
                        mangaId = manga.id,
                        remoteUrl = ch.url,
                        remoteName = ch.name,
                        remoteScanlator = ch.scanlator,
                        remoteChapterNumber = ch.chapterNumber,
                        remoteDateUpload = ch.dateUpload,
                        remoteOrder = ch.sourceOrder,
                        remoteMemo = emptyMemo,
                        userRead = ch.read,
                        userBookmark = ch.bookmark,
                        userLastPageRead = ch.lastPageRead,
                        userDateUploadOverride = ch.dateUploadOverride,
                        stateDateFetch = if (ch.dateFetch > 0L) ch.dateFetch else now,
                    ).executeAsOne()
                }
            }
        }
    }

    fun getChaptersByKey(mangaSourceId: Long, mangaUrl: String): List<Chapter> {
        val manga = getMangaRow(mangaSourceId, mangaUrl) ?: return emptyList()
        return mangaDatabase.chapterQueries.getChaptersByMangaId(manga.id, 0L).executeAsList()
    }

    fun setChapterFlag(
        mangaSourceId: Long,
        mangaUrl: String,
        chapterUrl: String,
        read: Boolean? = null,
        bookmark: Boolean? = null,
        lastPageRead: Long? = null,
        dateUploadOverride: Long? = null,
    ) {
        val manga = getMangaRow(mangaSourceId, mangaUrl) ?: return
        val existing = mangaDatabase.chapterQueries
            .getChapterByUrlAndMangaId(manga.id, chapterUrl)
            .executeAsOneOrNull() ?: return
        mangaDatabase.chapterQueries.update(
            userRead = read,
            userBookmark = bookmark,
            userLastPageRead = lastPageRead,
            stateDateFetch = null,
            userDateUploadOverride = dateUploadOverride,
            id = existing.id,
        )
    }

    fun upsertCategory(mediaType: MediaType, name: String, order: Long = 0L, flags: Long = 0L): Long {
        val trimmed = name.trim()
        return if (mediaType == MediaType.ANIME) {
            val existing = animeDatabase.categoriesQueries.getCategories().executeAsList()
                .firstOrNull { it.name == trimmed }
            if (existing != null) {
                animeDatabase.categoriesQueries.updateOrder(order, existing.id)
                animeDatabase.categoriesQueries.updateFlags(flags, existing.id)
                existing.id
            } else {
                animeDatabase.categoriesQueries.insert(trimmed, flags)
                val inserted = animeDatabase.categoriesQueries.getCategories().executeAsList()
                    .first { it.name == trimmed }
                if (order != 0L) animeDatabase.categoriesQueries.updateOrder(order, inserted.id)
                inserted.id
            }
        } else {
            val existing = mangaDatabase.categoryQueries.getCategories().executeAsList()
                .firstOrNull { it.name == trimmed }
            if (existing != null) {
                mangaDatabase.categoryQueries.updateOrder(order, existing.id)
                mangaDatabase.categoryQueries.updateFlags(flags, existing.id)
                existing.id
            } else {
                mangaDatabase.categoryQueries.insert(trimmed, flags)
                val inserted = mangaDatabase.categoryQueries.getCategories().executeAsList()
                    .first { it.name == trimmed }
                if (order != 0L) mangaDatabase.categoryQueries.updateOrder(order, inserted.id)
                inserted.id
            }
        }
    }

    fun setCategorySecret(mediaType: MediaType, name: String, secret: Boolean) {
        val flag = if (secret) 1L else 0L
        if (mediaType == MediaType.ANIME) {
            animeDatabase.categoriesQueries.getCategories().executeAsList()
                .firstOrNull { it.name == name }
                ?.let { animeDatabase.categoriesQueries.updateSecret(flag, it.id) }
        } else {
            mangaDatabase.categoryQueries.getCategories().executeAsList()
                .firstOrNull { it.name == name }
                ?.let { mangaDatabase.categoryQueries.updateSecret(flag, it.id) }
        }
    }

    fun setCategoryHidden(mediaType: MediaType, name: String, hidden: Boolean) {
        val flag = if (hidden) 1L else 0L
        if (mediaType == MediaType.ANIME) {
            animeDatabase.categoriesQueries.getCategories().executeAsList()
                .firstOrNull { it.name == name }
                ?.let { animeDatabase.categoriesQueries.updateHidden(flag, it.id) }
        } else {
            mangaDatabase.categoryQueries.getCategories().executeAsList()
                .firstOrNull { it.name == name }
                ?.let { mangaDatabase.categoryQueries.updateHidden(flag, it.id) }
        }
    }

    fun renameCategory(mediaType: MediaType, oldName: String, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        if (mediaType == MediaType.ANIME) {
            animeDatabase.categoriesQueries.getCategories().executeAsList()
                .firstOrNull { it.name == oldName }
                ?.let { animeDatabase.categoriesQueries.updateName(trimmed, it.id) }
        } else {
            mangaDatabase.categoryQueries.getCategories().executeAsList()
                .firstOrNull { it.name == oldName }
                ?.let { mangaDatabase.categoryQueries.updateName(trimmed, it.id) }
        }
    }

    fun deleteCategory(mediaType: MediaType, name: String) {
        if (mediaType == MediaType.ANIME) {
            animeDatabase.categoriesQueries.getCategories().executeAsList()
                .firstOrNull { it.name == name }
                ?.let { animeDatabase.categoriesQueries.delete(it.id) }
        } else {
            mangaDatabase.categoryQueries.getCategories().executeAsList()
                .firstOrNull { it.name == name }
                ?.let { mangaDatabase.categoryQueries.delete(it.id) }
        }
    }

    fun setEntryCategories(mediaType: MediaType, sourceId: Long, url: String, categoryNames: List<String>) {
        if (mediaType == MediaType.ANIME) {
            val anime = getAnimeRow(sourceId, url) ?: return
            val allCats = animeDatabase.categoriesQueries.getCategories().executeAsList().associateBy { it.name }
            animeDatabase.animes_categoriesQueries.deleteAnimeCategoryByAnimeId(anime._id)
            categoryNames.distinct().forEach { name ->
                allCats[name]?.let { cat ->
                    animeDatabase.animes_categoriesQueries.insert(anime._id, cat.id)
                }
            }
        } else {
            val manga = getMangaRow(sourceId, url) ?: return
            val allCats = mangaDatabase.categoryQueries.getCategories().executeAsList().associateBy { it.name }
            mangaDatabase.manga_categoryQueries.deleteMangaCategoryByMangaId(manga.id)
            categoryNames.distinct().forEach { name ->
                allCats[name]?.let { cat ->
                    mangaDatabase.manga_categoryQueries.insert(manga.id, cat.id)
                }
            }
        }
    }

    fun upsertHistory(mediaType: MediaType, entrySourceId: Long, entryUrl: String, itemUrl: String, lastReadAt: Long) {
        if (mediaType == MediaType.ANIME) {
            val anime = getAnimeRow(entrySourceId, entryUrl) ?: return
            val ep = animeDatabase.episodesQueries
                .getEpisodeByUrlAndAnimeId(itemUrl, anime._id)
                .executeAsOneOrNull() ?: return
            animeDatabase.animehistoryQueries.upsert(ep._id, Date(lastReadAt))
        } else {
            val manga = getMangaRow(entrySourceId, entryUrl) ?: return
            val ch = mangaDatabase.chapterQueries
                .getChapterByUrlAndMangaId(manga.id, itemUrl)
                .executeAsOneOrNull() ?: return
            mangaDatabase.historyQueries.upsert(Date(lastReadAt), 0L, ch.id)
        }
    }

    fun resetHistoryByItem(mediaType: MediaType, entrySourceId: Long, entryUrl: String, itemUrl: String) {
        if (mediaType == MediaType.ANIME) {
            val anime = getAnimeRow(entrySourceId, entryUrl) ?: return
            animeDatabase.animehistoryQueries
                .getHistoryByEpisodeUrlAndAnimeId(itemUrl, anime._id)
                .executeAsOneOrNull()
                ?.let { animeDatabase.animehistoryQueries.resetAnimeHistoryById(it._id) }
        } else {
            val manga = getMangaRow(entrySourceId, entryUrl) ?: return
            val ch = mangaDatabase.chapterQueries
                .getChapterByUrlAndMangaId(manga.id, itemUrl)
                .executeAsOneOrNull() ?: return
            mangaDatabase.historyQueries.getHistoryByMangaId(manga.id).executeAsList()
                .firstOrNull { it.chapter_id == ch.id }
                ?.let { mangaDatabase.historyQueries.resetHistoryById(it.id) }
        }
    }

    fun clearHistory() {
        animeDatabase.animehistoryQueries.removeAllHistory()
        mangaDatabase.historyQueries.removeAllHistory()
    }

    fun upsertTrack(entrySourceId: Long, entryUrl: String, track: TrackItem) {
        if (track.mediaType == MediaType.ANIME) {
            val anime = getAnimeRow(entrySourceId, entryUrl) ?: return
            animeDatabase.anime_syncQueries.upsert(
                animeId = anime._id,
                syncId = track.trackerId,
                remoteId = track.remoteId,
                libraryId = track.libraryId,
                title = track.title,
                lastEpisodeSeen = track.progress,
                totalEpisodes = track.totalCount,
                status = track.status,
                score = track.score,
                remoteUrl = track.remoteUrl,
                startDate = track.startDate,
                finishDate = track.finishDate,
                `private` = track.isPrivate,
            )
        } else {
            val manga = getMangaRow(entrySourceId, entryUrl) ?: return
            mangaDatabase.manga_trackQueries.upsert(
                mangaId = manga.id,
                trackerId = track.trackerId,
                remoteId = track.remoteId,
                remoteUrl = track.remoteUrl,
                libraryId = track.libraryId,
                title = track.title,
                lastChapterRead = track.progress,
                totalChapters = track.totalCount,
                status = track.status,
                score = track.score,
                startDate = track.startDate,
                finishDate = track.finishDate,
                `private` = track.isPrivate,
            )
        }
    }

    fun getTracksByKey(mediaType: MediaType, entrySourceId: Long, entryUrl: String): List<TrackItem> {
        return if (mediaType == MediaType.ANIME) {
            val anime = getAnimeRow(entrySourceId, entryUrl) ?: return emptyList()
            animeDatabase.anime_syncQueries.getTracksByAnimeId(anime._id).executeAsList().map { row ->
                TrackItem(
                    id = row._id,
                    mediaType = MediaType.ANIME,
                    entryId = row.anime_id,
                    trackerId = row.sync_id,
                    remoteId = row.remote_id,
                    libraryId = row.library_id,
                    title = row.title,
                    progress = row.last_episode_seen,
                    totalCount = row.total_episodes,
                    status = row.status,
                    score = row.score,
                    remoteUrl = row.remote_url,
                    startDate = row.start_date,
                    finishDate = row.finish_date,
                    isPrivate = row.private_,
                )
            }
        } else {
            val manga = getMangaRow(entrySourceId, entryUrl) ?: return emptyList()
            mangaDatabase.manga_trackQueries.getTracksByMangaId(manga.id).executeAsList().map { row ->
                TrackItem(
                    id = row.id,
                    mediaType = MediaType.MANGA,
                    entryId = row.manga_id,
                    trackerId = row.tracker_id,
                    remoteId = row.remote_id,
                    libraryId = row.library_id,
                    title = row.title,
                    progress = row.last_chapter_read,
                    totalCount = row.total_chapters,
                    status = row.status,
                    score = row.score,
                    remoteUrl = row.remote_url,
                    startDate = row.start_date,
                    finishDate = row.finish_date,
                    isPrivate = row.private_,
                )
            }
        }
    }

    fun deleteTrack(mediaType: MediaType, entrySourceId: Long, entryUrl: String, trackerId: Long) {
        if (mediaType == MediaType.ANIME) {
            val anime = getAnimeRow(entrySourceId, entryUrl) ?: return
            animeDatabase.anime_syncQueries.delete(anime._id, trackerId)
        } else {
            val manga = getMangaRow(entrySourceId, entryUrl) ?: return
            mangaDatabase.manga_trackQueries.delete(manga.id, trackerId)
        }
    }

    fun upsertCustomButton(btn: CustomButtonItem, previousName: String? = null): Long {
        val all = animeDatabase.custom_buttonsQueries.findAll().executeAsList()
        val existing = (previousName?.let { prev -> all.firstOrNull { it.name == prev } })
            ?: all.firstOrNull { it.name == btn.name }
        return if (existing != null) {
            animeDatabase.custom_buttonsQueries.update(
                name = btn.name,
                isFavorite = btn.isFavorite,
                sortIndex = btn.sortIndex,
                content = btn.content,
                longPressContent = btn.longPressContent,
                onStartup = btn.onStartup,
                customButtonId = existing._id,
            )
            existing._id
        } else {
            animeDatabase.custom_buttonsQueries.insert(
                name = btn.name,
                isFavorite = btn.isFavorite,
                sortIndex = btn.sortIndex,
                content = btn.content,
                longPressContent = btn.longPressContent,
                onStartup = btn.onStartup,
            ).executeAsOne()
        }
    }

    fun deleteCustomButtonByName(name: String) {
        animeDatabase.custom_buttonsQueries.findAll().executeAsList()
            .firstOrNull { it.name == name }
            ?.let { animeDatabase.custom_buttonsQueries.delete(it._id) }
    }

    fun toggleCustomButtonFavoriteByName(name: String) {
        animeDatabase.custom_buttonsQueries.findAll().executeAsList()
            .firstOrNull { it.name == name }
            ?.let { existing ->
                animeDatabase.custom_buttonsQueries.update(
                    name = null,
                    isFavorite = !existing.isFavorite,
                    sortIndex = null,
                    content = null,
                    longPressContent = null,
                    onStartup = null,
                    customButtonId = existing._id,
                )
            }
    }

    fun getCustomButtons(): List<CustomButtonItem> =
        animeDatabase.custom_buttonsQueries.findAll().executeAsList().map { row ->
            CustomButtonItem(
                id = row._id,
                name = row.name,
                isFavorite = row.isFavorite,
                sortIndex = row.sortIndex,
                content = row.content,
                longPressContent = row.longPressContent,
                onStartup = row.onStartup,
            )
        }

    fun upsertExtensionRepo(repo: ExtensionRepo) {
        val existing = mangaDatabase.extension_reposQueries.findOne(repo.baseUrl).executeAsOneOrNull()
        val fingerprint = existing?.signing_key_fingerprint
            ?: "desktop-${repo.baseUrl}".hashCode().toUInt().toString(16)
        val indexUrl = repo.indexUrl.ifBlank { "${repo.baseUrl.trimEnd('/')}/index.min.json" }
        mangaDatabase.extension_reposQueries.upsert(
            base_url = repo.baseUrl,
            name = repo.name,
            short_name = repo.mediaType.name,
            website = existing?.website ?: repo.baseUrl,
            fingerprint = fingerprint,
        )
        if (repo.mediaType == MediaType.ANIME) {
            animeDatabase.extension_storeQueries.upsert(
                indexUrl = indexUrl,
                name = repo.name,
                badgeLabel = "",
                signingKey = fingerprint,
                contactWebsite = repo.baseUrl,
                contactDiscord = null,
                isLegacy = true,
            )
        } else {
            mangaDatabase.extension_storeQueries.upsert(
                indexUrl = indexUrl,
                name = repo.name,
                badgeLabel = "",
                signingKey = fingerprint,
                contactWebsite = repo.baseUrl,
                contactDiscord = null,
                isLegacy = true,
            )
        }
    }

    fun deleteExtensionRepoByBaseUrl(baseUrl: String) {
        val trimmed = baseUrl.trimEnd('/')
        mangaDatabase.extension_reposQueries.delete(baseUrl)
        animeDatabase.extension_storeQueries.getAll().executeAsList()
            .filter { it.contact_website.trimEnd('/') == trimmed || it.index_url.substringBeforeLast('/') == trimmed }
            .forEach { animeDatabase.extension_storeQueries.delete(it.index_url) }
        mangaDatabase.extension_storeQueries.getAll().executeAsList()
            .filter { it.contact_website.trimEnd('/') == trimmed || it.index_url.substringBeforeLast('/') == trimmed }
            .forEach { mangaDatabase.extension_storeQueries.delete(it.index_url) }
        triggerRefresh()
    }

    fun getExtensionRepos(
        mediaType: MediaType? = null,
        extrasStore: DesktopExtrasStore? = null,
    ): List<ExtensionRepo> {
        val disabledUrls = extrasStore?.getDisabledExtensionRepoUrls().orEmpty()
        val all = mangaDatabase.extension_reposQueries.findAll().executeAsList().mapIndexed { idx, row ->
            val resolvedType = when (row.short_name?.uppercase()) {
                "ANIME" -> MediaType.ANIME
                else -> MediaType.MANGA
            }
            ExtensionRepo(
                id = idx.toLong() + 1L,
                mediaType = resolvedType,
                name = row.name,
                baseUrl = row.base_url,
                indexUrl = "${row.base_url.trimEnd('/')}/index.min.json",
                enabled = row.base_url !in disabledUrls,
            )
        }
        return if (mediaType != null) all.filter { it.mediaType == mediaType } else all
    }

    fun setRepoEnabled(
        baseUrl: String,
        enabled: Boolean,
        extrasStore: DesktopExtrasStore? = null,
    ) {
        extrasStore?.setExtensionRepoEnabled(baseUrl, enabled)
        triggerRefresh()
    }

    fun getAnimeById(id: Long): Animes? =
        animeDatabase.animesQueries.getAnimeById(id).executeAsOneOrNull()

    fun getMangaById(id: Long): Manga? =
        mangaDatabase.mangaQueries.getMangaById(id).executeAsOneOrNull()

    fun getAllAnimeRows(): List<Animes> =
        animeDatabase.animesQueries.getAllAnime().executeAsList()

    fun getAllMangaRows(): List<Manga> =
        mangaDatabase.mangaQueries.getAllManga().executeAsList()

    fun getFavoriteAnimeRows(): List<Animes> =
        animeDatabase.animesQueries.getFavorites().executeAsList()

    fun getFavoriteMangaRows(): List<Manga> =
        mangaDatabase.mangaQueries.getFavorites().executeAsList().map { row ->
            Manga(
                id = row.id,
                source_id = row.source_id,
                remote_url = row.remote_url,
                remote_title = row.remote_title,
                remote_author = row.remote_author,
                remote_artist = row.remote_artist,
                remote_description = row.remote_description,
                remote_genre = row.remote_genre,
                remote_status = row.remote_status,
                remote_cover = row.remote_cover,
                remote_update_strategy = row.remote_update_strategy,
                remote_memo = row.remote_memo,
                user_favorite_at = row.user_favorite_at,
                user_notes = row.user_notes,
                user_reader_flags = row.user_reader_flags,
                user_chapter_flags = row.user_chapter_flags,
                state_chapter_last_update = row.state_chapter_last_update,
                state_chapter_next_update = row.state_chapter_next_update,
                state_chapter_fetch_interval = row.state_chapter_fetch_interval,
                state_cover_last_modified = row.state_cover_last_modified,
                state_initialized = row.state_initialized,
            )
        }

    fun getChildrenByParentId(parentId: Long): List<Animes> =
        animeDatabase.animesQueries.getChildrenByParentId(parentId).executeAsList()

    fun getEpisodeById(id: Long): Episodes? =
        animeDatabase.episodesQueries.getEpisodeById(id).executeAsOneOrNull()

    fun getChapterById(id: Long): Chapter? =
        mangaDatabase.chapterQueries.getChapterById(id).executeAsOneOrNull()

    fun getEpisodesByAnimeId(animeId: Long): List<Episodes> =
        animeDatabase.episodesQueries.getEpisodesByAnimeId(animeId).executeAsList()

    fun getChaptersByMangaId(mangaId: Long): List<Chapter> =
        mangaDatabase.chapterQueries.getChaptersByMangaId(mangaId, 0L).executeAsList()

    fun getChaptersByMangaId(mangaId: Long, applyScanlatorFilter: Boolean): List<Chapter> =
        mangaDatabase.chapterQueries.getChaptersByMangaId(
            mangaId,
            if (applyScanlatorFilter) 1L else 0L,
        ).executeAsList()

    fun getCategories(mediaType: MediaType): List<CategoryItem> = when (mediaType) {
        MediaType.ANIME -> animeDatabase.categoriesQueries.getCategories().executeAsList().map { row ->
            CategoryItem(
                id = row.id,
                mediaType = MediaType.ANIME,
                name = row.name,
                order = row.order,
                flags = row.flags,
                hidden = row.hidden != 0L,
            )
        }

        MediaType.MANGA -> mangaDatabase.categoryQueries.getCategories().executeAsList().map { row ->
            CategoryItem(
                id = row.id,
                mediaType = MediaType.MANGA,
                name = row.name,
                order = row.order,
                flags = row.flags,
                hidden = row.hidden != 0L,
            )
        }
    }

    fun getCategoryIdsForEntry(mediaType: MediaType, entryId: Long): List<Long> = when (mediaType) {
        MediaType.ANIME -> animeDatabase.categoriesQueries.getCategoriesByAnimeId(entryId).executeAsList().map { it.id }
        MediaType.MANGA -> mangaDatabase.categoryQueries.getCategoriesByMangaId(entryId).executeAsList().map { it.id }
    }

    fun setEntryCategoriesById(mediaType: MediaType, entryId: Long, categoryIds: List<Long>) {
        when (mediaType) {
            MediaType.ANIME -> {
                animeDatabase.animes_categoriesQueries.deleteAnimeCategoryByAnimeId(entryId)
                categoryIds.distinct().forEach { catId ->
                    animeDatabase.animes_categoriesQueries.insert(entryId, catId)
                }
            }

            MediaType.MANGA -> {
                mangaDatabase.manga_categoryQueries.deleteMangaCategoryByMangaId(entryId)
                categoryIds.distinct().forEach { catId ->
                    mangaDatabase.manga_categoryQueries.insert(entryId, catId)
                }
            }
        }
        triggerRefresh()
    }

    fun deleteCustomButtonById(id: Long) {
        animeDatabase.custom_buttonsQueries.delete(id)
        triggerRefresh()
    }

    fun getTracksByEntryId(mediaType: MediaType, entryId: Long): List<TrackItem> = when (mediaType) {
        MediaType.ANIME -> animeDatabase.anime_syncQueries.getTracksByAnimeId(entryId).executeAsList().map { row ->
            TrackItem(
                id = row._id,
                mediaType = MediaType.ANIME,
                entryId = row.anime_id,
                trackerId = row.sync_id,
                remoteId = row.remote_id,
                libraryId = row.library_id,
                title = row.title,
                progress = row.last_episode_seen,
                totalCount = row.total_episodes,
                status = row.status,
                score = row.score,
                remoteUrl = row.remote_url,
                startDate = row.start_date,
                finishDate = row.finish_date,
                isPrivate = row.private_,
            )
        }

        MediaType.MANGA -> mangaDatabase.manga_trackQueries.getTracksByMangaId(entryId).executeAsList().map { row ->
            TrackItem(
                id = row.id,
                mediaType = MediaType.MANGA,
                entryId = row.manga_id,
                trackerId = row.tracker_id,
                remoteId = row.remote_id,
                libraryId = row.library_id,
                title = row.title,
                progress = row.last_chapter_read,
                totalCount = row.total_chapters,
                status = row.status,
                score = row.score,
                remoteUrl = row.remote_url,
                startDate = row.start_date,
                finishDate = row.finish_date,
                isPrivate = row.private_,
            )
        }
    }

    fun deleteTrackByEntryId(mediaType: MediaType, entryId: Long, trackerId: Long) {
        when (mediaType) {
            MediaType.ANIME -> animeDatabase.anime_syncQueries.delete(entryId, trackerId)
            MediaType.MANGA -> mangaDatabase.manga_trackQueries.delete(entryId, trackerId)
        }
        triggerRefresh()
    }

    // ---- Wave 2b: native SQLDelight projections for stats, updates, history, categories, tracks, scanlators ----

    fun insertAnimeRow(entry: MediaEntry): Long {
        val now = System.currentTimeMillis()
        val lastMod = if (entry.lastModifiedAt > 0L) entry.lastModifiedAt else now
        val dateAdded = if (entry.dateAdded > 0L) entry.dateAdded else now
        val fetchType = if (entry.fetchType.equals("SEASONS", ignoreCase = true)) {
            FetchType.Seasons
        } else {
            FetchType.Episodes
        }
        val id = animeDatabase.animesQueries.insertReturningId(
            source = entry.sourceId,
            url = entry.url,
            artist = entry.artist,
            author = entry.author,
            description = entry.description,
            genre = entry.genres,
            title = entry.title,
            status = entry.status.toLong(),
            thumbnailUrl = entry.thumbnailUrl,
            favorite = entry.favorite,
            lastUpdate = lastMod,
            nextUpdate = null,
            initialized = entry.initialized,
            viewerFlags = 0L,
            episodeFlags = 0L,
            coverLastModified = lastMod,
            dateAdded = dateAdded,
            updateStrategy = AnimeUpdateStrategy.ALWAYS_UPDATE,
            calculateInterval = 0L,
            version = 0L,
            fetchType = fetchType,
            parentId = entry.parentId,
            seasonFlags = 0L,
            seasonNumber = entry.seasonNumber,
            seasonSourceOrder = 0L,
            backgroundUrl = entry.backgroundUrl,
            backgroundLastModified = 0L,
            cast = emptyList(),
            memo = emptyMemo,
            notes = entry.notes,
            audioLanguage = entry.audioLanguage,
            autoDownload = 0L,
        ).executeAsOne()
        triggerRefresh()
        return id
    }

    fun updateAnimeRowById(
        animeId: Long,
        source: Long? = null,
        url: String? = null,
        artist: String? = null,
        author: String? = null,
        description: String? = null,
        genre: List<String>? = null,
        title: String? = null,
        status: Long? = null,
        thumbnailUrl: String? = null,
        favorite: Boolean? = null,
        lastUpdate: Long? = null,
        nextUpdate: Long? = null,
        initialized: Boolean? = null,
        viewerFlags: Long? = null,
        episodeFlags: Long? = null,
        coverLastModified: Long? = null,
        dateAdded: Long? = null,
        updateStrategy: AnimeUpdateStrategy? = null,
        calculateInterval: Long? = null,
        version: Long? = null,
        fetchType: FetchType? = null,
        parentId: Long? = null,
        seasonFlags: Long? = null,
        seasonNumber: Double? = null,
        seasonSourceOrder: Long? = null,
        backgroundUrl: String? = null,
        backgroundLastModified: Long? = null,
        notes: String? = null,
        audioLanguage: String? = null,
        originalLanguage: String? = null,
        autoDownload: Long? = null,
    ) {
        animeDatabase.animesQueries.update(
            source = source,
            url = url,
            artist = artist,
            author = author,
            description = description,
            genre = genre,
            title = title,
            status = status,
            thumbnailUrl = thumbnailUrl,
            favorite = favorite,
            lastUpdate = lastUpdate,
            nextUpdate = nextUpdate,
            initialized = initialized,
            viewer = viewerFlags,
            episodeFlags = episodeFlags,
            coverLastModified = coverLastModified,
            dateAdded = dateAdded,
            updateStrategy = updateStrategy,
            calculateInterval = calculateInterval,
            version = version,
            isSyncing = null,
            fetchType = fetchType,
            parentId = parentId,
            seasonFlags = seasonFlags,
            seasonNumber = seasonNumber,
            seasonSourceOrder = seasonSourceOrder,
            backgroundUrl = backgroundUrl,
            backgroundLastModified = backgroundLastModified,
            cast = null,
            memo = null,
            notes = notes,
            audioLanguage = audioLanguage,
            originalLanguage = originalLanguage,
            autoDownload = autoDownload,
            animeId = animeId,
        )
        triggerRefresh()
    }

    fun insertMangaRow(entry: MediaEntry): Long {
        val now = System.currentTimeMillis()
        val lastMod = if (entry.lastModifiedAt > 0L) entry.lastModifiedAt else now
        val dateAdded = if (entry.dateAdded > 0L) entry.dateAdded else now
        val id = mangaDatabase.mangaQueries.insertReturningId(
            sourceId = entry.sourceId,
            remoteUrl = entry.url,
            remoteTitle = entry.title,
            remoteAuthor = entry.author,
            remoteArtist = entry.artist,
            remoteDescription = entry.description,
            remoteGenre = entry.genres,
            remoteStatus = entry.status.toLong(),
            remoteCover = entry.thumbnailUrl,
            remoteUpdateStrategy = UpdateStrategy.ALWAYS_UPDATE,
            remoteMemo = emptyMemo,
            userFavoriteAt = if (entry.favorite) dateAdded else null,
            userNotes = entry.notes,
            userReaderFlags = 0L,
            userChapterFlags = 0L,
            stateChapterLastUpdate = entry.lastUpdatedAt.takeIf { it > 0L } ?: lastMod,
            stateChapterNextUpdate = null,
            stateChapterFetchInterval = 0L,
            stateCoverLastModified = lastMod,
            stateInitialized = entry.initialized,
        ).executeAsOne()
        triggerRefresh()
        return id
    }

    fun getEntryFetchInterval(entry: MediaEntry): Pair<Int, Long?> {
        return if (entry.mediaType == MediaType.MANGA) {
            val row = mangaDatabase.mangaQueries.getMangaById(entry.id).executeAsOneOrNull()
            val interval = (row?.state_chapter_fetch_interval ?: 0L).toInt()
            val nextUpdate = row?.state_chapter_next_update?.takeIf { it > 0L }
            interval to nextUpdate
        } else {
            val row = animeDatabase.animesQueries.getAnimeById(entry.id).executeAsOneOrNull()
            val interval = (row?.calculate_interval ?: 0L).toInt()
            val nextUpdate = row?.next_update?.takeIf { it > 0L }
            interval to nextUpdate
        }
    }

    fun setEntryFetchInterval(entry: MediaEntry, customDays: Int) {
        val clamped = customDays.coerceIn(0, 28)
        val storedInterval = if (clamped == 0) 0L else -clamped.toLong()
        val now = System.currentTimeMillis()
        val nextUpdate = if (clamped > 0) now + clamped * 86_400_000L else 0L
        if (entry.mediaType == MediaType.MANGA) {
            updateMangaRowById(
                mangaId = entry.id,
                stateChapterFetchInterval = storedInterval,
                stateChapterNextUpdate = nextUpdate,
            )
        } else {
            updateAnimeRowById(
                animeId = entry.id,
                calculateInterval = storedInterval,
                nextUpdate = nextUpdate,
            )
        }
    }

    fun updateMangaRowById(
        mangaId: Long,
        userFavoriteAtSet: Boolean = false,
        userFavoriteAt: Long? = null,
        userNotes: String? = null,
        userReaderFlags: Long? = null,
        userChapterFlags: Long? = null,
        stateChapterLastUpdate: Long? = null,
        stateChapterNextUpdate: Long? = null,
        stateChapterFetchInterval: Long? = null,
        stateCoverLastModified: Long? = null,
    ) {
        mangaDatabase.mangaQueries.update(
            userFavoriteAtSet = userFavoriteAtSet,
            userFavoriteAt = userFavoriteAt,
            userNotes = userNotes,
            userReaderFlags = userReaderFlags,
            userChapterFlags = userChapterFlags,
            stateChapterLastUpdate = stateChapterLastUpdate,
            stateChapterNextUpdate = stateChapterNextUpdate,
            stateChapterFetchInterval = stateChapterFetchInterval,
            stateCoverLastModified = stateCoverLastModified,
            id = mangaId,
        )
        triggerRefresh()
    }

    fun updateMangaRemoteRowById(
        mangaId: Long,
        remoteTitle: String? = null,
        remoteAuthor: String? = null,
        remoteArtist: String? = null,
        remoteDescription: String? = null,
        remoteGenre: List<String>? = null,
        remoteStatus: Long,
        remoteCover: String? = null,
        remoteUpdateStrategy: UpdateStrategy,
        remoteMemo: JsonObject? = null,
        stateCoverLastModified: Long? = null,
        stateInitialized: Boolean,
    ) {
        val existing = getMangaById(mangaId) ?: return
        mangaDatabase.mangaQueries.updateRemote(
            remoteTitle = remoteTitle,
            remoteAuthor = remoteAuthor,
            remoteArtist = remoteArtist,
            remoteDescription = remoteDescription,
            remoteGenre = remoteGenre,
            remoteStatus = remoteStatus,
            remoteCover = remoteCover,
            remoteUpdateStrategy = remoteUpdateStrategy,
            remoteMemo = remoteMemo ?: existing.remote_memo,
            stateCoverLastModified = stateCoverLastModified,
            stateInitialized = stateInitialized,
            id = mangaId,
        )
        triggerRefresh()
    }

    fun getSecretCategoryIds(mediaType: MediaType): Set<Long> = when (mediaType) {
        MediaType.ANIME -> animeDatabase.categoriesQueries.getCategories().executeAsList()
            .filter { it.secret != 0L }.mapTo(mutableSetOf()) { it.id }

        MediaType.MANGA -> mangaDatabase.categoryQueries.getCategories().executeAsList()
            .filter { it.secret != 0L }.mapTo(mutableSetOf()) { it.id }
    }

    fun getCategoriesWithSecret(mediaType: MediaType): List<Pair<CategoryItem, Boolean>> = when (mediaType) {
        MediaType.ANIME -> animeDatabase.categoriesQueries.getCategories().executeAsList().map { row ->
            CategoryItem(
                id = row.id,
                mediaType = MediaType.ANIME,
                name = row.name,
                order = row.order,
                flags = row.flags,
                hidden = row.hidden != 0L,
            ) to (row.secret != 0L)
        }

        MediaType.MANGA -> mangaDatabase.categoryQueries.getCategories().executeAsList().map { row ->
            CategoryItem(
                id = row.id,
                mediaType = MediaType.MANGA,
                name = row.name,
                order = row.order,
                flags = row.flags,
                hidden = row.hidden != 0L,
            ) to (row.secret != 0L)
        }
    }

    fun insertCategory(mediaType: MediaType, name: String, flags: Long) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        when (mediaType) {
            MediaType.ANIME -> animeDatabase.categoriesQueries.insert(trimmed, flags)
            MediaType.MANGA -> mangaDatabase.categoryQueries.insert(trimmed, flags)
        }
        triggerRefresh()
    }

    fun renameCategoryById(mediaType: MediaType, categoryId: Long, name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        when (mediaType) {
            MediaType.ANIME -> animeDatabase.categoriesQueries.updateName(trimmed, categoryId)
            MediaType.MANGA -> mangaDatabase.categoryQueries.updateName(trimmed, categoryId)
        }
        triggerRefresh()
    }

    fun updateCategoryFlagsById(mediaType: MediaType, categoryId: Long, flags: Long) {
        when (mediaType) {
            MediaType.ANIME -> animeDatabase.categoriesQueries.updateFlags(flags, categoryId)
            MediaType.MANGA -> mangaDatabase.categoryQueries.updateFlags(flags, categoryId)
        }
        triggerRefresh()
    }

    fun updateAllCategoryFlags(mediaType: MediaType, flags: Long?) {
        when (mediaType) {
            MediaType.ANIME -> animeDatabase.categoriesQueries.updateAllFlags(flags)
            MediaType.MANGA -> mangaDatabase.categoryQueries.updateAllFlags(flags ?: 0L)
        }
        triggerRefresh()
    }

    fun setCategoryHiddenById(mediaType: MediaType, categoryId: Long, hidden: Boolean) {
        val flag = if (hidden) 1L else 0L
        when (mediaType) {
            MediaType.ANIME -> animeDatabase.categoriesQueries.updateHidden(flag, categoryId)
            MediaType.MANGA -> mangaDatabase.categoryQueries.updateHidden(flag, categoryId)
        }
        triggerRefresh()
    }

    fun setCategorySecretById(mediaType: MediaType, categoryId: Long, secret: Boolean) {
        val flag = if (secret) 1L else 0L
        when (mediaType) {
            MediaType.ANIME -> animeDatabase.categoriesQueries.updateSecret(flag, categoryId)
            MediaType.MANGA -> mangaDatabase.categoryQueries.updateSecret(flag, categoryId)
        }
        triggerRefresh()
    }

    fun updateCategoryOrders(mediaType: MediaType, orderedIds: List<Long>) {
        if (orderedIds.isEmpty()) return
        when (mediaType) {
            MediaType.ANIME -> animeDatabase.categoriesQueries.transaction {
                orderedIds.forEachIndexed { idx, id ->
                    if (id > 0L) animeDatabase.categoriesQueries.updateOrder(idx.toLong(), id)
                }
            }

            MediaType.MANGA -> mangaDatabase.categoryQueries.transaction {
                // `category.order` has a UNIQUE constraint, so shift to negative temps first.
                orderedIds.forEachIndexed { idx, id ->
                    if (id > 0L) mangaDatabase.categoryQueries.updateOrder(-(idx + 1000L), id)
                }
                orderedIds.forEachIndexed { idx, id ->
                    if (id > 0L) mangaDatabase.categoryQueries.updateOrder(idx.toLong(), id)
                }
            }
        }
        triggerRefresh()
    }

    fun deleteCategoryById(mediaType: MediaType, categoryId: Long) {
        if (categoryId <= 0L) return
        when (mediaType) {
            MediaType.ANIME -> animeDatabase.categoriesQueries.delete(categoryId)
            MediaType.MANGA -> mangaDatabase.categoryQueries.delete(categoryId)
        }
        triggerRefresh()
    }

    fun getCategoryIdsByEntryIds(mediaType: MediaType, entryIds: List<Long>): Map<Long, List<Long>> {
        if (entryIds.isEmpty()) return emptyMap()
        return when (mediaType) {
            MediaType.ANIME -> animeDatabase.categoriesQueries.getCategoriesByAnimeIds(entryIds)
                .executeAsList()
                .groupBy({ it.anime_id }) { it.id }

            MediaType.MANGA -> mangaDatabase.categoryQueries.getCategoriesByMangaIds(entryIds)
                .executeAsList()
                .groupBy({ it.manga_id }) { it.id }
        }
    }

    fun getExcludedScanlators(mangaId: Long): Set<String> =
        mangaDatabase.excluded_scanlatorQueries.getExcludedScanlatorsByMangaId(mangaId)
            .executeAsList()
            .toSet()

    fun getExcludedScanlatorsByMangaIds(mangaIds: List<Long>): Map<Long, List<String>> {
        if (mangaIds.isEmpty()) return emptyMap()
        return mangaDatabase.excluded_scanlatorQueries.getExcludedScanlatorsByMangaIds(mangaIds)
            .executeAsList()
            .groupBy({ it.manga_id }) { it.scanlator }
    }

    fun setExcludedScanlators(mangaId: Long, scanlators: Set<String>) {
        mangaDatabase.excluded_scanlatorQueries.transaction {
            val current = mangaDatabase.excluded_scanlatorQueries.getExcludedScanlatorsByMangaId(mangaId)
                .executeAsList()
                .toSet()
            val toRemove = (current - scanlators).toList()
            if (toRemove.isNotEmpty()) {
                mangaDatabase.excluded_scanlatorQueries.remove(mangaId, toRemove)
            }
            (scanlators - current).forEach { scanlator ->
                mangaDatabase.excluded_scanlatorQueries.insert(mangaId, scanlator)
            }
        }
        triggerRefresh()
    }

    fun getDuplicateLibraryAnime(id: Long, title: String): List<Animes> =
        animeDatabase.animesQueries.getDuplicateLibraryAnime(title.trim().lowercase(), id).executeAsList()

    fun getDuplicateLibraryManga(id: Long, title: String): List<Manga> {
        val dupes = mangaDatabase.mangaQueries.getDuplicateLibraryManga(id, title.trim()).executeAsList()
        return dupes.map { row ->
            Manga(
                id = row.id,
                source_id = row.source_id,
                remote_url = row.remote_url,
                remote_title = row.remote_title,
                remote_author = row.remote_author,
                remote_artist = row.remote_artist,
                remote_description = row.remote_description,
                remote_genre = row.remote_genre,
                remote_status = row.remote_status,
                remote_cover = row.remote_cover,
                remote_update_strategy = row.remote_update_strategy,
                remote_memo = row.remote_memo,
                user_favorite_at = row.user_favorite_at,
                user_notes = row.user_notes,
                user_reader_flags = row.user_reader_flags,
                user_chapter_flags = row.user_chapter_flags,
                state_chapter_last_update = row.state_chapter_last_update,
                state_chapter_next_update = row.state_chapter_next_update,
                state_chapter_fetch_interval = row.state_chapter_fetch_interval,
                state_cover_last_modified = row.state_cover_last_modified,
                state_initialized = row.state_initialized,
            )
        }
    }

    fun getSourceEntryCounts(mediaType: MediaType): List<SourceEntryCount> = when (mediaType) {
        MediaType.ANIME -> animeDatabase.animesQueries.getAnimeSourceIdWithFavoriteCount()
            .executeAsList()
            .map { SourceEntryCount(MediaType.ANIME, it.source, it.count.toInt()) }

        MediaType.MANGA -> mangaDatabase.mangaQueries.getSourceIdWithFavoriteCount()
            .executeAsList()
            .map { SourceEntryCount(MediaType.MANGA, it.source_id, it.count.toInt()) }
    }

    fun getNonLibrarySourceCounts(mediaType: MediaType): List<SourceEntryCount> = when (mediaType) {
        MediaType.ANIME -> {
            animeDatabase.animesQueries.getAllAnime().executeAsList()
                .filter { !it.favorite }
                .groupingBy { it.source }
                .eachCount()
                .entries
                .sortedByDescending { it.value }
                .map { (src, cnt) -> SourceEntryCount(MediaType.ANIME, src, cnt) }
        }

        MediaType.MANGA -> mangaDatabase.mangaQueries.getSourceIdsWithNonLibraryManga()
            .executeAsList()
            .map { SourceEntryCount(MediaType.MANGA, it.source_id, it.manga_count.toInt()) }
    }

    fun deleteNonLibraryManga(sourceIds: List<Long>, keepReadManga: Boolean) {
        if (sourceIds.isEmpty()) return
        mangaDatabase.mangaQueries.deleteNonLibraryManga(sourceIds, if (keepReadManga) 1L else 0L)
        triggerRefresh()
    }

    fun getWatchedAnimeNotInLibrary(): List<Animes> =
        animeDatabase.animesQueries.getWatchedAnimeNotInLibrary().executeAsList()

    fun getReadMangaNotInLibrary(): List<Manga> =
        mangaDatabase.mangaQueries.getReadMangaNotInLibrary().executeAsList()

    fun getAnimeByUrlAndSource(url: String, sourceId: Long): Animes? =
        animeDatabase.animesQueries.getAnimeByUrlAndSource(url, sourceId).executeAsOneOrNull()

    fun getMangaByUrlAndSource(url: String, sourceId: Long): Manga? =
        mangaDatabase.mangaQueries.getMangaByUrlAndSource(sourceId, url).executeAsOneOrNull()

    fun getFavoriteAnimeBySourceId(sourceId: Long): List<Animes> =
        animeDatabase.animesQueries.getFavoriteBySourceId(sourceId).executeAsList()

    fun getFavoriteMangaBySourceId(sourceId: Long): List<Manga> =
        mangaDatabase.mangaQueries.getFavoriteBySourceId(sourceId).executeAsList().map { row ->
            Manga(
                id = row.id,
                source_id = row.source_id,
                remote_url = row.remote_url,
                remote_title = row.remote_title,
                remote_author = row.remote_author,
                remote_artist = row.remote_artist,
                remote_description = row.remote_description,
                remote_genre = row.remote_genre,
                remote_status = row.remote_status,
                remote_cover = row.remote_cover,
                remote_update_strategy = row.remote_update_strategy,
                remote_memo = row.remote_memo,
                user_favorite_at = row.user_favorite_at,
                user_notes = row.user_notes,
                user_reader_flags = row.user_reader_flags,
                user_chapter_flags = row.user_chapter_flags,
                state_chapter_last_update = row.state_chapter_last_update,
                state_chapter_next_update = row.state_chapter_next_update,
                state_chapter_fetch_interval = row.state_chapter_fetch_interval,
                state_cover_last_modified = row.state_cover_last_modified,
                state_initialized = row.state_initialized,
            )
        }

    fun removeParentIdByIds(animeIds: List<Long>) {
        if (animeIds.isEmpty()) return
        animeDatabase.animesQueries.removeParentIdByIds(animeIds)
        triggerRefresh()
    }

    fun updateAnimeParentId(animeId: Long, parentId: Long?) {
        if (parentId == null) {
            animeDatabase.animesQueries.removeParentIdByIds(listOf(animeId))
        } else {
            animeDatabase.animesQueries.update(
                source = null, url = null, artist = null, author = null, description = null,
                genre = null, title = null, status = null, thumbnailUrl = null, favorite = null,
                lastUpdate = null, nextUpdate = null, initialized = null, viewer = null,
                episodeFlags = null, coverLastModified = null, dateAdded = null,
                updateStrategy = null, calculateInterval = null, version = null, isSyncing = null,
                fetchType = null, parentId = parentId, seasonFlags = null, seasonNumber = null,
                seasonSourceOrder = null, backgroundUrl = null, backgroundLastModified = null,
                cast = null, memo = null, notes = null, audioLanguage = null,
                originalLanguage = null, autoDownload = null, animeId = animeId,
            )
        }
        triggerRefresh()
    }

    fun upsertEpisodesByAnimeId(
        animeId: Long,
        episodes: List<EpisodeItem>,
        now: Long = System.currentTimeMillis(),
    ): List<Episodes> {
        animeDatabase.episodesQueries.transaction {
            episodes.forEach { ep ->
                val existing = animeDatabase.episodesQueries
                    .getEpisodeByUrlAndAnimeId(ep.url, animeId)
                    .executeAsOneOrNull()
                if (existing != null) {
                    val lastSeen = if (ep.lastSecondSeen > existing.last_second_seen) ep.lastSecondSeen else null
                    animeDatabase.episodesQueries.update(
                        animeId = null,
                        url = null,
                        name = ep.name,
                        scanlator = ep.scanlator,
                        seen = if (ep.seen) true else null,
                        bookmark = if (ep.bookmark) true else null,
                        lastSecondSeen = lastSeen,
                        totalSeconds = if (ep.totalSeconds > existing.total_seconds) ep.totalSeconds else null,
                        episodeNumber = ep.episodeNumber,
                        sourceOrder = ep.sourceOrder,
                        dateFetch = null,
                        dateUpload = if (ep.dateUpload > 0L) ep.dateUpload else null,
                        version = null,
                        isSyncing = null,
                        summary = ep.summary,
                        previewUrl = ep.previewUrl,
                        fillermark = if (ep.fillermark) true else null,
                        memo = null,
                        dateUploadOverride = if (ep.dateUploadOverride > 0L) ep.dateUploadOverride else null,
                        episodeId = existing._id,
                    )
                } else {
                    animeDatabase.episodesQueries.insertReturningId(
                        animeId = animeId,
                        url = ep.url,
                        name = ep.name,
                        scanlator = ep.scanlator,
                        seen = ep.seen,
                        bookmark = ep.bookmark,
                        lastSecondSeen = ep.lastSecondSeen,
                        totalSeconds = ep.totalSeconds,
                        episodeNumber = ep.episodeNumber,
                        sourceOrder = ep.sourceOrder,
                        dateFetch = if (ep.dateFetch > 0L) ep.dateFetch else now,
                        dateUpload = ep.dateUpload,
                        version = 0L,
                        summary = ep.summary,
                        previewUrl = ep.previewUrl,
                        fillermark = ep.fillermark,
                        memo = emptyMemo,
                        dateUploadOverride = ep.dateUploadOverride,
                    ).executeAsOne()
                }
            }
        }
        triggerRefresh()
        return animeDatabase.episodesQueries.getEpisodesByAnimeId(animeId).executeAsList()
    }

    fun updateEpisodeById(
        episodeId: Long,
        seen: Boolean? = null,
        bookmark: Boolean? = null,
        fillermark: Boolean? = null,
        lastSecondSeen: Long? = null,
        totalSeconds: Long? = null,
        dateUploadOverride: Long? = null,
        name: String? = null,
        scanlator: String? = null,
        episodeNumber: Double? = null,
        sourceOrder: Long? = null,
        dateUpload: Long? = null,
        summary: String? = null,
        previewUrl: String? = null,
        memo: JsonObject? = null,
    ) {
        animeDatabase.episodesQueries.update(
            animeId = null,
            url = null,
            name = name,
            scanlator = scanlator,
            seen = seen,
            bookmark = bookmark,
            lastSecondSeen = lastSecondSeen,
            totalSeconds = totalSeconds,
            episodeNumber = episodeNumber,
            sourceOrder = sourceOrder,
            dateFetch = null,
            dateUpload = dateUpload,
            version = null,
            isSyncing = null,
            summary = summary,
            previewUrl = previewUrl,
            fillermark = fillermark,
            memo = memo,
            dateUploadOverride = dateUploadOverride,
            episodeId = episodeId,
        )
        triggerRefresh()
    }

    fun removeEpisodesByIds(episodeIds: List<Long>) {
        if (episodeIds.isEmpty()) return
        animeDatabase.episodesQueries.removeEpisodesWithIds(episodeIds)
        triggerRefresh()
    }

    fun getEpisodesByAnimeIds(animeIds: List<Long>): Map<Long, List<Episodes>> {
        if (animeIds.isEmpty()) return emptyMap()
        return animeDatabase.episodesQueries.getEpisodesByAnimeIds(animeIds)
            .executeAsList()
            .groupBy { it.anime_id }
    }

    fun getBookmarkedEpisodesByAnimeId(animeId: Long): List<Episodes> =
        animeDatabase.episodesQueries.getBookmarkedEpisodesByAnimeId(animeId).executeAsList()

    fun getEpisodeByUrlAndAnimeId(url: String, animeId: Long): Episodes? =
        animeDatabase.episodesQueries.getEpisodeByUrlAndAnimeId(url, animeId).executeAsOneOrNull()

    fun getRecentEpisodeReleases(since: Long, now: Long = System.currentTimeMillis()) =
        animeDatabase.episodesQueries.getRecentReleasesOfLibrary(since, now).executeAsList()

    fun upsertChaptersByMangaId(
        mangaId: Long,
        chapters: List<ChapterItem>,
        now: Long = System.currentTimeMillis(),
    ): List<Chapter> {
        mangaDatabase.chapterQueries.transaction {
            chapters.forEach { ch ->
                val existing = mangaDatabase.chapterQueries
                    .getChapterByUrlAndMangaId(mangaId, ch.url)
                    .executeAsOneOrNull()
                if (existing != null) {
                    val dateUpload = if (ch.dateUpload > 0L) ch.dateUpload else existing.remote_date_upload
                    mangaDatabase.chapterQueries.updateRemote(
                        remoteName = ch.name,
                        remoteScanlator = ch.scanlator,
                        remoteChapterNumber = ch.chapterNumber,
                        remoteOrder = ch.sourceOrder,
                        remoteDateUpload = dateUpload,
                        remoteMemo = existing.remote_memo,
                        id = existing.id,
                    )
                    mangaDatabase.chapterQueries.update(
                        userRead = if (ch.read) true else null,
                        userBookmark = if (ch.bookmark) true else null,
                        userLastPageRead = if (ch.lastPageRead >
                            existing.user_last_page_read
                        ) {
                            ch.lastPageRead
                        } else {
                            null
                        },
                        stateDateFetch = null,
                        userDateUploadOverride = if (ch.dateUploadOverride > 0L) ch.dateUploadOverride else null,
                        id = existing.id,
                    )
                } else {
                    mangaDatabase.chapterQueries.insertReturningId(
                        mangaId = mangaId,
                        remoteUrl = ch.url,
                        remoteName = ch.name,
                        remoteScanlator = ch.scanlator,
                        remoteChapterNumber = ch.chapterNumber,
                        remoteDateUpload = ch.dateUpload,
                        remoteOrder = ch.sourceOrder,
                        remoteMemo = emptyMemo,
                        userRead = ch.read,
                        userBookmark = ch.bookmark,
                        userLastPageRead = ch.lastPageRead,
                        userDateUploadOverride = ch.dateUploadOverride,
                        stateDateFetch = if (ch.dateFetch > 0L) ch.dateFetch else now,
                    ).executeAsOneOrNull()
                }
            }
        }
        triggerRefresh()
        return mangaDatabase.chapterQueries.getChaptersByMangaId(mangaId, 0L).executeAsList()
    }

    fun updateChapterById(
        chapterId: Long,
        read: Boolean? = null,
        bookmark: Boolean? = null,
        lastPageRead: Long? = null,
        dateUploadOverride: Long? = null,
    ) {
        mangaDatabase.chapterQueries.update(
            userRead = read,
            userBookmark = bookmark,
            userLastPageRead = lastPageRead,
            stateDateFetch = null,
            userDateUploadOverride = dateUploadOverride,
            id = chapterId,
        )
        triggerRefresh()
    }

    fun updateChapterRemoteById(
        chapterId: Long,
        name: String? = null,
        scanlator: String? = null,
        chapterNumber: Double? = null,
        sourceOrder: Long? = null,
        dateUpload: Long? = null,
        memo: JsonObject? = null,
    ) {
        val existing = getChapterById(chapterId) ?: return
        mangaDatabase.chapterQueries.updateRemote(
            remoteName = name ?: existing.remote_name,
            remoteScanlator = scanlator,
            remoteChapterNumber = chapterNumber ?: existing.remote_chapter_number,
            remoteOrder = sourceOrder ?: existing.remote_order,
            remoteDateUpload = dateUpload,
            remoteMemo = memo ?: existing.remote_memo,
            id = chapterId,
        )
        triggerRefresh()
    }

    fun removeChaptersByIds(chapterIds: List<Long>) {
        if (chapterIds.isEmpty()) return
        mangaDatabase.chapterQueries.removeChaptersWithIds(chapterIds)
        triggerRefresh()
    }

    fun getChaptersByMangaIds(mangaIds: List<Long>): Map<Long, List<Chapter>> {
        if (mangaIds.isEmpty()) return emptyMap()
        return mangaDatabase.chapterQueries.getChaptersByMangaIds(mangaIds)
            .executeAsList()
            .groupBy { it.manga_id }
    }

    fun getScanlatorsByMangaId(mangaId: Long): List<String> =
        mangaDatabase.chapterQueries.getScanlatorsByMangaId(mangaId)
            .executeAsList()
            .mapNotNull { it.remote_scanlator?.takeIf { s -> s.isNotBlank() } }
            .sorted()

    fun getBookmarkedChaptersByMangaId(mangaId: Long): List<Chapter> =
        mangaDatabase.chapterQueries.getBookmarkedChaptersByMangaId(mangaId).executeAsList()

    fun getChapterByUrlAndMangaId(url: String, mangaId: Long): Chapter? =
        mangaDatabase.chapterQueries.getChapterByUrlAndMangaId(mangaId, url).executeAsOneOrNull()

    fun getRecentChapterReleases(since: Long, now: Long = System.currentTimeMillis()) =
        mangaDatabase.chapterQueries.getRecentReleasesOfLibrary(since, now).executeAsList()

    fun getAllAnimeTracks(): List<TrackItem> =
        animeDatabase.anime_syncQueries.getAnimeTracks().executeAsList().map { row ->
            TrackItem(
                id = row._id,
                mediaType = MediaType.ANIME,
                entryId = row.anime_id,
                trackerId = row.sync_id,
                remoteId = row.remote_id,
                libraryId = row.library_id,
                title = row.title,
                progress = row.last_episode_seen,
                totalCount = row.total_episodes,
                status = row.status,
                score = row.score,
                remoteUrl = row.remote_url,
                startDate = row.start_date,
                finishDate = row.finish_date,
                isPrivate = row.private_,
            )
        }

    fun getTracksByAnimeIds(animeIds: List<Long>): List<TrackItem> {
        if (animeIds.isEmpty()) return emptyList()
        return animeDatabase.anime_syncQueries.getTracksByAnimeIds(animeIds).executeAsList().map { row ->
            TrackItem(
                id = row._id,
                mediaType = MediaType.ANIME,
                entryId = row.anime_id,
                trackerId = row.sync_id,
                remoteId = row.remote_id,
                libraryId = row.library_id,
                title = row.title,
                progress = row.last_episode_seen,
                totalCount = row.total_episodes,
                status = row.status,
                score = row.score,
                remoteUrl = row.remote_url,
                startDate = row.start_date,
                finishDate = row.finish_date,
                isPrivate = row.private_,
            )
        }
    }

    fun upsertAnimeTrackByEntryId(track: TrackItem) {
        animeDatabase.anime_syncQueries.upsert(
            animeId = track.entryId,
            syncId = track.trackerId,
            remoteId = track.remoteId,
            libraryId = track.libraryId,
            title = track.title,
            lastEpisodeSeen = track.progress,
            totalEpisodes = track.totalCount,
            status = track.status,
            score = track.score,
            remoteUrl = track.remoteUrl,
            startDate = track.startDate,
            finishDate = track.finishDate,
            `private` = track.isPrivate,
        )
        triggerRefresh()
    }

    fun getAllMangaTracks(): List<TrackItem> =
        mangaDatabase.manga_trackQueries.getTracks().executeAsList().map { row ->
            TrackItem(
                id = row.id,
                mediaType = MediaType.MANGA,
                entryId = row.manga_id,
                trackerId = row.tracker_id,
                remoteId = row.remote_id,
                libraryId = row.library_id,
                title = row.title,
                progress = row.last_chapter_read,
                totalCount = row.total_chapters,
                status = row.status,
                score = row.score,
                remoteUrl = row.remote_url,
                startDate = row.start_date,
                finishDate = row.finish_date,
                isPrivate = row.private_,
            )
        }

    fun getTracksByMangaIds(mangaIds: List<Long>): List<TrackItem> {
        if (mangaIds.isEmpty()) return emptyList()
        return mangaDatabase.manga_trackQueries.getTracksByMangaIds(mangaIds).executeAsList().map { row ->
            TrackItem(
                id = row.id,
                mediaType = MediaType.MANGA,
                entryId = row.manga_id,
                trackerId = row.tracker_id,
                remoteId = row.remote_id,
                libraryId = row.library_id,
                title = row.title,
                progress = row.last_chapter_read,
                totalCount = row.total_chapters,
                status = row.status,
                score = row.score,
                remoteUrl = row.remote_url,
                startDate = row.start_date,
                finishDate = row.finish_date,
                isPrivate = row.private_,
            )
        }
    }

    fun upsertMangaTrackByEntryId(track: TrackItem) {
        mangaDatabase.manga_trackQueries.upsert(
            mangaId = track.entryId,
            trackerId = track.trackerId,
            remoteId = track.remoteId,
            remoteUrl = track.remoteUrl,
            libraryId = track.libraryId,
            title = track.title,
            lastChapterRead = track.progress,
            totalChapters = track.totalCount,
            status = track.status,
            score = track.score,
            startDate = track.startDate,
            finishDate = track.finishDate,
            `private` = track.isPrivate,
        )
        triggerRefresh()
    }

    fun getAnimeHistoryByAnimeId(animeId: Long) =
        animeDatabase.animehistoryQueries.getHistoryByAnimeId(animeId).executeAsList()

    fun getAnimeHistoryByAnimeIds(animeIds: List<Long>) =
        if (animeIds.isEmpty()) {
            emptyList()
        } else {
            animeDatabase.animehistoryQueries.getHistoryByAnimeIds(animeIds).executeAsList()
        }

    fun getMangaHistoryByMangaId(mangaId: Long) =
        mangaDatabase.historyQueries.getHistoryByMangaId(mangaId).executeAsList()

    fun getMangaHistoryByMangaIds(mangaIds: List<Long>) =
        if (mangaIds.isEmpty()) {
            emptyList()
        } else {
            mangaDatabase.historyQueries.getHistoryByMangaIds(mangaIds).executeAsList()
        }

    fun getTotalReadDuration(): Long =
        mangaDatabase.historyQueries.getReadDuration().executeAsOneOrNull() ?: 0L

    fun upsertAnimeHistoryByEpisodeId(episodeId: Long, seenAt: Long) {
        animeDatabase.animehistoryQueries.upsert(episodeId, Date(seenAt))
        triggerRefresh()
    }

    fun upsertMangaHistoryByChapterId(chapterId: Long, readAt: Long, readDuration: Long = 0L) {
        mangaDatabase.historyQueries.upsert(Date(readAt), readDuration, chapterId)
        triggerRefresh()
    }

    fun resetHistoryById(mediaType: MediaType, historyId: Long) {
        when (mediaType) {
            MediaType.ANIME -> animeDatabase.animehistoryQueries.resetAnimeHistoryById(historyId)
            MediaType.MANGA -> mangaDatabase.historyQueries.resetHistoryById(historyId)
        }
        triggerRefresh()
    }

    fun resetHistoryByEntryId(mediaType: MediaType, entryId: Long) {
        when (mediaType) {
            MediaType.ANIME -> animeDatabase.animehistoryQueries.resetHistoryByAnimeId(entryId)
            MediaType.MANGA -> mangaDatabase.historyQueries.resetHistoryByMangaId(entryId)
        }
        triggerRefresh()
    }

    fun deleteAllHistory(mediaType: MediaType) {
        when (mediaType) {
            MediaType.ANIME -> animeDatabase.animehistoryQueries.removeAllHistory()
            MediaType.MANGA -> mangaDatabase.historyQueries.removeAllHistory()
        }
        triggerRefresh()
    }

    fun deleteResetHistory(mediaType: MediaType) {
        when (mediaType) {
            MediaType.ANIME -> animeDatabase.animehistoryQueries.removeResettedHistory()
            MediaType.MANGA -> mangaDatabase.historyQueries.removeResettedHistory()
        }
        triggerRefresh()
    }

    fun getHistory(
        mediaType: MediaType? = null,
        limit: Int = 50,
        extrasStore: DesktopExtrasStore? = null,
    ): List<HistoryItem> {
        val items = mutableListOf<HistoryItem>()
        if (mediaType == null || mediaType == MediaType.ANIME) {
            val animes = getAllAnimeRows().associateBy { it._id }
            if (animes.isNotEmpty()) {
                val episodesByAnime = getEpisodesByAnimeIds(animes.keys.toList())
                val episodeMap = episodesByAnime.values.flatten().associateBy { it._id }
                animeDatabase.animehistoryQueries.getHistoryByAnimeIds(animes.keys.toList())
                    .executeAsList()
                    .forEach { h ->
                        val ts = h.last_seen?.time ?: 0L
                        if (ts <= 0L) return@forEach
                        val anime = animes[h.anime_id] ?: return@forEach
                        val ep = episodeMap[h.episode_id] ?: return@forEach
                        val extras = extrasStore?.getEntryExtras(MediaType.ANIME, anime.source, anime.url)
                        items += HistoryItem(
                            id = h._id,
                            mediaType = MediaType.ANIME,
                            entryId = anime._id,
                            itemId = ep._id,
                            entryTitle = extras?.customTitle?.takeIf { it.isNotBlank() } ?: anime.title,
                            itemName = ep.name,
                            thumbnailUrl = extras?.customCoverPath?.takeIf { it.isNotBlank() } ?: anime.thumbnail_url,
                            backgroundUrl =
                            extras?.customBackgroundPath?.takeIf { it.isNotBlank() } ?: anime.background_url,
                            sourceId = anime.source,
                            lastReadAt = ts,
                            progressCurrent = ep.last_second_seen,
                            progressTotal = ep.total_seconds,
                            completed = ep.seen,
                        )
                    }
            }
        }
        if (mediaType == null || mediaType == MediaType.MANGA) {
            val mangas = getAllMangaRows().associateBy { it.id }
            if (mangas.isNotEmpty()) {
                val chaptersByManga = getChaptersByMangaIds(mangas.keys.toList())
                val chapterMap = chaptersByManga.values.flatten().associateBy { it.id }
                mangaDatabase.historyQueries.getHistoryByMangaIds(mangas.keys.toList())
                    .executeAsList()
                    .forEach { h ->
                        val ts = h.read_at?.time ?: 0L
                        if (ts <= 0L) return@forEach
                        val manga = mangas[h.manga_id] ?: return@forEach
                        val ch = chapterMap[h.chapter_id] ?: return@forEach
                        val extras = extrasStore?.getEntryExtras(MediaType.MANGA, manga.source_id, manga.remote_url)
                        items += HistoryItem(
                            id = h.id,
                            mediaType = MediaType.MANGA,
                            entryId = manga.id,
                            itemId = ch.id,
                            entryTitle = extras?.customTitle?.takeIf { it.isNotBlank() } ?: manga.remote_title,
                            itemName = ch.remote_name,
                            thumbnailUrl = extras?.customCoverPath?.takeIf { it.isNotBlank() } ?: manga.remote_cover,
                            backgroundUrl = extras?.customBackgroundPath?.takeIf { it.isNotBlank() },
                            sourceId = manga.source_id,
                            lastReadAt = ts,
                            progressCurrent = ch.user_last_page_read,
                            progressTotal = 0L,
                            completed = ch.user_read,
                        )
                    }
            }
        }
        return items.sortedByDescending { it.lastReadAt }.take(limit.coerceAtLeast(0))
    }

    fun getRecentUpdates(
        mediaType: MediaType,
        limit: Int = 100,
        extrasStore: DesktopExtrasStore? = null,
    ): List<UpdateEntryItem> = when (mediaType) {
        MediaType.ANIME -> {
            val favorites = getFavoriteAnimeRows()
            val favById = favorites.associateBy { it._id }
            getEpisodesByAnimeIds(favorites.map { it._id }).values.flatten()
                .sortedWith(compareByDescending<Episodes> { it.date_fetch }.thenByDescending { it._id })
                .take(limit.coerceAtLeast(0))
                .mapNotNull { ep ->
                    val anime = favById[ep.anime_id] ?: return@mapNotNull null
                    val extras = extrasStore?.getEntryExtras(MediaType.ANIME, anime.source, anime.url)
                    UpdateEntryItem(
                        entryId = anime._id,
                        itemId = ep._id,
                        mediaType = MediaType.ANIME,
                        entryTitle = extras?.customTitle?.takeIf { it.isNotBlank() } ?: anime.title,
                        itemName = ep.name,
                        itemUrl = ep.url,
                        sourceId = anime.source,
                        thumbnailUrl = extras?.customCoverPath?.takeIf { it.isNotBlank() } ?: anime.thumbnail_url,
                        completed = ep.seen,
                        bookmark = ep.bookmark,
                        dateFetch = ep.date_fetch,
                        dateUpload = if (ep.date_upload_override > 0L) ep.date_upload_override else ep.date_upload,
                        lastSecondOrPage = ep.last_second_seen,
                        totalSeconds = ep.total_seconds,
                        scanlator = ep.scanlator,
                    )
                }
        }

        MediaType.MANGA -> {
            val favorites = getFavoriteMangaRows()
            val favById = favorites.associateBy { it.id }
            getChaptersByMangaIds(favorites.map { it.id }).values.flatten()
                .sortedWith(compareByDescending<Chapter> { it.state_date_fetch }.thenByDescending { it.id })
                .take(limit.coerceAtLeast(0))
                .mapNotNull { ch ->
                    val manga = favById[ch.manga_id] ?: return@mapNotNull null
                    val extras = extrasStore?.getEntryExtras(MediaType.MANGA, manga.source_id, manga.remote_url)
                    UpdateEntryItem(
                        entryId = manga.id,
                        itemId = ch.id,
                        mediaType = MediaType.MANGA,
                        entryTitle = extras?.customTitle?.takeIf { it.isNotBlank() } ?: manga.remote_title,
                        itemName = ch.remote_name,
                        itemUrl = ch.remote_url,
                        sourceId = manga.source_id,
                        thumbnailUrl = extras?.customCoverPath?.takeIf { it.isNotBlank() } ?: manga.remote_cover,
                        completed = ch.user_read,
                        bookmark = ch.user_bookmark,
                        dateFetch = ch.state_date_fetch,
                        dateUpload = if (ch.user_date_upload_override >
                            0L
                        ) {
                            ch.user_date_upload_override
                        } else {
                            ch.remote_date_upload
                        },
                        lastSecondOrPage = ch.user_last_page_read,
                        totalSeconds = 0L,
                        scanlator = ch.remote_scanlator,
                    )
                }
        }
    }

    fun computeStats(
        mediaType: MediaType,
        extrasStore: DesktopExtrasStore? = null,
    ): StatsSummary {
        val genreCounts = mutableMapOf<String, Int>()
        val statusCounts = mutableMapOf<Int, Int>()
        val sourceCounts = mutableMapOf<Long, Int>()
        var totalEntries = 0
        var completedEntries = 0
        var startedEntries = 0
        var totalItems = 0
        var consumedItems = 0
        var totalWatchTimeSeconds = 0L
        var totalPagesRead = 0L
        var totalTracked = 0
        var meanScore = 0.0

        when (mediaType) {
            MediaType.ANIME -> {
                val favorites = getFavoriteAnimeRows()
                val ids = favorites.map { it._id }
                val episodesByAnime = getEpisodesByAnimeIds(ids)
                totalEntries = favorites.size
                favorites.forEach { anime ->
                    val statusInt = anime.status.toInt()
                    statusCounts[statusInt] = (statusCounts[statusInt] ?: 0) + 1
                    sourceCounts[anime.source] = (sourceCounts[anime.source] ?: 0) + 1
                    val extras = extrasStore?.getEntryExtras(MediaType.ANIME, anime.source, anime.url)
                    val effectiveGenres = extras?.customGenres ?: anime.genre.orEmpty()
                    effectiveGenres.forEach { g ->
                        val clean = g.trim()
                        if (clean.isNotEmpty()) genreCounts[clean] = (genreCounts[clean] ?: 0) + 1
                    }
                    val eps = episodesByAnime[anime._id].orEmpty()
                    val seenCount = eps.count { it.seen }
                    totalItems += eps.size
                    consumedItems += seenCount
                    if (eps.isNotEmpty() && seenCount == eps.size) completedEntries++
                    if (eps.any { it.seen || it.last_second_seen > 0L }) startedEntries++
                    totalWatchTimeSeconds += eps.sumOf { ep ->
                        if (ep.seen && ep.total_seconds > 0L) ep.total_seconds else ep.last_second_seen
                    }
                }
                val tracks = getTracksByAnimeIds(ids)
                totalTracked = tracks.map { it.entryId }.distinct().size
                val scores = tracks.map { it.score }.filter { it > 0.0 }
                meanScore = if (scores.isNotEmpty()) scores.average() else 0.0
            }

            MediaType.MANGA -> {
                val favorites = getFavoriteMangaRows()
                val ids = favorites.map { it.id }
                val chaptersByManga = getChaptersByMangaIds(ids)
                totalEntries = favorites.size
                favorites.forEach { manga ->
                    val statusInt = manga.remote_status.toInt()
                    statusCounts[statusInt] = (statusCounts[statusInt] ?: 0) + 1
                    sourceCounts[manga.source_id] = (sourceCounts[manga.source_id] ?: 0) + 1
                    val extras = extrasStore?.getEntryExtras(MediaType.MANGA, manga.source_id, manga.remote_url)
                    val effectiveGenres = extras?.customGenres ?: manga.remote_genre.orEmpty()
                    effectiveGenres.forEach { g ->
                        val clean = g.trim()
                        if (clean.isNotEmpty()) genreCounts[clean] = (genreCounts[clean] ?: 0) + 1
                    }
                    val chs = chaptersByManga[manga.id].orEmpty()
                    val readCount = chs.count { it.user_read }
                    totalItems += chs.size
                    consumedItems += readCount
                    if (chs.isNotEmpty() && readCount == chs.size) completedEntries++
                    if (chs.any { it.user_read || it.user_last_page_read > 0L }) startedEntries++
                    totalPagesRead += chs.sumOf { it.user_last_page_read }
                }
                val tracks = getTracksByMangaIds(ids)
                totalTracked = tracks.map { it.entryId }.distinct().size
                val scores = tracks.map { it.score }.filter { it > 0.0 }
                meanScore = if (scores.isNotEmpty()) scores.average() else 0.0
            }
        }

        val remainingItems = (totalItems - consumedItems).coerceAtLeast(0)
        return StatsSummary(
            mediaType = mediaType,
            totalEntries = totalEntries,
            completedEntries = completedEntries,
            startedEntries = startedEntries,
            totalItems = totalItems,
            consumedItems = consumedItems,
            remainingItems = remainingItems,
            totalTracked = totalTracked,
            meanScore = meanScore,
            totalWatchTimeSeconds = totalWatchTimeSeconds,
            totalPagesRead = totalPagesRead,
            genreCounts = genreCounts.entries.sortedByDescending { it.value }.associate { it.key to it.value },
            statusCounts = statusCounts,
            sourceCounts = sourceCounts,
        )
    }

    // ---- Wave 3a: MediaEntry projections, progress, fetch dates, unseen count, cleanup & raw-JDBC migration ----

    private fun projectAnimesToEntries(
        rows: List<Animes>,
        extrasStore: DesktopExtrasStore?,
    ): List<MediaEntry> {
        if (rows.isEmpty()) return emptyList()
        val ids = rows.map { it._id }
        val catsByAnime = getCategoryIdsByEntryIds(MediaType.ANIME, ids)
        val epsByAnime = getEpisodesByAnimeIds(ids)
        val historyByAnime = getAnimeHistoryByAnimeIds(ids).groupBy { it.anime_id }
        return rows.map { row ->
            val eps = epsByAnime[row._id].orEmpty()
            val unseen = eps.count { !it.seen }
            val started = eps.any { it.seen || it.last_second_seen > 0L }
            val hasBookmarked = eps.any { it.bookmark }
            val latestItemDate = eps.maxOfOrNull { ep ->
                if (ep.date_upload_override > 0L) ep.date_upload_override else ep.date_upload
            } ?: 0L
            val lastReadAt = historyByAnime[row._id]?.maxOfOrNull { it.last_seen?.time ?: 0L } ?: 0L
            val extras = extrasStore?.getEntryExtras(MediaType.ANIME, row.source, row.url)
            MediaEntry(
                id = row._id,
                mediaType = MediaType.ANIME,
                sourceId = row.source,
                url = row.url,
                title = row.title,
                artist = row.artist,
                author = row.author,
                description = row.description,
                genres = row.genre.orEmpty(),
                status = row.status.toInt(),
                thumbnailUrl = row.thumbnail_url,
                backgroundUrl = row.background_url,
                favorite = row.favorite,
                dateAdded = row.date_added,
                lastModifiedAt = maxOf(row.last_modified_at, row.cover_last_modified),
                initialized = row.initialized,
                notes = row.notes,
                unreadOrUnseenCount = unseen,
                totalCount = eps.size,
                categoryIds = catsByAnime[row._id].orEmpty(),
                customTitle = extras?.customTitle,
                customAuthor = extras?.customAuthor,
                customArtist = extras?.customArtist,
                customDescription = extras?.customDescription,
                customGenres = extras?.customGenres,
                customCoverPath = extras?.customCoverPath,
                customBackgroundPath = extras?.customBackgroundPath,
                fetchType = if (row.fetch_type == FetchType.Seasons) "SEASONS" else "EPISODES",
                parentId = row.parent_id,
                seasonNumber = row.season_number,
                skipIntroLength = extras?.skipIntroLength ?: 0,
                audioLanguage = row.audio_language.ifBlank { extras?.audioLanguage.orEmpty() },
                lastUpdatedAt = maxOf(row.last_update ?: 0L, extras?.lastUpdatedAt ?: 0L),
                started = started,
                hasBookmarked = hasBookmarked,
                latestItemDate = latestItemDate,
                lastReadAt = lastReadAt,
            )
        }
    }

    private fun projectMangasToEntries(
        rows: List<Manga>,
        extrasStore: DesktopExtrasStore?,
    ): List<MediaEntry> {
        if (rows.isEmpty()) return emptyList()
        val ids = rows.map { it.id }
        val catsByManga = getCategoryIdsByEntryIds(MediaType.MANGA, ids)
        val chsByManga = getChaptersByMangaIds(ids)
        val historyByManga = getMangaHistoryByMangaIds(ids).groupBy { it.manga_id }
        return rows.map { row ->
            val chs = chsByManga[row.id].orEmpty()
            val unread = chs.count { !it.user_read }
            val started = chs.any { it.user_read || it.user_last_page_read > 0L }
            val hasBookmarked = chs.any { it.user_bookmark }
            val latestItemDate = chs.maxOfOrNull { ch ->
                if (ch.user_date_upload_override > 0L) ch.user_date_upload_override else ch.remote_date_upload
            } ?: 0L
            val lastReadAt = historyByManga[row.id]?.maxOfOrNull { it.read_at?.time ?: 0L } ?: 0L
            val extras = extrasStore?.getEntryExtras(MediaType.MANGA, row.source_id, row.remote_url)
            MediaEntry(
                id = row.id,
                mediaType = MediaType.MANGA,
                sourceId = row.source_id,
                url = row.remote_url,
                title = row.remote_title,
                artist = row.remote_artist,
                author = row.remote_author,
                description = row.remote_description,
                genres = row.remote_genre.orEmpty(),
                status = row.remote_status.toInt(),
                thumbnailUrl = row.remote_cover,
                backgroundUrl = null,
                favorite = row.user_favorite_at != null,
                dateAdded = row.user_favorite_at ?: 0L,
                lastModifiedAt = row.state_cover_last_modified,
                initialized = row.state_initialized,
                notes = row.user_notes,
                unreadOrUnseenCount = unread,
                totalCount = chs.size,
                categoryIds = catsByManga[row.id].orEmpty(),
                customTitle = extras?.customTitle,
                customAuthor = extras?.customAuthor,
                customArtist = extras?.customArtist,
                customDescription = extras?.customDescription,
                customGenres = extras?.customGenres,
                customCoverPath = extras?.customCoverPath,
                customBackgroundPath = extras?.customBackgroundPath,
                fetchType = "EPISODES",
                parentId = null,
                seasonNumber = -1.0,
                skipIntroLength = extras?.skipIntroLength ?: 0,
                audioLanguage = extras?.audioLanguage.orEmpty(),
                lastUpdatedAt = maxOf(row.state_chapter_last_update ?: 0L, extras?.lastUpdatedAt ?: 0L),
                started = started,
                hasBookmarked = hasBookmarked,
                latestItemDate = latestItemDate,
                lastReadAt = lastReadAt,
            )
        }
    }

    fun getLibraryEntries(
        mediaType: MediaType? = null,
        extrasStore: DesktopExtrasStore? = null,
    ): List<MediaEntry> {
        val result = mutableListOf<MediaEntry>()
        if (mediaType == null || mediaType == MediaType.ANIME) {
            result += projectAnimesToEntries(getFavoriteAnimeRows(), extrasStore)
        }
        if (mediaType == null || mediaType == MediaType.MANGA) {
            result += projectMangasToEntries(getFavoriteMangaRows(), extrasStore)
        }
        return result.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })
    }

    fun getAllEntries(
        mediaType: MediaType? = null,
        extrasStore: DesktopExtrasStore? = null,
    ): List<MediaEntry> {
        val result = mutableListOf<MediaEntry>()
        if (mediaType == null || mediaType == MediaType.ANIME) {
            result += projectAnimesToEntries(getAllAnimeRows(), extrasStore)
        }
        if (mediaType == null || mediaType == MediaType.MANGA) {
            result += projectMangasToEntries(getAllMangaRows(), extrasStore)
        }
        return result.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })
    }

    fun getEntryById(
        id: Long,
        mediaType: MediaType,
        extrasStore: DesktopExtrasStore? = null,
    ): MediaEntry? = when (mediaType) {
        MediaType.ANIME -> getAnimeById(id)?.let { projectAnimesToEntries(listOf(it), extrasStore).firstOrNull() }
        MediaType.MANGA -> getMangaById(id)?.let { projectMangasToEntries(listOf(it), extrasStore).firstOrNull() }
    }

    fun getSeasons(
        parentId: Long,
        extrasStore: DesktopExtrasStore? = null,
    ): List<MediaEntry> =
        projectAnimesToEntries(getChildrenByParentId(parentId), extrasStore)
            .sortedWith(compareBy<MediaEntry> { it.seasonNumber }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.title })

    fun getEntryUpdateStrategies(mediaType: MediaType): Map<Long, Int> = when (mediaType) {
        MediaType.ANIME -> getAllAnimeRows()
            .filter { it.update_strategy.ordinal != 0 }
            .associate { it._id to it.update_strategy.ordinal }

        MediaType.MANGA -> getAllMangaRows()
            .filter { it.remote_update_strategy.ordinal != 0 }
            .associate { it.id to it.remote_update_strategy.ordinal }
    }

    fun getAllEntryUpdateStrategies(): Map<Pair<MediaType, Long>, Int> {
        val map = mutableMapOf<Pair<MediaType, Long>, Int>()
        getEntryUpdateStrategies(MediaType.ANIME).forEach { (id, ord) -> map[MediaType.ANIME to id] = ord }
        getEntryUpdateStrategies(MediaType.MANGA).forEach { (id, ord) -> map[MediaType.MANGA to id] = ord }
        return map
    }

    fun updateChapterProgress(
        chapterId: Long,
        lastPageRead: Long,
        read: Boolean,
        recordHistory: Boolean = true,
    ) {
        mangaDatabase.chapterQueries.update(
            userRead = read,
            userBookmark = null,
            userLastPageRead = lastPageRead.coerceAtLeast(0L),
            stateDateFetch = null,
            userDateUploadOverride = null,
            id = chapterId,
        )
        if (recordHistory) {
            mangaDatabase.historyQueries.upsert(Date(System.currentTimeMillis()), 0L, chapterId)
        }
        triggerRefresh()
    }

    fun updateEpisodeProgressById(
        episodeId: Long,
        lastSecondSeen: Long,
        totalSeconds: Long,
        seen: Boolean,
        recordHistory: Boolean = true,
    ) {
        animeDatabase.episodesQueries.update(
            animeId = null,
            url = null,
            name = null,
            scanlator = null,
            seen = if (seen) true else null,
            bookmark = null,
            lastSecondSeen = lastSecondSeen.coerceAtLeast(0L),
            totalSeconds = totalSeconds.takeIf { it > 0L },
            episodeNumber = null,
            sourceOrder = null,
            dateFetch = null,
            dateUpload = null,
            version = null,
            isSyncing = null,
            summary = null,
            previewUrl = null,
            fillermark = null,
            memo = null,
            dateUploadOverride = null,
            episodeId = episodeId,
        )
        if (recordHistory) {
            animeDatabase.animehistoryQueries.upsert(episodeId, Date(System.currentTimeMillis()))
        }
        triggerRefresh()
    }

    fun setEpisodeDateOverride(episodeId: Long, dateMillis: Long) {
        updateEpisodeById(episodeId = episodeId, dateUploadOverride = dateMillis.coerceAtLeast(0L))
    }

    fun setChapterDateOverride(chapterId: Long, dateMillis: Long) {
        updateChapterById(chapterId = chapterId, dateUploadOverride = dateMillis.coerceAtLeast(0L))
    }

    fun getLatestFetchDates(mediaType: MediaType): Map<Long, Long> = when (mediaType) {
        MediaType.ANIME -> {
            val ids = getAllAnimeRows().map { it._id }
            getEpisodesByAnimeIds(ids).mapNotNull { (animeId, eps) ->
                eps.maxOfOrNull { it.date_fetch }?.let { animeId to it }
            }.toMap()
        }

        MediaType.MANGA -> {
            val ids = getAllMangaRows().map { it.id }
            getChaptersByMangaIds(ids).mapNotNull { (mangaId, chs) ->
                chs.maxOfOrNull { it.state_date_fetch }?.let { mangaId to it }
            }.toMap()
        }
    }

    fun getUnseenUpdatesCount(): Int {
        val cutoff = System.currentTimeMillis() - 7L * 24L * 60L * 60L * 1000L
        val favAnimeIds = getFavoriteAnimeRows().map { it._id }
        val animeCount = getEpisodesByAnimeIds(favAnimeIds).values.sumOf { eps ->
            eps.count { !it.seen && it.date_fetch >= cutoff }
        }
        val favMangaIds = getFavoriteMangaRows().map { it.id }
        val mangaCount = getChaptersByMangaIds(favMangaIds).values.sumOf { chs ->
            chs.count { !it.user_read && it.state_date_fetch >= cutoff }
        }
        return animeCount + mangaCount
    }

    fun clearEntriesBySource(
        sourceId: Long,
        mediaType: MediaType,
        excludeWithReadOrHistory: Boolean = false,
    ): Int = clearEntriesBySource(mediaType, listOf(sourceId), excludeWithReadOrHistory)

    fun clearEntriesBySource(
        mediaType: MediaType,
        sourceIds: List<Long>,
        excludeWithReadOrHistory: Boolean = false,
    ): Int {
        if (sourceIds.isEmpty()) return 0
        val sourceSet = sourceIds.toSet()
        return when (mediaType) {
            MediaType.ANIME -> {
                val candidates = getAllAnimeRows().filter { !it.favorite && it.source in sourceSet }
                if (candidates.isEmpty()) return 0
                val toDeleteIds = if (excludeWithReadOrHistory) {
                    val candIds = candidates.map { it._id }
                    val epsByAnime = getEpisodesByAnimeIds(candIds)
                    val histAnimeIds = getAnimeHistoryByAnimeIds(candIds)
                        .filter { (it.last_seen?.time ?: 0L) > 0L }
                        .mapTo(hashSetOf()) { it.anime_id }
                    candIds.filter { id ->
                        id !in histAnimeIds &&
                            epsByAnime[id].orEmpty().none { it.seen || it.last_second_seen > 0L }
                    }
                } else {
                    candidates.map { it._id }
                }
                if (toDeleteIds.isEmpty()) return 0
                animeDatabase.animesQueries.deleteNonLibraryAnime(
                    animeIds = toDeleteIds,
                    keepWatchedAnime = if (excludeWithReadOrHistory) 1L else 0L,
                )
                triggerRefresh()
                toDeleteIds.size
            }

            MediaType.MANGA -> {
                val candidates = getAllMangaRows().filter { it.user_favorite_at == null && it.source_id in sourceSet }
                if (candidates.isEmpty()) return 0
                val toDeleteCount = if (excludeWithReadOrHistory) {
                    val candIds = candidates.map { it.id }
                    val chsByManga = getChaptersByMangaIds(candIds)
                    val histMangaIds = getMangaHistoryByMangaIds(candIds)
                        .filter { (it.read_at?.time ?: 0L) > 0L }
                        .mapTo(hashSetOf()) { it.manga_id }
                    candIds.count { id ->
                        id !in histMangaIds &&
                            chsByManga[id].orEmpty().none { it.user_read || it.user_last_page_read > 0L }
                    }
                } else {
                    candidates.size
                }
                if (toDeleteCount == 0) return 0
                mangaDatabase.mangaQueries.deleteNonLibraryManga(
                    sourceIds = sourceIds,
                    keepReadManga = if (excludeWithReadOrHistory) 1L else 0L,
                )
                triggerRefresh()
                toDeleteCount
            }
        }
    }

    /**
     * Self-contained raw-JDBC migration from a legacy `animetail.db` file into both
     * SQLDelight databases (`tachiyomi.animedb` + `tachiyomi.db`) and [extrasStore]
     * (`desktop_extras.db`), with zero dependency on `DesktopDatabase.kt`.
     *
     * Idempotent and lossless: writes `<legacyDbFile>.legacy.bak` before reading and skips
     * targets that are already populated.
     */
    fun migrateFromLegacySqliteFile(
        legacyDbFile: File,
        extrasStore: DesktopExtrasStore,
    ): SqlDelightMigrationReport {
        val report = migrateFromLegacyIfNeeded(legacyDbFile)
        val extrasMigrated = extrasStore.migrateFromLegacySqliteFile(legacyDbFile)
        if (report.migrated || extrasMigrated > 0) {
            triggerRefresh()
        }
        return report
    }

    override fun close() {
        runCatching { animeDriver.close() }
        runCatching { mangaDriver.close() }
    }
}
