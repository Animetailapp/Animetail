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
internal fun BrowseSettingsPane(
    appState: DesktopAppState,
    settings: AppSettings,
    highlightedKey: String?,
) {
    HighlightableSection("browse_ext", highlightedKey) {
        Column {
            PreferenceGroupHeader(stringRes("label_extensions", "Extensions"))
            TextPreferenceWidget(
                title = stringRes("label_anime_extension_repos", "Extension stores"),
                subtitle = stringRes("label_extensions", "Extensions"),
                icon = Icons.Default.Extension,
                onClick = { appState.push(DesktopRoute.ExtensionStores) },
            )
            SwitchPreferenceWidget(
                title = stringRes("desktop_check_ext_updates", "Check for extension updates"),
                checked = settings.checkExtensionUpdates,
                onCheckedChanged = { v -> appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(checkExtensionUpdates = v)) } },
            )
            SwitchPreferenceWidget(
                title = stringRes("desktop_search_pinned_only", "Include only pinned sources in global search"),
                checked = settings.globalSearchPinnedOnly,
                onCheckedChanged = { v -> appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(globalSearchPinnedOnly = v)) } },
            )
            SwitchPreferenceWidget(
                title = stringRes("pref_show_nsfw_source", "Show NSFW (18+) extensions"),
                checked = settings.showNsfwExtensions,
                onCheckedChanged = { v -> appState.settingsStore.update { it.copy(showNsfwExtensions = v) } },
            )
            SwitchPreferenceWidget(
                title = stringRes("pref_source_related_animes", "Suggestions"),
                checked = settings.sourceRelatedAnimes,
                onCheckedChanged = { v -> appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(sourceRelatedAnimes = v)) } },
            )
            SwitchPreferenceWidget(
                title = stringRes("pref_source_relations", "Relations"),
                checked = settings.sourceRelations,
                onCheckedChanged = { v -> appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(sourceRelations = v)) } },
            )
            SwitchPreferenceWidget(
                title = stringRes("pref_source_recommendations", "Recommendations"),
                checked = settings.sourceRecommendations,
                onCheckedChanged = { v -> appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(sourceRecommendations = v)) } },
            )
            SwitchPreferenceWidget(
                title = stringRes("pref_hide_feed", "Hide Feed tab"),
                checked = settings.hideFeed,
                onCheckedChanged = { v -> appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(hideFeed = v)) } },
            )
            SwitchPreferenceWidget(
                title = stringRes("pref_hide_in_library_items", "Hide entries already in library"),
                checked = settings.hideInLibraryItems,
                onCheckedChanged = { v -> appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(hideInLibraryItems = v)) } },
            )
            SwitchPreferenceWidget(
                title = stringRes("pref_hide_in_anime_library_items", "Hide anime already in library"),
                checked = settings.hideInAnimeLibraryItems,
                onCheckedChanged = { v -> appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(hideInAnimeLibraryItems = v)) } },
            )
            SwitchPreferenceWidget(
                title = stringRes("pref_hide_in_manga_library_items", "Hide manga already in library"),
                checked = settings.hideInMangaLibraryItems,
                onCheckedChanged = { v -> appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(hideInMangaLibraryItems = v)) } },
            )
            SwitchPreferenceWidget(
                title = stringRes("pref_source_navigation", "Replace latest button"),
                checked = settings.sourceNavigation,
                onCheckedChanged = { v -> appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(sourceNavigation = v)) } },
            )
            SwitchPreferenceWidget(
                title = stringRes("action_filter", "Source filtering"),
                checked = settings.sourceFiltering,
                onCheckedChanged = { v -> appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(sourceFiltering = v)) } },
            )
            ListPreferenceWidget(
                title = stringRes("pref_feed_position", "Feed tab position"),
                selectedValue = settings.feedPosition,
                entries = listOf(
                    "TOP" to stringRes("action_move_up", "First"),
                    "END" to stringRes("action_move_down", "Last"),
                ),
                onValueSelected = { pos -> appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(feedPosition = pos)) } },
            )
            SwitchPreferenceWidget(
                title = stringRes("ext_content_warning_mixed", "Apply content warnings to installed"),
                checked = settings.applyContentWarningsToInstalled,
                onCheckedChanged = { v -> appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(applyContentWarningsToInstalled = v)) } },
            )
            TextPreferenceWidget(
                title = stringRes("ext_content_warning_nsfw", "Allowed content warnings"),
                subtitle = settings.allowedContentWarnings.joinToString(", ").ifBlank { stringRes("off", "None") },
                onClick = {
                    val next = if ("NSFW" in settings.allowedContentWarnings) emptySet() else setOf("NSFW", "MIXED")
                    appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(allowedContentWarnings = next)) }
                },
            )
            HorizontalDivider()
            TextPreferenceWidget(
                title = "${stringRes("label_anime", "Anime")} ${stringRes("label_extensions", "Extensions")}",
                subtitle = stringRes("extensionStores", "Extension stores"),
                onClick = { appState.navigateRoot(DesktopRoute.Browse(initialTab = 3)) },
            )
            TextPreferenceWidget(
                title = "${stringRes("label_manga", "Manga")} ${stringRes("label_extensions", "Extensions")}",
                subtitle = stringRes("extensionStores", "Extension stores"),
                onClick = { appState.navigateRoot(DesktopRoute.Browse(initialTab = 4)) },
            )
        }
    }
}


