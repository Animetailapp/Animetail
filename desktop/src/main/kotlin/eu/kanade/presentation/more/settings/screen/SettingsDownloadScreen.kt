package eu.kanade.presentation.more.settings.screen

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.KeyboardType
import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.ui.DesktopAppState
import com.animetail.desktop.ui.components.pickDirectoryAsync
import eu.kanade.presentation.more.settings.Preference
import eu.kanade.presentation.more.settings.PreferenceScreen
import eu.kanade.presentation.more.settings.screen.player.rememberSwitchPref

/**
 * 1:1 Android `SettingsDownloadScreen` on `PreferenceScreen`.
 */
@Composable
internal fun DownloadsSettingsPane(
    appState: DesktopAppState,
    settings: AppSettings,
    highlightedKey: String?,
) {
    val dbVersion by appState.sqlDelight.changes.collectAsState()
    val animeCategories = remember(dbVersion) { appState.sqlDelight.getCategories(MediaType.ANIME) }
    val mangaCategories = remember(dbVersion) { appState.sqlDelight.getCategories(MediaType.MANGA) }
    var showAutoDownloadAnimeCategoriesDialog by remember { mutableStateOf(false) }
    var showAutoDownloadMangaCategoriesDialog by remember { mutableStateOf(false) }

    val offLabel = stringRes("off", "Off")
    val aheadEntries = mapOf(
        0 to stringRes("disabled", "Disabled"),
        2 to "2",
        3 to "3",
        5 to "5",
        10 to "10",
    )
    val removeAfterReadEntries = mapOf(
        -1 to stringRes("disabled", "Disabled"),
        0 to stringRes("last_read_chapter", "Last read"),
        1 to stringRes("second_to_last", "2nd to last"),
        2 to stringRes("third_to_last", "3rd to last"),
        3 to stringRes("fourth_to_last", "4th to last"),
        4 to stringRes("fifth_to_last", "5th to last"),
    )
    val slotEntries = (1..5).associateWith { it.toString() }
    val animeCatEntries = animeCategories.associate { it.id to it.name }
    val mangaCatEntries = mangaCategories.associate { it.id to it.name }
    val speedLimitLabel = if (settings.downloadSpeedLimitKbps == 0) {
        offLabel
    } else {
        "${settings.downloadSpeedLimitKbps} KiB/s"
    }

    val items = listOf(
        Preference.PreferenceItem.EditTextPreference(
            value = settings.downloadSpeedLimitKbps.toString(),
            title = stringRes("download_speed_limit", "Download speed limit"),
            subtitle = speedLimitLabel,
            canBeBlank = false,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            validate = { it.toIntOrNull()?.let { n -> n >= 0 } == true },
            onValueChanged = { v ->
                val parsed = v.trim().toIntOrNull()?.coerceAtLeast(0) ?: 0
                appState.settingsStore.update {
                    it.copy(appExtra = it.appExtra.copy(downloadSpeedLimitKbps = parsed))
                }
                true
            },
        ),
        rememberSwitchPref(
            key = "save_chapter_as_cbz",
            checked = settings.saveChaptersAsCbz,
            title = stringRes("save_chapter_as_cbz", "Save as CBZ archive"),
            onSet = { v ->
                appState.settingsStore.update {
                    it.copy(appExtra = it.appExtra.copy(saveChaptersAsCbz = v))
                }
            },
        ),
        rememberSwitchPref(
            key = "pref_include_download_filename_hash",
            checked = settings.includeDownloadFilenameHash,
            title = stringRes("pref_include_download_filename_hash", "Include hash in filenames"),
            subtitle = stringRes(
                "pref_include_download_filename_hash_summary",
                "Append a short hash to avoid collisions between similar names",
            ),
            onSet = { v ->
                appState.settingsStore.update {
                    it.copy(appExtra = it.appExtra.copy(includeDownloadFilenameHash = v))
                }
            },
        ),
        Preference.PreferenceItem.ListPreference(
            value = settings.downloadParallelSlots.coerceIn(1, 5),
            entries = slotEntries,
            title = stringRes("pref_download_slots", "Parallel downloads"),
            onValueChanged = { n ->
                appState.settingsStore.update {
                    it.copy(appExtra = it.appExtra.copy(downloadParallelSlots = n))
                }
                true
            },
        ),
        rememberSwitchPref(
            key = "pref_parallel_downloads_any_source",
            checked = settings.parallelDownloadsAnySource,
            title = stringRes("pref_parallel_downloads_any_source", "Download in parallel from any source"),
            subtitle = stringRes(
                "pref_parallel_downloads_any_source_summary",
                "Allow multiple downloads from the same source simultaneously",
            ),
            onSet = { v ->
                appState.settingsStore.update {
                    it.copy(appExtra = it.appExtra.copy(parallelDownloadsAnySource = v))
                }
            },
        ),
        rememberSwitchPref(
            key = "pref_download_retry_fresh_link",
            checked = settings.downloadRetryFreshLink,
            title = stringRes("pref_download_retry_fresh_link", "Retry failed downloads with fresh link"),
            subtitle = stringRes(
                "pref_download_retry_fresh_link_summary",
                "Re-fetch episode link when an expired stream fails",
            ),
            onSet = { v ->
                appState.settingsStore.update {
                    it.copy(appExtra = it.appExtra.copy(downloadRetryFreshLink = v))
                }
            },
        ),
        rememberSwitchPref(
            key = "pref_download_read_ahead",
            checked = settings.downloadReadAhead,
            title = stringRes("pref_download_read_ahead", "Download ahead with multiple connections"),
            subtitle = stringRes(
                "pref_download_read_ahead_summary",
                "Prefetch upcoming video segments while downloading",
            ),
            onSet = { v ->
                appState.settingsStore.update {
                    it.copy(appExtra = it.appExtra.copy(downloadReadAhead = v))
                }
            },
        ),
        Preference.PreferenceGroup(
            title = stringRes("pref_category_delete_chapters", "Delete chapters"),
            preferenceItems = listOf(
                rememberSwitchPref(
                    key = "pref_remove_after_marked_as_read",
                    checked = settings.deleteAfterRead,
                    title = stringRes("pref_remove_after_marked_as_read", "After manually marked as read"),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(appExtra = it.appExtra.copy(deleteAfterRead = v))
                        }
                    },
                ),
                Preference.PreferenceItem.ListPreference(
                    value = settings.removeAfterReadSlots,
                    entries = removeAfterReadEntries,
                    title = stringRes("pref_remove_after_read", "After reading/watching"),
                    onValueChanged = { slot ->
                        appState.settingsStore.update {
                            it.copy(appExtra = it.appExtra.copy(removeAfterReadSlots = slot))
                        }
                        true
                    },
                ),
                rememberSwitchPref(
                    key = "pref_remove_bookmarked_chapters",
                    checked = settings.removeBookmarkedChapters,
                    title = stringRes("pref_remove_bookmarked_chapters", "Allow deleting bookmarked items"),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(appExtra = it.appExtra.copy(removeBookmarkedChapters = v))
                        }
                    },
                ),
                rememberSwitchPref(
                    key = "pref_download_fillermarked_items",
                    checked = settings.downloadFillermarkedItems,
                    title = stringRes("pref_download_fillermarked_items", "Allow downloading fillermarked items"),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(appExtra = it.appExtra.copy(downloadFillermarkedItems = v))
                        }
                    },
                ),
                Preference.PreferenceItem.MultiSelectListPreference(
                    values = settings.removeExcludeAnimeCategories,
                    entries = animeCatEntries,
                    title = stringRes("pref_remove_exclude_categories_anime", "Excluded anime categories"),
                    enabled = animeCatEntries.isNotEmpty(),
                    onValueChanged = { next ->
                        appState.settingsStore.update {
                            it.copy(appExtra = it.appExtra.copy(removeExcludeAnimeCategories = next))
                        }
                        true
                    },
                ),
                Preference.PreferenceItem.MultiSelectListPreference(
                    values = settings.removeExcludeMangaCategories,
                    entries = mangaCatEntries,
                    title = stringRes("pref_remove_exclude_categories_manga", "Excluded manga categories"),
                    enabled = mangaCatEntries.isNotEmpty(),
                    onValueChanged = { next ->
                        appState.settingsStore.update {
                            it.copy(appExtra = it.appExtra.copy(removeExcludeMangaCategories = next))
                        }
                        true
                    },
                ),
            ),
        ),
        Preference.PreferenceGroup(
            title = stringRes("pref_category_auto_download", "Auto-download"),
            preferenceItems = listOf(
                rememberSwitchPref(
                    key = "pref_download_new_episodes",
                    checked = settings.autoDownloadNewEpisodes || settings.autoDownloadNew,
                    title = stringRes("pref_download_new_episodes", "Download new episodes"),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(
                                appExtra = it.appExtra.copy(
                                    autoDownloadNewEpisodes = v,
                                    autoDownloadNew = v || it.appExtra.autoDownloadNewChapters,
                                ),
                            )
                        }
                    },
                ),
                rememberSwitchPref(
                    key = "pref_download_new_unseen_episodes_only",
                    checked = settings.downloadNewUnseenEpisodesOnly,
                    title = stringRes("pref_download_new_unseen_episodes_only", "Skip seen episodes"),
                    enabled = settings.autoDownloadNewEpisodes || settings.autoDownloadNew,
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(appExtra = it.appExtra.copy(downloadNewUnseenEpisodesOnly = v))
                        }
                    },
                ),
                Preference.PreferenceItem.TextPreference(
                    title = stringRes("anime_categories", "Anime categories"),
                    subtitle = formatCategoryFilterSummary(
                        included = settings.autoDownloadAnimeIncludedCategories.ifEmpty {
                            settings.autoDownloadIncludedCategories
                        },
                        excluded = settings.autoDownloadAnimeExcludedCategories.ifEmpty {
                            settings.autoDownloadExcludedCategories
                        },
                        allLabel = stringRes("label_all", "All"),
                        includeLabel = stringRes("include", "Include"),
                        excludeLabel = stringRes("exclude", "Exclude"),
                    ),
                    enabled = settings.autoDownloadNewEpisodes || settings.autoDownloadNew,
                    onClick = { showAutoDownloadAnimeCategoriesDialog = true },
                ),
                rememberSwitchPref(
                    key = "pref_download_new",
                    checked = settings.autoDownloadNewChapters || settings.autoDownloadNew,
                    title = stringRes("pref_download_new", "Download new chapters"),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(
                                appExtra = it.appExtra.copy(
                                    autoDownloadNewChapters = v,
                                    autoDownloadNew = v || it.appExtra.autoDownloadNewEpisodes,
                                ),
                            )
                        }
                    },
                ),
                rememberSwitchPref(
                    key = "pref_download_new_unread_chapters_only",
                    checked = settings.downloadNewUnreadChaptersOnly,
                    title = stringRes("pref_download_new_unread_chapters_only", "Skip read chapters"),
                    enabled = settings.autoDownloadNewChapters || settings.autoDownloadNew,
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(appExtra = it.appExtra.copy(downloadNewUnreadChaptersOnly = v))
                        }
                    },
                ),
                Preference.PreferenceItem.TextPreference(
                    title = stringRes("manga_categories", "Manga categories"),
                    subtitle = formatCategoryFilterSummary(
                        included = settings.autoDownloadMangaIncludedCategories.ifEmpty {
                            settings.autoDownloadIncludedCategories
                        },
                        excluded = settings.autoDownloadMangaExcludedCategories.ifEmpty {
                            settings.autoDownloadExcludedCategories
                        },
                        allLabel = stringRes("label_all", "All"),
                        includeLabel = stringRes("include", "Include"),
                        excludeLabel = stringRes("exclude", "Exclude"),
                    ),
                    enabled = settings.autoDownloadNewChapters || settings.autoDownloadNew,
                    onClick = { showAutoDownloadMangaCategoriesDialog = true },
                ),
            ),
        ),
        Preference.PreferenceGroup(
            title = stringRes("download_ahead", "Download ahead"),
            preferenceItems = listOf(
                Preference.PreferenceItem.ListPreference(
                    value = settings.downloadAheadEpisodes,
                    entries = aheadEntries,
                    title = stringRes("auto_download_while_watching", "Auto download while watching"),
                    onValueChanged = { n ->
                        appState.settingsStore.update { it.copy(downloadAheadEpisodes = n) }
                        true
                    },
                ),
                Preference.PreferenceItem.ListPreference(
                    value = settings.downloadAheadChapters,
                    entries = aheadEntries,
                    title = stringRes("auto_download_while_reading", "Auto download while reading"),
                    onValueChanged = { n ->
                        appState.settingsStore.update { it.copy(downloadAheadChapters = n) }
                        true
                    },
                ),
                Preference.PreferenceItem.InfoPreference(
                    stringRes(
                        "download_ahead_info",
                        "Only works if the current episode/chapter and the next one are already downloaded.",
                    ),
                ),
            ),
        ),
        Preference.PreferenceGroup(
            title = stringRes("pref_category_external_downloader", "External downloader"),
            preferenceItems = listOf(
                rememberSwitchPref(
                    key = "pref_use_external_downloader",
                    checked = settings.useExternalDownloader,
                    title = stringRes("pref_use_external_downloader", "Use external downloader"),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(appExtra = it.appExtra.copy(useExternalDownloader = v))
                        }
                    },
                ),
                Preference.PreferenceItem.EditTextPreference(
                    value = settings.externalDownloaderCmd,
                    title = stringRes("desktop_external_downloader_cmd", "External downloader command"),
                    subtitle = settings.externalDownloaderCmd.ifBlank { "aria2c -o {output} {url}" },
                    enabled = settings.useExternalDownloader,
                    canBeBlank = true,
                    onValueChanged = { v ->
                        appState.settingsStore.update {
                            it.copy(appExtra = it.appExtra.copy(externalDownloaderCmd = v.trim()))
                        }
                        true
                    },
                ),
            ),
        ),
        Preference.PreferenceGroup(
            title = stringRes("label_local", "Local source"),
            preferenceItems = listOf(
                Preference.PreferenceItem.TextPreference(
                    title = "${stringRes("label_local", "Local")} ${stringRes("label_anime", "Anime")}",
                    subtitle = settings.localAnimeDir.ifBlank { appState.paths.localAnimeDir.absolutePath },
                    onClick = {
                        pickDirectoryAsync("Local Anime") { dir ->
                            if (dir != null) {
                                appState.settingsStore.update {
                                    it.copy(appExtra = it.appExtra.copy(localAnimeDir = dir.absolutePath))
                                }
                            }
                        }
                    },
                ),
                Preference.PreferenceItem.TextPreference(
                    title = "${stringRes("label_local", "Local")} ${stringRes("label_manga", "Manga")}",
                    subtitle = settings.localMangaDir.ifBlank { appState.paths.localMangaDir.absolutePath },
                    onClick = {
                        pickDirectoryAsync("Local Manga") { dir ->
                            if (dir != null) {
                                appState.settingsStore.update {
                                    it.copy(appExtra = it.appExtra.copy(localMangaDir = dir.absolutePath))
                                }
                            }
                        }
                    },
                ),
            ),
        ),
    )

    PreferenceScreen(items = items)

    if (showAutoDownloadAnimeCategoriesDialog) {
        CategoryIncludeExcludeDialog(
            title = stringRes("anime_categories", "Anime categories"),
            animeCategories = animeCategories,
            mangaCategories = emptyList(),
            included = settings.autoDownloadAnimeIncludedCategories.ifEmpty { settings.autoDownloadIncludedCategories },
            excluded = settings.autoDownloadAnimeExcludedCategories.ifEmpty { settings.autoDownloadExcludedCategories },
            onSave = { inc, exc ->
                appState.settingsStore.update {
                    it.copy(
                        appExtra = it.appExtra.copy(
                            autoDownloadAnimeIncludedCategories = inc,
                            autoDownloadAnimeExcludedCategories = exc,
                        ),
                    )
                }
                showAutoDownloadAnimeCategoriesDialog = false
            },
            onDismiss = { showAutoDownloadAnimeCategoriesDialog = false },
        )
    }

    if (showAutoDownloadMangaCategoriesDialog) {
        CategoryIncludeExcludeDialog(
            title = stringRes("manga_categories", "Manga categories"),
            animeCategories = emptyList(),
            mangaCategories = mangaCategories,
            included = settings.autoDownloadMangaIncludedCategories.ifEmpty { settings.autoDownloadIncludedCategories },
            excluded = settings.autoDownloadMangaExcludedCategories.ifEmpty { settings.autoDownloadExcludedCategories },
            onSave = { inc, exc ->
                appState.settingsStore.update {
                    it.copy(
                        appExtra = it.appExtra.copy(
                            autoDownloadMangaIncludedCategories = inc,
                            autoDownloadMangaExcludedCategories = exc,
                        ),
                    )
                }
                showAutoDownloadMangaCategoriesDialog = false
            },
            onDismiss = { showAutoDownloadMangaCategoriesDialog = false },
        )
    }
}
