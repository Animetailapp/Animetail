package com.animetail.desktop.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

@Serializable
data class BackupPayload(
    @ProtoNumber(1) val backupManga: List<BackupMangaItem> = emptyList(),
    @ProtoNumber(2) val backupCategories: List<BackupCategoryItem> = emptyList(),
    @ProtoNumber(101) val backupSources: List<BackupSourceItem> = emptyList(),
    @ProtoNumber(104) val backupPreferences: List<BackupPreferenceItem> = emptyList(),
    @ProtoNumber(105) val backupSourcePreferences: List<BackupSourcePreferencesItem> = emptyList(),
    @ProtoNumber(106) val backupMangaExtensionStore: List<BackupExtensionStoreItem> = emptyList(),
    @ProtoNumber(500) val isLegacy: Boolean = true,
    @ProtoNumber(501) val backupAnime: List<BackupAnimeItem> = emptyList(),
    @ProtoNumber(502) val backupAnimeCategories: List<BackupCategoryItem> = emptyList(),
    @ProtoNumber(503) val backupAnimeSources: List<BackupSourceItem> = emptyList(),
    @ProtoNumber(504) val backupExtensions: List<BackupExtensionItem> = emptyList(),
    @ProtoNumber(505) val backupAnimeExtensionStore: List<BackupExtensionStoreItem> = emptyList(),
    @ProtoNumber(506) val backupCustomButton: List<BackupCustomButtonItem> = emptyList(),
)

@Serializable
data class LegacyBackupPayload(
    @ProtoNumber(1) val backupManga: List<BackupMangaItem> = emptyList(),
    @ProtoNumber(2) val backupCategories: List<BackupCategoryItem> = emptyList(),
    @ProtoNumber(3) val backupAnime: List<BackupAnimeItem> = emptyList(),
    @ProtoNumber(4) val backupAnimeCategories: List<BackupCategoryItem> = emptyList(),
    @ProtoNumber(101) val backupSources: List<BackupSourceItem> = emptyList(),
    @ProtoNumber(103) val backupAnimeSources: List<BackupSourceItem> = emptyList(),
    @ProtoNumber(104) val backupPreferences: List<BackupPreferenceItem> = emptyList(),
    @ProtoNumber(105) val backupSourcePreferences: List<BackupSourcePreferencesItem> = emptyList(),
    @ProtoNumber(106) val backupExtensions: List<BackupExtensionItem> = emptyList(),
    @ProtoNumber(107) val backupAnimeExtensionStore: List<BackupExtensionStoreItem> = emptyList(),
    @ProtoNumber(108) val backupMangaExtensionStore: List<BackupExtensionStoreItem> = emptyList(),
    @ProtoNumber(109) val backupCustomButton: List<BackupCustomButtonItem> = emptyList(),
) {
    fun toBackupPayload(): BackupPayload = BackupPayload(
        backupManga = backupManga,
        backupCategories = backupCategories,
        backupSources = backupSources,
        backupPreferences = backupPreferences,
        backupSourcePreferences = backupSourcePreferences,
        backupMangaExtensionStore = backupMangaExtensionStore,
        isLegacy = false,
        backupAnime = backupAnime,
        backupAnimeCategories = backupAnimeCategories,
        backupAnimeSources = backupAnimeSources,
        backupExtensions = backupExtensions,
        backupAnimeExtensionStore = backupAnimeExtensionStore,
        backupCustomButton = backupCustomButton,
    )
}

@Serializable
data class BackupExtensionItem(
    @ProtoNumber(1) val pkgName: String = "",
    @ProtoNumber(2) val apk: ByteArray = ByteArray(0),
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as BackupExtensionItem
        return pkgName == other.pkgName && apk.contentEquals(other.apk)
    }

    override fun hashCode(): Int = 31 * pkgName.hashCode() + apk.contentHashCode()
}

@Serializable
data class BackupPreferenceItem(
    @ProtoNumber(1) val key: String = "",
    @ProtoNumber(2) val value: String = "",
)

@Serializable
data class BackupSourcePreferencesItem(
    @ProtoNumber(1) val sourceKey: String = "",
    @ProtoNumber(2) val prefs: List<BackupPreferenceItem> = emptyList(),
)

@Serializable
data class BackupExtensionStoreItem(
    @ProtoNumber(1) val indexUrl: String = "",
    @ProtoNumber(2) val name: String = "",
    @ProtoNumber(3) val badgeLabel: String? = null,
    @ProtoNumber(4) val contactWebsite: String = "",
    @ProtoNumber(5) val signingKey: String = "",
    @ProtoNumber(6) val contactDiscord: String? = null,
    @ProtoNumber(7) val isLegacy: Boolean? = null,
)

@Serializable
data class BackupCustomButtonItem(
    @ProtoNumber(1) val name: String = "",
    @ProtoNumber(2) val isFavorite: Boolean = false,
    @ProtoNumber(3) val sortIndex: Long = 0L,
    @ProtoNumber(4) val content: String = "",
    @ProtoNumber(5) val longPressContent: String = "",
    @ProtoNumber(6) val onStartup: String = "",
)

@Serializable
data class BackupCategoryItem(
    @ProtoNumber(1) val name: String,
    @ProtoNumber(2) val order: Long = 0,
    @ProtoNumber(3) val id: Long = 0,
    @ProtoNumber(100) val flags: Long = 0,
)

@Serializable
data class BackupSourceItem(
    @ProtoNumber(1) val name: String = "",
    @ProtoNumber(2) val sourceId: Long = 0,
)

@Serializable
data class BackupAnimeItem(
    @ProtoNumber(1) val source: Long = 0,
    @ProtoNumber(2) val url: String = "",
    @ProtoNumber(3) val title: String = "",
    @ProtoNumber(4) val artist: String? = null,
    @ProtoNumber(5) val author: String? = null,
    @ProtoNumber(6) val description: String? = null,
    @ProtoNumber(7) val genre: List<String> = emptyList(),
    @ProtoNumber(8) val status: Int = 0,
    @ProtoNumber(9) val thumbnailUrl: String? = null,
    @ProtoNumber(13) val dateAdded: Long = 0,
    @ProtoNumber(16) val episodes: List<BackupEpisodeItem> = emptyList(),
    @ProtoNumber(17) val categories: List<Long> = emptyList(),
    @ProtoNumber(18) val tracking: List<BackupAnimeTrackItem> = emptyList(),
    @ProtoNumber(100) val favorite: Boolean = true,
    @ProtoNumber(101) val episodeFlags: Int = 0,
    @ProtoNumber(103) val viewer_flags: Int = 0,
    @ProtoNumber(104) val history: List<BackupHistoryItem> = emptyList(),
    @ProtoNumber(105) val updateStrategy: Int = 0,
    @ProtoNumber(106) val lastModifiedAt: Long = 0,
    @ProtoNumber(107) val favoriteModifiedAt: Long? = null,
    @ProtoNumber(109) val version: Long = 0,
    @ProtoNumber(110) val notes: String = "",
    @ProtoNumber(112) val memo: ByteArray = ByteArray(0),
    @ProtoNumber(500) val backgroundUrl: String? = null,
    @ProtoNumber(502) val parentId: Long? = null,
    @ProtoNumber(503) val id: Long? = null,
    @ProtoNumber(504) val seasonFlags: Long = 0,
    @ProtoNumber(505) val seasonNumber: Double = -1.0,
    @ProtoNumber(506) val seasonSourceOrder: Long = 0,
    @ProtoNumber(507) val fetchType: Int = 1,
    @ProtoNumber(602) val customStatus: Int = 0,
    @ProtoNumber(800) val customTitle: String? = null,
    @ProtoNumber(801) val customArtist: String? = null,
    @ProtoNumber(802) val customAuthor: String? = null,
    @ProtoNumber(804) val customDescription: String? = null,
    @ProtoNumber(805) val customGenre: List<String>? = null,
    @ProtoNumber(1000) val audioLanguage: String = "",
    @ProtoNumber(1001) val autoDownload: Long = 0,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as BackupAnimeItem
        return source == other.source &&
            url == other.url &&
            title == other.title &&
            artist == other.artist &&
            author == other.author &&
            description == other.description &&
            genre == other.genre &&
            status == other.status &&
            thumbnailUrl == other.thumbnailUrl &&
            dateAdded == other.dateAdded &&
            episodes == other.episodes &&
            categories == other.categories &&
            tracking == other.tracking &&
            favorite == other.favorite &&
            episodeFlags == other.episodeFlags &&
            viewer_flags == other.viewer_flags &&
            history == other.history &&
            updateStrategy == other.updateStrategy &&
            lastModifiedAt == other.lastModifiedAt &&
            favoriteModifiedAt == other.favoriteModifiedAt &&
            version == other.version &&
            notes == other.notes &&
            memo.contentEquals(other.memo) &&
            backgroundUrl == other.backgroundUrl &&
            parentId == other.parentId &&
            id == other.id &&
            seasonFlags == other.seasonFlags &&
            seasonNumber == other.seasonNumber &&
            seasonSourceOrder == other.seasonSourceOrder &&
            fetchType == other.fetchType &&
            customStatus == other.customStatus &&
            customTitle == other.customTitle &&
            customArtist == other.customArtist &&
            customAuthor == other.customAuthor &&
            customDescription == other.customDescription &&
            customGenre == other.customGenre &&
            audioLanguage == other.audioLanguage &&
            autoDownload == other.autoDownload
    }

    override fun hashCode(): Int {
        var result = source.hashCode()
        result = 31 * result + url.hashCode()
        result = 31 * result + title.hashCode()
        result = 31 * result + (artist?.hashCode() ?: 0)
        result = 31 * result + (author?.hashCode() ?: 0)
        result = 31 * result + (description?.hashCode() ?: 0)
        result = 31 * result + genre.hashCode()
        result = 31 * result + status
        result = 31 * result + (thumbnailUrl?.hashCode() ?: 0)
        result = 31 * result + dateAdded.hashCode()
        result = 31 * result + episodes.hashCode()
        result = 31 * result + categories.hashCode()
        result = 31 * result + tracking.hashCode()
        result = 31 * result + favorite.hashCode()
        result = 31 * result + episodeFlags
        result = 31 * result + viewer_flags
        result = 31 * result + history.hashCode()
        result = 31 * result + updateStrategy
        result = 31 * result + lastModifiedAt.hashCode()
        result = 31 * result + (favoriteModifiedAt?.hashCode() ?: 0)
        result = 31 * result + version.hashCode()
        result = 31 * result + notes.hashCode()
        result = 31 * result + memo.contentHashCode()
        result = 31 * result + (backgroundUrl?.hashCode() ?: 0)
        result = 31 * result + (parentId?.hashCode() ?: 0)
        result = 31 * result + (id?.hashCode() ?: 0)
        result = 31 * result + seasonFlags.hashCode()
        result = 31 * result + seasonNumber.hashCode()
        result = 31 * result + seasonSourceOrder.hashCode()
        result = 31 * result + fetchType
        result = 31 * result + customStatus
        result = 31 * result + (customTitle?.hashCode() ?: 0)
        result = 31 * result + (customArtist?.hashCode() ?: 0)
        result = 31 * result + (customAuthor?.hashCode() ?: 0)
        result = 31 * result + (customDescription?.hashCode() ?: 0)
        result = 31 * result + (customGenre?.hashCode() ?: 0)
        result = 31 * result + audioLanguage.hashCode()
        result = 31 * result + autoDownload.hashCode()
        return result
    }
}

@Serializable
data class BackupMangaItem(
    @ProtoNumber(1) val source: Long = 0,
    @ProtoNumber(2) val url: String = "",
    @ProtoNumber(3) val title: String = "",
    @ProtoNumber(4) val artist: String? = null,
    @ProtoNumber(5) val author: String? = null,
    @ProtoNumber(6) val description: String? = null,
    @ProtoNumber(7) val genre: List<String> = emptyList(),
    @ProtoNumber(8) val status: Int = 0,
    @ProtoNumber(9) val thumbnailUrl: String? = null,
    @ProtoNumber(13) val dateAdded: Long = 0,
    @ProtoNumber(14) val viewer: Int = 0,
    @ProtoNumber(16) val chapters: List<BackupChapterItem> = emptyList(),
    @ProtoNumber(17) val categories: List<Long> = emptyList(),
    @ProtoNumber(18) val tracking: List<BackupMangaTrackItem> = emptyList(),
    @ProtoNumber(100) val favorite: Boolean = true,
    @ProtoNumber(101) val chapterFlags: Int = 0,
    @ProtoNumber(103) val viewer_flags: Int? = null,
    @ProtoNumber(104) val history: List<BackupHistoryItem> = emptyList(),
    @ProtoNumber(105) val updateStrategy: Int = 0,
    @ProtoNumber(106) val lastModifiedAt: Long = 0,
    @ProtoNumber(107) val favoriteModifiedAt: Long? = null,
    @ProtoNumber(108) val excludedScanlators: List<String> = emptyList(),
    @ProtoNumber(109) val version: Long = 0,
    @ProtoNumber(110) val notes: String = "",
    @ProtoNumber(111) val initialized: Boolean = false,
    @ProtoNumber(112) val memo: ByteArray = ByteArray(0),
    @ProtoNumber(602) val customStatus: Int = 0,
    @ProtoNumber(800) val customTitle: String? = null,
    @ProtoNumber(801) val customArtist: String? = null,
    @ProtoNumber(802) val customAuthor: String? = null,
    @ProtoNumber(804) val customDescription: String? = null,
    @ProtoNumber(805) val customGenre: List<String>? = null,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as BackupMangaItem
        return source == other.source &&
            url == other.url &&
            title == other.title &&
            artist == other.artist &&
            author == other.author &&
            description == other.description &&
            genre == other.genre &&
            status == other.status &&
            thumbnailUrl == other.thumbnailUrl &&
            dateAdded == other.dateAdded &&
            viewer == other.viewer &&
            chapters == other.chapters &&
            categories == other.categories &&
            tracking == other.tracking &&
            favorite == other.favorite &&
            chapterFlags == other.chapterFlags &&
            viewer_flags == other.viewer_flags &&
            history == other.history &&
            updateStrategy == other.updateStrategy &&
            lastModifiedAt == other.lastModifiedAt &&
            favoriteModifiedAt == other.favoriteModifiedAt &&
            excludedScanlators == other.excludedScanlators &&
            version == other.version &&
            notes == other.notes &&
            initialized == other.initialized &&
            memo.contentEquals(other.memo) &&
            customStatus == other.customStatus &&
            customTitle == other.customTitle &&
            customArtist == other.customArtist &&
            customAuthor == other.customAuthor &&
            customDescription == other.customDescription &&
            customGenre == other.customGenre
    }

    override fun hashCode(): Int {
        var result = source.hashCode()
        result = 31 * result + url.hashCode()
        result = 31 * result + title.hashCode()
        result = 31 * result + (artist?.hashCode() ?: 0)
        result = 31 * result + (author?.hashCode() ?: 0)
        result = 31 * result + (description?.hashCode() ?: 0)
        result = 31 * result + genre.hashCode()
        result = 31 * result + status
        result = 31 * result + (thumbnailUrl?.hashCode() ?: 0)
        result = 31 * result + dateAdded.hashCode()
        result = 31 * result + viewer
        result = 31 * result + chapters.hashCode()
        result = 31 * result + categories.hashCode()
        result = 31 * result + tracking.hashCode()
        result = 31 * result + favorite.hashCode()
        result = 31 * result + chapterFlags
        result = 31 * result + (viewer_flags ?: 0)
        result = 31 * result + history.hashCode()
        result = 31 * result + updateStrategy
        result = 31 * result + lastModifiedAt.hashCode()
        result = 31 * result + (favoriteModifiedAt?.hashCode() ?: 0)
        result = 31 * result + excludedScanlators.hashCode()
        result = 31 * result + version.hashCode()
        result = 31 * result + notes.hashCode()
        result = 31 * result + initialized.hashCode()
        result = 31 * result + memo.contentHashCode()
        result = 31 * result + customStatus
        result = 31 * result + (customTitle?.hashCode() ?: 0)
        result = 31 * result + (customArtist?.hashCode() ?: 0)
        result = 31 * result + (customAuthor?.hashCode() ?: 0)
        result = 31 * result + (customDescription?.hashCode() ?: 0)
        result = 31 * result + (customGenre?.hashCode() ?: 0)
        return result
    }
}

@Serializable
data class BackupEpisodeItem(
    @ProtoNumber(1) val url: String = "",
    @ProtoNumber(2) val name: String = "",
    @ProtoNumber(3) val scanlator: String? = null,
    @ProtoNumber(4) val seen: Boolean = false,
    @ProtoNumber(5) val bookmark: Boolean = false,
    @ProtoNumber(6) val lastSecondSeen: Long = 0,
    @ProtoNumber(7) val dateFetch: Long = 0,
    @ProtoNumber(8) val dateUpload: Long = 0,
    @ProtoNumber(9) val episodeNumber: Float = 0f,
    @ProtoNumber(10) val sourceOrder: Long = 0,
    @ProtoNumber(11) val lastModifiedAt: Long = 0,
    @ProtoNumber(12) val version: Long = 0,
    @ProtoNumber(13) val memo: ByteArray = ByteArray(0),
    @ProtoNumber(16) val totalSeconds: Long = 0,
    @ProtoNumber(501) val fillermark: Boolean = false,
    @ProtoNumber(502) val summary: String? = null,
    @ProtoNumber(503) val previewUrl: String? = null,
    @ProtoNumber(504) val dateUploadOverride: Long = 0,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as BackupEpisodeItem
        return url == other.url &&
            name == other.name &&
            scanlator == other.scanlator &&
            seen == other.seen &&
            bookmark == other.bookmark &&
            lastSecondSeen == other.lastSecondSeen &&
            dateFetch == other.dateFetch &&
            dateUpload == other.dateUpload &&
            episodeNumber == other.episodeNumber &&
            sourceOrder == other.sourceOrder &&
            lastModifiedAt == other.lastModifiedAt &&
            version == other.version &&
            memo.contentEquals(other.memo) &&
            totalSeconds == other.totalSeconds &&
            fillermark == other.fillermark &&
            summary == other.summary &&
            previewUrl == other.previewUrl &&
            dateUploadOverride == other.dateUploadOverride
    }

    override fun hashCode(): Int {
        var result = url.hashCode()
        result = 31 * result + name.hashCode()
        result = 31 * result + (scanlator?.hashCode() ?: 0)
        result = 31 * result + seen.hashCode()
        result = 31 * result + bookmark.hashCode()
        result = 31 * result + lastSecondSeen.hashCode()
        result = 31 * result + dateFetch.hashCode()
        result = 31 * result + dateUpload.hashCode()
        result = 31 * result + episodeNumber.hashCode()
        result = 31 * result + sourceOrder.hashCode()
        result = 31 * result + lastModifiedAt.hashCode()
        result = 31 * result + version.hashCode()
        result = 31 * result + memo.contentHashCode()
        result = 31 * result + totalSeconds.hashCode()
        result = 31 * result + fillermark.hashCode()
        result = 31 * result + (summary?.hashCode() ?: 0)
        result = 31 * result + (previewUrl?.hashCode() ?: 0)
        result = 31 * result + dateUploadOverride.hashCode()
        return result
    }
}

@Serializable
data class BackupChapterItem(
    @ProtoNumber(1) val url: String = "",
    @ProtoNumber(2) val name: String = "",
    @ProtoNumber(3) val scanlator: String? = null,
    @ProtoNumber(4) val read: Boolean = false,
    @ProtoNumber(5) val bookmark: Boolean = false,
    @ProtoNumber(6) val lastPageRead: Long = 0,
    @ProtoNumber(7) val dateFetch: Long = 0,
    @ProtoNumber(8) val dateUpload: Long = 0,
    @ProtoNumber(9) val chapterNumber: Float = 0f,
    @ProtoNumber(10) val sourceOrder: Long = 0,
    @ProtoNumber(11) val lastModifiedAt: Long = 0,
    @ProtoNumber(12) val version: Long = 0,
    @ProtoNumber(13) val memo: ByteArray = ByteArray(0),
    @ProtoNumber(100) val dateUploadOverride: Long = 0,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as BackupChapterItem
        return url == other.url &&
            name == other.name &&
            scanlator == other.scanlator &&
            read == other.read &&
            bookmark == other.bookmark &&
            lastPageRead == other.lastPageRead &&
            dateFetch == other.dateFetch &&
            dateUpload == other.dateUpload &&
            chapterNumber == other.chapterNumber &&
            sourceOrder == other.sourceOrder &&
            lastModifiedAt == other.lastModifiedAt &&
            version == other.version &&
            memo.contentEquals(other.memo) &&
            dateUploadOverride == other.dateUploadOverride
    }

    override fun hashCode(): Int {
        var result = url.hashCode()
        result = 31 * result + name.hashCode()
        result = 31 * result + (scanlator?.hashCode() ?: 0)
        result = 31 * result + read.hashCode()
        result = 31 * result + bookmark.hashCode()
        result = 31 * result + lastPageRead.hashCode()
        result = 31 * result + dateFetch.hashCode()
        result = 31 * result + dateUpload.hashCode()
        result = 31 * result + chapterNumber.hashCode()
        result = 31 * result + sourceOrder.hashCode()
        result = 31 * result + lastModifiedAt.hashCode()
        result = 31 * result + version.hashCode()
        result = 31 * result + memo.contentHashCode()
        result = 31 * result + dateUploadOverride.hashCode()
        return result
    }
}

@Serializable
data class BackupHistoryItem(
    @ProtoNumber(1) val url: String = "",
    @ProtoNumber(2) val lastRead: Long = 0,
    @ProtoNumber(3) val readDuration: Long = 0,
)

@Serializable
data class BackupAnimeTrackItem(
    @ProtoNumber(1) val syncId: Int = 0,
    @ProtoNumber(2) val libraryId: Long = 0,
    @ProtoNumber(3) val mediaIdInt: Int = 0,
    @ProtoNumber(4) val trackingUrl: String = "",
    @ProtoNumber(5) val title: String = "",
    @ProtoNumber(6) val lastEpisodeSeen: Float = 0f,
    @ProtoNumber(7) val totalEpisodes: Int = 0,
    @ProtoNumber(8) val score: Float = 0f,
    @ProtoNumber(9) val status: Int = 0,
    @ProtoNumber(10) val startedReadingDate: Long = 0,
    @ProtoNumber(11) val finishedReadingDate: Long = 0,
    @ProtoNumber(12) val private: Boolean = false,
    @ProtoNumber(100) val mediaId: Long = 0,
)

@Serializable
data class BackupMangaTrackItem(
    @ProtoNumber(1) val syncId: Int = 0,
    @ProtoNumber(2) val libraryId: Long = 0,
    @ProtoNumber(3) val mediaIdInt: Int = 0,
    @ProtoNumber(4) val trackingUrl: String = "",
    @ProtoNumber(5) val title: String = "",
    @ProtoNumber(6) val lastChapterRead: Float = 0f,
    @ProtoNumber(7) val totalChapters: Int = 0,
    @ProtoNumber(8) val score: Float = 0f,
    @ProtoNumber(9) val status: Int = 0,
    @ProtoNumber(10) val startedReadingDate: Long = 0,
    @ProtoNumber(11) val finishedReadingDate: Long = 0,
    @ProtoNumber(12) val private: Boolean = false,
    @ProtoNumber(100) val mediaId: Long = 0,
)
