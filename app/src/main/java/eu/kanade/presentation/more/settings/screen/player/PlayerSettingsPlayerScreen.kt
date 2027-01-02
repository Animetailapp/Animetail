package eu.kanade.presentation.more.settings.screen.player

import android.content.Context
import android.os.Build
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import eu.kanade.core.preference.asState
import eu.kanade.core.util.ifAnimeSourcesLoaded
import eu.kanade.domain.base.BasePreferences
import eu.kanade.presentation.more.settings.Preference
import eu.kanade.presentation.more.settings.screen.SearchableSettings
import eu.kanade.presentation.player.components.HosterPriorityDialog
import eu.kanade.presentation.player.components.ServerCatalog
import eu.kanade.presentation.player.components.loadServerCatalog
import eu.kanade.tachiyomi.ui.player.AMNIS
import eu.kanade.tachiyomi.ui.player.JUST_PLAYER
import eu.kanade.tachiyomi.ui.player.MPV_KT
import eu.kanade.tachiyomi.ui.player.MPV_KT_PREVIEW
import eu.kanade.tachiyomi.ui.player.MPV_PLAYER
import eu.kanade.tachiyomi.ui.player.MPV_REMOTE
import eu.kanade.tachiyomi.ui.player.MPV_RX
import eu.kanade.tachiyomi.ui.player.MPV_RX_PLAY_STORE
import eu.kanade.tachiyomi.ui.player.MX_PLAYER
import eu.kanade.tachiyomi.ui.player.MX_PLAYER_FREE
import eu.kanade.tachiyomi.ui.player.MX_PLAYER_PRO
import eu.kanade.tachiyomi.ui.player.NEXT_PLAYER
import eu.kanade.tachiyomi.ui.player.PlayerOrientation
import eu.kanade.tachiyomi.ui.player.VLC_PLAYER
import eu.kanade.tachiyomi.ui.player.VideoDiskCache
import eu.kanade.tachiyomi.ui.player.WEB_VIDEO_CASTER
import eu.kanade.tachiyomi.ui.player.X_PLAYER
import eu.kanade.tachiyomi.ui.player.cache.VideoCacheProxy
import eu.kanade.tachiyomi.ui.player.cast.CastBackend
import eu.kanade.tachiyomi.ui.player.cast.CastControls
import eu.kanade.tachiyomi.ui.player.cast.CastSendMode
import eu.kanade.tachiyomi.ui.player.cast.disconnectCast
import eu.kanade.tachiyomi.ui.player.loader.HosterCache
import eu.kanade.tachiyomi.ui.player.loader.HosterPriority
import eu.kanade.tachiyomi.ui.player.settings.HOSTER_CACHE_DURATIONS
import eu.kanade.tachiyomi.ui.player.settings.HOSTER_LIST_CACHE_DURATIONS
import eu.kanade.tachiyomi.ui.player.settings.PlayerPreferences
import eu.kanade.tachiyomi.ui.player.settings.hosterCacheDurationLabel
import eu.kanade.tachiyomi.ui.player.utils.ChapterSkipMode
import eu.kanade.tachiyomi.util.LocalHttpServerHolder
import eu.kanade.tachiyomi.util.LocalHttpServerService
import eu.kanade.tachiyomi.util.formatBinarySize
import eu.kanade.tachiyomi.util.system.supportsSamsungDex
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.toImmutableMap
import kotlinx.collections.immutable.toPersistentMap
import kotlinx.serialization.Serializable
import mihon.app.di.appGraph
import mihon.core.navigation.FallbackSourcesRoute
import mihon.core.navigation.LocalNavigator
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.core.common.util.lang.launchIO
import tachiyomi.core.common.util.lang.withIOContext
import tachiyomi.core.common.util.lang.withUIContext
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState
import java.text.NumberFormat
import java.util.Locale

@Serializable
data object PlayerSettingsPlayerScreen : SearchableSettings {

    @ReadOnlyComposable
    @Composable
    override fun getTitleRes() = AYMR.strings.pref_player_internal

    @Composable
    override fun getPreferences(): List<Preference> {
        val context = LocalContext.current
        val appGraph = remember(context) { context.appGraph }
        val playerPreferences = remember { appGraph.playerPreferences }
        val basePreferences = remember { appGraph.basePreferences }
        val deviceSupportsPip = basePreferences.deviceHasPip
        val localHttpServerHolder = remember { appGraph.localHttpServerHolder }

        return listOfNotNull(
            Preference.PreferenceItem.ListPreference(
                preference = playerPreferences.progressPreference(),
                entries = persistentMapOf(
                    1.00F to stringResource(AYMR.strings.pref_progress_100),
                    0.95F to stringResource(AYMR.strings.pref_progress_95),
                    0.90F to stringResource(AYMR.strings.pref_progress_90),
                    0.85F to stringResource(AYMR.strings.pref_progress_85),
                    0.80F to stringResource(AYMR.strings.pref_progress_80),
                    0.75F to stringResource(AYMR.strings.pref_progress_75),
                    0.70F to stringResource(AYMR.strings.pref_progress_70),
                ),
                title = stringResource(AYMR.strings.pref_progress_mark_as_seen),
            ),
            Preference.PreferenceItem.SwitchPreference(
                preference = playerPreferences.preserveWatchingPosition(),
                title = stringResource(AYMR.strings.pref_preserve_watching_position),
            ),
            getCastGroup(playerPreferences = playerPreferences),
            Preference.PreferenceItem.ListPreference(
                preference = playerPreferences.defaultPlayerOrientationType(),
                entries = PlayerOrientation.entries.associateWith {
                    stringResource(it.titleRes)
                }.toPersistentMap(),
                title = stringResource(AYMR.strings.pref_category_player_orientation),
            ),
            Preference.PreferenceItem.SwitchPreference(
                preference = playerPreferences.keepOrientationOnNearSquareScreens(),
                title = stringResource(TLMR.strings.pref_keep_orientation_near_square),
                subtitle = stringResource(TLMR.strings.pref_keep_orientation_near_square_summary),
            ),
            Preference.PreferenceItem.SwitchPreference(
                preference = playerPreferences.autoPortraitVerticalVideos(),
                title = stringResource(TLMR.strings.pref_auto_portrait_vertical_videos),
                subtitle = stringResource(TLMR.strings.pref_auto_portrait_vertical_videos_summary),
            ),
            getControlsGroup(playerPreferences = playerPreferences),
            getHosterGroup(playerPreferences = playerPreferences),
            getVideoCacheGroup(playerPreferences = playerPreferences),
            getDisplayGroup(playerPreferences = playerPreferences),
            getIntroSkipGroup(playerPreferences = playerPreferences),
            if (deviceSupportsPip) getPipGroup(playerPreferences = playerPreferences) else null,
            getExternalPlayerGroup(
                playerPreferences = playerPreferences,
                basePreferences = basePreferences,
            ),
            geCastServerGroup(context, localHttpServerHolder),
        )
    }

    @Composable
    private fun getControlsGroup(playerPreferences: PlayerPreferences): Preference.PreferenceGroup {
        val allowGestures = playerPreferences.allowGestures()
        val showLoading = playerPreferences.showLoadingCircle()
        val showChapter = playerPreferences.showCurrentChapter()
        val rememberPlayerBrightness = playerPreferences.rememberPlayerBrightness()
        val rememberPlayerVolume = playerPreferences.rememberPlayerVolume()

        return Preference.PreferenceGroup(
            title = stringResource(AYMR.strings.pref_category_controls),
            preferenceItems = persistentListOf(
                Preference.PreferenceItem.SwitchPreference(
                    preference = allowGestures,
                    title = stringResource(AYMR.strings.pref_controls_allow_gestures_in_panels),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = showLoading,
                    title = stringResource(AYMR.strings.pref_controls_show_loading),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = showChapter,
                    title = stringResource(AYMR.strings.pref_controls_show_chapter_indicator),
                    subtitle = stringResource(AYMR.strings.pref_controls_show_chapter_indicator_info),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = rememberPlayerBrightness,
                    title = stringResource(AYMR.strings.pref_remember_brightness),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = rememberPlayerVolume,
                    title = stringResource(AYMR.strings.pref_remember_volume),
                ),
            ),
        )
    }

    @Composable
    private fun getHosterGroup(playerPreferences: PlayerPreferences): Preference.PreferenceGroup {
        val showFailure = playerPreferences.showFailedHosters()
        val showEmpty = playerPreferences.showEmptyHosters()
        val switchOnFailure = playerPreferences.switchOnFailure()
        val priorityPref = playerPreferences.hosterPriority()
        val priority by priorityPref.collectAsState()
        val context = LocalContext.current
        val navigator = LocalNavigator.current
        val fallbackSources by playerPreferences.crossSourceFallbackSources().collectAsState()
        val fallbackSourceNames = remember(fallbackSources) {
            val sourceManager = context.appGraph.animeSourceManager
            fallbackSources.mapNotNull { sourceManager.get(it)?.name }
        }
        val cacheMinutes = playerPreferences.hosterCacheMinutes()
        val disabledPref = playerPreferences.disabledHosters()
        val disabled by disabledPref.collectAsState()
        val savedHosters = remember(priority, disabled) {
            (HosterPriority.parseNames(priority) + HosterPriority.parseNames(disabled)).distinctBy { it.lowercase() }
        }
        val disabledHosters = remember(disabled) { HosterPriority.parseNames(disabled).toSet() }
        var showPriorityDialog by rememberSaveable { mutableStateOf(false) }
        var linkCacheBytes by remember { mutableLongStateOf(0L) }
        val scope = rememberCoroutineScope()
        LaunchedEffect(Unit) {
            linkCacheBytes = withIOContext { HosterCache.shared(context).sizeBytes() }
        }

        if (showPriorityDialog) {
            val sourcesLoaded = ifAnimeSourcesLoaded()
            val catalog by produceState<ServerCatalog?>(null, context, sourcesLoaded) {
                if (sourcesLoaded) value = withIOContext { loadServerCatalog(context) }
            }
            HosterPriorityDialog(
                hosterNames = catalog?.let { (savedHosters + it.names).distinctBy(String::lowercase) },
                sourcesByServer = catalog?.sources.orEmpty(),
                variantsByServer = catalog?.variants.orEmpty(),
                scopeLabel = stringResource(AYMR.strings.hoster_priority_global_scope),
                disabledNames = disabledHosters,
                onConfirm = { order, disabledNames ->
                    priorityPref.set(HosterPriority.joinNames(order))
                    disabledPref.set(HosterPriority.joinNames(disabledNames))
                    showPriorityDialog = false
                },
                onDismissRequest = { showPriorityDialog = false },
            )
        }

        return Preference.PreferenceGroup(
            title = stringResource(AYMR.strings.pref_hosters),
            preferenceItems = persistentListOf(
                Preference.PreferenceItem.SwitchPreference(
                    preference = showFailure,
                    title = stringResource(AYMR.strings.pref_hosters_show_failure),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = showEmpty,
                    title = stringResource(AYMR.strings.pref_hosters_show_empty),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = playerPreferences.rememberLastVideo(),
                    title = stringResource(TLMR.strings.pref_remember_last_video),
                    subtitle = stringResource(TLMR.strings.pref_remember_last_video_summary),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = playerPreferences.rememberTrackChoices(),
                    title = stringResource(TLMR.strings.pref_remember_track_choices),
                    subtitle = stringResource(TLMR.strings.pref_remember_track_choices_summary),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = playerPreferences.playFinishedDownload(),
                    title = stringResource(TLMR.strings.pref_play_finished_download),
                    subtitle = stringResource(TLMR.strings.pref_play_finished_download_summary),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = switchOnFailure,
                    title = stringResource(AYMR.strings.pref_hosters_switch_on_error),
                    subtitle = stringResource(AYMR.strings.pref_hosters_switch_on_error_summary),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = playerPreferences.treatEarlyEndAsError(),
                    title = stringResource(TLMR.strings.pref_treat_early_end_as_error),
                    subtitle = stringResource(TLMR.strings.pref_treat_early_end_as_error_summary),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = playerPreferences.crossSourceFallback(),
                    title = stringResource(TLMR.strings.pref_cross_source_fallback),
                    subtitle = stringResource(TLMR.strings.pref_cross_source_fallback_summary),
                ),
                Preference.PreferenceItem.TextPreference(
                    title = stringResource(TLMR.strings.pref_cross_source_fallback_sources),
                    subtitle = fallbackSourceNames.joinToString().ifEmpty {
                        stringResource(TLMR.strings.fallback_sources_none)
                    },
                    onClick = { navigator.push(FallbackSourcesRoute(animeId = null)) },
                ),
                Preference.PreferenceItem.TextPreference(
                    title = stringResource(AYMR.strings.pref_hosters_priority),
                    icon = Icons.Outlined.SwapVert,
                    subtitle = hosterPrioritySummary(savedHosters, disabled),
                    onClick = { showPriorityDialog = true },
                ),
                Preference.PreferenceItem.TextPreference(
                    title = stringResource(AYMR.strings.pref_hosters_priority_reset),
                    enabled = savedHosters.isNotEmpty(),
                    onClick = {
                        priorityPref.set("")
                        disabledPref.set("")
                    },
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = playerPreferences.hosterListCacheMinutes(),
                    entries = HOSTER_LIST_CACHE_DURATIONS
                        .associateWith { context.hosterCacheDurationLabel(it) }
                        .toImmutableMap(),
                    title = stringResource(AYMR.strings.pref_hoster_list_cache_duration),
                    subtitle = stringResource(AYMR.strings.pref_hoster_list_cache_duration_summary),
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = cacheMinutes,
                    entries = HOSTER_CACHE_DURATIONS
                        .associateWith { context.hosterCacheDurationLabel(it) }
                        .toImmutableMap(),
                    title = stringResource(AYMR.strings.pref_hoster_cache_duration),
                    subtitle = stringResource(AYMR.strings.pref_hoster_cache_duration_summary),
                ),
                Preference.PreferenceItem.TextPreference(
                    title = stringResource(AYMR.strings.pref_hoster_cache_clear),
                    subtitle = stringResource(
                        TLMR.strings.pref_video_cache_clear_summary,
                        formatBinarySize(linkCacheBytes),
                    ),
                    onClick = {
                        scope.launchIO {
                            HosterCache.shared(context).clear()
                            withUIContext {
                                linkCacheBytes = 0L
                                context.toast(AYMR.strings.pref_hoster_cache_cleared)
                            }
                        }
                    },
                ),
            ),
        )
    }

    @Composable
    private fun getVideoCacheGroup(playerPreferences: PlayerPreferences): Preference.PreferenceGroup {
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        val maxMegabytes = playerPreferences.videoCacheMaxMegabytes()
        val diskCache = playerPreferences.videoDiskCache()
        val usesMpvDiskCache = diskCache.collectAsState().value == VideoDiskCache.Mpv
        val videoCacheEnabled = maxMegabytes.collectAsState().value > 0 || usesMpvDiskCache
        var usedBytes by remember { mutableLongStateOf(0L) }
        LaunchedEffect(Unit) {
            usedBytes = withIOContext { VideoCacheProxy.sharedStore(context).sizeBytes() }
        }

        return Preference.PreferenceGroup(
            title = stringResource(TLMR.strings.pref_video_cache),
            preferenceItems = persistentListOf(
                Preference.PreferenceItem.SwitchPreference(
                    preference = playerPreferences.preloadNextEpisode(),
                    title = stringResource(TLMR.strings.pref_preload_next_episode),
                    subtitle = stringResource(TLMR.strings.pref_preload_next_episode_summary),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = playerPreferences.clearVideoCacheWhenDone(),
                    title = stringResource(TLMR.strings.pref_clear_video_cache_when_done),
                    subtitle = stringResource(TLMR.strings.pref_clear_video_cache_when_done_summary),
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = playerPreferences.playerBufferMegabytes(),
                    entries = PLAYER_BUFFER_SIZES_MB
                        .associateWith { megabytes ->
                            if (megabytes == 0) {
                                context.stringResource(TLMR.strings.pref_player_buffer_auto)
                            } else {
                                formatBinarySize(megabytes * 1024L * 1024L)
                            }
                        }
                        .toImmutableMap(),
                    title = stringResource(TLMR.strings.pref_player_buffer),
                    subtitle = stringResource(TLMR.strings.pref_player_buffer_summary),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = playerPreferences.fastVideoStart(),
                    title = stringResource(TLMR.strings.pref_fast_video_start),
                    subtitle = stringResource(TLMR.strings.pref_fast_video_start_summary),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = playerPreferences.startAtKeyframe(),
                    title = stringResource(TLMR.strings.pref_start_at_keyframe),
                    subtitle = stringResource(TLMR.strings.pref_start_at_keyframe_summary),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = playerPreferences.retryFailedVideoParts(),
                    title = stringResource(TLMR.strings.pref_retry_failed_video_parts),
                    subtitle = stringResource(TLMR.strings.pref_retry_failed_video_parts_summary),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = playerPreferences.reloadLinksWhenNoneWork(),
                    title = stringResource(TLMR.strings.pref_reload_links_when_none_work),
                    subtitle = stringResource(TLMR.strings.pref_reload_links_when_none_work_summary),
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = diskCache,
                    entries = VideoDiskCache.entries
                        .associateWith { stringResource(it.stringRes) }
                        .toImmutableMap(),
                    title = stringResource(TLMR.strings.pref_video_disk_cache),
                    subtitle = stringResource(TLMR.strings.pref_video_disk_cache_summary),
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = maxMegabytes,
                    entries = VIDEO_CACHE_SIZES_MB
                        .associateWith { megabytes ->
                            if (megabytes == 0) {
                                context.stringResource(TLMR.strings.pref_video_cache_off)
                            } else {
                                formatBinarySize(megabytes * 1024L * 1024L)
                            }
                        }
                        .toImmutableMap(),
                    title = stringResource(TLMR.strings.pref_video_cache_size),
                    subtitle = stringResource(TLMR.strings.pref_video_cache_size_summary),
                    enabled = !usesMpvDiskCache,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = playerPreferences.prefetchVideoSegments(),
                    title = stringResource(TLMR.strings.pref_prefetch_video_segments),
                    subtitle = stringResource(TLMR.strings.pref_prefetch_video_segments_summary),
                    enabled = videoCacheEnabled,
                ),
                Preference.PreferenceItem.TextPreference(
                    title = stringResource(TLMR.strings.pref_video_cache_clear),
                    subtitle = stringResource(
                        TLMR.strings.pref_video_cache_clear_summary,
                        formatBinarySize(usedBytes),
                    ),
                    onClick = {
                        scope.launchIO {
                            VideoCacheProxy.sharedStore(context).clear()
                            usedBytes = 0L
                        }
                        context.toast(TLMR.strings.pref_video_cache_cleared)
                    },
                ),
            ),
        )
    }

    @Composable
    private fun hosterPrioritySummary(hosters: List<String>, disabled: String): String {
        if (hosters.isEmpty()) return stringResource(AYMR.strings.hoster_priority_default_order)
        val manualCount = hosters.count(HosterPriority("", disabled)::isDisabled)
        return stringResource(AYMR.strings.hoster_priority_counts, hosters.size - manualCount, manualCount)
    }

    @Composable
    private fun getDisplayGroup(playerPreferences: PlayerPreferences): Preference.PreferenceGroup {
        val fullScreen = playerPreferences.playerFullscreen()
        val hideControls = playerPreferences.hideControls()
        val displayVol = playerPreferences.displayVolPer()
        val showSystemBar = playerPreferences.showSystemStatusBar()
        val reduceMotion = playerPreferences.reduceMotion()
        val hideTime = playerPreferences.playerTimeToDisappear()

        val panelOpacityPref = playerPreferences.panelOpacity()
        val panelOpacity by panelOpacityPref.collectAsState()
        val numberFormat = remember { NumberFormat.getPercentInstance() }

        return Preference.PreferenceGroup(
            title = stringResource(MR.strings.pref_category_display),
            preferenceItems = persistentListOf(
                Preference.PreferenceItem.SwitchPreference(
                    preference = fullScreen,
                    title = stringResource(AYMR.strings.pref_player_fullscreen),
                    enabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = playerPreferences.dexFullscreen(),
                    title = stringResource(TLMR.strings.pref_player_dex_fullscreen),
                    subtitle = stringResource(TLMR.strings.pref_player_dex_fullscreen_summary),
                    enabled = supportsSamsungDex,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = hideControls,
                    title = stringResource(AYMR.strings.pref_player_hide_controls),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = displayVol,
                    title = stringResource(AYMR.strings.pref_controls_display_volume_percentage),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = showSystemBar,
                    title = stringResource(AYMR.strings.pref_show_system_bar),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = reduceMotion,
                    title = stringResource(AYMR.strings.pref_reduce_motion),
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = hideTime,
                    entries = listOf(500, 1000, 1500, 2000, 2500, 3000, 3500, 4000, 4500, 5000).associateWith {
                        stringResource(AYMR.strings.pref_player_time_to_disappear_summary, it)
                    }.toPersistentMap(),
                    title = stringResource(AYMR.strings.pref_player_time_to_disappear),
                ),
                Preference.PreferenceItem.SliderPreference(
                    value = panelOpacity,
                    valueRange = 0..100,
                    title = stringResource(AYMR.strings.pref_panel_opacity),
                    subtitle = numberFormat.format(panelOpacity / 100f),
                    onValueChanged = {
                        panelOpacityPref.set(it)
                        true
                    },
                ),
            ),
        )
    }

    @Composable
    private fun getIntroSkipGroup(playerPreferences: PlayerPreferences): Preference.PreferenceGroup {
        val openingSkipMode = playerPreferences.openingSkipMode()
        val endingSkipMode = playerPreferences.endingSkipMode()
        val openingMode by openingSkipMode.collectAsState()
        val endingMode by endingSkipMode.collectAsState()
        val isIntroSkipEnabled = openingMode != ChapterSkipMode.Off || endingMode != ChapterSkipMode.Off
        val usesCountdown = openingMode == ChapterSkipMode.Countdown ||
            endingMode == ChapterSkipMode.Countdown ||
            endingMode == ChapterSkipMode.PlayNext

        val waitingTimeAniSkip = playerPreferences.waitingTimeIntroSkip()

        // AniSkip
        val enableAniSkip = playerPreferences.aniSkipEnabled()
        val disableAniSkipChapters = playerPreferences.disableAniSkipOnChapters()
        val isAniSkipEnabled by enableAniSkip.collectAsState()

        return Preference.PreferenceGroup(
            title = stringResource(AYMR.strings.pref_category_intro_skip),
            preferenceItems = persistentListOf(
                Preference.PreferenceItem.ListPreference(
                    preference = openingSkipMode,
                    entries = ChapterSkipMode.OpeningModes.associateWith {
                        stringResource(it.titleRes)
                    }.toPersistentMap(),
                    title = stringResource(TLMR.strings.pref_opening_skip_mode),
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = endingSkipMode,
                    entries = ChapterSkipMode.EndingModes.associateWith {
                        stringResource(it.titleRes)
                    }.toPersistentMap(),
                    title = stringResource(TLMR.strings.pref_ending_skip_mode),
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = waitingTimeAniSkip,
                    entries = persistentMapOf(
                        5 to stringResource(AYMR.strings.pref_waiting_time_aniskip_5),
                        6 to stringResource(AYMR.strings.pref_waiting_time_aniskip_6),
                        7 to stringResource(AYMR.strings.pref_waiting_time_aniskip_7),
                        8 to stringResource(AYMR.strings.pref_waiting_time_aniskip_8),
                        9 to stringResource(AYMR.strings.pref_waiting_time_aniskip_9),
                        10 to stringResource(AYMR.strings.pref_waiting_time_aniskip_10),
                    ),
                    title = stringResource(TLMR.strings.pref_chapter_skip_countdown_time),
                    enabled = usesCountdown,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = enableAniSkip,
                    title = stringResource(AYMR.strings.pref_enable_aniskip),
                    enabled = isIntroSkipEnabled,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = disableAniSkipChapters,
                    title = stringResource(AYMR.strings.pref_disable_aniskip_chapter),
                    enabled = isIntroSkipEnabled && isAniSkipEnabled,
                ),
                Preference.PreferenceItem.InfoPreference(
                    title = stringResource(AYMR.strings.pref_category_player_aniskip_info),
                    enabled = isIntroSkipEnabled,
                ),
            ),
        )
    }

    @Composable
    private fun getPipGroup(playerPreferences: PlayerPreferences): Preference.PreferenceGroup {
        val enablePip = playerPreferences.enablePip()
        val pipEpisodeToasts = playerPreferences.pipEpisodeToasts()
        val pipOnExit = playerPreferences.pipOnExit()
        val pipReplaceWithPrevious = playerPreferences.pipReplaceWithPrevious()

        val isPipEnabled by enablePip.collectAsState()

        return Preference.PreferenceGroup(
            title = stringResource(AYMR.strings.pref_category_pip),
            preferenceItems = persistentListOf(
                Preference.PreferenceItem.SwitchPreference(
                    preference = enablePip,
                    title = stringResource(AYMR.strings.pref_enable_pip),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = pipEpisodeToasts,
                    title = stringResource(AYMR.strings.pref_pip_episode_toasts),
                    enabled = isPipEnabled,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = pipOnExit,
                    title = stringResource(AYMR.strings.pref_pip_on_exit),
                    enabled = isPipEnabled,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = pipReplaceWithPrevious,
                    title = stringResource(AYMR.strings.pref_pip_replace_with_previous),
                    enabled = isPipEnabled,
                ),
            ),
        )
    }

    // habilita o desabilita el uso de cast que habilitarlo o deshabilitarlo sea con switch
    @Composable
    private fun getCastGroup(playerPreferences: PlayerPreferences): Preference.PreferenceGroup {
        val context = LocalContext.current
        val enableCast = playerPreferences.enableCast()
        val castEnabled by enableCast.collectAsState()
        val dlnaEnabled by playerPreferences.enableDlnaCast().collectAsState()
        return Preference.PreferenceGroup(
            title = stringResource(TLMR.strings.pref_category_cast),
            preferenceItems = persistentListOf(
                Preference.PreferenceItem.SwitchPreference(
                    preference = enableCast,
                    title = stringResource(TLMR.strings.pref_enable_cast),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = playerPreferences.enableDlnaCast(),
                    title = stringResource(TLMR.strings.pref_enable_dlna_cast),
                    subtitle = stringResource(TLMR.strings.pref_enable_dlna_cast_summary),
                    enabled = castEnabled,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = playerPreferences.dlnaAutoplayNext(),
                    title = stringResource(TLMR.strings.pref_dlna_autoplay_next),
                    subtitle = stringResource(TLMR.strings.pref_dlna_autoplay_next_summary),
                    enabled = castEnabled && dlnaEnabled,
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = playerPreferences.castControls(),
                    entries = persistentMapOf(
                        CastControls.MINI_PLAYER to stringResource(TLMR.strings.cast_controls_mini_player),
                        CastControls.BUBBLE to stringResource(TLMR.strings.cast_controls_bubble),
                    ),
                    title = stringResource(TLMR.strings.pref_cast_controls),
                    enabled = castEnabled,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = playerPreferences.castTappedEpisodes(),
                    title = stringResource(TLMR.strings.pref_cast_tapped_episodes),
                    subtitle = stringResource(TLMR.strings.pref_cast_tapped_episodes_summary),
                    enabled = castEnabled,
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = playerPreferences.castSendMode(),
                    entries = persistentMapOf(
                        CastSendMode.ASK to stringResource(TLMR.strings.cast_send_mode_ask),
                        CastSendMode.PLAY_NOW to stringResource(TLMR.strings.cast_send_play_now),
                        CastSendMode.ADD_TO_QUEUE to stringResource(TLMR.strings.cast_send_add_to_queue),
                    ),
                    title = stringResource(TLMR.strings.pref_cast_send_mode),
                    enabled = castEnabled,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = playerPreferences.castSkipAv1Videos(),
                    title = stringResource(TLMR.strings.pref_cast_skip_av1_videos),
                    subtitle = stringResource(TLMR.strings.pref_cast_skip_av1_videos_summary),
                    enabled = castEnabled,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = playerPreferences.castQueueAutoplay(),
                    title = stringResource(TLMR.strings.pref_cast_queue_autoplay),
                    subtitle = stringResource(TLMR.strings.pref_cast_queue_autoplay_summary),
                    enabled = castEnabled,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = playerPreferences.castRetryOtherServer(),
                    title = stringResource(TLMR.strings.pref_cast_retry_other_server),
                    subtitle = stringResource(TLMR.strings.pref_cast_retry_other_server_summary),
                    enabled = castEnabled,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = playerPreferences.castContinueSameEpisode(),
                    title = stringResource(TLMR.strings.pref_cast_continue_same_episode),
                    subtitle = stringResource(TLMR.strings.pref_cast_continue_same_episode_summary),
                    enabled = castEnabled,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = playerPreferences.castKeepQueueOnDrop(),
                    title = stringResource(TLMR.strings.pref_cast_keep_queue_on_drop),
                    subtitle = stringResource(TLMR.strings.pref_cast_keep_queue_on_drop_summary),
                    enabled = castEnabled,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = playerPreferences.googleCastCustomPicker(),
                    title = stringResource(TLMR.strings.pref_google_cast_custom_picker),
                    subtitle = stringResource(TLMR.strings.pref_google_cast_custom_picker_summary),
                    enabled = castEnabled,
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = playerPreferences.castRememberSpeed(),
                    title = stringResource(TLMR.strings.pref_cast_remember_speed),
                    subtitle = stringResource(TLMR.strings.pref_cast_remember_speed_summary),
                    enabled = castEnabled,
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = playerPreferences.castBackend(),
                    entries = persistentMapOf(
                        CastBackend.AUTO to stringResource(TLMR.strings.cast_backend_auto),
                        CastBackend.GOOGLE_CAST to stringResource(TLMR.strings.cast_backend_google),
                        CastBackend.DIRECT to stringResource(TLMR.strings.cast_backend_direct),
                    ),
                    title = stringResource(TLMR.strings.pref_cast_backend),
                    subtitle = "%s\n" + stringResource(TLMR.strings.pref_cast_backend_summary),
                    enabled = castEnabled,
                    dialogMessage = stringResource(TLMR.strings.pref_cast_backend_switch_notice),
                    onValueChanged = {
                        disconnectCast(context)
                        true
                    },
                ),
            ),
        )
    }

    @Composable
    private fun getExternalPlayerGroup(
        playerPreferences: PlayerPreferences,
        basePreferences: BasePreferences,
    ): Preference.PreferenceGroup {
        val alwaysUseExternalPlayer = playerPreferences.alwaysUseExternalPlayer()
        val alwaysPlayOnCast = playerPreferences.alwaysPlayOnCast()
        val castEnabled by playerPreferences.enableCast().collectAsState()
        val externalPlayerPreference = playerPreferences.externalPlayerPreference()

        val pm = basePreferences.context.packageManager
        val installedPackages = pm.getInstalledPackages(0)
        val supportedPlayers = installedPackages.filter { it.packageName in externalPlayers }

        val packageNames = supportedPlayers.map { it.packageName }
        val packageNamesReadable = supportedPlayers
            .map { pm.getApplicationLabel(it.applicationInfo!!).toString() }

        val packageNamesMap: Map<String, String> =
            packageNames.zip(packageNamesReadable)
                .toMap()

        return Preference.PreferenceGroup(
            title = stringResource(AYMR.strings.pref_category_external_player),
            preferenceItems = persistentListOf(
                Preference.PreferenceItem.SwitchPreference(
                    preference = alwaysUseExternalPlayer,
                    title = stringResource(AYMR.strings.pref_always_use_external_player),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = alwaysPlayOnCast,
                    title = stringResource(TLMR.strings.pref_always_play_on_cast),
                    subtitle = stringResource(TLMR.strings.pref_always_play_on_cast_summary),
                    enabled = castEnabled,
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = externalPlayerPreference,
                    entries = (mapOf("" to "None") + packageNamesMap).toPersistentMap(),
                    title = stringResource(AYMR.strings.pref_external_player_preference),
                ),
            ),
        )
    }

    @Composable
    private fun geCastServerGroup(
        context: Context,
        localHttpServerHolder: LocalHttpServerHolder,
    ): Preference.PreferenceGroup {
        val running by LocalHttpServerService.running.collectAsState()
        val port by localHttpServerHolder.port().collectAsState()
        return Preference.PreferenceGroup(
            title = stringResource(TLMR.strings.pref_category_castserver),
            preferenceItems = persistentListOf(
                Preference.PreferenceItem.TextPreference(
                    title = stringResource(TLMR.strings.pref_cast_server_status),
                    subtitle = if (running) {
                        stringResource(TLMR.strings.pref_cast_server_running, port)
                    } else {
                        stringResource(TLMR.strings.pref_cast_server_stopped)
                    },
                    onClick = {
                        if (running) LocalHttpServerService.stop(context) else LocalHttpServerService.start(context)
                    },
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = localHttpServerHolder.autoStop(),
                    title = stringResource(TLMR.strings.pref_cast_server_auto_stop),
                    subtitle = stringResource(TLMR.strings.pref_cast_server_auto_stop_summary),
                ),
                Preference.PreferenceItem.EditTextPreference(
                    preference = localHttpServerHolder.port(),
                    title = stringResource(TLMR.strings.pref_cast_server_port),
                    onValueChanged = {
                        try {
                            Integer.parseInt(it)
                            LocalHttpServerService.stop(context)
                            true
                        } catch (e: Exception) {
                            false
                        }
                    },
                ),
            ),
        )
    }
}

val externalPlayers = listOf(
    MPV_PLAYER,
    MX_PLAYER,
    MX_PLAYER_FREE,
    MX_PLAYER_PRO,
    VLC_PLAYER,
    MPV_KT,
    MPV_KT_PREVIEW,
    MPV_RX,
    MPV_RX_PLAY_STORE,
    MPV_REMOTE,
    JUST_PLAYER,
    NEXT_PLAYER,
    X_PLAYER,
    WEB_VIDEO_CASTER,
    AMNIS,
)

private val VIDEO_CACHE_SIZES_MB = listOf(0, 256, 512, 1024, 2048, 4096)
private val PLAYER_BUFFER_SIZES_MB = listOf(0, 32, 64, 128, 256)
