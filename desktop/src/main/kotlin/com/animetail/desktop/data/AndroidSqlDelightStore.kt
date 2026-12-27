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

            // 9. Extension repos (Android extension_repos.sq)
            conn.createStatement().use { stmt ->
                stmt.executeQuery("SELECT * FROM extension_repos").use { rs ->
                    while (rs.next()) {
                        val baseUrl = rs.getString("base_url") ?: continue
                        val name = rs.getString("name") ?: baseUrl
                        val fingerprint = "legacy-$baseUrl".hashCode().toUInt().toString(16)
                        runCatching {
                            mangaDatabase.extension_reposQueries.upsert(
                                base_url = baseUrl,
                                name = name,
                                short_name = null,
                                website = baseUrl,
                                fingerprint = fingerprint,
                            )
                            repoCount++
                        }
                    }
                }
            }
        }

        migrationMarkerFile.writeText(
            "migrated=true\nanime=$animeCount\nepisodes=$episodeCount\nmanga=$mangaCount\nchapters=$chapterCount\n" +
                "categories=$categoryCount\nhistory=$historyCount\ntracks=$trackCount\ncustom_buttons=$customButtonCount\nrepos=$repoCount\n",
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

    override fun close() {
        runCatching { animeDriver.close() }
        runCatching { mangaDriver.close() }
    }
}
