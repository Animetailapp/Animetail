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
internal fun DownloadsSettingsPane(
    appState: DesktopAppState,
    settings: AppSettings,
    highlightedKey: String?,
) {
    val dbVersion by appState.db.changes.collectAsState()
    val animeCategories = remember(dbVersion) { appState.db.getCategories(MediaType.ANIME) }
    val mangaCategories = remember(dbVersion) { appState.db.getCategories(MediaType.MANGA) }
    var showAutoDownloadCategoriesDialog by remember { mutableStateOf(false) }

    Column {
        PreferenceGroupHeader(stringRes("pref_category_downloads", "Downloads"))
        HighlightableSection("dl_location", highlightedKey) {
            Column {
                TextPreferenceWidget(
                    title = stringRes("pref_storage_location", "Download folder"),
                    subtitle = appState.downloadManager.downloadRootDir().absolutePath,
                    onClick = {
                        pickDirectoryAsync("Downloads") { dir ->
                            if (dir != null) {
                                appState.settingsStore.update { it.copy(downloadDir = dir.absolutePath) }
                            }
                        }
                    },
                )
                SliderPreferenceWidget(
                    title = stringRes("pref_download_slots", "Parallel downloads"),
                    value = settings.downloadParallelSlots.toFloat(),
                    valueRange = 1f..5f,
                    steps = 3,
                    valueLabel = "${settings.downloadParallelSlots}",
                    onValueChange = { v ->
                        appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(downloadParallelSlots = v.toInt())) }
                    },
                )
                EditTextPreferenceWidget(
                    title = stringRes("download_speed_limit", "Speed limit (KB/s)"),
                    subtitle = stringRes("download_speed_limit_hint", "Set to 0 to disable"),
                    value = settings.downloadSpeedLimitKbps.toString(),
                    onValueConfirm = { v ->
                        val parsed = v.filter { it.isDigit() }.toIntOrNull()?.coerceAtLeast(0) ?: 0
                        appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(downloadSpeedLimitKbps = parsed)) }
                    },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_parallel_downloads_any_source", "Download in parallel from any source"),
                    checked = settings.parallelDownloadsAnySource,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(parallelDownloadsAnySource = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_download_retry_fresh_link", "Retry failed downloads with fresh link"),
                    checked = settings.downloadRetryFreshLink,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(downloadRetryFreshLink = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_include_download_filename_hash", "Include hash in filenames"),
                    checked = settings.includeDownloadFilenameHash,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(includeDownloadFilenameHash = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_download_fillermarked_items", "Allow downloading fillermarked episodes"),
                    checked = settings.downloadFillermarkedItems,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(downloadFillermarkedItems = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_download_new_unseen_episodes_only", "Skip duplicate seen episodes"),
                    checked = settings.downloadNewUnseenEpisodesOnly,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(downloadNewUnseenEpisodesOnly = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_download_new_unread_chapters_only", "Skip duplicate read chapters"),
                    checked = settings.downloadNewUnreadChaptersOnly,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(downloadNewUnreadChaptersOnly = v)) } },
                )
                TextPreferenceWidget(
                    title = stringRes("pref_remove_exclude_categories_anime", "Excluded anime categories"),
                    subtitle = "${settings.removeExcludeAnimeCategories.size}",
                    onClick = {
                        appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(removeExcludeAnimeCategories = emptySet())) }
                        appState.showMessage(LocaleManager.trOrDefault("desktop_clear", "Cleared"))
                    },
                )
                TextPreferenceWidget(
                    title = stringRes("pref_remove_exclude_categories_manga", "Excluded manga categories"),
                    subtitle = "${settings.removeExcludeMangaCategories.size}",
                    onClick = {
                        appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(removeExcludeMangaCategories = emptySet())) }
                        appState.showMessage(LocaleManager.trOrDefault("desktop_clear", "Cleared"))
                    },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_remove_bookmarked_chapters", "Allow deleting bookmarked items"),
                    checked = settings.removeBookmarkedChapters,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(removeBookmarkedChapters = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("auto_download_while_watching", "Auto download while watching"),
                    checked = settings.autoDownloadWhileWatching,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(autoDownloadWhileWatching = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("auto_download_while_reading", "Auto download while reading"),
                    checked = settings.autoDownloadWhileReading,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(autoDownloadWhileReading = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_use_external_downloader", "Use external downloader"),
                    checked = settings.useExternalDownloader,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(useExternalDownloader = v)) } },
                )
                if (settings.useExternalDownloader) {
                    EditTextPreferenceWidget(
                        title = stringRes("desktop_external_downloader_cmd", "External downloader command"),
                        value = settings.externalDownloaderCmd,
                        placeholder = "aria2c -o {output} {url}",
                        onValueConfirm = { v ->
                            appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(externalDownloaderCmd = v.trim())) }
                        },
                    )
                }
                SwitchPreferenceWidget(
                    title = stringRes("desktop_download_cbz", "Save manga chapters as CBZ"),
                    checked = settings.saveChaptersAsCbz,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(saveChaptersAsCbz = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_remove_after_marked_as_read", "Delete download after reading/watching"),
                    checked = settings.deleteAfterRead,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(deleteAfterRead = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_download_new", "Download new episodes/chapters"),
                    checked = settings.autoDownloadNew,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(autoDownloadNew = v)) } },
                )
                val aheadEntries = listOf(
                    0 to stringRes("off", "Off"),
                    2 to "2",
                    3 to "3",
                    5 to "5",
                    10 to "10",
                )
                ListPreferenceWidget(
                    title = "${stringRes(
                        "desktop_download_ahead",
                        "Download ahead",
                    )} (${stringRes("label_anime", "Anime")})",
                    selectedValue = settings.downloadAheadEpisodes,
                    entries = aheadEntries,
                    onValueSelected = { n ->
                        appState.settingsStore.update { it.copy(downloadAheadEpisodes = n) }
                    },
                )
                ListPreferenceWidget(
                    title = "${stringRes(
                        "desktop_download_ahead",
                        "Download ahead",
                    )} (${stringRes("label_manga", "Manga")})",
                    selectedValue = settings.downloadAheadChapters,
                    entries = aheadEntries,
                    onValueSelected = { n ->
                        appState.settingsStore.update { it.copy(downloadAheadChapters = n) }
                    },
                )
                TextPreferenceWidget(
                    title = "${stringRes(
                        "pref_download_new",
                        "Auto-download",
                    )} — ${stringRes("categories", "Categories")}",
                    subtitle = formatCategoryFilterSummary(
                        included = settings.autoDownloadIncludedCategories,
                        excluded = settings.autoDownloadExcludedCategories,
                        allLabel = stringRes("label_all", "All"),
                        includeLabel = stringRes("include", "Include"),
                        excludeLabel = stringRes("exclude", "Exclude"),
                    ),
                    onClick = { showAutoDownloadCategoriesDialog = true },
                )
            }
        }
        if (showAutoDownloadCategoriesDialog) {
            CategoryIncludeExcludeDialog(
                title = "${stringRes("pref_download_new", "Auto-download")} — ${stringRes("categories", "Categories")}",
                animeCategories = animeCategories,
                mangaCategories = mangaCategories,
                included = settings.autoDownloadIncludedCategories,
                excluded = settings.autoDownloadExcludedCategories,
                onSave = { inc, exc ->
                    appState.settingsStore.update {
                        it.copy(appExtra = it.appExtra.copy(autoDownloadIncludedCategories = inc, autoDownloadExcludedCategories = exc))
                    }
                    showAutoDownloadCategoriesDialog = false
                },
                onDismiss = { showAutoDownloadCategoriesDialog = false },
            )
        }
        HorizontalDivider()
        PreferenceGroupHeader(stringRes("label_local", "Local source folders"))
        TextPreferenceWidget(
            title = "${stringRes("label_local", "Local")} ${stringRes("label_anime", "Anime")}",
            subtitle = settings.localAnimeDir.ifBlank { appState.paths.localAnimeDir.absolutePath },
            onClick = {
                pickDirectoryAsync("Local Anime") { dir ->
                    if (dir != null) appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(localAnimeDir = dir.absolutePath)) }
                }
            },
        )
        TextPreferenceWidget(
            title = "${stringRes("label_local", "Local")} ${stringRes("label_manga", "Manga")}",
            subtitle = settings.localMangaDir.ifBlank { appState.paths.localMangaDir.absolutePath },
            onClick = {
                pickDirectoryAsync("Local Manga") { dir ->
                    if (dir != null) appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(localMangaDir = dir.absolutePath)) }
                }
            },
        )
    }
}


