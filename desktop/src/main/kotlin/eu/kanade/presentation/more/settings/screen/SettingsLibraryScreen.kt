package eu.kanade.presentation.more.settings.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.core.LibraryDisplayMode
import com.animetail.desktop.core.LibraryGroupMode
import com.animetail.desktop.core.LibraryProgressBannerStyle
import com.animetail.desktop.core.SwipeAction
import com.animetail.desktop.data.CategoryItem
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.i18n.pluralRes
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.ui.DesktopAppState
import com.animetail.desktop.ui.DesktopRoute
import eu.kanade.presentation.more.settings.Preference
import eu.kanade.presentation.more.settings.PreferenceScreen
import eu.kanade.presentation.more.settings.screen.player.rememberSwitchPref
import tachiyomi.domain.library.anime.model.AnimeGroupLibraryMode
import tachiyomi.domain.library.manga.model.MangaGroupLibraryMode
import tachiyomi.domain.library.service.LibraryPreferences
import tachiyomi.domain.library.service.LibraryPreferences.Companion.DEVICE_CHARGING
import tachiyomi.domain.library.service.LibraryPreferences.Companion.DEVICE_NETWORK_NOT_METERED
import tachiyomi.domain.library.service.LibraryPreferences.Companion.DEVICE_ONLY_ON_WIFI
import tachiyomi.domain.library.service.LibraryPreferences.Companion.ENTRY_HAS_UNVIEWED
import tachiyomi.domain.library.service.LibraryPreferences.Companion.ENTRY_NON_COMPLETED
import tachiyomi.domain.library.service.LibraryPreferences.Companion.ENTRY_NON_VIEWED
import tachiyomi.domain.library.service.LibraryPreferences.Companion.ENTRY_OUTSIDE_RELEASE_PERIOD
import tachiyomi.domain.library.service.LibraryPreferences.Companion.MARK_DUPLICATE_CHAPTER_READ_EXISTING
import tachiyomi.domain.library.service.LibraryPreferences.Companion.MARK_DUPLICATE_CHAPTER_READ_NEW
import tachiyomi.domain.library.service.LibraryPreferences.Companion.MARK_DUPLICATE_EPISODE_SEEN_EXISTING
import tachiyomi.domain.library.service.LibraryPreferences.Companion.MARK_DUPLICATE_EPISODE_SEEN_NEW

/**
 * 1:1 Android `SettingsLibraryScreen` on `PreferenceScreen`.
 * All 5 Android groups match exact order and control types; `pref_category_display` is retained
 * at the bottom as a desktop-only convenience group mirroring the in-library Display sheet.
 */
@Composable
internal fun LibrarySettingsPane(
    appState: DesktopAppState,
    settings: AppSettings,
    highlightedKey: String?,
) {
    val dbVersion by appState.sqlDelight.changes.collectAsState()
    val libraryPreferences = remember(appState) { appState.appGraph.resolve<LibraryPreferences>() }
    val animeCategories = remember(dbVersion) { appState.sqlDelight.getCategories(MediaType.ANIME) }
    val mangaCategories = remember(dbVersion) { appState.sqlDelight.getCategories(MediaType.MANGA) }
    val userAnimeCategoriesCount = remember(animeCategories) { animeCategories.count { it.id != 0L } }
    val userMangaCategoriesCount = remember(mangaCategories) { mangaCategories.count { it.id != 0L } }

    val categorizedDisplayEnabled by libraryPreferences.categorizedDisplaySettings.changes().collectAsState(
        initial = libraryPreferences.categorizedDisplaySettings.get(),
    )
    val hideHiddenCategoriesEnabled by libraryPreferences.hideHiddenCategoriesSettings.changes().collectAsState(
        initial = libraryPreferences.hideHiddenCategoriesSettings.get(),
    )
    val deviceRestrictions by libraryPreferences.autoUpdateDeviceRestrictions.changes().collectAsState(
        initial = libraryPreferences.autoUpdateDeviceRestrictions.get(),
    )
    val groupAnimeUpdates by libraryPreferences.groupAnimeLibraryUpdateType.changes().collectAsState(
        initial = libraryPreferences.groupAnimeLibraryUpdateType.get(),
    )
    val groupMangaUpdates by libraryPreferences.groupMangaLibraryUpdateType.changes().collectAsState(
        initial = libraryPreferences.groupMangaLibraryUpdateType.get(),
    )
    val dupChapterRead by libraryPreferences.markDuplicateReadChapterAsRead.changes().collectAsState(
        initial = libraryPreferences.markDuplicateReadChapterAsRead.get(),
    )
    val dupEpisodeSeen by libraryPreferences.markDuplicateSeenEpisodeAsSeen.changes().collectAsState(
        initial = libraryPreferences.markDuplicateSeenEpisodeAsSeen.get(),
    )

    val smartUpdateSelections = remember(
        settings.libraryUpdateSkipWithUnread,
        settings.libraryUpdateSkipNotStarted,
        settings.libraryUpdateSkipCompleted,
        settings.libraryUpdateSkipOutsideInterval,
    ) {
        buildSet {
            if (settings.libraryUpdateSkipWithUnread) add(ENTRY_HAS_UNVIEWED)
            if (settings.libraryUpdateSkipNotStarted) add(ENTRY_NON_VIEWED)
            if (settings.libraryUpdateSkipCompleted) add(ENTRY_NON_COMPLETED)
            if (settings.libraryUpdateSkipOutsideInterval) add(ENTRY_OUTSIDE_RELEASE_PERIOD)
        }
    }

    val alwaysAskLabel = stringRes("default_category_summary", "Always ask")
    val defaultLabel = stringRes("label_default", "Default")
    var updateCategoriesDialogTab by remember { mutableStateOf<Int?>(null) }

    val displayModeEntries = LibraryDisplayMode.entries.associateWith { it.localizedLabel() }
    val groupModeEntries = LibraryGroupMode.entries.associateWith { it.localizedLabel() }
    val swipeEntries = SwipeAction.entries.associateWith { it.localizedLabel() }
    val bannerStyleEntries = LibraryProgressBannerStyle.entries.associateWith { it.localizedLabel() }
    val intervalEntries = mapOf(
        0 to stringRes("update_never", "Manual"),
        12 to stringRes("update_12hour", "Every 12 hours"),
        24 to stringRes("update_24hour", "Daily"),
        48 to stringRes("update_48hour", "Every 2 days"),
        72 to stringRes("update_72hour", "Every 3 days"),
        168 to stringRes("update_weekly", "Weekly"),
    )
    val animeCatEntries = buildMap {
        put(-1L, alwaysAskLabel)
        put(0L, defaultLabel)
        animeCategories.forEach { put(it.id, it.name) }
    }
    val mangaCatEntries = buildMap {
        put(-1L, alwaysAskLabel)
        put(0L, defaultLabel)
        mangaCategories.forEach { put(it.id, it.name) }
    }
    val animeIdSet = remember(animeCategories) { animeCategories.mapTo(hashSetOf()) { it.id } }
    val mangaIdSet = remember(mangaCategories) { mangaCategories.mapTo(hashSetOf()) { it.id } }
    val animeCategoriesSummary = formatCategoryFilterSummary(
        included = settings.libraryUpdateIncludedCategories.filterTo(linkedSetOf()) { it in animeIdSet },
        excluded = settings.libraryUpdateExcludedCategories.filterTo(linkedSetOf()) { it in animeIdSet },
        allLabel = stringRes("label_all", "All"),
        includeLabel = stringRes("include", "Include"),
        excludeLabel = stringRes("exclude", "Exclude"),
    )
    val mangaCategoriesSummary = formatCategoryFilterSummary(
        included = settings.libraryUpdateIncludedCategories.filterTo(linkedSetOf()) { it in mangaIdSet },
        excluded = settings.libraryUpdateExcludedCategories.filterTo(linkedSetOf()) { it in mangaIdSet },
        allLabel = stringRes("label_all", "All"),
        includeLabel = stringRes("include", "Include"),
        excludeLabel = stringRes("exclude", "Exclude"),
    )
    val autoLabel = stringRes("automatic_background", "Auto")
    val groupUpdatesGlobalLabel = stringRes("library_group_updates_global", "Use global setting")
    val groupUpdatesButUngroupedLabel = stringRes(
        "library_group_updates_all_but_ungrouped",
        "All except ungrouped",
    )
    val groupUpdatesAllLabel = stringRes("library_group_updates_all", "All")

    val items = listOf(
        // 1. general_categories
        Preference.PreferenceGroup(
            title = stringRes("general_categories", "Categories"),
            preferenceItems = listOf(
                Preference.PreferenceItem.TextPreference(
                    title = stringRes("action_edit_anime_categories", "Edit anime categories"),
                    subtitle = pluralRes("num_categories", userAnimeCategoriesCount, userAnimeCategoriesCount),
                    onClick = { appState.push(DesktopRoute.CategoriesManager) },
                ),
                Preference.PreferenceItem.ListPreference(
                    value = settings.defaultAnimeCategoryId,
                    entries = animeCatEntries,
                    title = stringRes("default_anime_category", "Default anime category"),
                    onValueChanged = { id ->
                        appState.settingsStore.update {
                            it.copy(appExtra = it.appExtra.copy(defaultAnimeCategoryId = id))
                        }
                        true
                    },
                ),
                Preference.PreferenceItem.TextPreference(
                    title = stringRes("action_edit_manga_categories", "Edit manga categories"),
                    subtitle = pluralRes("num_categories", userMangaCategoriesCount, userMangaCategoriesCount),
                    onClick = { appState.push(DesktopRoute.CategoriesManager) },
                ),
                Preference.PreferenceItem.ListPreference(
                    value = settings.defaultMangaCategoryId,
                    entries = mangaCatEntries,
                    title = stringRes("default_manga_category", "Default manga category"),
                    onValueChanged = { id ->
                        appState.settingsStore.update {
                            it.copy(appExtra = it.appExtra.copy(defaultMangaCategoryId = id))
                        }
                        true
                    },
                ),
                rememberSwitchPref(
                    key = "categorized_display_settings",
                    checked = categorizedDisplayEnabled,
                    title = stringRes("categorized_display_settings", "Per-category settings for sort & display"),
                    onSet = { enabled ->
                        libraryPreferences.categorizedDisplaySettings.set(enabled)
                        if (!enabled) {
                            appState.settingsStore.update { it.copy(categorizedDisplaySettings = emptyMap()) }
                        }
                    },
                ),
                rememberSwitchPref(
                    key = "pref_category_hide_hidden",
                    checked = hideHiddenCategoriesEnabled,
                    title = stringRes("pref_category_hide_hidden", "Hide hidden categories"),
                    onSet = { enabled ->
                        libraryPreferences.hideHiddenCategoriesSettings.set(enabled)
                    },
                ),
                rememberSwitchPref(
                    key = "pref_secret_categories_require_auth",
                    checked = settings.secretCategoriesRequireAuth,
                    title = stringRes(
                        "pref_secret_categories_require_auth",
                        "Unlock secret categories with screen lock",
                    ),
                    subtitle = stringRes(
                        "pref_secret_categories_require_auth_summary",
                        "Require unlocking to view hidden categories",
                    ),
                    onSet = { v ->
                        libraryPreferences.secretCategoriesRequireAuth.set(v)
                        appState.settingsStore.update {
                            it.copy(libraryExtra = it.libraryExtra.copy(secretCategoriesRequireAuth = v))
                        }
                    },
                ),
                Preference.PreferenceItem.InfoPreference(
                    title = stringRes(
                        "secret_categories_info",
                        "Secret categories remain hidden from the main library until unlocked.",
                    ),
                ),
            ),
        ),
        // 2. pref_category_library_update
        Preference.PreferenceGroup(
            title = stringRes("pref_category_library_update", "Global update"),
            preferenceItems = listOf(
                Preference.PreferenceItem.ListPreference(
                    value = settings.libraryUpdateIntervalHours,
                    entries = intervalEntries,
                    title = stringRes("pref_library_update_interval", "Automatic updates"),
                    onValueChanged = { h ->
                        appState.settingsStore.update {
                            it.copy(libraryExtra = it.libraryExtra.copy(libraryUpdateIntervalHours = h))
                        }
                        true
                    },
                ),
                Preference.PreferenceItem.MultiSelectListPreference(
                    values = deviceRestrictions,
                    entries = mapOf(
                        DEVICE_ONLY_ON_WIFI to stringRes("connected_to_wifi", "On Wi-Fi"),
                        DEVICE_NETWORK_NOT_METERED to stringRes("network_not_metered", "Unmetered network"),
                        DEVICE_CHARGING to stringRes("charging", "When charging"),
                    ),
                    title = stringRes("pref_library_update_restriction", "Automatic update restrictions"),
                    subtitle = stringRes("restrictions", "Restrictions"),
                    enabled = settings.libraryUpdateIntervalHours > 0,
                    onValueChanged = { selected ->
                        libraryPreferences.autoUpdateDeviceRestrictions.set(selected)
                        true
                    },
                ),
                Preference.PreferenceItem.TextPreference(
                    title = stringRes("anime_categories", "Anime categories"),
                    subtitle = animeCategoriesSummary,
                    onClick = { updateCategoriesDialogTab = 0 },
                ),
                Preference.PreferenceItem.TextPreference(
                    title = stringRes("manga_categories", "Manga categories"),
                    subtitle = mangaCategoriesSummary,
                    onClick = { updateCategoriesDialogTab = 1 },
                ),
                Preference.PreferenceItem.ListPreference(
                    value = groupAnimeUpdates,
                    entries = mapOf(
                        AnimeGroupLibraryMode.GLOBAL to groupUpdatesGlobalLabel,
                        AnimeGroupLibraryMode.ALL_BUT_UNGROUPED to groupUpdatesButUngroupedLabel,
                        AnimeGroupLibraryMode.ALL to groupUpdatesAllLabel,
                    ),
                    title = stringRes("anime_library_group_updates", "Anime dynamic category updates"),
                    onValueChanged = { mode ->
                        libraryPreferences.groupAnimeLibraryUpdateType.set(mode)
                        appState.settingsStore.update {
                            it.copy(
                                libraryExtra = it.libraryExtra.copy(
                                    animeLibraryGroupUpdates = mode != AnimeGroupLibraryMode.GLOBAL,
                                ),
                            )
                        }
                        true
                    },
                ),
                Preference.PreferenceItem.ListPreference(
                    value = groupMangaUpdates,
                    entries = mapOf(
                        MangaGroupLibraryMode.GLOBAL to groupUpdatesGlobalLabel,
                        MangaGroupLibraryMode.ALL_BUT_UNGROUPED to groupUpdatesButUngroupedLabel,
                        MangaGroupLibraryMode.ALL to groupUpdatesAllLabel,
                    ),
                    title = stringRes("manga_library_group_updates", "Manga dynamic category updates"),
                    onValueChanged = { mode ->
                        libraryPreferences.groupMangaLibraryUpdateType.set(mode)
                        appState.settingsStore.update {
                            it.copy(
                                libraryExtra = it.libraryExtra.copy(
                                    mangaLibraryGroupUpdates = mode != MangaGroupLibraryMode.GLOBAL,
                                ),
                            )
                        }
                        true
                    },
                ),
                rememberSwitchPref(
                    key = "pref_library_update_refresh_metadata",
                    checked = settings.libraryAutoRefreshMetadata,
                    title = stringRes("pref_library_update_refresh_metadata", "Automatically refresh metadata"),
                    subtitle = stringRes(
                        "pref_library_update_refresh_metadata_summary",
                        "Check for new cover and details when updating library",
                    ),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(libraryExtra = it.libraryExtra.copy(libraryAutoRefreshMetadata = v))
                        }
                    },
                ),
                Preference.PreferenceItem.MultiSelectListPreference(
                    values = smartUpdateSelections,
                    entries = mapOf(
                        ENTRY_HAS_UNVIEWED to stringRes(
                            "pref_update_only_completely_read",
                            "Skip entries with unread chapters / unseen episodes",
                        ),
                        ENTRY_NON_VIEWED to stringRes(
                            "pref_update_only_started",
                            "Skip entries that haven't been started",
                        ),
                        ENTRY_NON_COMPLETED to stringRes(
                            "pref_update_only_non_completed",
                            "Skip entries with \"Completed\" status",
                        ),
                        ENTRY_OUTSIDE_RELEASE_PERIOD to stringRes(
                            "pref_update_only_in_release_period",
                            "Skip entries outside expected release period",
                        ),
                    ),
                    title = stringRes("pref_library_update_smart_update", "Smart update"),
                    onValueChanged = { selected ->
                        libraryPreferences.autoUpdateMangaRestrictions.set(selected)
                        appState.settingsStore.update {
                            it.copy(
                                libraryExtra = it.libraryExtra.copy(
                                    libraryUpdateSkipWithUnread = ENTRY_HAS_UNVIEWED in selected,
                                    libraryUpdateSkipNotStarted = ENTRY_NON_VIEWED in selected,
                                    libraryUpdateSkipCompleted = ENTRY_NON_COMPLETED in selected,
                                    libraryUpdateSkipOutsideInterval = ENTRY_OUTSIDE_RELEASE_PERIOD in selected,
                                ),
                            )
                        }
                        true
                    },
                ),
                rememberSwitchPref(
                    key = "pref_use_tracker_airing_time",
                    checked = settings.libraryUpdateSmartAiring,
                    title = stringRes("pref_use_tracker_airing_time", "Use tracker airing time"),
                    subtitle = stringRes(
                        "pref_use_tracker_airing_time_summary",
                        "Use tracker's next episode airing time to schedule updates",
                    ),
                    enabled = ENTRY_OUTSIDE_RELEASE_PERIOD in smartUpdateSelections,
                    onSet = { v ->
                        libraryPreferences.useTrackerAiringTime.set(v)
                        appState.settingsStore.update {
                            it.copy(libraryExtra = it.libraryExtra.copy(libraryUpdateSmartAiring = v))
                        }
                    },
                ),
                rememberSwitchPref(
                    key = "pref_manual_update_ignores_release_period",
                    checked = settings.manualUpdateIgnoresReleasePeriod,
                    title = stringRes("pref_manual_update_ignores_release_period", "Check every entry manually"),
                    subtitle = stringRes(
                        "pref_manual_update_ignores_release_period_summary",
                        "Manual updates ignore smart release predictions",
                    ),
                    enabled = ENTRY_OUTSIDE_RELEASE_PERIOD in smartUpdateSelections,
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(libraryExtra = it.libraryExtra.copy(manualUpdateIgnoresReleasePeriod = v))
                        }
                    },
                ),
                rememberSwitchPref(
                    key = "pref_notify_skipped_updates",
                    checked = settings.notifySkippedUpdates,
                    title = stringRes("pref_notify_skipped_updates", "Notify skipped entries"),
                    subtitle = stringRes(
                        "pref_notify_skipped_updates_summary",
                        "Show a notification summary of skipped entries",
                    ),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(libraryExtra = it.libraryExtra.copy(notifySkippedUpdates = v))
                        }
                    },
                ),
                rememberSwitchPref(
                    key = "pref_library_update_show_tab_badge",
                    checked = settings.libraryUpdateShowTabBadge,
                    title = stringRes("pref_library_update_show_tab_badge", "Show update count badge on tab"),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(libraryExtra = it.libraryExtra.copy(libraryUpdateShowTabBadge = v))
                        }
                    },
                ),
                rememberSwitchPref(
                    key = "pref_library_progress_banner",
                    checked = settings.libraryProgressBanner,
                    title = stringRes("pref_library_progress_banner", "Show progress banner"),
                    subtitle = stringRes(
                        "pref_library_progress_banner_summary",
                        "Display update progress inside the library view",
                    ),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(libraryExtra = it.libraryExtra.copy(libraryProgressBanner = v))
                        }
                    },
                ),
                Preference.PreferenceItem.ListPreference(
                    value = settings.libraryProgressBannerStyle,
                    entries = bannerStyleEntries,
                    title = stringRes("pref_library_progress_banner_style", "Progress banner style"),
                    enabled = settings.libraryProgressBanner,
                    onValueChanged = { st ->
                        appState.settingsStore.update {
                            it.copy(libraryExtra = it.libraryExtra.copy(libraryProgressBannerStyle = st))
                        }
                        true
                    },
                ),
            ),
        ),
        // 3. pref_library_season
        Preference.PreferenceGroup(
            title = stringRes("pref_library_season", "Season"),
            preferenceItems = listOf(
                rememberSwitchPref(
                    key = "pref_update_seasons_refresh",
                    checked = settings.updateSeasonsOnRefresh,
                    title = stringRes("pref_update_seasons_refresh", "Update seasons on refresh"),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(libraryExtra = it.libraryExtra.copy(updateSeasonsOnRefresh = v))
                        }
                    },
                ),
                rememberSwitchPref(
                    key = "pref_update_seasons_update",
                    checked = settings.updateSeasonsOnUpdate,
                    title = stringRes("pref_update_seasons_update", "Update seasons on library update"),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(libraryExtra = it.libraryExtra.copy(updateSeasonsOnUpdate = v))
                        }
                    },
                ),
            ),
        ),
        // 4. pref_behavior_episode (Android order: Anime behavior before Manga behavior)
        Preference.PreferenceGroup(
            title = stringRes("pref_behavior_episode", "Episode behavior"),
            preferenceItems = listOf(
                Preference.PreferenceItem.ListPreference(
                    value = settings.episodeSwipeStart,
                    entries = swipeEntries,
                    title = stringRes("pref_episode_swipe_start", "Episode swipe left"),
                    onValueChanged = { act ->
                        appState.settingsStore.update {
                            it.copy(libraryExtra = it.libraryExtra.copy(episodeSwipeStart = act))
                        }
                        true
                    },
                ),
                Preference.PreferenceItem.ListPreference(
                    value = settings.episodeSwipeEnd,
                    entries = swipeEntries,
                    title = stringRes("pref_episode_swipe_end", "Episode swipe right"),
                    onValueChanged = { act ->
                        appState.settingsStore.update {
                            it.copy(libraryExtra = it.libraryExtra.copy(episodeSwipeEnd = act))
                        }
                        true
                    },
                ),
                Preference.PreferenceItem.MultiSelectListPreference(
                    values = dupEpisodeSeen,
                    entries = mapOf(
                        MARK_DUPLICATE_EPISODE_SEEN_EXISTING to stringRes(
                            "pref_mark_duplicate_seen_episode_seen_existing",
                            "Mark existing duplicate episodes as seen",
                        ),
                        MARK_DUPLICATE_EPISODE_SEEN_NEW to stringRes(
                            "pref_mark_duplicate_seen_episode_seen_new",
                            "Mark newly fetched duplicate episodes as seen",
                        ),
                    ),
                    title = stringRes("pref_mark_duplicate_seen_episode_seen", "Mark duplicate seen episode as seen"),
                    onValueChanged = { selected ->
                        libraryPreferences.markDuplicateSeenEpisodeAsSeen.set(selected)
                        appState.settingsStore.update {
                            it.copy(
                                libraryExtra = it.libraryExtra.copy(
                                    markDuplicateSeenEpisodeSeen = selected.isNotEmpty(),
                                ),
                            )
                        }
                        true
                    },
                ),
            ),
        ),
        // 5. pref_behavior (Manga behavior)
        Preference.PreferenceGroup(
            title = stringRes("pref_behavior", "Behavior"),
            preferenceItems = listOf(
                Preference.PreferenceItem.ListPreference(
                    value = settings.chapterSwipeStart,
                    entries = swipeEntries,
                    title = stringRes("pref_chapter_swipe_start", "Chapter swipe left"),
                    onValueChanged = { act ->
                        appState.settingsStore.update {
                            it.copy(libraryExtra = it.libraryExtra.copy(chapterSwipeStart = act))
                        }
                        true
                    },
                ),
                Preference.PreferenceItem.ListPreference(
                    value = settings.chapterSwipeEnd,
                    entries = swipeEntries,
                    title = stringRes("pref_chapter_swipe_end", "Chapter swipe right"),
                    onValueChanged = { act ->
                        appState.settingsStore.update {
                            it.copy(libraryExtra = it.libraryExtra.copy(chapterSwipeEnd = act))
                        }
                        true
                    },
                ),
                Preference.PreferenceItem.MultiSelectListPreference(
                    values = dupChapterRead,
                    entries = mapOf(
                        MARK_DUPLICATE_CHAPTER_READ_EXISTING to stringRes(
                            "pref_mark_duplicate_read_chapter_read_existing",
                            "Mark existing duplicate chapters as read",
                        ),
                        MARK_DUPLICATE_CHAPTER_READ_NEW to stringRes(
                            "pref_mark_duplicate_read_chapter_read_new",
                            "Mark newly fetched duplicate chapters as read",
                        ),
                    ),
                    title = stringRes("pref_mark_duplicate_read_chapter_read", "Mark duplicate read chapter as read"),
                    onValueChanged = { selected ->
                        libraryPreferences.markDuplicateReadChapterAsRead.set(selected)
                        appState.settingsStore.update {
                            it.copy(
                                libraryExtra = it.libraryExtra.copy(
                                    markDuplicateReadChapterRead = selected.isNotEmpty(),
                                ),
                            )
                        }
                        true
                    },
                ),
                rememberSwitchPref(
                    key = "pref_hide_missing_chapter_indicators",
                    checked = settings.hideMissingChapterIndicators,
                    title = stringRes("pref_hide_missing_chapter_indicators", "Hide missing chapter indicators"),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(libraryExtra = it.libraryExtra.copy(hideMissingChapterIndicators = v))
                        }
                    },
                ),
            ),
        ),
        // Desktop-only convenience section (on Android these live inside the in-library Display sheet)
        Preference.PreferenceGroup(
            title = stringRes("pref_category_display", "Display"),
            preferenceItems = listOf(
                Preference.PreferenceItem.ListPreference(
                    value = settings.libraryDisplayMode,
                    entries = displayModeEntries,
                    title = stringRes("action_display_mode", "Display mode"),
                    onValueChanged = { mode ->
                        appState.settingsStore.update { it.copy(libraryDisplayMode = mode) }
                        true
                    },
                ),
                Preference.PreferenceItem.ListPreference(
                    value = settings.libraryGroupMode,
                    entries = groupModeEntries,
                    title = stringRes("desktop_group_by", "Group by"),
                    onValueChanged = { mode ->
                        appState.settingsStore.update { it.copy(libraryGroupMode = mode) }
                        true
                    },
                ),
                Preference.PreferenceItem.SliderPreference(
                    value = settings.libraryColumns,
                    valueRange = 0..10,
                    steps = 9,
                    title = stringRes("pref_library_columns", "Items per row"),
                    subtitle = if (settings.libraryColumns == 0) autoLabel else settings.libraryColumns.toString(),
                    onValueChanged = { v ->
                        appState.settingsStore.update { it.copy(libraryColumns = v) }
                        true
                    },
                ),
                rememberSwitchPref(
                    key = "show_unread_badge",
                    checked = settings.showUnreadBadge,
                    title = stringRes("action_filter_unread", "Unread / unseen badge"),
                    onSet = { v -> appState.settingsStore.update { it.copy(showUnreadBadge = v) } },
                ),
                rememberSwitchPref(
                    key = "show_downloaded_badge",
                    checked = settings.showDownloadedBadge,
                    title = stringRes("action_display_download_badge", "Downloaded badge"),
                    onSet = { v -> appState.settingsStore.update { it.copy(showDownloadedBadge = v) } },
                ),
                rememberSwitchPref(
                    key = "show_local_badge",
                    checked = settings.showLocalBadge,
                    title = stringRes("label_local", "Local source badge"),
                    onSet = { v -> appState.settingsStore.update { it.copy(showLocalBadge = v) } },
                ),
                rememberSwitchPref(
                    key = "show_lang_badge",
                    checked = settings.showLangBadge,
                    title = stringRes("action_display_language_badge", "Language badge"),
                    onSet = { v -> appState.settingsStore.update { it.copy(showLangBadge = v) } },
                ),
                rememberSwitchPref(
                    key = "show_continue_button",
                    checked = settings.showContinueButton,
                    title = stringRes("desktop_resume", "Continue watching/reading button"),
                    onSet = { v -> appState.settingsStore.update { it.copy(showContinueButton = v) } },
                ),
                rememberSwitchPref(
                    key = "show_category_tabs",
                    checked = settings.showCategoryTabs,
                    title = stringRes("categories", "Show category tabs"),
                    onSet = { v -> appState.settingsStore.update { it.copy(showCategoryTabs = v) } },
                ),
                rememberSwitchPref(
                    key = "show_category_counts",
                    checked = settings.showCategoryCounts,
                    title = stringRes("action_sort_count", "Show number of items in categories"),
                    onSet = { v -> appState.settingsStore.update { it.copy(showCategoryCounts = v) } },
                ),
            ),
        ),
    )

    PreferenceScreen(items = items)

    updateCategoriesDialogTab?.let { initialTab ->
        CategoryIncludeExcludeDialog(
            title = if (initialTab == 0) {
                stringRes("anime_categories", "Anime categories")
            } else {
                stringRes("manga_categories", "Manga categories")
            },
            animeCategories = animeCategories,
            mangaCategories = mangaCategories,
            included = settings.libraryUpdateIncludedCategories,
            excluded = settings.libraryUpdateExcludedCategories,
            initialTab = initialTab,
            lockMediaType = true,
            onSave = { inc, exc ->
                appState.settingsStore.update {
                    it.copy(
                        libraryUpdateIncludedCategories = inc,
                        libraryExtra = it.libraryExtra.copy(libraryUpdateExcludedCategories = exc),
                    )
                }
                updateCategoriesDialogTab = null
            },
            onDismiss = { updateCategoriesDialogTab = null },
        )
    }
}

internal fun formatCategoryFilterSummary(
    included: Set<Long>,
    excluded: Set<Long>,
    allLabel: String,
    includeLabel: String,
    excludeLabel: String,
): String {
    if (included.isEmpty() && excluded.isEmpty()) return allLabel
    val parts = buildList {
        if (included.isNotEmpty()) add("$includeLabel: ${included.size}")
        if (excluded.isNotEmpty()) add("$excludeLabel: ${excluded.size}")
    }
    return parts.joinToString("  •  ")
}

@Composable
internal fun CategoryIncludeExcludeDialog(
    title: String,
    animeCategories: List<CategoryItem>,
    mangaCategories: List<CategoryItem>,
    included: Set<Long>,
    excluded: Set<Long>,
    onSave: (Set<Long>, Set<Long>) -> Unit,
    onDismiss: () -> Unit,
    initialTab: Int = 0,
    lockMediaType: Boolean = false,
) {
    var tabIndex by remember(initialTab) { mutableIntStateOf(initialTab) }
    var incSet by remember(included) { mutableStateOf(included) }
    var excSet by remember(excluded) { mutableStateOf(excluded) }
    val shownCategories = if (tabIndex == 0) animeCategories else mangaCategories

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (!lockMediaType) {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = tabIndex == 0,
                            onClick = { tabIndex = 0 },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        ) { Text(stringRes("label_anime", "Anime")) }
                        SegmentedButton(
                            selected = tabIndex == 1,
                            onClick = { tabIndex = 1 },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        ) { Text(stringRes("label_manga", "Manga")) }
                    }
                }
                Text(
                    text = "${stringRes("include", "Include")} (✓)  •  ${stringRes("exclude", "Exclude")} (–)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (shownCategories.isEmpty()) {
                    Text(
                        text = stringRes("information_empty_category", "No categories"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    ) {
                        shownCategories.forEach { cat ->
                            val state = when (cat.id) {
                                in incSet -> ToggleableState.On
                                in excSet -> ToggleableState.Indeterminate
                                else -> ToggleableState.Off
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        when (state) {
                                            ToggleableState.Off -> {
                                                incSet = incSet + cat.id
                                                excSet = excSet - cat.id
                                            }

                                            ToggleableState.On -> {
                                                incSet = incSet - cat.id
                                                excSet = excSet + cat.id
                                            }

                                            ToggleableState.Indeterminate -> {
                                                incSet = incSet - cat.id
                                                excSet = excSet - cat.id
                                            }
                                        }
                                    }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                TriStateCheckbox(state = state, onClick = null)
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = cat.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = {
                    incSet = emptySet()
                    excSet = emptySet()
                }) { Text(stringRes("action_reset", "Reset")) }
                TextButton(onClick = onDismiss) { Text(stringRes("action_cancel", "Cancel")) }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(incSet, excSet) }) {
                Text(stringRes("action_save", "Save"))
            }
        },
    )
}
