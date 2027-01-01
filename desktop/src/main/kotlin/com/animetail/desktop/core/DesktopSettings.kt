package com.animetail.desktop.core

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import com.animetail.desktop.i18n.DesktopStrings
import com.animetail.desktop.i18n.LocalStrings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File

@Serializable
enum class DesktopThemeMode(val displayName: String, val stringKey: String) {
    SYSTEM("System", "theme_system"),
    DARK("Dark", "theme_dark"),
    LIGHT("Light", "theme_light"),
    ;

    fun isDark(systemIsDark: Boolean): Boolean = when (this) {
        SYSTEM -> systemIsDark
        DARK -> true
        LIGHT -> false
    }

    fun localizedLabel(strings: DesktopStrings): String = strings.getOrDefault(stringKey, displayName)

    @Composable
    @ReadOnlyComposable
    fun localizedLabel(): String = localizedLabel(LocalStrings.current)
}

@Serializable
enum class DesktopColorTheme(val displayName: String, val stringKey: String) {
    DEFAULT("Animetail Blue", "label_default"),
    CUSTOM("Custom Theme", "theme_custom"),
    CLOUDFLARE("Cloudflare", "theme_cloudflare"),
    COTTONCANDY("Cottoncandy", "theme_cottoncandy"),
    DOOM("Doom", "theme_doom"),
    GREEN_APPLE("Green Apple", "theme_greenapple"),
    LAVENDER("Lavender", "theme_lavender"),
    MATRIX("Matrix", "theme_matrix"),
    MIDNIGHT_DUSK("Midnight Dusk", "theme_midnightdusk"),
    MOCHA("Mocha", "theme_mocha"),
    MONOCHROME("Monochrome", "theme_monochrome"),
    NORD("Nord", "theme_nord"),
    SAPPHIRE("Sapphire", "theme_sapphire"),
    STRAWBERRY("Strawberry Daiquiri", "theme_strawberrydaiquiri"),
    TAKO("Tako", "theme_tako"),
    TEAL_TURQUOISE("Teal & Turquoise", "theme_tealturquoise"),
    TIDAL_WAVE("Tidal Wave", "theme_tidalwave"),
    TOKYO_NIGHT("Tokyo Night", "theme_tokyonight"),
    YIN_YANG("Yin & Yang", "theme_yinyang"),
    YOTSUBA("Yotsuba", "theme_yotsuba"),
    ;

    fun localizedLabel(strings: DesktopStrings): String = strings.getOrDefault(stringKey, displayName)

    @Composable
    @ReadOnlyComposable
    fun localizedLabel(): String = localizedLabel(LocalStrings.current)
}

@Serializable
enum class ReaderMode(val displayName: String, val stringKey: String) {
    WEBTOON("Webtoon (Vertical)", "desktop_reader_webtoon"),
    CONTINUOUS_VERTICAL("Continuous vertical", "desktop_reader_continuous"),
    SINGLE_LTR("Single page (LTR)", "desktop_reader_ltr"),
    SINGLE_RTL("Single page (RTL)", "desktop_reader_rtl"),
    DOUBLE_PAGE("Double page", "desktop_reader_double"),
    ;

    fun localizedLabel(strings: DesktopStrings): String = strings.getOrDefault(stringKey, displayName)

    @Composable
    @ReadOnlyComposable
    fun localizedLabel(): String = localizedLabel(LocalStrings.current)
}

@Serializable
enum class ReaderScaleType(val displayName: String, val stringKey: String) {
    FIT_SCREEN("Fit screen", "desktop_scale_fit_screen"),
    FIT_WIDTH("Fit width", "desktop_scale_fit_width"),
    FIT_HEIGHT("Fit height", "desktop_scale_fit_height"),
    ORIGINAL("Original", "desktop_scale_original"),
    STRETCH("Stretch", "desktop_scale_stretch"),
    ;

    fun localizedLabel(strings: DesktopStrings): String = strings.getOrDefault(stringKey, displayName)

    @Composable
    @ReadOnlyComposable
    fun localizedLabel(): String = localizedLabel(LocalStrings.current)
}

@Serializable
enum class ReaderBackground(val displayName: String, val stringKey: String) {
    BLACK("Black", "desktop_bg_black"),
    GRAY("Gray", "desktop_bg_gray"),
    WHITE("White", "desktop_bg_white"),
    ;

    fun localizedLabel(strings: DesktopStrings): String = strings.getOrDefault(stringKey, displayName)

    @Composable
    @ReadOnlyComposable
    fun localizedLabel(): String = localizedLabel(LocalStrings.current)
}

@Serializable
enum class ReaderBlendMode(val displayName: String, val stringKey: String) {
    DEFAULT("Default", "desktop_blend_default"),
    MULTIPLY("Multiply", "desktop_blend_multiply"),
    SCREEN("Screen", "desktop_blend_screen"),
    OVERLAY("Overlay", "desktop_blend_overlay"),
    LIGHTEN("Lighten", "desktop_blend_lighten"),
    DARKEN("Darken", "desktop_blend_darken"),
    ;

    fun localizedLabel(strings: DesktopStrings): String = strings.getOrDefault(stringKey, displayName)

    @Composable
    @ReadOnlyComposable
    fun localizedLabel(): String = localizedLabel(LocalStrings.current)
}

@Serializable
enum class LibraryDisplayMode(val displayName: String, val stringKey: String) {
    COMPACT_GRID("Compact grid", "action_display_grid"),
    COMFORTABLE_GRID("Comfortable grid", "action_display_comfortable_grid"),
    COVER_ONLY_GRID("Cover-only grid", "action_display_cover_only_grid"),
    LIST("List", "action_display_list"),
    ;

    fun localizedLabel(strings: DesktopStrings): String = strings.getOrDefault(stringKey, displayName)

    @Composable
    @ReadOnlyComposable
    fun localizedLabel(): String = localizedLabel(LocalStrings.current)
}

@Serializable
enum class LibraryGroupMode(val displayName: String, val stringKey: String) {
    DEFAULT("By category", "desktop_group_default"),
    SOURCE("By source", "desktop_group_source"),
    TAG("By tag", "desktop_group_tag"),
    STATUS("By status", "desktop_group_status"),
    TRACKER("By tracker", "desktop_group_tracker"),
    UNGROUPED("Ungrouped", "desktop_group_ungrouped"),
    ;

    fun localizedLabel(strings: DesktopStrings): String = strings.getOrDefault(stringKey, displayName)

    @Composable
    @ReadOnlyComposable
    fun localizedLabel(): String = localizedLabel(LocalStrings.current)
}

@Serializable
enum class LibrarySortMode(val displayName: String, val stringKey: String) {
    ALPHABETICAL("Alphabetically", "action_sort_alpha"),
    LAST_UPDATE("Last update check", "action_sort_last_manga_update"),
    DATE_ADDED("Date added", "action_sort_date_added"),
    UNREAD_COUNT("Unread count", "action_sort_unread_count"),
    TOTAL_COUNT("Total entries", "action_sort_count"),
    LAST_READ("Last read", "action_sort_last_read"),
    LATEST_CHAPTER("Latest chapter", "action_sort_latest_chapter"),
    FETCH_DATE("Fetch date", "action_sort_episode_fetch_date"),
    AIRING_TIME("Airing time", "action_sort_airing_time"),
    TRACKER_SCORE("Tracker score", "action_sort_tracker_score"),
    RANDOM("Random", "action_sort_random"),
    ;

    fun localizedLabel(strings: DesktopStrings): String = strings.getOrDefault(stringKey, displayName)

    @Composable
    @ReadOnlyComposable
    fun localizedLabel(): String = localizedLabel(LocalStrings.current)
}

@Serializable
enum class HeroSource(val displayName: String, val stringKey: String) {
    BOTH("Library & Trackers", "desktop_hero_both"),
    LIBRARY_ONLY("Library only", "desktop_hero_library"),
    TRACKERS_ONLY("Trackers only", "desktop_hero_trackers"),
    ;

    fun localizedLabel(strings: DesktopStrings): String = strings.getOrDefault(stringKey, displayName)

    @Composable
    @ReadOnlyComposable
    fun localizedLabel(): String = localizedLabel(LocalStrings.current)
}

@Serializable
enum class PlayerAspectMode(val displayName: String, val stringKey: String) {
    FIT("Fit", "desktop_aspect_fit"),
    STRETCH("Stretch", "desktop_aspect_stretch"),
    CROP("Crop", "desktop_aspect_crop"),
    ;

    fun localizedLabel(strings: DesktopStrings): String = strings.getOrDefault(stringKey, displayName)

    @Composable
    @ReadOnlyComposable
    fun localizedLabel(): String = localizedLabel(LocalStrings.current)
}

@Serializable
enum class DecoderMode(val displayName: String, val stringKey: String) {
    AUTO_SAFE("Auto (Safe)", "desktop_decoder_auto_safe"),
    AUTO_COPY("Auto (HW Copy)", "desktop_decoder_auto_copy"),
    SW("Software", "desktop_decoder_sw"),
    ;

    fun localizedLabel(strings: DesktopStrings): String = strings.getOrDefault(stringKey, displayName)

    @Composable
    @ReadOnlyComposable
    fun localizedLabel(): String = localizedLabel(LocalStrings.current)
}

@Serializable
enum class DebandMode(val displayName: String, val stringKey: String) {
    NONE("None", "pref_debanding_none"),
    CPU("CPU", "pref_debanding_cpu"),
    GPU("GPU", "pref_debanding_gpu"),
    ;

    fun localizedLabel(strings: DesktopStrings): String = strings.getOrDefault(stringKey, displayName)

    @Composable
    @ReadOnlyComposable
    fun localizedLabel(): String = localizedLabel(LocalStrings.current)
}

@Serializable
enum class SkipMode(val displayName: String, val stringKey: String) {
    OFF("Off", "desktop_skip_off"),
    BUTTON("Button", "desktop_skip_button"),
    COUNTDOWN("Countdown", "desktop_skip_countdown"),
    AUTO("Auto", "desktop_skip_auto"),
    PLAY_NEXT("Play next episode", "desktop_skip_play_next"),
    ;

    fun localizedLabel(strings: DesktopStrings): String = strings.getOrDefault(stringKey, displayName)

    @Composable
    @ReadOnlyComposable
    fun localizedLabel(): String = localizedLabel(LocalStrings.current)
}

@Serializable
enum class DataSaverMode(val displayName: String, val stringKey: String) {
    NONE("Off", "desktop_skip_off"),
    BANDWIDTH_HERO("Bandwidth Hero", "desktop_ds_bandwidth_hero"),
    WSRV_NL("wsrv.nl", "desktop_ds_wsrv"),
    RESMUSH_IT("reSmush.it", "desktop_ds_resmush"),
    ;

    fun localizedLabel(strings: DesktopStrings): String = strings.getOrDefault(stringKey, displayName)

    @Composable
    @ReadOnlyComposable
    fun localizedLabel(): String = localizedLabel(LocalStrings.current)
}

@Serializable
enum class DohProviderOption(val displayName: String, val stringKey: String) {
    NONE("Off", "desktop_skip_off"),
    CLOUDFLARE("Cloudflare", "desktop_doh_cloudflare"),
    GOOGLE("Google", "desktop_doh_google"),
    ADGUARD("AdGuard", "desktop_doh_adguard"),
    QUAD9("Quad9", "desktop_doh_quad9"),
    MULLVAD("Mullvad", "desktop_doh_mullvad"),
    CONTROLD("Control D", "desktop_doh_controld"),
    CUSTOM("Custom", "desktop_custom"),
    ;

    fun localizedLabel(strings: DesktopStrings): String = strings.getOrDefault(stringKey, displayName)

    @Composable
    @ReadOnlyComposable
    fun localizedLabel(): String = localizedLabel(LocalStrings.current)
}

@Serializable
enum class ThemeStyle(val stringKey: String, val fallbackLabel: String) {
    TONAL_SPOT("pref_theme_cover_based_style_tonalspot", "Tonal Spot"),
    NEUTRAL("pref_theme_cover_based_style_neutral", "Neutral"),
    VIBRANT("pref_theme_cover_based_style_vibrant", "Vibrant"),
    EXPRESSIVE("pref_theme_cover_based_style_expressive", "Expressive"),
    RAINBOW("pref_theme_cover_based_style_rainbow", "Rainbow"),
    FRUIT_SALAD("pref_theme_cover_based_style_fruitsalad", "Fruit Salad"),
    MONOCHROME("pref_theme_cover_based_style_monochrome", "Monochrome"),
    FIDELITY("pref_theme_cover_based_style_fidelity", "Fidelity"),
    CONTENT("pref_theme_cover_based_style_content", "Content"),
    ;

    fun localizedLabel(strings: DesktopStrings): String = strings.getOrDefault(stringKey, fallbackLabel)

    @Composable
    @ReadOnlyComposable
    fun localizedLabel(): String = localizedLabel(LocalStrings.current)
}

@Serializable
enum class TorrentProxyMode(val stringKey: String, val fallbackLabel: String) {
    NONE("pref_player_torrents_proxy_mode_none", "Off"),
    TRACKER("pref_player_torrents_proxy_mode_tracker", "Trackers only"),
    PEERS("pref_player_torrents_proxy_mode_peers", "Peers only"),
    FULL("pref_player_torrents_proxy_mode_full", "Full"),
    ;

    fun localizedLabel(strings: DesktopStrings): String = strings.getOrDefault(stringKey, fallbackLabel)

    @Composable
    @ReadOnlyComposable
    fun localizedLabel(): String = localizedLabel(LocalStrings.current)
}

@Serializable
enum class PlayerTapAction(val stringKey: String, val fallbackLabel: String) {
    NONE("off", "Off"),
    PLAY_PAUSE("action_play", "Play / Pause"),
    SEEK_BACK("desktop_action_seek_back", "Seek back"),
    SEEK_FORWARD("desktop_action_seek_forward", "Seek forward"),
    PREV_EPISODE("action_previous_episode", "Previous episode"),
    NEXT_EPISODE("action_next_episode", "Next episode"),
    TOGGLE_MUTE("cast_mute", "Mute"),
    TOGGLE_FULLSCREEN("desktop_fullscreen", "Fullscreen"),
    TOGGLE_PIP("desktop_pip_mode", "Picture-in-Picture"),
    SCREENSHOT("desktop_screenshot_preview", "Screenshot"),
    ;

    fun localizedLabel(strings: DesktopStrings): String = strings.getOrDefault(stringKey, fallbackLabel)

    @Composable
    @ReadOnlyComposable
    fun localizedLabel(): String = localizedLabel(LocalStrings.current)
}

@Serializable
enum class SwipeAction(val stringKey: String, val fallbackLabel: String) {
    DISABLED("off", "Disabled"),
    TOGGLE_SEEN("action_mark_as_seen", "Toggle seen/read"),
    TOGGLE_BOOKMARK("action_bookmark", "Toggle bookmark"),
    DOWNLOAD("action_download", "Download"),
    DELETE("action_delete", "Delete"),
    FILLER("action_fillermark_episode", "Toggle filler"),
    CAST("action_cast", "Cast"),
    ;

    fun localizedLabel(strings: DesktopStrings): String = strings.getOrDefault(stringKey, fallbackLabel)

    @Composable
    @ReadOnlyComposable
    fun localizedLabel(): String = localizedLabel(LocalStrings.current)
}

@Serializable
enum class LibraryProgressBannerStyle(val stringKey: String, val fallbackLabel: String) {
    LINEAR("desktop_banner_linear", "Linear bar"),
    CARD("desktop_banner_card", "Card"),
    COMPACT("desktop_banner_compact", "Compact"),
    ;

    fun localizedLabel(strings: DesktopStrings): String = strings.getOrDefault(stringKey, fallbackLabel)

    @Composable
    @ReadOnlyComposable
    fun localizedLabel(): String = localizedLabel(LocalStrings.current)
}

@Serializable
enum class HomeMediaFilter(val stringKey: String, val fallbackLabel: String) {
    ALL("label_all", "All"),
    VIDEO_ONLY("label_anime", "Anime"),
    MANGA_ONLY("label_manga", "Manga"),
    ;

    fun localizedLabel(strings: DesktopStrings): String = strings.getOrDefault(stringKey, fallbackLabel)

    @Composable
    @ReadOnlyComposable
    fun localizedLabel(): String = localizedLabel(LocalStrings.current)
}

@Serializable
enum class TappingInvertMode(val stringKey: String, val fallbackLabel: String) {
    NONE("tapping_inverted_none", "None"),
    HORIZONTAL("tapping_inverted_horizontal", "Horizontal"),
    VERTICAL("tapping_inverted_vertical", "Vertical"),
    BOTH("tapping_inverted_both", "Both"),
    ;

    fun localizedLabel(strings: DesktopStrings): String = strings.getOrDefault(stringKey, fallbackLabel)

    @Composable
    @ReadOnlyComposable
    fun localizedLabel(): String = localizedLabel(LocalStrings.current)
}

@Serializable
enum class CastSendMode(val stringKey: String, val fallbackLabel: String) {
    DIRECT_CAST("desktop_cast_direct", "Direct Cast"),
    DLNA("cast_device_type_dlna", "DLNA"),
    ASK("default_category_summary", "Always ask"),
    ;

    fun localizedLabel(strings: DesktopStrings): String = strings.getOrDefault(stringKey, fallbackLabel)

    @Composable
    @ReadOnlyComposable
    fun localizedLabel(): String = localizedLabel(LocalStrings.current)
}

@Serializable
data class CategoryDisplayOverride(
    val displayMode: LibraryDisplayMode? = null,
    val sortMode: LibrarySortMode? = null,
    val sortAsc: Boolean? = null,
    val columns: Int? = null,
)

@Serializable
data class DiscordAccountProfile(
    val id: String,
    val name: String,
    val token: String = "",
    val customMessage: String = "",
    val activityType: Int = 3,
    val buttonLabel: String = "",
    val buttonUrl: String = "",
    val useChapterTitle: Boolean = false,
    val showProgress: Boolean = true,
    val showTimestamps: Boolean = true,
    val incognito: Boolean = false,
)

/**
 * Escapes commas inside saved hoster/server names (parity with Android commit #686).
 * Preserves legacy plain comma-separated lists and lone backslashes saved before escaping.
 */
object HosterNameCodec {
    fun parseNames(raw: String): List<String> {
        val names = mutableListOf<String>()
        val current = StringBuilder()
        var index = 0
        while (index < raw.length) {
            val char = raw[index]
            val next = raw.getOrNull(index + 1)
            if (char == '\\' && (next == ',' || next == '\\')) {
                current.append(next)
                index += 2
                continue
            }
            if (char == ',') {
                names += current.toString()
                current.clear()
            } else {
                current.append(char)
            }
            index++
        }
        names += current.toString()
        return names.map { it.trim() }.filter { it.isNotEmpty() }
    }

    fun joinNames(names: Iterable<String>): String =
        names.joinToString(", ") { it.replace("\\", "\\\\").replace(",", "\\,") }
}

@Serializable
data class PlayerExtraSettings(
    val useExternalPlayerByDefault: Boolean = false,
    val castDefaultSpeed: Float = 1.0f,
    val torrentServerEnabled: Boolean = false,
    val torrentServerHost: String = "http://127.0.0.1",
    val torrentServerPort: Int = 8090,
    val torrentServerUsername: String = "",
    val torrentServerPassword: String = "",
    val torrentServerCacheSizeMb: Int = 64,
    val torrentServerPreloadEnabled: Boolean = true,
    val torrentServerPreloadPercent: Int = 5,
    val torrentTrackers: String = com.animetail.desktop.player.TorrentStreamService.DEFAULT_TRACKERS,
    val torrentProxyMode: TorrentProxyMode = TorrentProxyMode.NONE,
    val torrentProxyUrl: String = "",
    val preserveWatchingPosition: Boolean = false,
    val rememberPlayerBrightness: Boolean = false,
    val rememberPlayerVolume: Boolean = true,
    val rememberLastVideo: Boolean = true,
    val rememberTrackChoices: Boolean = true,
    val playFinishedDownload: Boolean = true,
    val hostersShowFailure: Boolean = false,
    val hostersShowEmpty: Boolean = false,
    val hostersSwitchOnError: Boolean = true,
    val treatEarlyEndAsError: Boolean = true,
    val preloadNextEpisode: Boolean = false,
    val clearVideoCacheWhenDone: Boolean = false,
    val playerBufferMb: Int = 64,
    val fastVideoStart: Boolean = true,
    val retryFailedVideoParts: Boolean = true,
    val videoCacheSizeMb: Int = 256,
    val prefetchVideoSegments: Boolean = true,
    val playerHideControls: Boolean = false,
    val playerDisplayVolumePercent: Boolean = true,
    val playerReduceMotion: Boolean = false,
    val playerTimeToDisappearSec: Int = 4,
    val playerPanelOpacity: Int = 180,
    val disableAniSkipWithChapters: Boolean = false,
    val playerTryHw: Boolean = true,
    val playerUseYuv420p: Boolean = false,
    val playerAudioDefaultLanguage: String = "",
    val playerSubWhitelist: String = "",
    val playerSubBlacklist: String = "",
    val playerSubBlackBars: Boolean = false,
    val playerSkipLengthSec: Int = 10,
    val playerSmoothSeek: Boolean = false,
    val playerLeftDoubleTap: PlayerTapAction = PlayerTapAction.SEEK_BACK,
    val playerCenterDoubleTap: PlayerTapAction = PlayerTapAction.PLAY_PAUSE,
    val playerRightDoubleTap: PlayerTapAction = PlayerTapAction.SEEK_FORWARD,
    val playerMediaPrevAction: PlayerTapAction = PlayerTapAction.PREV_EPISODE,
    val playerMediaPlayPauseAction: PlayerTapAction = PlayerTapAction.PLAY_PAUSE,
    val playerMediaNextAction: PlayerTapAction = PlayerTapAction.NEXT_EPISODE,
    val playerMpvUserFilesDir: String = "",
    val playerDetectOpEd: Boolean = true,
    val castSkipAv1Videos: Boolean = false,
    val castRetryOtherServer: Boolean = true,
    val castQueueAutoplay: Boolean = true,
    val dlnaAutoplayNext: Boolean = true,
    val castSendMode: CastSendMode = CastSendMode.DIRECT_CAST,
    val castServerPort: Int = 0,
    val castServerAutoStop: Boolean = true,
    val castTappedEpisodes: Boolean = false,
    val castKeepQueueOnDrop: Boolean = true,
    val castRememberSpeed: Boolean = false,
    val playerAspect: PlayerAspectMode = PlayerAspectMode.FIT,
    val playerHwDec: DecoderMode = DecoderMode.AUTO_SAFE,
    val playerGpuNext: Boolean = false,
    val playerDeband: DebandMode = DebandMode.NONE,
    val playerAutoPlayNext: Boolean = true,
    val playerMarkSeenPercent: Int = 85,
    val playerSkipIntroLength: Int = 85,
    val aniSkipEnabled: Boolean = true,
    val skipCountdownSec: Int = 5,
    val playerPreferredAudioLang: String = "jpn,ja,es,spa,en,eng",
    val playerPreferredSubLang: String = "es,spa,en,eng",
    val playerAudioPitchCorrection: Boolean = true,
    val playerAudioChannels: String = "auto-safe",
    val playerVolumeMax: Int = 200,
)

@Serializable
data class ReaderExtraSettings(
    val readerMode: ReaderMode = ReaderMode.WEBTOON,
    val readerScaleType: ReaderScaleType = ReaderScaleType.FIT_WIDTH,
    val readerDetectWebtoons: Boolean = true,
    val readerShowAutoScrollBar: Boolean = true,
    val readerDoubleTapAnimSpeed: Int = 1,
    val readerSkipReadChapters: Boolean = false,
    val readerSkipFilteredChapters: Boolean = true,
    val readerSkipDupeChapters: Boolean = true,
    val readerPreserveReadingPosition: Boolean = false,
    val readerPagePreloadAmount: Int = 4,
    val readerZoomStart: String = "AUTO",
    val readerCenterMargin: String = "NONE",
    val readerPageLayout: String = "SINGLE_PAGE",
    val readerCreateFolderPerManga: Boolean = false,
    val readerVerticalNavigator: Boolean = false,
    val readerVerticalNavigatorOnLeft: Boolean = false,
    val readerDoubleTapZoom: Boolean = true,
    val readerWebtoonDisableZoomOut: Boolean = false,
    val readerTapInvertMode: TappingInvertMode = TappingInvertMode.NONE,
    val readerShowReadingMode: Boolean = true,
    val readerShowNavigationOverlayOnStart: Boolean = false,
    val readerFullscreen: Boolean = true,
    val readerKeepScreenOn: Boolean = false,
    val readerFlashOnPageChange: Boolean = false,
    val readerFlashDurationMillis: Int = 1000,
    val readerFlashPageInterval: Int = 1,
    val readerFlashColor: String = "BLACK",
    val readerNavigateToPan: Boolean = true,
    val readerDualPageRotateToFit: Boolean = false,
    val readerDualPageRotateToFitInvert: Boolean = false,
    val readerWebtoonTapZoneMode: String = "L_SHAPED",
    val readerWebtoonTapInvertMode: TappingInvertMode = TappingInvertMode.NONE,
    val readerHideThreshold: String = "LOW",
    val readerCropBordersWebtoon: Boolean = false,
    val readerDualPageSplitWebtoon: Boolean = false,
    val readerDualPageInvertWebtoon: Boolean = false,
    val readerDualPageRotateToFitWebtoon: Boolean = false,
    val readerDualPageRotateToFitInvertWebtoon: Boolean = false,
    val readerVerticalNavigatorModes: Set<String> = emptySet(),
    val readerVerticalNavigatorHeight: Int = 65,
    val readerReadWithLongTap: Boolean = true,
    val readerBottomButtons: Set<String> = eu.kanade.tachiyomi.ui.reader.setting.ReaderBottomButton.BUTTONS_DEFAULTS,
    val readerInvertDoublePages: Boolean = false,
)

@Serializable
enum class DesktopAutoTrackState(val stringKey: String, val fallback: String) {
    ALWAYS("lock_always", "Always"),
    ASK("default_category_summary", "Always ask"),
    NEVER("lock_never", "Never"),
}

@Serializable
enum class DesktopSyncServiceType(val stringKey: String, val fallback: String) {
    NONE("off", "Off"),
    SYNCYOMI("syncyomi", "SyncYomi"),
    GOOGLE_DRIVE("google_drive", "Google Drive"),
}

@Serializable
data class LibraryExtraSettings(
    val customThemeColorHex: Long = 0xFF2979FF,
    val customThemeStyle: ThemeStyle = ThemeStyle.TONAL_SPOT,
    val coverBasedTheme: Boolean = true,
    val coverBasedThemeStyle: ThemeStyle = ThemeStyle.TONAL_SPOT,
    val panoramaCover: Boolean = false,
    val panoramaCoverFlow: Boolean = false,
    val topAlignCover: Boolean = false,
    val displayImagesInDescription: Boolean = true,
    val expandRelatedAnimes: Boolean = false,
    val putRelatedAnimesInOverflow: Boolean = false,
    val showHomeOnRelatedAnimes: Boolean = false,
    val putRecommendsInOverflow: Boolean = false,
    val putMergeInOverflow: Boolean = false,
    val previewsRowCount: Int = 4,
    val showBottomBarLabels: Boolean = true,
    val expandSearchFilters: Boolean = false,
    val libraryUpdateIntervalHours: Int = 0,
    val libraryUpdateSmartAiring: Boolean = true,
    val libraryUpdateSkipOutsideInterval: Boolean = false,
    val libraryUpdateSkipCompleted: Boolean = false,
    val libraryUpdateSkipNotStarted: Boolean = false,
    val libraryUpdateSkipWithUnread: Boolean = false,
    val libraryUpdateOnlyOngoing: Boolean = false,
    val libraryAutoRefreshMetadata: Boolean = false,
    val libraryUpdateExcludedCategories: Set<Long> = emptySet(),
    val secretCategoriesRequireAuth: Boolean = true,
    val animeLibraryGroupUpdates: Boolean = false,
    val mangaLibraryGroupUpdates: Boolean = false,
    val manualUpdateIgnoresReleasePeriod: Boolean = true,
    val notifySkippedUpdates: Boolean = false,
    val libraryUpdateShowTabBadge: Boolean = true,
    val libraryProgressBanner: Boolean = true,
    val libraryProgressBannerStyle: LibraryProgressBannerStyle = LibraryProgressBannerStyle.LINEAR,
    val updateSeasonsOnRefresh: Boolean = false,
    val updateSeasonsOnUpdate: Boolean = false,
    val chapterSwipeStart: SwipeAction = SwipeAction.TOGGLE_BOOKMARK,
    val chapterSwipeEnd: SwipeAction = SwipeAction.TOGGLE_SEEN,
    val episodeSwipeStart: SwipeAction = SwipeAction.TOGGLE_BOOKMARK,
    val episodeSwipeEnd: SwipeAction = SwipeAction.TOGGLE_SEEN,
    val markDuplicateReadChapterRead: Boolean = true,
    val markDuplicateSeenEpisodeSeen: Boolean = true,
    val hideMissingChapterIndicators: Boolean = false,
    val trackOnAddLibrary: Boolean = false,
    val showNextEpisodeAiringTime: Boolean = true,
    val autoUpdateMangaOnMarkRead: Boolean = false,
    val autoUpdateTrackOnMarkReadState: DesktopAutoTrackState = DesktopAutoTrackState.NEVER,
    val trackingSyncEnhanced: Boolean = true,
    val smartSyncTracker: Boolean = false,
    val showCastRow: Boolean = true,
    val globalSearchPinnedOnly: Boolean = false,
    val checkExtensionUpdates: Boolean = true,
    val sourceRelatedAnimes: Boolean = true,
    val sourceRelations: Boolean = true,
    val sourceRecommendations: Boolean = true,
    val sourceFiltering: Boolean = true,
    val sourceNavigation: Boolean = true,
    val hideFeed: Boolean = false,
    val feedPosition: String = "TOP",
    val hideInLibraryItems: Boolean = false,
    val hideInAnimeLibraryItems: Boolean = false,
    val hideInMangaLibraryItems: Boolean = false,
    val allowedContentWarnings: Set<String> = emptySet(),
    val applyContentWarningsToInstalled: Boolean = false,
    val homeMediaFilter: HomeMediaFilter = HomeMediaFilter.ALL,
    val showHomeRecentUpdates: Boolean = true,
    val showHomeUpcoming: Boolean = true,
)

@Serializable
data class AppExtraSettings(
    val dateFormat: String = "",
    val timeFormat: String = "",
    val relativeTimestamps: Boolean = true,
    val showEpisodeTimestamps: Boolean = true,
    val showChapterTimestamps: Boolean = true,
    val amoledDark: Boolean = false,
    val downloadedOnly: Boolean = false,
    val localAnimeDir: String = "",
    val localMangaDir: String = "",
    val tmdbApiKey: String = "",
    val defaultAnimeCategoryId: Long = -1L,
    val defaultMangaCategoryId: Long = -1L,
    val autoDownloadIncludedCategories: Set<Long> = emptySet(),
    val autoDownloadExcludedCategories: Set<Long> = emptySet(),
    val appLockEnabled: Boolean = false,
    val appLockPinHash: String = "",
    val appLockTimeoutMinutes: Int = 0,
    val showHiddenCategories: Boolean = false,
    val mpvPath: String = "",
    val mpvExtraArgs: String = "",
    val sourceHosterDisabled: Map<Long, List<String>> = emptyMap(),
    val alwaysPlayOnCast: Boolean = false,
    val downloadParallelSlots: Int = 2,
    val saveChaptersAsCbz: Boolean = true,
    val deleteAfterRead: Boolean = false,
    val autoDownloadNew: Boolean = false,
    val downloadSpeedLimitKbps: Int = 0,
    val includeDownloadFilenameHash: Boolean = false,
    val parallelDownloadsAnySource: Boolean = false,
    val downloadRetryFreshLink: Boolean = true,
    val downloadFillermarkedItems: Boolean = true,
    val removeBookmarkedChapters: Boolean = false,
    val removeExcludeAnimeCategories: Set<Long> = emptySet(),
    val removeExcludeMangaCategories: Set<Long> = emptySet(),
    val downloadNewUnseenEpisodesOnly: Boolean = false,
    val downloadNewUnreadChaptersOnly: Boolean = false,
    val autoDownloadWhileWatching: Boolean = false,
    val autoDownloadWhileReading: Boolean = false,
    val useExternalDownloader: Boolean = false,
    val externalDownloaderCmd: String = "",
    val customUserAgent: String = "",
    val dohProvider: DohProviderOption = DohProviderOption.NONE,
    val dohCustomUrl: String = "",
    val dohCustomBootstrap: String = "",
    val enableFlareSolverr: Boolean = false,
    val flareSolverrUrl: String = "http://localhost:8191/v1",
    val flareSolverrTimeoutMs: Int = 30000,
    val dataSaverMode: DataSaverMode = DataSaverMode.NONE,
    val dataSaverServerUrl: String = "",
    val dataSaverQuality: Int = 80,
    val dataSaverGrayscale: Boolean = false,
    val dataSaverDownloader: Boolean = false,
    val dataSaverIgnoreJpeg: Boolean = false,
    val dataSaverIgnoreGif: Boolean = true,
    val dataSaverImageFormat: Boolean = false,
    val autoBackupIntervalHours: Int = 12,
    val syncYomiUrl: String = "",
    val syncYomiApiKey: String = "",
    val syncDeviceName: String = "Animetail Desktop",
    val syncIntervalMinutes: Int = 0,
    val syncOnAppStart: Boolean = false,
    val syncOnAppResume: Boolean = false,
    val syncOnChapterRead: Boolean = false,
    val syncOnEpisodeSeen: Boolean = false,
    val syncOnLibraryUpdate: Boolean = true,
    val syncAfterLibraryUpdate: Boolean = false,
    val syncOnBackup: Boolean = false,
    val googleDriveToken: String = "",
    val googleDriveEmail: String = "",
    val discordRpcEnabled: Boolean = false,
    val discordUseChapterTitle: Boolean = false,
    val discordRpcStatus: Int = 1,
    val discordShowProgress: Boolean = true,
    val discordShowTimestamps: Boolean = true,
    val discordShowButtons: Boolean = true,
    val discordShowDownloadButton: Boolean = true,
    val discordShowDiscordButton: Boolean = true,
    val discordCustomMessage: String = "",
    val discordIncognito: Boolean = false,
    val discordIncognitoCategories: Set<String> = emptySet(),
    val discordActivityType: Int = 3,
    val discordButtonLabel: String = "",
    val discordButtonUrl: String = "",
    val discordSavedProfiles: List<String> = emptyList(),
    val discordAccounts: List<DiscordAccountProfile> = emptyList(),
    val discordActiveAccountId: String = "",
    val anilistToken: String = "",
    val anilistUsername: String = "",
    val malAccessToken: String = "",
    val malRefreshToken: String = "",
    val malUsername: String = "",
    val kitsuToken: String = "",
    val kitsuUsername: String = "",
    val shikimoriToken: String = "",
    val shikimoriUsername: String = "",
    val bangumiToken: String = "",
    val bangumiUsername: String = "",
    val mangaUpdatesToken: String = "",
    val mangaUpdatesUsername: String = "",
    val simklToken: String = "",
    val simklUsername: String = "",
    val traktToken: String = "",
    val traktUsername: String = "",
    val hikkaToken: String = "",
    val hikkaUsername: String = "",
    val tmdbSessionId: String = "",
    val tmdbUsername: String = "",
    val comickToken: String = "",
    val comickUsername: String = "",
    val mangaBakaToken: String = "",
    val mangaBakaUsername: String = "",
    val komgaUrl: String = "",
    val komgaUsername: String = "",
    val komgaPassword: String = "",
    val kavitaUrl: String = "",
    val kavitaApiKey: String = "",
    val kavitaUsername: String = "",
    val suwayomiUrl: String = "",
    val suwayomiUsername: String = "",
    val suwayomiPassword: String = "",
    val jellyfinUrl: String = "",
    val jellyfinApiKey: String = "",
    val jellyfinUserId: String = "",
    val jellyfinUsername: String = "",
    val autoSyncTrackers: Boolean = true,
    val showDownloadedEpisodeFileSize: Boolean = true,
    val autoClearChapterCache: Boolean = false,
    val hideNotificationContent: Boolean = false,
    val verboseLogging: Boolean = false,
    val redactSensitiveHeaders: Boolean = true,
    val disallowNonAsciiFilenames: Boolean = false,
    val enableChapterNameHash: Boolean = false,
    val downloadReadAhead: Boolean = true,
    val removeAfterReadSlots: Int = -1,
    val autoDownloadNewEpisodes: Boolean = false,
    val autoDownloadNewChapters: Boolean = false,
    val autoDownloadAnimeIncludedCategories: Set<Long> = emptySet(),
    val autoDownloadAnimeExcludedCategories: Set<Long> = emptySet(),
    val autoDownloadMangaIncludedCategories: Set<Long> = emptySet(),
    val autoDownloadMangaExcludedCategories: Set<Long> = emptySet(),
    val syncService: DesktopSyncServiceType = DesktopSyncServiceType.NONE,
    val lastSyncTimestamp: Long = 0L,
    val lastAutoBackupTimestamp: Long = 0L,
    val updateLibraryMangaTitles: Boolean = false,
    val highQualityRenderer: Boolean = true,
)

@Serializable
data class AppSettings(
    val appLanguage: String = "",
    val colorTheme: DesktopColorTheme = DesktopColorTheme.DEFAULT,
    val themeMode: DesktopThemeMode = DesktopThemeMode.DARK,
    val showHomeTab: Boolean = true,
    val showUpdatesTab: Boolean = true,
    val showHistoryTab: Boolean = true,
    val incognitoMode: Boolean = false,
    val libraryDisplayMode: LibraryDisplayMode = LibraryDisplayMode.COMPACT_GRID,
    val libraryColumns: Int = 0,
    val librarySortMode: LibrarySortMode = LibrarySortMode.ALPHABETICAL,
    val librarySortAsc: Boolean = true,
    val libraryUpdateIncludedCategories: Set<Long> = emptySet(),
    val categorizedDisplaySettings: Map<Long, CategoryDisplayOverride> = emptyMap(),
    val startScreen: String = "HOME",
    val confirmExit: Boolean = false,
    val downloadAheadEpisodes: Int = 0,
    val downloadAheadChapters: Int = 0,
    val detailSortMode: String = "SOURCE",
    val detailSortAsc: Boolean = true,
    val detailDisplayMode: String = "TITLE",
    val perEntryDetailPrefs: Map<Long, String> = emptyMap(),
    val mpvConfEnabled: Boolean = true,
    val mpvConfContent: String = "",
    val mpvInputConfContent: String = "",
    val sourceHosterPriorities: Map<Long, List<String>> = emptyMap(),
    val openingSkipMode: SkipMode = SkipMode.BUTTON,
    val endingSkipMode: SkipMode = SkipMode.BUTTON,
    val recapSkipMode: SkipMode = SkipMode.BUTTON,
    val playerSubSize: Int = 55,
    val playerSubBold: Boolean = false,
    val playerSubItalic: Boolean = false,
    val playerSubColor: String = "#FFFFFFFF",
    val playerSubBorderSize: Int = 3,
    val playerSubBorderColor: String = "#FF000000",
    val playerSubBgAlpha: Int = 0,
    val playerSubOverrideAss: Boolean = false,
    val playerSubPos: Int = 100,
    val hosterCacheDurationHours: Int = 24,
    val playerDeinterlace: Boolean = false,
    val playerInterpolation: Boolean = false,
    val playerSubFont: String = "",
    val playerSubMarginY: Int = 22,
    val rememberedAudioTracks: Map<Long, String> = emptyMap(),
    val rememberedSubTracks: Map<Long, String> = emptyMap(),
    val readerCropBorders: Boolean = false,
    val readerInvertDoublePage: Boolean = false,
    val readerBackground: ReaderBackground = ReaderBackground.BLACK,
    val readerCustomBrightness: Int = 0,
    val readerColorFilterEnabled: Boolean = false,
    val readerColorFilterR: Int = 255,
    val readerColorFilterG: Int = 255,
    val readerColorFilterB: Int = 255,
    val readerColorFilterA: Int = 50,
    val readerColorFilterBlend: ReaderBlendMode = ReaderBlendMode.DEFAULT,
    val readerGrayscale: Boolean = false,
    val readerInvertedColors: Boolean = false,
    val readerWebtoonSidePadding: Int = 0,
    val readerShowPageNumber: Boolean = true,
    val readerShowTransitions: Boolean = true,
    val readerTapZoneMode: String = "L_SHAPED",
    val readerAutoScrollSpeed: Float = 2.5f,
    val readerSplitTallImages: Boolean = true,
    val readerDualPageSplit: Boolean = false,
    val readerAnimateTransitions: Boolean = true,
    val readerInvertTapZones: Boolean = false,
    val readerLandscapeZoom: Boolean = false,
    val perMangaReaderMode: Map<Long, ReaderMode> = emptyMap(),
    val perMangaScaleType: Map<Long, ReaderScaleType> = emptyMap(),
    val perMangaColorPreset: Map<Long, String> = emptyMap(),
    val downloadDir: String = "",
    val showNsfwExtensions: Boolean = false,
    val pinnedSourceKeys: Set<String> = emptySet(),
    val disabledSourceKeys: Set<String> = emptySet(),
    val enabledExtensionLanguages: Set<String> = emptySet(),
    val onboardingCompleted: Boolean = false,
    val minimizeToTray: Boolean = false,
    val desktopNotifications: Boolean = true,
    val enableTmdb: Boolean = true,
    val enableAnilist: Boolean = true,
    val autoScrollHero: Boolean = true,
    val heroSource: HeroSource = HeroSource.BOTH,
    val itemsPerSection: Int = 12,
    val hideCompletedInRecommended: Boolean = false,
    val showFeatured: Boolean = true,
    val showContinue: Boolean = true,
    val showBecauseYouWatched: Boolean = true,
    val showRecommended: Boolean = true,
    val showPopularMovies: Boolean = true,
    val showPopularSeries: Boolean = true,
    val showPopularAnime: Boolean = true,
    val showPopularManga: Boolean = true,
    val libraryGroupMode: LibraryGroupMode = LibraryGroupMode.DEFAULT,
    val showDownloadedBadge: Boolean = true,
    val showUnreadBadge: Boolean = true,
    val showLocalBadge: Boolean = true,
    val showLangBadge: Boolean = true,
    val showContinueButton: Boolean = true,
    val showCategoryTabs: Boolean = true,
    val showCategoryCounts: Boolean = true,
    val perEntryAutoDownload: Map<Long, Int> = emptyMap(),
    val incognitoExtensionPkgs: Set<String> = emptySet(),
    val playerExtra: PlayerExtraSettings = PlayerExtraSettings(),
    val readerExtra: ReaderExtraSettings = ReaderExtraSettings(),
    val libraryExtra: LibraryExtraSettings = LibraryExtraSettings(),
    val appExtra: AppExtraSettings = AppExtraSettings(),
) {
    val useExternalPlayerByDefault: Boolean get() = playerExtra.useExternalPlayerByDefault
    val castDefaultSpeed: Float get() = playerExtra.castDefaultSpeed
    val torrentServerEnabled: Boolean get() = playerExtra.torrentServerEnabled
    val torrentServerHost: String get() = playerExtra.torrentServerHost
    val torrentServerPort: Int get() = playerExtra.torrentServerPort
    val torrentServerUsername: String get() = playerExtra.torrentServerUsername
    val torrentServerPassword: String get() = playerExtra.torrentServerPassword
    val torrentServerCacheSizeMb: Int get() = playerExtra.torrentServerCacheSizeMb
    val torrentServerPreloadEnabled: Boolean get() = playerExtra.torrentServerPreloadEnabled
    val torrentServerPreloadPercent: Int get() = playerExtra.torrentServerPreloadPercent
    val torrentTrackers: String get() = playerExtra.torrentTrackers
    val torrentProxyMode: TorrentProxyMode get() = playerExtra.torrentProxyMode
    val torrentProxyUrl: String get() = playerExtra.torrentProxyUrl
    val preserveWatchingPosition: Boolean get() = playerExtra.preserveWatchingPosition
    val rememberPlayerBrightness: Boolean get() = playerExtra.rememberPlayerBrightness
    val rememberPlayerVolume: Boolean get() = playerExtra.rememberPlayerVolume
    val rememberLastVideo: Boolean get() = playerExtra.rememberLastVideo
    val rememberTrackChoices: Boolean get() = playerExtra.rememberTrackChoices
    val playFinishedDownload: Boolean get() = playerExtra.playFinishedDownload
    val hostersShowFailure: Boolean get() = playerExtra.hostersShowFailure
    val hostersShowEmpty: Boolean get() = playerExtra.hostersShowEmpty
    val hostersSwitchOnError: Boolean get() = playerExtra.hostersSwitchOnError
    val treatEarlyEndAsError: Boolean get() = playerExtra.treatEarlyEndAsError
    val preloadNextEpisode: Boolean get() = playerExtra.preloadNextEpisode
    val clearVideoCacheWhenDone: Boolean get() = playerExtra.clearVideoCacheWhenDone
    val playerBufferMb: Int get() = playerExtra.playerBufferMb
    val fastVideoStart: Boolean get() = playerExtra.fastVideoStart
    val retryFailedVideoParts: Boolean get() = playerExtra.retryFailedVideoParts
    val videoCacheSizeMb: Int get() = playerExtra.videoCacheSizeMb
    val prefetchVideoSegments: Boolean get() = playerExtra.prefetchVideoSegments
    val playerHideControls: Boolean get() = playerExtra.playerHideControls
    val playerDisplayVolumePercent: Boolean get() = playerExtra.playerDisplayVolumePercent
    val playerReduceMotion: Boolean get() = playerExtra.playerReduceMotion
    val playerTimeToDisappearSec: Int get() = playerExtra.playerTimeToDisappearSec
    val playerPanelOpacity: Int get() = playerExtra.playerPanelOpacity
    val disableAniSkipWithChapters: Boolean get() = playerExtra.disableAniSkipWithChapters
    val playerTryHw: Boolean get() = playerExtra.playerTryHw
    val playerUseYuv420p: Boolean get() = playerExtra.playerUseYuv420p
    val playerAudioDefaultLanguage: String get() = playerExtra.playerAudioDefaultLanguage
    val playerSubWhitelist: String get() = playerExtra.playerSubWhitelist
    val playerSubBlacklist: String get() = playerExtra.playerSubBlacklist
    val playerSubBlackBars: Boolean get() = playerExtra.playerSubBlackBars
    val playerSkipLengthSec: Int get() = playerExtra.playerSkipLengthSec
    val playerSmoothSeek: Boolean get() = playerExtra.playerSmoothSeek
    val playerLeftDoubleTap: PlayerTapAction get() = playerExtra.playerLeftDoubleTap
    val playerCenterDoubleTap: PlayerTapAction get() = playerExtra.playerCenterDoubleTap
    val playerRightDoubleTap: PlayerTapAction get() = playerExtra.playerRightDoubleTap
    val playerMediaPrevAction: PlayerTapAction get() = playerExtra.playerMediaPrevAction
    val playerMediaPlayPauseAction: PlayerTapAction get() = playerExtra.playerMediaPlayPauseAction
    val playerMediaNextAction: PlayerTapAction get() = playerExtra.playerMediaNextAction
    val playerMpvUserFilesDir: String get() = playerExtra.playerMpvUserFilesDir
    val playerDetectOpEd: Boolean get() = playerExtra.playerDetectOpEd
    val castSkipAv1Videos: Boolean get() = playerExtra.castSkipAv1Videos
    val castRetryOtherServer: Boolean get() = playerExtra.castRetryOtherServer
    val castQueueAutoplay: Boolean get() = playerExtra.castQueueAutoplay
    val dlnaAutoplayNext: Boolean get() = playerExtra.dlnaAutoplayNext
    val castSendMode: CastSendMode get() = playerExtra.castSendMode
    val castServerPort: Int get() = playerExtra.castServerPort
    val castServerAutoStop: Boolean get() = playerExtra.castServerAutoStop
    val castTappedEpisodes: Boolean get() = playerExtra.castTappedEpisodes
    val castKeepQueueOnDrop: Boolean get() = playerExtra.castKeepQueueOnDrop
    val castRememberSpeed: Boolean get() = playerExtra.castRememberSpeed
    val playerAspect: PlayerAspectMode get() = playerExtra.playerAspect
    val playerHwDec: DecoderMode get() = playerExtra.playerHwDec
    val playerGpuNext: Boolean get() = playerExtra.playerGpuNext
    val playerDeband: DebandMode get() = playerExtra.playerDeband
    val playerAutoPlayNext: Boolean get() = playerExtra.playerAutoPlayNext
    val playerMarkSeenPercent: Int get() = playerExtra.playerMarkSeenPercent
    val playerSkipIntroLength: Int get() = playerExtra.playerSkipIntroLength
    val aniSkipEnabled: Boolean get() = playerExtra.aniSkipEnabled
    val skipCountdownSec: Int get() = playerExtra.skipCountdownSec
    val playerPreferredAudioLang: String get() = playerExtra.playerPreferredAudioLang
    val playerPreferredSubLang: String get() = playerExtra.playerPreferredSubLang
    val playerAudioPitchCorrection: Boolean get() = playerExtra.playerAudioPitchCorrection
    val playerAudioChannels: String get() = playerExtra.playerAudioChannels
    val playerVolumeMax: Int get() = playerExtra.playerVolumeMax
    val readerMode: ReaderMode get() = readerExtra.readerMode
    val readerScaleType: ReaderScaleType get() = readerExtra.readerScaleType
    val readerDetectWebtoons: Boolean get() = readerExtra.readerDetectWebtoons
    val readerShowAutoScrollBar: Boolean get() = readerExtra.readerShowAutoScrollBar
    val readerDoubleTapAnimSpeed: Int get() = readerExtra.readerDoubleTapAnimSpeed
    val readerSkipReadChapters: Boolean get() = readerExtra.readerSkipReadChapters
    val readerSkipFilteredChapters: Boolean get() = readerExtra.readerSkipFilteredChapters
    val readerSkipDupeChapters: Boolean get() = readerExtra.readerSkipDupeChapters
    val readerPreserveReadingPosition: Boolean get() = readerExtra.readerPreserveReadingPosition
    val readerPagePreloadAmount: Int get() = readerExtra.readerPagePreloadAmount
    val readerZoomStart: String get() = readerExtra.readerZoomStart
    val readerCenterMargin: String get() = readerExtra.readerCenterMargin
    val readerPageLayout: String get() = readerExtra.readerPageLayout
    val readerCreateFolderPerManga: Boolean get() = readerExtra.readerCreateFolderPerManga
    val readerVerticalNavigator: Boolean get() = readerExtra.readerVerticalNavigator
    val readerVerticalNavigatorOnLeft: Boolean get() = readerExtra.readerVerticalNavigatorOnLeft
    val readerDoubleTapZoom: Boolean get() = readerExtra.readerDoubleTapZoom
    val readerWebtoonDisableZoomOut: Boolean get() = readerExtra.readerWebtoonDisableZoomOut
    val readerTapInvertMode: TappingInvertMode get() = readerExtra.readerTapInvertMode
    val readerShowReadingMode: Boolean get() = readerExtra.readerShowReadingMode
    val readerShowNavigationOverlayOnStart: Boolean get() = readerExtra.readerShowNavigationOverlayOnStart
    val readerFullscreen: Boolean get() = readerExtra.readerFullscreen
    val readerKeepScreenOn: Boolean get() = readerExtra.readerKeepScreenOn
    val readerFlashOnPageChange: Boolean get() = readerExtra.readerFlashOnPageChange
    val readerFlashDurationMillis: Int get() = readerExtra.readerFlashDurationMillis
    val readerFlashPageInterval: Int get() = readerExtra.readerFlashPageInterval
    val readerFlashColor: String get() = readerExtra.readerFlashColor
    val readerNavigateToPan: Boolean get() = readerExtra.readerNavigateToPan
    val readerDualPageRotateToFit: Boolean get() = readerExtra.readerDualPageRotateToFit
    val readerDualPageRotateToFitInvert: Boolean get() = readerExtra.readerDualPageRotateToFitInvert
    val readerWebtoonTapZoneMode: String get() = readerExtra.readerWebtoonTapZoneMode
    val readerWebtoonTapInvertMode: TappingInvertMode get() = readerExtra.readerWebtoonTapInvertMode
    val readerHideThreshold: String get() = readerExtra.readerHideThreshold
    val readerCropBordersWebtoon: Boolean get() = readerExtra.readerCropBordersWebtoon
    val readerDualPageSplitWebtoon: Boolean get() = readerExtra.readerDualPageSplitWebtoon
    val readerDualPageInvertWebtoon: Boolean get() = readerExtra.readerDualPageInvertWebtoon
    val readerDualPageRotateToFitWebtoon: Boolean get() = readerExtra.readerDualPageRotateToFitWebtoon
    val readerDualPageRotateToFitInvertWebtoon: Boolean get() = readerExtra.readerDualPageRotateToFitInvertWebtoon
    val readerVerticalNavigatorModes: Set<String> get() = readerExtra.readerVerticalNavigatorModes
    val readerVerticalNavigatorHeight: Int get() = readerExtra.readerVerticalNavigatorHeight
    val readerReadWithLongTap: Boolean get() = readerExtra.readerReadWithLongTap
    val readerBottomButtons: Set<String> get() = readerExtra.readerBottomButtons
    val readerInvertDoublePages: Boolean get() = readerExtra.readerInvertDoublePages
    val customThemeColorHex: Long get() = libraryExtra.customThemeColorHex
    val customThemeStyle: ThemeStyle get() = libraryExtra.customThemeStyle
    val coverBasedTheme: Boolean get() = libraryExtra.coverBasedTheme
    val coverBasedThemeStyle: ThemeStyle get() = libraryExtra.coverBasedThemeStyle
    val panoramaCover: Boolean get() = libraryExtra.panoramaCover
    val panoramaCoverFlow: Boolean get() = libraryExtra.panoramaCoverFlow
    val topAlignCover: Boolean get() = libraryExtra.topAlignCover
    val displayImagesInDescription: Boolean get() = libraryExtra.displayImagesInDescription
    val expandRelatedAnimes: Boolean get() = libraryExtra.expandRelatedAnimes
    val putRelatedAnimesInOverflow: Boolean get() = libraryExtra.putRelatedAnimesInOverflow
    val showHomeOnRelatedAnimes: Boolean get() = libraryExtra.showHomeOnRelatedAnimes
    val putRecommendsInOverflow: Boolean get() = libraryExtra.putRecommendsInOverflow
    val putMergeInOverflow: Boolean get() = libraryExtra.putMergeInOverflow
    val previewsRowCount: Int get() = libraryExtra.previewsRowCount
    val showBottomBarLabels: Boolean get() = libraryExtra.showBottomBarLabels
    val expandSearchFilters: Boolean get() = libraryExtra.expandSearchFilters
    val libraryUpdateIntervalHours: Int get() = libraryExtra.libraryUpdateIntervalHours
    val libraryUpdateSmartAiring: Boolean get() = libraryExtra.libraryUpdateSmartAiring
    val libraryUpdateSkipOutsideInterval: Boolean get() = libraryExtra.libraryUpdateSkipOutsideInterval
    val libraryUpdateSkipCompleted: Boolean get() = libraryExtra.libraryUpdateSkipCompleted
    val libraryUpdateSkipNotStarted: Boolean get() = libraryExtra.libraryUpdateSkipNotStarted
    val libraryUpdateSkipWithUnread: Boolean get() = libraryExtra.libraryUpdateSkipWithUnread
    val libraryUpdateOnlyOngoing: Boolean get() = libraryExtra.libraryUpdateOnlyOngoing
    val libraryAutoRefreshMetadata: Boolean get() = libraryExtra.libraryAutoRefreshMetadata
    val libraryUpdateExcludedCategories: Set<Long> get() = libraryExtra.libraryUpdateExcludedCategories
    val secretCategoriesRequireAuth: Boolean get() = libraryExtra.secretCategoriesRequireAuth
    val animeLibraryGroupUpdates: Boolean get() = libraryExtra.animeLibraryGroupUpdates
    val mangaLibraryGroupUpdates: Boolean get() = libraryExtra.mangaLibraryGroupUpdates
    val manualUpdateIgnoresReleasePeriod: Boolean get() = libraryExtra.manualUpdateIgnoresReleasePeriod
    val notifySkippedUpdates: Boolean get() = libraryExtra.notifySkippedUpdates
    val libraryUpdateShowTabBadge: Boolean get() = libraryExtra.libraryUpdateShowTabBadge
    val libraryProgressBanner: Boolean get() = libraryExtra.libraryProgressBanner
    val libraryProgressBannerStyle: LibraryProgressBannerStyle get() = libraryExtra.libraryProgressBannerStyle
    val updateSeasonsOnRefresh: Boolean get() = libraryExtra.updateSeasonsOnRefresh
    val updateSeasonsOnUpdate: Boolean get() = libraryExtra.updateSeasonsOnUpdate
    val chapterSwipeStart: SwipeAction get() = libraryExtra.chapterSwipeStart
    val chapterSwipeEnd: SwipeAction get() = libraryExtra.chapterSwipeEnd
    val episodeSwipeStart: SwipeAction get() = libraryExtra.episodeSwipeStart
    val episodeSwipeEnd: SwipeAction get() = libraryExtra.episodeSwipeEnd
    val markDuplicateReadChapterRead: Boolean get() = libraryExtra.markDuplicateReadChapterRead
    val markDuplicateSeenEpisodeSeen: Boolean get() = libraryExtra.markDuplicateSeenEpisodeSeen
    val hideMissingChapterIndicators: Boolean get() = libraryExtra.hideMissingChapterIndicators
    val trackOnAddLibrary: Boolean get() = libraryExtra.trackOnAddLibrary
    val showNextEpisodeAiringTime: Boolean get() = libraryExtra.showNextEpisodeAiringTime
    val autoUpdateMangaOnMarkRead: Boolean get() = libraryExtra.autoUpdateMangaOnMarkRead
    val autoUpdateTrackOnMarkReadState: DesktopAutoTrackState get() = libraryExtra.autoUpdateTrackOnMarkReadState
    val trackingSyncEnhanced: Boolean get() = libraryExtra.trackingSyncEnhanced
    val smartSyncTracker: Boolean get() = libraryExtra.smartSyncTracker
    val showCastRow: Boolean get() = libraryExtra.showCastRow
    val globalSearchPinnedOnly: Boolean get() = libraryExtra.globalSearchPinnedOnly
    val checkExtensionUpdates: Boolean get() = libraryExtra.checkExtensionUpdates
    val sourceRelatedAnimes: Boolean get() = libraryExtra.sourceRelatedAnimes
    val sourceRelations: Boolean get() = libraryExtra.sourceRelations
    val sourceRecommendations: Boolean get() = libraryExtra.sourceRecommendations
    val sourceFiltering: Boolean get() = libraryExtra.sourceFiltering
    val sourceNavigation: Boolean get() = libraryExtra.sourceNavigation
    val hideFeed: Boolean get() = libraryExtra.hideFeed
    val feedPosition: String get() = libraryExtra.feedPosition
    val hideInLibraryItems: Boolean get() = libraryExtra.hideInLibraryItems
    val hideInAnimeLibraryItems: Boolean get() = libraryExtra.hideInAnimeLibraryItems
    val hideInMangaLibraryItems: Boolean get() = libraryExtra.hideInMangaLibraryItems
    val allowedContentWarnings: Set<String> get() = libraryExtra.allowedContentWarnings
    val applyContentWarningsToInstalled: Boolean get() = libraryExtra.applyContentWarningsToInstalled
    val homeMediaFilter: HomeMediaFilter get() = libraryExtra.homeMediaFilter
    val showHomeRecentUpdates: Boolean get() = libraryExtra.showHomeRecentUpdates
    val showHomeUpcoming: Boolean get() = libraryExtra.showHomeUpcoming
    val dateFormat: String get() = appExtra.dateFormat
    val timeFormat: String get() = appExtra.timeFormat
    val relativeTimestamps: Boolean get() = appExtra.relativeTimestamps
    val showEpisodeTimestamps: Boolean get() = appExtra.showEpisodeTimestamps
    val showChapterTimestamps: Boolean get() = appExtra.showChapterTimestamps
    val amoledDark: Boolean get() = appExtra.amoledDark
    val downloadedOnly: Boolean get() = appExtra.downloadedOnly
    val localAnimeDir: String get() = appExtra.localAnimeDir
    val localMangaDir: String get() = appExtra.localMangaDir
    val tmdbApiKey: String get() = appExtra.tmdbApiKey
    val defaultAnimeCategoryId: Long get() = appExtra.defaultAnimeCategoryId
    val defaultMangaCategoryId: Long get() = appExtra.defaultMangaCategoryId
    val autoDownloadIncludedCategories: Set<Long> get() = appExtra.autoDownloadIncludedCategories
    val autoDownloadExcludedCategories: Set<Long> get() = appExtra.autoDownloadExcludedCategories
    val appLockEnabled: Boolean get() = appExtra.appLockEnabled
    val appLockPinHash: String get() = appExtra.appLockPinHash
    val appLockTimeoutMinutes: Int get() = appExtra.appLockTimeoutMinutes
    val showHiddenCategories: Boolean get() = appExtra.showHiddenCategories
    val mpvPath: String get() = appExtra.mpvPath
    val mpvExtraArgs: String get() = appExtra.mpvExtraArgs
    val sourceHosterDisabled: Map<Long, List<String>> get() = appExtra.sourceHosterDisabled
    val alwaysPlayOnCast: Boolean get() = appExtra.alwaysPlayOnCast
    val downloadParallelSlots: Int get() = appExtra.downloadParallelSlots
    val saveChaptersAsCbz: Boolean get() = appExtra.saveChaptersAsCbz
    val deleteAfterRead: Boolean get() = appExtra.deleteAfterRead
    val autoDownloadNew: Boolean get() = appExtra.autoDownloadNew
    val downloadSpeedLimitKbps: Int get() = appExtra.downloadSpeedLimitKbps
    val includeDownloadFilenameHash: Boolean get() = appExtra.includeDownloadFilenameHash
    val parallelDownloadsAnySource: Boolean get() = appExtra.parallelDownloadsAnySource
    val downloadRetryFreshLink: Boolean get() = appExtra.downloadRetryFreshLink
    val downloadFillermarkedItems: Boolean get() = appExtra.downloadFillermarkedItems
    val removeBookmarkedChapters: Boolean get() = appExtra.removeBookmarkedChapters
    val removeExcludeAnimeCategories: Set<Long> get() = appExtra.removeExcludeAnimeCategories
    val removeExcludeMangaCategories: Set<Long> get() = appExtra.removeExcludeMangaCategories
    val downloadNewUnseenEpisodesOnly: Boolean get() = appExtra.downloadNewUnseenEpisodesOnly
    val downloadNewUnreadChaptersOnly: Boolean get() = appExtra.downloadNewUnreadChaptersOnly
    val autoDownloadWhileWatching: Boolean get() = appExtra.autoDownloadWhileWatching
    val autoDownloadWhileReading: Boolean get() = appExtra.autoDownloadWhileReading
    val useExternalDownloader: Boolean get() = appExtra.useExternalDownloader
    val externalDownloaderCmd: String get() = appExtra.externalDownloaderCmd
    val customUserAgent: String get() = appExtra.customUserAgent
    val dohProvider: DohProviderOption get() = appExtra.dohProvider
    val dohCustomUrl: String get() = appExtra.dohCustomUrl
    val dohCustomBootstrap: String get() = appExtra.dohCustomBootstrap
    val enableFlareSolverr: Boolean get() = appExtra.enableFlareSolverr
    val flareSolverrUrl: String get() = appExtra.flareSolverrUrl
    val flareSolverrTimeoutMs: Int get() = appExtra.flareSolverrTimeoutMs
    val dataSaverMode: DataSaverMode get() = appExtra.dataSaverMode
    val dataSaverServerUrl: String get() = appExtra.dataSaverServerUrl
    val dataSaverQuality: Int get() = appExtra.dataSaverQuality
    val dataSaverGrayscale: Boolean get() = appExtra.dataSaverGrayscale
    val dataSaverDownloader: Boolean get() = appExtra.dataSaverDownloader
    val dataSaverIgnoreJpeg: Boolean get() = appExtra.dataSaverIgnoreJpeg
    val dataSaverIgnoreGif: Boolean get() = appExtra.dataSaverIgnoreGif
    val dataSaverImageFormat: Boolean get() = appExtra.dataSaverImageFormat
    val autoBackupIntervalHours: Int get() = appExtra.autoBackupIntervalHours
    val syncYomiUrl: String get() = appExtra.syncYomiUrl
    val syncYomiApiKey: String get() = appExtra.syncYomiApiKey
    val syncDeviceName: String get() = appExtra.syncDeviceName
    val syncIntervalMinutes: Int get() = appExtra.syncIntervalMinutes
    val syncOnAppStart: Boolean get() = appExtra.syncOnAppStart
    val syncOnAppResume: Boolean get() = appExtra.syncOnAppResume
    val syncOnChapterRead: Boolean get() = appExtra.syncOnChapterRead
    val syncOnEpisodeSeen: Boolean get() = appExtra.syncOnEpisodeSeen
    val syncOnLibraryUpdate: Boolean get() = appExtra.syncOnLibraryUpdate
    val syncAfterLibraryUpdate: Boolean get() = appExtra.syncAfterLibraryUpdate
    val syncOnBackup: Boolean get() = appExtra.syncOnBackup
    val googleDriveToken: String get() = appExtra.googleDriveToken
    val googleDriveEmail: String get() = appExtra.googleDriveEmail
    val discordRpcEnabled: Boolean get() = appExtra.discordRpcEnabled
    val discordUseChapterTitle: Boolean get() = appExtra.discordUseChapterTitle
    val discordRpcStatus: Int get() = appExtra.discordRpcStatus
    val discordShowProgress: Boolean get() = appExtra.discordShowProgress
    val discordShowTimestamps: Boolean get() = appExtra.discordShowTimestamps
    val discordShowButtons: Boolean get() = appExtra.discordShowButtons
    val discordShowDownloadButton: Boolean get() = appExtra.discordShowDownloadButton
    val discordShowDiscordButton: Boolean get() = appExtra.discordShowDiscordButton
    val discordCustomMessage: String get() = appExtra.discordCustomMessage
    val discordIncognito: Boolean get() = appExtra.discordIncognito
    val discordIncognitoCategories: Set<String> get() = appExtra.discordIncognitoCategories
    val discordActivityType: Int get() = appExtra.discordActivityType
    val discordButtonLabel: String get() = appExtra.discordButtonLabel
    val discordButtonUrl: String get() = appExtra.discordButtonUrl
    val discordSavedProfiles: List<String> get() = appExtra.discordSavedProfiles
    val discordAccounts: List<DiscordAccountProfile> get() = appExtra.discordAccounts
    val discordActiveAccountId: String get() = appExtra.discordActiveAccountId
    val anilistToken: String get() = appExtra.anilistToken
    val anilistUsername: String get() = appExtra.anilistUsername
    val malAccessToken: String get() = appExtra.malAccessToken
    val malRefreshToken: String get() = appExtra.malRefreshToken
    val malUsername: String get() = appExtra.malUsername
    val kitsuToken: String get() = appExtra.kitsuToken
    val kitsuUsername: String get() = appExtra.kitsuUsername
    val shikimoriToken: String get() = appExtra.shikimoriToken
    val shikimoriUsername: String get() = appExtra.shikimoriUsername
    val bangumiToken: String get() = appExtra.bangumiToken
    val bangumiUsername: String get() = appExtra.bangumiUsername
    val mangaUpdatesToken: String get() = appExtra.mangaUpdatesToken
    val mangaUpdatesUsername: String get() = appExtra.mangaUpdatesUsername
    val simklToken: String get() = appExtra.simklToken
    val simklUsername: String get() = appExtra.simklUsername
    val traktToken: String get() = appExtra.traktToken
    val traktUsername: String get() = appExtra.traktUsername
    val hikkaToken: String get() = appExtra.hikkaToken
    val hikkaUsername: String get() = appExtra.hikkaUsername
    val tmdbSessionId: String get() = appExtra.tmdbSessionId
    val tmdbUsername: String get() = appExtra.tmdbUsername
    val comickToken: String get() = appExtra.comickToken
    val comickUsername: String get() = appExtra.comickUsername
    val mangaBakaToken: String get() = appExtra.mangaBakaToken
    val mangaBakaUsername: String get() = appExtra.mangaBakaUsername
    val komgaUrl: String get() = appExtra.komgaUrl
    val komgaUsername: String get() = appExtra.komgaUsername
    val komgaPassword: String get() = appExtra.komgaPassword
    val kavitaUrl: String get() = appExtra.kavitaUrl
    val kavitaApiKey: String get() = appExtra.kavitaApiKey
    val kavitaUsername: String get() = appExtra.kavitaUsername
    val suwayomiUrl: String get() = appExtra.suwayomiUrl
    val suwayomiUsername: String get() = appExtra.suwayomiUsername
    val suwayomiPassword: String get() = appExtra.suwayomiPassword
    val jellyfinUrl: String get() = appExtra.jellyfinUrl
    val jellyfinApiKey: String get() = appExtra.jellyfinApiKey
    val jellyfinUserId: String get() = appExtra.jellyfinUserId
    val jellyfinUsername: String get() = appExtra.jellyfinUsername
    val autoSyncTrackers: Boolean get() = appExtra.autoSyncTrackers
    val showDownloadedEpisodeFileSize: Boolean get() = appExtra.showDownloadedEpisodeFileSize
    val autoClearChapterCache: Boolean get() = appExtra.autoClearChapterCache
    val hideNotificationContent: Boolean get() = appExtra.hideNotificationContent
    val verboseLogging: Boolean get() = appExtra.verboseLogging
    val redactSensitiveHeaders: Boolean get() = appExtra.redactSensitiveHeaders
    val disallowNonAsciiFilenames: Boolean get() = appExtra.disallowNonAsciiFilenames
    val enableChapterNameHash: Boolean get() = appExtra.enableChapterNameHash
    val downloadReadAhead: Boolean get() = appExtra.downloadReadAhead
    val removeAfterReadSlots: Int get() = appExtra.removeAfterReadSlots
    val autoDownloadNewEpisodes: Boolean get() = appExtra.autoDownloadNewEpisodes
    val autoDownloadNewChapters: Boolean get() = appExtra.autoDownloadNewChapters
    val autoDownloadAnimeIncludedCategories: Set<Long> get() = appExtra.autoDownloadAnimeIncludedCategories
    val autoDownloadAnimeExcludedCategories: Set<Long> get() = appExtra.autoDownloadAnimeExcludedCategories
    val autoDownloadMangaIncludedCategories: Set<Long> get() = appExtra.autoDownloadMangaIncludedCategories
    val autoDownloadMangaExcludedCategories: Set<Long> get() = appExtra.autoDownloadMangaExcludedCategories
    val syncService: DesktopSyncServiceType get() = appExtra.syncService
    val lastSyncTimestamp: Long get() = appExtra.lastSyncTimestamp
    val lastAutoBackupTimestamp: Long get() = appExtra.lastAutoBackupTimestamp
    val updateLibraryMangaTitles: Boolean get() = appExtra.updateLibraryMangaTitles
    val highQualityRenderer: Boolean get() = appExtra.highQualityRenderer
}

class SettingsStore(
    private val file: File,
    private val json: Json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
        coerceInputValues = true
    },
) {
    private val _settings = MutableStateFlow(loadFromDisk())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    val current: AppSettings get() = _settings.value

    private fun loadFromDisk(): AppSettings {
        if (!file.exists()) return AppSettings()
        return runCatching {
            val raw = file.readText(Charsets.UTF_8)
            val decoded = json.decodeFromString<AppSettings>(raw)
            if (!raw.contains("\"onboardingCompleted\"")) {
                decoded.copy(onboardingCompleted = true)
            } else {
                decoded
            }
        }.getOrElse { AppSettings() }
    }

    @Synchronized
    fun update(transform: (AppSettings) -> AppSettings): AppSettings {
        val next = transform(_settings.value)
        _settings.value = next
        saveToDisk(next)
        return next
    }

    private fun saveToDisk(value: AppSettings) {
        file.parentFile?.mkdirs()
        val temp = File(file.parentFile, "${file.name}.tmp")
        temp.writeText(json.encodeToString(value), Charsets.UTF_8)
        if (!temp.renameTo(file)) {
            file.writeText(json.encodeToString(value), Charsets.UTF_8)
            temp.delete()
        }
    }
}
