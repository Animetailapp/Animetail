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
        backupAnimeExtensionStore = backupAnimeExtensionStore,
        backupCustomButton = backupCustomButton,
    )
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
    @ProtoNumber(104) val history: List<BackupHistoryItem> = emptyList(),
    @ProtoNumber(106) val lastModifiedAt: Long = 0,
    @ProtoNumber(110) val notes: String = "",
    @ProtoNumber(500) val backgroundUrl: String? = null,
    @ProtoNumber(800) val customTitle: String? = null,
    @ProtoNumber(801) val customArtist: String? = null,
    @ProtoNumber(802) val customAuthor: String? = null,
    @ProtoNumber(804) val customDescription: String? = null,
    @ProtoNumber(805) val customGenre: List<String>? = null,
)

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
    @ProtoNumber(16) val chapters: List<BackupChapterItem> = emptyList(),
    @ProtoNumber(17) val categories: List<Long> = emptyList(),
    @ProtoNumber(18) val tracking: List<BackupMangaTrackItem> = emptyList(),
    @ProtoNumber(100) val favorite: Boolean = true,
    @ProtoNumber(104) val history: List<BackupHistoryItem> = emptyList(),
    @ProtoNumber(106) val lastModifiedAt: Long = 0,
    @ProtoNumber(110) val notes: String = "",
    @ProtoNumber(111) val initialized: Boolean = false,
    @ProtoNumber(800) val customTitle: String? = null,
    @ProtoNumber(801) val customArtist: String? = null,
    @ProtoNumber(802) val customAuthor: String? = null,
    @ProtoNumber(804) val customDescription: String? = null,
    @ProtoNumber(805) val customGenre: List<String>? = null,
)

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
    @ProtoNumber(16) val totalSeconds: Long = 0,
    @ProtoNumber(501) val fillermark: Boolean = false,
    @ProtoNumber(502) val summary: String? = null,
    @ProtoNumber(503) val previewUrl: String? = null,
)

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
)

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
