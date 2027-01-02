package tachiyomi.domain.download.service

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import tachiyomi.core.common.preference.Preference
import tachiyomi.core.common.preference.PreferenceStore
import tachiyomi.core.common.preference.getEnum

@Inject
@SingleIn(AppScope::class)
class DownloadPreferences(
    private val preferenceStore: PreferenceStore,
) {

    val downloadOnlyOverWifi: Preference<Boolean> = preferenceStore.getBoolean(
        "pref_download_only_over_wifi_key",
        true,
    )

    val useExternalDownloader: Preference<Boolean> = preferenceStore.getBoolean("use_external_downloader", false)

    val externalDownloaderSelection: Preference<String> = preferenceStore.getString(
        "external_downloader_selection",
        "",
    )

    val downloadedEpisodeColumns: Preference<Int> = preferenceStore.getInt("downloaded_episode_columns", 1)

    val downloadedEpisodeCardOverlay: Preference<Boolean> = preferenceStore.getBoolean(
        "downloaded_episode_card_overlay",
        true,
    )

    val downloadedChapterColumns: Preference<Int> = preferenceStore.getInt("downloaded_chapter_columns", 1)

    val downloadedChapterCardOverlay: Preference<Boolean> = preferenceStore.getBoolean(
        "downloaded_chapter_card_overlay",
        true,
    )

    val saveChaptersAsCBZ: Preference<Boolean> = preferenceStore.getBoolean("save_chapter_as_cbz", true)

    val includeHashInDownloadFilenames: Preference<Boolean> = preferenceStore.getBoolean(
        "pref_download_filename_hash_key",
        true,
    )

    val autoDownloadWhileReading: Preference<Int> = preferenceStore.getInt("auto_download_while_reading", 0)
    val autoDownloadWhileWatching: Preference<Int> = preferenceStore.getInt("auto_download_while_watching", 0)

    val removeAfterReadSlots: Preference<Int> = preferenceStore.getInt("remove_after_read_slots", -1)

    val removeAfterMarkedAsRead: Preference<Boolean> = preferenceStore.getBoolean(
        "pref_remove_after_marked_as_read_key",
        false,
    )

    val removeBookmarkedChapters: Preference<Boolean> = preferenceStore.getBoolean("pref_remove_bookmarked", false)

    val downloadFillermarkedItems: Preference<Boolean> = preferenceStore.getBoolean("pref_download_fillermarked", false)

    val removeExcludeCategories: Preference<Set<String>> = preferenceStore.getStringSet(
        REMOVE_EXCLUDE_MANGA_CATEGORIES_PREF_KEY,
        emptySet(),
    )
    val removeExcludeAnimeCategories: Preference<Set<String>> = preferenceStore.getStringSet(
        REMOVE_EXCLUDE_ANIME_CATEGORIES_PREF_KEY,
        emptySet(),
    )

    val downloadNewChapters: Preference<Boolean> = preferenceStore.getBoolean("download_new", false)
    val downloadNewEpisodes: Preference<Boolean> = preferenceStore.getBoolean("download_new_episode", false)

    val downloadNewChapterCategories: Preference<Set<String>> = preferenceStore.getStringSet(
        DOWNLOAD_NEW_MANGA_CATEGORIES_PREF_KEY,
        emptySet(),
    )
    val downloadNewEpisodeCategories: Preference<Set<String>> = preferenceStore.getStringSet(
        DOWNLOAD_NEW_ANIME_CATEGORIES_PREF_KEY,
        emptySet(),
    )

    val downloadNewChapterCategoriesExclude: Preference<Set<String>> = preferenceStore.getStringSet(
        DOWNLOAD_NEW_MANGA_CATEGORIES_EXCLUDE_PREF_KEY,
        emptySet(),
    )
    val downloadNewEpisodeCategoriesExclude: Preference<Set<String>> = preferenceStore.getStringSet(
        DOWNLOAD_NEW_ANIME_CATEGORIES_EXCLUDE_PREF_KEY,
        emptySet(),
    )

    /**
     * When episodes queued by the library update may download, on top of [downloadOnlyOverWifi]:
     * [tachiyomi.domain.library.service.LibraryPreferences.DEVICE_NETWORK_NOT_METERED] and/or
     * [tachiyomi.domain.library.service.LibraryPreferences.DEVICE_CHARGING].
     */
    val autoDownloadDeviceRestrictions: Preference<Set<String>> = preferenceStore.getStringSet(
        "auto_download_device_restrictions",
        emptySet(),
    )

    val numberOfDownloads: Preference<Int> = preferenceStore.getInt("download_slots", 1)
    val parallelDownloadsAnySource: Preference<Boolean> = preferenceStore.getBoolean(
        "download_parallel_any_source",
        true,
    )

    val retryWithFreshLink: Preference<Boolean> = preferenceStore.getBoolean(
        "download_retry_fresh_link",
        true,
    )

    val tryOtherServers: Preference<Boolean> = preferenceStore.getBoolean(
        "download_try_other_servers",
        true,
    )

    val downloadReadAhead: Preference<Boolean> = preferenceStore.getBoolean(
        "download_read_ahead",
        true,
    )

    val resumeInterruptedDownloads: Preference<Boolean> = preferenceStore.getBoolean(
        "download_resume_interrupted",
        true,
    )

    val saveMp4Directly: Preference<Boolean> = preferenceStore.getBoolean(
        "download_mp4_directly",
        true,
    )

    val convertDownloads: Preference<Boolean> = preferenceStore.getBoolean("download_convert", false)

    val conversionPreset: Preference<DownloadConversionPreset> = preferenceStore.getEnum(
        "download_convert_preset",
        DownloadConversionPreset.AUTOMATIC,
    )

    val convertedContainer: Preference<DownloadContainer> = preferenceStore.getEnum(
        "download_convert_container",
        DownloadContainer.MP4,
    )

    val convertedVideoCodec: Preference<DownloadVideoCodec> = preferenceStore.getEnum(
        "download_convert_video_codec",
        DownloadVideoCodec.ORIGINAL,
    )

    /** Highest height a converted video keeps, 0 for its own. Videos are never upscaled. */
    val convertedMaxHeight: Preference<Int> = preferenceStore.getInt("download_convert_max_height", 0)

    val convertedQuality: Preference<DownloadConversionQuality> = preferenceStore.getEnum(
        "download_convert_quality",
        DownloadConversionQuality.BALANCED,
    )

    val convertedAudio: Preference<DownloadAudioFormat> = preferenceStore.getEnum(
        "download_convert_audio",
        DownloadAudioFormat.ORIGINAL,
    )

    val deleteOriginalAfterConverting: Preference<Boolean> = preferenceStore.getBoolean(
        "download_convert_delete_original",
        true,
    )

    val downloadSpeedLimit: Preference<Int> = preferenceStore.getInt("download_speed_limit", 0)

    /** In KiB/s for all episode downloads together, 0 for no limit. */
    val episodeDownloadSpeedLimit: Preference<Int> = preferenceStore.getInt("episode_download_speed_limit", 0)

    val parallelSourceLimit: Preference<Int> = preferenceStore.getInt("download_parallel_source_limit", 5)
    val parallelPageLimit: Preference<Int> = preferenceStore.getInt("download_parallel_page_limit", 5)

    val downloadNewUnreadChaptersOnly: Preference<Boolean> = preferenceStore.getBoolean(
        "download_new_unread_chapters_only",
        false,
    )
    val downloadNewUnseenEpisodesOnly: Preference<Boolean> = preferenceStore.getBoolean(
        "download_new_unread_episodes_only",
        false,
    )

    companion object {
        private const val REMOVE_EXCLUDE_MANGA_CATEGORIES_PREF_KEY = "remove_exclude_categories"
        private const val REMOVE_EXCLUDE_ANIME_CATEGORIES_PREF_KEY = "remove_exclude_anime_categories"
        private const val DOWNLOAD_NEW_MANGA_CATEGORIES_PREF_KEY = "download_new_categories"
        private const val DOWNLOAD_NEW_ANIME_CATEGORIES_PREF_KEY = "download_new_anime_categories"
        private const val DOWNLOAD_NEW_MANGA_CATEGORIES_EXCLUDE_PREF_KEY = "download_new_categories_exclude"
        private const val DOWNLOAD_NEW_ANIME_CATEGORIES_EXCLUDE_PREF_KEY = "download_new_anime_categories_exclude"

        val categoryPreferenceKeys = setOf(
            REMOVE_EXCLUDE_MANGA_CATEGORIES_PREF_KEY,
            REMOVE_EXCLUDE_ANIME_CATEGORIES_PREF_KEY,
            DOWNLOAD_NEW_MANGA_CATEGORIES_PREF_KEY,
            DOWNLOAD_NEW_ANIME_CATEGORIES_PREF_KEY,
            DOWNLOAD_NEW_MANGA_CATEGORIES_EXCLUDE_PREF_KEY,
            DOWNLOAD_NEW_ANIME_CATEGORIES_EXCLUDE_PREF_KEY,
        )
    }
}
