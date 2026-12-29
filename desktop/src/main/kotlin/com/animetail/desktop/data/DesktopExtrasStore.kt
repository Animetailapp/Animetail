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

/**
 * Desktop-only metadata overrides for an entry keyed by `(mediaType, sourceId, url)`.
 * Stored outside Android's 14 SQLDelight tables so `DesktopDatabase` can be retired cleanly.
 */
data class EntryExtrasRecord(
    val mediaType: MediaType,
    val sourceId: Long,
    val url: String,
    val customTitle: String? = null,
    val customAuthor: String? = null,
    val customArtist: String? = null,
    val customDescription: String? = null,
    val customGenres: List<String>? = null,
    val customCoverPath: String? = null,
    val customBackgroundPath: String? = null,
    val skipIntroLength: Int = 0,
    val audioLanguage: String = "",
    val nextAiringEpisode: Int = 0,
    val nextAiringTime: Long = 0L,
    val lastUpdatedAt: Long = 0L,
    val started: Boolean = false,
    val hasBookmarked: Boolean = false,
    val latestItemDate: Long = 0L,
    val lastReadAt: Long = 0L,
)

/**
 * Thread-safe SQLite sidecar owning ONLY the 4 desktop-only tables
 * (`installed_extensions`, `library_update_errors`, `feed_items`, `download_queue`)
 * plus desktop-only entry override columns (`entry_extras`).
 *
 * Does NOT duplicate any of Android's 14 SQLDelight tables in `tachiyomi.animedb` / `tachiyomi.db`.
 */
class DesktopExtrasStore(
    val dbFile: File,
) : Closeable {

    private val lock = Any()
    private val json = Json { ignoreUnknownKeys = true }
    private val conn: Connection
    private val _changes = MutableStateFlow(0L)
    val changes: StateFlow<Long> = _changes.asStateFlow()

    init {
        dbFile.parentFile?.mkdirs()
        conn = DriverManager.getConnection("jdbc:sqlite:${dbFile.absolutePath}")
        conn.createStatement().use { stmt ->
            stmt.execute("PRAGMA journal_mode=WAL")
            stmt.execute("PRAGMA synchronous=NORMAL")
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
                CREATE TABLE IF NOT EXISTS entry_extras (
                    media_type TEXT NOT NULL,
                    source_id INTEGER NOT NULL,
                    url TEXT NOT NULL,
                    custom_title TEXT,
                    custom_author TEXT,
                    custom_artist TEXT,
                    custom_description TEXT,
                    custom_genres_json TEXT,
                    custom_cover_path TEXT,
                    custom_background_path TEXT,
                    skip_intro_length INTEGER NOT NULL DEFAULT 0,
                    audio_language TEXT NOT NULL DEFAULT '',
                    next_airing_episode INTEGER NOT NULL DEFAULT 0,
                    next_airing_time INTEGER NOT NULL DEFAULT 0,
                    last_updated_at INTEGER NOT NULL DEFAULT 0,
                    started INTEGER NOT NULL DEFAULT 0,
                    has_bookmarked INTEGER NOT NULL DEFAULT 0,
                    latest_item_date INTEGER NOT NULL DEFAULT 0,
                    last_read_at INTEGER NOT NULL DEFAULT 0,
                    PRIMARY KEY(media_type, source_id, url)
                )
                """.trimIndent(),
            )
            stmt.execute(
                """
                CREATE TABLE IF NOT EXISTS disabled_extension_repos (
                    base_url TEXT PRIMARY KEY
                )
                """.trimIndent(),
            )
        }
    }

    private fun notifyChanged() {
        _changes.value = _changes.value + 1L
    }

    // -------------------------------------------------------------------------
    // installed_extensions
    // -------------------------------------------------------------------------

    fun upsertInstalledExtension(record: InstalledExtensionRecord) = synchronized(lock) {
        conn.prepareStatement(
            """
            INSERT INTO installed_extensions (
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

    fun getInstalledExtensions(mediaType: MediaType? = null): List<InstalledExtensionRecord> = synchronized(lock) {
        val sql = if (mediaType != null) {
            "SELECT * FROM installed_extensions WHERE media_type = ? ORDER BY name"
        } else {
            "SELECT * FROM installed_extensions ORDER BY name"
        }
        conn.prepareStatement(sql).use { ps ->
            if (mediaType != null) ps.setString(1, mediaType.name)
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
                                nsfw = rs.getInt("nsfw") != 0,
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
        conn.prepareStatement("DELETE FROM installed_extensions WHERE pkg_name = ? AND media_type = ?").use { ps ->
            ps.setString(1, pkgName)
            ps.setString(2, mediaType.name)
            ps.executeUpdate()
        }
        notifyChanged()
    }

    // -------------------------------------------------------------------------
    // library_update_errors
    // -------------------------------------------------------------------------

    fun insertLibraryUpdateError(
        entryId: Long,
        entryTitle: String,
        mediaType: MediaType,
        sourceId: Long,
        message: String,
        timestamp: Long = System.currentTimeMillis(),
    ) = synchronized(lock) {
        conn.prepareStatement(
            """
            INSERT INTO library_update_errors (entry_id, entry_title, media_type, source_id, message, timestamp)
            VALUES (?, ?, ?, ?, ?, ?)
            """.trimIndent(),
        ).use { ps ->
            ps.setLong(1, entryId)
            ps.setString(2, entryTitle)
            ps.setString(3, mediaType.name)
            ps.setLong(4, sourceId)
            ps.setString(5, message)
            ps.setLong(6, timestamp)
            ps.executeUpdate()
        }
        notifyChanged()
    }

    fun getLibraryUpdateErrors(): List<LibraryUpdateErrorItem> = synchronized(lock) {
        conn.prepareStatement("SELECT * FROM library_update_errors ORDER BY timestamp DESC, id DESC").use { ps ->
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
        conn.createStatement().use { it.execute("DELETE FROM library_update_errors") }
        notifyChanged()
    }

    // -------------------------------------------------------------------------
    // feed_items
    // -------------------------------------------------------------------------

    fun upsertFeedItem(item: FeedSavedSearchItem): Long = synchronized(lock) {
        val resultId = if (item.id > 0L) {
            conn.prepareStatement(
                """
                UPDATE feed_items SET
                    media_type = ?, source_id = ?, name = ?, query = ?, filters_json = ?, global = ?, sort_order = ?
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
            conn.prepareStatement(
                """
                INSERT INTO feed_items (media_type, source_id, name, query, filters_json, global, sort_order)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """.trimIndent(),
                java.sql.Statement.RETURN_GENERATED_KEYS,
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
        resultId
    }

    fun getFeedItems(): List<FeedSavedSearchItem> = synchronized(lock) {
        conn.prepareStatement("SELECT * FROM feed_items ORDER BY sort_order ASC, id ASC").use { ps ->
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
                                global = rs.getInt("global") != 0,
                                sortOrder = rs.getInt("sort_order"),
                            ),
                        )
                    }
                }
            }
        }
    }

    fun updateFeedItemOrder(orderedIds: List<Long>) = synchronized(lock) {
        conn.prepareStatement("UPDATE feed_items SET sort_order = ? WHERE id = ?").use { ps ->
            orderedIds.forEachIndexed { idx, id ->
                ps.setInt(1, idx)
                ps.setLong(2, id)
                ps.addBatch()
            }
            ps.executeBatch()
        }
        notifyChanged()
    }

    fun deleteFeedItem(id: Long) = synchronized(lock) {
        conn.prepareStatement("DELETE FROM feed_items WHERE id = ?").use { ps ->
            ps.setLong(1, id)
            ps.executeUpdate()
        }
        notifyChanged()
    }

    // -------------------------------------------------------------------------
    // download_queue
    // -------------------------------------------------------------------------

    fun upsertDownloadQueueItem(item: DownloadQueueEntity) = synchronized(lock) {
        conn.prepareStatement(
            """
            INSERT INTO download_queue (
                id, media_type, entry_id, item_id, entry_title, item_name, source_id,
                item_url, status, progress, total, error, file_path, created_at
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
            ps.setLong(14, item.createdAt)
            ps.executeUpdate()
        }
        notifyChanged()
    }

    fun getDownloadQueue(): List<DownloadQueueEntity> = synchronized(lock) {
        conn.prepareStatement("SELECT * FROM download_queue ORDER BY created_at ASC, id ASC").use { ps ->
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
        conn.prepareStatement("DELETE FROM download_queue WHERE id = ?").use { ps ->
            ps.setString(1, id)
            ps.executeUpdate()
        }
        notifyChanged()
    }

    fun clearDownloadQueue() = synchronized(lock) {
        conn.createStatement().use { it.execute("DELETE FROM download_queue") }
        notifyChanged()
    }

    // -------------------------------------------------------------------------
    // entry_extras (desktop-only overrides & airing schedule metadata)
    // -------------------------------------------------------------------------

    fun upsertEntryExtras(record: EntryExtrasRecord) = synchronized(lock) {
        conn.prepareStatement(
            """
            INSERT INTO entry_extras (
                media_type, source_id, url,
                custom_title, custom_author, custom_artist, custom_description, custom_genres_json,
                custom_cover_path, custom_background_path, skip_intro_length, audio_language,
                next_airing_episode, next_airing_time, last_updated_at, started, has_bookmarked,
                latest_item_date, last_read_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT(media_type, source_id, url) DO UPDATE SET
                custom_title = excluded.custom_title,
                custom_author = excluded.custom_author,
                custom_artist = excluded.custom_artist,
                custom_description = excluded.custom_description,
                custom_genres_json = excluded.custom_genres_json,
                custom_cover_path = excluded.custom_cover_path,
                custom_background_path = excluded.custom_background_path,
                skip_intro_length = excluded.skip_intro_length,
                audio_language = excluded.audio_language,
                next_airing_episode = excluded.next_airing_episode,
                next_airing_time = excluded.next_airing_time,
                last_updated_at = excluded.last_updated_at,
                started = excluded.started,
                has_bookmarked = excluded.has_bookmarked,
                latest_item_date = excluded.latest_item_date,
                last_read_at = excluded.last_read_at
            """.trimIndent(),
        ).use { ps ->
            ps.setString(1, record.mediaType.name)
            ps.setLong(2, record.sourceId)
            ps.setString(3, record.url)
            ps.setString(4, record.customTitle)
            ps.setString(5, record.customAuthor)
            ps.setString(6, record.customArtist)
            ps.setString(7, record.customDescription)
            ps.setString(8, record.customGenres?.let { json.encodeToString(it) })
            ps.setString(9, record.customCoverPath)
            ps.setString(10, record.customBackgroundPath)
            ps.setInt(11, record.skipIntroLength)
            ps.setString(12, record.audioLanguage)
            ps.setInt(13, record.nextAiringEpisode)
            ps.setLong(14, record.nextAiringTime)
            ps.setLong(15, record.lastUpdatedAt)
            ps.setInt(16, if (record.started) 1 else 0)
            ps.setInt(17, if (record.hasBookmarked) 1 else 0)
            ps.setLong(18, record.latestItemDate)
            ps.setLong(19, record.lastReadAt)
            ps.executeUpdate()
        }
        notifyChanged()
    }

    fun getEntryExtras(mediaType: MediaType, sourceId: Long, url: String): EntryExtrasRecord? = synchronized(lock) {
        conn.prepareStatement(
            "SELECT * FROM entry_extras WHERE media_type = ? AND source_id = ? AND url = ?",
        ).use { ps ->
            ps.setString(1, mediaType.name)
            ps.setLong(2, sourceId)
            ps.setString(3, url)
            ps.executeQuery().use { rs -> if (rs.next()) readExtras(rs) else null }
        }
    }

    fun getAllAiringTimes(): List<EntryExtrasRecord> = synchronized(lock) {
        conn.prepareStatement(
            "SELECT * FROM entry_extras WHERE next_airing_episode > 0 OR next_airing_time > 0",
        ).use { ps ->
            ps.executeQuery().use { rs ->
                buildList {
                    while (rs.next()) add(readExtras(rs))
                }
            }
        }
    }

    fun deleteEntryExtras(mediaType: MediaType, sourceId: Long, url: String) = synchronized(lock) {
        conn.prepareStatement(
            "DELETE FROM entry_extras WHERE media_type = ? AND source_id = ? AND url = ?",
        ).use { ps ->
            ps.setString(1, mediaType.name)
            ps.setLong(2, sourceId)
            ps.setString(3, url)
            ps.executeUpdate()
        }
        notifyChanged()
    }

    // -------------------------------------------------------------------------
    // disabled_extension_repos (desktop-only enable/disable flag for Android extension_repos)
    // -------------------------------------------------------------------------

    fun setExtensionRepoEnabled(baseUrl: String, enabled: Boolean) = synchronized(lock) {
        val trimmed = baseUrl.trim()
        if (trimmed.isEmpty()) return@synchronized
        if (enabled) {
            conn.prepareStatement("DELETE FROM disabled_extension_repos WHERE base_url = ?").use { ps ->
                ps.setString(1, trimmed)
                ps.executeUpdate()
            }
        } else {
            conn.prepareStatement("INSERT OR IGNORE INTO disabled_extension_repos (base_url) VALUES (?)").use { ps ->
                ps.setString(1, trimmed)
                ps.executeUpdate()
            }
        }
        notifyChanged()
    }

    fun isExtensionRepoEnabled(baseUrl: String): Boolean = synchronized(lock) {
        conn.prepareStatement("SELECT 1 FROM disabled_extension_repos WHERE base_url = ?").use { ps ->
            ps.setString(1, baseUrl.trim())
            ps.executeQuery().use { rs -> !rs.next() }
        }
    }

    fun getDisabledExtensionRepoUrls(): Set<String> = synchronized(lock) {
        conn.createStatement().use { stmt ->
            stmt.executeQuery("SELECT base_url FROM disabled_extension_repos").use { rs ->
                buildSet {
                    while (rs.next()) add(rs.getString(1))
                }
            }
        }
    }

    /**
     * Backwards-compatible alias delegating to [migrateFromLegacySqliteFile].
     */
    fun migrateFromLegacyIfNeeded(legacyDbFile: File): Int = migrateFromLegacySqliteFile(legacyDbFile)

    /**
     * Losslessly copies the 4 desktop-only tables, disabled extension repo flags, and
     * `media_entries` override columns from a legacy SQLite `animetail.db` file via raw JDBC
     * (zero dependency on `DesktopDatabase.kt`) if the sidecar is currently empty.
     */
    fun migrateFromLegacySqliteFile(legacyDbFile: File): Int = synchronized(lock) {
        if (!legacyDbFile.exists() || legacyDbFile.length() == 0L) return 0
        val alreadyPopulated = getInstalledExtensions().isNotEmpty() ||
            getLibraryUpdateErrors().isNotEmpty() ||
            getFeedItems().isNotEmpty() ||
            getDownloadQueue().isNotEmpty() ||
            getDisabledExtensionRepoUrls().isNotEmpty()
        if (alreadyPopulated) return 0

        var migrated = 0
        DriverManager.getConnection("jdbc:sqlite:${legacyDbFile.absolutePath}").use { legacy ->
            legacy.createStatement().use { stmt ->
                runCatching {
                    stmt.executeQuery("SELECT * FROM installed_extensions").use { rs ->
                        while (rs.next()) {
                            upsertInstalledExtension(
                                InstalledExtensionRecord(
                                    pkgName = rs.getString("pkg_name"),
                                    mediaType = MediaType.valueOf(rs.getString("media_type")),
                                    name = rs.getString("name"),
                                    versionName = rs.getString("version_name"),
                                    versionCode = rs.getLong("version_code"),
                                    lang = rs.getString("lang"),
                                    nsfw = rs.getInt("nsfw") != 0,
                                    apkPath = rs.getString("apk_path"),
                                    iconUrl = rs.getString("icon_url"),
                                ),
                            )
                            migrated++
                        }
                    }
                }
                runCatching {
                    stmt.executeQuery("SELECT * FROM library_update_errors").use { rs ->
                        while (rs.next()) {
                            insertLibraryUpdateError(
                                entryId = rs.getLong("entry_id"),
                                entryTitle = rs.getString("entry_title"),
                                mediaType = MediaType.valueOf(rs.getString("media_type")),
                                sourceId = rs.getLong("source_id"),
                                message = rs.getString("message"),
                                timestamp = rs.getLong("timestamp"),
                            )
                            migrated++
                        }
                    }
                }
                runCatching {
                    stmt.executeQuery("SELECT * FROM feed_items").use { rs ->
                        while (rs.next()) {
                            upsertFeedItem(
                                FeedSavedSearchItem(
                                    id = 0L,
                                    mediaType = MediaType.valueOf(rs.getString("media_type")),
                                    sourceId = rs.getLong("source_id"),
                                    name = rs.getString("name"),
                                    query = rs.getString("query"),
                                    filtersJson = rs.getString("filters_json"),
                                    global = rs.getInt("global") != 0,
                                    sortOrder = rs.getInt("sort_order"),
                                ),
                            )
                            migrated++
                        }
                    }
                }
                runCatching {
                    stmt.executeQuery("SELECT * FROM download_queue").use { rs ->
                        while (rs.next()) {
                            upsertDownloadQueueItem(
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
                            migrated++
                        }
                    }
                }
                runCatching {
                    stmt.executeQuery("SELECT * FROM media_entries").use { rs ->
                        val meta = rs.metaData
                        val columns = (1..meta.columnCount).mapTo(hashSetOf()) { meta.getColumnName(it) }
                        fun optString(name: String): String? = if (name in columns) rs.getString(name) else null
                        fun optInt(name: String): Int = if (name in columns) rs.getInt(name) else 0
                        fun optLong(name: String): Long = if (name in columns) rs.getLong(name) else 0L
                        while (rs.next()) {
                            val genresJson = optString("custom_genres_json")
                            val genres = genresJson?.let {
                                runCatching { json.decodeFromString<List<String>>(it) }.getOrNull()
                            }
                            upsertEntryExtras(
                                EntryExtrasRecord(
                                    mediaType = MediaType.valueOf(rs.getString("media_type")),
                                    sourceId = rs.getLong("source_id"),
                                    url = rs.getString("url"),
                                    customTitle = optString("custom_title"),
                                    customAuthor = optString("custom_author"),
                                    customArtist = optString("custom_artist"),
                                    customDescription = optString("custom_description"),
                                    customGenres = genres,
                                    customCoverPath = optString("custom_cover_path"),
                                    customBackgroundPath = optString("custom_background_path"),
                                    skipIntroLength = optInt("skip_intro_length"),
                                    audioLanguage = optString("audio_language").orEmpty(),
                                    nextAiringEpisode = optInt("next_airing_episode"),
                                    nextAiringTime = optLong("next_airing_time"),
                                    lastUpdatedAt = optLong("last_updated_at"),
                                    started = optInt("started") != 0,
                                    hasBookmarked = optInt("has_bookmarked") != 0,
                                    latestItemDate = optLong("latest_item_date"),
                                    lastReadAt = optLong("last_read_at"),
                                ),
                            )
                            migrated++
                        }
                    }
                }
                runCatching {
                    stmt.executeQuery("SELECT base_url, enabled FROM extension_repos WHERE enabled = 0").use { rs ->
                        while (rs.next()) {
                            val baseUrl = rs.getString("base_url") ?: continue
                            setExtensionRepoEnabled(baseUrl, enabled = false)
                            migrated++
                        }
                    }
                }
            }
        }
        migrated
    }

    private fun readExtras(rs: java.sql.ResultSet): EntryExtrasRecord {
        val genresJson = rs.getString("custom_genres_json")
        return EntryExtrasRecord(
            mediaType = MediaType.valueOf(rs.getString("media_type")),
            sourceId = rs.getLong("source_id"),
            url = rs.getString("url"),
            customTitle = rs.getString("custom_title"),
            customAuthor = rs.getString("custom_author"),
            customArtist = rs.getString("custom_artist"),
            customDescription = rs.getString("custom_description"),
            customGenres = genresJson?.let { runCatching { json.decodeFromString<List<String>>(it) }.getOrNull() },
            customCoverPath = rs.getString("custom_cover_path"),
            customBackgroundPath = rs.getString("custom_background_path"),
            skipIntroLength = rs.getInt("skip_intro_length"),
            audioLanguage = rs.getString("audio_language").orEmpty(),
            nextAiringEpisode = rs.getInt("next_airing_episode"),
            nextAiringTime = rs.getLong("next_airing_time"),
            lastUpdatedAt = rs.getLong("last_updated_at"),
            started = rs.getInt("started") != 0,
            hasBookmarked = rs.getInt("has_bookmarked") != 0,
            latestItemDate = rs.getLong("latest_item_date"),
            lastReadAt = rs.getLong("last_read_at"),
        )
    }

    override fun close() {
        synchronized(lock) {
            runCatching { conn.close() }
        }
    }
}
