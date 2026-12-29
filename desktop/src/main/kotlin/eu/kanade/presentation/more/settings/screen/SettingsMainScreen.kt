package eu.kanade.presentation.more.settings.screen

import androidx.compose.animation.animateColorAsState
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.automirroredrounded.Help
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
import eu.kanade.presentation.more.settings.screen.player.PlayerSettingsDetailPane
import eu.kanade.presentation.more.settings.screen.player.PlayerSettingsMainMenu
import eu.kanade.presentation.more.settings.screen.player.PlayerSettingsSection
import eu.kanade.presentation.more.settings.screen.player.custombuttons.CustomButtonsManagerDialog
import eu.kanade.presentation.more.settings.screen.ReaderSettingsPane
import eu.kanade.presentation.more.settings.screen.DownloadsSettingsPane
import eu.kanade.presentation.more.settings.screen.TrackersSettingsPane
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

internal enum class SettingsCategory(
    val titleKey: String,
    val titleFallback: String,
    val subtitleKey: String,
    val subtitleFallback: String,
    val icon: ImageVector,
) {
    APPEARANCE(
        "pref_category_appearance",
        "Appearance",
        "pref_appearance_summary",
        "Theme, language, date format",
        Icons.Default.Palette,
    ),
    LIBRARY(
        "pref_category_library",
        "Library",
        "pref_library_summary",
        "Categories, grid, global update",
        Icons.Default.CollectionsBookmark,
    ),
    READER(
        "pref_category_reader",
        "Reader",
        "pref_reader_summary",
        "Reading mode, scale, filters",
        Icons.AutoMirrored.Filled.MenuBook,
    ),
    PLAYER(
        "label_player",
        "Player",
        "pref_player_settings_summary",
        "Internal player, gestures, decoder, subtitles, audio...",
        Icons.Default.PlayArrow,
    ),
    DOWNLOADS(
        "pref_category_downloads",
        "Downloads",
        "pref_downloads_summary",
        "Location, parallel slots, CBZ",
        Icons.Default.Download,
    ),
    TRACKERS(
        "pref_category_tracking",
        "Tracking",
        "pref_tracking_summary",
        "AniList, MAL, Kitsu & more",
        Icons.Default.Sync,
    ),
    CONNECTIONS(
        "pref_category_connections",
        "Connections",
        "pref_connections_summary",
        "Discord Rich Presence",
        Icons.Default.Extension,
    ),
    BROWSE(
        "browse",
        "Browse",
        "pref_browse_summary",
        "Sources, extensions, NSFW",
        Icons.Default.Explore,
    ),
    DATA(
        "label_data_storage",
        "Data and storage",
        "pref_backup_summary",
        "Backups, CSV, SyncYomi",
        Icons.Default.Storage,
    ),
    SECURITY(
        "pref_category_security",
        "Security and privacy",
        "pref_security_summary",
        "App lock, incognito, hidden",
        Icons.Default.Lock,
    ),
    ADVANCED(
        "pref_category_advanced",
        "Advanced",
        "pref_advanced_summary",
        "Cookies, cache, DoH, logs",
        Icons.Default.Tune,
    ),
    ABOUT(
        "pref_category_about",
        "About",
        "pref_about_summary",
        "Version, updates, licenses",
        Icons.Default.Info,
    ),
}



@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(appState: DesktopAppState, initialCategory: String? = null) {
    val settings by appState.settingsStore.settings.collectAsState()
    val strings = LocalStrings.current
    var selectedCategory by remember(initialCategory) {
        mutableStateOf(
            SettingsCategory.entries.firstOrNull { it.name.equals(initialCategory, ignoreCase = true) }
                ?: SettingsCategory.APPEARANCE,
        )
    }
    var settingsQuery by remember { mutableStateOf("") }
    var highlightedKey by remember { mutableStateOf<String?>(null) }
    var activePlayerSection by remember(initialCategory) { mutableStateOf<PlayerSettingsSection?>(null) }

    val sidebarScroll = rememberScrollState()
    val contentListState = rememberLazyListState()

    val searchIndex = remember(strings.languageTag) { buildSettingsSearchIndex(strings) }
    val matchingItems = remember(settingsQuery, searchIndex) {
        val q = settingsQuery.trim().lowercase(strings.locale)
        if (q.isEmpty()) {
            emptyList()
        } else {
            searchIndex.filter { entry ->
                entry.title.lowercase(strings.locale).contains(q) ||
                    entry.group.lowercase(strings.locale).contains(q) ||
                    entry.keywords.lowercase(Locale.ROOT).contains(q) ||
                    strings.getOrDefault(entry.category.titleKey, entry.category.titleFallback)
                        .lowercase(strings.locale).contains(q)
            }
        }
    }

    LaunchedEffect(highlightedKey) {
        if (highlightedKey != null) {
            delay(3200)
            highlightedKey = null
        }
    }

    val sidebarColor = MaterialTheme.colorScheme.palerSurface()

    Row(modifier = Modifier.fillMaxSize()) {
        // Left navigation sidebar (Android two-pane SettingsMainScreen)
        Surface(
            color = sidebarColor,
            modifier = Modifier.width(300.dp).fillMaxHeight(),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                TopAppBar(
                    title = {
                        Text(
                            stringRes("label_settings", "Settings"),
                            style = MaterialTheme.typography.titleLarge,
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = sidebarColor,
                        titleContentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                )
                OutlinedTextField(
                    value = settingsQuery,
                    onValueChange = { settingsQuery = it },
                    placeholder = { Text(stringRes("action_search_settings", "Search settings")) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = if (settingsQuery.isNotBlank()) {
                        {
                            IconButton(onClick = { settingsQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = stringRes("desktop_clear", "Clear"))
                            }
                        }
                    } else {
                        null
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                )

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(sidebarScroll)
                            .padding(vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        if (settingsQuery.isNotBlank()) {
                            if (matchingItems.isEmpty()) {
                                Text(
                                    text = stringRes("no_results_found", "No results found"),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp),
                                )
                            } else {
                                matchingItems.forEach { hit ->
                                    val catTitle = stringRes(hit.category.titleKey, hit.category.titleFallback)
                                    val active = selectedCategory == hit.category && highlightedKey == hit.key
                                    Surface(
                                        color = if (active) {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                        } else {
                                            Color.Transparent
                                        },
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 8.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable {
                                                selectedCategory = hit.category
                                                highlightedKey = hit.key
                                                if (hit.category == SettingsCategory.PLAYER) {
                                                    activePlayerSection = when (hit.key) {
                                                        "player_decoder" -> PlayerSettingsSection.DECODER
                                                        "player_subs" -> PlayerSettingsSection.SUBTITLE
                                                        "player_aniskip" -> PlayerSettingsSection.INTERNAL
                                                        "player_cast" -> PlayerSettingsSection.INTERNAL
                                                        "player_torrent" -> PlayerSettingsSection.TORRENTS
                                                        "player_custom_buttons" -> PlayerSettingsSection.CUSTOM_BUTTON
                                                        "player_mpv_config" -> PlayerSettingsSection.EDITOR
                                                        else -> null
                                                    }
                                                } else {
                                                    activePlayerSection = null
                                                }
                                            },
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth().padding(
                                                horizontal = 14.dp,
                                                vertical = 10.dp,
                                            ),
                                        ) {
                                            Text(
                                                text = hit.title,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = "$catTitle › ${hit.group}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            SettingsCategory.entries.forEach { cat ->
                                val active = selectedCategory == cat
                                Surface(
                                    color = if (active) {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    } else {
                                        Color.Transparent
                                    },
                                    shape = RoundedCornerShape(24.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp)
                                        .clip(RoundedCornerShape(24.dp)),
                                ) {
                                    TextPreferenceWidget(
                                        title = stringRes(cat.titleKey, cat.titleFallback),
                                        subtitle = stringRes(cat.subtitleKey, cat.subtitleFallback),
                                        icon = cat.icon,
                                        onClick = {
                                            selectedCategory = cat
                                            highlightedKey = null
                                            activePlayerSection = null
                                        },
                                    )
                                }
                            }
                        }
                    }
                    DesktopVerticalScrollbar(sidebarScroll)
                }
            }
        }

        VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

        // Right flat content pane
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .background(MaterialTheme.colorScheme.surface),
        ) {
            val currentPlayerSection = if (selectedCategory == SettingsCategory.PLAYER) activePlayerSection else null
            if (currentPlayerSection != null) {
                PlayerSettingsDetailPane(
                    appState = appState,
                    settings = settings,
                    section = currentPlayerSection,
                    highlightedKey = highlightedKey,
                    onBack = { activePlayerSection = null },
                )
            } else {
                TopAppBar(
                    title = {
                        Text(
                            stringRes(selectedCategory.titleKey, selectedCategory.titleFallback),
                            style = MaterialTheme.typography.titleLarge,
                        )
                    },
                    actions = {
                        val helpUrl = when (selectedCategory) {
                            SettingsCategory.TRACKERS -> "https://aniyomi.org/help/guides/tracking/"
                            SettingsCategory.DATA -> "https://aniyomi.org/docs/faq/storage"
                            else -> null
                        }
                        if (helpUrl != null) {
                            IconButton(
                                onClick = {
                                    runCatching {
                                        if (java.awt.Desktop.isDesktopSupported()) {
                                            java.awt.Desktop.getDesktop().browse(java.net.URI(helpUrl))
                                        }
                                    }
                                },
                            ) {
                                Icon(
                                    imageVector = MaterialSymbols.AutoMirroredRounded.Help,
                                    contentDescription = stringRes("tracking_guide", "Help"),
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                )
                when (selectedCategory) {
                    SettingsCategory.PLAYER -> {
                        PlayerSettingsMainMenu(
                            onSelectSection = { section -> activePlayerSection = section },
                        )
                    }
                    SettingsCategory.APPEARANCE -> {
                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            AppearanceSettingsPane(appState, settings, highlightedKey)
                        }
                    }
                    SettingsCategory.LIBRARY -> {
                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            LibrarySettingsPane(appState, settings, highlightedKey)
                        }
                    }
                    SettingsCategory.READER -> {
                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            ReaderSettingsPane(appState, settings, highlightedKey)
                        }
                    }
                    SettingsCategory.DOWNLOADS -> {
                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            DownloadsSettingsPane(appState, settings, highlightedKey)
                        }
                    }
                    SettingsCategory.TRACKERS -> {
                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            TrackersSettingsPane(appState, settings, highlightedKey)
                        }
                    }
                    SettingsCategory.CONNECTIONS -> {
                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            ConnectionsSettingsPane(appState, settings, highlightedKey)
                        }
                    }
                    SettingsCategory.BROWSE -> {
                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            BrowseSettingsPane(appState, settings, highlightedKey)
                        }
                    }
                    SettingsCategory.DATA -> {
                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            DataSettingsPane(appState, settings, highlightedKey)
                        }
                    }
                    SettingsCategory.SECURITY -> {
                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            SecuritySettingsPane(appState, settings, highlightedKey)
                        }
                    }
                    SettingsCategory.ADVANCED -> {
                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            AdvancedSettingsPane(appState, settings, highlightedKey)
                        }
                    }
                    SettingsCategory.ABOUT -> {
                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            LazyColumn(
                                state = contentListState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(bottom = 32.dp),
                            ) {
                                item {
                                    AboutSettingsPane(appState, highlightedKey)
                                }
                            }
                            DesktopVerticalScrollbar(contentListState)
                        }
                    }
                }
            }
        }
    }
}



@Composable
internal fun HighlightableSection(
    sectionKey: String,
    highlightedKey: String?,
    content: @Composable () -> Unit,
) {
    val isHighlighted = highlightedKey == sectionKey
    val bg by animateColorAsState(
        if (isHighlighted) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        } else {
            Color.Transparent
        },
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(bg),
    ) {
        content()
    }
}



@Composable
internal fun SettingsGroupBlock(title: String, content: @Composable () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        PreferenceGroupHeader(title)
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            content()
        }
        Spacer(Modifier.height(10.dp))
    }
}



internal fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB", "TB")
    var value = bytes.toDouble()
    var unitIndex = 0
    while (value >= 1024.0 && unitIndex < units.lastIndex) {
        value /= 1024.0
        unitIndex++
    }
    return if (unitIndex == 0) {
        "$bytes B"
    } else {
        String.format(Locale.getDefault(), "%.1f %s", value, units[unitIndex])
    }
}

internal val BACKUP_PROTO_SCHEMA = """
syntax = "proto2";

message BackupPayload {
  repeated BackupMangaItem backupManga = 1;
  repeated BackupCategoryItem backupCategories = 2;
  repeated BackupSourceItem backupSources = 101;
  repeated BackupExtensionStoreItem backupMangaExtensionStore = 106;
  optional bool isLegacy = 500 [default = true];
  repeated BackupAnimeItem backupAnime = 501;
  repeated BackupCategoryItem backupAnimeCategories = 502;
  repeated BackupSourceItem backupAnimeSources = 503;
  repeated BackupExtensionStoreItem backupAnimeExtensionStore = 505;
  repeated BackupCustomButtonItem backupCustomButton = 506;
}

message BackupAnimeItem {
  optional int64 source = 1;
  optional string url = 2;
  optional string title = 3;
  optional string artist = 4;
  optional string author = 5;
  optional string description = 6;
  repeated string genre = 7;
  optional int32 status = 8;
  optional string thumbnailUrl = 9;
  optional int64 dateAdded = 13;
  repeated BackupEpisodeItem episodes = 16;
  repeated int64 categories = 17;
  repeated BackupAnimeTrackItem tracking = 18;
  optional bool favorite = 100 [default = true];
  repeated BackupHistoryItem history = 104;
  optional int64 lastModifiedAt = 106;
  optional string notes = 110;
  optional string backgroundUrl = 500;
  optional string customTitle = 800;
  optional string customArtist = 801;
  optional string customAuthor = 802;
  optional string customDescription = 804;
  repeated string customGenre = 805;
}

message BackupMangaItem {
  optional int64 source = 1;
  optional string url = 2;
  optional string title = 3;
  optional string artist = 4;
  optional string author = 5;
  optional string description = 6;
  repeated string genre = 7;
  optional int32 status = 8;
  optional string thumbnailUrl = 9;
  optional int64 dateAdded = 13;
  repeated BackupChapterItem chapters = 16;
  repeated int64 categories = 17;
  repeated BackupMangaTrackItem tracking = 18;
  optional bool favorite = 100 [default = true];
  repeated BackupHistoryItem history = 104;
  optional int64 lastModifiedAt = 106;
  optional string notes = 110;
  optional bool initialized = 111;
  optional string customTitle = 800;
  optional string customArtist = 801;
  optional string customAuthor = 802;
  optional string customDescription = 804;
  repeated string customGenre = 805;
}

message BackupEpisodeItem {
  optional string url = 1;
  optional string name = 2;
  optional string scanlator = 3;
  optional bool seen = 4;
  optional bool bookmark = 5;
  optional int64 lastSecondSeen = 6;
  optional int64 dateFetch = 7;
  optional int64 dateUpload = 8;
  optional float episodeNumber = 9;
  optional int64 sourceOrder = 10;
  optional int64 totalSeconds = 16;
  optional bool fillermark = 501;
  optional string summary = 502;
  optional string previewUrl = 503;
}

message BackupChapterItem {
  optional string url = 1;
  optional string name = 2;
  optional string scanlator = 3;
  optional bool read = 4;
  optional bool bookmark = 5;
  optional int64 lastPageRead = 6;
  optional int64 dateFetch = 7;
  optional int64 dateUpload = 8;
  optional float chapterNumber = 9;
  optional int64 sourceOrder = 10;
}

message BackupCategoryItem {
  required string name = 1;
  optional int64 order = 2;
  optional int64 id = 3;
  optional int64 flags = 100;
}

message BackupHistoryItem {
  optional string url = 1;
  optional int64 lastRead = 2;
  optional int64 readDuration = 3;
}

message BackupExtensionStoreItem {
  optional string indexUrl = 1;
  optional string name = 2;
  optional string badgeLabel = 3;
  optional string contactWebsite = 4;
  optional string signingKey = 5;
  optional string contactDiscord = 6;
  optional bool isLegacy = 7;
}

message BackupCustomButtonItem {
  optional string name = 1;
  optional bool isFavorite = 2;
  optional int64 sortIndex = 3;
  optional string content = 4;
  optional string longPressContent = 5;
  optional string onStartup = 6;
}
""".trimIndent()


