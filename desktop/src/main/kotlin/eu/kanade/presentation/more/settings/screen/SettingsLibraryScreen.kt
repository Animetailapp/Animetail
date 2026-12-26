package eu.kanade.presentation.more.settings.screen

import androidx.compose.animation.animateColorAsState
import mihon.icons.simpleicons.Discord
import mihon.icons.simpleicons.Github
import mihon.icons.simpleicons.SimpleIcons
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.Cookie
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.core.CastSendMode
import com.animetail.desktop.core.DataSaverMode
import com.animetail.desktop.core.DebandMode
import com.animetail.desktop.core.DecoderMode
import com.animetail.desktop.core.DesktopColorTheme
import com.animetail.desktop.core.DesktopThemeMode
import com.animetail.desktop.core.DiscordAccountProfile
import com.animetail.desktop.core.DohProviderOption
import com.animetail.desktop.core.LibraryDisplayMode
import com.animetail.desktop.core.LibraryGroupMode
import com.animetail.desktop.core.LibraryProgressBannerStyle
import com.animetail.desktop.core.PlayerAspectMode
import com.animetail.desktop.core.PlayerTapAction
import com.animetail.desktop.core.ReaderBackground
import com.animetail.desktop.core.ReaderMode
import com.animetail.desktop.core.ReaderScaleType
import com.animetail.desktop.core.SkipMode
import com.animetail.desktop.core.SwipeAction
import com.animetail.desktop.core.ThemeStyle
import com.animetail.desktop.core.TorrentProxyMode
import com.animetail.desktop.data.BackupManager
import com.animetail.desktop.data.BackupOptions
import com.animetail.desktop.data.BackupPreview
import com.animetail.desktop.data.CategoryItem
import com.animetail.desktop.data.CustomButtonItem
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.data.RestoreOptions
import com.animetail.desktop.download.DownloadStatus
import com.animetail.desktop.i18n.DesktopStrings
import com.animetail.desktop.i18n.LocalStrings
import com.animetail.desktop.i18n.LocaleManager
import com.animetail.desktop.i18n.rememberSupportedAppLanguages
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.network.LibraryCsvExporter
import com.animetail.desktop.network.testFlareSolverr
import com.animetail.desktop.player.LibMpvLoader
import com.animetail.desktop.player.MpvConfigEditorDialog
import com.animetail.desktop.player.MpvConfigManager
import com.animetail.desktop.player.TorrentServerConfig
import com.animetail.desktop.player.TorrentStreamService
import com.animetail.desktop.ui.AppUpdateRelease
import com.animetail.desktop.ui.DesktopAppState
import com.animetail.desktop.ui.DesktopRoute
import com.animetail.desktop.ui.components.DesktopVerticalScrollbar
import com.animetail.desktop.ui.components.EditTextPreferenceWidget
import com.animetail.desktop.ui.components.ListPreferenceWidget
import com.animetail.desktop.ui.components.LogoHeader
import com.animetail.desktop.ui.components.PreferenceGroupHeader
import com.animetail.desktop.ui.components.SliderPreferenceWidget
import com.animetail.desktop.ui.components.SwitchPreferenceWidget
import com.animetail.desktop.ui.components.TextPreferenceWidget
import com.animetail.desktop.ui.components.formatRelativeDateTime
import com.animetail.desktop.ui.components.openUrlInBrowser
import com.animetail.desktop.ui.components.pickDirectoryAsync
import com.animetail.desktop.ui.components.pickFileAsync
import com.animetail.desktop.ui.theme.palerSurface
import com.animetail.desktop.ui.theme.resolveColorScheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.io.File
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt


import eu.kanade.presentation.more.settings.screen.HighlightableSection
import eu.kanade.presentation.more.settings.screen.SettingsCategory
import eu.kanade.presentation.more.settings.screen.SettingsGroupBlock
import eu.kanade.presentation.more.settings.screen.formatBytes
import eu.kanade.presentation.more.settings.screen.buildSettingsSearchIndex
import eu.kanade.presentation.more.settings.screen.SettingsSearchEntry
import eu.kanade.presentation.more.settings.screen.AppearanceSettingsPane
import eu.kanade.presentation.more.settings.screen.appearance.AppLanguagePickerDialog
import eu.kanade.presentation.more.settings.screen.appearance.CustomThemeColorPickerDialog
import eu.kanade.presentation.more.settings.screen.LibrarySettingsPane
import eu.kanade.presentation.more.settings.screen.formatCategoryFilterSummary
import eu.kanade.presentation.more.settings.screen.CategoryIncludeExcludeDialog
import eu.kanade.presentation.more.settings.screen.player.PlayerSettingsPane
import eu.kanade.presentation.more.settings.screen.player.custombuttons.CustomButtonsManagerDialog
import eu.kanade.presentation.more.settings.screen.ReaderSettingsPane
import eu.kanade.presentation.more.settings.screen.DownloadsSettingsPane
import eu.kanade.presentation.more.settings.screen.TrackersSettingsPane
import eu.kanade.presentation.more.settings.screen.TrackerStatusRow
import eu.kanade.presentation.more.settings.screen.TokenTrackerSection
import eu.kanade.presentation.more.settings.screen.ConnectionsSettingsPane
import eu.kanade.presentation.more.settings.screen.BrowseSettingsPane
import eu.kanade.presentation.more.settings.screen.DataSettingsPane
import eu.kanade.presentation.more.settings.screen.BackupCheckRow
import eu.kanade.presentation.more.settings.screen.debug.BackupSchemaViewerDialog
import eu.kanade.presentation.more.settings.screen.SecuritySettingsPane
import eu.kanade.presentation.more.settings.screen.AdvancedSettingsPane
import eu.kanade.presentation.more.settings.screen.advanced.ClearDatabaseDialog
import eu.kanade.presentation.more.settings.screen.about.AboutSettingsPane
import eu.kanade.presentation.more.settings.screen.debug.buildDebugInfoText
import eu.kanade.presentation.more.settings.screen.debug.WorkerInfoDialog
import eu.kanade.presentation.more.settings.screen.debug.WorkerStatusCard

@Composable
internal fun LibrarySettingsPane(
    appState: DesktopAppState,
    settings: AppSettings,
    highlightedKey: String?,
) {
    val dbVersion by appState.db.changes.collectAsState()
    val animeCategories = remember(dbVersion) { appState.db.getCategories(MediaType.ANIME) }
    val mangaCategories = remember(dbVersion) { appState.db.getCategories(MediaType.MANGA) }
    val alwaysAskLabel = stringRes("default_category_summary", "Always ask")
    val defaultLabel = stringRes("label_default", "Default")
    var showUpdateCategoriesDialog by remember { mutableStateOf(false) }

    Column {
        PreferenceGroupHeader(stringRes("pref_category_display", "Display"))
        HighlightableSection("lib_display", highlightedKey) {
            Column {
                ListPreferenceWidget(
                    title = stringRes("action_display_mode", "Display mode"),
                    selectedValue = settings.libraryDisplayMode,
                    entries = LibraryDisplayMode.entries.map { it to it.localizedLabel() },
                    onValueSelected = { mode -> appState.settingsStore.update { it.copy(libraryDisplayMode = mode) } },
                )
                ListPreferenceWidget(
                    title = stringRes("desktop_group_by", "Group by"),
                    selectedValue = settings.libraryGroupMode,
                    entries = LibraryGroupMode.entries.map { it to it.localizedLabel() },
                    onValueSelected = { mode -> appState.settingsStore.update { it.copy(libraryGroupMode = mode) } },
                )
                SliderPreferenceWidget(
                    title = stringRes("pref_library_columns", "Items per row"),
                    value = settings.libraryColumns.toFloat(),
                    valueRange = 0f..10f,
                    steps = 9,
                    valueLabel = if (settings.libraryColumns == 0) {
                        stringRes("automatic_background", "Auto")
                    } else {
                        settings.libraryColumns.toString()
                    },
                    onValueChange = { v ->
                        appState.settingsStore.update { it.copy(libraryColumns = v.toInt()) }
                    },
                )
            }
        }
        HorizontalDivider()

        PreferenceGroupHeader(stringRes("categories", "Categories"))
        HighlightableSection("lib_categories", highlightedKey) {
            Column {
                ListPreferenceWidget(
                    title = stringRes("default_category", "Default category") +
                        " (${stringRes("label_anime", "Anime")})",
                    selectedValue = settings.defaultAnimeCategoryId,
                    entries = buildList {
                        add(-1L to alwaysAskLabel)
                        add(0L to defaultLabel)
                        animeCategories.forEach { add(it.id to it.name) }
                    },
                    onValueSelected = { id -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(defaultAnimeCategoryId = id)) } },
                )
                ListPreferenceWidget(
                    title = stringRes("default_category", "Default category") +
                        " (${stringRes("label_manga", "Manga")})",
                    selectedValue = settings.defaultMangaCategoryId,
                    entries = buildList {
                        add(-1L to alwaysAskLabel)
                        add(0L to defaultLabel)
                        mangaCategories.forEach { add(it.id to it.name) }
                    },
                    onValueSelected = { id -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(defaultMangaCategoryId = id)) } },
                )
                TextPreferenceWidget(
                    title = stringRes("action_edit_categories", "Edit categories"),
                    onClick = { appState.push(DesktopRoute.CategoriesManager) },
                )
            }
        }
        HorizontalDivider()

        PreferenceGroupHeader(stringRes("label_recent_updates", "Global update"))
        HighlightableSection("lib_updates", highlightedKey) {
            Column {
                ListPreferenceWidget(
                    title = stringRes("pref_library_update_interval", "Automatic updates"),
                    selectedValue = settings.libraryUpdateIntervalHours,
                    entries = listOf(
                        0 to stringRes("off", "Off"),
                        12 to stringRes("update_12hour", "Every 12 hours"),
                        24 to stringRes("update_24hour", "Daily"),
                        48 to stringRes("update_48hour", "Every 2 days"),
                        168 to stringRes("update_weekly", "Weekly"),
                    ),
                    onValueSelected = { h ->
                        appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(libraryUpdateIntervalHours = h)) }
                    },
                )
                SwitchPreferenceWidget(
                    title = stringRes("desktop_smart_airing_updates", "Smart airing updates"),
                    subtitle = stringRes(
                        "desktop_smart_airing_summary",
                        "Use tracker's next episode airing time to schedule updates",
                    ),
                    checked = settings.libraryUpdateSmartAiring,
                    onCheckedChanged = { v ->
                        appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(libraryUpdateSmartAiring = v)) }
                    },
                )
                SwitchPreferenceWidget(
                    title = stringRes("desktop_skip_outside_interval", "Skip outside expected release interval"),
                    checked = settings.libraryUpdateSkipOutsideInterval,
                    onCheckedChanged = { v ->
                        appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(libraryUpdateSkipOutsideInterval = v)) }
                    },
                )
                SwitchPreferenceWidget(
                    title = stringRes("desktop_only_ongoing", "Update only ongoing entries"),
                    checked = settings.libraryUpdateOnlyOngoing,
                    onCheckedChanged = { v ->
                        appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(libraryUpdateOnlyOngoing = v)) }
                    },
                )
                SwitchPreferenceWidget(
                    title = stringRes("completed", "Skip completed entries"),
                    checked = settings.libraryUpdateSkipCompleted,
                    onCheckedChanged = { v ->
                        appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(libraryUpdateSkipCompleted = v)) }
                    },
                )
                SwitchPreferenceWidget(
                    title = stringRes("label_started", "Skip entries that haven't been started"),
                    checked = settings.libraryUpdateSkipNotStarted,
                    onCheckedChanged = { v ->
                        appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(libraryUpdateSkipNotStarted = v)) }
                    },
                )
                SwitchPreferenceWidget(
                    title = stringRes("action_filter_unread", "Skip entries with unread/unseen items"),
                    checked = settings.libraryUpdateSkipWithUnread,
                    onCheckedChanged = { v ->
                        appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(libraryUpdateSkipWithUnread = v)) }
                    },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_library_update_refresh_metadata", "Automatically refresh metadata"),
                    subtitle = stringRes(
                        "pref_library_update_refresh_metadata_summary",
                        "Check for new cover and details when updating library",
                    ),
                    checked = settings.libraryAutoRefreshMetadata,
                    onCheckedChanged = { v ->
                        appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(libraryAutoRefreshMetadata = v)) }
                    },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_manual_update_ignores_release_period", "Check every entry manually"),
                    checked = settings.manualUpdateIgnoresReleasePeriod,
                    onCheckedChanged = { v ->
                        appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(manualUpdateIgnoresReleasePeriod = v)) }
                    },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_notify_skipped_updates", "Notify skipped entries"),
                    checked = settings.notifySkippedUpdates,
                    onCheckedChanged = { v ->
                        appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(notifySkippedUpdates = v)) }
                    },
                )
                SwitchPreferenceWidget(
                    title = stringRes("anime_library_group_updates", "Anime dynamic category updates"),
                    checked = settings.animeLibraryGroupUpdates,
                    onCheckedChanged = { v ->
                        appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(animeLibraryGroupUpdates = v)) }
                    },
                )
                SwitchPreferenceWidget(
                    title = stringRes("manga_library_group_updates", "Manga dynamic category updates"),
                    checked = settings.mangaLibraryGroupUpdates,
                    onCheckedChanged = { v ->
                        appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(mangaLibraryGroupUpdates = v)) }
                    },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_library_update_show_tab_badge", "Show update count badge on tab"),
                    checked = settings.libraryUpdateShowTabBadge,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(libraryUpdateShowTabBadge = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_mark_duplicate_seen_episode_seen", "Mark duplicate seen episode as seen"),
                    checked = settings.markDuplicateSeenEpisodeSeen,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(markDuplicateSeenEpisodeSeen = v)) } },
                )
                ListPreferenceWidget(
                    title = stringRes("pref_episode_swipe_start", "Episode swipe left"),
                    selectedValue = settings.episodeSwipeStart,
                    entries = SwipeAction.entries.map { it to it.localizedLabel() },
                    onValueSelected = { act -> appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(episodeSwipeStart = act)) } },
                )
                TextPreferenceWidget(
                    title = stringRes("categorized_display_settings", "Per-category display settings"),
                    subtitle = "${settings.categorizedDisplaySettings.size}",
                    onClick = {
                        appState.settingsStore.update { it.copy(categorizedDisplaySettings = emptyMap()) }
                        appState.showMessage(LocaleManager.trOrDefault("desktop_clear", "Cleared"))
                    },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_library_progress_banner", "Show progress banner"),
                    checked = settings.libraryProgressBanner,
                    onCheckedChanged = { v ->
                        appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(libraryProgressBanner = v)) }
                    },
                )
                if (settings.libraryProgressBanner) {
                    ListPreferenceWidget(
                        title = stringRes("pref_library_progress_banner_style", "Progress banner style"),
                        selectedValue = settings.libraryProgressBannerStyle,
                        entries = LibraryProgressBannerStyle.entries.map { it to it.localizedLabel() },
                        onValueSelected = { st ->
                            appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(libraryProgressBannerStyle = st)) }
                        },
                    )
                }
                SwitchPreferenceWidget(
                    title = stringRes("pref_update_seasons_refresh", "Update seasons on refresh"),
                    checked = settings.updateSeasonsOnRefresh,
                    onCheckedChanged = { v ->
                        appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(updateSeasonsOnRefresh = v)) }
                    },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_update_seasons_update", "Update seasons on library update"),
                    checked = settings.updateSeasonsOnUpdate,
                    onCheckedChanged = { v ->
                        appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(updateSeasonsOnUpdate = v)) }
                    },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_mark_duplicate_read_chapter_read", "Mark duplicate read chapter as read"),
                    checked = settings.markDuplicateReadChapterRead,
                    onCheckedChanged = { v ->
                        appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(markDuplicateReadChapterRead = v)) }
                    },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_hide_missing_chapter_indicators", "Hide missing chapter indicators"),
                    checked = settings.hideMissingChapterIndicators,
                    onCheckedChanged = { v ->
                        appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(hideMissingChapterIndicators = v)) }
                    },
                )
                ListPreferenceWidget(
                    title = stringRes("pref_chapter_swipe_start", "Chapter swipe left"),
                    selectedValue = settings.chapterSwipeStart,
                    entries = SwipeAction.entries.map { it to it.localizedLabel() },
                    onValueSelected = { act -> appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(chapterSwipeStart = act)) } },
                )
                ListPreferenceWidget(
                    title = stringRes("pref_chapter_swipe_end", "Chapter swipe right"),
                    selectedValue = settings.chapterSwipeEnd,
                    entries = SwipeAction.entries.map { it to it.localizedLabel() },
                    onValueSelected = { act -> appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(chapterSwipeEnd = act)) } },
                )
                ListPreferenceWidget(
                    title = stringRes("pref_episode_swipe_end", "Episode swipe right"),
                    selectedValue = settings.episodeSwipeEnd,
                    entries = SwipeAction.entries.map { it to it.localizedLabel() },
                    onValueSelected = { act -> appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(episodeSwipeEnd = act)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_secret_categories_require_auth", "Require PIN for secret categories"),
                    checked = settings.secretCategoriesRequireAuth,
                    onCheckedChanged = { v ->
                        appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(secretCategoriesRequireAuth = v)) }
                    },
                )
                TextPreferenceWidget(
                    title = stringRes("categories", "Categories"),
                    subtitle = formatCategoryFilterSummary(
                        included = settings.libraryUpdateIncludedCategories,
                        excluded = settings.libraryUpdateExcludedCategories,
                        allLabel = stringRes("label_all", "All"),
                        includeLabel = stringRes("include", "Include"),
                        excludeLabel = stringRes("exclude", "Exclude"),
                    ),
                    onClick = { showUpdateCategoriesDialog = true },
                )
            }
        }
        if (showUpdateCategoriesDialog) {
            CategoryIncludeExcludeDialog(
                title = "${stringRes(
                    "label_recent_updates",
                    "Global update",
                )} — ${stringRes("categories", "Categories")}",
                animeCategories = animeCategories,
                mangaCategories = mangaCategories,
                included = settings.libraryUpdateIncludedCategories,
                excluded = settings.libraryUpdateExcludedCategories,
                onSave = { inc, exc ->
                    appState.settingsStore.update {
                        it.copy(libraryUpdateIncludedCategories = inc, libraryExtra = it.libraryExtra.copy(libraryUpdateExcludedCategories = exc))
                    }
                    showUpdateCategoriesDialog = false
                },
                onDismiss = { showUpdateCategoriesDialog = false },
            )
        }
        HorizontalDivider()

        PreferenceGroupHeader(stringRes("action_display_download_badge", "Badges"))
        HighlightableSection("lib_badges", highlightedKey) {
            Column {
                SwitchPreferenceWidget(
                    title = stringRes("action_filter_unread", "Unread / unseen badge"),
                    checked = settings.showUnreadBadge,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(showUnreadBadge = v) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("action_display_download_badge", "Downloaded badge"),
                    checked = settings.showDownloadedBadge,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(showDownloadedBadge = v) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("label_local", "Local source badge"),
                    checked = settings.showLocalBadge,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(showLocalBadge = v) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("action_display_language_badge", "Language badge"),
                    checked = settings.showLangBadge,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(showLangBadge = v) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("desktop_resume", "Continue watching/reading button"),
                    checked = settings.showContinueButton,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(showContinueButton = v) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("categories", "Show category tabs"),
                    checked = settings.showCategoryTabs,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(showCategoryTabs = v) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("action_sort_count", "Show number of items in categories"),
                    checked = settings.showCategoryCounts,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(showCategoryCounts = v) } },
                )
            }
        }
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
) {
    var tabIndex by remember { mutableIntStateOf(0) }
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
                                TriStateCheckbox(
                                    state = state,
                                    onClick = null,
                                )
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


