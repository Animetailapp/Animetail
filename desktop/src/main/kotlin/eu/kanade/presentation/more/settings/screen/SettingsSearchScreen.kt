package eu.kanade.presentation.more.settings.screen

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
import eu.kanade.presentation.more.settings.screen.AdvancedSettingsPane
import eu.kanade.presentation.more.settings.screen.AppearanceSettingsPane
import eu.kanade.presentation.more.settings.screen.BackupCheckRow
import eu.kanade.presentation.more.settings.screen.BrowseSettingsPane
import eu.kanade.presentation.more.settings.screen.CategoryIncludeExcludeDialog
import eu.kanade.presentation.more.settings.screen.ConnectionsSettingsPane
import eu.kanade.presentation.more.settings.screen.DataSettingsPane
import eu.kanade.presentation.more.settings.screen.DownloadsSettingsPane
import eu.kanade.presentation.more.settings.screen.HighlightableSection
import eu.kanade.presentation.more.settings.screen.LibrarySettingsPane
import eu.kanade.presentation.more.settings.screen.ReaderSettingsPane
import eu.kanade.presentation.more.settings.screen.SecuritySettingsPane
import eu.kanade.presentation.more.settings.screen.SettingsCategory
import eu.kanade.presentation.more.settings.screen.SettingsGroupBlock
import eu.kanade.presentation.more.settings.screen.SettingsSearchEntry
import eu.kanade.presentation.more.settings.screen.TrackersSettingsPane
import eu.kanade.presentation.more.settings.screen.about.AboutSettingsPane
import eu.kanade.presentation.more.settings.screen.advanced.ClearDatabaseDialog
import eu.kanade.presentation.more.settings.screen.appearance.AppLanguagePickerDialog
import eu.kanade.presentation.more.settings.screen.appearance.CustomThemeColorPickerDialog
import eu.kanade.presentation.more.settings.screen.buildSettingsSearchIndex
import eu.kanade.presentation.more.settings.screen.debug.BackupSchemaViewerDialog
import eu.kanade.presentation.more.settings.screen.debug.WorkerInfoDialog
import eu.kanade.presentation.more.settings.screen.debug.WorkerStatusCard
import eu.kanade.presentation.more.settings.screen.debug.buildDebugInfoText
import eu.kanade.presentation.more.settings.screen.formatBytes
import eu.kanade.presentation.more.settings.screen.formatCategoryFilterSummary
import eu.kanade.presentation.more.settings.screen.player.custombuttons.CustomButtonsManagerDialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import mihon.icons.simpleicons.Discord
import mihon.icons.simpleicons.Github
import mihon.icons.simpleicons.SimpleIcons
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.io.File
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

internal data class SettingsSearchEntry(
    val key: String,
    val category: SettingsCategory,
    val title: String,
    val group: String,
    val keywords: String = "",
)

internal val CUSTOM_COLOR_PRESETS = listOf(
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

internal fun buildSettingsSearchIndex(strings: DesktopStrings): List<SettingsSearchEntry> {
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
        e(
            "cover_theme",
            SettingsCategory.APPEARANCE,
            s("pref_theme_cover_based", "Cover theme"),
            themeGrp,
            "dynamic panorama overflow merge search filters",
        ),
        e(
            "app_language",
            SettingsCategory.APPEARANCE,
            s("pref_app_language", "App language"),
            displayGrp,
            "locale rtl",
        ),
        e(
            "date_format",
            SettingsCategory.APPEARANCE,
            s("pref_date_format", "Date format"),
            displayGrp,
            "date time 12h 24h",
        ),
        e("relative_time", SettingsCategory.APPEARANCE, s("pref_relative_format", "Relative"), displayGrp, "today"),
        e(
            "nav_tabs",
            SettingsCategory.APPEARANCE,
            s("pref_show_home_tab", "Navigation"),
            displayGrp,
            "home updates labels",
        ),
        e(
            "nav_tabs",
            SettingsCategory.APPEARANCE,
            s("desktop_minimize_to_tray", "Minimize to tray"),
            displayGrp,
            "tray exit",
        ),
        // Library
        e(
            "lib_display",
            SettingsCategory.LIBRARY,
            s("action_display_mode", "Display mode"),
            displayGrp,
            "grid list categorized",
        ),
        e(
            "lib_display",
            SettingsCategory.LIBRARY,
            s("desktop_group_by", "Group by"),
            displayGrp,
            "group category source swipe",
        ),
        e(
            "lib_categories",
            SettingsCategory.LIBRARY,
            s("categories", "Categories"),
            s("categories", "Cat"),
            "default secret",
        ),
        e(
            "lib_updates",
            SettingsCategory.LIBRARY,
            s("pref_library_update_interval", "Updates"),
            displayGrp,
            "auto badge banner seasons duplicate",
        ),
        e(
            "lib_updates",
            SettingsCategory.LIBRARY,
            s("desktop_smart_airing_updates", "Smart airing updates"),
            displayGrp,
            "airing interval ongoing",
        ),
        e(
            "lib_badges",
            SettingsCategory.LIBRARY,
            s("action_display_download_badge", "Badges"),
            displayGrp,
            "unread local",
        ),
        // Player
        e(
            "player_decoder",
            SettingsCategory.PLAYER,
            s("desktop_player_hwdec", "Decoder"),
            "libmpv",
            "hwdec gpu deband yuv420p cache",
        ),
        e(
            "player_decoder",
            SettingsCategory.PLAYER,
            s("pref_deinterlace", "Deinterlace"),
            "libmpv",
            "deinterlace interpolation",
        ),
        e(
            "player_decoder",
            SettingsCategory.PLAYER,
            s("desktop_clear_hoster_cache", "Clear hoster cache"),
            "libmpv",
            "hoster cache switching failure empty",
        ),
        e(
            "player_aniskip",
            SettingsCategory.PLAYER,
            "AniSkip",
            playerGrp,
            "opening ending recap skip intro autoplay volume track media double tap",
        ),
        e(
            "player_cast",
            SettingsCategory.PLAYER,
            s("desktop_always_play_cast", "Always play on cast"),
            playerGrp,
            "cast dlna speed queue av1",
        ),
        e(
            "player_subs",
            SettingsCategory.PLAYER,
            s("desktop_subtitles", "Subtitles & audio"),
            playerGrp,
            "sub font ass pitch volume whitelist blacklist",
        ),
        e(
            "player_mpv_conf",
            SettingsCategory.PLAYER,
            s("desktop_mpv_config_editor", "mpv.conf & input.conf"),
            playerGrp,
            "external custom buttons lua user files",
        ),
        e(
            "player_torrent",
            SettingsCategory.PLAYER,
            s("pref_player_torrents_enable", "TorrServer"),
            torrentGrp,
            "torrent magnet port cache preload proxy trackers",
        ),
        // Reader
        e(
            "reader_mode",
            SettingsCategory.READER,
            s("pref_viewer_type", "Reading mode"),
            readerGrp,
            "webtoon ltr rtl zoom margin layout",
        ),
        e(
            "reader_tap_zones",
            SettingsCategory.READER,
            s("desktop_tap_zone_mode", "Tap zones"),
            readerGrp,
            "scroll invert double tap navigator",
        ),
        e(
            "reader_filters",
            SettingsCategory.READER,
            s("pref_custom_color_filter", "Filters"),
            readerGrp,
            "brightness split tall",
        ),
        // Downloads
        e(
            "dl_location",
            SettingsCategory.DOWNLOADS,
            s("pref_storage_location", "Downloads"),
            dlGrp,
            "cbz local slots ahead speed limit hash filler exclude unseen unread external",
        ),
        // Trackers
        e(
            "trackers_sync",
            SettingsCategory.TRACKERS,
            s("pref_category_tracking", "Trackers"),
            trackGrp,
            "anilist mal kitsu tmdb komga kavita jellyfin",
        ),
        // Connections
        e(
            "discord_rpc",
            SettingsCategory.CONNECTIONS,
            discordGrp,
            discordGrp,
            "discord rpc presence buttons timestamps",
        ),
        e(
            "discord_accounts",
            SettingsCategory.CONNECTIONS,
            s("desktop_discord_accounts", "Discord accounts"),
            discordGrp,
            "account profile switch",
        ),
        // Browse
        e(
            "browse_ext",
            SettingsCategory.BROWSE,
            s("label_extensions", "Extensions"),
            browseGrp,
            "nsfw pinned repos feed filtering navigation hide library content warnings",
        ),
        // Data & Storage
        e("data_backup", SettingsCategory.DATA, s("label_backup", "Backup and restore"), backupGrp, "tachibk csv"),
        e("data_schema", SettingsCategory.DATA, s("desktop_backup_schema", "Backup schema"), backupGrp, "protobuf"),
        e("data_autobackup", SettingsCategory.DATA, s("pref_backup_interval", "Auto backup"), backupGrp, "interval"),
        e("data_syncyomi", SettingsCategory.DATA, "SyncYomi", syncGrp, "sync host api key trigger device gdrive"),
        e(
            "data_sync_triggers",
            SettingsCategory.DATA,
            s("pref_sync_options", "Sync trigger options"),
            syncGrp,
            "start resume backup",
        ),
        e(
            "data_storage",
            SettingsCategory.DATA,
            s("label_storage", "Storage"),
            storageGrp,
            "disk space downloads reindex covers",
        ),
        // Security
        e(
            "sec_pin",
            SettingsCategory.SECURITY,
            s("lock_with_biometrics", "App lock (PIN)"),
            secGrp,
            "pin password notification",
        ),
        e("sec_privacy", SettingsCategory.SECURITY, s("pref_incognito_mode", "Incognito"), secGrp, "secret hidden"),
        // Advanced
        e(
            "adv_cookies",
            SettingsCategory.ADVANCED,
            s("desktop_clear_cookies", "Clear cookies"),
            dataGrp,
            "cookies webview",
        ),
        e(
            "adv_cache",
            SettingsCategory.ADVANCED,
            s("pref_clear_chapter_cache", "Clear cache"),
            dataGrp,
            "cache dex auto",
        ),
        e(
            "adv_clear_db",
            SettingsCategory.ADVANCED,
            s("pref_clear_anime_database", "Clear database"),
            dataGrp,
            "database anime manga reset viewer",
        ),
        e(
            "adv_logs",
            SettingsCategory.ADVANCED,
            s("desktop_log_viewer", "Log viewer"),
            diagGrp,
            "crash debug worker verbose redact",
        ),
        e(
            "adv_network",
            SettingsCategory.ADVANCED,
            s("pref_dns_over_https", "DoH & Network"),
            netGrp,
            "flaresolverr user agent custom bootstrap",
        ),
        e(
            "adv_datasaver",
            SettingsCategory.ADVANCED,
            s("data_saver", "Data saver"),
            netGrp,
            "bandwidth hero wsrv jpeg gif",
        ),
        // About
        e("about_updates", SettingsCategory.ABOUT, s("check_for_updates", "Updates"), aboutGrp, "version changelog"),
        e("about_licenses", SettingsCategory.ABOUT, s("desktop_licenses", "Licenses"), aboutGrp, "privacy discord web"),
    )
}
