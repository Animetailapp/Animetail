package eu.kanade.presentation.more.settings.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.core.ReaderBackground
import com.animetail.desktop.core.ReaderMode
import com.animetail.desktop.core.ReaderScaleType
import com.animetail.desktop.core.TappingInvertMode
import com.animetail.desktop.i18n.pluralRes
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.more.settings.Preference
import eu.kanade.presentation.more.settings.PreferenceScreen
import eu.kanade.presentation.more.settings.screen.player.rememberSwitchPref
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

/**
 * 1:1 Android `SettingsReaderScreen` on `PreferenceScreen`.
 * Mobile-only items intentionally omitted on desktop:
 * - `pref_load_ahead_only_over_wifi` (no cellular/Wi-Fi metering on desktop)
 * - `pref_rotation_type` (desktop window does not rotate)
 * - `pref_cutout_short` (no display cutout on desktop)
 * - `pref_read_with_volume_keys` / `pref_read_with_volume_keys_inverted` (no hardware volume rocker)
 */
@Composable
internal fun ReaderSettingsPane(
    appState: DesktopAppState,
    settings: AppSettings,
    highlightedKey: String?,
) {
    val percentFormat = remember { NumberFormat.getPercentInstance() }
    val tapZoneEntries = mapOf(
        "L_SHAPED" to stringRes("l_nav", "L-shaped"),
        "KINDLISH" to stringRes("kindlish_nav", "Kindlish"),
        "EDGE" to stringRes("edge_nav", "Edge"),
        "RIGHT_AND_LEFT" to stringRes("right_and_left_nav", "Right & Left"),
        "DISABLED" to stringRes("disabled_nav", "Disabled"),
    )
    val tapInvertEntries = TappingInvertMode.entries.associateWith { it.localizedLabel() }
    val readerModeEntries = ReaderMode.entries.associateWith { it.localizedLabel() }
    val readerModeNameEntries = ReaderMode.entries.associate { it.name to it.localizedLabel() }
    val scaleTypeEntries = ReaderScaleType.entries.associateWith { it.localizedLabel() }
    val bgEntries = ReaderBackground.entries.associateWith { it.localizedLabel() }
    val animSpeedEntries = mapOf(
        0 to stringRes("double_tap_anim_speed_0", "No animation"),
        1 to stringRes("double_tap_anim_speed_normal", "Normal"),
        2 to stringRes("double_tap_anim_speed_fast", "Fast"),
    )
    val zoomStartEntries = mapOf(
        "AUTO" to stringRes("zoom_start_automatic", "Automatic"),
        "LEFT" to stringRes("zoom_start_left", "Left"),
        "RIGHT" to stringRes("zoom_start_right", "Right"),
        "CENTER" to stringRes("zoom_start_center", "Center"),
    )
    val flashColorEntries = mapOf(
        "BLACK" to stringRes("pref_flash_style_black", "Black"),
        "WHITE" to stringRes("pref_flash_style_white", "White"),
        "WHITE_BLACK" to stringRes("pref_flash_style_white_black", "White and Black"),
    )
    val hideThresholdEntries = mapOf(
        "HIGHEST" to stringRes("pref_highest", "Highest"),
        "HIGH" to stringRes("pref_high", "High"),
        "LOW" to stringRes("pref_low", "Low"),
        "LOWEST" to stringRes("pref_lowest", "Lowest"),
    )
    val bottomButtonEntries = mapOf(
        "vc" to stringRes("action_view_chapters", "View chapters"),
        "wb" to stringRes("action_open_in_web_view", "Open in WebView"),
        "sh" to stringRes("action_share", "Share"),
        "rm" to stringRes("viewer", "Reading mode"),
        "rot" to stringRes("rotation_type", "Rotation"),
        "cro" to stringRes("pref_crop_borders", "Crop borders"),
        "pl" to stringRes("page_layout", "Page layout"),
    )
    val pageLayoutEntries = mapOf(
        "SINGLE_PAGE" to stringRes("single_page", "Single page"),
        "DOUBLE_PAGES" to stringRes("double_pages", "Double pages"),
        "AUTOMATIC" to stringRes("automatic_orientation", "Automatic"),
    )
    val centerMarginEntries = mapOf(
        "NONE" to stringRes("center_margin_none", "None"),
        "DOUBLE" to stringRes("center_margin_double_page", "Double page"),
        "WIDE" to stringRes("center_margin_wide_page", "Wide page"),
        "BOTH" to stringRes("center_margin_double_and_wide_page", "Double and wide page"),
    )

    val flashEnabled = settings.readerFlashOnPageChange
    val flashDurationSteps = (settings.readerFlashDurationMillis / 100).coerceIn(1, 15)
    val flashInterval = settings.readerFlashPageInterval.coerceIn(1, 10)
    val preloadAmount = settings.readerPagePreloadAmount.coerceIn(4, 20)
    val pagedNavEnabled = settings.readerTapZoneMode != "DISABLED"
    val webtoonNavEnabled = settings.readerWebtoonTapZoneMode != "DISABLED"
    val verticalNavEnabled = settings.readerVerticalNavigatorModes.isNotEmpty()
    val verticalNavHeight = settings.readerVerticalNavigatorHeight.coerceIn(65, 100)

    val items = listOf(
        // Top-level items (exact Android order)
        Preference.PreferenceItem.ListPreference(
            value = settings.readerMode,
            entries = readerModeEntries,
            title = stringRes("pref_viewer_type", "Default reading mode"),
            onValueChanged = { mode ->
                appState.settingsStore.update { it.copy(readerExtra = it.readerExtra.copy(readerMode = mode)) }
                true
            },
        ),
        rememberSwitchPref(
            key = "pref_detect_webtoons",
            checked = settings.readerDetectWebtoons,
            title = stringRes("pref_detect_webtoons", "Detect webtoons automatically"),
            subtitle = stringRes(
                "pref_detect_webtoons_summary",
                "Open series tagged as webtoon, manhwa or manhua, or with very tall pages, in long strip without gaps. A reading mode set on a series always wins.",
            ),
            onSet = { v ->
                appState.settingsStore.update { it.copy(readerExtra = it.readerExtra.copy(readerDetectWebtoons = v)) }
            },
        ),
        rememberSwitchPref(
            key = "pref_show_auto_scroll_bar",
            checked = settings.readerShowAutoScrollBar,
            title = stringRes("pref_show_auto_scroll_bar", "Show auto-scroll bar"),
            subtitle = stringRes(
                "pref_show_auto_scroll_bar_summary",
                "Show the auto-scroll speed slider bar in the reader",
            ),
            onSet = { v ->
                appState.settingsStore.update {
                    it.copy(readerExtra = it.readerExtra.copy(readerShowAutoScrollBar = v))
                }
            },
        ),
        Preference.PreferenceItem.ListPreference(
            value = settings.readerDoubleTapAnimSpeed,
            entries = animSpeedEntries,
            title = stringRes("pref_double_tap_anim_speed", "Double tap animation speed"),
            onValueChanged = { v ->
                appState.settingsStore.update {
                    it.copy(readerExtra = it.readerExtra.copy(readerDoubleTapAnimSpeed = v))
                }
                true
            },
        ),
        rememberSwitchPref(
            key = "pref_show_reading_mode",
            checked = settings.readerShowReadingMode,
            title = stringRes("pref_show_reading_mode", "Show reading mode"),
            subtitle = stringRes(
                "pref_show_reading_mode_summary",
                "Briefly show current mode when reader is opened",
            ),
            onSet = { v ->
                appState.settingsStore.update { it.copy(readerExtra = it.readerExtra.copy(readerShowReadingMode = v)) }
            },
        ),
        rememberSwitchPref(
            key = "pref_show_navigation_mode",
            checked = settings.readerShowNavigationOverlayOnStart,
            title = stringRes("pref_show_navigation_mode", "Show tap zones overlay"),
            subtitle = stringRes(
                "pref_show_navigation_mode_summary",
                "Briefly show when reader is opened",
            ),
            onSet = { v ->
                appState.settingsStore.update {
                    it.copy(readerExtra = it.readerExtra.copy(readerShowNavigationOverlayOnStart = v))
                }
            },
        ),
        rememberSwitchPref(
            key = "pref_page_transitions",
            checked = settings.readerAnimateTransitions,
            title = stringRes("pref_page_transitions", "Animate page transitions"),
            onSet = { v -> appState.settingsStore.update { it.copy(readerAnimateTransitions = v) } },
        ),
        rememberSwitchPref(
            key = "pref_flash_page_top",
            checked = flashEnabled,
            title = stringRes("pref_flash_page", "Flash on page change"),
            subtitle = stringRes("pref_flash_page_summ", "Reduces ghosting on e-ink displays"),
            onSet = { v ->
                appState.settingsStore.update {
                    it.copy(readerExtra = it.readerExtra.copy(readerFlashOnPageChange = v))
                }
            },
        ),
        // Group 1: Display
        Preference.PreferenceGroup(
            title = stringRes("pref_category_display", "Display"),
            preferenceItems = listOf(
                Preference.PreferenceItem.ListPreference(
                    value = settings.readerBackground,
                    entries = bgEntries,
                    title = stringRes("pref_reader_theme", "Background color"),
                    onValueChanged = { bg ->
                        appState.settingsStore.update { it.copy(readerBackground = bg) }
                        true
                    },
                ),
                rememberSwitchPref(
                    key = "pref_fullscreen",
                    checked = settings.readerFullscreen,
                    title = stringRes("pref_fullscreen", "Fullscreen"),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(readerExtra = it.readerExtra.copy(readerFullscreen = v))
                        }
                    },
                ),
                rememberSwitchPref(
                    key = "pref_keep_screen_on",
                    checked = settings.readerKeepScreenOn,
                    title = stringRes("pref_keep_screen_on", "Keep screen on"),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(readerExtra = it.readerExtra.copy(readerKeepScreenOn = v))
                        }
                    },
                ),
                rememberSwitchPref(
                    key = "pref_show_page_number",
                    checked = settings.readerShowPageNumber,
                    title = stringRes("pref_show_page_number", "Show page number"),
                    onSet = { v -> appState.settingsStore.update { it.copy(readerShowPageNumber = v) } },
                ),
            ),
        ),
        // Group 2: E-Ink
        Preference.PreferenceGroup(
            title = "E-Ink",
            preferenceItems = listOf(
                rememberSwitchPref(
                    key = "pref_flash_page",
                    checked = flashEnabled,
                    title = stringRes("pref_flash_page", "Flash on page change"),
                    subtitle = stringRes("pref_flash_page_summ", "Reduces ghosting on e-ink displays"),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(readerExtra = it.readerExtra.copy(readerFlashOnPageChange = v))
                        }
                    },
                ),
                Preference.PreferenceItem.SliderPreference(
                    value = flashDurationSteps,
                    valueRange = 1..15,
                    steps = 13,
                    title = stringRes("pref_flash_duration", "Flash duration"),
                    subtitle = stringRes(
                        "pref_flash_duration_summary",
                        "%1\$s ms",
                        flashDurationSteps * 100,
                    ),
                    enabled = flashEnabled,
                    onValueChanged = { v ->
                        appState.settingsStore.update {
                            it.copy(readerExtra = it.readerExtra.copy(readerFlashDurationMillis = v * 100))
                        }
                        true
                    },
                ),
                Preference.PreferenceItem.SliderPreference(
                    value = flashInterval,
                    valueRange = 1..10,
                    steps = 8,
                    title = stringRes("pref_flash_page_interval", "Flash every"),
                    subtitle = pluralRes("pref_pages", flashInterval, flashInterval),
                    enabled = flashEnabled,
                    onValueChanged = { v ->
                        appState.settingsStore.update {
                            it.copy(readerExtra = it.readerExtra.copy(readerFlashPageInterval = v))
                        }
                        true
                    },
                ),
                Preference.PreferenceItem.ListPreference(
                    value = settings.readerFlashColor,
                    entries = flashColorEntries,
                    title = stringRes("pref_flash_with", "Flash with"),
                    enabled = flashEnabled,
                    onValueChanged = { v ->
                        appState.settingsStore.update {
                            it.copy(readerExtra = it.readerExtra.copy(readerFlashColor = v))
                        }
                        true
                    },
                ),
            ),
        ),
        // Group 3: Reading (single preload slider — fixes Android's duplicate copy)
        Preference.PreferenceGroup(
            title = stringRes("pref_category_reading", "Reading"),
            preferenceItems = listOf(
                rememberSwitchPref(
                    key = "pref_skip_read_chapters",
                    checked = settings.readerSkipReadChapters,
                    title = stringRes("pref_skip_read_chapters", "Skip read chapters"),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(readerExtra = it.readerExtra.copy(readerSkipReadChapters = v))
                        }
                    },
                ),
                rememberSwitchPref(
                    key = "pref_skip_filtered_chapters",
                    checked = settings.readerSkipFilteredChapters,
                    title = stringRes("pref_skip_filtered_chapters", "Skip filtered chapters"),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(readerExtra = it.readerExtra.copy(readerSkipFilteredChapters = v))
                        }
                    },
                ),
                rememberSwitchPref(
                    key = "pref_skip_dupe_chapters",
                    checked = settings.readerSkipDupeChapters,
                    title = stringRes("pref_skip_dupe_chapters", "Skip duplicate chapters"),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(readerExtra = it.readerExtra.copy(readerSkipDupeChapters = v))
                        }
                    },
                ),
                rememberSwitchPref(
                    key = "pref_always_show_chapter_transition",
                    checked = settings.readerShowTransitions,
                    title = stringRes("pref_always_show_chapter_transition", "Always show chapter transition"),
                    onSet = { v -> appState.settingsStore.update { it.copy(readerShowTransitions = v) } },
                ),
                rememberSwitchPref(
                    key = "pref_preserve_reading_position",
                    checked = settings.readerPreserveReadingPosition,
                    title = stringRes("pref_preserve_reading_position", "Preserve reading position"),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(readerExtra = it.readerExtra.copy(readerPreserveReadingPosition = v))
                        }
                    },
                ),
                Preference.PreferenceItem.SliderPreference(
                    value = preloadAmount,
                    valueRange = 4..20,
                    steps = 15,
                    title = stringRes("pref_page_preload_amount", "Page preload amount"),
                    subtitle = "$preloadAmount",
                    onValueChanged = { v ->
                        appState.settingsStore.update {
                            it.copy(readerExtra = it.readerExtra.copy(readerPagePreloadAmount = v))
                        }
                        true
                    },
                ),
            ),
        ),
        // Group 4: Paged
        Preference.PreferenceGroup(
            title = stringRes("pager_viewer", "Paged"),
            preferenceItems = listOf(
                Preference.PreferenceItem.ListPreference(
                    value = settings.readerTapZoneMode,
                    entries = tapZoneEntries,
                    title = stringRes("pref_viewer_nav", "Tap zones"),
                    onValueChanged = { mode ->
                        appState.settingsStore.update { it.copy(readerTapZoneMode = mode) }
                        true
                    },
                ),
                Preference.PreferenceItem.ListPreference(
                    value = settings.readerTapInvertMode,
                    entries = tapInvertEntries,
                    title = stringRes("pref_read_with_tapping_inverted", "Invert tap zones"),
                    enabled = pagedNavEnabled,
                    onValueChanged = { mode ->
                        appState.settingsStore.update {
                            it.copy(
                                readerInvertTapZones = mode != TappingInvertMode.NONE,
                                readerExtra = it.readerExtra.copy(readerTapInvertMode = mode),
                            )
                        }
                        true
                    },
                ),
                Preference.PreferenceItem.ListPreference(
                    value = settings.readerScaleType,
                    entries = scaleTypeEntries,
                    title = stringRes("pref_image_scale_type", "Scale type"),
                    onValueChanged = { scale ->
                        appState.settingsStore.update {
                            it.copy(readerExtra = it.readerExtra.copy(readerScaleType = scale))
                        }
                        true
                    },
                ),
                Preference.PreferenceItem.ListPreference(
                    value = settings.readerZoomStart,
                    entries = zoomStartEntries,
                    title = stringRes("pref_zoom_start", "Zoom start position"),
                    onValueChanged = { v ->
                        appState.settingsStore.update {
                            it.copy(readerExtra = it.readerExtra.copy(readerZoomStart = v))
                        }
                        true
                    },
                ),
                rememberSwitchPref(
                    key = "pref_crop_borders",
                    checked = settings.readerCropBorders,
                    title = stringRes("pref_crop_borders", "Crop borders"),
                    onSet = { v -> appState.settingsStore.update { it.copy(readerCropBorders = v) } },
                ),
                rememberSwitchPref(
                    key = "pref_landscape_zoom",
                    checked = settings.readerLandscapeZoom,
                    title = stringRes("pref_landscape_zoom", "Zoom wide images automatically"),
                    enabled = settings.readerScaleType == ReaderScaleType.FIT_SCREEN,
                    onSet = { v -> appState.settingsStore.update { it.copy(readerLandscapeZoom = v) } },
                ),
                rememberSwitchPref(
                    key = "pref_navigate_pan",
                    checked = settings.readerNavigateToPan,
                    title = stringRes("pref_navigate_pan", "Pan wide images"),
                    enabled = pagedNavEnabled,
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(readerExtra = it.readerExtra.copy(readerNavigateToPan = v))
                        }
                    },
                ),
                rememberSwitchPref(
                    key = "pref_dual_page_split",
                    checked = settings.readerDualPageSplit,
                    title = stringRes("pref_dual_page_split", "Split wide pages"),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(
                                readerDualPageSplit = v,
                                readerExtra = it.readerExtra.copy(readerDualPageRotateToFit = false),
                            )
                        }
                    },
                ),
                rememberSwitchPref(
                    key = "pref_dual_page_invert",
                    checked = settings.readerInvertDoublePage,
                    title = stringRes("pref_dual_page_invert", "Invert double-page order"),
                    subtitle = stringRes(
                        "pref_dual_page_invert_summary",
                        "If the split wide pages don't match the reading direction",
                    ),
                    enabled = settings.readerDualPageSplit,
                    onSet = { v -> appState.settingsStore.update { it.copy(readerInvertDoublePage = v) } },
                ),
                rememberSwitchPref(
                    key = "pref_page_rotate",
                    checked = settings.readerDualPageRotateToFit,
                    title = stringRes("pref_page_rotate", "Rotate wide pages to fit"),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(
                                readerDualPageSplit = false,
                                readerExtra = it.readerExtra.copy(readerDualPageRotateToFit = v),
                            )
                        }
                    },
                ),
                rememberSwitchPref(
                    key = "pref_page_rotate_invert",
                    checked = settings.readerDualPageRotateToFitInvert,
                    title = stringRes("pref_page_rotate_invert", "Flip orientation of rotated wide pages"),
                    enabled = settings.readerDualPageRotateToFit,
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(readerExtra = it.readerExtra.copy(readerDualPageRotateToFitInvert = v))
                        }
                    },
                ),
                rememberSwitchPref(
                    key = "desktop_split_tall_images",
                    checked = settings.readerSplitTallImages,
                    title = stringRes("desktop_split_tall_images", "Split tall images"),
                    onSet = { v -> appState.settingsStore.update { it.copy(readerSplitTallImages = v) } },
                ),
            ),
        ),
        // Group 5: Webtoon
        Preference.PreferenceGroup(
            title = stringRes("webtoon_viewer", "Webtoon"),
            preferenceItems = listOf(
                Preference.PreferenceItem.ListPreference(
                    value = settings.readerWebtoonTapZoneMode,
                    entries = tapZoneEntries,
                    title = stringRes("pref_viewer_nav", "Tap zones"),
                    onValueChanged = { mode ->
                        appState.settingsStore.update {
                            it.copy(readerExtra = it.readerExtra.copy(readerWebtoonTapZoneMode = mode))
                        }
                        true
                    },
                ),
                Preference.PreferenceItem.ListPreference(
                    value = settings.readerWebtoonTapInvertMode,
                    entries = tapInvertEntries,
                    title = stringRes("pref_read_with_tapping_inverted", "Invert tap zones"),
                    enabled = webtoonNavEnabled,
                    onValueChanged = { mode ->
                        appState.settingsStore.update {
                            it.copy(readerExtra = it.readerExtra.copy(readerWebtoonTapInvertMode = mode))
                        }
                        true
                    },
                ),
                Preference.PreferenceItem.SliderPreference(
                    value = settings.readerWebtoonSidePadding,
                    valueRange = 0..25,
                    steps = 24,
                    title = stringRes("pref_webtoon_side_padding", "Webtoon side padding"),
                    subtitle = percentFormat.format(settings.readerWebtoonSidePadding / 100f),
                    onValueChanged = { v ->
                        appState.settingsStore.update { it.copy(readerWebtoonSidePadding = v) }
                        true
                    },
                ),
                Preference.PreferenceItem.ListPreference(
                    value = settings.readerHideThreshold,
                    entries = hideThresholdEntries,
                    title = stringRes("pref_hide_threshold", "Sensitivity for hiding menu on scroll"),
                    onValueChanged = { v ->
                        appState.settingsStore.update {
                            it.copy(readerExtra = it.readerExtra.copy(readerHideThreshold = v))
                        }
                        true
                    },
                ),
                rememberSwitchPref(
                    key = "pref_crop_borders_webtoon",
                    checked = settings.readerCropBordersWebtoon,
                    title = stringRes("pref_crop_borders", "Crop borders"),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(readerExtra = it.readerExtra.copy(readerCropBordersWebtoon = v))
                        }
                    },
                ),
                rememberSwitchPref(
                    key = "pref_dual_page_split_webtoon",
                    checked = settings.readerDualPageSplitWebtoon,
                    title = stringRes("pref_dual_page_split", "Split wide pages"),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(
                                readerExtra = it.readerExtra.copy(
                                    readerDualPageSplitWebtoon = v,
                                    readerDualPageRotateToFitWebtoon = false,
                                ),
                            )
                        }
                    },
                ),
                rememberSwitchPref(
                    key = "pref_dual_page_invert_webtoon",
                    checked = settings.readerDualPageInvertWebtoon,
                    title = stringRes("pref_dual_page_invert", "Invert double-page order"),
                    subtitle = stringRes(
                        "pref_dual_page_invert_summary",
                        "If the split wide pages don't match the reading direction",
                    ),
                    enabled = settings.readerDualPageSplitWebtoon,
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(readerExtra = it.readerExtra.copy(readerDualPageInvertWebtoon = v))
                        }
                    },
                ),
                rememberSwitchPref(
                    key = "pref_page_rotate_webtoon",
                    checked = settings.readerDualPageRotateToFitWebtoon,
                    title = stringRes("pref_page_rotate", "Rotate wide pages to fit"),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(
                                readerExtra = it.readerExtra.copy(
                                    readerDualPageSplitWebtoon = false,
                                    readerDualPageRotateToFitWebtoon = v,
                                ),
                            )
                        }
                    },
                ),
                rememberSwitchPref(
                    key = "pref_page_rotate_invert_webtoon",
                    checked = settings.readerDualPageRotateToFitInvertWebtoon,
                    title = stringRes("pref_page_rotate_invert", "Flip orientation of rotated wide pages"),
                    enabled = settings.readerDualPageRotateToFitWebtoon,
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(readerExtra = it.readerExtra.copy(readerDualPageRotateToFitInvertWebtoon = v))
                        }
                    },
                ),
                rememberSwitchPref(
                    key = "pref_double_tap_zoom",
                    checked = settings.readerDoubleTapZoom,
                    title = stringRes("pref_double_tap_zoom", "Double tap zoom"),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(readerExtra = it.readerExtra.copy(readerDoubleTapZoom = v))
                        }
                    },
                ),
                rememberSwitchPref(
                    key = "pref_webtoon_disable_zoom_out",
                    checked = settings.readerWebtoonDisableZoomOut,
                    title = stringRes("pref_webtoon_disable_zoom_out", "Disable zoom out"),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(readerExtra = it.readerExtra.copy(readerWebtoonDisableZoomOut = v))
                        }
                    },
                ),
            ),
        ),
        // Group 6: Navigation
        Preference.PreferenceGroup(
            title = stringRes("pref_reader_navigation", "Navigation"),
            preferenceItems = listOf(
                Preference.PreferenceItem.MultiSelectListPreference(
                    values = settings.readerVerticalNavigatorModes,
                    entries = readerModeNameEntries,
                    title = stringRes("pref_vertical_navigator", "Use vertical chapter navigator in"),
                    onValueChanged = { selected ->
                        appState.settingsStore.update {
                            it.copy(
                                readerExtra = it.readerExtra.copy(
                                    readerVerticalNavigatorModes = selected,
                                    readerVerticalNavigator = selected.isNotEmpty(),
                                ),
                            )
                        }
                        true
                    },
                ),
                rememberSwitchPref(
                    key = "pref_webtoon_vertical_navigator_on_left",
                    checked = settings.readerVerticalNavigatorOnLeft,
                    title = stringRes(
                        "pref_webtoon_vertical_navigator_on_left",
                        "Place vertical navigator on the left side",
                    ),
                    enabled = verticalNavEnabled,
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(readerExtra = it.readerExtra.copy(readerVerticalNavigatorOnLeft = v))
                        }
                    },
                ),
                Preference.PreferenceItem.SliderPreference(
                    value = verticalNavHeight,
                    valueRange = 65..100,
                    steps = 6,
                    title = stringRes("pref_vertical_navigator_height", "Vertical navigator height"),
                    subtitle = "$verticalNavHeight%",
                    enabled = verticalNavEnabled,
                    onValueChanged = { v ->
                        appState.settingsStore.update {
                            it.copy(readerExtra = it.readerExtra.copy(readerVerticalNavigatorHeight = v))
                        }
                        true
                    },
                ),
                Preference.PreferenceItem.SliderPreference(
                    value = (settings.readerAutoScrollSpeed * 10f).roundToInt().coerceIn(5, 100),
                    valueRange = 5..100,
                    steps = 0,
                    title = stringRes("desktop_auto_scroll_speed", "Auto-scroll speed"),
                    subtitle = String.format(Locale.US, "%.1fx", settings.readerAutoScrollSpeed),
                    onValueChanged = { v ->
                        appState.settingsStore.update { it.copy(readerAutoScrollSpeed = v / 10f) }
                        true
                    },
                ),
            ),
        ),
        // Group 7: Actions
        Preference.PreferenceGroup(
            title = stringRes("pref_reader_actions", "Actions"),
            preferenceItems = listOf(
                rememberSwitchPref(
                    key = "pref_read_with_long_tap",
                    checked = settings.readerReadWithLongTap,
                    title = stringRes("pref_read_with_long_tap", "Show actions on long tap"),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(readerExtra = it.readerExtra.copy(readerReadWithLongTap = v))
                        }
                    },
                ),
                rememberSwitchPref(
                    key = "pref_create_folder_per_manga",
                    checked = settings.readerCreateFolderPerManga,
                    title = stringRes("pref_create_folder_per_manga", "Save pages into separate folders"),
                    subtitle = stringRes(
                        "pref_create_folder_per_manga_summary",
                        "Creates folders according to manga title",
                    ),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(readerExtra = it.readerExtra.copy(readerCreateFolderPerManga = v))
                        }
                    },
                ),
            ),
        ),
        // Group 8: Fork (Animetail)
        Preference.PreferenceGroup(
            title = stringRes("pref_category_fork", "Animetail"),
            preferenceItems = listOf(
                Preference.PreferenceItem.MultiSelectListPreference(
                    values = settings.readerBottomButtons,
                    entries = bottomButtonEntries,
                    title = stringRes("reader_bottom_buttons", "Reader Bottom Buttons"),
                    subtitle = stringRes(
                        "reader_bottom_buttons_summary",
                        "Customize what buttons appear at the bottom of the reader",
                    ),
                    onValueChanged = { selected ->
                        appState.settingsStore.update {
                            it.copy(readerExtra = it.readerExtra.copy(readerBottomButtons = selected))
                        }
                        true
                    },
                ),
                Preference.PreferenceItem.ListPreference(
                    value = settings.readerPageLayout,
                    entries = pageLayoutEntries,
                    title = stringRes("page_layout", "Page layout"),
                    subtitle = stringRes("automatic_can_still_switch", "Automatic can still switch"),
                    onValueChanged = { v ->
                        appState.settingsStore.update {
                            it.copy(readerExtra = it.readerExtra.copy(readerPageLayout = v))
                        }
                        true
                    },
                ),
                rememberSwitchPref(
                    key = "invert_double_pages",
                    checked = settings.readerInvertDoublePages,
                    title = stringRes("invert_double_pages", "Invert double pages"),
                    enabled = settings.readerPageLayout != "SINGLE_PAGE",
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(readerExtra = it.readerExtra.copy(readerInvertDoublePages = v))
                        }
                    },
                ),
                Preference.PreferenceItem.ListPreference(
                    value = settings.readerCenterMargin,
                    entries = centerMarginEntries,
                    title = stringRes("center_margin", "Center margin"),
                    subtitle = stringRes("pref_center_margin_summary", "Add spacing between double pages"),
                    onValueChanged = { v ->
                        appState.settingsStore.update {
                            it.copy(readerExtra = it.readerExtra.copy(readerCenterMargin = v))
                        }
                        true
                    },
                ),
            ),
        ),
    )

    PreferenceScreen(items = items)
}
