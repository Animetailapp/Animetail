package eu.kanade.presentation.more.settings.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.core.DesktopColorTheme
import com.animetail.desktop.core.DesktopThemeMode
import com.animetail.desktop.core.ThemeStyle
import com.animetail.desktop.i18n.LocalStrings
import com.animetail.desktop.i18n.LocaleManager
import com.animetail.desktop.i18n.rememberSupportedAppLanguages
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.ui.DesktopAppState
import com.animetail.desktop.ui.theme.resolveColorScheme
import eu.kanade.presentation.more.settings.Preference
import eu.kanade.presentation.more.settings.PreferenceScreen
import eu.kanade.presentation.more.settings.screen.appearance.AppLanguagePickerDialog
import eu.kanade.presentation.more.settings.screen.appearance.CustomThemeColorPickerDialog
import eu.kanade.presentation.more.settings.screen.appearance.ThemePreviewCard
import eu.kanade.presentation.more.settings.screen.player.rememberSwitchPref

/**
 * 1:1 Android `SettingsAppearanceScreen` on `PreferenceScreen`.
 * Exact 5 Android groups: Theme → Anime info → Display → Navbar → Fork (+ Desktop window options).
 */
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
        LocaleManager.supportedDateFormats.associateWith { fmt ->
            val preview = LocaleManager.formatDatePreview(fmt, strings.locale)
            if (fmt.isEmpty()) "$defaultLabel ($preview)" else "$fmt ($preview)"
        }
    }
    val timeFormatEntries = remember(strings.languageTag) {
        val defaultLabel = strings.getOrDefault("label_default", "Default")
        mapOf(
            "" to "$defaultLabel (${LocaleManager.formatTimePreview("", strings.locale)})",
            "12h" to "12h (${LocaleManager.formatTimePreview("12h", strings.locale)})",
            "24h" to "24h (${LocaleManager.formatTimePreview("24h", strings.locale)})",
        )
    }
    val startScreenEntries = mapOf(
        "HOME" to stringRes("label_home", "Home"),
        "ANIME" to stringRes("label_anime", "Anime"),
        "MANGA" to stringRes("label_manga", "Manga"),
        "UPDATES" to stringRes("label_recent_updates", "Updates"),
        "HISTORY" to stringRes("label_recent_manga", "History"),
        "BROWSE" to stringRes("browse", "Browse"),
    )
    val styleEntries = ThemeStyle.entries.associateWith { it.localizedLabel() }
    val formattedToday = remember(settings.dateFormat, strings.languageTag) {
        LocaleManager.formatDatePreview(settings.dateFormat, strings.locale)
    }
    val langSubtitle = listOfNotNull(
        currentLangOption?.displayName,
        currentLangOption?.localizedDisplayName,
    ).joinToString(" • ").ifBlank { stringRes("label_default", "Default") }
    val customHexDisplay = String.format("#%06X", settings.customThemeColorHex and 0xFFFFFFL)
    val todayLabel = stringRes("relative_time_today", "Today")
    val customPreviewLabel = stringRes("desktop_custom_color_preview", "Live preview")

    val themeGroupItems = buildList<Preference.PreferenceItem<*>> {
        add(
            Preference.PreferenceItem.CustomPreference(
                title = stringRes("pref_app_theme", "Theme"),
                content = {
                    Column {
                        val modes = DesktopThemeMode.entries
                        SingleChoiceSegmentedButtonRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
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
                                    selected = settings.colorTheme == theme,
                                    scheme = previewScheme,
                                    onClick = { appState.settingsStore.update { it.copy(colorTheme = theme) } },
                                )
                            }
                        }
                    }
                },
            ),
        )
        if (settings.colorTheme == DesktopColorTheme.CUSTOM) {
            add(
                Preference.PreferenceItem.TextPreference(
                    title = stringRes("pref_custom_color", "Custom theme color"),
                    subtitle = "$customHexDisplay — $customPreviewLabel",
                    widget = {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(settings.customThemeColorHex.toInt()))
                                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
                        )
                    },
                    onClick = { showCustomColorPicker = true },
                ),
            )
            add(
                Preference.PreferenceItem.ListPreference(
                    value = settings.customThemeStyle,
                    entries = styleEntries,
                    title = stringRes("pref_custom_theme_style", "Custom theme style"),
                    onValueChanged = { st ->
                        appState.settingsStore.update {
                            it.copy(libraryExtra = it.libraryExtra.copy(customThemeStyle = st))
                        }
                        true
                    },
                ),
            )
        }
        add(
            rememberSwitchPref(
                key = "pref_dark_theme_pure_black",
                checked = settings.amoledDark,
                title = stringRes("pref_dark_theme_pure_black", "Pure black dark mode"),
                enabled = settings.themeMode != DesktopThemeMode.LIGHT,
                onSet = { v ->
                    appState.settingsStore.update {
                        it.copy(appExtra = it.appExtra.copy(amoledDark = v))
                    }
                },
            ),
        )
    }

    val items = listOf(
        Preference.PreferenceGroup(
            title = stringRes("pref_category_theme", "Theme"),
            preferenceItems = themeGroupItems,
        ),
        Preference.PreferenceGroup(
            title = stringRes("pref_anime_info", "Anime info"),
            preferenceItems = listOf(
                rememberSwitchPref(
                    key = "pref_theme_cover_based",
                    checked = settings.coverBasedTheme,
                    title = stringRes("pref_theme_cover_based", "Cover-based dynamic theme"),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(libraryExtra = it.libraryExtra.copy(coverBasedTheme = v))
                        }
                    },
                ),
                Preference.PreferenceItem.ListPreference(
                    value = settings.coverBasedThemeStyle,
                    entries = styleEntries,
                    title = stringRes("pref_theme_cover_based_style", "Cover-based theme style"),
                    enabled = settings.coverBasedTheme,
                    onValueChanged = { st ->
                        appState.settingsStore.update {
                            it.copy(libraryExtra = it.libraryExtra.copy(coverBasedThemeStyle = st))
                        }
                        true
                    },
                ),
                rememberSwitchPref(
                    key = "pref_panorama_cover",
                    checked = settings.panoramaCover,
                    title = stringRes("pref_panorama_cover", "Panoramic cover"),
                    subtitle = stringRes(
                        "pref_panorama_cover_summary",
                        "Show wide covers in full without cropping",
                    ),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(libraryExtra = it.libraryExtra.copy(panoramaCover = v))
                        }
                    },
                ),
                rememberSwitchPref(
                    key = "pref_top_align_cover",
                    checked = settings.topAlignCover,
                    title = stringRes("pref_top_align_cover", "Align cover to top"),
                    subtitle = stringRes(
                        "pref_top_align_cover_summary",
                        "Align the cover image to the top",
                    ),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(libraryExtra = it.libraryExtra.copy(topAlignCover = v))
                        }
                    },
                ),
            ),
        ),
        Preference.PreferenceGroup(
            title = stringRes("pref_category_display", "Display"),
            preferenceItems = listOf(
                Preference.PreferenceItem.TextPreference(
                    title = stringRes("pref_app_language", "App language"),
                    subtitle = langSubtitle,
                    onClick = { showLanguageDialog = true },
                ),
                Preference.PreferenceItem.ListPreference(
                    value = settings.startScreen,
                    entries = startScreenEntries,
                    title = stringRes("pref_start_screen", "Start screen"),
                    onValueChanged = { screen ->
                        appState.settingsStore.update { it.copy(startScreen = screen) }
                        true
                    },
                ),
                rememberSwitchPref(
                    key = "pref_show_home_tab",
                    checked = settings.showHomeTab,
                    title = stringRes("pref_show_home_tab", "Show Home tab"),
                    onSet = { v -> appState.settingsStore.update { it.copy(showHomeTab = v) } },
                ),
                Preference.PreferenceItem.ListPreference(
                    value = settings.dateFormat,
                    entries = dateFormatEntries,
                    title = stringRes("pref_date_format", "Date format"),
                    onValueChanged = { fmt ->
                        appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(dateFormat = fmt)) }
                        true
                    },
                ),
                Preference.PreferenceItem.ListPreference(
                    value = settings.timeFormat,
                    entries = timeFormatEntries,
                    title = stringRes("pref_time_format", "Time format"),
                    onValueChanged = { fmt ->
                        appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(timeFormat = fmt)) }
                        true
                    },
                ),
                rememberSwitchPref(
                    key = "pref_relative_format",
                    checked = settings.relativeTimestamps,
                    title = stringRes("pref_relative_format", "Relative timestamps"),
                    subtitle = "$todayLabel → $formattedToday",
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(appExtra = it.appExtra.copy(relativeTimestamps = v))
                        }
                    },
                ),
                rememberSwitchPref(
                    key = "pref_show_episode_timestamp",
                    checked = settings.showEpisodeTimestamps,
                    title = stringRes("pref_show_episode_timestamp", "Show episode timestamps"),
                    subtitle = stringRes(
                        "pref_show_episode_timestamp_summary",
                        "Display upload time alongside episode dates",
                    ),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(appExtra = it.appExtra.copy(showEpisodeTimestamps = v))
                        }
                    },
                ),
                rememberSwitchPref(
                    key = "pref_show_chapter_timestamp",
                    checked = settings.showChapterTimestamps,
                    title = stringRes("pref_show_chapter_timestamp", "Show chapter timestamps"),
                    subtitle = stringRes(
                        "pref_show_chapter_timestamp_summary",
                        "Display upload time alongside chapter dates",
                    ),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(appExtra = it.appExtra.copy(showChapterTimestamps = v))
                        }
                    },
                ),
                rememberSwitchPref(
                    key = "pref_display_images_description",
                    checked = settings.displayImagesInDescription,
                    title = stringRes("pref_display_images_description", "Render images in descriptions"),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(libraryExtra = it.libraryExtra.copy(displayImagesInDescription = v))
                        }
                    },
                ),
            ),
        ),
        Preference.PreferenceGroup(
            title = stringRes("pref_category_navbar", "Navigation"),
            preferenceItems = listOf(
                rememberSwitchPref(
                    key = "pref_hide_updates_button",
                    checked = settings.showUpdatesTab,
                    title = stringRes("pref_hide_updates_button", "Show updates in the nav"),
                    onSet = { v -> appState.settingsStore.update { it.copy(showUpdatesTab = v) } },
                ),
                rememberSwitchPref(
                    key = "pref_hide_history_button",
                    checked = settings.showHistoryTab,
                    title = stringRes("pref_hide_history_button", "Show history in the nav"),
                    onSet = { v -> appState.settingsStore.update { it.copy(showHistoryTab = v) } },
                ),
                rememberSwitchPref(
                    key = "pref_show_bottom_bar_labels",
                    checked = settings.showBottomBarLabels,
                    title = stringRes("pref_show_bottom_bar_labels", "Always show nav labels"),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(libraryExtra = it.libraryExtra.copy(showBottomBarLabels = v))
                        }
                    },
                ),
            ),
        ),
        Preference.PreferenceGroup(
            title = stringRes("pref_category_fork", "Animetail"),
            preferenceItems = listOf(
                rememberSwitchPref(
                    key = "pref_expand_related_animes",
                    checked = settings.expandRelatedAnimes,
                    title = stringRes("pref_expand_related_animes", "Expand related entries"),
                    subtitle = stringRes(
                        "pref_expand_related_animes_summary",
                        "Show related entries expanded by default",
                    ),
                    enabled = settings.sourceRelatedAnimes,
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(libraryExtra = it.libraryExtra.copy(expandRelatedAnimes = v))
                        }
                    },
                ),
                rememberSwitchPref(
                    key = "put_related_animes_in_overflow",
                    checked = settings.putRelatedAnimesInOverflow,
                    title = stringRes("put_related_animes_in_overflow", "Put related entries in overflow"),
                    subtitle = stringRes(
                        "put_related_animes_in_overflow_summary",
                        "Move related entries button into the overflow menu",
                    ),
                    enabled = !settings.expandRelatedAnimes,
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(libraryExtra = it.libraryExtra.copy(putRelatedAnimesInOverflow = v))
                        }
                    },
                ),
                rememberSwitchPref(
                    key = "pref_show_home_on_related_animes",
                    checked = settings.showHomeOnRelatedAnimes,
                    title = stringRes("pref_show_home_on_related_animes", "Home from related entries"),
                    subtitle = stringRes(
                        "pref_show_home_on_related_animes_summary",
                        "Allow returning home from related entry views",
                    ),
                    enabled = settings.sourceRelatedAnimes,
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(libraryExtra = it.libraryExtra.copy(showHomeOnRelatedAnimes = v))
                        }
                    },
                ),
                rememberSwitchPref(
                    key = "pref_show_cast",
                    checked = settings.showCastRow,
                    title = stringRes("pref_show_cast", "Show cast"),
                    subtitle = stringRes(
                        "pref_show_cast_summary",
                        "Display cast and voice actors on detail screens",
                    ),
                    onSet = { v ->
                        appState.settingsStore.update {
                            it.copy(libraryExtra = it.libraryExtra.copy(showCastRow = v))
                        }
                    },
                ),
            ),
        ),
        Preference.PreferenceGroup(
            title = stringRes("desktop_app_title", "Animetail Desktop"),
            preferenceItems = listOf(
                rememberSwitchPref(
                    key = "desktop_confirm_exit",
                    checked = settings.confirmExit,
                    title = stringRes("desktop_confirm_exit", "Confirm exit"),
                    subtitle = stringRes("desktop_confirm_exit_summary", "Ask before closing the app"),
                    onSet = { v -> appState.settingsStore.update { it.copy(confirmExit = v) } },
                ),
                rememberSwitchPref(
                    key = "desktop_minimize_to_tray",
                    checked = settings.minimizeToTray,
                    title = stringRes("desktop_minimize_to_tray", "Minimize to system tray"),
                    subtitle = stringRes(
                        "desktop_minimize_to_tray_summary",
                        "Keep the app running in the tray when closing the window",
                    ),
                    onSet = { v -> appState.settingsStore.update { it.copy(minimizeToTray = v) } },
                ),
                rememberSwitchPref(
                    key = "label_notifications",
                    checked = settings.desktopNotifications,
                    title = stringRes("label_notifications", "Notifications"),
                    subtitle = stringRes(
                        "onboarding_permission_notifications_description",
                        "Get notified for library updates and more.",
                    ),
                    onSet = { v -> appState.settingsStore.update { it.copy(desktopNotifications = v) } },
                ),
            ),
        ),
    )

    PreferenceScreen(items = items)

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
                    it.copy(
                        colorTheme = DesktopColorTheme.CUSTOM,
                        libraryExtra = it.libraryExtra.copy(customThemeColorHex = argb),
                    )
                }
                showCustomColorPicker = false
            },
            onDismiss = { showCustomColorPicker = false },
        )
    }
}
