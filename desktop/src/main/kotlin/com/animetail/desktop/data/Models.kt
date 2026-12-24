package com.animetail.desktop.data

import com.animetail.desktop.i18n.LocaleManager
import kotlinx.serialization.Serializable

@Serializable
enum class MediaType {
    ANIME,
    MANGA,
}

@Serializable
data class MediaEntry(
    val id: Long = 0,
    val mediaType: MediaType,
    val sourceId: Long,
    val url: String,
    val title: String,
    val artist: String? = null,
    val author: String? = null,
    val description: String? = null,
    val genres: List<String> = emptyList(),
    val status: Int = 0,
    val thumbnailUrl: String? = null,
    val backgroundUrl: String? = null,
    val favorite: Boolean = false,
    val dateAdded: Long = 0,
    val lastModifiedAt: Long = 0,
    val initialized: Boolean = false,
    val notes: String = "",
    val unreadOrUnseenCount: Int = 0,
    val totalCount: Int = 0,
    val categoryIds: List<Long> = emptyList(),
    val customTitle: String? = null,
    val customAuthor: String? = null,
    val customArtist: String? = null,
    val customDescription: String? = null,
    val customGenres: List<String>? = null,
    val customCoverPath: String? = null,
    val customBackgroundPath: String? = null,
    val fetchType: String = "EPISODES",
    val parentId: Long? = null,
    val seasonNumber: Double = -1.0,
    val skipIntroLength: Int = 0,
    val audioLanguage: String = "",
    val lastUpdatedAt: Long = 0,
    val started: Boolean = false,
    val hasBookmarked: Boolean = false,
    val latestItemDate: Long = 0,
    val lastReadAt: Long = 0,
) {
    val effectiveTitle: String
        get() = customTitle?.takeIf { it.isNotBlank() } ?: title

    val effectiveAuthor: String?
        get() = customAuthor?.takeIf { it.isNotBlank() } ?: author

    val effectiveArtist: String?
        get() = customArtist?.takeIf { it.isNotBlank() } ?: artist

    val effectiveDescription: String?
        get() = customDescription?.takeIf { it.isNotBlank() } ?: description

    val effectiveGenres: List<String>
        get() = customGenres ?: genres

    val effectiveCoverUrl: String?
        get() = customCoverPath?.takeIf { it.isNotBlank() } ?: thumbnailUrl

    val effectiveBackgroundUrl: String?
        get() = customBackgroundPath?.takeIf { it.isNotBlank() } ?: backgroundUrl

    val hasCustomMetadata: Boolean
        get() = !customTitle.isNullOrBlank() ||
            !customAuthor.isNullOrBlank() ||
            !customArtist.isNullOrBlank() ||
            !customDescription.isNullOrBlank() ||
            customGenres != null
}

@Serializable
data class EpisodeItem(
    val id: Long = 0,
    val animeId: Long,
    val url: String,
    val name: String,
    val episodeNumber: Double = -1.0,
    val scanlator: String? = null,
    val summary: String? = null,
    val previewUrl: String? = null,
    val seen: Boolean = false,
    val bookmark: Boolean = false,
    val fillermark: Boolean = false,
    val lastSecondSeen: Long = 0,
    val totalSeconds: Long = 0,
    val dateFetch: Long = 0,
    val dateUpload: Long = 0,
    val dateUploadOverride: Long = 0,
    val sourceOrder: Long = 0,
)

@Serializable
data class ChapterItem(
    val id: Long = 0,
    val mangaId: Long,
    val url: String,
    val name: String,
    val chapterNumber: Double = -1.0,
    val scanlator: String? = null,
    val read: Boolean = false,
    val bookmark: Boolean = false,
    val lastPageRead: Long = 0,
    val dateFetch: Long = 0,
    val dateUpload: Long = 0,
    val dateUploadOverride: Long = 0,
    val sourceOrder: Long = 0,
)

@Serializable
data class CategoryItem(
    val id: Long = 0,
    val mediaType: MediaType,
    val name: String,
    val order: Long = 0,
    val flags: Long = 0,
    val hidden: Boolean = false,
)

@Serializable
data class HistoryItem(
    val id: Long = 0,
    val mediaType: MediaType,
    val entryId: Long,
    val itemId: Long,
    val entryTitle: String,
    val itemName: String,
    val thumbnailUrl: String?,
    val backgroundUrl: String? = null,
    val sourceId: Long,
    val lastReadAt: Long,
    val progressCurrent: Long = 0,
    val progressTotal: Long = 0,
    val completed: Boolean = false,
)

@Serializable
data class TrackItem(
    val id: Long = 0,
    val mediaType: MediaType,
    val entryId: Long,
    val trackerId: Long,
    val remoteId: Long,
    val libraryId: Long? = null,
    val title: String,
    val progress: Double = 0.0,
    val totalCount: Long = 0,
    val status: Long = 0,
    val score: Double = 0.0,
    val remoteUrl: String = "",
    val startDate: Long = 0L,
    val finishDate: Long = 0L,
    val isPrivate: Boolean = false,
)

@Serializable
data class ExtensionRepo(
    val id: Long = 0,
    val mediaType: MediaType,
    val name: String,
    val baseUrl: String,
    val indexUrl: String,
    val lastSyncedAt: Long = 0,
    val enabled: Boolean = true,
)

@Serializable
data class InstalledExtensionRecord(
    val pkgName: String,
    val mediaType: MediaType,
    val name: String,
    val versionName: String,
    val versionCode: Long,
    val lang: String,
    val nsfw: Boolean,
    val apkPath: String,
    val iconUrl: String? = null,
)

@Serializable
data class UpdateEntryItem(
    val entryId: Long,
    val itemId: Long,
    val mediaType: MediaType,
    val entryTitle: String,
    val itemName: String,
    val itemUrl: String,
    val sourceId: Long,
    val thumbnailUrl: String? = null,
    val completed: Boolean = false,
    val bookmark: Boolean = false,
    val dateFetch: Long = 0,
    val dateUpload: Long = 0,
    val lastSecondOrPage: Long = 0,
    val totalSeconds: Long = 0,
    val scanlator: String? = null,
)

@Serializable
data class LibraryUpdateErrorItem(
    val id: Long = 0,
    val entryId: Long,
    val entryTitle: String,
    val mediaType: MediaType,
    val sourceId: Long,
    val message: String,
    val timestamp: Long = 0,
)

@Serializable
data class FeedSavedSearchItem(
    val id: Long = 0,
    val mediaType: MediaType,
    val sourceId: Long,
    val name: String,
    val query: String = "",
    val filtersJson: String = "{}",
    val global: Boolean = false,
    val sortOrder: Int = 0,
)

@Serializable
data class DownloadQueueEntity(
    val id: String,
    val mediaType: MediaType,
    val entryId: Long,
    val itemId: Long,
    val entryTitle: String,
    val itemName: String,
    val sourceId: Long,
    val itemUrl: String,
    val status: String = "QUEUED",
    val progress: Int = 0,
    val total: Int = 0,
    val error: String? = null,
    val filePath: String? = null,
    val createdAt: Long = 0,
)

@Serializable
data class StatsSummary(
    val mediaType: MediaType,
    val totalEntries: Int = 0,
    val completedEntries: Int = 0,
    val startedEntries: Int = 0,
    val totalItems: Int = 0,
    val consumedItems: Int = 0,
    val remainingItems: Int = 0,
    val totalTracked: Int = 0,
    val meanScore: Double = 0.0,
    val totalWatchTimeSeconds: Long = 0,
    val totalPagesRead: Long = 0,
    val genreCounts: Map<String, Int> = emptyMap(),
    val statusCounts: Map<Int, Int> = emptyMap(),
    val sourceCounts: Map<Long, Int> = emptyMap(),
)

@Serializable
data class CustomButtonItem(
    val id: Long = 0L,
    val name: String,
    val isFavorite: Boolean = false,
    val sortIndex: Long = 0L,
    val content: String = "",
    val longPressContent: String = "",
    val onStartup: String = "",
)

@Serializable
data class SourceEntryCount(
    val mediaType: MediaType,
    val sourceId: Long,
    val count: Int,
)

object TrackerIds {
    const val MY_ANIME_LIST = 1L
    const val ANILIST = 2L
    const val KITSU = 3L
    const val SHIKIMORI = 4L
    const val BANGUMI = 5L
    const val KOMGA = 6L
    const val MANGA_UPDATES = 7L
    const val KAVITA = 8L
    const val SUWAYOMI = 9L
    const val HIKKA = 10L
    const val COMICK = 11L
    const val MANGA_BAKA = 12L
    const val SIMKL = 101L
    const val JELLYFIN = 102L
    const val TMDB = 200L
    const val TRAKT = 201L
}

object MediaStatus {
    const val UNKNOWN = 0
    const val ONGOING = 1
    const val COMPLETED = 2
    const val LICENSED = 3
    const val PUBLISHING_FINISHED = 4
    const val CANCELLED = 5
    const val ON_HIATUS = 6
    const val UPCOMING = 7

    fun labelKey(status: Int): String = when (status) {
        ONGOING -> "ongoing"
        COMPLETED -> "completed"
        LICENSED -> "licensed"
        PUBLISHING_FINISHED -> "publishing_finished"
        CANCELLED -> "cancelled"
        ON_HIATUS -> "on_hiatus"
        UPCOMING -> "label_upcoming"
        else -> "unknown"
    }

    fun englishLabel(status: Int): String = when (status) {
        ONGOING -> "Ongoing"
        COMPLETED -> "Completed"
        LICENSED -> "Licensed"
        PUBLISHING_FINISHED -> "Publishing finished"
        CANCELLED -> "Cancelled"
        ON_HIATUS -> "On hiatus"
        UPCOMING -> "Upcoming"
        else -> "Unknown"
    }

    fun label(status: Int): String =
        LocaleManager.currentStrings.value.getOrDefault(labelKey(status), englishLabel(status))
}
