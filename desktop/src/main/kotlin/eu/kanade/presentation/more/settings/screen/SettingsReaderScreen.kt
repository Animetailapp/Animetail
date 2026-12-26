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
internal fun ReaderSettingsPane(
    appState: DesktopAppState,
    settings: AppSettings,
    highlightedKey: String?,
) {
    val tapZoneEntries = listOf(
        "L_SHAPED" to stringRes("desktop_tap_zone_l_shaped", "L-shaped"),
        "EDGE" to stringRes("desktop_tap_zone_edge", "Edge"),
        "KINDLISH" to stringRes("desktop_tap_zone_kindlish", "Kindlish"),
        "RIGHT_AND_LEFT" to stringRes("desktop_tap_zone_right_left", "Right & Left"),
        "DISABLED" to stringRes("desktop_tap_zone_disabled", "Disabled"),
    )

    Column {
        PreferenceGroupHeader(stringRes("pref_category_reader", "Reader"))
        HighlightableSection("reader_mode", highlightedKey) {
            Column {
                ListPreferenceWidget(
                    title = stringRes("pref_viewer_type", "Default reading mode"),
                    selectedValue = settings.readerMode,
                    entries = ReaderMode.entries.map { it to it.localizedLabel() },
                    onValueSelected = { mode -> appState.settingsStore.update { it.copy(readerExtra = it.readerExtra.copy(readerMode = mode)) } },
                )
                ListPreferenceWidget(
                    title = stringRes("pref_image_scale_type", "Scale type"),
                    selectedValue = settings.readerScaleType,
                    entries = ReaderScaleType.entries.map { it to it.localizedLabel() },
                    onValueSelected = { scale -> appState.settingsStore.update { it.copy(readerExtra = it.readerExtra.copy(readerScaleType = scale)) } },
                )
                ListPreferenceWidget(
                    title = stringRes("pref_reader_theme", "Background color"),
                    selectedValue = settings.readerBackground,
                    entries = ReaderBackground.entries.map { it to it.localizedLabel() },
                    onValueSelected = { bg -> appState.settingsStore.update { it.copy(readerBackground = bg) } },
                )
            }
        }
        HorizontalDivider()

        PreferenceGroupHeader(stringRes("pref_reader_navigation", "Navigation"))
        HighlightableSection("reader_tap_zones", highlightedKey) {
            Column {
                ListPreferenceWidget(
                    title = stringRes("desktop_tap_zone_mode", "Tap / click navigation zone"),
                    selectedValue = settings.readerTapZoneMode,
                    entries = tapZoneEntries,
                    onValueSelected = { mode -> appState.settingsStore.update { it.copy(readerTapZoneMode = mode) } },
                )
                SliderPreferenceWidget(
                    title = stringRes("desktop_auto_scroll_speed", "Auto-scroll speed"),
                    value = settings.readerAutoScrollSpeed,
                    valueRange = 0.5f..10f,
                    valueLabel = String.format(Locale.US, "%.1fx", settings.readerAutoScrollSpeed),
                    onValueChange = { v -> appState.settingsStore.update { it.copy(readerAutoScrollSpeed = v) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_read_with_tapping_inverted", "Invert tap zones"),
                    checked = settings.readerInvertTapZones,
                    onCheckedChanged = { v ->
                        appState.settingsStore.update { it.copy(readerInvertTapZones = v) }
                    },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_page_transitions", "Animate page transitions"),
                    checked = settings.readerAnimateTransitions,
                    onCheckedChanged = { v ->
                        appState.settingsStore.update { it.copy(readerAnimateTransitions = v) }
                    },
                )
            }
        }
        HorizontalDivider()

        PreferenceGroupHeader(stringRes("pref_custom_color_filter", "Image & filters"))
        HighlightableSection("reader_filters", highlightedKey) {
            Column {
                SliderPreferenceWidget(
                    title = stringRes("pref_custom_brightness", "Custom brightness"),
                    value = settings.readerCustomBrightness.toFloat(),
                    valueRange = -75f..75f,
                    valueLabel = "${settings.readerCustomBrightness}%",
                    onValueChange = { v ->
                        appState.settingsStore.update { it.copy(readerCustomBrightness = v.toInt()) }
                    },
                )
                SliderPreferenceWidget(
                    title = stringRes("pref_webtoon_side_padding", "Webtoon side padding"),
                    value = settings.readerWebtoonSidePadding.toFloat(),
                    valueRange = 0f..25f,
                    steps = 24,
                    valueLabel = "${settings.readerWebtoonSidePadding}%",
                    onValueChange = { v ->
                        appState.settingsStore.update { it.copy(readerWebtoonSidePadding = v.toInt()) }
                    },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_crop_borders", "Crop borders"),
                    checked = settings.readerCropBorders,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(readerCropBorders = v) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("desktop_split_tall_images", "Split tall images"),
                    checked = settings.readerSplitTallImages,
                    onCheckedChanged = { v ->
                        appState.settingsStore.update { it.copy(readerSplitTallImages = v) }
                    },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_dual_page_split", "Split wide pages"),
                    checked = settings.readerDualPageSplit,
                    onCheckedChanged = { v ->
                        appState.settingsStore.update { it.copy(readerDualPageSplit = v) }
                    },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_landscape_zoom", "Zoom wide images automatically"),
                    checked = settings.readerLandscapeZoom,
                    onCheckedChanged = { v ->
                        appState.settingsStore.update { it.copy(readerLandscapeZoom = v) }
                    },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_dual_page_invert", "Invert double-page order"),
                    checked = settings.readerInvertDoublePage,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(readerInvertDoublePage = v) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_grayscale", "Grayscale"),
                    checked = settings.readerGrayscale,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(readerGrayscale = v) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_inverted_colors", "Inverted colors"),
                    checked = settings.readerInvertedColors,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(readerInvertedColors = v) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_show_page_number", "Show page number"),
                    checked = settings.readerShowPageNumber,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(readerShowPageNumber = v) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_always_show_chapter_transition", "Always show chapter transition"),
                    checked = settings.readerShowTransitions,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(readerShowTransitions = v) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_detect_webtoons", "Detect webtoons automatically"),
                    checked = settings.readerDetectWebtoons,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(readerExtra = it.readerExtra.copy(readerDetectWebtoons = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_show_auto_scroll_bar", "Show auto-scroll bar"),
                    checked = settings.readerShowAutoScrollBar,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(readerExtra = it.readerExtra.copy(readerShowAutoScrollBar = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_skip_read_chapters", "Skip read chapters"),
                    checked = settings.readerSkipReadChapters,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(readerExtra = it.readerExtra.copy(readerSkipReadChapters = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_skip_filtered_chapters", "Skip filtered chapters"),
                    checked = settings.readerSkipFilteredChapters,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(readerExtra = it.readerExtra.copy(readerSkipFilteredChapters = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_skip_dupe_chapters", "Skip duplicate chapters"),
                    checked = settings.readerSkipDupeChapters,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(readerExtra = it.readerExtra.copy(readerSkipDupeChapters = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_preserve_reading_position", "Preserve reading position on read chapters"),
                    checked = settings.readerPreserveReadingPosition,
                    onCheckedChanged = { v ->
                        appState.settingsStore.update { it.copy(readerExtra = it.readerExtra.copy(readerPreserveReadingPosition = v)) }
                    },
                )
                SliderPreferenceWidget(
                    title = stringRes("pref_page_preload_amount", "Page preload amount"),
                    value = settings.readerPagePreloadAmount.toFloat(),
                    valueRange = 1f..10f,
                    steps = 8,
                    valueLabel = "${settings.readerPagePreloadAmount}",
                    onValueChange = { v ->
                        appState.settingsStore.update { it.copy(readerExtra = it.readerExtra.copy(readerPagePreloadAmount = v.toInt())) }
                    },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_create_folder_per_manga", "Save pages into separate folders"),
                    checked = settings.readerCreateFolderPerManga,
                    onCheckedChanged = { v ->
                        appState.settingsStore.update { it.copy(readerExtra = it.readerExtra.copy(readerCreateFolderPerManga = v)) }
                    },
                )
                ListPreferenceWidget(
                    title = stringRes("pref_double_tap_anim_speed", "Double tap animation speed"),
                    selectedValue = settings.readerDoubleTapAnimSpeed,
                    entries = listOf(
                        0 to stringRes("double_tap_anim_speed_0", "No animation"),
                        1 to stringRes("double_tap_anim_speed_normal", "Normal"),
                        2 to stringRes("double_tap_anim_speed_fast", "Fast"),
                    ),
                    onValueSelected = { v -> appState.settingsStore.update { it.copy(readerExtra = it.readerExtra.copy(readerDoubleTapAnimSpeed = v)) } },
                )
                ListPreferenceWidget(
                    title = stringRes("pref_zoom_start", "Zoom start position"),
                    selectedValue = settings.readerZoomStart,
                    entries = listOf(
                        "AUTO" to stringRes("zoom_start_automatic", "Automatic"),
                        "CENTER" to stringRes("zoom_start_center", "Center"),
                        "LEFT" to stringRes("zoom_start_left", "Left"),
                        "RIGHT" to stringRes("zoom_start_right", "Right"),
                    ),
                    onValueSelected = { v -> appState.settingsStore.update { it.copy(readerExtra = it.readerExtra.copy(readerZoomStart = v)) } },
                )
                ListPreferenceWidget(
                    title = stringRes("center_margin", "Center Margin"),
                    selectedValue = settings.readerCenterMargin,
                    entries = listOf(
                        "NONE" to stringRes("center_margin_none", "None"),
                        "DOUBLE" to stringRes("center_margin_double_page", "Double page"),
                        "WIDE" to stringRes("center_margin_wide_page", "Wide page"),
                        "BOTH" to stringRes("center_margin_double_and_wide_page", "Both"),
                    ),
                    onValueSelected = { v -> appState.settingsStore.update { it.copy(readerExtra = it.readerExtra.copy(readerCenterMargin = v)) } },
                )
                ListPreferenceWidget(
                    title = stringRes("page_layout", "Page layout"),
                    selectedValue = settings.readerPageLayout,
                    entries = listOf(
                        "SINGLE_PAGE" to stringRes("desktop_reader_ltr", "Single page"),
                        "DOUBLE_PAGES" to stringRes("desktop_reader_double", "Double pages"),
                        "AUTOMATIC" to stringRes("automatic_background", "Automatic"),
                    ),
                    onValueSelected = { v -> appState.settingsStore.update { it.copy(readerExtra = it.readerExtra.copy(readerPageLayout = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_double_tap_zoom", "Double tap zoom"),
                    checked = settings.readerDoubleTapZoom,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(readerExtra = it.readerExtra.copy(readerDoubleTapZoom = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_vertical_navigator", "Vertical chapter navigator"),
                    checked = settings.readerVerticalNavigator,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(readerExtra = it.readerExtra.copy(readerVerticalNavigator = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_webtoon_vertical_navigator_on_left", "Vertical navigator on left"),
                    checked = settings.readerVerticalNavigatorOnLeft,
                    onCheckedChanged = { v ->
                        appState.settingsStore.update { it.copy(readerExtra = it.readerExtra.copy(readerVerticalNavigatorOnLeft = v)) }
                    },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_webtoon_disable_zoom_out", "Disable zoom out"),
                    checked = settings.readerWebtoonDisableZoomOut,
                    onCheckedChanged = { v ->
                        appState.settingsStore.update { it.copy(readerExtra = it.readerExtra.copy(readerWebtoonDisableZoomOut = v)) }
                    },
                )
            }
        }
    }
}


