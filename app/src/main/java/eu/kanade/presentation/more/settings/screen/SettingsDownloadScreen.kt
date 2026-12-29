package eu.kanade.presentation.more.settings.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.util.fastMap
import androidx.core.content.ContextCompat
import eu.kanade.domain.base.BasePreferences
import eu.kanade.presentation.category.visualName
import eu.kanade.presentation.more.settings.Preference
import eu.kanade.presentation.more.settings.widget.TriStateListDialog
import eu.kanade.tachiyomi.data.download.anime.AnimeDownloadJob
import kotlinx.serialization.Serializable
import mihon.app.di.appGraph
import tachiyomi.domain.category.anime.interactor.GetAnimeCategories
import tachiyomi.domain.category.manga.interactor.GetMangaCategories
import tachiyomi.domain.category.model.Category
import tachiyomi.domain.download.service.DownloadAudioFormat
import tachiyomi.domain.download.service.DownloadContainer
import tachiyomi.domain.download.service.DownloadConversionPreset
import tachiyomi.domain.download.service.DownloadConversionQuality
import tachiyomi.domain.download.service.DownloadPreferences
import tachiyomi.domain.download.service.DownloadVideoCodec
import tachiyomi.domain.library.service.LibraryPreferences.Companion.DEVICE_CHARGING
import tachiyomi.domain.library.service.LibraryPreferences.Companion.DEVICE_NETWORK_NOT_METERED
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.OutlinedNumericChooser
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState
import tachiyomi.core.common.preference.Preference as PreferenceData

@Serializable
data object SettingsDownloadScreen : SearchableSettings {

    @ReadOnlyComposable
    @Composable
    override fun getTitleRes() = MR.strings.pref_category_downloads

    @Composable
    override fun getPreferences(): List<Preference> {
        val context = LocalContext.current
        val getMangaCategories = remember { context.appGraph.getMangaCategories }
        val allMangaCategories by getMangaCategories.subscribe().collectAsState(initial = emptyList())
        val getAnimeCategories = remember { context.appGraph.getAnimeCategories }
        val allAnimeCategories by getAnimeCategories.subscribe().collectAsState(initial = emptyList())
        val downloadPreferences = remember { context.appGraph.downloadPreferences }
        val basePreferences = remember { context.appGraph.basePreferences }
        val parallelAnySource by downloadPreferences.parallelDownloadsAnySource.collectAsState()
        return listOf(
            Preference.PreferenceItem.SwitchPreference(
                preference = downloadPreferences.downloadOnlyOverWifi,
                title = stringResource(MR.strings.connected_to_wifi),
                onValueChanged = {
                    // Post to event looper to allow the preference to be updated.
                    ContextCompat.getMainExecutor(context).execute { AnimeDownloadJob.retryHeld(context) }
                    true
                },
            ),
            getSpeedLimitPreference(
                preference = downloadPreferences.downloadSpeedLimit,
                title = stringResource(AYMR.strings.download_speed_limit),
            ),
            getSpeedLimitPreference(
                preference = downloadPreferences.episodeDownloadSpeedLimit,
                title = stringResource(TLMR.strings.pref_episode_download_speed_limit),
            ),
            Preference.PreferenceItem.SwitchPreference(
                preference = downloadPreferences.saveChaptersAsCBZ,
                title = stringResource(MR.strings.save_chapter_as_cbz),
            ),
            Preference.PreferenceItem.SwitchPreference(
                preference = downloadPreferences.includeHashInDownloadFilenames,
                title = stringResource(MR.strings.pref_include_download_filename_hash),
                subtitle = stringResource(MR.strings.pref_include_download_filename_hash_summary),
            ),
            Preference.PreferenceItem.ListPreference(
                preference = downloadPreferences.numberOfDownloads,
                entries = (1..5).associateWith { it.toString() }.toMap(),
                title = stringResource(AYMR.strings.pref_download_slots),
                subtitleProvider = { value, _ ->
                    val summary = if (parallelAnySource) {
                        TLMR.plurals.pref_download_slots_any_source_summary
                    } else {
                        TLMR.plurals.pref_download_slots_per_source_summary
                    }
                    pluralStringResource(summary, value, value)
                },
            ),
            Preference.PreferenceItem.SwitchPreference(
                preference = downloadPreferences.parallelDownloadsAnySource,
                title = stringResource(TLMR.strings.pref_parallel_downloads_any_source),
                subtitle = stringResource(TLMR.strings.pref_parallel_downloads_any_source_summary),
            ),
            Preference.PreferenceItem.SwitchPreference(
                preference = downloadPreferences.retryWithFreshLink,
                title = stringResource(TLMR.strings.pref_download_retry_fresh_link),
                subtitle = stringResource(TLMR.strings.pref_download_retry_fresh_link_summary),
            ),
            Preference.PreferenceItem.SwitchPreference(
                preference = downloadPreferences.tryOtherServers,
                title = stringResource(TLMR.strings.pref_download_try_other_servers),
                subtitle = stringResource(TLMR.strings.pref_download_try_other_servers_summary),
            ),
            Preference.PreferenceItem.SwitchPreference(
                preference = downloadPreferences.downloadReadAhead,
                title = stringResource(TLMR.strings.pref_download_read_ahead),
                subtitle = stringResource(TLMR.strings.pref_download_read_ahead_summary),
            ),
            Preference.PreferenceItem.SwitchPreference(
                preference = downloadPreferences.resumeInterruptedDownloads,
                title = stringResource(TLMR.strings.pref_download_resume_interrupted),
                subtitle = stringResource(TLMR.strings.pref_download_resume_interrupted_summary),
            ),
            Preference.PreferenceItem.SwitchPreference(
                preference = downloadPreferences.saveMp4Directly,
                title = stringResource(TLMR.strings.pref_download_mp4_directly),
                subtitle = stringResource(TLMR.strings.pref_download_mp4_directly_summary),
            ),
            getDeleteChaptersGroup(
                downloadPreferences = downloadPreferences,
                animeCategories = allAnimeCategories.toList(),
                mangaCategories = allMangaCategories.toList(),
            ),
            getAutoDownloadGroup(
                downloadPreferences = downloadPreferences,
                allAnimeCategories = allAnimeCategories.toList(),
                allMangaCategories = allMangaCategories.toList(),
            ),
            getDownloadAheadGroup(downloadPreferences = downloadPreferences),
            getConversionGroup(downloadPreferences = downloadPreferences),
            getExternalDownloaderGroup(
                downloadPreferences = downloadPreferences,
                basePreferences = basePreferences,
            ),
        )
    }

    @Composable
    private fun getDeleteChaptersGroup(
        downloadPreferences: DownloadPreferences,
        animeCategories: List<Category>,
        mangaCategories: List<Category>,
    ): Preference.PreferenceGroup {
        return Preference.PreferenceGroup(
            title = stringResource(AYMR.strings.pref_category_delete_chapters),
            preferenceItems = listOf(
                Preference.PreferenceItem.SwitchPreference(
                    preference = downloadPreferences.removeAfterMarkedAsRead,
                    title = stringResource(AYMR.strings.pref_remove_after_marked_as_read),
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = downloadPreferences.removeAfterReadSlots,
                    entries = mapOf(
                        -1 to stringResource(MR.strings.disabled),
                        0 to stringResource(MR.strings.last_read_chapter),
                        1 to stringResource(MR.strings.second_to_last),
                        2 to stringResource(MR.strings.third_to_last),
                        3 to stringResource(MR.strings.fourth_to_last),
                        4 to stringResource(MR.strings.fifth_to_last),
                    ),
                    title = stringResource(AYMR.strings.pref_remove_after_read),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = downloadPreferences.removeBookmarkedChapters,
                    title = stringResource(AYMR.strings.pref_remove_bookmarked_chapters),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = downloadPreferences.downloadFillermarkedItems,
                    title = stringResource(AYMR.strings.pref_download_fillermarked_items),
                ),
                getExcludedAnimeCategoriesPreference(
                    downloadPreferences = downloadPreferences,
                    categories = { animeCategories },
                ),
                getExcludedCategoriesPreference(
                    downloadPreferences = downloadPreferences,
                    categories = { mangaCategories },
                ),
            ),
        )
    }

    @Composable
    private fun getExcludedCategoriesPreference(
        downloadPreferences: DownloadPreferences,
        categories: () -> List<Category>,
    ): Preference.PreferenceItem.MultiSelectListPreference<String> {
        return Preference.PreferenceItem.MultiSelectListPreference(
            preference = downloadPreferences.removeExcludeCategories,
            entries = categories()
                .associate { it.id.toString() to it.visualName }
                .toMap(),
            title = stringResource(AYMR.strings.pref_remove_exclude_categories_manga),
        )
    }

    @Composable
    private fun getExcludedAnimeCategoriesPreference(
        downloadPreferences: DownloadPreferences,
        categories: () -> List<Category>,
    ): Preference.PreferenceItem.MultiSelectListPreference<String> {
        return Preference.PreferenceItem.MultiSelectListPreference(
            preference = downloadPreferences.removeExcludeAnimeCategories,
            entries = categories()
                .associate { it.id.toString() to it.visualName }
                .toMap(),
            title = stringResource(AYMR.strings.pref_remove_exclude_categories_anime),
        )
    }

    @Composable
    private fun getAutoDownloadGroup(
        downloadPreferences: DownloadPreferences,
        allAnimeCategories: List<Category>,
        allMangaCategories: List<Category>,
    ): Preference.PreferenceGroup {
        val context = LocalContext.current
        val downloadNewEpisodesPref = downloadPreferences.downloadNewEpisodes
        val downloadNewUnseenEpisodesOnlyPref = downloadPreferences.downloadNewUnseenEpisodesOnly
        val downloadNewEpisodeCategoriesPref = downloadPreferences.downloadNewEpisodeCategories
        val downloadNewEpisodeCategoriesExcludePref = downloadPreferences.downloadNewEpisodeCategoriesExclude

        val downloadNewEpisodes by downloadNewEpisodesPref.collectAsState()

        val includedAnime by downloadNewEpisodeCategoriesPref.collectAsState()
        val excludedAnime by downloadNewEpisodeCategoriesExcludePref.collectAsState()
        var showAnimeDialog by rememberSaveable { mutableStateOf(false) }
        if (showAnimeDialog) {
            TriStateListDialog(
                title = stringResource(AYMR.strings.anime_categories),
                message = stringResource(MR.strings.pref_download_new_categories_details),
                items = allAnimeCategories,
                initialChecked = includedAnime.mapNotNull { id -> allAnimeCategories.find { it.id.toString() == id } },
                initialInversed = excludedAnime.mapNotNull { id -> allAnimeCategories.find { it.id.toString() == id } },
                itemLabel = { it.visualName },
                onDismissRequest = { showAnimeDialog = false },
                onValueChanged = { newIncluded, newExcluded ->
                    downloadNewEpisodeCategoriesPref.set(
                        newIncluded.fastMap { it.id.toString() }.toSet(),
                    )
                    downloadNewEpisodeCategoriesExcludePref.set(
                        newExcluded.fastMap { it.id.toString() }.toSet(),
                    )
                    showAnimeDialog = false
                },
            )
        }

        val downloadNewChaptersPref = downloadPreferences.downloadNewChapters
        val downloadNewUnreadChaptersOnlyPref = downloadPreferences.downloadNewUnreadChaptersOnly
        val downloadNewChapterCategoriesPref = downloadPreferences.downloadNewChapterCategories
        val downloadNewChapterCategoriesExcludePref = downloadPreferences.downloadNewChapterCategoriesExclude

        val downloadNewChapters by downloadNewChaptersPref.collectAsState()

        val included by downloadNewChapterCategoriesPref.collectAsState()
        val excluded by downloadNewChapterCategoriesExcludePref.collectAsState()
        var showDialog by rememberSaveable { mutableStateOf(false) }
        if (showDialog) {
            TriStateListDialog(
                title = stringResource(AYMR.strings.manga_categories),
                message = stringResource(MR.strings.pref_download_new_categories_details),
                items = allMangaCategories,
                initialChecked = included.mapNotNull { id -> allMangaCategories.find { it.id.toString() == id } },
                initialInversed = excluded.mapNotNull { id -> allMangaCategories.find { it.id.toString() == id } },
                itemLabel = { it.visualName },
                onDismissRequest = { showDialog = false },
                onValueChanged = { newIncluded, newExcluded ->
                    downloadNewChapterCategoriesPref.set(
                        newIncluded.fastMap { it.id.toString() }.toSet(),
                    )
                    downloadNewChapterCategoriesExcludePref.set(
                        newExcluded.fastMap { it.id.toString() }.toSet(),
                    )
                    showDialog = false
                },
            )
        }

        return Preference.PreferenceGroup(
            title = stringResource(MR.strings.pref_category_auto_download),
            preferenceItems = listOf(
                Preference.PreferenceItem.SwitchPreference(
                    preference = downloadNewEpisodesPref,
                    title = stringResource(AYMR.strings.pref_download_new_episodes),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = downloadNewUnseenEpisodesOnlyPref,
                    title = stringResource(AYMR.strings.pref_download_new_unseen_episodes_only),
                    enabled = downloadNewEpisodes,
                ),
                Preference.PreferenceItem.TextPreference(
                    title = stringResource(AYMR.strings.anime_categories),
                    subtitle = getCategoriesLabel(
                        allCategories = allAnimeCategories,
                        included = includedAnime,
                        excluded = excludedAnime,
                    ),
                    enabled = downloadNewEpisodes,
                    onClick = { showAnimeDialog = true },
                ),
                // Also applies to shows set to always auto-download, so not tied to the switch
                Preference.PreferenceItem.MultiSelectListPreference(
                    preference = downloadPreferences.autoDownloadDeviceRestrictions,
                    entries = mapOf(
                        DEVICE_NETWORK_NOT_METERED to stringResource(MR.strings.network_not_metered),
                        DEVICE_CHARGING to stringResource(MR.strings.charging),
                    ),
                    title = stringResource(TLMR.strings.pref_auto_download_restrictions),
                    subtitle = stringResource(MR.strings.restrictions),
                    onValueChanged = {
                        // Post to event looper to allow the preference to be updated.
                        ContextCompat.getMainExecutor(context).execute { AnimeDownloadJob.retryHeld(context) }
                        true
                    },
                ),
                Preference.PreferenceItem.InfoPreference(
                    stringResource(TLMR.strings.pref_auto_download_restrictions_info),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = downloadNewChaptersPref,
                    title = stringResource(MR.strings.pref_download_new),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = downloadNewUnreadChaptersOnlyPref,
                    title = stringResource(MR.strings.pref_download_new_unread_chapters_only),
                    enabled = downloadNewChapters,
                ),
                Preference.PreferenceItem.TextPreference(
                    title = stringResource(AYMR.strings.manga_categories),
                    subtitle = getCategoriesLabel(
                        allCategories = allMangaCategories,
                        included = included,
                        excluded = excluded,
                    ),
                    enabled = downloadNewChapters,
                    onClick = { showDialog = true },
                ),
            ),
        )
    }

    @Composable
    private fun getDownloadAheadGroup(
        downloadPreferences: DownloadPreferences,
    ): Preference.PreferenceGroup {
        return Preference.PreferenceGroup(
            title = stringResource(MR.strings.download_ahead),
            preferenceItems = listOf(
                Preference.PreferenceItem.ListPreference(
                    preference = downloadPreferences.autoDownloadWhileWatching,
                    entries = listOf(0, 2, 3, 5, 10)
                        .associateWith {
                            if (it == 0) {
                                stringResource(MR.strings.disabled)
                            } else {
                                pluralStringResource(AYMR.plurals.next_unseen_episodes, count = it, it)
                            }
                        }
                        .toMap(),
                    title = stringResource(AYMR.strings.auto_download_while_watching),
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = downloadPreferences.autoDownloadWhileReading,
                    entries = listOf(0, 2, 3, 5, 10)
                        .associateWith {
                            if (it == 0) {
                                stringResource(MR.strings.disabled)
                            } else {
                                pluralStringResource(MR.plurals.next_unread_chapters, count = it, it)
                            }
                        }
                        .toMap(),
                    title = stringResource(MR.strings.auto_download_while_reading),
                ),
                Preference.PreferenceItem.InfoPreference(
                    stringResource(AYMR.strings.download_ahead_info),
                ),
            ),
        )
    }

    @Composable
    private fun getConversionGroup(downloadPreferences: DownloadPreferences): Preference.PreferenceGroup {
        val convertDownloads by downloadPreferences.convertDownloads.collectAsState()
        val preset by downloadPreferences.conversionPreset.collectAsState()
        val custom = convertDownloads && preset == DownloadConversionPreset.CUSTOM
        return Preference.PreferenceGroup(
            title = stringResource(TLMR.strings.pref_category_download_conversion),
            preferenceItems = listOf(
                Preference.PreferenceItem.SwitchPreference(
                    preference = downloadPreferences.convertDownloads,
                    title = stringResource(TLMR.strings.pref_convert_downloads),
                    subtitle = stringResource(TLMR.strings.pref_convert_downloads_summary),
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = downloadPreferences.conversionPreset,
                    entries = mapOf(
                        DownloadConversionPreset.AUTOMATIC to stringResource(TLMR.strings.download_preset_automatic),
                        DownloadConversionPreset.BALANCED to stringResource(TLMR.strings.download_preset_balanced),
                        DownloadConversionPreset.COMPATIBLE to stringResource(TLMR.strings.download_preset_compatible),
                        DownloadConversionPreset.SPACE_SAVER to stringResource(
                            TLMR.strings.download_preset_space_saver,
                        ),
                        DownloadConversionPreset.CUSTOM to stringResource(TLMR.strings.download_preset_custom),
                    ),
                    title = stringResource(TLMR.strings.pref_conversion_preset),
                    enabled = convertDownloads,
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = downloadPreferences.convertedContainer,
                    entries = mapOf(
                        DownloadContainer.MKV to stringResource(TLMR.strings.download_container_mkv),
                        DownloadContainer.MP4 to stringResource(TLMR.strings.download_container_mp4),
                    ),
                    title = stringResource(TLMR.strings.pref_converted_container),
                    enabled = custom,
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = downloadPreferences.convertedVideoCodec,
                    entries = mapOf(
                        DownloadVideoCodec.ORIGINAL to stringResource(TLMR.strings.download_video_codec_original),
                        DownloadVideoCodec.H265 to stringResource(TLMR.strings.download_video_codec_h265),
                        DownloadVideoCodec.H264 to stringResource(TLMR.strings.download_video_codec_h264),
                    ),
                    title = stringResource(TLMR.strings.pref_converted_video_codec),
                    enabled = custom,
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = downloadPreferences.convertedMaxHeight,
                    entries = CONVERTED_HEIGHTS.associateWith { height ->
                        if (height == 0) stringResource(TLMR.strings.download_max_height_original) else "${height}p"
                    },
                    title = stringResource(TLMR.strings.pref_converted_max_height),
                    enabled = custom,
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = downloadPreferences.convertedQuality,
                    entries = mapOf(
                        DownloadConversionQuality.HIGH to stringResource(TLMR.strings.download_quality_high),
                        DownloadConversionQuality.BALANCED to stringResource(TLMR.strings.download_quality_balanced),
                        DownloadConversionQuality.SMALL to stringResource(TLMR.strings.download_quality_small),
                    ),
                    title = stringResource(TLMR.strings.pref_converted_quality),
                    enabled = custom,
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = downloadPreferences.convertedAudio,
                    entries = mapOf(
                        DownloadAudioFormat.ORIGINAL to stringResource(TLMR.strings.download_audio_original),
                        DownloadAudioFormat.AAC to stringResource(TLMR.strings.download_audio_aac),
                    ),
                    title = stringResource(TLMR.strings.pref_converted_audio),
                    enabled = custom,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = downloadPreferences.deleteOriginalAfterConverting,
                    title = stringResource(TLMR.strings.pref_delete_original_after_converting),
                    subtitle = stringResource(TLMR.strings.pref_delete_original_after_converting_summary),
                    enabled = convertDownloads,
                ),
                Preference.PreferenceItem.InfoPreference(
                    stringResource(TLMR.strings.download_conversion_info),
                ),
            ),
        )
    }

    @Composable
    private fun getExternalDownloaderGroup(
        downloadPreferences: DownloadPreferences,
        basePreferences: BasePreferences,
    ): Preference.PreferenceGroup {
        val useExternalDownloader = downloadPreferences.useExternalDownloader
        val externalDownloaderPreference = downloadPreferences.externalDownloaderSelection

        val pm = basePreferences.context.packageManager
        val installedPackages = pm.getInstalledPackages(0)
        val supportedDownloaders = installedPackages.filter {
            when (it.packageName) {
                "idm.internet.download.manager" -> true
                "idm.internet.download.manager.plus" -> true
                "idm.internet.download.manager.adm.lite" -> true
                "com.dv.adm" -> true
                else -> false
            }
        }
        val packageNames = supportedDownloaders.map { it.packageName }
        val packageNamesReadable = supportedDownloaders
            .map { pm.getApplicationLabel(it.applicationInfo!!).toString() }

        val packageNamesMap: Map<String, String> =
            mapOf("" to "None") + packageNames.zip(packageNamesReadable).toMap()

        return Preference.PreferenceGroup(
            title = stringResource(AYMR.strings.pref_category_external_downloader),
            preferenceItems = listOf(
                Preference.PreferenceItem.SwitchPreference(
                    preference = useExternalDownloader,
                    title = stringResource(AYMR.strings.pref_use_external_downloader),
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = externalDownloaderPreference,
                    entries = packageNamesMap.toMap(),
                    title = stringResource(AYMR.strings.pref_external_downloader_selection),
                ),
            ),
        )
    }

    @Composable
    private fun getSpeedLimitPreference(
        preference: PreferenceData<Int>,
        title: String,
    ): Preference.PreferenceItem.TextPreference {
        val speedLimit by preference.collectAsState()
        var editedLimit by remember { mutableIntStateOf(speedLimit) }
        var showDialog by rememberSaveable { mutableStateOf(false) }
        if (showDialog) {
            DownloadLimitDialog(
                title = title,
                initialValue = editedLimit,
                onDismissRequest = { showDialog = false },
                onValueChanged = { editedLimit = it },
                onConfirm = {
                    preference.set(editedLimit)
                    showDialog = false
                },
            )
        }
        return Preference.PreferenceItem.TextPreference(
            title = title,
            subtitle = if (speedLimit == 0) stringResource(MR.strings.off) else "$speedLimit KiB/s",
            onClick = {
                editedLimit = speedLimit
                showDialog = true
            },
        )
    }

    @Composable
    private fun DownloadLimitDialog(
        title: String,
        initialValue: Int,
        onDismissRequest: () -> Unit,
        onValueChanged: (newValue: Int) -> Unit,
        onConfirm: () -> Unit,
    ) {
        AlertDialog(
            onDismissRequest = onDismissRequest,
            title = { Text(title) },
            text = {
                Column {
                    Row(
                        modifier = Modifier
                            .padding(bottom = MaterialTheme.padding.medium)
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        OutlinedNumericChooser(
                            label = title,
                            placeholder = "0",
                            suffix = "KiB/s",
                            value = initialValue,
                            step = 100,
                            min = 0,
                            onValueChanged = onValueChanged,
                        )
                    }
                    Text(text = stringResource(AYMR.strings.download_speed_limit_hint))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissRequest) {
                    Text(text = stringResource(MR.strings.action_cancel))
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onConfirm()
                    },
                ) {
                    Text(text = stringResource(MR.strings.action_ok))
                }
            },
        )
    }
}

/** Heights offered for converted downloads; 0 keeps the video's own. */
private val CONVERTED_HEIGHTS = listOf(0, 2160, 1440, 1080, 720, 480)
