package eu.kanade.domain.ui

import android.text.format.DateFormat
import com.materialkolor.PaletteStyle
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.domain.history.HistoryLayout
import eu.kanade.domain.ui.model.AppTheme
import eu.kanade.domain.ui.model.NavStyle
import eu.kanade.domain.ui.model.StartScreen
import eu.kanade.domain.ui.model.TabletUiMode
import eu.kanade.domain.ui.model.ThemeMode
import eu.kanade.domain.ui.model.TimeFormat
import eu.kanade.tachiyomi.util.system.DeviceUtil
import eu.kanade.tachiyomi.util.system.isDynamicColorAvailable
import logcat.LogPriority
import tachiyomi.core.common.preference.Preference
import tachiyomi.core.common.preference.PreferenceStore
import tachiyomi.core.common.preference.getEnum
import tachiyomi.core.common.util.system.logcat
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeFormatterBuilder
import java.time.format.FormatStyle
import java.util.Locale

@Inject
@SingleIn(AppScope::class)
class UiPreferences(
    preferenceStore: PreferenceStore,
) {

    val themeMode: Preference<ThemeMode> = preferenceStore.getEnum("pref_theme_mode_key", ThemeMode.SYSTEM)

    val appTheme: Preference<AppTheme> = preferenceStore.getEnum(
        "pref_app_theme",
        if (DeviceUtil.isDynamicColorAvailable) {
            AppTheme.MONET
        } else {
            AppTheme.DEFAULT
        },
    )

    val colorTheme: Preference<Int> = preferenceStore.getInt("pref_color_theme", 0)

    val themeDarkAmoled: Preference<Boolean> = preferenceStore.getBoolean("pref_theme_dark_amoled_key", false)
    val imagesInDescription: Preference<Boolean> = preferenceStore.getBoolean("pref_render_images_description", true)

    val relativeTime: Preference<Boolean> = preferenceStore.getBoolean("relative_time_v2", true)

    val dateFormat: Preference<String> = preferenceStore.getString("app_date_format", "")

    val timeFormat: Preference<TimeFormat> = preferenceStore.getEnum("app_time_format", TimeFormat.FOLLOW_LANGUAGE)

    val showEpisodeTimestamps: Preference<Boolean> =
        preferenceStore.getBoolean("pref_show_episode_release_timestamp", true)

    val showChapterTimestamps: Preference<Boolean> =
        preferenceStore.getBoolean("pref_show_chapter_release_timestamp", true)

    val tabletUiMode: Preference<TabletUiMode> = preferenceStore.getEnum("tablet_ui_mode", TabletUiMode.AUTOMATIC)

    val startScreen: Preference<StartScreen> = preferenceStore.getEnum("start_screen", StartScreen.HOME)

    val historyLayout: Preference<HistoryLayout> = preferenceStore.getEnum("history_layout", HistoryLayout.Detailed)

    val navStyle: Preference<NavStyle> = preferenceStore.getEnum("bottom_rail_nav_style", NavStyle.MOVE_HISTORY_TO_MORE)

    // SY -->
    val showNavUpdates: Preference<Boolean> = preferenceStore.getBoolean("pref_show_updates_button", true)
    val showNavHistory: Preference<Boolean> = preferenceStore.getBoolean("pref_show_history_button", true)
    val showHomeTab: Preference<Boolean> = preferenceStore.getBoolean("pref_show_home_tab", false)
    val bottomBarLabels: Preference<Boolean> = preferenceStore.getBoolean("pref_show_bottom_bar_labels", true)
    val hideFeedTab: Preference<Boolean> = preferenceStore.getBoolean("hide_latest_tab", false)
    val feedTabInFront: Preference<Boolean> = preferenceStore.getBoolean("latest_tab_position", false)
    val expandFilters: Preference<Boolean> = preferenceStore.getBoolean("eh_expand_filters", false)
    val useNewSourceNavigation: Preference<Boolean> = preferenceStore.getBoolean("use_new_source_navigation", true)

    val homeMediaFilter: Preference<Int> = preferenceStore.getInt("home_media_filter", 0)
    val homeAutoScrollHero: Preference<Boolean> = preferenceStore.getBoolean("home_auto_scroll_hero", true)
    val homeHeroSource: Preference<Int> = preferenceStore.getInt("home_hero_source", 0)
    val homeItemsPerSection: Preference<Int> = preferenceStore.getInt("home_items_per_section", 12)
    val homeHideCompleted: Preference<Boolean> = preferenceStore.getBoolean("home_hide_completed", false)
    val homeEnableTmdb: Preference<Boolean> = preferenceStore.getBoolean("home_enable_tmdb", true)
    val homeEnableAnilist: Preference<Boolean> = preferenceStore.getBoolean("home_enable_anilist", true)

    val homeShowFeatured: Preference<Boolean> = preferenceStore.getBoolean("home_show_featured", true)
    val homeShowContinue: Preference<Boolean> = preferenceStore.getBoolean("home_show_continue", true)
    val homeShowBecauseYouWatched: Preference<Boolean> = preferenceStore.getBoolean(
        "home_show_because_you_watched",
        true,
    )
    val homeShowRecommended: Preference<Boolean> = preferenceStore.getBoolean("home_show_recommended", true)
    val homeShowPopularAnime: Preference<Boolean> = preferenceStore.getBoolean("home_show_popular_anime", true)
    val homeShowPopularManga: Preference<Boolean> = preferenceStore.getBoolean("home_show_popular_manga", true)
    val homeShowPopularMovies: Preference<Boolean> = preferenceStore.getBoolean("home_show_popular_movies", true)
    val homeShowPopularSeries: Preference<Boolean> = preferenceStore.getBoolean("home_show_popular_series", true)

    // SY <--
    // KMK -->
    val expandRelatedAnimes: Preference<Boolean> = preferenceStore.getBoolean("expand_related_animes", true)

    val relatedAnimesInOverflow: Preference<Boolean> = preferenceStore.getBoolean("related_animes_in_overflow", false)

    val showHomeOnRelatedAnimes: Preference<Boolean> = preferenceStore.getBoolean("show_home_on_related_animes", true)

    val showCast: Preference<Boolean> = preferenceStore.getBoolean("show_cast", true)

    // KMK - Cover-based theme -->
    val customThemeStyle: Preference<PaletteStyle> =
        preferenceStore.getEnum("pref_custom_theme_style_key", PaletteStyle.Fidelity)

    val themeCoverBased: Preference<Boolean> =
        preferenceStore.getBoolean("pref_theme_cover_based_key", true)

    val themeCoverBasedStyle: Preference<PaletteStyle> =
        preferenceStore.getEnum("pref_theme_cover_based_style_key", PaletteStyle.Vibrant)

    val usePanoramaCoverMangaInfo: Preference<Boolean> =
        preferenceStore.getBoolean("use_panorama_cover_manga_info", false)

    val topAlignCover: Preference<Boolean> =
        preferenceStore.getBoolean("top_align_cover", false)
    // KMK <--

    companion object {
        fun dateFormat(format: String, locale: Locale = Locale.getDefault()): DateTimeFormatter = when (format) {
            "" -> DateTimeFormatter.ofLocalizedDate(FormatStyle.SHORT).withLocale(locale)
            else -> DateTimeFormatter.ofPattern(format, locale)
        }

        fun timeFormat(timeFormat: TimeFormat, locale: Locale, is24HourSystem: Boolean): DateTimeFormatter {
            val use24Hours = when (timeFormat) {
                TimeFormat.FOLLOW_LANGUAGE -> {
                    return DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale)
                }

                TimeFormat.FOLLOW_SYSTEM -> is24HourSystem

                TimeFormat.HOURS_24 -> true

                TimeFormat.HOURS_12 -> false
            }

            val skeleton = if (use24Hours) "Hm" else "hm"
            val pattern = DateFormat.getBestDateTimePattern(locale, skeleton)
            return try {
                DateTimeFormatter.ofPattern(pattern, locale)
            } catch (e: IllegalArgumentException) {
                val fallbackPattern = if (use24Hours) "HH:mm" else "h:mm a"
                logcat(LogPriority.ERROR, e) {
                    "Failed to apply best pattern ('$pattern'), falling back to '$fallbackPattern'"
                }
                DateTimeFormatter.ofPattern(fallbackPattern, locale)
            }
        }

        fun dateTimeFormat(
            dateFormat: String,
            timeFormat: TimeFormat,
            locale: Locale,
            is24HourSystem: Boolean,
        ): DateTimeFormatter {
            return DateTimeFormatterBuilder()
                .append(dateFormat(dateFormat, locale))
                .appendLiteral(' ')
                .append(timeFormat(timeFormat, locale, is24HourSystem))
                .toFormatter(locale)
        }
    }
}
