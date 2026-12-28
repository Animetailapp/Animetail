package eu.kanade.presentation.more.settings.screen

import androidx.compose.runtime.Composable
import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.core.ReaderBackground
import com.animetail.desktop.core.ReaderMode
import com.animetail.desktop.core.ReaderScaleType
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.more.settings.Preference
import eu.kanade.presentation.more.settings.PreferenceScreen
import eu.kanade.presentation.more.settings.screen.player.rememberSwitchPref
import java.util.Locale
import kotlin.math.roundToInt

/**
 * 1:1 Android `SettingsReaderScreen` on `PreferenceScreen`.
 */
@Composable
internal fun ReaderSettingsPane(
    appState: DesktopAppState,
    settings: AppSettings,
    highlightedKey: String?,
) {
    val tapZoneEntries = mapOf(
        "L_SHAPED" to stringRes("desktop_tap_zone_l_shaped", "L-shaped"),
        "EDGE" to stringRes("desktop_tap_zone_edge", "Edge"),
        "KINDLISH" to stringRes("desktop_tap_zone_kindlish", "Kindlish"),
        "RIGHT_AND_LEFT" to stringRes("desktop_tap_zone_right_left", "Right & Left"),
        "DISABLED" to stringRes("desktop_tap_zone_disabled", "Disabled"),
    )
    val readerModeEntries = ReaderMode.entries.associateWith { it.localizedLabel() }
    val scaleTypeEntries = ReaderScaleType.entries.associateWith { it.localizedLabel() }
    val bgEntries = ReaderBackground.entries.associateWith { it.localizedLabel() }
    val animSpeedEntries = mapOf(
        0 to stringRes("double_tap_anim_speed_0", "No animation"),
        1 to stringRes("double_tap_anim_speed_normal", "Normal"),
        2 to stringRes("double_tap_anim_speed_fast", "Fast"),
    )
    val zoomStartEntries = mapOf(
        "AUTO" to stringRes("zoom_start_automatic", "Automatic"),
        "CENTER" to stringRes("zoom_start_center", "Center"),
        "LEFT" to stringRes("zoom_start_left", "Left"),
        "RIGHT" to stringRes("zoom_start_right", "Right"),
    )
    val centerMarginEntries = mapOf(
        "NONE" to stringRes("center_margin_none", "None"),
        "DOUBLE" to stringRes("center_margin_double_page", "Double page"),
        "WIDE" to stringRes("center_margin_wide_page", "Wide page"),
        "BOTH" to stringRes("center_margin_double_and_wide_page", "Both"),
    )
    val pageLayoutEntries = mapOf(
        "SINGLE_PAGE" to stringRes("desktop_reader_ltr", "Single page"),
        "DOUBLE_PAGES" to stringRes("desktop_reader_double", "Double pages"),
        "AUTOMATIC" to stringRes("automatic_background", "Automatic"),
    )

    val items = listOf(
        Preference.PreferenceItem.ListPreference(
            value = settings.readerMode,
            entries = readerModeEntries,
            title = stringRes("pref_viewer_type", "Default reading mode"),
            onValueChanged = { mode ->
                appState.settingsStore.update { it.copy(readerExtra = it.readerExtra.copy(readerMode = mode)) }
                true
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
            key = "pref_show_page_number",
            checked = settings.readerShowPageNumber,
            title = stringRes("pref_show_page_number", "Show page number"),
            onSet = { v -> appState.settingsStore.update { it.copy(readerShowPageNumber = v) } },
        ),
        rememberSwitchPref(
            key = "pref_page_transitions",
            checked = settings.readerAnimateTransitions,
            title = stringRes("pref_page_transitions", "Animate page transitions"),
            onSet = { v -> appState.settingsStore.update { it.copy(readerAnimateTransitions = v) } },
        ),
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
                    key = "pref_always_show_chapter_transition",
                    checked = settings.readerShowTransitions,
                    title = stringRes("pref_always_show_chapter_transition", "Always show chapter transition"),
                    onSet = { v -> appState.settingsStore.update { it.copy(readerShowTransitions = v) } },
                ),
                Preference.PreferenceItem.SliderPreference(
                    value = settings.readerPagePreloadAmount,
                    valueRange = 1..10,
                    steps = 8,
                    title = stringRes("pref_page_preload_amount", "Page preload amount"),
                    subtitle = "${settings.readerPagePreloadAmount}",
                    onValueChanged = { v ->
                        appState.settingsStore.update {
                            it.copy(readerExtra = it.readerExtra.copy(readerPagePreloadAmount = v))
                        }
                        true
                    },
                ),
                rememberSwitchPref(
                    key = "pref_detect_webtoons",
                    checked = settings.readerDetectWebtoons,
                    title = stringRes("pref_detect_webtoons", "Detect webtoons automatically"),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(readerExtra = it.readerExtra.copy(readerDetectWebtoons = v))
                        }
                    },
                ),
            ),
        ),
        Preference.PreferenceGroup(
            title = stringRes("pref_custom_color_filter", "Color filter"),
            preferenceItems = listOf(
                Preference.PreferenceItem.SliderPreference(
                    value = settings.readerCustomBrightness,
                    valueRange = -75..75,
                    steps = 0,
                    title = stringRes("pref_custom_brightness", "Custom brightness"),
                    subtitle = "${settings.readerCustomBrightness}%",
                    onValueChanged = { v ->
                        appState.settingsStore.update { it.copy(readerCustomBrightness = v) }
                        true
                    },
                ),
                rememberSwitchPref(
                    key = "pref_grayscale",
                    checked = settings.readerGrayscale,
                    title = stringRes("pref_grayscale", "Grayscale"),
                    onSet = { v -> appState.settingsStore.update { it.copy(readerGrayscale = v) } },
                ),
                rememberSwitchPref(
                    key = "pref_inverted_colors",
                    checked = settings.readerInvertedColors,
                    title = stringRes("pref_inverted_colors", "Inverted colors"),
                    onSet = { v -> appState.settingsStore.update { it.copy(readerInvertedColors = v) } },
                ),
            ),
        ),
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
                    key = "pref_preserve_reading_position",
                    checked = settings.readerPreserveReadingPosition,
                    title = stringRes("pref_preserve_reading_position", "Preserve reading position"),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(readerExtra = it.readerExtra.copy(readerPreserveReadingPosition = v))
                        }
                    },
                ),
            ),
        ),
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
                rememberSwitchPref(
                    key = "pref_read_with_tapping_inverted",
                    checked = settings.readerInvertTapZones,
                    title = stringRes("pref_read_with_tapping_inverted", "Invert tap zones"),
                    onSet = { v -> appState.settingsStore.update { it.copy(readerInvertTapZones = v) } },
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
                    onSet = { v -> appState.settingsStore.update { it.copy(readerLandscapeZoom = v) } },
                ),
                rememberSwitchPref(
                    key = "pref_dual_page_split",
                    checked = settings.readerDualPageSplit,
                    title = stringRes("pref_dual_page_split", "Split wide pages"),
                    onSet = { v -> appState.settingsStore.update { it.copy(readerDualPageSplit = v) } },
                ),
                rememberSwitchPref(
                    key = "pref_dual_page_invert",
                    checked = settings.readerInvertDoublePage,
                    title = stringRes("pref_dual_page_invert", "Invert double-page order"),
                    onSet = { v -> appState.settingsStore.update { it.copy(readerInvertDoublePage = v) } },
                ),
                rememberSwitchPref(
                    key = "desktop_split_tall_images",
                    checked = settings.readerSplitTallImages,
                    title = stringRes("desktop_split_tall_images", "Split tall images"),
                    onSet = { v -> appState.settingsStore.update { it.copy(readerSplitTallImages = v) } },
                ),
            ),
        ),
        Preference.PreferenceGroup(
            title = stringRes("webtoon_viewer", "Webtoon"),
            preferenceItems = listOf(
                Preference.PreferenceItem.SliderPreference(
                    value = settings.readerWebtoonSidePadding,
                    valueRange = 0..25,
                    steps = 24,
                    title = stringRes("pref_webtoon_side_padding", "Webtoon side padding"),
                    subtitle = "${settings.readerWebtoonSidePadding}%",
                    onValueChanged = { v ->
                        appState.settingsStore.update { it.copy(readerWebtoonSidePadding = v) }
                        true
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
        Preference.PreferenceGroup(
            title = stringRes("pref_reader_navigation", "Navigation"),
            preferenceItems = listOf(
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
                rememberSwitchPref(
                    key = "pref_show_auto_scroll_bar",
                    checked = settings.readerShowAutoScrollBar,
                    title = stringRes("pref_show_auto_scroll_bar", "Show auto-scroll bar"),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(readerExtra = it.readerExtra.copy(readerShowAutoScrollBar = v))
                        }
                    },
                ),
                rememberSwitchPref(
                    key = "pref_vertical_navigator",
                    checked = settings.readerVerticalNavigator,
                    title = stringRes("pref_vertical_navigator", "Vertical chapter navigator"),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(readerExtra = it.readerExtra.copy(readerVerticalNavigator = v))
                        }
                    },
                ),
                rememberSwitchPref(
                    key = "pref_webtoon_vertical_navigator_on_left",
                    checked = settings.readerVerticalNavigatorOnLeft,
                    title = stringRes("pref_webtoon_vertical_navigator_on_left", "Vertical navigator on left"),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(readerExtra = it.readerExtra.copy(readerVerticalNavigatorOnLeft = v))
                        }
                    },
                ),
            ),
        ),
        Preference.PreferenceGroup(
            title = stringRes("pref_reader_actions", "Actions"),
            preferenceItems = listOf(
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
        Preference.PreferenceGroup(
            title = stringRes("pref_category_fork", "Animetail"),
            preferenceItems = listOf(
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
