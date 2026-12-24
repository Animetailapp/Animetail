package com.animetail.desktop.ui.screens

import androidx.compose.animation.animateColorAsState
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

private enum class SettingsCategory(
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
    PLAYER(
        "label_player_settings",
        "Player",
        "pref_player_summary",
        "libmpv, video, audio, subtitles",
        Icons.Default.PlayArrow,
    ),
    READER(
        "pref_category_reader",
        "Reader",
        "pref_reader_summary",
        "Reading mode, scale, filters",
        Icons.AutoMirrored.Filled.MenuBook,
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

private data class SettingsSearchEntry(
    val key: String,
    val category: SettingsCategory,
    val title: String,
    val group: String,
    val keywords: String = "",
)

private val CUSTOM_COLOR_PRESETS = listOf(
    0xFF2979FFL,
    0xFF7C4DFFL,
    0xFF00C853L,
    0xFFFF4081L,
    0xFFFFAB00L,
    0xFF00B8D4L,
    0xFFFF1744L,
    0xFF76FF03L,
    0xFFFF6D00L,
    0xFFEC407AL,
)

private fun buildSettingsSearchIndex(strings: DesktopStrings): List<SettingsSearchEntry> {
    fun s(key: String, fallback: String) = strings.getOrDefault(key, fallback)
    fun e(
        key: String,
        cat: SettingsCategory,
        title: String,
        group: String,
        kw: String,
    ) = SettingsSearchEntry(key, cat, title, group, kw)

    val themeGrp = s("pref_category_theme", "Theme")
    val displayGrp = s("pref_category_display", "Display")
    val playerGrp = s("label_player_settings", "Player")
    val readerGrp = s("pref_category_reader", "Reader")
    val backupGrp = s("label_backup", "Backup")
    val secGrp = s("pref_category_security", "Security")
    val dataGrp = s("label_data", "Data")
    val netGrp = s("label_network", "Networking")
    val aboutGrp = s("pref_category_about", "About")
    val torrentGrp = s("pref_player_torrents", "Torrent")
    val discordGrp = s("pref_discord_rpc", "Discord Rich Presence")
    val dlGrp = s("pref_category_downloads", "Downloads")
    val trackGrp = s("pref_category_tracking", "Tracking")
    val browseGrp = s("browse", "Browse")
    val syncGrp = s("pref_sync_service_category", "SyncYomi")
    val storageGrp = s("label_storage", "Storage")
    val diagGrp = s("desktop_debug_info", "Diagnostics")

    return listOf(
        // Appearance
        e("theme_mode", SettingsCategory.APPEARANCE, s("pref_app_theme", "App theme"), themeGrp, "dark light system"),
        e("amoled", SettingsCategory.APPEARANCE, s("pref_dark_theme_pure_black", "Pure black"), themeGrp, "amoled"),
        e("custom_color", SettingsCategory.APPEARANCE, s("pref_custom_color", "Custom color"), themeGrp, "hex rgb hsv"),
        e("cover_theme", SettingsCategory.APPEARANCE, s("pref_theme_cover_based", "Cover theme"), themeGrp, "dynamic panorama overflow merge search filters"),
        e("app_language", SettingsCategory.APPEARANCE, s("pref_app_language", "App language"), displayGrp, "locale rtl"),
        e("date_format", SettingsCategory.APPEARANCE, s("pref_date_format", "Date format"), displayGrp, "date time 12h 24h"),
        e("relative_time", SettingsCategory.APPEARANCE, s("pref_relative_format", "Relative"), displayGrp, "today"),
        e("nav_tabs", SettingsCategory.APPEARANCE, s("pref_show_home_tab", "Navigation"), displayGrp, "home updates labels"),
        e("nav_tabs", SettingsCategory.APPEARANCE, s("desktop_minimize_to_tray", "Minimize to tray"), displayGrp, "tray exit"),
        // Library
        e("lib_display", SettingsCategory.LIBRARY, s("action_display_mode", "Display mode"), displayGrp, "grid list categorized"),
        e("lib_display", SettingsCategory.LIBRARY, s("desktop_group_by", "Group by"), displayGrp, "group category source swipe"),
        e("lib_categories", SettingsCategory.LIBRARY, s("categories", "Categories"), s("categories", "Cat"), "default secret"),
        e("lib_updates", SettingsCategory.LIBRARY, s("pref_library_update_interval", "Updates"), displayGrp, "auto badge banner seasons duplicate"),
        e("lib_updates", SettingsCategory.LIBRARY, s("desktop_smart_airing_updates", "Smart airing updates"), displayGrp, "airing interval ongoing"),
        e("lib_badges", SettingsCategory.LIBRARY, s("action_display_download_badge", "Badges"), displayGrp, "unread local"),
        // Player
        e("player_decoder", SettingsCategory.PLAYER, s("desktop_player_hwdec", "Decoder"), "libmpv", "hwdec gpu deband yuv420p cache"),
        e("player_decoder", SettingsCategory.PLAYER, s("pref_deinterlace", "Deinterlace"), "libmpv", "deinterlace interpolation"),
        e("player_decoder", SettingsCategory.PLAYER, s("desktop_clear_hoster_cache", "Clear hoster cache"), "libmpv", "hoster cache switching failure empty"),
        e("player_aniskip", SettingsCategory.PLAYER, "AniSkip", playerGrp, "opening ending recap skip intro autoplay volume track media double tap"),
        e("player_cast", SettingsCategory.PLAYER, s("desktop_always_play_cast", "Always play on cast"), playerGrp, "cast dlna speed queue av1"),
        e("player_subs", SettingsCategory.PLAYER, s("desktop_subtitles", "Subtitles & audio"), playerGrp, "sub font ass pitch volume whitelist blacklist"),
        e("player_mpv_conf", SettingsCategory.PLAYER, s("desktop_mpv_config_editor", "mpv.conf & input.conf"), playerGrp, "external custom buttons lua user files"),
        e("player_torrent", SettingsCategory.PLAYER, s("pref_player_torrents_enable", "TorrServer"), torrentGrp, "torrent magnet port cache preload proxy trackers"),
        // Reader
        e("reader_mode", SettingsCategory.READER, s("pref_viewer_type", "Reading mode"), readerGrp, "webtoon ltr rtl zoom margin layout"),
        e("reader_tap_zones", SettingsCategory.READER, s("desktop_tap_zone_mode", "Tap zones"), readerGrp, "scroll invert double tap navigator"),
        e("reader_filters", SettingsCategory.READER, s("pref_custom_color_filter", "Filters"), readerGrp, "brightness split tall"),
        // Downloads
        e("dl_location", SettingsCategory.DOWNLOADS, s("pref_storage_location", "Downloads"), dlGrp, "cbz local slots ahead speed limit hash filler exclude unseen unread external"),
        // Trackers
        e("trackers_sync", SettingsCategory.TRACKERS, s("pref_category_tracking", "Trackers"), trackGrp, "anilist mal kitsu tmdb komga kavita jellyfin"),
        // Connections
        e("discord_rpc", SettingsCategory.CONNECTIONS, discordGrp, discordGrp, "discord rpc presence buttons timestamps"),
        e("discord_accounts", SettingsCategory.CONNECTIONS, s("desktop_discord_accounts", "Discord accounts"), discordGrp, "account profile switch"),
        // Browse
        e("browse_ext", SettingsCategory.BROWSE, s("label_extensions", "Extensions"), browseGrp, "nsfw pinned repos feed filtering navigation hide library content warnings"),
        // Data & Storage
        e("data_backup", SettingsCategory.DATA, s("label_backup", "Backup and restore"), backupGrp, "tachibk csv"),
        e("data_schema", SettingsCategory.DATA, s("desktop_backup_schema", "Backup schema"), backupGrp, "protobuf"),
        e("data_autobackup", SettingsCategory.DATA, s("pref_backup_interval", "Auto backup"), backupGrp, "interval"),
        e("data_syncyomi", SettingsCategory.DATA, "SyncYomi", syncGrp, "sync host api key trigger device gdrive"),
        e("data_sync_triggers", SettingsCategory.DATA, s("pref_sync_options", "Sync trigger options"), syncGrp, "start resume backup"),
        e("data_storage", SettingsCategory.DATA, s("label_storage", "Storage"), storageGrp, "disk space downloads reindex covers"),
        // Security
        e("sec_pin", SettingsCategory.SECURITY, s("lock_with_biometrics", "App lock (PIN)"), secGrp, "pin password notification"),
        e("sec_privacy", SettingsCategory.SECURITY, s("pref_incognito_mode", "Incognito"), secGrp, "secret hidden"),
        // Advanced
        e("adv_cookies", SettingsCategory.ADVANCED, s("desktop_clear_cookies", "Clear cookies"), dataGrp, "cookies webview"),
        e("adv_cache", SettingsCategory.ADVANCED, s("pref_clear_chapter_cache", "Clear cache"), dataGrp, "cache dex auto"),
        e("adv_clear_db", SettingsCategory.ADVANCED, s("pref_clear_anime_database", "Clear database"), dataGrp, "database anime manga reset viewer"),
        e("adv_logs", SettingsCategory.ADVANCED, s("desktop_log_viewer", "Log viewer"), diagGrp, "crash debug worker verbose redact"),
        e("adv_network", SettingsCategory.ADVANCED, s("pref_dns_over_https", "DoH & Network"), netGrp, "flaresolverr user agent custom bootstrap"),
        e("adv_datasaver", SettingsCategory.ADVANCED, s("data_saver", "Data saver"), netGrp, "bandwidth hero wsrv jpeg gif"),
        // About
        e("about_updates", SettingsCategory.ABOUT, s("check_for_updates", "Updates"), aboutGrp, "version changelog"),
        e("about_licenses", SettingsCategory.ABOUT, s("desktop_licenses", "Licenses"), aboutGrp, "privacy discord web"),
    )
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
            TopAppBar(
                title = {
                    Text(
                        stringRes(selectedCategory.titleKey, selectedCategory.titleFallback),
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                ),
            )
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                LazyColumn(
                    state = contentListState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 32.dp),
                ) {
                    when (selectedCategory) {
                        SettingsCategory.APPEARANCE -> item {
                            AppearanceSettingsPane(appState, settings, highlightedKey)
                        }

                        SettingsCategory.LIBRARY -> item {
                            LibrarySettingsPane(appState, settings, highlightedKey)
                        }

                        SettingsCategory.PLAYER -> item {
                            PlayerSettingsPane(appState, settings, highlightedKey)
                        }

                        SettingsCategory.READER -> item {
                            ReaderSettingsPane(appState, settings, highlightedKey)
                        }

                        SettingsCategory.DOWNLOADS -> item {
                            DownloadsSettingsPane(appState, settings, highlightedKey)
                        }

                        SettingsCategory.TRACKERS -> item {
                            TrackersSettingsPane(appState, settings, highlightedKey)
                        }

                        SettingsCategory.CONNECTIONS -> item {
                            ConnectionsSettingsPane(appState, settings, highlightedKey)
                        }

                        SettingsCategory.BROWSE -> item {
                            BrowseSettingsPane(appState, settings, highlightedKey)
                        }

                        SettingsCategory.DATA -> item {
                            DataSettingsPane(appState, settings, highlightedKey)
                        }

                        SettingsCategory.SECURITY -> item {
                            SecuritySettingsPane(appState, settings, highlightedKey)
                        }

                        SettingsCategory.ADVANCED -> item {
                            AdvancedSettingsPane(appState, settings, highlightedKey)
                        }

                        SettingsCategory.ABOUT -> item {
                            AboutSettingsPane(appState, highlightedKey)
                        }
                    }
                }
                DesktopVerticalScrollbar(contentListState)
            }
        }
    }
}

@Composable
private fun HighlightableSection(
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
private fun AppearanceSettingsPane(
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
                        title = stringRes("pref_custom_theme_style", "Dynamic theme style"),
                        selectedValue = settings.coverBasedThemeStyle,
                        entries = ThemeStyle.entries.map { it to it.localizedLabel() },
                        onValueSelected = { st -> appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(coverBasedThemeStyle = st)) } },
                    )
                }
                ListPreferenceWidget(
                    title = stringRes("pref_custom_theme_style", "Custom theme style"),
                    selectedValue = settings.customThemeStyle,
                    entries = ThemeStyle.entries.map { it to it.localizedLabel() },
                    onValueSelected = { st -> appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(customThemeStyle = st)) } },
                )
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

@Composable
private fun AppLanguagePickerDialog(
    currentTag: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val languages = rememberSupportedAppLanguages()
    var filter by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val filtered = remember(languages, filter) {
        val q = filter.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) {
            languages
        } else {
            languages.filter { opt ->
                opt.displayName.lowercase(Locale.ROOT).contains(q) ||
                    (opt.localizedDisplayName?.lowercase(Locale.ROOT)?.contains(q) == true) ||
                    opt.langTag.lowercase(Locale.ROOT).contains(q)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringRes("pref_app_language", "App language"), fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.width(440.dp).heightIn(max = 460.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = filter,
                    onValueChange = { filter = it },
                    placeholder = { Text(stringRes("action_search_hint", "Search…")) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(filtered, key = { it.langTag }) { opt ->
                            val selected = opt.langTag.equals(currentTag, ignoreCase = true)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onSelect(opt.langTag) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                val isRtlLang = remember(opt.langTag) {
                                    LocaleManager.forLanguage(opt.langTag).isRtl
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = opt.displayName,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                        )
                                        if (isRtlLang) {
                                            Surface(
                                                color = MaterialTheme.colorScheme.secondaryContainer,
                                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                                shape = RoundedCornerShape(4.dp),
                                            ) {
                                                Text(
                                                    text = stringRes("desktop_rtl_badge", "RTL"),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                                )
                                            }
                                        }
                                    }
                                    if (!opt.localizedDisplayName.isNullOrBlank()) {
                                        Text(
                                            text = opt.localizedDisplayName,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }
                    DesktopVerticalScrollbar(listState)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringRes("action_close", "Close")) }
        },
    )
}

@Composable
private fun CustomThemeColorPickerDialog(
    initialArgb: Long,
    isDark: Boolean,
    amoled: Boolean,
    onConfirm: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val initR = ((initialArgb shr 16) and 0xFFL).toInt()
    val initG = ((initialArgb shr 8) and 0xFFL).toInt()
    val initB = (initialArgb and 0xFFL).toInt()
    val initHsv = remember(initialArgb) { rgbToHsv(initR, initG, initB) }

    var hue by remember { mutableFloatStateOf(initHsv[0]) }
    var sat by remember { mutableFloatStateOf(initHsv[1]) }
    var value by remember { mutableFloatStateOf(initHsv[2]) }
    var red by remember { mutableIntStateOf(initR) }
    var green by remember { mutableIntStateOf(initG) }
    var blue by remember { mutableIntStateOf(initB) }
    var hexInput by remember { mutableStateOf(String.format("#%02X%02X%02X", initR, initG, initB)) }
    var sliderTab by remember { mutableIntStateOf(0) } // 0 = HSV, 1 = RGB

    fun syncFromRgb(r: Int, g: Int, b: Int) {
        red = r.coerceIn(0, 255)
        green = g.coerceIn(0, 255)
        blue = b.coerceIn(0, 255)
        val hsv = rgbToHsv(red, green, blue)
        hue = hsv[0]
        sat = hsv[1]
        value = hsv[2]
        hexInput = String.format("#%02X%02X%02X", red, green, blue)
    }

    fun syncFromHsv(h: Float, s: Float, v: Float) {
        hue = h.coerceIn(0f, 360f)
        sat = s.coerceIn(0f, 1f)
        value = v.coerceIn(0f, 1f)
        val rgb = hsvToRgb(hue, sat, value)
        red = rgb[0]
        green = rgb[1]
        blue = rgb[2]
        hexInput = String.format("#%02X%02X%02X", red, green, blue)
    }

    val currentArgb = 0xFF000000L or (red.toLong() shl 16) or (green.toLong() shl 8) or blue.toLong()
    val previewScheme = remember(currentArgb, isDark, amoled) {
        resolveColorScheme(DesktopColorTheme.CUSTOM, isDark, isDark && amoled, currentArgb)
    }
    val scrollState = rememberScrollState()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringRes("pref_custom_color", "Custom theme color"), fontWeight = FontWeight.Bold) },
        text = {
            Box(modifier = Modifier.width(460.dp).heightIn(max = 520.dp)) {
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(scrollState).padding(end = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Live preview banner
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = previewScheme.surfaceContainer,
                        border = BorderStroke(1.dp, previewScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringRes("desktop_custom_color_preview", "Live preview"),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = previewScheme.onSurface,
                                    fontWeight = FontWeight.Bold,
                                )
                                Surface(
                                    color = previewScheme.primary,
                                    contentColor = previewScheme.onPrimary,
                                    shape = RoundedCornerShape(16.dp),
                                ) {
                                    Text(
                                        text = String.format("#%02X%02X%02X", red, green, blue),
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(
                                    previewScheme.primary,
                                    previewScheme.primaryContainer,
                                    previewScheme.secondary,
                                    previewScheme.tertiary,
                                ).forEach { swatch ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(22.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(swatch),
                                    )
                                }
                            }
                        }
                    }

                    // Preset circles
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        CUSTOM_COLOR_PRESETS.forEach { preset ->
                            val isSelected = (preset and 0xFFFFFFL) == (currentArgb and 0xFFFFFFL)
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(Color(preset.toInt()))
                                    .border(
                                        width = if (isSelected) 3.dp else 1.dp,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.onSurface
                                        } else {
                                            MaterialTheme.colorScheme.outlineVariant
                                        },
                                        shape = CircleShape,
                                    )
                                    .clickable {
                                        syncFromRgb(
                                            ((preset shr 16) and 0xFFL).toInt(),
                                            ((preset shr 8) and 0xFFL).toInt(),
                                            (preset and 0xFFL).toInt(),
                                        )
                                    },
                            )
                        }
                    }

                    // Mode toggle: HSV vs RGB
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = sliderTab == 0,
                            onClick = { sliderTab = 0 },
                            shape = SegmentedButtonDefaults.itemShape(0, 2),
                            label = { Text("HSV") },
                        )
                        SegmentedButton(
                            selected = sliderTab == 1,
                            onClick = { sliderTab = 1 },
                            shape = SegmentedButtonDefaults.itemShape(1, 2),
                            label = { Text("RGB") },
                        )
                    }

                    if (sliderTab == 0) {
                        ColorChannelSlider("H", "${hue.roundToInt()}°", hue, 0f..360f) {
                            syncFromHsv(it, sat, value)
                        }
                        ColorChannelSlider("S", "${(sat * 100).roundToInt()}%", sat, 0f..1f) {
                            syncFromHsv(hue, it, value)
                        }
                        ColorChannelSlider("V", "${(value * 100).roundToInt()}%", value, 0f..1f) {
                            syncFromHsv(hue, sat, it)
                        }
                    } else {
                        ColorChannelSlider(
                            stringRes("color_filter_r_value", "Red"),
                            "$red",
                            red.toFloat(),
                            0f..255f,
                        ) { syncFromRgb(it.roundToInt(), green, blue) }
                        ColorChannelSlider(
                            stringRes("color_filter_g_value", "Green"),
                            "$green",
                            green.toFloat(),
                            0f..255f,
                        ) { syncFromRgb(red, it.roundToInt(), blue) }
                        ColorChannelSlider(
                            stringRes("color_filter_b_value", "Blue"),
                            "$blue",
                            blue.toFloat(),
                            0f..255f,
                        ) { syncFromRgb(red, green, it.roundToInt()) }
                    }

                    OutlinedTextField(
                        value = hexInput,
                        onValueChange = { raw ->
                            hexInput = raw
                            val clean = raw.trim().removePrefix("#")
                            if (clean.length == 6) {
                                clean.toLongOrNull(16)?.let { parsed ->
                                    syncFromRgb(
                                        ((parsed shr 16) and 0xFFL).toInt(),
                                        ((parsed shr 8) and 0xFFL).toInt(),
                                        (parsed and 0xFFL).toInt(),
                                    )
                                }
                            }
                        },
                        label = { Text(stringRes("desktop_custom_color_hex", "Hex color")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                DesktopVerticalScrollbar(scrollState)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringRes("action_cancel", "Cancel")) }
        },
        confirmButton = {
            Button(onClick = { onConfirm(currentArgb) }) {
                Text(stringRes("desktop_apply", "Apply"))
            }
        },
    )
}

@Composable
private fun ColorChannelSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            Text(valueText, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
        )
    }
}

private fun rgbToHsv(r: Int, g: Int, b: Int): FloatArray {
    val rf = r / 255f
    val gf = g / 255f
    val bf = b / 255f
    val max = maxOf(rf, gf, bf)
    val min = minOf(rf, gf, bf)
    val delta = max - min
    val h = when {
        delta == 0f -> 0f
        max == rf -> 60f * (((gf - bf) / delta) % 6f)
        max == gf -> 60f * (((bf - rf) / delta) + 2f)
        else -> 60f * (((rf - gf) / delta) + 4f)
    }.let { if (it < 0f) it + 360f else it }
    val s = if (max == 0f) 0f else delta / max
    return floatArrayOf(h, s, max)
}

private fun hsvToRgb(h: Float, s: Float, v: Float): IntArray {
    val c = v * s
    val x = c * (1f - abs((h / 60f) % 2f - 1f))
    val m = v - c
    val (r1, g1, b1) = when {
        h < 60f -> Triple(c, x, 0f)
        h < 120f -> Triple(x, c, 0f)
        h < 180f -> Triple(0f, c, x)
        h < 240f -> Triple(0f, x, c)
        h < 300f -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    return intArrayOf(
        ((r1 + m) * 255f).roundToInt().coerceIn(0, 255),
        ((g1 + m) * 255f).roundToInt().coerceIn(0, 255),
        ((b1 + m) * 255f).roundToInt().coerceIn(0, 255),
    )
}

@Composable
private fun ThemePreviewCard(
    label: String,
    selected: Boolean,
    scheme: androidx.compose.material3.ColorScheme,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(114.dp).clickable(onClick = onClick),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().aspectRatio(9f / 16f),
            shape = RoundedCornerShape(17.dp),
            color = scheme.background,
            border = BorderStroke(
                width = if (selected) 4.dp else 1.dp,
                color = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                },
            ),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(scheme.surfaceContainer)
                        .padding(horizontal = 8.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Box(
                        modifier = Modifier
                            .width(42.dp)
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(scheme.onSurface.copy(alpha = 0.7f)),
                    )
                    if (selected) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = scheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f).padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.75f)
                            .aspectRatio(2f / 3f)
                            .clip(RoundedCornerShape(6.dp))
                            .background(scheme.surfaceVariant),
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(4.dp)
                                .clip(RoundedCornerShape(3.dp)),
                        ) {
                            Box(modifier = Modifier.size(width = 14.dp, height = 8.dp).background(scheme.tertiary))
                            Box(modifier = Modifier.size(width = 12.dp, height = 8.dp).background(scheme.secondary))
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.9f)
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(scheme.primary),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.6f)
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(scheme.onSurface.copy(alpha = 0.35f)),
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(scheme.surfaceContainerLow)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 18.dp, height = 8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(scheme.primaryContainer),
                    )
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(scheme.onSurfaceVariant.copy(alpha = 0.5f)),
                    )
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(scheme.onSurfaceVariant.copy(alpha = 0.5f)),
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            fontSize = 11.sp,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun LibrarySettingsPane(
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

@Composable
private fun PlayerSettingsPane(
    appState: DesktopAppState,
    settings: AppSettings,
    highlightedKey: String?,
) {
    val scope = rememberCoroutineScope()
    val strings = LocalStrings.current
    val libMpvStatus = remember { LibMpvLoader.load() }
    val detected = remember(settings.mpvPath) { appState.mpvController.detectPlayerBinary(settings.mpvPath) }
    var showMpvConfigEditor by remember { mutableStateOf(false) }
    var showCustomButtonsDialog by remember { mutableStateOf(false) }
    var hosterCacheRefresh by remember { mutableIntStateOf(0) }
    var torrentTestResult by remember { mutableStateOf("") }
    var testingTorrent by remember { mutableStateOf(false) }
    val totalHosterCacheBytes = remember(hosterCacheRefresh) {
        appState.extensionManager.hosterCache.totalSizeBytes()
    }

    Column {
        PreferenceGroupHeader("libmpv")
        HighlightableSection("player_decoder", highlightedKey) {
            Column {
                TextPreferenceWidget(
                    title = "libmpv",
                    subtitle = libMpvStatus.fold(
                        onSuccess = { "${it.version} (${it.source})" },
                        onFailure = { it.message ?: "Unavailable" },
                    ),
                    onClick = {},
                )
                ListPreferenceWidget(
                    title = stringRes("desktop_player_hwdec", "Hardware decoder"),
                    selectedValue = settings.playerHwDec,
                    entries = DecoderMode.entries.map { it to it.localizedLabel() },
                    onValueSelected = { mode -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerHwDec = mode)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_gpu_next_title", "Enable gpu-next"),
                    subtitle = stringRes("pref_gpu_next_subtitle", "A new video rendering backend"),
                    checked = settings.playerGpuNext,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerGpuNext = v)) } },
                )
                ListPreferenceWidget(
                    title = stringRes("pref_debanding_title", "Debanding"),
                    selectedValue = settings.playerDeband,
                    entries = DebandMode.entries.map { it to it.localizedLabel() },
                    onValueSelected = { mode -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerDeband = mode)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_deinterlace", "Deinterlace"),
                    checked = settings.playerDeinterlace,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerDeinterlace = v) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_interpolation", "Smooth motion (interpolation)"),
                    checked = settings.playerInterpolation,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerInterpolation = v) } },
                )
                ListPreferenceWidget(
                    title = stringRes("desktop_player_aspect_ratio", "Default aspect ratio"),
                    selectedValue = settings.playerAspect,
                    entries = PlayerAspectMode.entries.map { it to it.localizedLabel() },
                    onValueSelected = { mode -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerAspect = mode)) } },
                )
                ListPreferenceWidget(
                    title = stringRes("pref_hoster_cache_duration", "Hoster link cache duration"),
                    selectedValue = settings.hosterCacheDurationHours,
                    entries = listOf(
                        0 to stringRes("off", "Off"),
                        1 to "1h",
                        6 to "6h",
                        12 to "12h",
                        24 to "24h",
                        72 to "3d",
                        168 to "7d",
                    ),
                    onValueSelected = { h ->
                        appState.settingsStore.update { it.copy(hosterCacheDurationHours = h) }
                    },
                )
                TextPreferenceWidget(
                    title = stringRes("desktop_clear_hoster_cache", "Clear all link cache"),
                    subtitle = formatBytes(totalHosterCacheBytes),
                    onClick = {
                        appState.extensionManager.hosterCache.clearAll()
                        hosterCacheRefresh++
                        appState.showMessage(strings.getOrDefault("desktop_clear", "Cleared"))
                    },
                )
            }
        }
        HorizontalDivider()

        PreferenceGroupHeader("AniSkip & Playback")
        HighlightableSection("player_aniskip", highlightedKey) {
            Column {
                SwitchPreferenceWidget(
                    title = stringRes("desktop_autoplay_next", "Auto-play next episode"),
                    checked = settings.playerAutoPlayNext,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerAutoPlayNext = v)) } },
                )
                SliderPreferenceWidget(
                    title = stringRes("pref_progress_mark_as_seen", "Mark episode as seen at"),
                    value = settings.playerMarkSeenPercent.toFloat(),
                    valueRange = 50f..100f,
                    steps = 9,
                    valueLabel = "${settings.playerMarkSeenPercent}%",
                    onValueChange = { v ->
                        appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerMarkSeenPercent = v.toInt())) }
                    },
                )
                SliderPreferenceWidget(
                    title = stringRes("pref_intro_length", "Manual intro skip length"),
                    value = settings.playerSkipIntroLength.toFloat(),
                    valueRange = 30f..150f,
                    steps = 11,
                    valueLabel = "${settings.playerSkipIntroLength}s",
                    onValueChange = { v ->
                        appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerSkipIntroLength = v.toInt())) }
                    },
                )
                SwitchPreferenceWidget(
                    title = "AniSkip",
                    checked = settings.aniSkipEnabled,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(aniSkipEnabled = v)) } },
                )
                ListPreferenceWidget(
                    title = stringRes("desktop_skip_opening", "Opening skip mode"),
                    selectedValue = settings.openingSkipMode,
                    entries = SkipMode.entries.map { it to it.localizedLabel() },
                    onValueSelected = { mode -> appState.settingsStore.update { it.copy(openingSkipMode = mode) } },
                )
                ListPreferenceWidget(
                    title = stringRes("desktop_skip_ending", "Ending skip mode"),
                    selectedValue = settings.endingSkipMode,
                    entries = SkipMode.entries.map { it to it.localizedLabel() },
                    onValueSelected = { mode -> appState.settingsStore.update { it.copy(endingSkipMode = mode) } },
                )
                ListPreferenceWidget(
                    title = stringRes("desktop_skip_recap", "Recap skip mode"),
                    selectedValue = settings.recapSkipMode,
                    entries = SkipMode.entries.map { it to it.localizedLabel() },
                    onValueSelected = { mode -> appState.settingsStore.update { it.copy(recapSkipMode = mode) } },
                )
                SliderPreferenceWidget(
                    title = stringRes("desktop_skip_countdown", "Skip countdown"),
                    value = settings.skipCountdownSec.toFloat(),
                    valueRange = 1f..15f,
                    steps = 13,
                    valueLabel = "${settings.skipCountdownSec}s",
                    onValueChange = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(skipCountdownSec = v.toInt())) } },
                )
            }
        }
        HorizontalDivider()

        PreferenceGroupHeader("Cast / DLNA")
        HighlightableSection("player_cast", highlightedKey) {
            Column {
                SwitchPreferenceWidget(
                    title = stringRes("desktop_always_play_cast", "Always play on cast device"),
                    checked = settings.alwaysPlayOnCast,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(alwaysPlayOnCast = v)) } },
                )
                SliderPreferenceWidget(
                    title = stringRes("desktop_cast_default_speed", "Default cast playback speed"),
                    value = settings.castDefaultSpeed,
                    valueRange = 0.5f..2.0f,
                    steps = 5,
                    valueLabel = String.format(Locale.US, "%.2fx", settings.castDefaultSpeed),
                    onValueChange = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(castDefaultSpeed = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_cast_skip_av1_videos", "Avoid AV1 videos"),
                    checked = settings.castSkipAv1Videos,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(castSkipAv1Videos = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_cast_retry_other_server", "Retry episodes that fail"),
                    checked = settings.castRetryOtherServer,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(castRetryOtherServer = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_cast_queue_autoplay", "Auto-play cast queue"),
                    checked = settings.castQueueAutoplay,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(castQueueAutoplay = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_dlna_autoplay_next", "Auto-play next queued episode on DLNA"),
                    checked = settings.dlnaAutoplayNext,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(dlnaAutoplayNext = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_cast_tapped_episodes", "Cast tapped episodes"),
                    checked = settings.castTappedEpisodes,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(castTappedEpisodes = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_cast_keep_queue_on_drop", "Keep queue when connection drops"),
                    checked = settings.castKeepQueueOnDrop,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(castKeepQueueOnDrop = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_cast_remember_speed", "Remember cast speed"),
                    checked = settings.castRememberSpeed,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(castRememberSpeed = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_cast_server_auto_stop", "Stop local server when unused"),
                    checked = settings.castServerAutoStop,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(castServerAutoStop = v)) } },
                )
                ListPreferenceWidget(
                    title = stringRes("cast_send_current_video", "Cast send mode"),
                    selectedValue = settings.castSendMode,
                    entries = CastSendMode.entries.map { it to it.localizedLabel() },
                    onValueSelected = { mode -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(castSendMode = mode)) } },
                )
                EditTextPreferenceWidget(
                    title = stringRes("pref_cast_server_port", "Cast Server Port"),
                    value = settings.castServerPort.toString(),
                    onValueConfirm = { v ->
                        val p = v.filter { it.isDigit() }.toIntOrNull()?.coerceIn(0, 65535) ?: 0
                        appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(castServerPort = p)) }
                    },
                )
            }
        }
        HorizontalDivider()

        PreferenceGroupHeader(stringRes("desktop_subtitles", "Audio & Subtitles"))
        HighlightableSection("player_subs", highlightedKey) {
            Column {
                EditTextPreferenceWidget(
                    title = stringRes("desktop_preferred_audio", "Preferred audio languages"),
                    value = settings.playerPreferredAudioLang,
                    onValueConfirm = { v ->
                        appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerPreferredAudioLang = v.trim())) }
                    },
                )
                EditTextPreferenceWidget(
                    title = stringRes("desktop_preferred_subtitles", "Preferred subtitle languages"),
                    value = settings.playerPreferredSubLang,
                    onValueConfirm = { v ->
                        appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerPreferredSubLang = v.trim())) }
                    },
                )
                EditTextPreferenceWidget(
                    title = stringRes("desktop_sub_font", "Subtitle font"),
                    value = settings.playerSubFont,
                    placeholder = stringRes("label_default", "Default"),
                    onValueConfirm = { v ->
                        appState.settingsStore.update { it.copy(playerSubFont = v.trim()) }
                    },
                )
                SliderPreferenceWidget(
                    title = stringRes("desktop_subtitles_size", "Subtitle size"),
                    value = settings.playerSubSize.toFloat(),
                    valueRange = 20f..100f,
                    valueLabel = "${settings.playerSubSize}",
                    onValueChange = { v -> appState.settingsStore.update { it.copy(playerSubSize = v.toInt()) } },
                )
                SliderPreferenceWidget(
                    title = stringRes("desktop_sub_margin_y", "Subtitle vertical margin"),
                    value = settings.playerSubMarginY.toFloat(),
                    valueRange = 0f..100f,
                    valueLabel = "${settings.playerSubMarginY}px",
                    onValueChange = { v ->
                        appState.settingsStore.update { it.copy(playerSubMarginY = v.toInt()) }
                    },
                )
                SwitchPreferenceWidget(
                    title = stringRes("desktop_subtitles_bold", "Bold subtitles"),
                    checked = settings.playerSubBold,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerSubBold = v) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("desktop_subtitles_italic", "Italic subtitles"),
                    checked = settings.playerSubItalic,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerSubItalic = v) } },
                )
                SliderPreferenceWidget(
                    title = stringRes("desktop_subtitles_pos", "Vertical position"),
                    value = settings.playerSubPos.toFloat(),
                    valueRange = 50f..100f,
                    valueLabel = "${settings.playerSubPos}%",
                    onValueChange = { v -> appState.settingsStore.update { it.copy(playerSubPos = v.toInt()) } },
                )
                SliderPreferenceWidget(
                    title = stringRes("desktop_subtitles_border", "Border size"),
                    value = settings.playerSubBorderSize.toFloat(),
                    valueRange = 0f..8f,
                    steps = 7,
                    valueLabel = "${settings.playerSubBorderSize}",
                    onValueChange = { v -> appState.settingsStore.update { it.copy(playerSubBorderSize = v.toInt()) } },
                )
                EditTextPreferenceWidget(
                    title = stringRes("desktop_custom_color_hex", "Subtitle text color (#AARRGGBB)"),
                    value = settings.playerSubColor,
                    onValueConfirm = { v ->
                        appState.settingsStore.update { it.copy(playerSubColor = v.trim().ifBlank { "#FFFFFFFF" }) }
                    },
                )
                EditTextPreferenceWidget(
                    title = stringRes("desktop_sub_border_color", "Border color"),
                    value = settings.playerSubBorderColor,
                    onValueConfirm = { v ->
                        appState.settingsStore.update {
                            it.copy(playerSubBorderColor = v.trim().ifBlank { "#FF000000" })
                        }
                    },
                )
                SliderPreferenceWidget(
                    title = stringRes("desktop_sub_bg_alpha", "Background box opacity"),
                    value = settings.playerSubBgAlpha.toFloat(),
                    valueRange = 0f..255f,
                    valueLabel = "${(settings.playerSubBgAlpha * 100 / 255)}%",
                    onValueChange = { v -> appState.settingsStore.update { it.copy(playerSubBgAlpha = v.toInt()) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("desktop_sub_override_ass", "Override ASS/SSA styles"),
                    checked = settings.playerSubOverrideAss,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerSubOverrideAss = v) } },
                )
                EditTextPreferenceWidget(
                    title = stringRes("pref_audio_channels", "Audio channels"),
                    value = settings.playerAudioChannels,
                    onValueConfirm = { v ->
                        val clean = v.trim().ifBlank { "auto-safe" }
                        appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerAudioChannels = clean)) }
                    },
                )
                SliderPreferenceWidget(
                    title = stringRes("desktop_audio_volume_max", "Max volume boost"),
                    value = settings.playerVolumeMax.toFloat(),
                    valueRange = 100f..200f,
                    steps = 9,
                    valueLabel = "${settings.playerVolumeMax}%",
                    onValueChange = { v ->
                        appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerVolumeMax = v.toInt())) }
                    },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_audio_pitch_correction_title", "Audio pitch correction"),
                    checked = settings.playerAudioPitchCorrection,
                    onCheckedChanged = { v ->
                        appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerAudioPitchCorrection = v)) }
                    },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_player_subtitle_black_bars", "Render subtitles on black bars"),
                    checked = settings.playerSubBlackBars,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerSubBlackBars = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_preserve_watching_position", "Preserve watch position on seen episodes"),
                    checked = settings.preserveWatchingPosition,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(preserveWatchingPosition = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_remember_volume", "Remember volume"),
                    checked = settings.rememberPlayerVolume,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(rememberPlayerVolume = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_remember_track_choices", "Remember track choices"),
                    checked = settings.rememberTrackChoices,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(rememberTrackChoices = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("player_hoster_switching", "Switch hoster on error"),
                    checked = settings.hostersSwitchOnError,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(hostersSwitchOnError = v)) } },
                )
                SwitchPreferenceWidget(
                    title = "${stringRes("no_hosters", "Hosters")} (${stringRes("label_library_update_errors", "Errors")})",
                    checked = settings.hostersShowFailure,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(hostersShowFailure = v)) } },
                )
                SwitchPreferenceWidget(
                    title = "${stringRes("no_hosters", "Hosters")} (Empty)",
                    checked = settings.hostersShowEmpty,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(hostersShowEmpty = v)) } },
                )
                SliderPreferenceWidget(
                    title = stringRes("pref_video_cache_size", "Video cache size (MB)"),
                    value = settings.videoCacheSizeMb.toFloat(),
                    valueRange = 64f..2048f,
                    valueLabel = "${settings.videoCacheSizeMb} MB",
                    onValueChange = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(videoCacheSizeMb = v.toInt())) } },
                )
                SliderPreferenceWidget(
                    title = stringRes("pref_player_time_to_disappear", "Hide controls delay (s)"),
                    value = settings.playerTimeToDisappearSec.toFloat(),
                    valueRange = 1f..10f,
                    steps = 8,
                    valueLabel = "${settings.playerTimeToDisappearSec}s",
                    onValueChange = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerTimeToDisappearSec = v.toInt())) } },
                )
                EditTextPreferenceWidget(
                    title = stringRes("pref_player_audio_default_language", "Default audio language"),
                    value = settings.playerAudioDefaultLanguage,
                    onValueConfirm = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerAudioDefaultLanguage = v.trim())) } },
                )
                EditTextPreferenceWidget(
                    title = "${stringRes("pref_player_subtitle", "Subtitles")} (whitelist)",
                    value = settings.playerSubWhitelist,
                    onValueConfirm = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerSubWhitelist = v.trim())) } },
                )
                EditTextPreferenceWidget(
                    title = "${stringRes("pref_player_subtitle", "Subtitles")} (blacklist)",
                    value = settings.playerSubBlacklist,
                    onValueConfirm = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerSubBlacklist = v.trim())) } },
                )
                ListPreferenceWidget(
                    title = stringRes("pref_left_double_tap", "Double tap (left)"),
                    selectedValue = settings.playerLeftDoubleTap,
                    entries = PlayerTapAction.entries.map { it to it.localizedLabel() },
                    onValueSelected = { act -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerLeftDoubleTap = act)) } },
                )
                ListPreferenceWidget(
                    title = stringRes("pref_right_double_tap", "Double tap (right)"),
                    selectedValue = settings.playerRightDoubleTap,
                    entries = PlayerTapAction.entries.map { it to it.localizedLabel() },
                    onValueSelected = { act -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerRightDoubleTap = act)) } },
                )
                ListPreferenceWidget(
                    title = stringRes("pref_media_previous", "Media key: Previous"),
                    selectedValue = settings.playerMediaPrevAction,
                    entries = PlayerTapAction.entries.map { it to it.localizedLabel() },
                    onValueSelected = { act -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerMediaPrevAction = act)) } },
                )
                ListPreferenceWidget(
                    title = stringRes("pref_media_playpause", "Media key: Play / Pause"),
                    selectedValue = settings.playerMediaPlayPauseAction,
                    entries = PlayerTapAction.entries.map { it to it.localizedLabel() },
                    onValueSelected = { act -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerMediaPlayPauseAction = act)) } },
                )
                ListPreferenceWidget(
                    title = stringRes("pref_media_next", "Media key: Next"),
                    selectedValue = settings.playerMediaNextAction,
                    entries = PlayerTapAction.entries.map { it to it.localizedLabel() },
                    onValueSelected = { act -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerMediaNextAction = act)) } },
                )
                TextPreferenceWidget(
                    title = stringRes("pref_mpv_user_files", "Use user MPV files"),
                    subtitle = settings.playerMpvUserFilesDir.ifBlank { stringRes("pref_mpv_user_files_summary", "Select mpv-config folder") },
                    onClick = {
                        pickDirectoryAsync("mpv-config") { dir ->
                            if (dir != null) {
                                appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerMpvUserFilesDir = dir.absolutePath)) }
                            }
                        }
                    },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_remember_brightness", "Remember brightness"),
                    checked = settings.rememberPlayerBrightness,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(rememberPlayerBrightness = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_remember_last_video", "Remember last server of each episode"),
                    checked = settings.rememberLastVideo,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(rememberLastVideo = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_play_finished_download", "Play downloads once finished"),
                    checked = settings.playFinishedDownload,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playFinishedDownload = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_treat_early_end_as_error", "Treat early end as error"),
                    checked = settings.treatEarlyEndAsError,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(treatEarlyEndAsError = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_preload_next_episode", "Preload next episode"),
                    checked = settings.preloadNextEpisode,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(preloadNextEpisode = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_clear_video_cache_when_done", "Clear episode video cache when done"),
                    checked = settings.clearVideoCacheWhenDone,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(clearVideoCacheWhenDone = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_fast_video_start", "Fast video start"),
                    checked = settings.fastVideoStart,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(fastVideoStart = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_retry_failed_video_parts", "Retry failed video parts"),
                    checked = settings.retryFailedVideoParts,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(retryFailedVideoParts = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_prefetch_video_segments", "Prefetch HLS video segments"),
                    checked = settings.prefetchVideoSegments,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(prefetchVideoSegments = v)) } },
                )
                SliderPreferenceWidget(
                    title = stringRes("pref_player_buffer", "Memory buffer (MB)"),
                    value = settings.playerBufferMb.toFloat(),
                    valueRange = 16f..512f,
                    valueLabel = "${settings.playerBufferMb} MB",
                    onValueChange = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerBufferMb = v.toInt())) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_player_hide_controls", "Hide controls when opening player"),
                    checked = settings.playerHideControls,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerHideControls = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_controls_display_volume_percentage", "Display volume as percentage"),
                    checked = settings.playerDisplayVolumePercent,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerDisplayVolumePercent = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_reduce_motion", "Reduce player animation"),
                    checked = settings.playerReduceMotion,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerReduceMotion = v)) } },
                )
                SliderPreferenceWidget(
                    title = stringRes("pref_panel_opacity", "Panel opacity"),
                    value = settings.playerPanelOpacity.toFloat(),
                    valueRange = 40f..255f,
                    valueLabel = "${(settings.playerPanelOpacity * 100 / 255)}%",
                    onValueChange = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerPanelOpacity = v.toInt())) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_disable_aniskip_chapter", "Disable AniSkip if chapters exist"),
                    checked = settings.disableAniSkipWithChapters,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(disableAniSkipWithChapters = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_try_hw", "Try hardware decoding"),
                    checked = settings.playerTryHw,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerTryHw = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_use_yuv420p_title", "Use YUV420P pixel format"),
                    checked = settings.playerUseYuv420p,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerUseYuv420p = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_detect_op_ed", "Detect openings/endings (experimental)"),
                    checked = settings.playerDetectOpEd,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerDetectOpEd = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_player_smooth_seek", "Precise seeking"),
                    checked = settings.playerSmoothSeek,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerSmoothSeek = v)) } },
                )
                ListPreferenceWidget(
                    title = stringRes("pref_skip_length", "Double tap to skip length"),
                    selectedValue = settings.playerSkipLengthSec,
                    entries = listOf(3, 5, 10, 15, 20, 30).map { it to "${it}s" },
                    onValueSelected = { sec -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerSkipLengthSec = sec)) } },
                )
                ListPreferenceWidget(
                    title = stringRes("pref_center_double_tap", "Double tap (center)"),
                    selectedValue = settings.playerCenterDoubleTap,
                    entries = PlayerTapAction.entries.map { it to it.localizedLabel() },
                    onValueSelected = { act -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerCenterDoubleTap = act)) } },
                )
            }
        }
        HorizontalDivider()

        PreferenceGroupHeader(stringRes("desktop_mpv_config_editor", "mpv.conf & input.conf"))
        HighlightableSection("player_mpv_conf", highlightedKey) {
            Column {
                SwitchPreferenceWidget(
                    title = stringRes("pref_always_use_external_player", "Always use external player"),
                    checked = settings.useExternalPlayerByDefault,
                    onCheckedChanged = { v ->
                        appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(useExternalPlayerByDefault = v)) }
                    },
                )
                SwitchPreferenceWidget(
                    title = stringRes("desktop_mpv_conf_enable", "Apply mpv.conf & input.conf"),
                    checked = settings.mpvConfEnabled,
                    onCheckedChanged = { v ->
                        appState.settingsStore.update { it.copy(mpvConfEnabled = v) }
                    },
                )
                TextPreferenceWidget(
                    title = stringRes("desktop_mpv_config_editor", "mpv.conf / input.conf Editor"),
                    subtitle = appState.paths.rootDir.absolutePath,
                    icon = Icons.Default.Code,
                    onClick = { showMpvConfigEditor = true },
                )
                TextPreferenceWidget(
                    title = stringRes("pref_player_custom_button", "Custom player buttons"),
                    onClick = { showCustomButtonsDialog = true },
                )
                TextPreferenceWidget(
                    title = stringRes("pref_external_player_preference", "External mpv executable"),
                    subtitle = settings.mpvPath.ifBlank { "${detected.kind.name} (${detected.executable ?: "PATH"})" },
                    onClick = {
                        pickFileAsync("mpv.exe", listOf("exe")) { f ->
                            if (f != null) {
                                appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(mpvPath = f.absolutePath)) }
                            }
                        }
                    },
                )
                EditTextPreferenceWidget(
                    title = "${stringRes("pref_mpv_conf", "mpv")} (args)",
                    value = settings.mpvExtraArgs,
                    onValueConfirm = { v -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(mpvExtraArgs = v.trim())) } },
                )
            }
        }
        HorizontalDivider()

        PreferenceGroupHeader(stringRes("pref_category_torrentserver", "TorrentServer Preferences"))
        HighlightableSection("player_torrent", highlightedKey) {
            Column {
                SwitchPreferenceWidget(
                    title = stringRes("pref_player_torrents_enable", "Enable TorrServer"),
                    checked = settings.torrentServerEnabled,
                    onCheckedChanged = { v ->
                        appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(torrentServerEnabled = v)) }
                    },
                )
                EditTextPreferenceWidget(
                    title = stringRes("desktop_torrent_host", "TorrServer host"),
                    value = settings.torrentServerHost,
                    placeholder = "http://127.0.0.1",
                    enabled = settings.torrentServerEnabled,
                    onValueConfirm = { v ->
                        appState.settingsStore.update {
                            it.copy(playerExtra = it.playerExtra.copy(torrentServerHost = v.trim().ifBlank { "http://127.0.0.1" }))
                        }
                    },
                )
                EditTextPreferenceWidget(
                    title = stringRes("pref_player_torrents_port", "TorrServer port"),
                    value = settings.torrentServerPort.toString(),
                    placeholder = "8090",
                    enabled = settings.torrentServerEnabled,
                    onValueConfirm = { v ->
                        val parsed = v.filter { it.isDigit() }.toIntOrNull()?.coerceIn(1, 65535) ?: 8090
                        appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(torrentServerPort = parsed)) }
                    },
                )
                EditTextPreferenceWidget(
                    title = stringRes("username", "Username"),
                    value = settings.torrentServerUsername,
                    enabled = settings.torrentServerEnabled,
                    onValueConfirm = { v ->
                        appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(torrentServerUsername = v.trim())) }
                    },
                )
                EditTextPreferenceWidget(
                    title = stringRes("password", "Password"),
                    value = settings.torrentServerPassword,
                    isPassword = true,
                    enabled = settings.torrentServerEnabled,
                    onValueConfirm = { v ->
                        appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(torrentServerPassword = v)) }
                    },
                )
                SliderPreferenceWidget(
                    title = stringRes("desktop_torrent_cache_mb", "Cache size (MB)"),
                    value = settings.torrentServerCacheSizeMb.toFloat(),
                    valueRange = 16f..512f,
                    valueLabel = "${settings.torrentServerCacheSizeMb} MB",
                    enabled = settings.torrentServerEnabled,
                    onValueChange = { v ->
                        appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(torrentServerCacheSizeMb = v.toInt())) }
                    },
                )
                SwitchPreferenceWidget(
                    title = stringRes("desktop_torrent_preload", "Preload torrent before playing"),
                    checked = settings.torrentServerPreloadEnabled,
                    enabled = settings.torrentServerEnabled,
                    onCheckedChanged = { v ->
                        appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(torrentServerPreloadEnabled = v)) }
                    },
                )
                SliderPreferenceWidget(
                    title = stringRes("desktop_torrent_preload_pct", "Preload percent"),
                    value = settings.torrentServerPreloadPercent.toFloat(),
                    valueRange = 1f..25f,
                    steps = 23,
                    valueLabel = "${settings.torrentServerPreloadPercent}%",
                    enabled = settings.torrentServerEnabled && settings.torrentServerPreloadEnabled,
                    onValueChange = { v ->
                        appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(torrentServerPreloadPercent = v.toInt())) }
                    },
                )
                EditTextPreferenceWidget(
                    title = stringRes("pref_torrent_trackers", "Torrent Trackers"),
                    value = settings.torrentTrackers,
                    enabled = settings.torrentServerEnabled,
                    onValueConfirm = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(torrentTrackers = v.trim())) } },
                )
                ListPreferenceWidget(
                    title = stringRes("pref_player_torrents_proxy_mode", "Proxy mode"),
                    selectedValue = settings.torrentProxyMode,
                    entries = TorrentProxyMode.entries.map { it to it.localizedLabel() },
                    enabled = settings.torrentServerEnabled,
                    onValueSelected = { mode -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(torrentProxyMode = mode)) } },
                )
                EditTextPreferenceWidget(
                    title = stringRes("pref_player_torrents_proxy_url", "Proxy URL"),
                    value = settings.torrentProxyUrl,
                    placeholder = "socks5://127.0.0.1:1080",
                    enabled = settings.torrentServerEnabled && settings.torrentProxyMode != TorrentProxyMode.NONE,
                    onValueConfirm = { v -> appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(torrentProxyUrl = v.trim())) } },
                )
                TextPreferenceWidget(
                    title = if (testingTorrent) {
                        stringRes("loading", "Testing…")
                    } else {
                        stringRes("desktop_torrent_test_connection", "Test TorrServer connection")
                    },
                    subtitle = torrentTestResult.ifBlank {
                        TorrentServerConfig.fromSettings(settings).baseUrl
                    },
                    enabled = settings.torrentServerEnabled && !testingTorrent,
                    onClick = {
                        scope.launch {
                            testingTorrent = true
                            torrentTestResult = strings.getOrDefault("desktop_torrent_connecting", "Connecting…")
                            val cfg = TorrentServerConfig.fromSettings(settings)
                            val res = withContext(Dispatchers.IO) {
                                TorrentStreamService(appState.networkHelper.client).testConnection(cfg)
                            }
                            torrentTestResult = res.fold(
                                onSuccess = {
                                    "${strings.getOrDefault("desktop_torrent_test_ok", "Connected")}: $it"
                                },
                                onFailure = {
                                    "${strings.getOrDefault("desktop_torrent_test_fail", "Failed")}: ${it.message}"
                                },
                            )
                            testingTorrent = false
                        }
                    },
                )
            }
        }
    }

    if (showMpvConfigEditor) {
        val configDir = remember { MpvConfigManager.mpvConfigDir(appState.paths.rootDir) }
        MpvConfigEditorDialog(
            initialMpvConf = settings.mpvConfContent,
            initialInputConf = settings.mpvInputConfContent,
            mpvConfEnabled = settings.mpvConfEnabled,
            configDir = configDir,
            onDismiss = { showMpvConfigEditor = false },
            onSave = { mpvConf, inputConf, enabled ->
                appState.settingsStore.update {
                    it.copy(
                        mpvConfContent = mpvConf,
                        mpvInputConfContent = inputConf,
                        mpvConfEnabled = enabled,
                    )
                }
                runCatching {
                    MpvConfigManager.saveMpvConf(configDir, mpvConf)
                    MpvConfigManager.saveInputConf(configDir, inputConf)
                }
                showMpvConfigEditor = false
                appState.showMessage(strings.getOrDefault("action_save", "Saved"))
            },
        )
    }

    if (showCustomButtonsDialog) {
        CustomButtonsManagerDialog(appState) { showCustomButtonsDialog = false }
    }
}

@Composable
private fun ReaderSettingsPane(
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

@Composable
private fun DownloadsSettingsPane(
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

@Composable
private fun TrackersSettingsPane(
    appState: DesktopAppState,
    settings: AppSettings,
    highlightedKey: String?,
) {
    val scope = rememberCoroutineScope()
    val strings = LocalStrings.current
    var anilistToken by remember { mutableStateOf("") }
    var malCode by remember { mutableStateOf("") }
    var kitsuEmail by remember { mutableStateOf("") }
    var kitsuPass by remember { mutableStateOf("") }
    var shikimoriToken by remember { mutableStateOf("") }
    var bangumiToken by remember { mutableStateOf("") }
    var muUser by remember { mutableStateOf("") }
    var muPass by remember { mutableStateOf("") }
    var simklToken by remember { mutableStateOf("") }
    var traktToken by remember { mutableStateOf("") }
    var hikkaToken by remember { mutableStateOf("") }
    var comickToken by remember { mutableStateOf("") }
    var mangaBakaToken by remember { mutableStateOf("") }
    var komgaUrl by remember(settings.komgaUrl) { mutableStateOf(settings.komgaUrl) }
    var komgaUser by remember(settings.komgaUsername) { mutableStateOf(settings.komgaUsername) }
    var komgaPass by remember(settings.komgaPassword) { mutableStateOf(settings.komgaPassword) }
    var kavitaUrl by remember(settings.kavitaUrl) { mutableStateOf(settings.kavitaUrl) }
    var kavitaApiKey by remember(settings.kavitaApiKey) { mutableStateOf(settings.kavitaApiKey) }
    var kavitaUser by remember(settings.kavitaUsername) { mutableStateOf(settings.kavitaUsername) }
    var suwayomiUrl by remember(settings.suwayomiUrl) { mutableStateOf(settings.suwayomiUrl) }
    var suwayomiUser by remember(settings.suwayomiUsername) { mutableStateOf(settings.suwayomiUsername) }
    var suwayomiPass by remember(settings.suwayomiPassword) { mutableStateOf(settings.suwayomiPassword) }
    var jellyfinUrl by remember(settings.jellyfinUrl) { mutableStateOf(settings.jellyfinUrl) }
    var jellyfinApiKey by remember(settings.jellyfinApiKey) { mutableStateOf(settings.jellyfinApiKey) }
    var jellyfinUserId by remember(settings.jellyfinUserId) { mutableStateOf(settings.jellyfinUserId) }
    var jellyfinUser by remember(settings.jellyfinUsername) { mutableStateOf(settings.jellyfinUsername) }
    var tmdbKey by remember(settings.tmdbApiKey) { mutableStateOf(settings.tmdbApiKey) }

    Column {
        HighlightableSection("trackers_sync", highlightedKey) {
            Column {
                PreferenceGroupHeader(stringRes("pref_category_general", "General"))
                SwitchPreferenceWidget(
                    title = stringRes("pref_auto_update_manga_sync", "Update progress automatically"),
                    checked = settings.autoSyncTrackers,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(autoSyncTrackers = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_auto_update_manga_on_mark_read", "Update progress when marked read/watched"),
                    checked = settings.autoUpdateMangaOnMarkRead,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(autoUpdateMangaOnMarkRead = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_track_on_add_library", "Open track menu on adding to library"),
                    checked = settings.trackOnAddLibrary,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(trackOnAddLibrary = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_show_next_episode_airing_time", "Show next episode airing time"),
                    checked = settings.showNextEpisodeAiringTime,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(showNextEpisodeAiringTime = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_tracking_sync_enhanced", "Sync progress from enhanced trackers"),
                    checked = settings.trackingSyncEnhanced,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(trackingSyncEnhanced = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_smart_sync_tracker", "Smart sync seasons"),
                    checked = settings.smartSyncTracker,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(smartSyncTracker = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_show_cast", "Show cast & credits (TMDB)"),
                    checked = settings.showCastRow,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(libraryExtra = it.libraryExtra.copy(showCastRow = v)) } },
                )
            }
        }
        HorizontalDivider()

        SettingsGroupBlock("AniList") {
            TrackerStatusRow(settings.anilistUsername.ifBlank { null }) {
                appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(anilistToken = "", anilistUsername = "")) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = { openUrlInBrowser(appState.aniListService.authUrl()) }) {
                    Text(stringRes("desktop_oauth_label", "OAuth"))
                }
                OutlinedTextField(
                    value = anilistToken,
                    onValueChange = { anilistToken = it },
                    label = { Text("AniList (${stringRes("desktop_api_key", "Token")})") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = {
                        scope.launch {
                            runCatching {
                                val user = appState.aniListService.fetchCurrentUser(anilistToken.trim())
                                appState.settingsStore.update {
                                    it.copy(appExtra = it.appExtra.copy(anilistToken = anilistToken.trim(), anilistUsername = user))
                                }
                                anilistToken = ""
                                appState.showMessage("AniList: $user")
                            }.onFailure { appState.showMessage("AniList: ${it.message}") }
                        }
                    },
                    enabled = anilistToken.isNotBlank(),
                ) { Text(stringRes("action_ok", "OK")) }
            }
        }

        SettingsGroupBlock("MyAnimeList") {
            TrackerStatusRow(settings.malUsername.ifBlank { null }) {
                appState.settingsStore.update {
                    it.copy(appExtra = it.appExtra.copy(malAccessToken = "", malRefreshToken = "", malUsername = ""))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = { openUrlInBrowser(appState.malService.createAuthUrl()) }) {
                    Text(stringRes("desktop_oauth_label", "OAuth"))
                }
                OutlinedTextField(
                    value = malCode,
                    onValueChange = { malCode = it },
                    label = { Text("MAL (${stringRes("desktop_oauth_label", "OAuth")})") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = {
                        scope.launch {
                            runCatching {
                                val tokens = appState.malService.exchangeCode(malCode.trim())
                                val user = appState.malService.getCurrentUser(tokens.accessToken)
                                appState.settingsStore.update {
                                    it.copy(appExtra = it.appExtra.copy(malAccessToken = tokens.accessToken, malRefreshToken = tokens.refreshToken, malUsername = user))
                                }
                                malCode = ""
                                appState.showMessage("MAL: $user")
                            }.onFailure { appState.showMessage("MAL: ${it.message}") }
                        }
                    },
                    enabled = malCode.isNotBlank(),
                ) { Text(stringRes("action_ok", "OK")) }
            }
        }

        SettingsGroupBlock("Kitsu") {
            TrackerStatusRow(settings.kitsuUsername.ifBlank { null }) {
                appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(kitsuToken = "", kitsuUsername = "")) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = kitsuEmail,
                    onValueChange = { kitsuEmail = it },
                    label = { Text(stringRes("username", "Email")) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = kitsuPass,
                    onValueChange = { kitsuPass = it },
                    label = { Text(stringRes("password", "Password")) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = {
                        scope.launch {
                            runCatching {
                                val user = appState.trackerManager.loginKitsu(kitsuEmail, kitsuPass)
                                kitsuPass = ""
                                appState.showMessage("Kitsu: $user")
                            }.onFailure { appState.showMessage("Kitsu error: ${it.message}") }
                        }
                    },
                    enabled = kitsuEmail.isNotBlank() && kitsuPass.isNotBlank(),
                ) { Text(stringRes("login", "Log in")) }
            }
        }

        SettingsGroupBlock("Shikimori") {
            TokenTrackerSection(
                connectedName = settings.shikimoriUsername.ifBlank {
                    if (settings.shikimoriToken.isNotBlank()) "Connected" else null
                },
                tokenInput = shikimoriToken,
                onTokenChange = { shikimoriToken = it },
                placeholder = "Shikimori Bearer token",
                onSave = {
                    val tok = shikimoriToken.trim()
                    appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(shikimoriToken = tok, shikimoriUsername = "Shikimori")) }
                    shikimoriToken = ""
                    appState.showMessage(strings.getOrDefault("action_save", "Saved"))
                },
                onLogout = { appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(shikimoriToken = "", shikimoriUsername = "")) } },
            )
        }

        SettingsGroupBlock("Bangumi") {
            TokenTrackerSection(
                connectedName = settings.bangumiUsername.ifBlank {
                    if (settings.bangumiToken.isNotBlank()) "Connected" else null
                },
                tokenInput = bangumiToken,
                onTokenChange = { bangumiToken = it },
                placeholder = "Bangumi Access token",
                onSave = {
                    val tok = bangumiToken.trim()
                    appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(bangumiToken = tok, bangumiUsername = "Bangumi")) }
                    bangumiToken = ""
                    appState.showMessage(strings.getOrDefault("action_save", "Saved"))
                },
                onLogout = { appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(bangumiToken = "", bangumiUsername = "")) } },
            )
        }

        SettingsGroupBlock("MangaUpdates") {
            TrackerStatusRow(settings.mangaUpdatesUsername.ifBlank { null }) {
                appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(mangaUpdatesToken = "", mangaUpdatesUsername = "")) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = muUser,
                    onValueChange = { muUser = it },
                    label = { Text(stringRes("username", "Username")) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = muPass,
                    onValueChange = { muPass = it },
                    label = { Text(stringRes("password", "Password")) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = {
                        scope.launch {
                            runCatching {
                                val user = appState.trackerManager.loginMangaUpdates(muUser, muPass)
                                muPass = ""
                                appState.showMessage("MangaUpdates: $user")
                            }.onFailure { appState.showMessage("MangaUpdates error: ${it.message}") }
                        }
                    },
                    enabled = muUser.isNotBlank() && muPass.isNotBlank(),
                ) { Text(stringRes("login", "Log in")) }
            }
        }

        SettingsGroupBlock("Simkl") {
            TokenTrackerSection(
                connectedName = settings.simklUsername.ifBlank {
                    if (settings.simklToken.isNotBlank()) "Connected" else null
                },
                tokenInput = simklToken,
                onTokenChange = { simklToken = it },
                placeholder = "Simkl Access token",
                onSave = {
                    val tok = simklToken.trim()
                    appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(simklToken = tok, simklUsername = "Simkl")) }
                    simklToken = ""
                    appState.showMessage(strings.getOrDefault("action_save", "Saved"))
                },
                onLogout = { appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(simklToken = "", simklUsername = "")) } },
            )
        }

        SettingsGroupBlock("Trakt") {
            TokenTrackerSection(
                connectedName = settings.traktUsername.ifBlank {
                    if (settings.traktToken.isNotBlank()) "Connected" else null
                },
                tokenInput = traktToken,
                onTokenChange = { traktToken = it },
                placeholder = "Trakt Access token",
                onSave = {
                    val tok = traktToken.trim()
                    appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(traktToken = tok, traktUsername = "Trakt")) }
                    traktToken = ""
                    appState.showMessage(strings.getOrDefault("action_save", "Saved"))
                },
                onLogout = { appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(traktToken = "", traktUsername = "")) } },
            )
        }

        SettingsGroupBlock("Hikka") {
            TokenTrackerSection(
                connectedName = settings.hikkaUsername.ifBlank {
                    if (settings.hikkaToken.isNotBlank()) "Connected" else null
                },
                tokenInput = hikkaToken,
                onTokenChange = { hikkaToken = it },
                placeholder = "Hikka Auth token",
                onSave = {
                    val tok = hikkaToken.trim()
                    appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(hikkaToken = tok, hikkaUsername = "Hikka")) }
                    hikkaToken = ""
                    appState.showMessage(strings.getOrDefault("action_save", "Saved"))
                },
                onLogout = { appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(hikkaToken = "", hikkaUsername = "")) } },
            )
        }

        SettingsGroupBlock("TMDB") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = tmdbKey,
                    onValueChange = { tmdbKey = it },
                    label = { Text("TMDB ${stringRes("desktop_api_key", "API Key")} (v3)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = {
                        appState.settingsStore.update {
                            it.copy(appExtra = it.appExtra.copy(tmdbApiKey = tmdbKey.trim()), enableTmdb = tmdbKey.isNotBlank())
                        }
                        appState.refreshHomeTrends()
                        appState.showMessage(strings.getOrDefault("action_save", "Saved"))
                    },
                ) { Text(stringRes("action_save", "Save")) }
            }
        }

        SettingsGroupBlock("Comick") {
            TokenTrackerSection(
                connectedName = settings.comickUsername.ifBlank {
                    if (settings.comickToken.isNotBlank()) "Connected" else null
                },
                tokenInput = comickToken,
                onTokenChange = { comickToken = it },
                placeholder = "Comick API token",
                onSave = {
                    val tok = comickToken.trim()
                    appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(comickToken = tok, comickUsername = "Comick")) }
                    comickToken = ""
                    appState.showMessage(strings.getOrDefault("action_save", "Saved"))
                },
                onLogout = { appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(comickToken = "", comickUsername = "")) } },
            )
        }

        SettingsGroupBlock("MangaBaka") {
            TokenTrackerSection(
                connectedName = settings.mangaBakaUsername.ifBlank {
                    if (settings.mangaBakaToken.isNotBlank()) "Connected" else null
                },
                tokenInput = mangaBakaToken,
                onTokenChange = { mangaBakaToken = it },
                placeholder = "MangaBaka Bearer token",
                onSave = {
                    val tok = mangaBakaToken.trim()
                    appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(mangaBakaToken = tok, mangaBakaUsername = "MangaBaka")) }
                    mangaBakaToken = ""
                    appState.showMessage(strings.getOrDefault("action_save", "Saved"))
                },
                onLogout = { appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(mangaBakaToken = "", mangaBakaUsername = "")) } },
            )
        }

        SettingsGroupBlock("Komga") {
            TrackerStatusRow(settings.komgaUsername.ifBlank { settings.komgaUrl.ifBlank { null } }) {
                appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(komgaUrl = "", komgaUsername = "", komgaPassword = "")) }
            }
            OutlinedTextField(
                value = komgaUrl,
                onValueChange = { komgaUrl = it },
                label = { Text(stringRes("desktop_server_url", "Server URL")) },
                placeholder = { Text("http://localhost:25600") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = komgaUser,
                    onValueChange = { komgaUser = it },
                    label = { Text(stringRes("username", "Username")) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = komgaPass,
                    onValueChange = { komgaPass = it },
                    label = { Text(stringRes("password", "Password")) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = {
                        appState.settingsStore.update {
                            it.copy(appExtra = it.appExtra.copy(komgaUrl = komgaUrl.trim().trimEnd('/'), komgaUsername = komgaUser.trim(), komgaPassword = komgaPass))
                        }
                        appState.showMessage(strings.getOrDefault("action_save", "Saved"))
                    },
                    enabled = komgaUrl.isNotBlank(),
                ) { Text(stringRes("action_save", "Save")) }
            }
        }

        SettingsGroupBlock("Kavita") {
            TrackerStatusRow(settings.kavitaUsername.ifBlank { settings.kavitaUrl.ifBlank { null } }) {
                appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(kavitaUrl = "", kavitaApiKey = "", kavitaUsername = "")) }
            }
            OutlinedTextField(
                value = kavitaUrl,
                onValueChange = { kavitaUrl = it },
                label = { Text(stringRes("desktop_server_url", "Server URL")) },
                placeholder = { Text("http://localhost:5000") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = kavitaUser,
                    onValueChange = { kavitaUser = it },
                    label = { Text(stringRes("username", "Username")) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = kavitaApiKey,
                    onValueChange = { kavitaApiKey = it },
                    label = { Text("OPDS / ${stringRes("desktop_api_key", "API Key")}") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = {
                        appState.settingsStore.update {
                            it.copy(appExtra = it.appExtra.copy(kavitaUrl = kavitaUrl.trim().trimEnd('/'), kavitaApiKey = kavitaApiKey.trim(), kavitaUsername = kavitaUser.trim().ifBlank { "Kavita" }))
                        }
                        appState.showMessage(strings.getOrDefault("action_save", "Saved"))
                    },
                    enabled = kavitaUrl.isNotBlank() && kavitaApiKey.isNotBlank(),
                ) { Text(stringRes("action_save", "Save")) }
            }
        }

        SettingsGroupBlock("Suwayomi") {
            TrackerStatusRow(settings.suwayomiUsername.ifBlank { settings.suwayomiUrl.ifBlank { null } }) {
                appState.settingsStore.update {
                    it.copy(appExtra = it.appExtra.copy(suwayomiUrl = "", suwayomiUsername = "", suwayomiPassword = ""))
                }
            }
            OutlinedTextField(
                value = suwayomiUrl,
                onValueChange = { suwayomiUrl = it },
                label = { Text(stringRes("desktop_server_url", "Server URL")) },
                placeholder = { Text("http://localhost:4567") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = suwayomiUser,
                    onValueChange = { suwayomiUser = it },
                    label = { Text(stringRes("username", "Username")) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = suwayomiPass,
                    onValueChange = { suwayomiPass = it },
                    label = { Text(stringRes("password", "Password")) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = {
                        appState.settingsStore.update {
                            it.copy(appExtra = it.appExtra.copy(suwayomiUrl = suwayomiUrl.trim().trimEnd('/'), suwayomiUsername = suwayomiUser.trim().ifBlank { "Suwayomi" }, suwayomiPassword = suwayomiPass))
                        }
                        appState.showMessage(strings.getOrDefault("action_save", "Saved"))
                    },
                    enabled = suwayomiUrl.isNotBlank(),
                ) { Text(stringRes("action_save", "Save")) }
            }
        }

        SettingsGroupBlock("Jellyfin") {
            TrackerStatusRow(settings.jellyfinUsername.ifBlank { settings.jellyfinUrl.ifBlank { null } }) {
                appState.settingsStore.update {
                    it.copy(appExtra = it.appExtra.copy(jellyfinUrl = "", jellyfinApiKey = "", jellyfinUserId = "", jellyfinUsername = ""))
                }
            }
            OutlinedTextField(
                value = jellyfinUrl,
                onValueChange = { jellyfinUrl = it },
                label = { Text(stringRes("desktop_server_url", "Server URL")) },
                placeholder = { Text("http://localhost:8096") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = jellyfinApiKey,
                    onValueChange = { jellyfinApiKey = it },
                    label = { Text(stringRes("desktop_api_key", "API Key")) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = jellyfinUserId,
                    onValueChange = { jellyfinUserId = it },
                    label = { Text(stringRes("desktop_user_id", "User ID")) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = jellyfinUser,
                    onValueChange = { jellyfinUser = it },
                    label = { Text(stringRes("username", "Username")) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = {
                        appState.settingsStore.update {
                            it.copy(appExtra = it.appExtra.copy(jellyfinUrl = jellyfinUrl.trim().trimEnd('/'), jellyfinApiKey = jellyfinApiKey.trim(), jellyfinUserId = jellyfinUserId.trim(), jellyfinUsername = jellyfinUser.trim().ifBlank { "Jellyfin" }))
                        }
                        appState.showMessage(strings.getOrDefault("action_save", "Saved"))
                    },
                    enabled = jellyfinUrl.isNotBlank() && jellyfinApiKey.isNotBlank(),
                ) { Text(stringRes("action_save", "Save")) }
            }
        }
    }
}

@Composable
private fun ConnectionsSettingsPane(
    appState: DesktopAppState,
    settings: AppSettings,
    highlightedKey: String?,
) {
    val isConnected by appState.discordRpc.isConnected.collectAsState()
    val strings = LocalStrings.current

    HighlightableSection("discord_rpc", highlightedKey) {
        Column {
            PreferenceGroupHeader(stringRes("pref_discord_rpc", "Discord Rich Presence"))
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(if (isConnected) Color(0xFF4CAF50) else Color(0xFF9E9E9E)),
                )
                Text(
                    text = if (isConnected) {
                        stringRes("desktop_discord_connected", "Discord IPC: Connected")
                    } else {
                        stringRes("desktop_discord_disconnected", "Discord IPC: Disconnected")
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isConnected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
            SwitchPreferenceWidget(
                title = stringRes("pref_discord_rpc", "Discord Rich Presence"),
                checked = settings.discordRpcEnabled,
                onCheckedChanged = { v ->
                    appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(discordRpcEnabled = v)) }
                    if (!v) appState.discordRpc.clear()
                },
            )
            SwitchPreferenceWidget(
                title = stringRes("chapters", "Show chapter / episode title"),
                checked = settings.discordUseChapterTitle,
                onCheckedChanged = { v -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(discordUseChapterTitle = v)) } },
            )
            SwitchPreferenceWidget(
                title = stringRes("pref_discord_show_progress", "Show progress"),
                checked = settings.discordShowProgress,
                onCheckedChanged = { v -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(discordShowProgress = v)) } },
            )
            SwitchPreferenceWidget(
                title = stringRes("desktop_discord_show_timestamps", "Show timestamps"),
                checked = settings.discordShowTimestamps,
                onCheckedChanged = { v -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(discordShowTimestamps = v)) } },
            )
            SwitchPreferenceWidget(
                title = stringRes("pref_discord_incognito", "Discord incognito mode"),
                checked = settings.discordIncognito,
                onCheckedChanged = { v ->
                    appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(discordIncognito = v)) }
                    if (v) appState.discordRpc.clear()
                },
            )
            EditTextPreferenceWidget(
                title = stringRes("pref_discord_custom_message", "Custom message"),
                value = settings.discordCustomMessage,
                onValueConfirm = { msg ->
                    appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(discordCustomMessage = msg.trim())) }
                },
            )
            ListPreferenceWidget(
                title = stringRes("desktop_discord_activity_type", "Activity type"),
                selectedValue = settings.discordActivityType,
                entries = listOf(
                    3 to stringRes("desktop_discord_watching", "Watching"),
                    0 to stringRes("desktop_discord_playing", "Playing"),
                    2 to stringRes("desktop_discord_listening", "Listening"),
                    5 to stringRes("desktop_discord_competing", "Competing"),
                ),
                onValueSelected = { t ->
                    appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(discordActivityType = t)) }
                },
            )
            EditTextPreferenceWidget(
                title = stringRes("desktop_discord_button_label", "Custom button label"),
                value = settings.discordButtonLabel,
                placeholder = "Animetail",
                onValueConfirm = { lbl ->
                    appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(discordButtonLabel = lbl.trim())) }
                },
            )
            EditTextPreferenceWidget(
                title = stringRes("desktop_discord_button_url", "Custom button URL"),
                value = settings.discordButtonUrl,
                placeholder = "https://github.com/Animetailapp/Animetail",
                onValueConfirm = { url ->
                    appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(discordButtonUrl = url.trim())) }
                },
            )

            // Discord Multi-Account Manager (SettingsDiscordAccountsScreen parity)
            HorizontalDivider()
            HighlightableSection("discord_accounts", highlightedKey) {
                Column {
                    PreferenceGroupHeader(stringRes("desktop_discord_accounts", "Discord accounts"))
                    var newAccountName by remember { mutableStateOf("") }
                    var newAccountToken by remember { mutableStateOf("") }
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedTextField(
                                value = newAccountName,
                                onValueChange = { newAccountName = it },
                                label = { Text(stringRes("name", "Account name")) },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = newAccountToken,
                                onValueChange = { newAccountToken = it },
                                label = { Text(stringRes("desktop_api_key", "Token (optional)")) },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                modifier = Modifier.weight(1f),
                            )
                            Button(
                                enabled = newAccountName.isNotBlank(),
                                onClick = {
                                    val cleanName = newAccountName.trim()
                                    val accountId = "acc_${System.currentTimeMillis()}"
                                    val account = DiscordAccountProfile(
                                        id = accountId,
                                        name = cleanName,
                                        token = newAccountToken.trim(),
                                        customMessage = settings.discordCustomMessage,
                                        activityType = settings.discordActivityType,
                                        buttonLabel = settings.discordButtonLabel,
                                        buttonUrl = settings.discordButtonUrl,
                                        useChapterTitle = settings.discordUseChapterTitle,
                                        showProgress = settings.discordShowProgress,
                                        showTimestamps = settings.discordShowTimestamps,
                                        incognito = settings.discordIncognito,
                                    )
                                    appState.settingsStore.update { cur ->
                                        cur.copy(appExtra = cur.appExtra.copy(discordAccounts = cur.discordAccounts + account, discordActiveAccountId = accountId))
                                    }
                                    newAccountName = ""
                                    newAccountToken = ""
                                    appState.showMessage(
                                        "${strings.getOrDefault("desktop_discord_profile_saved", "Saved")}: $cleanName",
                                    )
                                },
                            ) { Text(stringRes("desktop_discord_add_account", "Add")) }
                        }

                        if (settings.discordAccounts.isEmpty()) {
                            Text(
                                text = stringRes("empty_screen", "No accounts configured yet"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            settings.discordAccounts.forEach { acc ->
                                val isActive = acc.id == settings.discordActiveAccountId
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isActive) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainer
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            appState.settingsStore.update {
                                                it.copy(appExtra = it.appExtra.copy(discordActiveAccountId = acc.id, discordActivityType = acc.activityType, discordCustomMessage = acc.customMessage, discordButtonLabel = acc.buttonLabel, discordButtonUrl = acc.buttonUrl, discordUseChapterTitle = acc.useChapterTitle, discordShowProgress = acc.showProgress, discordShowTimestamps = acc.showTimestamps, discordIncognito = acc.incognito))
                                            }
                                            appState.showMessage(
                                                "${strings.getOrDefault("desktop_discord_profile_applied", "Active")}: ${acc.name}",
                                            )
                                        },
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                Text(
                                                    text = acc.name,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                )
                                                if (isActive) {
                                                    Surface(
                                                        color = MaterialTheme.colorScheme.primary,
                                                        contentColor = MaterialTheme.colorScheme.onPrimary,
                                                        shape = RoundedCornerShape(6.dp),
                                                    ) {
                                                        Text(
                                                            text = stringRes("desktop_discord_active", "Active"),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            modifier = Modifier.padding(
                                                                horizontal = 6.dp,
                                                                vertical = 2.dp,
                                                            ),
                                                        )
                                                    }
                                                }
                                            }
                                            val summary = listOfNotNull(
                                                acc.customMessage.takeIf { it.isNotBlank() },
                                                acc.buttonLabel.takeIf { it.isNotBlank() },
                                                if (acc.incognito) {
                                                    stringRes("pref_discord_incognito", "Incognito")
                                                } else {
                                                    null
                                                },
                                            ).joinToString(" • ")
                                            if (summary.isNotBlank()) {
                                                Text(
                                                    text = summary,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                        if (!isActive) {
                                            TextButton(
                                                onClick = {
                                                    appState.settingsStore.update {
                                                        it.copy(appExtra = it.appExtra.copy(discordActiveAccountId = acc.id, discordActivityType = acc.activityType, discordCustomMessage = acc.customMessage, discordButtonLabel = acc.buttonLabel, discordButtonUrl = acc.buttonUrl, discordUseChapterTitle = acc.useChapterTitle, discordShowProgress = acc.showProgress, discordShowTimestamps = acc.showTimestamps, discordIncognito = acc.incognito))
                                                    }
                                                },
                                            ) {
                                                Text(stringRes("desktop_discord_switch", "Switch"))
                                            }
                                        }
                                        IconButton(
                                            onClick = {
                                                appState.settingsStore.update { cur ->
                                                    val remaining = cur.discordAccounts.filterNot { it.id == acc.id }
                                                    cur.copy(appExtra = cur.appExtra.copy(discordAccounts = remaining, discordActiveAccountId = if (isActive) {
                                                            remaining.firstOrNull()?.id.orEmpty()
                                                        } else {
                                                            cur.discordActiveAccountId
                                                        }))
                                                }
                                            },
                                        ) {
                                            Icon(
                                                Icons.Default.Delete,
                                                contentDescription = stringRes("action_delete", "Delete"),
                                                tint = MaterialTheme.colorScheme.error,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Legacy saved profiles
            if (settings.discordSavedProfiles.isNotEmpty()) {
                HorizontalDivider()
                PreferenceGroupHeader(stringRes("desktop_discord_profiles", "Saved Discord profiles"))
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    settings.discordSavedProfiles.forEach { encoded ->
                        val parts = encoded.split("|")
                        val profileName = parts.getOrNull(0).orEmpty().ifBlank { encoded }
                        val actType = parts.getOrNull(1)?.toIntOrNull() ?: 3
                        val customMsg = parts.getOrNull(2).orEmpty()
                        val btnLbl = parts.getOrNull(3).orEmpty()
                        val btnUrl = parts.getOrNull(4).orEmpty()
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    appState.settingsStore.update {
                                        it.copy(appExtra = it.appExtra.copy(discordActivityType = actType, discordCustomMessage = customMsg, discordButtonLabel = btnLbl, discordButtonUrl = btnUrl))
                                    }
                                    appState.showMessage(
                                        "${strings.getOrDefault("desktop_discord_profile_applied", "Applied")}: $profileName",
                                    )
                                },
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = profileName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    val summary = listOfNotNull(
                                        customMsg.takeIf { it.isNotBlank() },
                                        btnLbl.takeIf { it.isNotBlank() },
                                    ).joinToString(" • ")
                                    if (summary.isNotBlank()) {
                                        Text(
                                            text = summary,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        appState.settingsStore.update { cur ->
                                            cur.copy(appExtra = cur.appExtra.copy(discordSavedProfiles = cur.discordSavedProfiles - encoded))
                                        }
                                    },
                                ) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = stringRes("action_delete", "Delete"),
                                        tint = MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BrowseSettingsPane(
    appState: DesktopAppState,
    settings: AppSettings,
    highlightedKey: String?,
) {
    HighlightableSection("browse_ext", highlightedKey) {
        Column {
            PreferenceGroupHeader(stringRes("label_extensions", "Extensions"))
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

@Composable
private fun DataSettingsPane(
    appState: DesktopAppState,
    settings: AppSettings,
    highlightedKey: String?,
) {
    val scope = rememberCoroutineScope()
    val strings = LocalStrings.current
    var backupStatus by remember { mutableStateOf("") }
    var autoBackups by remember { mutableStateOf(appState.autoBackupScheduler.listAutoBackups()) }
    var showCreateBackupDialog by remember { mutableStateOf(false) }
    var showBackupSchemaDialog by remember { mutableStateOf(false) }
    var showSyncTriggersDialog by remember { mutableStateOf(false) }
    var showPurgeGDriveDialog by remember { mutableStateOf(false) }
    var refreshingCovers by remember { mutableStateOf(false) }
    var restoreTarget by remember { mutableStateOf<Pair<File, BackupPreview>?>(null) }
    val storageBytes = remember { appState.downloadManager.totalDownloadStorageBytes() }

    val enabledTriggerCount = listOf(
        settings.syncOnAppStart,
        settings.syncOnAppResume,
        settings.syncOnChapterRead,
        settings.syncOnEpisodeSeen,
        settings.syncOnLibraryUpdate,
        settings.syncAfterLibraryUpdate,
        settings.syncOnBackup,
    ).count { it }

    Column {
        PreferenceGroupHeader(stringRes("label_backup", "Backup and restore"))
        HighlightableSection("data_backup", highlightedKey) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = { showCreateBackupDialog = true },
                        modifier = Modifier.weight(1f),
                    ) { Text(stringRes("pref_create_backup", "Create backup")) }

                    OutlinedButton(
                        onClick = {
                            pickFileAsync("Restore .tachibk", listOf("tachibk", "gz", "proto")) { file ->
                                if (file != null) {
                                    scope.launch {
                                        runCatching {
                                            withContext(Dispatchers.IO) { BackupManager.inspectBackup(file) }
                                        }.onSuccess { preview ->
                                            restoreTarget = file to preview
                                        }.onFailure { err ->
                                            backupStatus = "Error: ${err.message}"
                                        }
                                    }
                                }
                            }
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text(stringRes("pref_restore_backup", "Restore backup")) }
                }

                TextPreferenceWidget(
                    title = stringRes("desktop_export_csv", "Export library (CSV)"),
                    subtitle = "animetail-library.csv",
                    onClick = {
                        pickFileAsync(
                            title = strings.getOrDefault("desktop_export_csv", "Export CSV"),
                            extensions = listOf("csv"),
                            saveMode = true,
                            defaultName = "animetail-library.csv",
                        ) { file ->
                            if (file != null) {
                                scope.launch {
                                    runCatching {
                                        withContext(Dispatchers.IO) {
                                            val entries = appState.db.getLibraryEntries()
                                            LibraryCsvExporter.exportCsv(entries, file) {
                                                appState.resolveEntrySourceName(it)
                                            }
                                        }
                                    }.onSuccess { count ->
                                        backupStatus = "CSV: $count (${file.name})"
                                        appState.showMessage("CSV ($count)")
                                    }.onFailure { err ->
                                        backupStatus = "Error: ${err.message}"
                                    }
                                }
                            }
                        }
                    },
                )
            }
        }

        HighlightableSection("data_schema", highlightedKey) {
            TextPreferenceWidget(
                title = stringRes("desktop_backup_schema", "Backup schema"),
                subtitle = stringRes("desktop_backup_schema_summary", "Inspect protobuf backup structure"),
                icon = Icons.Default.Code,
                onClick = { showBackupSchemaDialog = true },
            )
        }

        if (backupStatus.isNotBlank()) {
            Text(
                backupStatus,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
        }

        HorizontalDivider()
        PreferenceGroupHeader(stringRes("pref_backup_interval", "Automatic backups"))
        HighlightableSection("data_autobackup", highlightedKey) {
            Column {
                ListPreferenceWidget(
                    title = stringRes("pref_backup_interval", "Backup frequency"),
                    selectedValue = settings.autoBackupIntervalHours,
                    entries = listOf(
                        0 to stringRes("off", "Off"),
                        6 to stringRes("update_6hour", "Every 6 hours"),
                        12 to stringRes("update_12hour", "Every 12 hours"),
                        24 to stringRes("update_24hour", "Daily"),
                        48 to stringRes("update_48hour", "Every 2 days"),
                    ),
                    onValueSelected = { h -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(autoBackupIntervalHours = h)) } },
                )
                TextPreferenceWidget(
                    title = stringRes("pref_create_backup", "Run automatic backup now"),
                    subtitle = "${stringRes("label_backup", "Backups")}: ${autoBackups.size}",
                    onClick = {
                        scope.launch {
                            runCatching {
                                withContext(Dispatchers.IO) { appState.autoBackupScheduler.runBackupNow() }
                            }.onSuccess { file ->
                                autoBackups = appState.autoBackupScheduler.listAutoBackups()
                                appState.showMessage("Backup: ${file.name}")
                            }.onFailure { err ->
                                appState.showMessage("Error: ${err.message}")
                            }
                        }
                    },
                )
                if (autoBackups.isNotEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        autoBackups.take(5).forEach { file ->
                            val tsText = formatRelativeDateTime(file.lastModified(), settings)
                            Text(
                                "${file.name}  •  ${formatBytes(file.length())}  •  $tsText",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider()
        PreferenceGroupHeader(stringRes("pref_sync_service_category", "SyncYomi"))
        HighlightableSection("data_syncyomi", highlightedKey) {
            Column {
                EditTextPreferenceWidget(
                    title = stringRes("pref_sync_host", "Host URL"),
                    value = settings.syncYomiUrl,
                    placeholder = "http://localhost:8282",
                    onValueConfirm = { v ->
                        appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(syncYomiUrl = v.trim().trimEnd('/'))) }
                    },
                )
                EditTextPreferenceWidget(
                    title = stringRes("pref_sync_api_key", "API Key"),
                    value = settings.syncYomiApiKey,
                    isPassword = true,
                    onValueConfirm = { v -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(syncYomiApiKey = v.trim())) } },
                )
                EditTextPreferenceWidget(
                    title = stringRes("desktop_sync_device_name", "Device name"),
                    value = settings.syncDeviceName,
                    placeholder = "Animetail Desktop",
                    onValueConfirm = { v ->
                        appState.settingsStore.update {
                            it.copy(appExtra = it.appExtra.copy(syncDeviceName = v.trim().ifBlank { "Animetail Desktop" }))
                        }
                    },
                )
                ListPreferenceWidget(
                    title = stringRes("pref_sync_interval", "Sync interval"),
                    selectedValue = settings.syncIntervalMinutes,
                    entries = listOf(
                        0 to stringRes("off", "Off"),
                        30 to stringRes("update_30min", "Every 30 minutes"),
                        60 to stringRes("update_1hour", "Every hour"),
                        180 to stringRes("update_3hour", "Every 3 hours"),
                        360 to stringRes("update_6hour", "Every 6 hours"),
                        720 to stringRes("update_12hour", "Every 12 hours"),
                        1440 to stringRes("update_24hour", "Daily"),
                        2880 to stringRes("update_48hour", "Every 2 days"),
                        10080 to stringRes("update_weekly", "Weekly"),
                    ),
                    onValueSelected = { m -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(syncIntervalMinutes = m)) } },
                )
                TextPreferenceWidget(
                    title = stringRes("pref_sync_options", "Sync trigger options"),
                    subtitle = "$enabledTriggerCount / 7",
                    onClick = { showSyncTriggersDialog = true },
                )
                TextPreferenceWidget(
                    title = stringRes("pref_sync_now", "Sync now"),
                    subtitle = stringRes("pref_sync_now_subtitle", "Trigger SyncYomi synchronization immediately"),
                    icon = Icons.Default.Sync,
                    onClick = { appState.launchSyncYomiNow() },
                )
            }
        }

        HorizontalDivider()
        PreferenceGroupHeader("Google Drive Sync")
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            var gdriveTokenInput by remember { mutableStateOf("") }
            TrackerStatusRow(
                settings.googleDriveEmail.ifBlank {
                    if (settings.googleDriveToken.isNotBlank()) "Google Drive" else null
                },
            ) {
                appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(googleDriveToken = "", googleDriveEmail = "")) }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = gdriveTokenInput,
                    onValueChange = { gdriveTokenInput = it },
                    label = { Text("Google Drive ${stringRes("desktop_oauth_label", "OAuth")} (${stringRes("desktop_api_key", "Token")})") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.weight(1f),
                )
                Button(
                    enabled = gdriveTokenInput.isNotBlank(),
                    onClick = {
                        val tok = gdriveTokenInput.trim()
                        gdriveTokenInput = ""
                        appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(googleDriveToken = tok)) }
                        scope.launch {
                            appState.googleDriveSyncService.fetchAccountEmail(tok)
                                .onSuccess { email ->
                                    appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(googleDriveEmail = email)) }
                                    appState.showMessage("Google Drive: $email")
                                }
                                .onFailure {
                                    appState.showMessage(strings.getOrDefault("action_save", "Saved"))
                                }
                        }
                    },
                ) { Text(stringRes("action_save", "Save")) }
            }
            Button(
                onClick = { appState.launchGoogleDriveSyncNow() },
                enabled = settings.googleDriveToken.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringRes("desktop_sync_gdrive_now", "Sync with Google Drive"))
            }
            if (settings.googleDriveToken.isNotBlank()) {
                OutlinedButton(
                    onClick = { showPurgeGDriveDialog = true },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringRes("pref_google_drive_purge_sync_data", "Clear Sync Data from Google Drive"))
                }
            }
        }

        HorizontalDivider()
        PreferenceGroupHeader(stringRes("label_storage", "Storage"))
        HighlightableSection("data_storage", highlightedKey) {
            Column {
                TextPreferenceWidget(
                    title = stringRes("label_storage", "Storage usage"),
                    subtitle = "${formatBytes(storageBytes)} • ${appState.paths.rootDir.absolutePath}",
                    onClick = { appState.push(DesktopRoute.Storage) },
                )
                TextPreferenceWidget(
                    title = stringRes("label_downloaded", "Manage downloads"),
                    onClick = { appState.push(DesktopRoute.DownloadsLibrary) },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_show_downloaded_episode_file_size", "Show downloaded episode file size"),
                    checked = settings.showDownloadedEpisodeFileSize,
                    onCheckedChanged = { v ->
                        appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(showDownloadedEpisodeFileSize = v)) }
                    },
                )
                TextPreferenceWidget(
                    title = stringRes("pref_invalidate_download_cache", "Reindex downloads"),
                    subtitle = stringRes(
                        "pref_invalidate_download_cache_summary",
                        "Force app to recheck downloaded chapters and episodes",
                    ),
                    icon = Icons.Default.Refresh,
                    onClick = {
                        appState.downloadManager.invalidateDownloadCache()
                        appState.showMessage(strings.getOrDefault("pref_invalidate_download_cache", "Reindexed"))
                    },
                )
                TextPreferenceWidget(
                    title = if (refreshingCovers) {
                        stringRes("loading", "Refreshing…")
                    } else {
                        stringRes("desktop_refresh_covers", "Refresh all library covers")
                    },
                    enabled = !refreshingCovers,
                    icon = Icons.Default.Refresh,
                    onClick = {
                        scope.launch {
                            refreshingCovers = true
                            val count = appState.refreshAllLibraryCovers()
                            refreshingCovers = false
                            appState.showMessage(
                                strings.getOrDefault("desktop_covers_refreshed", "Covers refreshed: %d", count),
                            )
                        }
                    },
                )
            }
        }
    }

    if (showPurgeGDriveDialog) {
        AlertDialog(
            onDismissRequest = { showPurgeGDriveDialog = false },
            title = { Text(stringRes("pref_google_drive_purge_sync_data", "Clear Sync Data from Google Drive")) },
            text = { Text(stringRes("pref_google_drive_purge_sync_data", "Clear remote backup from appDataFolder?")) },
            dismissButton = {
                TextButton(onClick = { showPurgeGDriveDialog = false }) { Text(stringRes("action_cancel", "Cancel")) }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        showPurgeGDriveDialog = false
                        scope.launch {
                            appState.purgeGoogleDriveSyncData()
                                .onSuccess {
                                    appState.showMessage(strings.getOrDefault("desktop_clear", "Cleared"))
                                }
                                .onFailure { err ->
                                    appState.showMessage("Google Drive: ${err.message}")
                                }
                        }
                    },
                ) { Text(stringRes("action_delete", "Delete")) }
            },
        )
    }

    if (showBackupSchemaDialog) {
        BackupSchemaViewerDialog(
            onCopy = { schemaText ->
                runCatching {
                    Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(schemaText), null)
                }
                appState.showMessage(strings.getOrDefault("action_copy_to_clipboard", "Copied"))
            },
            onDismiss = { showBackupSchemaDialog = false },
        )
    }

    if (showSyncTriggersDialog) {
        AlertDialog(
            onDismissRequest = { showSyncTriggersDialog = false },
            title = { Text(stringRes("pref_sync_options", "Sync trigger options"), fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    BackupCheckRow(
                        stringRes("sync_on_app_start", "Sync on app start"),
                        settings.syncOnAppStart,
                    ) { v -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(syncOnAppStart = v)) } }
                    BackupCheckRow(
                        stringRes("sync_on_app_resume", "Sync on app resume"),
                        settings.syncOnAppResume,
                    ) { v -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(syncOnAppResume = v)) } }
                    BackupCheckRow(
                        stringRes("sync_on_chapter_read", "Sync on chapter read"),
                        settings.syncOnChapterRead,
                    ) { v -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(syncOnChapterRead = v)) } }
                    BackupCheckRow(
                        stringRes("sync_on_episode_seen", "Sync on episode watched"),
                        settings.syncOnEpisodeSeen,
                    ) { v -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(syncOnEpisodeSeen = v)) } }
                    BackupCheckRow(
                        stringRes("sync_on_library_update", "Sync before library update"),
                        settings.syncOnLibraryUpdate,
                    ) { v -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(syncOnLibraryUpdate = v)) } }
                    BackupCheckRow(
                        stringRes("sync_after_library_update", "Sync after library update"),
                        settings.syncAfterLibraryUpdate,
                    ) { v -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(syncAfterLibraryUpdate = v)) } }
                    BackupCheckRow(
                        stringRes("desktop_sync_on_backup", "Sync on backup"),
                        settings.syncOnBackup,
                    ) { v -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(syncOnBackup = v)) } }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSyncTriggersDialog = false }) { Text(stringRes("action_close", "Close")) }
            },
        )
    }

    if (showCreateBackupDialog) {
        var opts by remember { mutableStateOf(BackupOptions()) }
        AlertDialog(
            onDismissRequest = { showCreateBackupDialog = false },
            title = { Text(stringRes("pref_create_backup", "Create backup")) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    BackupCheckRow(stringRes("label_library", "Library entries"), opts.libraryEntries) {
                        opts = opts.copy(libraryEntries = it)
                    }
                    BackupCheckRow(stringRes("categories", "Categories"), opts.categories) {
                        opts = opts.copy(categories = it)
                    }
                    BackupCheckRow(
                        "${stringRes("episodes", "Episodes")} / ${stringRes("chapters", "Chapters")}",
                        opts.episodesAndChapters,
                    ) {
                        opts = opts.copy(episodesAndChapters = it)
                    }
                    BackupCheckRow(stringRes("track", "Tracking"), opts.tracking) {
                        opts = opts.copy(tracking = it)
                    }
                    BackupCheckRow(stringRes("label_recent_manga", "History"), opts.history) {
                        opts = opts.copy(history = it)
                    }
                    BackupCheckRow(stringRes("extensionStores", "Extension stores"), opts.extensionRepos) {
                        opts = opts.copy(extensionRepos = it)
                    }
                    BackupCheckRow(stringRes("pref_player_custom_button", "Custom buttons"), opts.customButtons) {
                        opts = opts.copy(customButtons = it)
                    }
                    BackupCheckRow(stringRes("app_settings", "App settings"), opts.appSettings) {
                        opts = opts.copy(appSettings = it)
                    }
                    BackupCheckRow(stringRes("source_settings", "Source preferences"), opts.sourcePreferences) {
                        opts = opts.copy(sourcePreferences = it)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateBackupDialog = false }) { Text(stringRes("action_cancel", "Cancel")) }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val chosen = opts
                        showCreateBackupDialog = false
                        pickFileAsync(
                            title = strings.getOrDefault("pref_create_backup", "Create backup"),
                            extensions = listOf("tachibk"),
                            saveMode = true,
                            defaultName = "animetail-desktop-backup.tachibk",
                        ) { file ->
                            if (file != null) {
                                scope.launch {
                                    runCatching {
                                        withContext(Dispatchers.IO) {
                                            BackupManager.exportBackup(
                                                file,
                                                appState.db,
                                                chosen,
                                                appState.settingsStore,
                                                appState.paths.extensionPrefsDir,
                                            )
                                        }
                                    }.onSuccess { sum ->
                                        backupStatus = "Exported: ${sum.animeExported} anime, " +
                                            "${sum.mangaExported} manga, ${sum.reposExported} stores"
                                        appState.showMessage(strings.getOrDefault("backup_created", "Backup created"))
                                    }.onFailure { err ->
                                        backupStatus = "Error: ${err.message}"
                                    }
                                }
                            }
                        }
                    },
                ) { Text(stringRes("action_save", "Export")) }
            },
        )
    }

    restoreTarget?.let { (file, preview) ->
        var opts by remember(file) { mutableStateOf(RestoreOptions()) }
        AlertDialog(
            onDismissRequest = { restoreTarget = null },
            title = { Text(stringRes("pref_restore_backup", "Restore backup")) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        "${file.name}: ${preview.animeCount} anime, ${preview.mangaCount} manga, " +
                            "${preview.categoriesCount} cat., ${preview.reposCount} stores, " +
                            "${preview.customButtonsCount} buttons",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    BackupCheckRow(stringRes("label_library", "Library entries"), opts.libraryEntries) {
                        opts = opts.copy(libraryEntries = it)
                    }
                    BackupCheckRow(stringRes("categories", "Categories"), opts.categories) {
                        opts = opts.copy(categories = it)
                    }
                    BackupCheckRow(
                        "${stringRes("episodes", "Episodes")} / ${stringRes("chapters", "Chapters")}",
                        opts.episodesAndChapters,
                    ) {
                        opts = opts.copy(episodesAndChapters = it)
                    }
                    BackupCheckRow(stringRes("track", "Tracking"), opts.tracking) {
                        opts = opts.copy(tracking = it)
                    }
                    BackupCheckRow(stringRes("label_recent_manga", "History"), opts.history) {
                        opts = opts.copy(history = it)
                    }
                    BackupCheckRow(stringRes("extensionStores", "Extension stores"), opts.extensionRepos) {
                        opts = opts.copy(extensionRepos = it)
                    }
                    BackupCheckRow(stringRes("pref_player_custom_button", "Custom buttons"), opts.customButtons) {
                        opts = opts.copy(customButtons = it)
                    }
                    BackupCheckRow(stringRes("app_settings", "App settings"), opts.appSettings) {
                        opts = opts.copy(appSettings = it)
                    }
                    BackupCheckRow(stringRes("source_settings", "Source preferences"), opts.sourcePreferences) {
                        opts = opts.copy(sourcePreferences = it)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { restoreTarget = null }) { Text(stringRes("action_cancel", "Cancel")) }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val chosen = opts
                        restoreTarget = null
                        scope.launch {
                            backupStatus = strings.getOrDefault("loading", "Restoring…")
                            runCatching {
                                withContext(Dispatchers.IO) {
                                    BackupManager.importBackup(
                                        file,
                                        appState.db,
                                        chosen,
                                        appState.settingsStore,
                                        appState.paths.extensionPrefsDir,
                                    )
                                }
                            }.onSuccess { sum ->
                                backupStatus = "Restored: ${sum.animeImported} anime, ${sum.mangaImported} manga, " +
                                    "${sum.episodesImported} ep, ${sum.chaptersImported} ch"
                                appState.showMessage(strings.getOrDefault("restore_completed", "Restore completed"))
                            }.onFailure { err ->
                                backupStatus = "Error: ${err.message}"
                            }
                        }
                    },
                ) { Text(stringRes("action_restore", "Restore")) }
            },
        )
    }
}

@Composable
private fun BackupSchemaViewerDialog(
    onCopy: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val schemaText = remember { BACKUP_PROTO_SCHEMA }
    val scrollState = rememberScrollState()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringRes("desktop_backup_schema", "Backup schema"), fontWeight = FontWeight.Bold) },
        text = {
            Box(modifier = Modifier.width(560.dp).height(400.dp)) {
                Text(
                    text = schemaText,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    modifier = Modifier.fillMaxSize().verticalScroll(scrollState).padding(end = 12.dp),
                )
                DesktopVerticalScrollbar(scrollState)
            }
        },
        dismissButton = {
            TextButton(onClick = { onCopy(schemaText) }) { Text(stringRes("action_copy_to_clipboard", "Copy")) }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringRes("action_close", "Close")) }
        },
    )
}

@Composable
private fun SecuritySettingsPane(
    appState: DesktopAppState,
    settings: AppSettings,
    highlightedKey: String?,
) {
    val strings = LocalStrings.current
    var showSetPinDialog by remember { mutableStateOf(false) }
    var showDisablePinDialog by remember { mutableStateOf(false) }

    Column {
        PreferenceGroupHeader(stringRes("pref_category_security", "App lock"))
        HighlightableSection("sec_pin", highlightedKey) {
            Column {
                SwitchPreferenceWidget(
                    title = stringRes("lock_with_biometrics", "Require PIN / password"),
                    subtitle = if (settings.appLockEnabled) {
                        stringRes("on", "Enabled")
                    } else {
                        stringRes("off", "Off")
                    },
                    checked = settings.appLockEnabled,
                    onCheckedChanged = { enable ->
                        if (enable) showSetPinDialog = true else showDisablePinDialog = true
                    },
                )
                if (settings.appLockEnabled) {
                    TextPreferenceWidget(
                        title = stringRes("confirm_lock_change", "Change PIN"),
                        onClick = { showSetPinDialog = true },
                    )
                    ListPreferenceWidget(
                        title = stringRes("lock_when_idle", "Lock when idle"),
                        selectedValue = settings.appLockTimeoutMinutes,
                        entries = listOf(
                            0 to stringRes("lock_always", "Always"),
                            1 to "1 min",
                            5 to "5 min",
                            15 to "15 min",
                            30 to "30 min",
                            -1 to stringRes("lock_never", "On startup only"),
                        ),
                        onValueSelected = { m -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(appLockTimeoutMinutes = m)) } },
                    )
                    TextPreferenceWidget(
                        title = stringRes("lock_with_biometrics", "Lock now"),
                        onClick = { appState.lockApp() },
                    )
                }
            }
        }
        HorizontalDivider()
        PreferenceGroupHeader(stringRes("pref_category_security", "Privacy"))
        HighlightableSection("sec_privacy", highlightedKey) {
            Column {
                SwitchPreferenceWidget(
                    title = stringRes("pref_incognito_mode", "Incognito mode"),
                    subtitle = stringRes("pref_incognito_mode_summary", "Pauses reading and watch history"),
                    checked = settings.incognitoMode,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(incognitoMode = v) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("categories", "Show hidden categories"),
                    checked = settings.showHiddenCategories,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(showHiddenCategories = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("hide_notification_content", "Hide notification content"),
                    checked = settings.hideNotificationContent,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(hideNotificationContent = v)) } },
                )
            }
        }
    }

    if (showSetPinDialog) {
        var pin by remember { mutableStateOf("") }
        var confirm by remember { mutableStateOf("") }
        var error by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showSetPinDialog = false },
            title = { Text(stringRes("confirm_lock_change", "Set PIN")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pin,
                        onValueChange = {
                            pin = it
                            error = null
                        },
                        label = { Text(stringRes("password", "PIN / password")) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = confirm,
                        onValueChange = {
                            confirm = it
                            error = null
                        },
                        label = { Text(stringRes("action_ok", "Confirm PIN")) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        isError = error != null,
                        supportingText = error?.let { msg -> { Text(msg) } },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showSetPinDialog = false }) { Text(stringRes("action_cancel", "Cancel")) }
            },
            confirmButton = {
                Button(
                    onClick = {
                        when {
                            pin.length < 4 -> error = "Min 4 characters"

                            pin != confirm -> error = "Mismatch"

                            else -> {
                                appState.setAppLockPin(pin)
                                showSetPinDialog = false
                                appState.showMessage(strings.getOrDefault("action_save", "Saved"))
                            }
                        }
                    },
                ) { Text(stringRes("action_save", "Save")) }
            },
        )
    }

    if (showDisablePinDialog) {
        var pin by remember { mutableStateOf("") }
        var error by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showDisablePinDialog = false },
            title = { Text(stringRes("confirm_lock_change", "Disable lock")) },
            text = {
                OutlinedTextField(
                    value = pin,
                    onValueChange = {
                        pin = it
                        error = false
                    },
                    label = { Text(stringRes("password", "Current PIN")) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    isError = error,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            dismissButton = {
                TextButton(onClick = { showDisablePinDialog = false }) { Text(stringRes("action_cancel", "Cancel")) }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (DesktopAppState.hashPin(pin) == settings.appLockPinHash) {
                            appState.setAppLockPin("")
                            showDisablePinDialog = false
                            appState.showMessage(strings.getOrDefault("off", "Disabled"))
                        } else {
                            error = true
                        }
                    },
                ) { Text(stringRes("action_ok", "OK")) }
            },
        )
    }
}

@Composable
private fun AdvancedSettingsPane(
    appState: DesktopAppState,
    settings: AppSettings,
    highlightedKey: String?,
) {
    val scope = rememberCoroutineScope()
    val strings = LocalStrings.current
    var fsTestResult by remember { mutableStateOf("") }
    var testingFs by remember { mutableStateOf(false) }
    var showCrashLog by remember { mutableStateOf(false) }
    var clearDbDialogType by remember { mutableStateOf<MediaType?>(null) }
    var showDebugInfo by remember { mutableStateOf(false) }
    var showWorkerInfo by remember { mutableStateOf(false) }
    val crashLogFile = remember { File(appState.paths.logsDir, "crash.log") }

    Column {
        PreferenceGroupHeader(stringRes("label_data", "Data"))
        HighlightableSection("adv_cookies", highlightedKey) {
            Column {
                TextPreferenceWidget(
                    title = stringRes("desktop_clear_cookies", "Clear cookies"),
                    subtitle = stringRes("pref_clear_cookies", "Remove all stored HTTP cookies"),
                    icon = Icons.Default.Cookie,
                    onClick = {
                        appState.networkHelper.cookieJar.removeAll()
                        appState.showMessage(strings.getOrDefault("desktop_clear_cookies_done", "Cookies cleared"))
                    },
                )
                TextPreferenceWidget(
                    title = stringRes("pref_clear_webview_data", "Clear WebView data"),
                    subtitle = stringRes("desktop_webview_data_cleared", "Cookies, cache & sessions"),
                    icon = Icons.Default.DeleteSweep,
                    onClick = {
                        scope.launch {
                            val freed = appState.clearWebViewData()
                            appState.showMessage(
                                "${strings.getOrDefault("webview_data_deleted", "Cleared")} (${formatBytes(freed)})",
                            )
                        }
                    },
                )
            }
        }
        HighlightableSection("adv_cache", highlightedKey) {
            Column {
                TextPreferenceWidget(
                    title = stringRes("pref_clear_chapter_cache", "Clear cache"),
                    subtitle = "${stringRes("pref_category_cache", "Cache")} (DEX / HTTP)",
                    icon = Icons.Default.DeleteSweep,
                    onClick = {
                        scope.launch {
                            val freed = withContext(Dispatchers.IO) { appState.clearDiskCachesInternal() }
                            appState.showMessage(
                                "${strings.getOrDefault("desktop_clear", "Cleared")}: ${formatBytes(freed)}",
                            )
                        }
                    },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_auto_clear_chapter_cache", "Clear cache on app launch"),
                    checked = settings.autoClearChapterCache,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(autoClearChapterCache = v)) } },
                )
            }
        }
        HighlightableSection("adv_clear_db", highlightedKey) {
            Column {
                TextPreferenceWidget(
                    title = stringRes("pref_clear_anime_database", "Clear Anime database"),
                    subtitle = stringRes(
                        "pref_clear_anime_database_summary",
                        "Delete history for anime that are not saved in your library",
                    ),
                    icon = Icons.Default.Delete,
                    onClick = { clearDbDialogType = MediaType.ANIME },
                )
                TextPreferenceWidget(
                    title = stringRes("pref_clear_manga_database", "Clear Manga database"),
                    subtitle = stringRes(
                        "pref_clear_manga_database_summary",
                        "Delete history for manga that are not saved in your library",
                    ),
                    icon = Icons.Default.Delete,
                    onClick = { clearDbDialogType = MediaType.MANGA },
                )
                TextPreferenceWidget(
                    title = stringRes("pref_reset_viewer_flags", "Reset per-series reader settings"),
                    subtitle = stringRes(
                        "pref_reset_viewer_flags_summary",
                        "Resets reading mode and orientation of all series",
                    ),
                    icon = Icons.Default.Refresh,
                    onClick = {
                        appState.resetViewerFlags()
                        appState.showMessage(strings.getOrDefault("pref_reset_viewer_flags_success", "Reset"))
                    },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_disallow_non_ascii_filenames", "Disallow non-ASCII filenames"),
                    checked = settings.disallowNonAsciiFilenames,
                    onCheckedChanged = { v ->
                        appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(disallowNonAsciiFilenames = v)) }
                    },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_enable_chapter_name_hash", "Enable chapter name hash suffix"),
                    checked = settings.enableChapterNameHash,
                    onCheckedChanged = { v ->
                        appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(enableChapterNameHash = v)) }
                    },
                )
            }
        }

        HorizontalDivider()
        PreferenceGroupHeader(stringRes("desktop_debug_info", "Diagnostics"))
        HighlightableSection("adv_logs", highlightedKey) {
            Column {
                TextPreferenceWidget(
                    title = stringRes("desktop_log_viewer", "Log viewer"),
                    subtitle = crashLogFile.name,
                    icon = Icons.Default.BugReport,
                    onClick = { showCrashLog = true },
                )
                TextPreferenceWidget(
                    title = stringRes("desktop_debug_info", "Debug info"),
                    subtitle = "${DesktopAppState.APP_VERSION} • ${System.getProperty("os.name")}",
                    icon = Icons.Default.Info,
                    onClick = { showDebugInfo = true },
                )
                TextPreferenceWidget(
                    title = stringRes("desktop_worker_info", "Background jobs"),
                    subtitle = stringRes(
                        "desktop_worker_info_summary",
                        "Library updater, downloads, backup, sync & RPC status",
                    ),
                    icon = Icons.Default.Schedule,
                    onClick = { showWorkerInfo = true },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_verbose_logging", "Verbose logging"),
                    checked = settings.verboseLogging,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(verboseLogging = v)) } },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_redact_sensitive_headers", "Redact sensitive headers"),
                    checked = settings.redactSensitiveHeaders,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(redactSensitiveHeaders = v)) } },
                )
            }
        }

        HorizontalDivider()
        PreferenceGroupHeader(stringRes("label_network", "Networking"))
        HighlightableSection("adv_network", highlightedKey) {
            Column {
                ListPreferenceWidget(
                    title = stringRes("pref_dns_over_https", "DNS over HTTPS (DoH)"),
                    selectedValue = settings.dohProvider,
                    entries = DohProviderOption.entries.map { it to it.localizedLabel() },
                    onValueSelected = { opt -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(dohProvider = opt)) } },
                )
                EditTextPreferenceWidget(
                    title = stringRes("pref_doh_custom_url", "Custom DoH URL"),
                    value = settings.dohCustomUrl,
                    placeholder = "https://dns.example/dns-query",
                    onValueConfirm = { u -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(dohCustomUrl = u.trim())) } },
                )
                EditTextPreferenceWidget(
                    title = stringRes("pref_doh_custom_bootstrap", "Custom DoH bootstrap hosts"),
                    value = settings.dohCustomBootstrap,
                    placeholder = "1.1.1.1,8.8.8.8",
                    onValueConfirm = { b -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(dohCustomBootstrap = b.trim())) } },
                )
                EditTextPreferenceWidget(
                    title = stringRes("pref_user_agent_string", "Default user agent string"),
                    value = settings.customUserAgent,
                    placeholder = stringRes("label_default", "Default"),
                    onValueConfirm = { ua ->
                        appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(customUserAgent = ua.trim())) }
                        appState.showMessage(strings.getOrDefault("action_save", "Saved"))
                    },
                )
                SwitchPreferenceWidget(
                    title = "FlareSolverr",
                    subtitle = stringRes("theme_cloudflare", "Cloudflare"),
                    checked = settings.enableFlareSolverr,
                    onCheckedChanged = { v -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(enableFlareSolverr = v)) } },
                )
                EditTextPreferenceWidget(
                    title = "FlareSolverr URL",
                    value = settings.flareSolverrUrl,
                    placeholder = "http://localhost:8191/v1",
                    enabled = settings.enableFlareSolverr,
                    onValueConfirm = { u -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(flareSolverrUrl = u.trim())) } },
                )
                EditTextPreferenceWidget(
                    title = "FlareSolverr Timeout (ms)",
                    value = settings.flareSolverrTimeoutMs.toString(),
                    enabled = settings.enableFlareSolverr,
                    onValueConfirm = { t ->
                        val parsed = t.filter { it.isDigit() }.toIntOrNull()?.coerceAtLeast(10_000) ?: 30_000
                        appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(flareSolverrTimeoutMs = parsed)) }
                    },
                )
                TextPreferenceWidget(
                    title = if (testingFs) stringRes("loading", "Testing…") else "Test FlareSolverr",
                    subtitle = fsTestResult.ifBlank { settings.flareSolverrUrl },
                    enabled = !testingFs && settings.flareSolverrUrl.isNotBlank(),
                    onClick = {
                        scope.launch {
                            testingFs = true
                            fsTestResult = strings.getOrDefault("loading", "Testing…")
                            val res = testFlareSolverr(settings.flareSolverrUrl.trim(), appState.networkHelper.client)
                            fsTestResult = res.fold(
                                onSuccess = { "OK: $it" },
                                onFailure = { "Error: ${it.message}" },
                            )
                            testingFs = false
                        }
                    },
                )
            }
        }

        HorizontalDivider()
        PreferenceGroupHeader(stringRes("data_saver", "Data saver"))
        HighlightableSection("adv_datasaver", highlightedKey) {
            Column {
                ListPreferenceWidget(
                    title = stringRes("data_saver", "Data saver"),
                    selectedValue = settings.dataSaverMode,
                    entries = DataSaverMode.entries.map { it to it.localizedLabel() },
                    onValueSelected = { mode -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(dataSaverMode = mode)) } },
                )
                if (settings.dataSaverMode != DataSaverMode.NONE) {
                    if (settings.dataSaverMode == DataSaverMode.BANDWIDTH_HERO) {
                        EditTextPreferenceWidget(
                            title = "Bandwidth Hero URL",
                            value = settings.dataSaverServerUrl,
                            onValueConfirm = { u ->
                                appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(dataSaverServerUrl = u.trim())) }
                            },
                        )
                    }
                    SliderPreferenceWidget(
                        title = stringRes("data_saver_image_quality", "Image quality"),
                        value = settings.dataSaverQuality.toFloat(),
                        valueRange = 20f..100f,
                        valueLabel = "${settings.dataSaverQuality}%",
                        onValueChange = { v ->
                            appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(dataSaverQuality = v.toInt())) }
                        },
                    )
                    SwitchPreferenceWidget(
                        title = stringRes("pref_grayscale", "Grayscale"),
                        checked = settings.dataSaverGrayscale,
                        onCheckedChanged = { v -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(dataSaverGrayscale = v)) } },
                    )
                    SwitchPreferenceWidget(
                        title = stringRes("data_saver_downloader", "Use data saver in downloader"),
                        checked = settings.dataSaverDownloader,
                        onCheckedChanged = { v -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(dataSaverDownloader = v)) } },
                    )
                    SwitchPreferenceWidget(
                        title = stringRes("data_saver_ignore_jpeg", "Ignore JPEG images"),
                        checked = settings.dataSaverIgnoreJpeg,
                        onCheckedChanged = { v -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(dataSaverIgnoreJpeg = v)) } },
                    )
                    SwitchPreferenceWidget(
                        title = stringRes("data_saver_ignore_gif", "Ignore GIF animations"),
                        checked = settings.dataSaverIgnoreGif,
                        onCheckedChanged = { v -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(dataSaverIgnoreGif = v)) } },
                    )
                    SwitchPreferenceWidget(
                        title = stringRes("data_saver_image_format", "Compress to JPEG"),
                        checked = settings.dataSaverImageFormat,
                        onCheckedChanged = { v -> appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(dataSaverImageFormat = v)) } },
                    )
                }
            }
        }
    }

    clearDbDialogType?.let { type ->
        ClearDatabaseDialog(appState = appState, initialType = type) { clearDbDialogType = null }
    }

    if (showWorkerInfo) {
        WorkerInfoDialog(appState = appState, onDismiss = { showWorkerInfo = false })
    }

    if (showDebugInfo) {
        val infoText = remember(showDebugInfo) { buildDebugInfoText(appState) }
        AlertDialog(
            onDismissRequest = { showDebugInfo = false },
            title = { Text(stringRes("desktop_debug_info", "Debug info")) },
            text = {
                Text(
                    infoText,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                )
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        runCatching {
                            Toolkit.getDefaultToolkit().systemClipboard.setContents(
                                StringSelection(infoText),
                                null,
                            )
                        }
                        appState.showMessage(strings.getOrDefault("action_copy_to_clipboard", "Copied"))
                    },
                ) { Text(stringRes("action_copy_to_clipboard", "Copy")) }
            },
            confirmButton = {
                TextButton(onClick = { showDebugInfo = false }) { Text(stringRes("action_close", "Close")) }
            },
        )
    }

    if (showCrashLog) {
        var logFilter by remember { mutableStateOf("") }
        var logTick by remember { mutableIntStateOf(0) }
        val logScroll = rememberScrollState()
        val rawLog = remember(showCrashLog, logTick) {
            if (crashLogFile.exists()) {
                runCatching { crashLogFile.readText(Charsets.UTF_8).takeLast(30_000) }
                    .getOrDefault("Could not read crash.log")
            } else {
                "No crash.log at ${crashLogFile.absolutePath}"
            }
        }
        val displayedLog = remember(rawLog, logFilter) {
            val q = logFilter.trim().lowercase(Locale.ROOT)
            if (q.isEmpty()) {
                rawLog
            } else {
                rawLog.lineSequence().filter { it.lowercase(Locale.ROOT).contains(q) }.joinToString("\n")
                    .ifBlank { "(No matches)" }
            }
        }
        AlertDialog(
            onDismissRequest = { showCrashLog = false },
            title = { Text(stringRes("desktop_log_viewer", "Log viewer (crash.log)")) },
            text = {
                Column(
                    modifier = Modifier.width(620.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = logFilter,
                        onValueChange = { logFilter = it },
                        placeholder = { Text(stringRes("action_filter", "Filter…")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Box(modifier = Modifier.fillMaxWidth().height(340.dp)) {
                        Text(
                            text = displayedLog,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            modifier = Modifier.fillMaxSize().verticalScroll(logScroll).padding(end = 10.dp),
                        )
                        DesktopVerticalScrollbar(logScroll)
                    }
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = {
                            runCatching {
                                Toolkit.getDefaultToolkit().systemClipboard.setContents(
                                    StringSelection(rawLog),
                                    null,
                                )
                            }
                            appState.showMessage(strings.getOrDefault("action_copy_to_clipboard", "Copied"))
                        },
                    ) { Text(stringRes("action_copy_to_clipboard", "Copy")) }
                    TextButton(
                        onClick = {
                            pickFileAsync(
                                title = strings.getOrDefault("pref_dump_crash_logs", "Export log"),
                                extensions = listOf("txt", "log"),
                                saveMode = true,
                                defaultName = "animetail-crash.log",
                            ) { file ->
                                if (file != null) {
                                    runCatching { file.writeText(rawLog, Charsets.UTF_8) }
                                    appState.showMessage(strings.getOrDefault("action_save", "Saved"))
                                }
                            }
                        },
                    ) { Text(stringRes("action_save", "Export")) }
                    TextButton(
                        onClick = {
                            runCatching { if (crashLogFile.exists()) crashLogFile.delete() }
                            logTick++
                            appState.showMessage(strings.getOrDefault("desktop_clear", "Cleared"))
                        },
                    ) { Text(stringRes("desktop_clear", "Clear")) }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCrashLog = false }) { Text(stringRes("action_close", "Close")) }
            },
        )
    }
}

@Composable
private fun AboutSettingsPane(appState: DesktopAppState, highlightedKey: String?) {
    val scope = rememberCoroutineScope()
    val strings = LocalStrings.current
    val libMpvStatus = remember { LibMpvLoader.load() }
    var checkingUpdate by remember { mutableStateOf(false) }
    var availableRelease by remember { mutableStateOf<AppUpdateRelease?>(null) }
    var showLicenses by remember { mutableStateOf(false) }

    Column {
        LogoHeader()
        HighlightableSection("about_updates", highlightedKey) {
            Column {
                TextPreferenceWidget(
                    title = stringRes("version", "Version"),
                    subtitle = "${DesktopAppState.APP_VERSION} (Compose Multiplatform / Kotlin JVM)",
                    onClick = {
                        val info = buildDebugInfoText(appState)
                        runCatching {
                            Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(info), null)
                        }
                        appState.showMessage(strings.getOrDefault("action_copy_to_clipboard", "Debug info copied"))
                    },
                )
                TextPreferenceWidget(
                    title = if (checkingUpdate) {
                        stringRes("loading", "Checking for updates…")
                    } else {
                        stringRes("check_for_updates", "Check for updates")
                    },
                    subtitle = "GitHub Releases",
                    onClick = {
                        if (!checkingUpdate) {
                            scope.launch {
                                checkingUpdate = true
                                appState.checkAppUpdate()
                                    .onSuccess { rel ->
                                        if (rel != null) {
                                            availableRelease = rel
                                        } else {
                                            appState.showMessage(
                                                strings.getOrDefault(
                                                    "update_check_no_new_updates",
                                                    "No new updates available",
                                                ),
                                            )
                                        }
                                    }
                                    .onFailure { err ->
                                        appState.showMessage("Error: ${err.message}")
                                    }
                                checkingUpdate = false
                            }
                        }
                    },
                )
                TextPreferenceWidget(
                    title = stringRes("whats_new", "What's new"),
                    subtitle = stringRes("desktop_changelog", "Changelog"),
                    icon = Icons.Default.NewReleases,
                    onClick = { openUrlInBrowser("https://github.com/Animetailapp/Animetail/releases") },
                )
                TextPreferenceWidget(
                    title = stringRes("pref_onboarding_guide", "Run setup guide"),
                    subtitle = stringRes("getting_started_guide", "Getting started guide"),
                    onClick = {
                        appState.settingsStore.update { it.copy(onboardingCompleted = false) }
                    },
                )
            }
        }

        TextPreferenceWidget(
            title = stringRes("label_data_storage", "Data directory"),
            subtitle = appState.paths.rootDir.absolutePath,
            onClick = {
                runCatching {
                    Toolkit.getDefaultToolkit().systemClipboard.setContents(
                        StringSelection(appState.paths.rootDir.absolutePath),
                        null,
                    )
                }
                appState.showMessage(strings.getOrDefault("action_copy_to_clipboard", "Copied"))
            },
        )
        TextPreferenceWidget(
            title = "libmpv",
            subtitle = libMpvStatus.fold(
                onSuccess = { "${it.version} (${it.source})" },
                onFailure = { it.message ?: "Unavailable" },
            ),
            onClick = {},
        )

        HorizontalDivider()
        HighlightableSection("about_licenses", highlightedKey) {
            Column {
                TextPreferenceWidget(
                    title = stringRes("help_translate", "Help translate"),
                    onClick = { openUrlInBrowser("https://aniyomi.org/docs/contribute#translation") },
                )
                TextPreferenceWidget(
                    title = stringRes("desktop_licenses", "Open-source licenses"),
                    subtitle = "Kotlin, Compose, libmpv, OkHttp, Jsoup, Coil, SQLite JDBC",
                    onClick = { showLicenses = true },
                )
                TextPreferenceWidget(
                    title = stringRes("privacy_policy", "Privacy policy"),
                    onClick = { openUrlInBrowser("https://aniyomi.org/privacy/") },
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                ) {
                    OutlinedButton(onClick = { openUrlInBrowser("https://akiled.org") }) {
                        Icon(Icons.Default.Public, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringRes("desktop_website", "Website"))
                    }
                    OutlinedButton(onClick = { openUrlInBrowser("https://discord.gg/F32UjdJZrR") }) {
                        Icon(Icons.Default.Forum, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringRes("desktop_discord", "Discord"))
                    }
                    OutlinedButton(onClick = { openUrlInBrowser("https://github.com/Animetailapp/Animetail") }) {
                        Icon(Icons.Default.Code, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("GitHub")
                    }
                }
            }
        }
    }

    availableRelease?.let { rel ->
        val notesScroll = rememberScrollState()
        AlertDialog(
            onDismissRequest = { availableRelease = null },
            title = { Text(rel.title) },
            text = {
                Box(modifier = Modifier.heightIn(max = 360.dp)) {
                    Column(modifier = Modifier.verticalScroll(notesScroll).padding(end = 10.dp)) {
                        Text(rel.versionTag, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Text(rel.notes, style = MaterialTheme.typography.bodySmall)
                    }
                    DesktopVerticalScrollbar(notesScroll)
                }
            },
            dismissButton = {
                TextButton(onClick = { availableRelease = null }) { Text(stringRes("action_cancel", "Later")) }
            },
            confirmButton = {
                Button(
                    onClick = {
                        openUrlInBrowser(rel.releaseUrl)
                        availableRelease = null
                    },
                ) { Text(stringRes("action_download", "Download")) }
            },
        )
    }

    if (showLicenses) {
        val licScroll = rememberScrollState()
        AlertDialog(
            onDismissRequest = { showLicenses = false },
            title = { Text(stringRes("desktop_licenses", "Open-source licenses")) },
            text = {
                Box(modifier = Modifier.heightIn(max = 360.dp)) {
                    Column(
                        modifier = Modifier.verticalScroll(licScroll).padding(end = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf(
                            "Animetail — Apache License 2.0",
                            "Compose Multiplatform / Kotlin — Apache License 2.0",
                            "libmpv — LGPL-2.1+ / GPL-2.0+",
                            "OkHttp & Okio — Apache License 2.0",
                            "Coil 3 — Apache License 2.0",
                            "Jsoup — MIT License",
                            "SQLite JDBC — Apache License 2.0",
                            "JNA — Apache License 2.0 / LGPL-2.1",
                            "dex2jar — Apache License 2.0",
                            "apk-parser — BSD 2-Clause",
                        ).forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
                    }
                    DesktopVerticalScrollbar(licScroll)
                }
            },
            confirmButton = {
                TextButton(onClick = { showLicenses = false }) { Text(stringRes("action_close", "Close")) }
            },
        )
    }
}

private fun buildDebugInfoText(appState: DesktopAppState): String {
    val libMpvInfo = LibMpvLoader.load()
    return buildString {
        appendLine("Animetail Desktop: ${DesktopAppState.APP_VERSION}")
        appendLine("OS: ${System.getProperty("os.name")} ${System.getProperty("os.version")}")
        appendLine("Arch: ${System.getProperty("os.arch")}")
        appendLine("JVM: ${System.getProperty("java.version")} (${System.getProperty("java.vendor")})")
        appendLine(
            "libmpv: ${
                libMpvInfo.fold(
                    onSuccess = { "${it.version} (${it.source})" },
                    onFailure = { "Error: ${it.message}" },
                )
            }",
        )
        appendLine("Anime library: ${appState.db.getLibraryEntries(MediaType.ANIME).size}")
        appendLine("Manga library: ${appState.db.getLibraryEntries(MediaType.MANGA).size}")
        appendLine("Installed extensions: ${appState.db.getInstalledExtensions().size}")
        appendLine("Extension stores: ${appState.db.getExtensionRepos().size}")
        appendLine("Data directory: ${appState.paths.rootDir.absolutePath}")
    }
}

@Composable
private fun BackupCheckRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun ClearDatabaseDialog(
    appState: DesktopAppState,
    initialType: MediaType = MediaType.ANIME,
    onDismiss: () -> Unit,
) {
    val strings = LocalStrings.current
    var activeType by remember(initialType) { mutableStateOf(initialType) }
    var excludeWithReadOrHistory by remember { mutableStateOf(true) }
    var refreshTick by remember { mutableIntStateOf(0) }
    val counts = remember(activeType, refreshTick) {
        appState.db.getNonLibrarySourceCounts(activeType)
    }
    var selected by remember(activeType, refreshTick) { mutableStateOf<Set<Long>>(emptySet()) }
    val scrollState = rememberScrollState()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (activeType == MediaType.ANIME) {
                    stringRes("pref_clear_anime_database", "Clear Anime database")
                } else {
                    stringRes("pref_clear_manga_database", "Clear Manga database")
                },
            )
        },
        text = {
            Column(
                modifier = Modifier.width(440.dp).heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    if (activeType == MediaType.ANIME) {
                        stringRes("pref_clear_anime_database_summary", "Delete anime entries not in your library.")
                    } else {
                        stringRes("pref_clear_manga_database_summary", "Delete manga entries not in your library.")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { excludeWithReadOrHistory = !excludeWithReadOrHistory },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = excludeWithReadOrHistory,
                        onCheckedChange = { excludeWithReadOrHistory = it },
                    )
                    Text(
                        stringRes("clear_db_exclude_read", "Keep entries with read chapters"),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = activeType == MediaType.ANIME,
                        onClick = { activeType = MediaType.ANIME },
                        label = { Text(stringRes("label_anime", "Anime")) },
                    )
                    FilterChip(
                        selected = activeType == MediaType.MANGA,
                        onClick = { activeType = MediaType.MANGA },
                        label = { Text(stringRes("label_manga", "Manga")) },
                    )
                }
                if (counts.isEmpty()) {
                    Text(
                        stringRes("empty_screen", "Nothing to clear."),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                } else {
                    Box(modifier = Modifier.weight(1f, fill = false).fillMaxWidth()) {
                        Column(modifier = Modifier.fillMaxWidth().verticalScroll(scrollState).padding(end = 10.dp)) {
                            counts.forEach { item ->
                                val sourceName = appState.extensionManager.getSourceName(item.mediaType, item.sourceId)
                                val checked = item.sourceId in selected
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selected = if (checked) {
                                                selected - item.sourceId
                                            } else {
                                                selected + item.sourceId
                                            }
                                        }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = { isChk ->
                                            selected = if (isChk) selected + item.sourceId else selected - item.sourceId
                                        },
                                    )
                                    Text(sourceName, modifier = Modifier.weight(1f))
                                    Text(
                                        "${item.count}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                        DesktopVerticalScrollbar(scrollState)
                    }
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringRes("action_close", "Close")) } },
        confirmButton = {
            Button(
                enabled = selected.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                onClick = {
                    val deleted = appState.db.clearEntriesBySource(
                        mediaType = activeType,
                        sourceIds = selected.toList(),
                        excludeWithReadOrHistory = excludeWithReadOrHistory,
                    )
                    selected = emptySet()
                    refreshTick++
                    appState.showMessage("${strings.getOrDefault("action_delete", "Deleted")}: $deleted")
                },
            ) { Text(stringRes("action_delete", "Delete")) }
        },
    )
}

@Composable
private fun CustomButtonsManagerDialog(appState: DesktopAppState, onDismiss: () -> Unit) {
    val dbVersion by appState.db.changes.collectAsState()
    val buttons = remember(dbVersion) { appState.db.getCustomButtons() }
    var editing by remember { mutableStateOf<CustomButtonItem?>(null) }
    val scrollState = rememberScrollState()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringRes("pref_player_custom_button", "Custom buttons")) },
        text = {
            Box(modifier = Modifier.width(500.dp).heightIn(max = 460.dp)) {
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(scrollState).padding(end = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = {
                            editing = CustomButtonItem(name = "", sortIndex = buttons.size.toLong())
                        },
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringRes("action_add", "Add"))
                    }
                    if (buttons.isEmpty()) {
                        Text(
                            stringRes("empty_screen", "No custom buttons yet."),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        buttons.forEach { btn ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(btn.name, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            btn.content.ifBlank { "—" },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    IconButton(onClick = { appState.db.toggleCustomButtonFavorite(btn.id) }) {
                                        Icon(
                                            if (btn.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                                            contentDescription = null,
                                            tint = if (btn.isFavorite) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                        )
                                    }
                                    IconButton(onClick = { editing = btn }) {
                                        Icon(Icons.Default.Edit, contentDescription = stringRes("action_edit", "Edit"))
                                    }
                                    IconButton(onClick = { appState.db.deleteCustomButton(btn.id) }) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = stringRes("action_delete", "Delete"),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                DesktopVerticalScrollbar(scrollState)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringRes("action_close", "Close")) } },
    )

    editing?.let { target ->
        var name by remember(target) { mutableStateOf(target.name) }
        var content by remember(target) { mutableStateOf(target.content) }
        var longPress by remember(target) { mutableStateOf(target.longPressContent) }
        var onStartup by remember(target) { mutableStateOf(target.onStartup) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = {
                Text(
                    if (target.id > 0L) stringRes("action_edit", "Edit") else stringRes("action_add", "Add"),
                )
            },
            text = {
                Column(
                    modifier = Modifier.width(460.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(stringRes("name", "Name")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = content,
                        onValueChange = { content = it },
                        label = { Text(stringRes("desktop_mpv_cmd_click", "mpv commands (click)")) },
                        placeholder = { Text("seek 85 relative") },
                        minLines = 2,
                        maxLines = 5,
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = longPress,
                        onValueChange = { longPress = it },
                        label = { Text(stringRes("desktop_mpv_cmd_long_click", "mpv commands (long click)")) },
                        minLines = 2,
                        maxLines = 4,
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = onStartup,
                        onValueChange = { onStartup = it },
                        label = { Text(stringRes("desktop_mpv_cmd_startup", "mpv commands (on startup)")) },
                        minLines = 2,
                        maxLines = 4,
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { editing = null }) { Text(stringRes("action_cancel", "Cancel")) }
            },
            confirmButton = {
                Button(
                    enabled = name.isNotBlank(),
                    onClick = {
                        appState.db.upsertCustomButton(
                            target.copy(
                                name = name.trim(),
                                content = content.trim(),
                                longPressContent = longPress.trim(),
                                onStartup = onStartup.trim(),
                            ),
                        )
                        editing = null
                    },
                ) { Text(stringRes("action_save", "Save")) }
            },
        )
    }
}

@Composable
private fun SettingsGroupBlock(title: String, content: @Composable () -> Unit) {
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

@Composable
private fun TrackerStatusRow(username: String?, onLogout: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = username ?: stringRes("off", "Not logged in"),
            fontWeight = FontWeight.SemiBold,
            color = if (username != null) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
        if (username != null) {
            OutlinedButton(onClick = onLogout) { Text(stringRes("logout", "Log out")) }
        }
    }
}

@Composable
private fun TokenTrackerSection(
    connectedName: String?,
    tokenInput: String,
    onTokenChange: (String) -> Unit,
    placeholder: String,
    onSave: () -> Unit,
    onLogout: () -> Unit,
) {
    TrackerStatusRow(connectedName, onLogout)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = tokenInput,
            onValueChange = onTokenChange,
            label = { Text(placeholder) },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.weight(1f),
        )
        Button(onClick = onSave, enabled = tokenInput.isNotBlank()) { Text(stringRes("action_save", "Save")) }
    }
}

private fun formatBytes(bytes: Long): String {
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

private val BACKUP_PROTO_SCHEMA = """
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

private fun formatCategoryFilterSummary(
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
private fun CategoryIncludeExcludeDialog(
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

@Composable
private fun WorkerInfoDialog(
    appState: DesktopAppState,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val settings by appState.settingsStore.settings.collectAsState()
    val updateProgress by appState.libraryUpdater.progress.collectAsState()
    val downloadQueue by appState.downloadManager.queue.collectAsState()
    val downloadsPaused by appState.downloadManager.isPaused.collectAsState()
    val discordConnected by appState.discordRpc.isConnected.collectAsState()
    val extUpdatesCount by appState.extensionUpdatesCount.collectAsState()

    val activeDownloads = downloadQueue.count { it.status == DownloadStatus.DOWNLOADING }
    val queuedDownloads = downloadQueue.count { it.status == DownloadStatus.QUEUED }
    val errorDownloads = downloadQueue.count { it.status == DownloadStatus.ERROR }
    val completedDownloads = downloadQueue.count { it.status == DownloadStatus.COMPLETED }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringRes("desktop_worker_info", "Background jobs")) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                WorkerStatusCard(
                    title = stringRes("label_recent_updates", "Library updater"),
                    subtitle = if (updateProgress.isRunning) {
                        "${updateProgress.current}/${updateProgress.total} • ${updateProgress.currentTitle}"
                    } else {
                        "${stringRes("pref_library_update_interval", "Interval")}: " +
                            if (settings.libraryUpdateIntervalHours == 0) {
                                stringRes("off", "Off")
                            } else {
                                "${settings.libraryUpdateIntervalHours}h"
                            }
                    },
                    actionLabel = if (updateProgress.isRunning) {
                        stringRes("action_stop", "Stop")
                    } else {
                        stringRes("action_update_library", "Run now")
                    },
                    onAction = {
                        if (updateProgress.isRunning) {
                            appState.libraryUpdater.stop()
                        } else {
                            appState.libraryUpdater.startGlobalUpdate()
                        }
                    },
                )
                WorkerStatusCard(
                    title = stringRes("label_download_queue", "Download queue"),
                    subtitle = buildString {
                        append(if (downloadsPaused) "PAUSED • " else "")
                        append("Active: $activeDownloads • Queued: $queuedDownloads")
                        append(" • Done: $completedDownloads • Err: $errorDownloads")
                    },
                    actionLabel = if (downloadsPaused) {
                        stringRes("action_resume", "Resume")
                    } else {
                        stringRes("action_pause", "Pause")
                    },
                    onAction = {
                        if (downloadsPaused) appState.downloadManager.resume() else appState.downloadManager.pause()
                    },
                )
                WorkerStatusCard(
                    title = stringRes("pref_backup_interval", "Auto-backup"),
                    subtitle = if (settings.autoBackupIntervalHours == 0) {
                        stringRes("off", "Off")
                    } else {
                        "${settings.autoBackupIntervalHours}h"
                    },
                    actionLabel = stringRes("desktop_action_create_backup", "Run now"),
                    onAction = { appState.runAutoBackupNow() },
                )
                WorkerStatusCard(
                    title = "SyncYomi",
                    subtitle = if (settings.syncYomiUrl.isNotBlank() && settings.syncYomiApiKey.isNotBlank()) {
                        settings.syncYomiUrl
                    } else {
                        stringRes("off", "Not configured")
                    },
                    actionLabel = stringRes("desktop_action_sync", "Sync now"),
                    actionEnabled = settings.syncYomiUrl.isNotBlank() && settings.syncYomiApiKey.isNotBlank(),
                    onAction = { appState.launchSyncYomiNow() },
                )
                WorkerStatusCard(
                    title = "Google Drive Sync",
                    subtitle = if (settings.googleDriveToken.isNotBlank()) {
                        settings.googleDriveEmail.ifBlank { "Connected" }
                    } else {
                        stringRes("off", "Not configured")
                    },
                    actionLabel = stringRes("desktop_action_sync", "Sync now"),
                    actionEnabled = settings.googleDriveToken.isNotBlank(),
                    onAction = { appState.launchGoogleDriveSyncNow() },
                )
                WorkerStatusCard(
                    title = "Discord RPC",
                    subtitle = when {
                        !settings.discordRpcEnabled -> stringRes("off", "Off")
                        discordConnected -> "Connected"
                        else -> "Waiting / disconnected"
                    },
                    actionLabel = null,
                    onAction = {},
                )
                WorkerStatusCard(
                    title = stringRes("label_extensions", "Extension updates"),
                    subtitle = "$extUpdatesCount",
                    actionLabel = stringRes("desktop_action_check_updates", "Check now"),
                    onAction = {
                        scope.launch {
                            appState.refreshExtensionUpdatesCount()
                        }
                    },
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringRes("action_close", "Close")) }
        },
    )
}

@Composable
private fun WorkerStatusCard(
    title: String,
    subtitle: String,
    actionLabel: String?,
    onAction: () -> Unit,
    actionEnabled: Boolean = true,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (actionLabel != null) {
                TextButton(onClick = onAction, enabled = actionEnabled) {
                    Text(actionLabel)
                }
            }
        }
    }
}
