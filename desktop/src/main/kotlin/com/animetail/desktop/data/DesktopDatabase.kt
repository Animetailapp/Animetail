package com.animetail.desktop.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.Closeable
import java.io.File
import java.sql.Connection
import java.sql.DriverManager
import java.sql.ResultSet
import java.sql.Statement
import java.sql.Types

class DesktopDatabase(val dbFile: File) : Closeable {

    private val json = Json { ignoreUnknownKeys = true }
    private val lock = Any()
    private val connection: Connection

    private val _changes = MutableStateFlow(0L)
    val changes: StateFlow<Long> = _changes.asStateFlow()

    val sqlDelight: AndroidSqlDelightStore
    val extrasStore: DesktopExtrasStore
    val mangaDatabase: tachiyomi.data.Database get() = sqlDelight.mangaDatabase
    val animeDatabase: tachiyomi.mi.data.AnimeDatabase get() = sqlDelight.animeDatabase

    init {
        dbFile.parentFile?.mkdirs()
        connection = DriverManager.getConnection("jdbc:sqlite:${dbFile.absolutePath}")
        synchronized(lock) {
            connection.createStatement().use { stmt ->
                stmt.execute("PRAGMA journal_mode=WAL")
                stmt.execute("PRAGMA foreign_keys=ON")
                stmt.execute("PRAGMA busy_timeout=5000")
            }
            createSchema()
            migrateSchema()
        }
        val dbDir = dbFile.parentFile ?: File(".")
        sqlDelight = AndroidSqlDelightStore(dbDir)
        sqlDelight.migrateFromLegacyIfNeeded(dbFile)
        extrasStore = DesktopExtrasStore(File(dbDir, "desktop_extras.db"))
        runCatching { extrasStore.migrateFromLegacyIfNeeded(dbFile) }
    }

    private fun notifyChanged() {
        _changes.value = _changes.value + 1L
        sqlDelight.triggerRefresh()
    }

    /**
     * Bridges a legacy `media_entries.id` to its native SQLDelight `animes._id` / `manga.id`
     * while Wave 3 callers and legacy tests still pass `DesktopDatabase`.
     */
    fun resolveSqlDelightEntryId(legacyId: Long, expectedType: MediaType): Long = synchronized(lock) {
        val key = getEntryKeyById(legacyId) ?: return@synchronized legacyId
        if (key.first != expectedType) return@synchronized legacyId
        when (expectedType) {
            MediaType.ANIME -> sqlDelight.getAnimeRow(key.second, key.third)?._id ?: legacyId
            MediaType.MANGA -> sqlDelight.getMangaRow(key.second, key.third)?.id ?: legacyId
        }
    }

    /**
     * Reverse bridge from native SQLDelight `animes._id` / `manga.id` back to `media_entries.id`
     * when a repository is constructed with `legacyDb` during Wave 2/3 coexistence.
     */
    fun resolveLegacyEntryId(sqlDelightId: Long, expectedType: MediaType): Long = synchronized(lock) {
        val (sourceId, url) = when (expectedType) {
            MediaType.ANIME -> sqlDelight.getAnimeById(sqlDelightId)?.let { it.source to it.url }
            MediaType.MANGA -> sqlDelight.getMangaById(sqlDelightId)?.let { it.source_id to it.remote_url }
        } ?: return@synchronized sqlDelightId
        connection.prepareStatement(
            "SELECT id FROM media_entries WHERE media_type = ? AND source_id = ? AND url = ?",
        ).use { ps ->
            ps.setString(1, expectedType.name)
            ps.setLong(2, sourceId)
            ps.setString(3, url)
            ps.executeQuery().use { rs -> if (rs.next()) rs.getLong(1) else sqlDelightId }
        }
    }

    private fun syncEntryExtras(entryId: Long) {
        val row = connection.prepareStatement(
            """
            SELECT media_type, source_id, url, custom_title, custom_author, custom_artist,
                   custom_description, custom_genres_json, custom_cover_path, custom_background_path,
                   skip_intro_length, audio_language, next_airing_episode, next_airing_time,
                   last_updated_at
            FROM media_entries WHERE id = ?
            """.trimIndent(),
        ).use { ps ->
            ps.setLong(1, entryId)
            ps.executeQuery().use { rs ->
                if (!rs.next()) null
                else {
                    val genresJson = rs.getString("custom_genres_json")
                    val genres = genresJson?.let {
                        runCatching { json.decodeFromString<List<String>>(it) }.getOrNull()
                    }
                    EntryExtrasRecord(
                        mediaType = MediaType.valueOf(rs.getString("media_type")),
                        sourceId = rs.getLong("source_id"),
                        url = rs.getString("url"),
                        customTitle = rs.getString("custom_title"),
                        customAuthor = rs.getString("custom_author"),
                        customArtist = rs.getString("custom_artist"),
                        customDescription = rs.getString("custom_description"),
                        customGenres = genres,
                        customCoverPath = rs.getString("custom_cover_path"),
                        customBackgroundPath = rs.getString("custom_background_path"),
                        skipIntroLength = rs.getInt("skip_intro_length"),
                        audioLanguage = rs.getString("audio_language").orEmpty(),
                        nextAiringEpisode = rs.getInt("next_airing_episode"),
                        nextAiringTime = rs.getLong("next_airing_time"),
                        lastUpdatedAt = rs.getLong("last_updated_at"),
                    )
                }
            }
        } ?: return
        val hasData = row.customTitle != null || row.customAuthor != null || row.customArtist != null ||
            row.customDescription != null || row.customGenres != null || row.customCoverPath != null ||
            row.customBackgroundPath != null || row.skipIntroLength > 0 || row.audioLanguage.isNotBlank() ||
            row.nextAiringEpisode > 0 || row.nextAiringTime > 0L || row.lastUpdatedAt > 0L
        if (hasData) {
            extrasStore.upsertEntryExtras(row)
        } else {
            extrasStore.deleteEntryExtras(row.mediaType, row.sourceId, row.url)
        }
    }

    private fun createSchema() {
        connection.createStatement().use { stmt ->
            stmt.execute(
                """
                CREATE TABLE IF NOT EXISTS media_entries (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    media_type TEXT NOT NULL,
                    source_id INTEGER NOT NULL,
                    url TEXT NOT NULL,
                    title TEXT NOT NULL,
                    artist TEXT,
                    author TEXT,
                    description TEXT,
                    genres_json TEXT NOT NULL DEFAULT '[]',
                    status INTEGER NOT NULL DEFAULT 0,
                    thumbnail_url TEXT,
                    background_url TEXT,
                    favorite INTEGER NOT NULL DEFAULT 0,
                    date_added INTEGER NOT NULL DEFAULT 0,
                    last_modified_at INTEGER NOT NULL DEFAULT 0,
                    initialized INTEGER NOT NULL DEFAULT 0,
                    notes TEXT NOT NULL DEFAULT '',
                    custom_title TEXT,
                    custom_author TEXT,
                    custom_artist TEXT,
                    custom_description TEXT,
                    custom_genres_json TEXT,
                    custom_cover_path TEXT,
                    custom_background_path TEXT,
                    fetch_type TEXT NOT NULL DEFAULT 'EPISODES',
                    parent_id INTEGER,
                    season_number REAL NOT NULL DEFAULT -1.0,
                    skip_intro_length INTEGER NOT NULL DEFAULT 0,
                    audio_language TEXT NOT NULL DEFAULT '',
                    last_updated_at INTEGER NOT NULL DEFAULT 0,
                    next_airing_episode INTEGER NOT NULL DEFAULT 0,
                    next_airing_time INTEGER NOT NULL DEFAULT 0,
                    viewer_flags INTEGER NOT NULL DEFAULT 0,
                    update_strategy INTEGER NOT NULL DEFAULT 0,
                    UNIQUE(media_type, source_id, url)
                )
                """.trimIndent(),
            )
            stmt.execute(
                """
                CREATE TABLE IF NOT EXISTS episodes (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    anime_id INTEGER NOT NULL REFERENCES media_entries(id) ON DELETE CASCADE,
                    url TEXT NOT NULL,
                    name TEXT NOT NULL,
                    episode_number REAL NOT NULL DEFAULT -1.0,
                    scanlator TEXT,
                    summary TEXT,
                    preview_url TEXT,
                    seen INTEGER NOT NULL DEFAULT 0,
                    bookmark INTEGER NOT NULL DEFAULT 0,
                    fillermark INTEGER NOT NULL DEFAULT 0,
                    last_second_seen INTEGER NOT NULL DEFAULT 0,
                    total_seconds INTEGER NOT NULL DEFAULT 0,
                    date_fetch INTEGER NOT NULL DEFAULT 0,
                    date_upload INTEGER NOT NULL DEFAULT 0,
                    date_upload_override INTEGER NOT NULL DEFAULT 0,
                    source_order INTEGER NOT NULL DEFAULT 0,
                    UNIQUE(anime_id, url)
                )
                """.trimIndent(),
            )
            stmt.execute(
                """
                CREATE TABLE IF NOT EXISTS chapters (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    manga_id INTEGER NOT NULL REFERENCES media_entries(id) ON DELETE CASCADE,
                    url TEXT NOT NULL,
                    name TEXT NOT NULL,
                    chapter_number REAL NOT NULL DEFAULT -1.0,
                    scanlator TEXT,
                    read INTEGER NOT NULL DEFAULT 0,
                    bookmark INTEGER NOT NULL DEFAULT 0,
                    last_page_read INTEGER NOT NULL DEFAULT 0,
                    date_fetch INTEGER NOT NULL DEFAULT 0,
                    date_upload INTEGER NOT NULL DEFAULT 0,
                    date_upload_override INTEGER NOT NULL DEFAULT 0,
                    source_order INTEGER NOT NULL DEFAULT 0,
                    UNIQUE(manga_id, url)
                )
                """.trimIndent(),
            )
            stmt.execute(
                """
                CREATE TABLE IF NOT EXISTS categories (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    media_type TEXT NOT NULL,
                    name TEXT NOT NULL,
                    sort_order INTEGER NOT NULL DEFAULT 0,
                    flags INTEGER NOT NULL DEFAULT 0,
                    hidden INTEGER NOT NULL DEFAULT 0,
                    secret INTEGER NOT NULL DEFAULT 0,
                    UNIQUE(media_type, name)
                )
                """.trimIndent(),
            )
            stmt.execute(
                """
                CREATE TABLE IF NOT EXISTS entry_categories (
                    entry_id INTEGER NOT NULL REFERENCES media_entries(id) ON DELETE CASCADE,
                    category_id INTEGER NOT NULL REFERENCES categories(id) ON DELETE CASCADE,
                    PRIMARY KEY(entry_id, category_id)
                )
                """.trimIndent(),
            )
            stmt.execute(
                """
                CREATE TABLE IF NOT EXISTS history (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    media_type TEXT NOT NULL,
                    entry_id INTEGER NOT NULL REFERENCES media_entries(id) ON DELETE CASCADE,
                    item_id INTEGER NOT NULL,
                    last_read_at INTEGER NOT NULL,
                    UNIQUE(media_type, item_id)
                )
                """.trimIndent(),
            )
            stmt.execute(
                """
                CREATE TABLE IF NOT EXISTS tracks (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    media_type TEXT NOT NULL,
                    entry_id INTEGER NOT NULL REFERENCES media_entries(id) ON DELETE CASCADE,
                    tracker_id INTEGER NOT NULL,
                    remote_id INTEGER NOT NULL,
                    library_id INTEGER,
                    title TEXT NOT NULL,
                    progress REAL NOT NULL DEFAULT 0.0,
                    total_count INTEGER NOT NULL DEFAULT 0,
                    status INTEGER NOT NULL DEFAULT 0,
                    score REAL NOT NULL DEFAULT 0.0,
                    remote_url TEXT NOT NULL DEFAULT '',
                    start_date INTEGER NOT NULL DEFAULT 0,
                    finish_date INTEGER NOT NULL DEFAULT 0,
                    is_private INTEGER NOT NULL DEFAULT 0,
                    UNIQUE(entry_id, tracker_id)
                )
                """.trimIndent(),
            )
            stmt.execute(
                """
                CREATE TABLE IF NOT EXISTS extension_repos (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    media_type TEXT NOT NULL,
                    name TEXT NOT NULL,
                    base_url TEXT NOT NULL,
                    index_url TEXT NOT NULL,
                    last_synced_at INTEGER NOT NULL DEFAULT 0,
                    enabled INTEGER NOT NULL DEFAULT 1,
                    UNIQUE(media_type, index_url)
                )
                """.trimIndent(),
            )
            stmt.execute(
                """
                CREATE TABLE IF NOT EXISTS installed_extensions (
                    pkg_name TEXT NOT NULL,
                    media_type TEXT NOT NULL,
                    name TEXT NOT NULL,
                    version_name TEXT NOT NULL,
                    version_code INTEGER NOT NULL,
                    lang TEXT NOT NULL,
                    nsfw INTEGER NOT NULL DEFAULT 0,
                    apk_path TEXT NOT NULL,
                    icon_url TEXT,
                    PRIMARY KEY(pkg_name, media_type)
                )
                """.trimIndent(),
            )
            stmt.execute(
                """
                CREATE TABLE IF NOT EXISTS library_update_errors (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    entry_id INTEGER NOT NULL,
                    entry_title TEXT NOT NULL,
                    media_type TEXT NOT NULL,
                    source_id INTEGER NOT NULL,
                    message TEXT NOT NULL,
                    timestamp INTEGER NOT NULL
                )
                """.trimIndent(),
            )
            stmt.execute(
                """
                CREATE TABLE IF NOT EXISTS feed_items (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    media_type TEXT NOT NULL,
                    source_id INTEGER NOT NULL,
                    name TEXT NOT NULL,
                    query TEXT NOT NULL DEFAULT '',
                    filters_json TEXT NOT NULL DEFAULT '{}',
                    global INTEGER NOT NULL DEFAULT 0,
                    sort_order INTEGER NOT NULL DEFAULT 0
                )
                """.trimIndent(),
            )
            stmt.execute(
                """
                CREATE TABLE IF NOT EXISTS download_queue (
                    id TEXT PRIMARY KEY,
                    media_type TEXT NOT NULL,
                    entry_id INTEGER NOT NULL,
                    item_id INTEGER NOT NULL,
                    entry_title TEXT NOT NULL,
                    item_name TEXT NOT NULL,
                    source_id INTEGER NOT NULL,
                    item_url TEXT NOT NULL,
                    status TEXT NOT NULL DEFAULT 'QUEUED',
                    progress INTEGER NOT NULL DEFAULT 0,
                    total INTEGER NOT NULL DEFAULT 0,
                    error TEXT,
                    file_path TEXT,
                    created_at INTEGER NOT NULL DEFAULT 0
                )
                """.trimIndent(),
            )
            stmt.execute(
                """
                CREATE TABLE IF NOT EXISTS custom_buttons (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    name TEXT NOT NULL,
                    is_favorite INTEGER NOT NULL DEFAULT 0,
                    sort_index INTEGER NOT NULL DEFAULT 0,
                    content TEXT NOT NULL DEFAULT '',
                    long_press_content TEXT NOT NULL DEFAULT '',
                    on_startup TEXT NOT NULL DEFAULT ''
                )
                """.trimIndent(),
            )
        }
    }

    private fun migrateSchema() {
        ensureColumn("media_entries", "custom_title", "TEXT")
        ensureColumn("media_entries", "custom_author", "TEXT")
        ensureColumn("media_entries", "custom_artist", "TEXT")
        ensureColumn("media_entries", "custom_description", "TEXT")
        ensureColumn("media_entries", "custom_genres_json", "TEXT")
        ensureColumn("media_entries", "custom_cover_path", "TEXT")
        ensureColumn("media_entries", "custom_background_path", "TEXT")
        ensureColumn("media_entries", "fetch_type", "TEXT NOT NULL DEFAULT 'EPISODES'")
        ensureColumn("media_entries", "parent_id", "INTEGER")
        ensureColumn("media_entries", "season_number", "REAL NOT NULL DEFAULT -1.0")
        ensureColumn("media_entries", "skip_intro_length", "INTEGER NOT NULL DEFAULT 0")
        ensureColumn("media_entries", "audio_language", "TEXT NOT NULL DEFAULT ''")
        ensureColumn("media_entries", "last_updated_at", "INTEGER NOT NULL DEFAULT 0")
        ensureColumn("media_entries", "next_airing_episode", "INTEGER NOT NULL DEFAULT 0")
        ensureColumn("media_entries", "next_airing_time", "INTEGER NOT NULL DEFAULT 0")
        ensureColumn("media_entries", "viewer_flags", "INTEGER NOT NULL DEFAULT 0")
        ensureColumn("media_entries", "update_strategy", "INTEGER NOT NULL DEFAULT 0")
        ensureColumn("episodes", "date_upload_override", "INTEGER NOT NULL DEFAULT 0")
        ensureColumn("chapters", "date_upload_override", "INTEGER NOT NULL DEFAULT 0")
        ensureColumn("categories", "hidden", "INTEGER NOT NULL DEFAULT 0")
        ensureColumn("categories", "secret", "INTEGER NOT NULL DEFAULT 0")
        ensureColumn("extension_repos", "enabled", "INTEGER NOT NULL DEFAULT 1")
        ensureColumn("tracks", "start_date", "INTEGER NOT NULL DEFAULT 0")
        ensureColumn("tracks", "finish_date", "INTEGER NOT NULL DEFAULT 0")
        ensureColumn("tracks", "is_private", "INTEGER NOT NULL DEFAULT 0")
    }

    private fun ensureColumn(table: String, column: String, definition: String) {
        val existing = mutableSetOf<String>()
        connection.createStatement().use { stmt ->
            stmt.executeQuery("PRAGMA table_info($table)").use { rs ->
                while (rs.next()) {
                    existing += rs.getString("name")
                }
            }
            if (column !in existing) {
                stmt.execute("ALTER TABLE $table ADD COLUMN $column $definition")
            }
        }
    }

    fun upsertEntry(entry: MediaEntry, notify: Boolean = true): Long = synchronized(lock) {
        val now = System.currentTimeMillis()
        val existingId = findEntryId(entry.mediaType, entry.sourceId, entry.url)
        val genresJson = json.encodeToString(entry.genres)
        val customGenresJson = entry.customGenres?.let { json.encodeToString(it) }
        val id = if (existingId != null) {
            connection.prepareStatement(
                """
                UPDATE media_entries SET
                    title = ?, artist = ?, author = ?, description = ?,
                    genres_json = ?, status = ?, thumbnail_url = ?, background_url = ?,
                    favorite = ?, date_added = CASE WHEN date_added = 0 THEN ? ELSE date_added END,
                    last_modified_at = ?, initialized = ?, notes = ?,
                    custom_title = COALESCE(?, custom_title),
                    custom_author = COALESCE(?, custom_author),
                    custom_artist = COALESCE(?, custom_artist),
                    custom_description = COALESCE(?, custom_description),
                    custom_genres_json = COALESCE(?, custom_genres_json),
                    custom_cover_path = COALESCE(?, custom_cover_path),
                    custom_background_path = COALESCE(?, custom_background_path),
                    fetch_type = ?,
                    parent_id = COALESCE(?, parent_id),
                    season_number = CASE WHEN ? >= 0 THEN ? ELSE season_number END,
                    skip_intro_length = CASE WHEN ? > 0 THEN ? ELSE skip_intro_length END,
                    audio_language = CASE WHEN ? != '' THEN ? ELSE audio_language END,
                    last_updated_at = CASE WHEN ? > 0 THEN ? ELSE last_updated_at END
                WHERE id = ?
                """.trimIndent(),
            ).use { ps ->
                ps.setString(1, entry.title)
                ps.setString(2, entry.artist)
                ps.setString(3, entry.author)
                ps.setString(4, entry.description)
                ps.setString(5, genresJson)
                ps.setInt(6, entry.status)
                ps.setString(7, entry.thumbnailUrl)
                ps.setString(8, entry.backgroundUrl)
                ps.setInt(9, if (entry.favorite) 1 else 0)
                ps.setLong(10, if (entry.dateAdded > 0) entry.dateAdded else now)
                ps.setLong(11, if (entry.lastModifiedAt > 0) entry.lastModifiedAt else now)
                ps.setInt(12, if (entry.initialized) 1 else 0)
                ps.setString(13, entry.notes)
                ps.setString(14, entry.customTitle)
                ps.setString(15, entry.customAuthor)
                ps.setString(16, entry.customArtist)
                ps.setString(17, entry.customDescription)
                ps.setString(18, customGenresJson)
                ps.setString(19, entry.customCoverPath)
                ps.setString(20, entry.customBackgroundPath)
                ps.setString(21, entry.fetchType)
                if (entry.parentId != null) ps.setLong(22, entry.parentId) else ps.setNull(22, Types.INTEGER)
                ps.setDouble(23, entry.seasonNumber)
                ps.setDouble(24, entry.seasonNumber)
                ps.setInt(25, entry.skipIntroLength)
                ps.setInt(26, entry.skipIntroLength)
                ps.setString(27, entry.audioLanguage)
                ps.setString(28, entry.audioLanguage)
                ps.setLong(29, entry.lastUpdatedAt)
                ps.setLong(30, entry.lastUpdatedAt)
                ps.setLong(31, existingId)
                ps.executeUpdate()
            }
            existingId
        } else {
            connection.prepareStatement(
                """
                INSERT INTO media_entries(
                    media_type, source_id, url, title, artist, author, description,
                    genres_json, status, thumbnail_url, background_url, favorite,
                    date_added, last_modified_at, initialized, notes,
                    custom_title, custom_author, custom_artist, custom_description,
                    custom_genres_json, custom_cover_path, custom_background_path,
                    fetch_type, parent_id, season_number, skip_intro_length,
                    audio_language, last_updated_at
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """.trimIndent(),
                Statement.RETURN_GENERATED_KEYS,
            ).use { ps ->
                ps.setString(1, entry.mediaType.name)
                ps.setLong(2, entry.sourceId)
                ps.setString(3, entry.url)
                ps.setString(4, entry.title)
                ps.setString(5, entry.artist)
                ps.setString(6, entry.author)
                ps.setString(7, entry.description)
                ps.setString(8, genresJson)
                ps.setInt(9, entry.status)
                ps.setString(10, entry.thumbnailUrl)
                ps.setString(11, entry.backgroundUrl)
                ps.setInt(12, if (entry.favorite) 1 else 0)
                ps.setLong(13, if (entry.dateAdded > 0) entry.dateAdded else now)
                ps.setLong(14, if (entry.lastModifiedAt > 0) entry.lastModifiedAt else now)
                ps.setInt(15, if (entry.initialized) 1 else 0)
                ps.setString(16, entry.notes)
                ps.setString(17, entry.customTitle)
                ps.setString(18, entry.customAuthor)
                ps.setString(19, entry.customArtist)
                ps.setString(20, entry.customDescription)
                ps.setString(21, customGenresJson)
                ps.setString(22, entry.customCoverPath)
                ps.setString(23, entry.customBackgroundPath)
                ps.setString(24, entry.fetchType)
                if (entry.parentId != null) ps.setLong(25, entry.parentId) else ps.setNull(25, Types.INTEGER)
                ps.setDouble(26, entry.seasonNumber)
                ps.setInt(27, entry.skipIntroLength)
                ps.setString(28, entry.audioLanguage)
                ps.setLong(29, entry.lastUpdatedAt)
                ps.executeUpdate()
                ps.generatedKeys.use { keys ->
                    if (keys.next()) keys.getLong(1) else 0L
                }
            }
        }
        sqlDelight.upsertEntry(entry)
        if (id > 0L) syncEntryExtras(id)
        if (notify) notifyChanged()
        id
    }

    private fun getEntryKeyById(entryId: Long): Triple<MediaType, Long, String>? =
        connection.prepareStatement("SELECT media_type, source_id, url FROM media_entries WHERE id = ?").use { ps ->
            ps.setLong(1, entryId)
            ps.executeQuery().use { rs ->
                if (rs.next()) {
                    Triple(
                        MediaType.valueOf(rs.getString("media_type")),
                        rs.getLong("source_id"),
                        rs.getString("url"),
                    )
                } else {
                    null
                }
            }
        }

    private fun getEpisodeKeyById(episodeId: Long): Triple<Long, String, String>? =
        connection.prepareStatement(
            "SELECT m.source_id, m.url AS anime_url, e.url AS ep_url FROM episodes e JOIN media_entries m ON m.id = e.anime_id WHERE e.id = ?",
        ).use { ps ->
            ps.setLong(1, episodeId)
            ps.executeQuery().use { rs ->
                if (rs.next()) Triple(rs.getLong("source_id"), rs.getString("anime_url"), rs.getString("ep_url")) else null
            }
        }

    private fun getChapterKeyById(chapterId: Long): Triple<Long, String, String>? =
        connection.prepareStatement(
            "SELECT m.source_id, m.url AS manga_url, c.url AS ch_url FROM chapters c JOIN media_entries m ON m.id = c.manga_id WHERE c.id = ?",
        ).use { ps ->
            ps.setLong(1, chapterId)
            ps.executeQuery().use { rs ->
                if (rs.next()) Triple(rs.getLong("source_id"), rs.getString("manga_url"), rs.getString("ch_url")) else null
            }
        }

    private fun getCategoryKeyById(categoryId: Long): Pair<MediaType, String>? =
        connection.prepareStatement("SELECT media_type, name FROM categories WHERE id = ?").use { ps ->
            ps.setLong(1, categoryId)
            ps.executeQuery().use { rs ->
                if (rs.next()) MediaType.valueOf(rs.getString("media_type")) to rs.getString("name") else null
            }
        }

    private fun getCustomButtonNameById(id: Long): String? =
        connection.prepareStatement("SELECT name FROM custom_buttons WHERE id = ?").use { ps ->
            ps.setLong(1, id)
            ps.executeQuery().use { rs -> if (rs.next()) rs.getString("name") else null }
        }

    private fun getRepoBaseUrlById(id: Long): String? =
        connection.prepareStatement("SELECT base_url FROM extension_repos WHERE id = ?").use { ps ->
            ps.setLong(1, id)
            ps.executeQuery().use { rs -> if (rs.next()) rs.getString("base_url") else null }
        }

    private fun findEntryId(mediaType: MediaType, sourceId: Long, url: String): Long? {
        return connection.prepareStatement(
            "SELECT id FROM media_entries WHERE media_type = ? AND source_id = ? AND url = ?",
        ).use { ps ->
            ps.setString(1, mediaType.name)
            ps.setLong(2, sourceId)
            ps.setString(3, url)
            ps.executeQuery().use { rs ->
                if (rs.next()) rs.getLong(1) else null
            }
        }
    }

    fun getEntryById(id: Long): MediaEntry? = synchronized(lock) {
        val base = connection.prepareStatement("SELECT * FROM media_entries WHERE id = ?").use { ps ->
            ps.setLong(1, id)
            ps.executeQuery().use { rs ->
                if (rs.next()) rs.toMediaEntry() else null
            }
        } ?: return@synchronized null
        enrichEntry(base)
    }

    fun getEntryByKey(mediaType: MediaType, sourceId: Long, url: String): MediaEntry? = synchronized(lock) {
        val base = connection.prepareStatement(
            "SELECT * FROM media_entries WHERE media_type = ? AND source_id = ? AND url = ?",
        ).use { ps ->
            ps.setString(1, mediaType.name)
            ps.setLong(2, sourceId)
            ps.setString(3, url)
            ps.executeQuery().use { rs ->
                if (rs.next()) rs.toMediaEntry() else null
            }
        } ?: return@synchronized null
        enrichEntry(base)
    }

    fun getLibraryEntries(mediaType: MediaType? = null): List<MediaEntry> = synchronized(lock) {
        val sql = if (mediaType != null) {
            "SELECT * FROM media_entries WHERE favorite = 1 AND media_type = ? ORDER BY title COLLATE NOCASE ASC"
        } else {
            "SELECT * FROM media_entries WHERE favorite = 1 ORDER BY title COLLATE NOCASE ASC"
        }
        val list = connection.prepareStatement(sql).use { ps ->
            if (mediaType != null) ps.setString(1, mediaType.name)
            ps.executeQuery().use { rs ->
                buildList {
                    while (rs.next()) add(rs.toMediaEntry())
                }
            }
        }
        list.map { enrichEntry(it) }
    }

    fun getAllEntries(mediaType: MediaType? = null): List<MediaEntry> = synchronized(lock) {
        val sql = if (mediaType != null) {
            "SELECT * FROM media_entries WHERE media_type = ? ORDER BY title COLLATE NOCASE ASC"
        } else {
            "SELECT * FROM media_entries ORDER BY title COLLATE NOCASE ASC"
        }
        val list = connection.prepareStatement(sql).use { ps ->
            if (mediaType != null) ps.setString(1, mediaType.name)
            ps.executeQuery().use { rs ->
                buildList {
                    while (rs.next()) add(rs.toMediaEntry())
                }
            }
        }
        list.map { enrichEntry(it) }
    }

    fun getSeasons(parentId: Long): List<MediaEntry> = synchronized(lock) {
        val list = connection.prepareStatement(
            "SELECT * FROM media_entries WHERE parent_id = ? ORDER BY season_number ASC, title COLLATE NOCASE ASC",
        ).use { ps ->
            ps.setLong(1, parentId)
            ps.executeQuery().use { rs ->
                buildList {
                    while (rs.next()) add(rs.toMediaEntry())
                }
            }
        }
        list.map { enrichEntry(it) }
    }

    private fun enrichEntry(entry: MediaEntry): MediaEntry {
        val cats = getEntryCategoryIdsInternal(entry.id)
        val sql = if (entry.mediaType == MediaType.ANIME) {
            """
            SELECT
                SUM(CASE WHEN seen = 0 THEN 1 ELSE 0 END) AS unread_count,
                COUNT(*) AS total_count,
                MAX(CASE WHEN seen = 1 OR last_second_seen > 0 THEN 1 ELSE 0 END) AS started,
                MAX(CASE WHEN bookmark = 1 THEN 1 ELSE 0 END) AS has_bookmarked,
                MAX(CASE WHEN date_upload_override > 0 THEN date_upload_override ELSE date_upload END) AS latest_date
            FROM episodes WHERE anime_id = ?
            """.trimIndent()
        } else {
            """
            SELECT
                SUM(CASE WHEN read = 0 THEN 1 ELSE 0 END) AS unread_count,
                COUNT(*) AS total_count,
                MAX(CASE WHEN read = 1 OR last_page_read > 0 THEN 1 ELSE 0 END) AS started,
                MAX(CASE WHEN bookmark = 1 THEN 1 ELSE 0 END) AS has_bookmarked,
                MAX(CASE WHEN date_upload_override > 0 THEN date_upload_override ELSE date_upload END) AS latest_date
            FROM chapters WHERE manga_id = ?
            """.trimIndent()
        }
        var unread = 0
        var total = 0
        var started = false
        var hasBookmarked = false
        var latestItemDate = 0L
        connection.prepareStatement(sql).use { ps ->
            ps.setLong(1, entry.id)
            ps.executeQuery().use { rs ->
                if (rs.next()) {
                    unread = rs.getInt("unread_count")
                    total = rs.getInt("total_count")
                    started = rs.getInt("started") == 1
                    hasBookmarked = rs.getInt("has_bookmarked") == 1
                    latestItemDate = rs.getLong("latest_date")
                }
            }
        }
        val lastReadAt = connection.prepareStatement(
            "SELECT MAX(last_read_at) FROM history WHERE entry_id = ?",
        ).use { ps ->
            ps.setLong(1, entry.id)
            ps.executeQuery().use { rs ->
                if (rs.next()) rs.getLong(1) else 0L
            }
        }
        return entry.copy(
            unreadOrUnseenCount = unread,
            totalCount = total,
            categoryIds = cats,
            started = started,
            hasBookmarked = hasBookmarked,
            latestItemDate = latestItemDate,
            lastReadAt = lastReadAt,
        )
    }

    fun setFavorite(entryId: Long, favorite: Boolean) = synchronized(lock) {
        val now = System.currentTimeMillis()
        connection.prepareStatement(
            """
            UPDATE media_entries SET
                favorite = ?,
                date_added = CASE WHEN ? = 1 AND date_added = 0 THEN ? ELSE date_added END,
                last_modified_at = ?
            WHERE id = ?
            """.trimIndent(),
        ).use { ps ->
            ps.setInt(1, if (favorite) 1 else 0)
            ps.setInt(2, if (favorite) 1 else 0)
            ps.setLong(3, now)
            ps.setLong(4, now)
            ps.setLong(5, entryId)
            ps.executeUpdate()
        }
        getEntryKeyById(entryId)?.let { (mt, srcId, url) ->
            sqlDelight.setFavorite(mt, srcId, url, favorite, now)
        }
        notifyChanged()
    }

    fun updateCustomMetadata(
        entryId: Long,
        title: String?,
        author: String?,
        artist: String?,
        description: String?,
        genres: List<String>?,
    ) = synchronized(lock) {
        val genresJson = genres?.let { json.encodeToString(it) }
        val now = System.currentTimeMillis()
        connection.prepareStatement(
            """
            UPDATE media_entries SET
                custom_title = ?,
                custom_author = ?,
                custom_artist = ?,
                custom_description = ?,
                custom_genres_json = ?,
                last_modified_at = ?
            WHERE id = ?
            """.trimIndent(),
        ).use { ps ->
            ps.setString(1, title?.trim()?.ifEmpty { null })
            ps.setString(2, author?.trim()?.ifEmpty { null })
            ps.setString(3, artist?.trim()?.ifEmpty { null })
            ps.setString(4, description?.trim()?.ifEmpty { null })
            ps.setString(5, genresJson)
            ps.setLong(6, now)
            ps.setLong(7, entryId)
            ps.executeUpdate()
        }
        syncEntryExtras(entryId)
        notifyChanged()
    }

    fun clearCustomMetadata(entryId: Long) = synchronized(lock) {
        val now = System.currentTimeMillis()
        connection.prepareStatement(
            """
            UPDATE media_entries SET
                custom_title = NULL,
                custom_author = NULL,
                custom_artist = NULL,
                custom_description = NULL,
                custom_genres_json = NULL,
                last_modified_at = ?
            WHERE id = ?
            """.trimIndent(),
        ).use { ps ->
            ps.setLong(1, now)
            ps.setLong(2, entryId)
            ps.executeUpdate()
        }
        syncEntryExtras(entryId)
        notifyChanged()
    }

    fun updateCustomCover(entryId: Long, path: String?) = synchronized(lock) {
        val now = System.currentTimeMillis()
        connection.prepareStatement(
            "UPDATE media_entries SET custom_cover_path = ?, last_modified_at = ? WHERE id = ?",
        ).use { ps ->
            ps.setString(1, path?.trim()?.ifEmpty { null })
            ps.setLong(2, now)
            ps.setLong(3, entryId)
            ps.executeUpdate()
        }
        syncEntryExtras(entryId)
        notifyChanged()
    }

    fun updateCustomBackground(entryId: Long, path: String?) = synchronized(lock) {
        val now = System.currentTimeMillis()
        connection.prepareStatement(
            "UPDATE media_entries SET custom_background_path = ?, last_modified_at = ? WHERE id = ?",
        ).use { ps ->
            ps.setString(1, path?.trim()?.ifEmpty { null })
            ps.setLong(2, now)
            ps.setLong(3, entryId)
            ps.executeUpdate()
        }
        syncEntryExtras(entryId)
        notifyChanged()
    }

    fun updateEntryNotes(entryId: Long, notes: String) = synchronized(lock) {
        val now = System.currentTimeMillis()
        connection.prepareStatement(
            "UPDATE media_entries SET notes = ?, last_modified_at = ? WHERE id = ?",
        ).use { ps ->
            ps.setString(1, notes)
            ps.setLong(2, now)
            ps.setLong(3, entryId)
            ps.executeUpdate()
        }
        getEntryKeyById(entryId)?.let { (mt, srcId, url) ->
            sqlDelight.updateEntryNotes(mt, srcId, url, notes, now)
        }
        notifyChanged()
    }

    fun updateEntryPlayerPrefs(entryId: Long, skipIntroLength: Int, audioLanguage: String) = synchronized(lock) {
        val now = System.currentTimeMillis()
        connection.prepareStatement(
            "UPDATE media_entries SET skip_intro_length = ?, audio_language = ?, last_modified_at = ? WHERE id = ?",
        ).use { ps ->
            ps.setInt(1, skipIntroLength.coerceAtLeast(0))
            ps.setString(2, audioLanguage.trim())
            ps.setLong(3, now)
            ps.setLong(4, entryId)
            ps.executeUpdate()
        }
        getEntryKeyById(entryId)?.let { (mt, srcId, url) ->
            if (mt == MediaType.ANIME) {
                sqlDelight.updateEntryAudioLanguage(srcId, url, audioLanguage.trim())
            }
        }
        syncEntryExtras(entryId)
        notifyChanged()
    }

    /**
     * Stores tracker-provided airing schedule locally. Intentionally excluded from anime backups
     * and never overwritten during backup restore (parity with Android commit #681).
     */
    fun updateEntryAiringTime(
        entryId: Long,
        nextAiringEpisode: Int,
        nextAiringTime: Long,
        notify: Boolean = true,
    ) = synchronized(lock) {
        connection.prepareStatement(
            "UPDATE media_entries SET next_airing_episode = ?, next_airing_time = ? WHERE id = ?",
        ).use { ps ->
            ps.setInt(1, nextAiringEpisode.coerceAtLeast(0))
            ps.setLong(2, nextAiringTime.coerceAtLeast(0L))
            ps.setLong(3, entryId)
            ps.executeUpdate()
        }
        syncEntryExtras(entryId)
        if (notify) notifyChanged()
    }

    fun getEntryAiringTime(entryId: Long): EntryAiringTime? = synchronized(lock) {
        connection.prepareStatement(
            "SELECT id, next_airing_episode, next_airing_time FROM media_entries WHERE id = ?",
        ).use { ps ->
            ps.setLong(1, entryId)
            ps.executeQuery().use { rs ->
                if (rs.next()) {
                    EntryAiringTime(
                        entryId = rs.getLong("id"),
                        nextAiringEpisode = rs.getInt("next_airing_episode"),
                        nextAiringTime = rs.getLong("next_airing_time"),
                    )
                } else {
                    null
                }
            }
        }
    }

    fun getAllAiringTimes(): Map<Long, EntryAiringTime> = synchronized(lock) {
        val result = mutableMapOf<Long, EntryAiringTime>()
        connection.createStatement().use { stmt ->
            stmt.executeQuery(
                "SELECT id, next_airing_episode, next_airing_time FROM media_entries WHERE next_airing_episode > 0 OR next_airing_time > 0",
            ).use { rs ->
                while (rs.next()) {
                    val info = EntryAiringTime(
                        entryId = rs.getLong("id"),
                        nextAiringEpisode = rs.getInt("next_airing_episode"),
                        nextAiringTime = rs.getLong("next_airing_time"),
                    )
                    result[info.entryId] = info
                }
            }
        }
        result
    }

    fun getLatestFetchDates(mediaType: MediaType): Map<Long, Long> = synchronized(lock) {
        val sql = if (mediaType == MediaType.ANIME) {
            "SELECT anime_id AS entry_id, MAX(date_fetch) AS latest_fetch FROM episodes GROUP BY anime_id"
        } else {
            "SELECT manga_id AS entry_id, MAX(date_fetch) AS latest_fetch FROM chapters GROUP BY manga_id"
        }
        val result = mutableMapOf<Long, Long>()
        connection.createStatement().use { stmt ->
            stmt.executeQuery(sql).use { rs ->
                while (rs.next()) {
                    result[rs.getLong("entry_id")] = rs.getLong("latest_fetch")
                }
            }
        }
        result
    }

    data class EntryAiringTime(
        val entryId: Long,
        val nextAiringEpisode: Int,
        val nextAiringTime: Long,
    )

    fun upsertCategory(
        mediaType: MediaType,
        name: String,
        order: Long = 0,
        flags: Long = 0,
        notify: Boolean = true,
    ): Long = synchronized(lock) {
        val trimmed = name.trim()
        val existing = connection.prepareStatement(
            "SELECT id FROM categories WHERE media_type = ? AND name = ?",
        ).use { ps ->
            ps.setString(1, mediaType.name)
            ps.setString(2, trimmed)
            ps.executeQuery().use { rs -> if (rs.next()) rs.getLong(1) else null }
        }
        val id = if (existing != null) {
            connection.prepareStatement(
                "UPDATE categories SET sort_order = ?, flags = ? WHERE id = ?",
            ).use { ps ->
                ps.setLong(1, order)
                ps.setLong(2, flags)
                ps.setLong(3, existing)
                ps.executeUpdate()
            }
            existing
        } else {
            connection.prepareStatement(
                "INSERT INTO categories(media_type, name, sort_order, flags) VALUES (?, ?, ?, ?)",
                Statement.RETURN_GENERATED_KEYS,
            ).use { ps ->
                ps.setString(1, mediaType.name)
                ps.setString(2, trimmed)
                ps.setLong(3, order)
                ps.setLong(4, flags)
                ps.executeUpdate()
                ps.generatedKeys.use { keys -> if (keys.next()) keys.getLong(1) else 0L }
            }
        }
        sqlDelight.upsertCategory(mediaType, trimmed, order, flags)
        if (notify) notifyChanged()
        id
    }

    fun updateEntryUpdateStrategy(
        entryId: Long,
        updateStrategy: Int,
        notify: Boolean = true,
    ) = synchronized(lock) {
        connection.prepareStatement(
            "UPDATE media_entries SET update_strategy = ? WHERE id = ?",
        ).use { ps ->
            ps.setInt(1, updateStrategy)
            ps.setLong(2, entryId)
            ps.executeUpdate()
        }
        getEntryKeyById(entryId)?.let { (mt, srcId, url) ->
            sqlDelight.updateEntryUpdateStrategy(mt, srcId, url, updateStrategy)
        }
        if (notify) notifyChanged()
    }

    fun getEntryUpdateStrategies(): Map<Long, Int> = synchronized(lock) {
        val result = mutableMapOf<Long, Int>()
        connection.createStatement().use { stmt ->
            stmt.executeQuery(
                "SELECT id, update_strategy FROM media_entries WHERE update_strategy != 0",
            ).use { rs ->
                while (rs.next()) {
                    result[rs.getLong("id")] = rs.getInt("update_strategy")
                }
            }
        }
        result
    }

    fun setCategorySecret(
        categoryId: Long,
        secret: Boolean,
        notify: Boolean = true,
    ) = synchronized(lock) {
        connection.prepareStatement("UPDATE categories SET secret = ? WHERE id = ?").use { ps ->
            ps.setInt(1, if (secret) 1 else 0)
            ps.setLong(2, categoryId)
            ps.executeUpdate()
        }
        getCategoryKeyById(categoryId)?.let { (mt, catName) ->
            sqlDelight.setCategorySecret(mt, catName, secret)
        }
        if (notify) notifyChanged()
    }

    fun getSecretCategoryIds(mediaType: MediaType? = null): Set<Long> = synchronized(lock) {
        val result = mutableSetOf<Long>()
        if (mediaType != null) {
            connection.prepareStatement(
                "SELECT id FROM categories WHERE media_type = ? AND secret = 1",
            ).use { ps ->
                ps.setString(1, mediaType.name)
                ps.executeQuery().use { rs ->
                    while (rs.next()) result += rs.getLong("id")
                }
            }
        } else {
            connection.createStatement().use { stmt ->
                stmt.executeQuery("SELECT id FROM categories WHERE secret = 1").use { rs ->
                    while (rs.next()) result += rs.getLong("id")
                }
            }
        }
        result
    }

    fun setCategoryHidden(categoryId: Long, hidden: Boolean) = synchronized(lock) {
        connection.prepareStatement("UPDATE categories SET hidden = ? WHERE id = ?").use { ps ->
            ps.setInt(1, if (hidden) 1 else 0)
            ps.setLong(2, categoryId)
            ps.executeUpdate()
        }
        getCategoryKeyById(categoryId)?.let { (mt, catName) ->
            sqlDelight.setCategoryHidden(mt, catName, hidden)
        }
        notifyChanged()
    }

    fun renameCategory(categoryId: Long, newName: String) = synchronized(lock) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return@synchronized
        val prev = getCategoryKeyById(categoryId)
        connection.prepareStatement("UPDATE categories SET name = ? WHERE id = ?").use { ps ->
            ps.setString(1, trimmed)
            ps.setLong(2, categoryId)
            ps.executeUpdate()
        }
        prev?.let { (mt, oldName) -> sqlDelight.renameCategory(mt, oldName, trimmed) }
        notifyChanged()
    }

    fun deleteCategory(categoryId: Long) = synchronized(lock) {
        val prev = getCategoryKeyById(categoryId)
        connection.prepareStatement("DELETE FROM categories WHERE id = ?").use { ps ->
            ps.setLong(1, categoryId)
            ps.executeUpdate()
        }
        prev?.let { (mt, catName) -> sqlDelight.deleteCategory(mt, catName) }
        notifyChanged()
    }

    fun getCategories(mediaType: MediaType): List<CategoryItem> = synchronized(lock) {
        connection.prepareStatement(
            "SELECT * FROM categories WHERE media_type = ? ORDER BY sort_order ASC, name COLLATE NOCASE ASC",
        ).use { ps ->
            ps.setString(1, mediaType.name)
            ps.executeQuery().use { rs ->
                buildList {
                    while (rs.next()) {
                        add(
                            CategoryItem(
                                id = rs.getLong("id"),
                                mediaType = MediaType.valueOf(rs.getString("media_type")),
                                name = rs.getString("name"),
                                order = rs.getLong("sort_order"),
                                flags = rs.getLong("flags"),
                                hidden = rs.getInt("hidden") == 1,
                            ),
                        )
                    }
                }
            }
        }
    }

    fun setEntryCategories(entryId: Long, categoryIds: List<Long>, notify: Boolean = true) = synchronized(lock) {
        connection.prepareStatement("DELETE FROM entry_categories WHERE entry_id = ?").use { ps ->
            ps.setLong(1, entryId)
            ps.executeUpdate()
        }
        connection.prepareStatement(
            "INSERT OR IGNORE INTO entry_categories(entry_id, category_id) VALUES (?, ?)",
        ).use { ps ->
            categoryIds.distinct().forEach { catId ->
                ps.setLong(1, entryId)
                ps.setLong(2, catId)
                ps.addBatch()
            }
            ps.executeBatch()
        }
        getEntryKeyById(entryId)?.let { (mt, srcId, url) ->
            val catNames = categoryIds.distinct().mapNotNull { getCategoryKeyById(it)?.second }
            sqlDelight.setEntryCategories(mt, srcId, url, catNames)
        }
        if (notify) notifyChanged()
    }

    private fun getEntryCategoryIdsInternal(entryId: Long): List<Long> {
        return connection.prepareStatement("SELECT category_id FROM entry_categories WHERE entry_id = ?").use { ps ->
            ps.setLong(1, entryId)
            ps.executeQuery().use { rs ->
                buildList { while (rs.next()) add(rs.getLong(1)) }
            }
        }
    }

    fun upsertEpisodes(animeId: Long, episodes: List<EpisodeItem>, notify: Boolean = true) = synchronized(lock) {
        connection.autoCommit = false
        try {
            val selectStmt = connection.prepareStatement("SELECT id FROM episodes WHERE anime_id = ? AND url = ?")
            val insertStmt = connection.prepareStatement(
                """
                INSERT INTO episodes(
                    anime_id, url, name, episode_number, scanlator, summary, preview_url,
                    seen, bookmark, fillermark, last_second_seen, total_seconds,
                    date_fetch, date_upload, date_upload_override, source_order
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """.trimIndent(),
            )
            val updateStmt = connection.prepareStatement(
                """
                UPDATE episodes SET
                    name = ?, episode_number = ?, scanlator = ?, summary = ?, preview_url = ?,
                    seen = CASE WHEN ? = 1 THEN 1 ELSE seen END,
                    bookmark = CASE WHEN ? = 1 THEN 1 ELSE bookmark END,
                    fillermark = CASE WHEN ? = 1 THEN 1 ELSE fillermark END,
                    last_second_seen = CASE WHEN ? > last_second_seen THEN ? ELSE last_second_seen END,
                    total_seconds = CASE WHEN ? > total_seconds THEN ? ELSE total_seconds END,
                    date_upload = CASE WHEN ? > 0 THEN ? ELSE date_upload END,
                    date_upload_override = CASE WHEN ? > 0 THEN ? ELSE date_upload_override END,
                    source_order = ?
                WHERE id = ?
                """.trimIndent(),
            )
            val now = System.currentTimeMillis()
            episodes.forEach { ep ->
                selectStmt.setLong(1, animeId)
                selectStmt.setString(2, ep.url)
                val existingId = selectStmt.executeQuery().use { rs -> if (rs.next()) rs.getLong(1) else null }
                if (existingId != null) {
                    updateStmt.setString(1, ep.name)
                    updateStmt.setDouble(2, ep.episodeNumber)
                    updateStmt.setString(3, ep.scanlator)
                    updateStmt.setString(4, ep.summary)
                    updateStmt.setString(5, ep.previewUrl)
                    updateStmt.setInt(6, if (ep.seen) 1 else 0)
                    updateStmt.setInt(7, if (ep.bookmark) 1 else 0)
                    updateStmt.setInt(8, if (ep.fillermark) 1 else 0)
                    updateStmt.setLong(9, ep.lastSecondSeen)
                    updateStmt.setLong(10, ep.lastSecondSeen)
                    updateStmt.setLong(11, ep.totalSeconds)
                    updateStmt.setLong(12, ep.totalSeconds)
                    updateStmt.setLong(13, ep.dateUpload)
                    updateStmt.setLong(14, ep.dateUpload)
                    updateStmt.setLong(15, ep.dateUploadOverride)
                    updateStmt.setLong(16, ep.dateUploadOverride)
                    updateStmt.setLong(17, ep.sourceOrder)
                    updateStmt.setLong(18, existingId)
                    updateStmt.executeUpdate()
                } else {
                    insertStmt.setLong(1, animeId)
                    insertStmt.setString(2, ep.url)
                    insertStmt.setString(3, ep.name)
                    insertStmt.setDouble(4, ep.episodeNumber)
                    insertStmt.setString(5, ep.scanlator)
                    insertStmt.setString(6, ep.summary)
                    insertStmt.setString(7, ep.previewUrl)
                    insertStmt.setInt(8, if (ep.seen) 1 else 0)
                    insertStmt.setInt(9, if (ep.bookmark) 1 else 0)
                    insertStmt.setInt(10, if (ep.fillermark) 1 else 0)
                    insertStmt.setLong(11, ep.lastSecondSeen)
                    insertStmt.setLong(12, ep.totalSeconds)
                    insertStmt.setLong(13, if (ep.dateFetch > 0) ep.dateFetch else now)
                    insertStmt.setLong(14, ep.dateUpload)
                    insertStmt.setLong(15, ep.dateUploadOverride)
                    insertStmt.setLong(16, ep.sourceOrder)
                    insertStmt.executeUpdate()
                }
            }
            selectStmt.close()
            insertStmt.close()
            updateStmt.close()
            connection.prepareStatement("UPDATE media_entries SET last_updated_at = ? WHERE id = ?").use { ps ->
                ps.setLong(1, now)
                ps.setLong(2, animeId)
                ps.executeUpdate()
            }
            connection.commit()
        } catch (e: Exception) {
            connection.rollback()
            throw e
        } finally {
            connection.autoCommit = true
        }
        getEntryKeyById(animeId)?.let { (_, srcId, url) ->
            sqlDelight.upsertEpisodes(srcId, url, episodes, System.currentTimeMillis())
        }
        if (notify) notifyChanged()
    }

    fun getEpisodes(animeId: Long): List<EpisodeItem> = synchronized(lock) {
        connection.prepareStatement(
            "SELECT * FROM episodes WHERE anime_id = ? ORDER BY source_order ASC, episode_number DESC",
        ).use { ps ->
            ps.setLong(1, animeId)
            ps.executeQuery().use { rs ->
                buildList {
                    while (rs.next()) add(rs.toEpisodeItem())
                }
            }
        }
    }

    fun getEpisodeByUrl(animeId: Long, url: String): EpisodeItem? = synchronized(lock) {
        connection.prepareStatement("SELECT * FROM episodes WHERE anime_id = ? AND url = ?").use { ps ->
            ps.setLong(1, animeId)
            ps.setString(2, url)
            ps.executeQuery().use { rs -> if (rs.next()) rs.toEpisodeItem() else null }
        }
    }

    fun updateEpisodeProgress(
        episodeId: Long,
        lastSecondSeen: Long,
        totalSeconds: Long,
        seen: Boolean,
        recordHistory: Boolean = true,
    ) = synchronized(lock) {
        connection.prepareStatement(
            "UPDATE episodes SET last_second_seen = ?, total_seconds = ?, seen = ? WHERE id = ?",
        ).use { ps ->
            ps.setLong(1, lastSecondSeen.coerceAtLeast(0))
            ps.setLong(2, totalSeconds.coerceAtLeast(0))
            ps.setInt(3, if (seen) 1 else 0)
            ps.setLong(4, episodeId)
            ps.executeUpdate()
        }
        if (recordHistory) {
            val animeId = connection.prepareStatement("SELECT anime_id FROM episodes WHERE id = ?").use { ps ->
                ps.setLong(1, episodeId)
                ps.executeQuery().use { rs -> if (rs.next()) rs.getLong(1) else null }
            }
            if (animeId != null) {
                upsertHistoryInternal(MediaType.ANIME, animeId, episodeId, System.currentTimeMillis())
            }
        }
        getEpisodeKeyById(episodeId)?.let { (srcId, animeUrl, epUrl) ->
            sqlDelight.updateEpisodeProgress(srcId, animeUrl, epUrl, lastSecondSeen.coerceAtLeast(0), totalSeconds.coerceAtLeast(0), seen)
        }
        notifyChanged()
    }

    fun setEpisodeSeen(episodeId: Long, seen: Boolean) = synchronized(lock) {
        connection.prepareStatement("UPDATE episodes SET seen = ? WHERE id = ?").use { ps ->
            ps.setInt(1, if (seen) 1 else 0)
            ps.setLong(2, episodeId)
            ps.executeUpdate()
        }
        getEpisodeKeyById(episodeId)?.let { (srcId, animeUrl, epUrl) ->
            sqlDelight.setEpisodeFlag(srcId, animeUrl, epUrl, seen = seen)
        }
        notifyChanged()
    }

    fun setEpisodeFillermark(episodeId: Long, fillermark: Boolean) = synchronized(lock) {
        connection.prepareStatement("UPDATE episodes SET fillermark = ? WHERE id = ?").use { ps ->
            ps.setInt(1, if (fillermark) 1 else 0)
            ps.setLong(2, episodeId)
            ps.executeUpdate()
        }
        getEpisodeKeyById(episodeId)?.let { (srcId, animeUrl, epUrl) ->
            sqlDelight.setEpisodeFlag(srcId, animeUrl, epUrl, fillermark = fillermark)
        }
        notifyChanged()
    }

    fun setEpisodeBookmark(episodeId: Long, bookmark: Boolean) = synchronized(lock) {
        connection.prepareStatement("UPDATE episodes SET bookmark = ? WHERE id = ?").use { ps ->
            ps.setInt(1, if (bookmark) 1 else 0)
            ps.setLong(2, episodeId)
            ps.executeUpdate()
        }
        getEpisodeKeyById(episodeId)?.let { (srcId, animeUrl, epUrl) ->
            sqlDelight.setEpisodeFlag(srcId, animeUrl, epUrl, bookmark = bookmark)
        }
        notifyChanged()
    }

    fun setEpisodeDateOverride(episodeId: Long, dateMillis: Long) = synchronized(lock) {
        connection.prepareStatement("UPDATE episodes SET date_upload_override = ? WHERE id = ?").use { ps ->
            ps.setLong(1, dateMillis.coerceAtLeast(0))
            ps.setLong(2, episodeId)
            ps.executeUpdate()
        }
        getEpisodeKeyById(episodeId)?.let { (srcId, animeUrl, epUrl) ->
            sqlDelight.setEpisodeFlag(srcId, animeUrl, epUrl, dateUploadOverride = dateMillis.coerceAtLeast(0))
        }
        notifyChanged()
    }

    fun upsertChapters(mangaId: Long, chapters: List<ChapterItem>, notify: Boolean = true) = synchronized(lock) {
        connection.autoCommit = false
        try {
            val selectStmt = connection.prepareStatement("SELECT id FROM chapters WHERE manga_id = ? AND url = ?")
            val insertStmt = connection.prepareStatement(
                """
                INSERT INTO chapters(
                    manga_id, url, name, chapter_number, scanlator,
                    read, bookmark, last_page_read, date_fetch, date_upload, date_upload_override, source_order
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """.trimIndent(),
            )
            val updateStmt = connection.prepareStatement(
                """
                UPDATE chapters SET
                    name = ?, chapter_number = ?, scanlator = ?,
                    read = CASE WHEN ? = 1 THEN 1 ELSE read END,
                    bookmark = CASE WHEN ? = 1 THEN 1 ELSE bookmark END,
                    last_page_read = CASE WHEN ? > last_page_read THEN ? ELSE last_page_read END,
                    date_upload = CASE WHEN ? > 0 THEN ? ELSE date_upload END,
                    date_upload_override = CASE WHEN ? > 0 THEN ? ELSE date_upload_override END,
                    source_order = ?
                WHERE id = ?
                """.trimIndent(),
            )
            val now = System.currentTimeMillis()
            chapters.forEach { ch ->
                selectStmt.setLong(1, mangaId)
                selectStmt.setString(2, ch.url)
                val existingId = selectStmt.executeQuery().use { rs -> if (rs.next()) rs.getLong(1) else null }
                if (existingId != null) {
                    updateStmt.setString(1, ch.name)
                    updateStmt.setDouble(2, ch.chapterNumber)
                    updateStmt.setString(3, ch.scanlator)
                    updateStmt.setInt(4, if (ch.read) 1 else 0)
                    updateStmt.setInt(5, if (ch.bookmark) 1 else 0)
                    updateStmt.setLong(6, ch.lastPageRead)
                    updateStmt.setLong(7, ch.lastPageRead)
                    updateStmt.setLong(8, ch.dateUpload)
                    updateStmt.setLong(9, ch.dateUpload)
                    updateStmt.setLong(10, ch.dateUploadOverride)
                    updateStmt.setLong(11, ch.dateUploadOverride)
                    updateStmt.setLong(12, ch.sourceOrder)
                    updateStmt.setLong(13, existingId)
                    updateStmt.executeUpdate()
                } else {
                    insertStmt.setLong(1, mangaId)
                    insertStmt.setString(2, ch.url)
                    insertStmt.setString(3, ch.name)
                    insertStmt.setDouble(4, ch.chapterNumber)
                    insertStmt.setString(5, ch.scanlator)
                    insertStmt.setInt(6, if (ch.read) 1 else 0)
                    insertStmt.setInt(7, if (ch.bookmark) 1 else 0)
                    insertStmt.setLong(8, ch.lastPageRead)
                    insertStmt.setLong(9, if (ch.dateFetch > 0) ch.dateFetch else now)
                    insertStmt.setLong(10, ch.dateUpload)
                    insertStmt.setLong(11, ch.dateUploadOverride)
                    insertStmt.setLong(12, ch.sourceOrder)
                    insertStmt.executeUpdate()
                }
            }
            selectStmt.close()
            insertStmt.close()
            updateStmt.close()
            connection.prepareStatement("UPDATE media_entries SET last_updated_at = ? WHERE id = ?").use { ps ->
                ps.setLong(1, now)
                ps.setLong(2, mangaId)
                ps.executeUpdate()
            }
            connection.commit()
        } catch (e: Exception) {
            connection.rollback()
            throw e
        } finally {
            connection.autoCommit = true
        }
        getEntryKeyById(mangaId)?.let { (_, srcId, url) ->
            sqlDelight.upsertChapters(srcId, url, chapters, System.currentTimeMillis())
        }
        if (notify) notifyChanged()
    }

    fun getChapters(mangaId: Long): List<ChapterItem> = synchronized(lock) {
        connection.prepareStatement(
            "SELECT * FROM chapters WHERE manga_id = ? ORDER BY source_order ASC, chapter_number DESC",
        ).use { ps ->
            ps.setLong(1, mangaId)
            ps.executeQuery().use { rs ->
                buildList {
                    while (rs.next()) add(rs.toChapterItem())
                }
            }
        }
    }

    fun getChapterByUrl(mangaId: Long, url: String): ChapterItem? = synchronized(lock) {
        connection.prepareStatement("SELECT * FROM chapters WHERE manga_id = ? AND url = ?").use { ps ->
            ps.setLong(1, mangaId)
            ps.setString(2, url)
            ps.executeQuery().use { rs -> if (rs.next()) rs.toChapterItem() else null }
        }
    }

    fun updateChapterProgress(
        chapterId: Long,
        lastPageRead: Long,
        read: Boolean,
        recordHistory: Boolean = true,
    ) = synchronized(lock) {
        connection.prepareStatement(
            "UPDATE chapters SET last_page_read = ?, read = ? WHERE id = ?",
        ).use { ps ->
            ps.setLong(1, lastPageRead.coerceAtLeast(0))
            ps.setInt(2, if (read) 1 else 0)
            ps.setLong(3, chapterId)
            ps.executeUpdate()
        }
        if (recordHistory) {
            val mangaId = connection.prepareStatement("SELECT manga_id FROM chapters WHERE id = ?").use { ps ->
                ps.setLong(1, chapterId)
                ps.executeQuery().use { rs -> if (rs.next()) rs.getLong(1) else null }
            }
            if (mangaId != null) {
                upsertHistoryInternal(MediaType.MANGA, mangaId, chapterId, System.currentTimeMillis())
            }
        }
        getChapterKeyById(chapterId)?.let { (srcId, mangaUrl, chUrl) ->
            sqlDelight.setChapterFlag(srcId, mangaUrl, chUrl, read = read, lastPageRead = lastPageRead.coerceAtLeast(0))
        }
        notifyChanged()
    }

    fun setChapterRead(chapterId: Long, read: Boolean) = synchronized(lock) {
        connection.prepareStatement("UPDATE chapters SET read = ? WHERE id = ?").use { ps ->
            ps.setInt(1, if (read) 1 else 0)
            ps.setLong(2, chapterId)
            ps.executeUpdate()
        }
        getChapterKeyById(chapterId)?.let { (srcId, mangaUrl, chUrl) ->
            sqlDelight.setChapterFlag(srcId, mangaUrl, chUrl, read = read)
        }
        notifyChanged()
    }

    fun setChapterBookmark(chapterId: Long, bookmark: Boolean) = synchronized(lock) {
        connection.prepareStatement("UPDATE chapters SET bookmark = ? WHERE id = ?").use { ps ->
            ps.setInt(1, if (bookmark) 1 else 0)
            ps.setLong(2, chapterId)
            ps.executeUpdate()
        }
        getChapterKeyById(chapterId)?.let { (srcId, mangaUrl, chUrl) ->
            sqlDelight.setChapterFlag(srcId, mangaUrl, chUrl, bookmark = bookmark)
        }
        notifyChanged()
    }

    fun setChapterDateOverride(chapterId: Long, dateMillis: Long) = synchronized(lock) {
        connection.prepareStatement("UPDATE chapters SET date_upload_override = ? WHERE id = ?").use { ps ->
            ps.setLong(1, dateMillis.coerceAtLeast(0))
            ps.setLong(2, chapterId)
            ps.executeUpdate()
        }
        getChapterKeyById(chapterId)?.let { (srcId, mangaUrl, chUrl) ->
            sqlDelight.setChapterFlag(srcId, mangaUrl, chUrl, dateUploadOverride = dateMillis.coerceAtLeast(0))
        }
        notifyChanged()
    }

    fun upsertHistory(
        mediaType: MediaType,
        entryId: Long,
        itemId: Long,
        lastReadAt: Long,
        notify: Boolean = true,
    ) = synchronized(lock) {
        upsertHistoryInternal(mediaType, entryId, itemId, lastReadAt)
        if (notify) notifyChanged()
    }

    private fun upsertHistoryInternal(mediaType: MediaType, entryId: Long, itemId: Long, lastReadAt: Long) {
        connection.prepareStatement(
            """
            INSERT INTO history(media_type, entry_id, item_id, last_read_at)
            VALUES (?, ?, ?, ?)
            ON CONFLICT(media_type, item_id) DO UPDATE SET last_read_at = MAX(last_read_at, excluded.last_read_at)
            """.trimIndent(),
        ).use { ps ->
            ps.setString(1, mediaType.name)
            ps.setLong(2, entryId)
            ps.setLong(3, itemId)
            ps.setLong(4, lastReadAt)
            ps.executeUpdate()
        }
        val itemKey = if (mediaType == MediaType.ANIME) getEpisodeKeyById(itemId) else getChapterKeyById(itemId)
        itemKey?.let { (srcId, entryUrl, itemUrl) ->
            sqlDelight.upsertHistory(mediaType, srcId, entryUrl, itemUrl, lastReadAt)
        }
    }

    fun getHistory(limit: Int = 50): List<HistoryItem> = synchronized(lock) {
        val sql = """
            SELECT
                h.id, h.media_type, h.entry_id, h.item_id, h.last_read_at,
                COALESCE(NULLIF(m.custom_title, ''), m.title) AS entry_title,
                COALESCE(NULLIF(m.custom_cover_path, ''), m.thumbnail_url) AS thumbnail_url,
                COALESCE(NULLIF(m.custom_background_path, ''), m.background_url) AS background_url,
                m.source_id,
                CASE WHEN h.media_type = 'ANIME' THEN e.name ELSE c.name END AS item_name,
                CASE WHEN h.media_type = 'ANIME' THEN e.last_second_seen ELSE c.last_page_read END AS progress_current,
                CASE WHEN h.media_type = 'ANIME' THEN e.total_seconds ELSE 0 END AS progress_total,
                CASE WHEN h.media_type = 'ANIME' THEN e.seen ELSE c.read END AS completed
            FROM history h
            JOIN media_entries m ON m.id = h.entry_id
            LEFT JOIN episodes e ON h.media_type = 'ANIME' AND e.id = h.item_id
            LEFT JOIN chapters c ON h.media_type = 'MANGA' AND c.id = h.item_id
            WHERE (h.media_type = 'ANIME' AND e.id IS NOT NULL)
               OR (h.media_type = 'MANGA' AND c.id IS NOT NULL)
            ORDER BY h.last_read_at DESC
            LIMIT ?
        """.trimIndent()
        connection.prepareStatement(sql).use { ps ->
            ps.setInt(1, limit)
            ps.executeQuery().use { rs ->
                buildList {
                    while (rs.next()) {
                        add(
                            HistoryItem(
                                id = rs.getLong("id"),
                                mediaType = MediaType.valueOf(rs.getString("media_type")),
                                entryId = rs.getLong("entry_id"),
                                itemId = rs.getLong("item_id"),
                                entryTitle = rs.getString("entry_title"),
                                itemName = rs.getString("item_name") ?: "",
                                thumbnailUrl = rs.getString("thumbnail_url"),
                                backgroundUrl = rs.getString("background_url"),
                                sourceId = rs.getLong("source_id"),
                                lastReadAt = rs.getLong("last_read_at"),
                                progressCurrent = rs.getLong("progress_current"),
                                progressTotal = rs.getLong("progress_total"),
                                completed = rs.getInt("completed") == 1,
                            ),
                        )
                    }
                }
            }
        }
    }

    fun getRecentUpdates(mediaType: MediaType, limit: Int = 100): List<UpdateEntryItem> = synchronized(lock) {
        val sql = if (mediaType == MediaType.ANIME) {
            """
            SELECT
                m.id AS entry_id, e.id AS item_id, m.media_type,
                COALESCE(NULLIF(m.custom_title, ''), m.title) AS entry_title,
                e.name AS item_name, e.url AS item_url, m.source_id,
                COALESCE(NULLIF(m.custom_cover_path, ''), m.thumbnail_url) AS thumbnail_url,
                e.seen AS completed, e.bookmark, e.date_fetch,
                CASE WHEN e.date_upload_override > 0 THEN e.date_upload_override ELSE e.date_upload END AS date_upload,
                e.last_second_seen AS last_progress, e.total_seconds, e.scanlator
            FROM episodes e
            JOIN media_entries m ON m.id = e.anime_id
            WHERE m.favorite = 1
            ORDER BY e.date_fetch DESC, e.id DESC
            LIMIT ?
            """.trimIndent()
        } else {
            """
            SELECT
                m.id AS entry_id, c.id AS item_id, m.media_type,
                COALESCE(NULLIF(m.custom_title, ''), m.title) AS entry_title,
                c.name AS item_name, c.url AS item_url, m.source_id,
                COALESCE(NULLIF(m.custom_cover_path, ''), m.thumbnail_url) AS thumbnail_url,
                c.read AS completed, c.bookmark, c.date_fetch,
                CASE WHEN c.date_upload_override > 0 THEN c.date_upload_override ELSE c.date_upload END AS date_upload,
                c.last_page_read AS last_progress, 0 AS total_seconds, c.scanlator
            FROM chapters c
            JOIN media_entries m ON m.id = c.manga_id
            WHERE m.favorite = 1
            ORDER BY c.date_fetch DESC, c.id DESC
            LIMIT ?
            """.trimIndent()
        }
        connection.prepareStatement(sql).use { ps ->
            ps.setInt(1, limit)
            ps.executeQuery().use { rs ->
                buildList {
                    while (rs.next()) {
                        add(
                            UpdateEntryItem(
                                entryId = rs.getLong("entry_id"),
                                itemId = rs.getLong("item_id"),
                                mediaType = MediaType.valueOf(rs.getString("media_type")),
                                entryTitle = rs.getString("entry_title"),
                                itemName = rs.getString("item_name"),
                                itemUrl = rs.getString("item_url"),
                                sourceId = rs.getLong("source_id"),
                                thumbnailUrl = rs.getString("thumbnail_url"),
                                completed = rs.getInt("completed") == 1,
                                bookmark = rs.getInt("bookmark") == 1,
                                dateFetch = rs.getLong("date_fetch"),
                                dateUpload = rs.getLong("date_upload"),
                                lastSecondOrPage = rs.getLong("last_progress"),
                                totalSeconds = rs.getLong("total_seconds"),
                                scanlator = rs.getString("scanlator"),
                            ),
                        )
                    }
                }
            }
        }
    }

    fun deleteHistoryItem(historyId: Long) = synchronized(lock) {
        val histInfo = connection.prepareStatement("SELECT media_type, item_id FROM history WHERE id = ?").use { ps ->
            ps.setLong(1, historyId)
            ps.executeQuery().use { rs ->
                if (rs.next()) MediaType.valueOf(rs.getString("media_type")) to rs.getLong("item_id") else null
            }
        }
        connection.prepareStatement("DELETE FROM history WHERE id = ?").use { ps ->
            ps.setLong(1, historyId)
            ps.executeUpdate()
        }
        histInfo?.let { (mt, itemId) ->
            val key = if (mt == MediaType.ANIME) getEpisodeKeyById(itemId) else getChapterKeyById(itemId)
            key?.let { (srcId, entryUrl, itemUrl) -> sqlDelight.resetHistoryByItem(mt, srcId, entryUrl, itemUrl) }
        }
        notifyChanged()
    }

    fun clearHistory() = synchronized(lock) {
        connection.createStatement().use { stmt -> stmt.execute("DELETE FROM history") }
        sqlDelight.clearHistory()
        notifyChanged()
    }

    fun upsertTrack(track: TrackItem, notify: Boolean = true) = synchronized(lock) {
        connection.prepareStatement(
            """
            INSERT INTO tracks(
                media_type, entry_id, tracker_id, remote_id, library_id, title,
                progress, total_count, status, score, remote_url,
                start_date, finish_date, is_private
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT(entry_id, tracker_id) DO UPDATE SET
                remote_id = excluded.remote_id,
                library_id = excluded.library_id,
                title = excluded.title,
                progress = excluded.progress,
                total_count = excluded.total_count,
                status = excluded.status,
                score = excluded.score,
                remote_url = excluded.remote_url,
                start_date = excluded.start_date,
                finish_date = excluded.finish_date,
                is_private = excluded.is_private
            """.trimIndent(),
        ).use { ps ->
            ps.setString(1, track.mediaType.name)
            ps.setLong(2, track.entryId)
            ps.setLong(3, track.trackerId)
            ps.setLong(4, track.remoteId)
            if (track.libraryId != null) ps.setLong(5, track.libraryId) else ps.setNull(5, Types.INTEGER)
            ps.setString(6, track.title)
            ps.setDouble(7, track.progress)
            ps.setLong(8, track.totalCount)
            ps.setLong(9, track.status)
            ps.setDouble(10, track.score)
            ps.setString(11, track.remoteUrl)
            ps.setLong(12, track.startDate)
            ps.setLong(13, track.finishDate)
            ps.setInt(14, if (track.isPrivate) 1 else 0)
            ps.executeUpdate()
        }
        getEntryKeyById(track.entryId)?.let { (_, srcId, url) ->
            sqlDelight.upsertTrack(srcId, url, track)
        }
        if (notify) notifyChanged()
    }

    fun getTracks(entryId: Long): List<TrackItem> = synchronized(lock) {
        val entryKey = getEntryKeyById(entryId)
        if (entryKey != null) {
            val (mt, srcId, url) = entryKey
            val live = sqlDelight.getTracksByKey(mt, srcId, url)
            if (live.isNotEmpty()) {
                return@synchronized live.map { it.copy(entryId = entryId) }
            }
        }
        connection.prepareStatement("SELECT * FROM tracks WHERE entry_id = ?").use { ps ->
            ps.setLong(1, entryId)
            ps.executeQuery().use { rs ->
                buildList {
                    while (rs.next()) {
                        val libIdRaw = rs.getLong("library_id")
                        val libId = if (rs.wasNull()) null else libIdRaw
                        add(
                            TrackItem(
                                id = rs.getLong("id"),
                                mediaType = MediaType.valueOf(rs.getString("media_type")),
                                entryId = rs.getLong("entry_id"),
                                trackerId = rs.getLong("tracker_id"),
                                remoteId = rs.getLong("remote_id"),
                                libraryId = libId,
                                title = rs.getString("title"),
                                progress = rs.getDouble("progress"),
                                totalCount = rs.getLong("total_count"),
                                status = rs.getLong("status"),
                                score = rs.getDouble("score"),
                                remoteUrl = rs.getString("remote_url"),
                                startDate = rs.getLong("start_date"),
                                finishDate = rs.getLong("finish_date"),
                                isPrivate = rs.getInt("is_private") == 1,
                            ),
                        )
                    }
                }
            }
        }
    }

    fun deleteTrack(entryId: Long, trackerId: Long) = synchronized(lock) {
        connection.prepareStatement("DELETE FROM tracks WHERE entry_id = ? AND tracker_id = ?").use { ps ->
            ps.setLong(1, entryId)
            ps.setLong(2, trackerId)
            ps.executeUpdate()
        }
        getEntryKeyById(entryId)?.let { (mt, srcId, url) ->
            sqlDelight.deleteTrack(mt, srcId, url, trackerId)
        }
        notifyChanged()
    }

    fun upsertExtensionRepo(repo: ExtensionRepo) = synchronized(lock) {
        connection.prepareStatement(
            """
            INSERT INTO extension_repos(media_type, name, base_url, index_url, last_synced_at, enabled)
            VALUES (?, ?, ?, ?, ?, ?)
            ON CONFLICT(media_type, index_url) DO UPDATE SET
                name = excluded.name,
                base_url = excluded.base_url,
                last_synced_at = excluded.last_synced_at,
                enabled = excluded.enabled
            """.trimIndent(),
        ).use { ps ->
            ps.setString(1, repo.mediaType.name)
            ps.setString(2, repo.name)
            ps.setString(3, repo.baseUrl)
            ps.setString(4, repo.indexUrl)
            ps.setLong(5, repo.lastSyncedAt)
            ps.setInt(6, if (repo.enabled) 1 else 0)
            ps.executeUpdate()
        }
        sqlDelight.upsertExtensionRepo(repo)
        notifyChanged()
    }

    fun setRepoEnabled(repoId: Long, enabled: Boolean) = synchronized(lock) {
        connection.prepareStatement("UPDATE extension_repos SET enabled = ? WHERE id = ?").use { ps ->
            ps.setInt(1, if (enabled) 1 else 0)
            ps.setLong(2, repoId)
            ps.executeUpdate()
        }
        notifyChanged()
    }

    fun getExtensionRepos(mediaType: MediaType? = null): List<ExtensionRepo> = synchronized(lock) {
        val sql = if (mediaType != null) {
            "SELECT * FROM extension_repos WHERE media_type = ? ORDER BY name COLLATE NOCASE ASC"
        } else {
            "SELECT * FROM extension_repos ORDER BY media_type, name COLLATE NOCASE ASC"
        }
        connection.prepareStatement(sql).use { ps ->
            if (mediaType != null) ps.setString(1, mediaType.name)
            ps.executeQuery().use { rs ->
                buildList {
                    while (rs.next()) {
                        add(
                            ExtensionRepo(
                                id = rs.getLong("id"),
                                mediaType = MediaType.valueOf(rs.getString("media_type")),
                                name = rs.getString("name"),
                                baseUrl = rs.getString("base_url"),
                                indexUrl = rs.getString("index_url"),
                                lastSyncedAt = rs.getLong("last_synced_at"),
                                enabled = rs.getInt("enabled") == 1,
                            ),
                        )
                    }
                }
            }
        }
    }

    fun deleteExtensionRepo(repoId: Long) = synchronized(lock) {
        val baseUrl = getRepoBaseUrlById(repoId)
        connection.prepareStatement("DELETE FROM extension_repos WHERE id = ?").use { ps ->
            ps.setLong(1, repoId)
            ps.executeUpdate()
        }
        baseUrl?.let { sqlDelight.deleteExtensionRepoByBaseUrl(it) }
        notifyChanged()
    }

    fun upsertInstalledExtension(record: InstalledExtensionRecord) = synchronized(lock) {
        connection.prepareStatement(
            """
            INSERT INTO installed_extensions(
                pkg_name, media_type, name, version_name, version_code, lang, nsfw, apk_path, icon_url
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT(pkg_name, media_type) DO UPDATE SET
                name = excluded.name,
                version_name = excluded.version_name,
                version_code = excluded.version_code,
                lang = excluded.lang,
                nsfw = excluded.nsfw,
                apk_path = excluded.apk_path,
                icon_url = excluded.icon_url
            """.trimIndent(),
        ).use { ps ->
            ps.setString(1, record.pkgName)
            ps.setString(2, record.mediaType.name)
            ps.setString(3, record.name)
            ps.setString(4, record.versionName)
            ps.setLong(5, record.versionCode)
            ps.setString(6, record.lang)
            ps.setInt(7, if (record.nsfw) 1 else 0)
            ps.setString(8, record.apkPath)
            ps.setString(9, record.iconUrl)
            ps.executeUpdate()
        }
        notifyChanged()
    }

    fun getInstalledExtensions(): List<InstalledExtensionRecord> = synchronized(lock) {
        connection.prepareStatement("SELECT * FROM installed_extensions ORDER BY name COLLATE NOCASE ASC").use { ps ->
            ps.executeQuery().use { rs ->
                buildList {
                    while (rs.next()) {
                        add(
                            InstalledExtensionRecord(
                                pkgName = rs.getString("pkg_name"),
                                mediaType = MediaType.valueOf(rs.getString("media_type")),
                                name = rs.getString("name"),
                                versionName = rs.getString("version_name"),
                                versionCode = rs.getLong("version_code"),
                                lang = rs.getString("lang"),
                                nsfw = rs.getInt("nsfw") == 1,
                                apkPath = rs.getString("apk_path"),
                                iconUrl = rs.getString("icon_url"),
                            ),
                        )
                    }
                }
            }
        }
    }

    fun deleteInstalledExtension(pkgName: String, mediaType: MediaType) = synchronized(lock) {
        connection.prepareStatement(
            "DELETE FROM installed_extensions WHERE pkg_name = ? AND media_type = ?",
        ).use { ps ->
            ps.setString(1, pkgName)
            ps.setString(2, mediaType.name)
            ps.executeUpdate()
        }
        notifyChanged()
    }

    fun insertLibraryUpdateError(
        entryId: Long,
        entryTitle: String,
        mediaType: MediaType,
        sourceId: Long,
        message: String,
    ) = synchronized(lock) {
        connection.prepareStatement(
            """
            INSERT INTO library_update_errors(entry_id, entry_title, media_type, source_id, message, timestamp)
            VALUES (?, ?, ?, ?, ?, ?)
            """.trimIndent(),
        ).use { ps ->
            ps.setLong(1, entryId)
            ps.setString(2, entryTitle)
            ps.setString(3, mediaType.name)
            ps.setLong(4, sourceId)
            ps.setString(5, message)
            ps.setLong(6, System.currentTimeMillis())
            ps.executeUpdate()
        }
        notifyChanged()
    }

    fun getLibraryUpdateErrors(): List<LibraryUpdateErrorItem> = synchronized(lock) {
        connection.prepareStatement(
            "SELECT * FROM library_update_errors ORDER BY timestamp DESC, id DESC",
        ).use { ps ->
            ps.executeQuery().use { rs ->
                buildList {
                    while (rs.next()) {
                        add(
                            LibraryUpdateErrorItem(
                                id = rs.getLong("id"),
                                entryId = rs.getLong("entry_id"),
                                entryTitle = rs.getString("entry_title"),
                                mediaType = MediaType.valueOf(rs.getString("media_type")),
                                sourceId = rs.getLong("source_id"),
                                message = rs.getString("message"),
                                timestamp = rs.getLong("timestamp"),
                            ),
                        )
                    }
                }
            }
        }
    }

    fun clearLibraryUpdateErrors() = synchronized(lock) {
        connection.createStatement().use { stmt -> stmt.execute("DELETE FROM library_update_errors") }
        notifyChanged()
    }

    fun upsertFeedItem(item: FeedSavedSearchItem): Long = synchronized(lock) {
        val id = if (item.id > 0L) {
            connection.prepareStatement(
                """
                UPDATE feed_items SET
                    media_type = ?, source_id = ?, name = ?, query = ?,
                    filters_json = ?, global = ?, sort_order = ?
                WHERE id = ?
                """.trimIndent(),
            ).use { ps ->
                ps.setString(1, item.mediaType.name)
                ps.setLong(2, item.sourceId)
                ps.setString(3, item.name)
                ps.setString(4, item.query)
                ps.setString(5, item.filtersJson)
                ps.setInt(6, if (item.global) 1 else 0)
                ps.setInt(7, item.sortOrder)
                ps.setLong(8, item.id)
                ps.executeUpdate()
            }
            item.id
        } else {
            connection.prepareStatement(
                """
                INSERT INTO feed_items(media_type, source_id, name, query, filters_json, global, sort_order)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """.trimIndent(),
                Statement.RETURN_GENERATED_KEYS,
            ).use { ps ->
                ps.setString(1, item.mediaType.name)
                ps.setLong(2, item.sourceId)
                ps.setString(3, item.name)
                ps.setString(4, item.query)
                ps.setString(5, item.filtersJson)
                ps.setInt(6, if (item.global) 1 else 0)
                ps.setInt(7, item.sortOrder)
                ps.executeUpdate()
                ps.generatedKeys.use { keys -> if (keys.next()) keys.getLong(1) else 0L }
            }
        }
        notifyChanged()
        id
    }

    fun findLibraryDuplicates(mediaType: MediaType, title: String, excludeEntryId: Long): List<MediaEntry> =
        synchronized(lock) {
            val target = title.trim().lowercase()
            if (target.isEmpty()) return emptyList()
            val results = mutableListOf<MediaEntry>()
            connection.prepareStatement(
                """
                SELECT * FROM media_entries
                WHERE media_type = ? AND favorite = 1 AND id != ?
                """.trimIndent(),
            ).use { ps ->
                ps.setString(1, mediaType.name)
                ps.setLong(2, excludeEntryId)
                ps.executeQuery().use { rs ->
                    while (rs.next()) {
                        val candidate = rs.toMediaEntry()
                        if (candidate.effectiveTitle.trim().lowercase() == target ||
                            candidate.title.trim().lowercase() == target
                        ) {
                            results.add(candidate)
                        }
                    }
                }
            }
            results.map { enrichEntry(it) }
        }

    fun getFeedItems(): List<FeedSavedSearchItem> = synchronized(lock) {
        connection.prepareStatement(
            "SELECT * FROM feed_items ORDER BY sort_order ASC, id ASC",
        ).use { ps ->
            ps.executeQuery().use { rs ->
                buildList {
                    while (rs.next()) {
                        add(
                            FeedSavedSearchItem(
                                id = rs.getLong("id"),
                                mediaType = MediaType.valueOf(rs.getString("media_type")),
                                sourceId = rs.getLong("source_id"),
                                name = rs.getString("name"),
                                query = rs.getString("query"),
                                filtersJson = rs.getString("filters_json"),
                                global = rs.getInt("global") == 1,
                                sortOrder = rs.getInt("sort_order"),
                            ),
                        )
                    }
                }
            }
        }
    }

    fun updateFeedItemOrder(orderedIds: List<Long>) = synchronized(lock) {
        connection.prepareStatement("UPDATE feed_items SET sort_order = ? WHERE id = ?").use { ps ->
            orderedIds.forEachIndexed { idx, id ->
                ps.setInt(1, idx)
                ps.setLong(2, id)
                ps.executeUpdate()
            }
        }
        notifyChanged()
    }

    fun deleteFeedItem(id: Long) = synchronized(lock) {
        connection.prepareStatement("DELETE FROM feed_items WHERE id = ?").use { ps ->
            ps.setLong(1, id)
            ps.executeUpdate()
        }
        notifyChanged()
    }

    fun upsertDownloadQueueItem(item: DownloadQueueEntity) = synchronized(lock) {
        val created = if (item.createdAt > 0L) item.createdAt else System.currentTimeMillis()
        connection.prepareStatement(
            """
            INSERT INTO download_queue(
                id, media_type, entry_id, item_id, entry_title, item_name,
                source_id, item_url, status, progress, total, error, file_path, created_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT(id) DO UPDATE SET
                status = excluded.status,
                progress = excluded.progress,
                total = excluded.total,
                error = excluded.error,
                file_path = excluded.file_path
            """.trimIndent(),
        ).use { ps ->
            ps.setString(1, item.id)
            ps.setString(2, item.mediaType.name)
            ps.setLong(3, item.entryId)
            ps.setLong(4, item.itemId)
            ps.setString(5, item.entryTitle)
            ps.setString(6, item.itemName)
            ps.setLong(7, item.sourceId)
            ps.setString(8, item.itemUrl)
            ps.setString(9, item.status)
            ps.setInt(10, item.progress)
            ps.setInt(11, item.total)
            ps.setString(12, item.error)
            ps.setString(13, item.filePath)
            ps.setLong(14, created)
            ps.executeUpdate()
        }
        notifyChanged()
    }

    fun getDownloadQueue(): List<DownloadQueueEntity> = synchronized(lock) {
        connection.prepareStatement(
            "SELECT * FROM download_queue ORDER BY created_at ASC, id ASC",
        ).use { ps ->
            ps.executeQuery().use { rs ->
                buildList {
                    while (rs.next()) {
                        add(
                            DownloadQueueEntity(
                                id = rs.getString("id"),
                                mediaType = MediaType.valueOf(rs.getString("media_type")),
                                entryId = rs.getLong("entry_id"),
                                itemId = rs.getLong("item_id"),
                                entryTitle = rs.getString("entry_title"),
                                itemName = rs.getString("item_name"),
                                sourceId = rs.getLong("source_id"),
                                itemUrl = rs.getString("item_url"),
                                status = rs.getString("status"),
                                progress = rs.getInt("progress"),
                                total = rs.getInt("total"),
                                error = rs.getString("error"),
                                filePath = rs.getString("file_path"),
                                createdAt = rs.getLong("created_at"),
                            ),
                        )
                    }
                }
            }
        }
    }

    fun deleteDownloadQueueItem(id: String) = synchronized(lock) {
        connection.prepareStatement("DELETE FROM download_queue WHERE id = ?").use { ps ->
            ps.setString(1, id)
            ps.executeUpdate()
        }
        notifyChanged()
    }

    fun clearDownloadQueue() = synchronized(lock) {
        connection.createStatement().use { stmt -> stmt.execute("DELETE FROM download_queue") }
        notifyChanged()
    }

    fun computeStats(mediaType: MediaType): StatsSummary = synchronized(lock) {
        val entries = getLibraryEntries(mediaType)
        val totalEntries = entries.size
        val completedEntries = entries.count { it.totalCount > 0 && it.unreadOrUnseenCount == 0 }
        val startedEntries = entries.count { it.started }
        val totalItems = entries.sumOf { it.totalCount }
        val remainingItems = entries.sumOf { it.unreadOrUnseenCount }
        val consumedItems = (totalItems - remainingItems).coerceAtLeast(0)

        val genreCounts = mutableMapOf<String, Int>()
        val statusCounts = mutableMapOf<Int, Int>()
        val sourceCounts = mutableMapOf<Long, Int>()
        entries.forEach { entry ->
            statusCounts[entry.status] = (statusCounts[entry.status] ?: 0) + 1
            sourceCounts[entry.sourceId] = (sourceCounts[entry.sourceId] ?: 0) + 1
            entry.effectiveGenres.forEach { g ->
                val clean = g.trim()
                if (clean.isNotEmpty()) {
                    genreCounts[clean] = (genreCounts[clean] ?: 0) + 1
                }
            }
        }

        val entryIds = entries.map { it.id }
        var totalWatchTimeSeconds = 0L
        var totalPagesRead = 0L
        var totalTracked = 0
        var meanScore = 0.0

        if (entryIds.isNotEmpty()) {
            val idList = entryIds.joinToString(",")
            if (mediaType == MediaType.ANIME) {
                connection.createStatement().use { stmt ->
                    stmt.executeQuery(
                        """
                        SELECT COALESCE(SUM(
                            CASE WHEN seen = 1 AND total_seconds > 0 THEN total_seconds ELSE last_second_seen END
                        ), 0) AS watch_sec
                        FROM episodes WHERE anime_id IN ($idList)
                        """.trimIndent(),
                    ).use { rs ->
                        if (rs.next()) totalWatchTimeSeconds = rs.getLong("watch_sec")
                    }
                }
            } else {
                connection.createStatement().use { stmt ->
                    stmt.executeQuery(
                        "SELECT COALESCE(SUM(last_page_read), 0) AS pages FROM chapters WHERE manga_id IN ($idList)",
                    ).use { rs ->
                        if (rs.next()) totalPagesRead = rs.getLong("pages")
                    }
                }
            }
            connection.createStatement().use { stmt ->
                stmt.executeQuery(
                    """
                    SELECT
                        COUNT(DISTINCT entry_id) AS tracked_count,
                        COALESCE(AVG(CASE WHEN score > 0 THEN score ELSE NULL END), 0.0) AS avg_score
                    FROM tracks WHERE entry_id IN ($idList)
                    """.trimIndent(),
                ).use { rs ->
                    if (rs.next()) {
                        totalTracked = rs.getInt("tracked_count")
                        meanScore = rs.getDouble("avg_score")
                    }
                }
            }
        }

        StatsSummary(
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

    fun getCustomButtons(): List<CustomButtonItem> = synchronized(lock) {
        val desktopIdByName = mutableMapOf<String, Long>()
        connection.prepareStatement("SELECT id, name FROM custom_buttons").use { ps ->
            ps.executeQuery().use { rs ->
                while (rs.next()) desktopIdByName[rs.getString("name")] = rs.getLong("id")
            }
        }
        val live = sqlDelight.getCustomButtons().filter { it.name in desktopIdByName }
        if (live.isNotEmpty() || desktopIdByName.isEmpty()) {
            return@synchronized live.map { btn ->
                btn.copy(id = desktopIdByName[btn.name] ?: btn.id)
            }
        }
        val list = mutableListOf<CustomButtonItem>()
        connection.prepareStatement(
            "SELECT * FROM custom_buttons ORDER BY sort_index ASC, id ASC",
        ).use { ps ->
            ps.executeQuery().use { rs ->
                while (rs.next()) {
                    list.add(
                        CustomButtonItem(
                            id = rs.getLong("id"),
                            name = rs.getString("name"),
                            isFavorite = rs.getInt("is_favorite") == 1,
                            sortIndex = rs.getLong("sort_index"),
                            content = rs.getString("content") ?: "",
                            longPressContent = rs.getString("long_press_content") ?: "",
                            onStartup = rs.getString("on_startup") ?: "",
                        ),
                    )
                }
            }
        }
        list
    }

    fun upsertCustomButton(btn: CustomButtonItem, notify: Boolean = true): Long = synchronized(lock) {
        val prevName = if (btn.id > 0L) getCustomButtonNameById(btn.id) else null
        val resultId = if (btn.id > 0L) {
            connection.prepareStatement(
                """
                UPDATE custom_buttons
                SET name = ?, is_favorite = ?, sort_index = ?, content = ?, long_press_content = ?, on_startup = ?
                WHERE id = ?
                """.trimIndent(),
            ).use { ps ->
                ps.setString(1, btn.name)
                ps.setInt(2, if (btn.isFavorite) 1 else 0)
                ps.setLong(3, btn.sortIndex)
                ps.setString(4, btn.content)
                ps.setString(5, btn.longPressContent)
                ps.setString(6, btn.onStartup)
                ps.setLong(7, btn.id)
                ps.executeUpdate()
            }
            btn.id
        } else {
            connection.prepareStatement(
                """
                INSERT INTO custom_buttons (name, is_favorite, sort_index, content, long_press_content, on_startup)
                VALUES (?, ?, ?, ?, ?, ?)
                """.trimIndent(),
                Statement.RETURN_GENERATED_KEYS,
            ).use { ps ->
                ps.setString(1, btn.name)
                ps.setInt(2, if (btn.isFavorite) 1 else 0)
                ps.setLong(3, btn.sortIndex)
                ps.setString(4, btn.content)
                ps.setString(5, btn.longPressContent)
                ps.setString(6, btn.onStartup)
                ps.executeUpdate()
                ps.generatedKeys.use { keys -> if (keys.next()) keys.getLong(1) else 0L }
            }
        }
        sqlDelight.upsertCustomButton(btn, previousName = prevName)
        if (notify) notifyChanged()
        resultId
    }

    fun deleteCustomButton(id: Long) = synchronized(lock) {
        val prevName = getCustomButtonNameById(id)
        connection.prepareStatement("DELETE FROM custom_buttons WHERE id = ?").use { ps ->
            ps.setLong(1, id)
            ps.executeUpdate()
        }
        prevName?.let { sqlDelight.deleteCustomButtonByName(it) }
        notifyChanged()
    }

    fun toggleCustomButtonFavorite(id: Long) = synchronized(lock) {
        val prevName = getCustomButtonNameById(id)
        connection.prepareStatement(
            "UPDATE custom_buttons SET is_favorite = CASE WHEN is_favorite = 1 THEN 0 ELSE 1 END WHERE id = ?",
        ).use { ps ->
            ps.setLong(1, id)
            ps.executeUpdate()
        }
        prevName?.let { sqlDelight.toggleCustomButtonFavoriteByName(it) }
        notifyChanged()
    }

    fun getNonLibrarySourceCounts(mediaType: MediaType): List<SourceEntryCount> = synchronized(lock) {
        val list = mutableListOf<SourceEntryCount>()
        connection.prepareStatement(
            """
            SELECT source_id, COUNT(*) AS cnt
            FROM media_entries
            WHERE media_type = ? AND favorite = 0
            GROUP BY source_id
            ORDER BY cnt DESC
            """.trimIndent(),
        ).use { ps ->
            ps.setString(1, mediaType.name)
            ps.executeQuery().use { rs ->
                while (rs.next()) {
                    list.add(
                        SourceEntryCount(
                            mediaType = mediaType,
                            sourceId = rs.getLong("source_id"),
                            count = rs.getInt("cnt"),
                        ),
                    )
                }
            }
        }
        list
    }

    fun deleteNonLibraryEntries(mediaType: MediaType, sourceIds: List<Long>): Int = synchronized(lock) {
        if (sourceIds.isEmpty()) return 0
        val placeholders = sourceIds.joinToString(",") { "?" }
        val toDelete = connection.prepareStatement(
            "SELECT source_id, url FROM media_entries WHERE media_type = ? AND favorite = 0 AND source_id IN ($placeholders)",
        ).use { ps ->
            ps.setString(1, mediaType.name)
            sourceIds.forEachIndexed { idx, sid -> ps.setLong(idx + 2, sid) }
            ps.executeQuery().use { rs ->
                buildList { while (rs.next()) add(rs.getLong(1) to rs.getString(2)) }
            }
        }
        val deleted = connection.prepareStatement(
            """
            DELETE FROM media_entries
            WHERE media_type = ? AND favorite = 0 AND source_id IN ($placeholders)
            """.trimIndent(),
        ).use { ps ->
            ps.setString(1, mediaType.name)
            sourceIds.forEachIndexed { idx, sid -> ps.setLong(idx + 2, sid) }
            ps.executeUpdate()
        }
        toDelete.forEach { (sid, url) -> sqlDelight.deleteEntryByKey(mediaType, sid, url) }
        if (deleted > 0) notifyChanged()
        deleted
    }

    fun getSourceEntryCounts(mediaType: MediaType): List<SourceEntryCount> = synchronized(lock) {
        val list = mutableListOf<SourceEntryCount>()
        connection.prepareStatement(
            """
            SELECT source_id, COUNT(*) AS cnt
            FROM media_entries
            WHERE media_type = ?
            GROUP BY source_id
            ORDER BY cnt DESC
            """.trimIndent(),
        ).use { ps ->
            ps.setString(1, mediaType.name)
            ps.executeQuery().use { rs ->
                while (rs.next()) {
                    list.add(
                        SourceEntryCount(
                            mediaType = mediaType,
                            sourceId = rs.getLong("source_id"),
                            count = rs.getInt("cnt"),
                        ),
                    )
                }
            }
        }
        list
    }

    fun clearEntriesBySource(
        mediaType: MediaType,
        sourceIds: List<Long>,
        excludeWithReadOrHistory: Boolean = false,
    ): Int = synchronized(lock) {
        if (sourceIds.isEmpty()) return 0
        val placeholders = sourceIds.joinToString(",") { "?" }
        val extraClause = if (excludeWithReadOrHistory) {
            if (mediaType == MediaType.ANIME) {
                """
                AND NOT EXISTS (SELECT 1 FROM history h WHERE h.entry_id = media_entries.id)
                AND NOT EXISTS (SELECT 1 FROM episodes e WHERE e.anime_id = media_entries.id AND (e.seen = 1 OR e.last_second_seen > 0))
                """.trimIndent()
            } else {
                """
                AND NOT EXISTS (SELECT 1 FROM history h WHERE h.entry_id = media_entries.id)
                AND NOT EXISTS (SELECT 1 FROM chapters c WHERE c.manga_id = media_entries.id AND (c.read = 1 OR c.last_page_read > 0))
                """.trimIndent()
            }
        } else {
            ""
        }
        val toDelete = connection.prepareStatement(
            """
            SELECT source_id, url FROM media_entries
            WHERE media_type = ? AND favorite = 0 AND source_id IN ($placeholders)
            $extraClause
            """.trimIndent(),
        ).use { ps ->
            ps.setString(1, mediaType.name)
            sourceIds.forEachIndexed { idx, sid -> ps.setLong(idx + 2, sid) }
            ps.executeQuery().use { rs ->
                buildList { while (rs.next()) add(rs.getLong(1) to rs.getString(2)) }
            }
        }
        val deleted = connection.prepareStatement(
            """
            DELETE FROM media_entries
            WHERE media_type = ? AND favorite = 0 AND source_id IN ($placeholders)
            $extraClause
            """.trimIndent(),
        ).use { ps ->
            ps.setString(1, mediaType.name)
            sourceIds.forEachIndexed { idx, sid -> ps.setLong(idx + 2, sid) }
            ps.executeUpdate()
        }
        toDelete.forEach { (sid, url) -> sqlDelight.deleteEntryByKey(mediaType, sid, url) }
        if (deleted > 0) notifyChanged()
        deleted
    }

    fun resetAllViewerFlags(): Int = synchronized(lock) {
        val updated = connection.createStatement().use { stmt ->
            stmt.executeUpdate("UPDATE media_entries SET viewer_flags = 0 WHERE viewer_flags != 0")
        }
        sqlDelight.resetAllViewerFlags()
        if (updated > 0) notifyChanged()
        updated
    }

    fun updateEntryViewerFlags(
        entryId: Long,
        viewerFlags: Int,
        notify: Boolean = true,
    ) = synchronized(lock) {
        connection.prepareStatement(
            "UPDATE media_entries SET viewer_flags = ? WHERE id = ?",
        ).use { ps ->
            ps.setInt(1, viewerFlags)
            ps.setLong(2, entryId)
            ps.executeUpdate()
        }
        getEntryKeyById(entryId)?.let { (mt, srcId, url) ->
            sqlDelight.updateEntryViewerFlags(mt, srcId, url, viewerFlags.toLong())
        }
        if (notify) notifyChanged()
    }

    fun getEntryViewerFlags(): Map<Long, Int> = synchronized(lock) {
        val result = mutableMapOf<Long, Int>()
        connection.createStatement().use { stmt ->
            stmt.executeQuery(
                "SELECT id, viewer_flags FROM media_entries WHERE viewer_flags != 0",
            ).use { rs ->
                while (rs.next()) {
                    result[rs.getLong("id")] = rs.getInt("viewer_flags")
                }
            }
        }
        result
    }

    fun updateEntryParentId(
        entryId: Long,
        parentId: Long?,
        notify: Boolean = true,
    ) = synchronized(lock) {
        connection.prepareStatement(
            "UPDATE media_entries SET parent_id = ? WHERE id = ?",
        ).use { ps ->
            if (parentId != null) ps.setLong(1, parentId) else ps.setNull(1, Types.INTEGER)
            ps.setLong(2, entryId)
            ps.executeUpdate()
        }
        if (notify) notifyChanged()
    }

    fun getUnseenUpdatesCount(): Int = synchronized(lock) {
        val cutoff = System.currentTimeMillis() - 7L * 24L * 60L * 60L * 1000L
        var count = 0
        connection.prepareStatement(
            """
            SELECT COUNT(*) AS cnt
            FROM episodes e
            INNER JOIN media_entries m ON m.id = e.anime_id
            WHERE m.favorite = 1 AND e.seen = 0 AND e.date_fetch >= ?
            """.trimIndent(),
        ).use { ps ->
            ps.setLong(1, cutoff)
            ps.executeQuery().use { rs -> if (rs.next()) count += rs.getInt("cnt") }
        }
        connection.prepareStatement(
            """
            SELECT COUNT(*) AS cnt
            FROM chapters c
            INNER JOIN media_entries m ON m.id = c.manga_id
            WHERE m.favorite = 1 AND c.read = 0 AND c.date_fetch >= ?
            """.trimIndent(),
        ).use { ps ->
            ps.setLong(1, cutoff)
            ps.executeQuery().use { rs -> if (rs.next()) count += rs.getInt("cnt") }
        }
        count
    }

    fun triggerRefresh() {
        notifyChanged()
    }

    private fun ResultSet.toMediaEntry(): MediaEntry {
        val genresRaw = getString("genres_json") ?: "[]"
        val genres = runCatching { json.decodeFromString<List<String>>(genresRaw) }.getOrDefault(emptyList())
        val customGenresRaw = getString("custom_genres_json")
        val customGenres = customGenresRaw?.let {
            runCatching { json.decodeFromString<List<String>>(it) }.getOrNull()
        }
        val parentRaw = getLong("parent_id")
        val parentId = if (wasNull()) null else parentRaw
        return MediaEntry(
            id = getLong("id"),
            mediaType = MediaType.valueOf(getString("media_type")),
            sourceId = getLong("source_id"),
            url = getString("url"),
            title = getString("title"),
            artist = getString("artist"),
            author = getString("author"),
            description = getString("description"),
            genres = genres,
            status = getInt("status"),
            thumbnailUrl = getString("thumbnail_url"),
            backgroundUrl = getString("background_url"),
            favorite = getInt("favorite") == 1,
            dateAdded = getLong("date_added"),
            lastModifiedAt = getLong("last_modified_at"),
            initialized = getInt("initialized") == 1,
            notes = getString("notes") ?: "",
            customTitle = getString("custom_title"),
            customAuthor = getString("custom_author"),
            customArtist = getString("custom_artist"),
            customDescription = getString("custom_description"),
            customGenres = customGenres,
            customCoverPath = getString("custom_cover_path"),
            customBackgroundPath = getString("custom_background_path"),
            fetchType = getString("fetch_type") ?: "EPISODES",
            parentId = parentId,
            seasonNumber = getDouble("season_number"),
            skipIntroLength = getInt("skip_intro_length"),
            audioLanguage = getString("audio_language") ?: "",
            lastUpdatedAt = getLong("last_updated_at"),
        )
    }

    private fun ResultSet.toEpisodeItem() = EpisodeItem(
        id = getLong("id"),
        animeId = getLong("anime_id"),
        url = getString("url"),
        name = getString("name"),
        episodeNumber = getDouble("episode_number"),
        scanlator = getString("scanlator"),
        summary = getString("summary"),
        previewUrl = getString("preview_url"),
        seen = getInt("seen") == 1,
        bookmark = getInt("bookmark") == 1,
        fillermark = getInt("fillermark") == 1,
        lastSecondSeen = getLong("last_second_seen"),
        totalSeconds = getLong("total_seconds"),
        dateFetch = getLong("date_fetch"),
        dateUpload = getLong("date_upload"),
        dateUploadOverride = getLong("date_upload_override"),
        sourceOrder = getLong("source_order"),
    )

    private fun ResultSet.toChapterItem() = ChapterItem(
        id = getLong("id"),
        mangaId = getLong("manga_id"),
        url = getString("url"),
        name = getString("name"),
        chapterNumber = getDouble("chapter_number"),
        scanlator = getString("scanlator"),
        read = getInt("read") == 1,
        bookmark = getInt("bookmark") == 1,
        lastPageRead = getLong("last_page_read"),
        dateFetch = getLong("date_fetch"),
        dateUpload = getLong("date_upload"),
        dateUploadOverride = getLong("date_upload_override"),
        sourceOrder = getLong("source_order"),
    )

    override fun close() {
        runCatching { sqlDelight.close() }
        runCatching { extrasStore.close() }
        synchronized(lock) {
            runCatching { connection.close() }
        }
    }
}
