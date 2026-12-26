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
import eu.kanade.presentation.more.settings.screen.appearance.ThemePreviewCard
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
internal fun AppearanceSettingsPane(
    appState: DesktopAppState,
    settings: AppSettings,
    highlightedKey: String?,
) {
    val strings = LocalStrings.current
    val systemIsDark = isSystemInDarkTheme()
    val isDark = settings.themeMode.isDark(systemIsDark)
    val languages = rememberSupportedAppLanguages()
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showCustomColorPicker by remember { mutableStateOf(false) }

    val currentLangOption = remember(settings.appLanguage, languages) {
        languages.firstOrNull { it.langTag.equals(settings.appLanguage, ignoreCase = true) }
            ?: languages.firstOrNull()
    }
    val dateFormatEntries = remember(strings.languageTag) {
        val defaultLabel = strings.getOrDefault("label_default", "Default")
        LocaleManager.supportedDateFormats.map { fmt ->
            val preview = LocaleManager.formatDatePreview(fmt, strings.locale)
            val label = if (fmt.isEmpty()) "$defaultLabel ($preview)" else "$fmt ($preview)"
            fmt to label
        }
    }
    val formattedToday = remember(settings.dateFormat, strings.languageTag) {
        LocaleManager.formatDatePreview(settings.dateFormat, strings.locale)
    }

    Column {
        PreferenceGroupHeader(stringRes("pref_category_theme", "Theme"))
        HighlightableSection("theme_mode", highlightedKey) {
            Column {
                val modes = DesktopThemeMode.entries
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    modes.forEachIndexed { idx, mode ->
                        SegmentedButton(
                            selected = settings.themeMode == mode,
                            onClick = { appState.settingsStore.update { it.copy(themeMode = mode) } },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = modes.size),
                            label = { Text(mode.localizedLabel(), maxLines = 1) },
                        )
                    }
                }

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(DesktopColorTheme.entries, key = { it.name }) { theme ->
                        val selected = settings.colorTheme == theme
                        val previewScheme = remember(
                            theme,
                            isDark,
                            settings.customThemeColorHex,
                            settings.amoledDark,
                        ) {
                            resolveColorScheme(
                                theme,
                                isDark,
                                isDark && settings.amoledDark,
                                settings.customThemeColorHex,
                            )
                        }
                        ThemePreviewCard(
                            label = theme.localizedLabel(),
                            selected = selected,
                            scheme = previewScheme,
                            onClick = { appState.settingsStore.update { it.copy(colorTheme = theme) } },
                        )
                    }
                }
            }
        }

        if (settings.colorTheme == DesktopColorTheme.CUSTOM) {
            HighlightableSection("custom_color", highlightedKey) {
                val hexDisplay = String.format("#%06X", settings.customThemeColorHex and 0xFFFFFFL)
                TextPreferenceWidget(
                    title = stringRes("pref_custom_color", "Custom theme color"),
                    subtitle = "$hexDisplay — ${stringRes("desktop_custom_color_preview", "Live preview")}",
                    trailing = {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(settings.customThemeColorHex.toInt()))
                                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
                        )
                    },
                    onClick = { showCustomColorPicker = true },
                )
            }
        }

        HighlightableSection("amoled", highlightedKey) {
            SwitchPreferenceWidget(
                title = stringRes("pref_dark_theme_pure_black", "Pure black dark mode"),
                checked = settings.amoledDark,
                enabled = settings.themeMode != DesktopThemeMode.LIGHT,
                onCheckedChanged = { v -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(amoledDark = v)) } },
            )
        }
        HighlightableSection("cover_theme", highlightedKey) {
            Column {
                SwitchPreferenceWidget(
                    title = stringRes("pref_theme_cover_based", "Cover-based dynamic theme"),
                    checked = settings.coverBasedTheme,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(coverBasedTheme = v)) } },
                )
                if (settings.coverBasedTheme) {
                    ListPreferenceWidget(
                        title = stringRes("pref_theme_cover_based_style", "Cover-based theme style"),
                        selectedValue = settings.coverBasedThemeStyle,
                        entries = ThemeStyle.entries.map { it to it.localizedLabel() },
                        onValueSelected = { st -> appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(coverBasedThemeStyle = st)) } },
                    )
                }
                if (settings.colorTheme == DesktopColorTheme.CUSTOM) {
                    ListPreferenceWidget(
                        title = stringRes("pref_custom_theme_style", "Custom theme style"),
                        selectedValue = settings.customThemeStyle,
                        entries = ThemeStyle.entries.map { it to it.localizedLabel() },
                        onValueSelected = { st -> appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(customThemeStyle = st)) } },
                    )
                }
                SwitchPreferenceWidget(
                    title = stringRes("pref_panorama_cover", "Panoramic cover"),
                    subtitle = stringRes("pref_panorama_cover_summary", "Show wide covers in full without cropping"),
                    checked = settings.panoramaCover,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(panoramaCover = v)) } },
                )
                SwitchPreferenceWidget(
                    title = "${stringRes("pref_panorama_cover", "Panoramic cover")} (Flow)",
                    checked = settings.panoramaCoverFlow,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(panoramaCoverFlow = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("put_related_animes_in_overflow", "Put suggestions in overflow"),
                    checked = settings.putRelatedAnimesInOverflow,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(putRelatedAnimesInOverflow = v)) } },
                )
                SwitchPreferenceWidget(
                    title = "${stringRes("pref_source_recommendations", "Recommendations")} (${stringRes("action_menu_overflow_description", "Overflow")})",
                    checked = settings.putRecommendsInOverflow,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(putRecommendsInOverflow = v)) } },
                )
                SwitchPreferenceWidget(
                    title = "${stringRes("label_migration", "Merge")} (${stringRes("action_menu_overflow_description", "Overflow")})",
                    checked = settings.putMergeInOverflow,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(putMergeInOverflow = v)) } },
                )
                SwitchPreferenceWidget(
                    title = "${stringRes("action_filter", "Filters")} (${stringRes("action_search", "Search")})",
                    checked = settings.expandSearchFilters,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(expandSearchFilters = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_top_align_cover", "Align cover to top"),
                    subtitle = stringRes("pref_top_align_cover_summary", "Align the cover image to the top"),
                    checked = settings.topAlignCover,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(topAlignCover = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_display_images_description", "Render images in descriptions"),
                    checked = settings.displayImagesInDescription,
                    onCheckedChanged = { v ->
                        appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(displayImagesInDescription = v)) }
                    },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_expand_related_animes", "Expand Suggestions"),
                    checked = settings.expandRelatedAnimes,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(expandRelatedAnimes = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_show_home_on_related_animes", "Home from Suggestions"),
                    checked = settings.showHomeOnRelatedAnimes,
                    onCheckedChanged = { v ->
                        appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(showHomeOnRelatedAnimes = v)) }
                    },
                )
                SliderPreferenceWidget(
                    title = stringRes("show_episode_previews", "Previews row count"),
                    value = settings.previewsRowCount.toFloat(),
                    valueRange = 2f..8f,
                    steps = 5,
                    valueLabel = "${settings.previewsRowCount}",
                    onValueChange = { v -> appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(previewsRowCount = v.toInt())) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_show_bottom_bar_labels", "Always show nav labels"),
                    checked = settings.showBottomBarLabels,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(showBottomBarLabels = v)) } },
                )
                ListPreferenceWidget(
                    title = stringRes("pref_time_format", "Time format"),
                    selectedValue = settings.timeFormat,
                    entries = listOf(
                        "" to "${stringRes("label_default", "Default")} (${LocaleManager.formatTimePreview("", strings.locale)})",
                        "12h" to "12h (${LocaleManager.formatTimePreview("12h", strings.locale)})",
                        "24h" to "24h (${LocaleManager.formatTimePreview("24h", strings.locale)})",
                    ),
                    onValueSelected = { fmt -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(timeFormat = fmt)) } },
                )
            }
        }

        HorizontalDivider()
        PreferenceGroupHeader(stringRes("pref_category_display", "Display"))

        HighlightableSection("app_language", highlightedKey) {
            val subtitle = listOfNotNull(
                currentLangOption?.displayName,
                currentLangOption?.localizedDisplayName,
            ).joinToString(" • ")
            TextPreferenceWidget(
                title = stringRes("pref_app_language", "App language"),
                subtitle = subtitle.ifBlank { stringRes("label_default", "Default") },
                icon = Icons.Default.Language,
                onClick = { showLanguageDialog = true },
            )
        }

        HighlightableSection("date_format", highlightedKey) {
            ListPreferenceWidget(
                title = stringRes("pref_date_format", "Date format"),
                selectedValue = settings.dateFormat,
                entries = dateFormatEntries,
                onValueSelected = { fmt -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(dateFormat = fmt)) } },
            )
        }

        HighlightableSection("relative_time", highlightedKey) {
            val todayLabel = stringRes("relative_time_today", "Today")
            SwitchPreferenceWidget(
                title = stringRes("pref_relative_format", "Relative timestamps"),
                subtitle = "$todayLabel → $formattedToday",
                checked = settings.relativeTimestamps,
                onCheckedChanged = { v -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(relativeTimestamps = v)) } },
            )
        }

        SwitchPreferenceWidget(
            title = stringRes("pref_show_episode_timestamp", "Show episode timestamps"),
            checked = settings.showEpisodeTimestamps,
            onCheckedChanged = { v -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(showEpisodeTimestamps = v)) } },
        )
        SwitchPreferenceWidget(
            title = stringRes("pref_show_chapter_timestamp", "Show chapter timestamps"),
            checked = settings.showChapterTimestamps,
            onCheckedChanged = { v -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(showChapterTimestamps = v)) } },
        )

        HorizontalDivider()
        PreferenceGroupHeader(stringRes("pref_category_navbar", "Navigation"))
        HighlightableSection("nav_tabs", highlightedKey) {
            Column {
                SwitchPreferenceWidget(
                    title = stringRes("pref_show_home_tab", "Show Home tab"),
                    checked = settings.showHomeTab,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(showHomeTab = v) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("label_recent_updates", "Show Updates tab"),
                    checked = settings.showUpdatesTab,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(showUpdatesTab = v) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("label_recent_manga", "Show History tab"),
                    checked = settings.showHistoryTab,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(showHistoryTab = v) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("customize_home_feed", "Auto-scroll Home hero banner"),
                    checked = settings.autoScrollHero,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(autoScrollHero = v) } },
                )
                ListPreferenceWidget(
                    title = stringRes("pref_start_screen", "Start screen"),
                    selectedValue = settings.startScreen,
                    entries = listOf(
                        "HOME" to stringRes("label_home", "Home"),
                        "ANIME" to stringRes("label_anime", "Anime"),
                        "MANGA" to stringRes("label_manga", "Manga"),
                        "UPDATES" to stringRes("label_recent_updates", "Updates"),
                        "HISTORY" to stringRes("label_recent_manga", "History"),
                        "BROWSE" to stringRes("browse", "Browse"),
                    ),
                    onValueSelected = { screen ->
                        appState.settingsStore.update { it.copy(startScreen = screen) }
                    },
                )
            }
        }

        HorizontalDivider()
        PreferenceGroupHeader(stringRes("desktop_app_title", "Animetail Desktop"))
        SwitchPreferenceWidget(
            title = stringRes("desktop_confirm_exit", "Confirm exit"),
            subtitle = stringRes("desktop_confirm_exit_summary", "Ask before closing the app"),
            checked = settings.confirmExit,
            onCheckedChanged = { v -> appState.settingsStore.update { it.copy(confirmExit = v) } },
        )
        SwitchPreferenceWidget(
            title = stringRes("desktop_minimize_to_tray", "Minimize to system tray"),
            subtitle = stringRes(
                "desktop_minimize_to_tray_summary",
                "Keep the app running in the tray when closing the window",
            ),
            checked = settings.minimizeToTray,
            onCheckedChanged = { v -> appState.settingsStore.update { it.copy(minimizeToTray = v) } },
        )
        SwitchPreferenceWidget(
            title = stringRes("label_notifications", "Notifications"),
            subtitle = stringRes(
                "onboarding_permission_notifications_description",
                "Get notified for library updates and more.",
            ),
            checked = settings.desktopNotifications,
            onCheckedChanged = { v -> appState.settingsStore.update { it.copy(desktopNotifications = v) } },
        )
    }

    if (showLanguageDialog) {
        AppLanguagePickerDialog(
            currentTag = settings.appLanguage,
            onSelect = { tag ->
                appState.settingsStore.update { it.copy(appLanguage = tag) }
                showLanguageDialog = false
            },
            onDismiss = { showLanguageDialog = false },
        )
    }

    if (showCustomColorPicker) {
        CustomThemeColorPickerDialog(
            initialArgb = settings.customThemeColorHex,
            isDark = isDark,
            amoled = settings.amoledDark,
            onConfirm = { argb ->
                appState.settingsStore.update {
                    it.copy(colorTheme = DesktopColorTheme.CUSTOM, libraryExtra = it.libraryExtra.copy(customThemeColorHex = argb))
                }
                showCustomColorPicker = false
            },
            onDismiss = { showCustomColorPicker = false },
        )
    }
}


