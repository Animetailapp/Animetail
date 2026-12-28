package eu.kanade.presentation.more.settings.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.ui.DesktopAppState
import com.animetail.desktop.ui.DesktopRoute
import eu.kanade.presentation.more.settings.Preference
import eu.kanade.presentation.more.settings.PreferenceScreen
import eu.kanade.presentation.more.settings.screen.player.rememberSwitchPref

/**
 * 1:1 Android `SettingsBrowseScreen` on `PreferenceScreen`.
 */
@Composable
internal fun BrowseSettingsPane(
    appState: DesktopAppState,
    settings: AppSettings,
    highlightedKey: String?,
) {
    val dbVersion by appState.db.changes.collectAsState()
    val animeReposCount = remember(dbVersion) {
        appState.db.getExtensionRepos(MediaType.ANIME).size
    }
    val mangaReposCount = remember(dbVersion) {
        appState.db.getExtensionRepos(MediaType.MANGA).size
    }

    val contentWarningEntries = mapOf(
        "SAFE" to stringRes("ext_content_warning_safe", "Safe"),
        "MIXED" to stringRes("ext_content_warning_mixed", "Mixed"),
        "NSFW" to stringRes("ext_content_warning_nsfw", "18+"),
    )
    val noneLabel = stringRes("none", "None")

    val items = listOf(
        Preference.PreferenceGroup(
            title = stringRes("label_sources", "Sources"),
            preferenceItems = listOf(
                rememberSwitchPref(
                    key = "pref_source_related_animes",
                    checked = settings.sourceRelatedAnimes,
                    title = stringRes("pref_source_related_animes", "Suggestions"),
                    subtitle = stringRes(
                        "pref_source_related_animes_summary",
                        "Show related entries on detail screens",
                    ),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(libraryExtra = it.libraryExtra.copy(sourceRelatedAnimes = v))
                        }
                    },
                ),
                rememberSwitchPref(
                    key = "pref_source_relations",
                    checked = settings.sourceRelations,
                    title = stringRes("pref_source_relations", "Relations"),
                    subtitle = stringRes(
                        "pref_source_relations_summary",
                        "Show related works from trackers",
                    ),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(libraryExtra = it.libraryExtra.copy(sourceRelations = v))
                        }
                    },
                ),
                rememberSwitchPref(
                    key = "pref_source_recommendations",
                    checked = settings.sourceRecommendations,
                    title = stringRes("pref_source_recommendations", "Recommendations"),
                    subtitle = stringRes(
                        "pref_source_recommendations_summary",
                        "Show recommended works from trackers",
                    ),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(libraryExtra = it.libraryExtra.copy(sourceRecommendations = v))
                        }
                    },
                ),
                rememberSwitchPref(
                    key = "pref_source_navigation",
                    checked = settings.sourceNavigation,
                    title = stringRes("pref_source_navigation", "Use new source navigation"),
                    subtitle = stringRes(
                        "pref_source_navigation_summery",
                        "Replaces the latest button with a unified source view",
                    ),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(libraryExtra = it.libraryExtra.copy(sourceNavigation = v))
                        }
                    },
                ),
            ),
        ),
        Preference.PreferenceGroup(
            title = stringRes("feed", "Feed"),
            preferenceItems = listOf(
                rememberSwitchPref(
                    key = "pref_hide_feed",
                    checked = settings.hideFeed,
                    title = stringRes("pref_hide_feed", "Hide Feed tab"),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(libraryExtra = it.libraryExtra.copy(hideFeed = v))
                        }
                    },
                ),
                Preference.PreferenceItem.ListPreference(
                    value = settings.feedPosition,
                    entries = mapOf(
                        "TOP" to stringRes("action_move_up", "First"),
                        "END" to stringRes("action_move_down", "Last"),
                    ),
                    title = stringRes("pref_feed_position", "Feed tab position"),
                    subtitle = stringRes("pref_feed_position_summery", "Position of the Feed tab in Browse"),
                    enabled = !settings.hideFeed,
                    onValueChanged = { pos ->
                        appState.settingsStore.update {
                            it.copy(libraryExtra = it.libraryExtra.copy(feedPosition = pos))
                        }
                        true
                    },
                ),
                rememberSwitchPref(
                    key = "pref_hide_in_library_items",
                    checked = settings.hideInLibraryItems,
                    title = stringRes("pref_hide_in_library_items", "Hide entries already in library"),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(libraryExtra = it.libraryExtra.copy(hideInLibraryItems = v))
                        }
                    },
                ),
            ),
        ),
        Preference.PreferenceGroup(
            title = stringRes("label_sources", "Sources"),
            preferenceItems = listOf(
                rememberSwitchPref(
                    key = "pref_hide_in_anime_library_items",
                    checked = settings.hideInAnimeLibraryItems,
                    title = stringRes("pref_hide_in_anime_library_items", "Hide anime already in library"),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(libraryExtra = it.libraryExtra.copy(hideInAnimeLibraryItems = v))
                        }
                    },
                ),
                rememberSwitchPref(
                    key = "pref_hide_in_manga_library_items",
                    checked = settings.hideInMangaLibraryItems,
                    title = stringRes("pref_hide_in_manga_library_items", "Hide manga already in library"),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(libraryExtra = it.libraryExtra.copy(hideInMangaLibraryItems = v))
                        }
                    },
                ),
                Preference.PreferenceItem.TextPreference(
                    title = stringRes("label_anime_extension_repos", "Anime extension repos"),
                    subtitle = "$animeReposCount",
                    onClick = { appState.push(DesktopRoute.ExtensionStores) },
                ),
                Preference.PreferenceItem.TextPreference(
                    title = stringRes("label_manga_extension_repos", "Manga extension repos"),
                    subtitle = "$mangaReposCount",
                    onClick = { appState.push(DesktopRoute.ExtensionStores) },
                ),
            ),
        ),
        Preference.PreferenceGroup(
            title = stringRes("pref_category_extensions", "Extensions"),
            preferenceItems = listOf(
                Preference.PreferenceItem.MultiSelectListPreference(
                    values = settings.allowedContentWarnings,
                    entries = contentWarningEntries,
                    title = stringRes("pref_allowed_content_warnings", "Allowed content warnings"),
                    subtitle = settings.allowedContentWarnings
                        .mapNotNull { contentWarningEntries[it] }
                        .joinToString()
                        .ifBlank { noneLabel },
                    onValueChanged = { next ->
                        appState.settingsStore.update {
                            it.copy(
                                showNsfwExtensions = "NSFW" in next,
                                libraryExtra = it.libraryExtra.copy(allowedContentWarnings = next),
                            )
                        }
                        true
                    },
                ),
                rememberSwitchPref(
                    key = "pref_apply_content_warnings_to_installed",
                    checked = settings.applyContentWarningsToInstalled,
                    title = stringRes(
                        "pref_apply_content_warnings_to_installed",
                        "Apply content warnings to installed extensions",
                    ),
                    subtitle = stringRes(
                        "pref_apply_content_warnings_to_installed_summary",
                        "Hide installed extensions outside allowed warnings",
                    ),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(libraryExtra = it.libraryExtra.copy(applyContentWarningsToInstalled = v))
                        }
                    },
                ),
                Preference.PreferenceItem.InfoPreference(
                    stringRes(
                        "content_warnings_info",
                        "This setting applies to extension stores and sources that support content warning tags.",
                    ),
                ),
            ),
        ),
    )

    PreferenceScreen(items = items)
}
