package eu.kanade.presentation.more.settings.screen.player

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.KeyboardType
import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.core.CastSendMode
import com.animetail.desktop.core.PlayerAspectMode
import com.animetail.desktop.core.SkipMode
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.player.CastSessionManager
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.more.settings.Preference
import eu.kanade.presentation.more.settings.PreferenceScaffold
import eu.kanade.presentation.more.settings.screen.formatBytes
import java.io.File

/**
 * 1:1 Android `PlayerSettingsPlayerScreen` (exact groups & order: Progress, Controls, Hosters,
 * Video cache, Display, Intro skip, Cast, External player, Cast server).
 */
@Composable
fun PlayerSettingsPlayerScreen(
    appState: DesktopAppState,
    settings: AppSettings,
    onBack: () -> Unit,
) {
    PreferenceScaffold(
        titleKey = "pref_player_internal",
        defaultTitle = "Internal player",
        onBackPressed = onBack,
        itemsProvider = { playerSettingsPlayerItems(appState, settings) },
    )
}

@Composable
internal fun playerSettingsPlayerItems(
    appState: DesktopAppState,
    settings: AppSettings,
): List<Preference> {
    var cacheRefresh by remember { mutableIntStateOf(0) }
    var showHosterPriority by remember { mutableStateOf(false) }
    val hosterPriorityFile = remember(appState.paths.rootDir) {
        File(appState.paths.rootDir, "hoster_priority.txt")
    }
    var hosterPriorityList by remember(hosterPriorityFile) {
        mutableStateOf(
            if (hosterPriorityFile.isFile) {
                hosterPriorityFile.readLines(Charsets.UTF_8).map { it.trim() }.filter { it.isNotEmpty() }
            } else {
                emptyList()
            },
        )
    }
    if (showHosterPriority) {
        HosterPriorityDialog(
            initialPriorities = hosterPriorityList,
            onConfirm = { updated ->
                hosterPriorityList = updated
                runCatching { hosterPriorityFile.writeText(updated.joinToString("\n"), Charsets.UTF_8) }
                showHosterPriority = false
            },
            onDismissRequest = { showHosterPriority = false },
        )
    }

    val totalHosterCacheBytes = remember(cacheRefresh) {
        appState.extensionManager.hosterCache.totalSizeBytes()
    }
    val videoCacheDir = remember(appState.paths.rootDir) {
        File(appState.paths.rootDir, "cache/video")
    }
    val videoCacheBytes = remember(cacheRefresh, videoCacheDir) {
        if (videoCacheDir.exists()) {
            videoCacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        } else {
            0L
        }
    }

    val prefs = appState.preferenceStore
    val enableCastPref = remember(prefs) { prefs.getBoolean("pref_enable_cast", true) }
    val enableDlnaPref = remember(prefs) { prefs.getBoolean("pref_enable_dlna_cast", true) }
    val castControlsPref = remember(prefs) { prefs.getString("pref_cast_controls", "MINI_PLAYER") }
    val customPickerPref = remember(prefs) { prefs.getBoolean("pref_google_cast_custom_picker", false) }
    val castBackendPref = remember(prefs) { prefs.getString("pref_cast_backend", "AUTO") }
    val allowGesturesInPanelsPref = remember(prefs) { prefs.getBoolean("pref_controls_allow_gestures_in_panels", true) }
    val showLoadingPref = remember(prefs) { prefs.getBoolean("pref_controls_show_loading", true) }
    val showChapterPref = remember(prefs) { prefs.getBoolean("pref_controls_show_chapter_indicator", true) }
    val hosterListCachePref = remember(prefs) { prefs.getInt("pref_hoster_list_cache_duration", 24) }

    var castEnabled by remember { mutableStateOf(enableCastPref.get()) }
    var dlnaEnabled by remember { mutableStateOf(enableDlnaPref.get()) }
    var castControlsMode by remember { mutableStateOf(castControlsPref.get()) }
    var googleCastCustomPicker by remember { mutableStateOf(customPickerPref.get()) }
    var castBackendMode by remember { mutableStateOf(castBackendPref.get()) }
    var allowGesturesInPanels by remember { mutableStateOf(allowGesturesInPanelsPref.get()) }
    var showLoadingCircle by remember { mutableStateOf(showLoadingPref.get()) }
    var showChapterIndicator by remember { mutableStateOf(showChapterPref.get()) }
    var hosterListCacheHours by remember { mutableIntStateOf(hosterListCachePref.get()) }

    val castControlsEntries = mapOf(
        "MINI_PLAYER" to stringRes("cast_controls_mini_player", "Mini player"),
        "BUBBLE" to stringRes("cast_controls_bubble", "Floating bubble"),
    )
    val castBackendEntries = mapOf(
        "AUTO" to stringRes("cast_backend_auto", "Automatic"),
        "GOOGLE_CAST" to stringRes("cast_backend_google", "Google Cast"),
        "DIRECT" to stringRes("cast_backend_direct", "Direct Cast"),
    )
    val videoCacheClearedMsg = stringRes("pref_video_cache_cleared", "Video cache cleared")

    val progressEntries = mapOf(
        100 to stringRes("pref_progress_100", "100%"),
        95 to stringRes("pref_progress_95", "95%"),
        90 to stringRes("pref_progress_90", "90%"),
        85 to stringRes("pref_progress_85", "85%"),
        80 to stringRes("pref_progress_80", "80%"),
        75 to stringRes("pref_progress_75", "75%"),
        70 to stringRes("pref_progress_70", "70%"),
    )
    val aspectEntries = PlayerAspectMode.entries.associateWith { it.name.lowercase().replaceFirstChar(Char::uppercase) }
    val skipModeEntries = mapOf(
        SkipMode.OFF to stringRes("off", "Off"),
        SkipMode.BUTTON to stringRes("desktop_skip_button", "Show button"),
        SkipMode.COUNTDOWN to stringRes("desktop_skip_countdown", "Countdown"),
        SkipMode.AUTO to stringRes("desktop_skip_auto", "Auto skip"),
        SkipMode.PLAY_NEXT to stringRes("desktop_skip_play_next", "Play next episode"),
    )
    val clearedMsg = stringRes("pref_hoster_cache_cleared", "Cleared")
    val hosterCacheClearText = stringRes("pref_hoster_cache_clear", "Clear hoster link cache")
    val hosterCacheEntries = mapOf(
        0 to stringRes("off", "Off"),
        1 to "1h",
        6 to "6h",
        12 to "12h",
        24 to "24h",
        72 to "3d",
        168 to "7d",
    )
    val bufferEntries = mapOf(
        16 to "16 MB",
        32 to "32 MB",
        64 to "64 MB",
        128 to "128 MB",
        256 to "256 MB",
        512 to "512 MB",
    )
    val videoCacheEntries = mapOf(
        0 to stringRes("pref_video_cache_off", "Off"),
        128 to "128 MB",
        256 to "256 MB",
        512 to "512 MB",
        1024 to "1 GB",
        2048 to "2 GB",
    )
    val hideDelayEntries = listOf(500, 1000, 1500, 2000, 2500, 3000, 3500, 4000, 4500, 5000).associateWith { ms ->
        stringRes("pref_player_time_to_disappear_summary", "%d ms", ms)
    }
    val countdownEntries = mapOf(5 to "5s", 6 to "6s", 7 to "7s", 8 to "8s", 9 to "9s", 10 to "10s")
    val castSendEntries = mapOf(
        CastSendMode.DIRECT_CAST to "Direct Cast",
        CastSendMode.DLNA to "DLNA / UPnP",
    )
    val isIntroSkipEnabled = settings.openingSkipMode != SkipMode.OFF || settings.endingSkipMode != SkipMode.OFF
    val usesCountdown = settings.openingSkipMode == SkipMode.COUNTDOWN ||
        settings.endingSkipMode == SkipMode.COUNTDOWN ||
        settings.endingSkipMode == SkipMode.PLAY_NEXT
    val panelOpacityPercent = (settings.playerPanelOpacity * 100 / 255).coerceIn(0, 100)

    return listOf(
        Preference.PreferenceItem.ListPreference(
            value = settings.playerMarkSeenPercent,
            entries = progressEntries,
            title = stringRes("pref_progress_mark_as_seen", "Mark episode as seen at"),
            onValueChanged = { v ->
                appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerMarkSeenPercent = v)) }
                true
            },
        ),
        rememberSwitchPref(
            key = "pref_preserve_watching_position",
            checked = settings.preserveWatchingPosition,
            title = stringRes("pref_preserve_watching_position", "Preserve watch position on seen episodes"),
            onSet = { v ->
                appState.settingsStore.update {
                    it.copy(playerExtra = it.playerExtra.copy(preserveWatchingPosition = v))
                }
            },
        ),
        Preference.PreferenceGroup(
            title = stringRes("pref_category_cast", "Cast"),
            preferenceItems = listOf(
                rememberSwitchPref(
                    key = "pref_enable_cast",
                    checked = castEnabled,
                    title = stringRes("pref_enable_cast", "Enable cast"),
                    onSet = { v ->
                        castEnabled = v
                        enableCastPref.set(v)
                    },
                ),
                rememberSwitchPref(
                    key = "pref_enable_dlna_cast",
                    checked = dlnaEnabled,
                    title = stringRes("pref_enable_dlna_cast", "Enable DLNA / UPnP"),
                    subtitle = stringRes("pref_enable_dlna_cast_summary", "Discover and stream to DLNA devices on LAN"),
                    enabled = castEnabled,
                    onSet = { v ->
                        dlnaEnabled = v
                        enableDlnaPref.set(v)
                    },
                ),
                rememberSwitchPref(
                    key = "pref_dlna_autoplay_next",
                    checked = settings.dlnaAutoplayNext,
                    title = stringRes("pref_dlna_autoplay_next", "Auto-play next queued episode on DLNA"),
                    enabled = castEnabled && dlnaEnabled,
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(playerExtra = it.playerExtra.copy(dlnaAutoplayNext = v))
                        }
                    },
                ),
                Preference.PreferenceItem.ListPreference(
                    value = castControlsMode,
                    entries = castControlsEntries,
                    title = stringRes("pref_cast_controls", "Cast controls"),
                    enabled = castEnabled,
                    onValueChanged = { v ->
                        castControlsMode = v
                        castControlsPref.set(v)
                        true
                    },
                ),
                rememberSwitchPref(
                    key = "pref_cast_tapped_episodes",
                    checked = settings.castTappedEpisodes,
                    title = stringRes("pref_cast_tapped_episodes", "Cast tapped episodes"),
                    enabled = castEnabled,
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(playerExtra = it.playerExtra.copy(castTappedEpisodes = v))
                        }
                    },
                ),
                Preference.PreferenceItem.ListPreference(
                    value = settings.castSendMode,
                    entries = castSendEntries,
                    title = stringRes("pref_cast_send_mode", "Cast send mode"),
                    enabled = castEnabled,
                    onValueChanged = { mode ->
                        appState.settingsStore.update {
                            it.copy(playerExtra = it.playerExtra.copy(castSendMode = mode))
                        }
                        true
                    },
                ),
                rememberSwitchPref(
                    key = "pref_cast_skip_av1_videos",
                    checked = settings.castSkipAv1Videos,
                    title = stringRes("pref_cast_skip_av1_videos", "Avoid AV1 videos"),
                    enabled = castEnabled,
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(playerExtra = it.playerExtra.copy(castSkipAv1Videos = v))
                        }
                    },
                ),
                rememberSwitchPref(
                    key = "pref_cast_queue_autoplay",
                    checked = settings.castQueueAutoplay,
                    title = stringRes("pref_cast_queue_autoplay", "Auto-play cast queue"),
                    enabled = castEnabled,
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(playerExtra = it.playerExtra.copy(castQueueAutoplay = v))
                        }
                    },
                ),
                rememberSwitchPref(
                    key = "pref_cast_retry_other_server",
                    checked = settings.castRetryOtherServer,
                    title = stringRes("pref_cast_retry_other_server", "Retry episodes that fail"),
                    enabled = castEnabled,
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(playerExtra = it.playerExtra.copy(castRetryOtherServer = v))
                        }
                    },
                ),
                rememberSwitchPref(
                    key = "pref_cast_keep_queue_on_drop",
                    checked = settings.castKeepQueueOnDrop,
                    title = stringRes("pref_cast_keep_queue_on_drop", "Keep queue when connection drops"),
                    enabled = castEnabled,
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(playerExtra = it.playerExtra.copy(castKeepQueueOnDrop = v))
                        }
                    },
                ),
                rememberSwitchPref(
                    key = "pref_google_cast_custom_picker",
                    checked = googleCastCustomPicker,
                    title = stringRes("pref_google_cast_custom_picker", "Use custom cast picker"),
                    enabled = castEnabled,
                    onSet = { v ->
                        googleCastCustomPicker = v
                        customPickerPref.set(v)
                    },
                ),
                rememberSwitchPref(
                    key = "pref_cast_remember_speed",
                    checked = settings.castRememberSpeed,
                    title = stringRes("pref_cast_remember_speed", "Remember cast speed"),
                    enabled = castEnabled,
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(playerExtra = it.playerExtra.copy(castRememberSpeed = v))
                        }
                    },
                ),
                Preference.PreferenceItem.ListPreference(
                    value = castBackendMode,
                    entries = castBackendEntries,
                    title = stringRes("pref_cast_backend", "Cast backend"),
                    subtitle = stringRes("pref_cast_backend_summary", "Preferred transport protocol for casting"),
                    enabled = castEnabled,
                    onValueChanged = { v ->
                        castBackendMode = v
                        castBackendPref.set(v)
                        true
                    },
                ),
            ),
        ),
        Preference.PreferenceItem.ListPreference(
            value = settings.playerAspect,
            entries = aspectEntries,
            title = stringRes("desktop_player_aspect_ratio", "Default aspect ratio"),
            onValueChanged = { mode ->
                appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(playerAspect = mode)) }
                true
            },
        ),
        Preference.PreferenceGroup(
            title = stringRes("pref_category_controls", "Controls"),
            preferenceItems = listOf(
                rememberSwitchPref(
                    key = "pref_controls_allow_gestures_in_panels",
                    checked = allowGesturesInPanels,
                    title = stringRes("pref_controls_allow_gestures_in_panels", "Allow gestures in panels"),
                    onSet = { v ->
                        allowGesturesInPanels = v
                        allowGesturesInPanelsPref.set(v)
                    },
                ),
                rememberSwitchPref(
                    key = "pref_controls_show_loading",
                    checked = showLoadingCircle,
                    title = stringRes("pref_controls_show_loading", "Show loading indicator"),
                    onSet = { v ->
                        showLoadingCircle = v
                        showLoadingPref.set(v)
                    },
                ),
                rememberSwitchPref(
                    key = "pref_controls_show_chapter_indicator",
                    checked = showChapterIndicator,
                    title = stringRes("pref_controls_show_chapter_indicator", "Show current chapter indicator"),
                    subtitle = stringRes(
                        "pref_controls_show_chapter_indicator_info",
                        "Display the active chapter name in the player bar",
                    ),
                    onSet = { v ->
                        showChapterIndicator = v
                        showChapterPref.set(v)
                    },
                ),
                rememberSwitchPref(
                    key = "pref_remember_brightness",
                    checked = settings.rememberPlayerBrightness,
                    title = stringRes("pref_remember_brightness", "Remember brightness"),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(playerExtra = it.playerExtra.copy(rememberPlayerBrightness = v))
                        }
                    },
                ),
                rememberSwitchPref(
                    key = "pref_remember_volume",
                    checked = settings.rememberPlayerVolume,
                    title = stringRes("pref_remember_volume", "Remember volume"),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(playerExtra = it.playerExtra.copy(rememberPlayerVolume = v))
                        }
                    },
                ),
            ),
        ),
        Preference.PreferenceGroup(
            title = stringRes("pref_hosters", "Hosters"),
            preferenceItems = listOf(
                rememberSwitchPref(
                    key = "pref_hosters_show_failure",
                    checked = settings.hostersShowFailure,
                    title = stringRes("pref_hosters_show_failure", "Show failed hosters"),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(playerExtra = it.playerExtra.copy(hostersShowFailure = v))
                        }
                    },
                ),
                rememberSwitchPref(
                    key = "pref_hosters_show_empty",
                    checked = settings.hostersShowEmpty,
                    title = stringRes("pref_hosters_show_empty", "Show empty hosters"),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(playerExtra = it.playerExtra.copy(hostersShowEmpty = v))
                        }
                    },
                ),
                rememberSwitchPref(
                    key = "pref_remember_last_video",
                    checked = settings.rememberLastVideo,
                    title = stringRes("pref_remember_last_video", "Remember last server of each episode"),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(playerExtra = it.playerExtra.copy(rememberLastVideo = v))
                        }
                    },
                ),
                rememberSwitchPref(
                    key = "pref_remember_track_choices",
                    checked = settings.rememberTrackChoices,
                    title = stringRes("pref_remember_track_choices", "Remember track choices"),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(playerExtra = it.playerExtra.copy(rememberTrackChoices = v))
                        }
                    },
                ),
                rememberSwitchPref(
                    key = "pref_play_finished_download",
                    checked = settings.playFinishedDownload,
                    title = stringRes("pref_play_finished_download", "Play downloads once finished"),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(playerExtra = it.playerExtra.copy(playFinishedDownload = v))
                        }
                    },
                ),
                rememberSwitchPref(
                    key = "pref_hosters_switch_on_error",
                    checked = settings.hostersSwitchOnError,
                    title = stringRes("pref_hosters_switch_on_error", "Switch hoster on error"),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(playerExtra = it.playerExtra.copy(hostersSwitchOnError = v))
                        }
                    },
                ),
                rememberSwitchPref(
                    key = "pref_treat_early_end_as_error",
                    checked = settings.treatEarlyEndAsError,
                    title = stringRes("pref_treat_early_end_as_error", "Treat early end as error"),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(playerExtra = it.playerExtra.copy(treatEarlyEndAsError = v))
                        }
                    },
                ),
                Preference.PreferenceItem.TextPreference(
                    title = stringRes("pref_hosters_priority", "Hoster priority"),
                    subtitle = hosterPriorityList.takeIf { it.isNotEmpty() }?.joinToString(" > ")
                        ?: stringRes("pref_hosters_priority_empty", "No custom priority"),
                    onClick = { showHosterPriority = true },
                ),
                Preference.PreferenceItem.TextPreference(
                    title = stringRes("pref_hosters_priority_reset", "Reset hoster priority"),
                    enabled = hosterPriorityList.isNotEmpty(),
                    onClick = {
                        hosterPriorityList = emptyList()
                        runCatching { hosterPriorityFile.delete() }
                    },
                ),
                Preference.PreferenceItem.ListPreference(
                    value = hosterListCacheHours,
                    entries = hosterCacheEntries,
                    title = stringRes("pref_hoster_list_cache_duration", "Hoster list cache duration"),
                    onValueChanged = { h ->
                        hosterListCacheHours = h
                        hosterListCachePref.set(h)
                        true
                    },
                ),
                Preference.PreferenceItem.ListPreference(
                    value = settings.hosterCacheDurationHours,
                    entries = hosterCacheEntries,
                    title = stringRes("pref_hoster_cache_duration", "Hoster link cache duration"),
                    onValueChanged = { h ->
                        appState.settingsStore.update { it.copy(hosterCacheDurationHours = h) }
                        true
                    },
                ),
                Preference.PreferenceItem.TextPreference(
                    title = hosterCacheClearText,
                    subtitle = formatBytes(totalHosterCacheBytes),
                    onClick = {
                        appState.extensionManager.hosterCache.clearAll()
                        cacheRefresh++
                        appState.showMessage(clearedMsg)
                    },
                ),
            ),
        ),
        Preference.PreferenceGroup(
            title = stringRes("pref_video_cache", "Video cache"),
            preferenceItems = listOf(
                rememberSwitchPref(
                    key = "pref_preload_next_episode",
                    checked = settings.preloadNextEpisode,
                    title = stringRes("pref_preload_next_episode", "Preload next episode"),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(playerExtra = it.playerExtra.copy(preloadNextEpisode = v))
                        }
                    },
                ),
                rememberSwitchPref(
                    key = "pref_clear_video_cache_when_done",
                    checked = settings.clearVideoCacheWhenDone,
                    title = stringRes("pref_clear_video_cache_when_done", "Clear episode video cache when done"),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(playerExtra = it.playerExtra.copy(clearVideoCacheWhenDone = v))
                        }
                    },
                ),
                Preference.PreferenceItem.ListPreference(
                    value = settings.playerBufferMb,
                    entries = bufferEntries,
                    title = stringRes("pref_player_buffer", "Memory buffer"),
                    onValueChanged = { mb ->
                        appState.settingsStore.update {
                            it.copy(playerExtra = it.playerExtra.copy(playerBufferMb = mb))
                        }
                        true
                    },
                ),
                rememberSwitchPref(
                    key = "pref_fast_video_start",
                    checked = settings.fastVideoStart,
                    title = stringRes("pref_fast_video_start", "Fast video start"),
                    onSet = { v ->
                        appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(fastVideoStart = v)) }
                    },
                ),
                rememberSwitchPref(
                    key = "pref_retry_failed_video_parts",
                    checked = settings.retryFailedVideoParts,
                    title = stringRes("pref_retry_failed_video_parts", "Retry failed video parts"),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(playerExtra = it.playerExtra.copy(retryFailedVideoParts = v))
                        }
                    },
                ),
                Preference.PreferenceItem.ListPreference(
                    value = settings.videoCacheSizeMb,
                    entries = videoCacheEntries,
                    title = stringRes("pref_video_cache_size", "Video cache size"),
                    onValueChanged = { mb ->
                        appState.settingsStore.update {
                            it.copy(playerExtra = it.playerExtra.copy(videoCacheSizeMb = mb))
                        }
                        true
                    },
                ),
                rememberSwitchPref(
                    key = "pref_prefetch_video_segments",
                    checked = settings.prefetchVideoSegments,
                    title = stringRes("pref_prefetch_video_segments", "Prefetch HLS video segments"),
                    enabled = settings.videoCacheSizeMb > 0,
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(playerExtra = it.playerExtra.copy(prefetchVideoSegments = v))
                        }
                    },
                ),
                Preference.PreferenceItem.TextPreference(
                    title = stringRes("pref_video_cache_clear", "Clear video cache"),
                    subtitle = formatBytes(videoCacheBytes),
                    onClick = {
                        runCatching { videoCacheDir.deleteRecursively() }
                        cacheRefresh++
                        appState.showMessage(videoCacheClearedMsg)
                    },
                ),
            ),
        ),
        Preference.PreferenceGroup(
            title = stringRes("pref_category_display", "Display"),
            preferenceItems = listOf(
                rememberSwitchPref(
                    key = "pref_player_hide_controls",
                    checked = settings.playerHideControls,
                    title = stringRes("pref_player_hide_controls", "Hide controls when opening player"),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(playerExtra = it.playerExtra.copy(playerHideControls = v))
                        }
                    },
                ),
                rememberSwitchPref(
                    key = "pref_controls_display_volume_percentage",
                    checked = settings.playerDisplayVolumePercent,
                    title = stringRes("pref_controls_display_volume_percentage", "Display volume as percentage"),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(playerExtra = it.playerExtra.copy(playerDisplayVolumePercent = v))
                        }
                    },
                ),
                rememberSwitchPref(
                    key = "pref_reduce_motion",
                    checked = settings.playerReduceMotion,
                    title = stringRes("pref_reduce_motion", "Reduce player animation"),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(playerExtra = it.playerExtra.copy(playerReduceMotion = v))
                        }
                    },
                ),
                Preference.PreferenceItem.ListPreference(
                    value = (settings.playerTimeToDisappearSec * 1000).coerceIn(500, 5000),
                    entries = hideDelayEntries,
                    title = stringRes("pref_player_time_to_disappear", "Hide controls delay"),
                    onValueChanged = { ms ->
                        appState.settingsStore.update {
                            it.copy(
                                playerExtra = it.playerExtra.copy(
                                    playerTimeToDisappearSec = (ms / 1000).coerceAtLeast(1),
                                ),
                            )
                        }
                        true
                    },
                ),
                Preference.PreferenceItem.SliderPreference(
                    value = panelOpacityPercent,
                    valueRange = 0..100,
                    title = stringRes("pref_panel_opacity", "Panel opacity"),
                    subtitle = "$panelOpacityPercent%",
                    onValueChanged = { pct ->
                        val alpha255 = (pct.coerceIn(0, 100) * 255 / 100)
                        appState.settingsStore.update {
                            it.copy(playerExtra = it.playerExtra.copy(playerPanelOpacity = alpha255))
                        }
                        true
                    },
                ),
            ),
        ),
        Preference.PreferenceGroup(
            title = stringRes("pref_category_intro_skip", "Intro skip"),
            preferenceItems = listOf(
                Preference.PreferenceItem.ListPreference(
                    value = settings.openingSkipMode,
                    entries = skipModeEntries,
                    title = stringRes("pref_opening_skip_mode", "Opening skip mode"),
                    onValueChanged = { mode ->
                        appState.settingsStore.update { it.copy(openingSkipMode = mode) }
                        true
                    },
                ),
                Preference.PreferenceItem.ListPreference(
                    value = settings.endingSkipMode,
                    entries = skipModeEntries,
                    title = stringRes("pref_ending_skip_mode", "Ending skip mode"),
                    onValueChanged = { mode ->
                        appState.settingsStore.update { it.copy(endingSkipMode = mode) }
                        true
                    },
                ),
                Preference.PreferenceItem.ListPreference(
                    value = settings.skipCountdownSec.coerceIn(5, 10),
                    entries = countdownEntries,
                    title = stringRes("pref_chapter_skip_countdown_time", "Skip countdown"),
                    enabled = usesCountdown,
                    onValueChanged = { s ->
                        appState.settingsStore.update {
                            it.copy(playerExtra = it.playerExtra.copy(skipCountdownSec = s))
                        }
                        true
                    },
                ),
                rememberSwitchPref(
                    key = "pref_enable_aniskip",
                    checked = settings.aniSkipEnabled,
                    title = stringRes("pref_enable_aniskip", "Enable AniSkip"),
                    enabled = isIntroSkipEnabled,
                    onSet = { v ->
                        appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(aniSkipEnabled = v)) }
                    },
                ),
                rememberSwitchPref(
                    key = "pref_disable_aniskip_chapter",
                    checked = settings.disableAniSkipWithChapters,
                    title = stringRes("pref_disable_aniskip_chapter", "Disable AniSkip if chapters exist"),
                    enabled = isIntroSkipEnabled && settings.aniSkipEnabled,
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(playerExtra = it.playerExtra.copy(disableAniSkipWithChapters = v))
                        }
                    },
                ),
                Preference.PreferenceItem.InfoPreference(
                    title = stringRes(
                        "pref_category_player_aniskip_info",
                        "AniSkip uses MyAnimeList IDs to fetch opening and ending timestamps.",
                    ),
                    enabled = isIntroSkipEnabled,
                ),
            ),
        ),
        Preference.PreferenceGroup(
            title = stringRes("pref_category_external_player", "External player"),
            preferenceItems = listOf(
                rememberSwitchPref(
                    key = "pref_always_use_external_player",
                    checked = settings.useExternalPlayerByDefault,
                    title = stringRes("pref_always_use_external_player", "Always use external player"),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(playerExtra = it.playerExtra.copy(useExternalPlayerByDefault = v))
                        }
                    },
                ),
                rememberSwitchPref(
                    key = "pref_always_play_on_cast",
                    checked = settings.alwaysPlayOnCast,
                    title = stringRes("pref_always_play_on_cast", "Always play on cast device"),
                    enabled = castEnabled,
                    onSet = { v ->
                        appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(alwaysPlayOnCast = v)) }
                    },
                ),
            ),
        ),
        Preference.PreferenceGroup(
            title = stringRes("pref_category_castserver", "Cast server"),
            preferenceItems = listOf(
                Preference.PreferenceItem.TextPreference(
                    title = stringRes("pref_cast_server_status", "Server status"),
                    subtitle = if (CastSessionManager.state.value.connectedDevice != null) {
                        stringRes("pref_cast_server_running", "Running")
                    } else {
                        stringRes("pref_cast_server_stopped", "Stopped")
                    },
                ),
                rememberSwitchPref(
                    key = "pref_cast_server_auto_stop",
                    checked = settings.castServerAutoStop,
                    title = stringRes("pref_cast_server_auto_stop", "Stop local server when unused"),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(playerExtra = it.playerExtra.copy(castServerAutoStop = v))
                        }
                    },
                ),
                Preference.PreferenceItem.EditTextInfoPreference(
                    value = settings.castServerPort.toString(),
                    dialogSubtitle = stringRes("pref_cast_server_port", "Cast Server Port (0 = auto)"),
                    title = stringRes("pref_cast_server_port", "Cast Server Port"),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    validate = { raw -> raw.toIntOrNull()?.let { it in 0..65535 } == true },
                    onValueChanged = { raw ->
                        val p = raw.toIntOrNull() ?: return@EditTextInfoPreference false
                        appState.settingsStore.update { it.copy(playerExtra = it.playerExtra.copy(castServerPort = p)) }
                        true
                    },
                ),
            ),
        ),
    )
}
