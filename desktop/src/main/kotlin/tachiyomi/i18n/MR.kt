package tachiyomi.i18n

import dev.icerock.moko.resources.PluralsResource
import dev.icerock.moko.resources.ResourceContainer
import dev.icerock.moko.resources.StringResource

@Suppress("ktlint:standard:class-naming")
object MR {
    object strings : ResourceContainer<StringResource> {
        val app_name: StringResource get() = StringResource("app_name", "Animetail")
        val on: StringResource get() = StringResource("on", "On")
        val off: StringResource get() = StringResource("off", "Off")
        val selected: StringResource get() = StringResource("selected", "Selected")
        val not_selected: StringResource get() = StringResource("not_selected", "Not selected")
        val action_menu_overflow_description: StringResource get() = StringResource(
            "action_menu_overflow_description",
            "More options",
        )
        val action_bar_up_description: StringResource get() = StringResource("action_bar_up_description", "Navigate up")
        val name: StringResource get() = StringResource("name", "Name")
        val categories: StringResource get() = StringResource("categories", "Categories")
        val manga: StringResource get() = StringResource("manga", "Library entries")
        val chapters: StringResource get() = StringResource("chapters", "Chapters")
        val track: StringResource get() = StringResource("track", "Tracking")
        val delete_downloaded: StringResource get() = StringResource("delete_downloaded", "Delete downloaded")
        val history: StringResource get() = StringResource("history", "History")
        val scanlator: StringResource get() = StringResource("scanlator", "Scanlator")
        val label_home: StringResource get() = StringResource("label_home", "Home")
        val label_more: StringResource get() = StringResource("label_more", "More")
        val label_settings: StringResource get() = StringResource("label_settings", "Settings")
        val label_movies: StringResource get() = StringResource("label_movies", "Movies")
        val label_series: StringResource get() = StringResource("label_series", "Series")
        val label_anime: StringResource get() = StringResource("label_anime", "Anime")
        val label_manga: StringResource get() = StringResource("label_manga", "Manga")
        val label_all_media: StringResource get() = StringResource("label_all_media", "All")
        val label_continue_watching_reading: StringResource get() = StringResource(
            "label_continue_watching_reading",
            "Continue watching & reading",
        )
        val label_popular_this_week: StringResource get() = StringResource(
            "label_popular_this_week",
            "Popular this week",
        )
        val label_recommended_for_you: StringResource get() = StringResource(
            "label_recommended_for_you",
            "Recommended for you",
        )
        val label_popular_anime: StringResource get() = StringResource("label_popular_anime", "Popular anime")
        val label_popular_manga: StringResource get() = StringResource("label_popular_manga", "Popular manga")
        val label_popular_movies: StringResource get() = StringResource("label_popular_movies", "Popular movies")
        val label_popular_series: StringResource get() = StringResource("label_popular_series", "Popular series")
        val action_watch_now: StringResource get() = StringResource("action_watch_now", "Watch now")
        val action_read_now: StringResource get() = StringResource("action_read_now", "Read now")
        val label_featured: StringResource get() = StringResource("label_featured", "FEATURED")
        val episode_format: StringResource get() = StringResource("episode_format", "Episode %s")
        val chapter_format: StringResource get() = StringResource("chapter_format", "Chapter %s")
        val movie_format: StringResource get() = StringResource("movie_format", "Movie")
        val series_format: StringResource get() = StringResource("series_format", "Series • Ep. %s")
        val page_format: StringResource get() = StringResource("page_format", "Page %s")
        val label_notifications: StringResource get() = StringResource("label_notifications", "Notifications")
        val because_you_watched: StringResource get() = StringResource("because_you_watched", "Because you watched %s")
        val because_you_read: StringResource get() = StringResource("because_you_read", "Because you read %s")
        val customize_home_feed: StringResource get() = StringResource("customize_home_feed", "Customize Home Feed")
        val pref_show_home_tab: StringResource get() = StringResource("pref_show_home_tab", "Show Home Tab")
        val show_featured: StringResource get() = StringResource("show_featured", "Featured Carousel")
        val show_continue: StringResource get() = StringResource("show_continue", "Continue Watching & Reading")
        val show_because_you_watched: StringResource get() = StringResource(
            "show_because_you_watched",
            "Smart Recommendations (\"Because you watched…\")",
        )
        val show_recommended: StringResource get() = StringResource("show_recommended", "Recommended for You")
        val show_popular_anime: StringResource get() = StringResource("show_popular_anime", "Popular Anime")
        val show_popular_manga: StringResource get() = StringResource("show_popular_manga", "Popular Manga")
        val home_media_filter_all: StringResource get() = StringResource("home_media_filter_all", "All")
        val home_media_filter_video: StringResource get() = StringResource("home_media_filter_video", "Video Only")
        val home_media_filter_manga: StringResource get() = StringResource("home_media_filter_manga", "Manga Only")
        val auto_scroll_hero: StringResource get() = StringResource("auto_scroll_hero", "Auto-scroll Carousel")
        val hero_source_both: StringResource get() = StringResource("hero_source_both", "All Sources")
        val hero_source_library: StringResource get() = StringResource("hero_source_library", "Library Only")
        val hero_source_trackers: StringResource get() = StringResource("hero_source_trackers", "Trackers Only")
        val items_per_section: StringResource get() = StringResource("items_per_section", "Items per section")
        val items_count_format: StringResource get() = StringResource("items_count_format", "%d items")
        val hide_completed_recommended: StringResource get() = StringResource(
            "hide_completed_recommended",
            "Hide completed items in recommendations",
        )
        val content_filter_title: StringResource get() = StringResource("content_filter_title", "Content Filter")
        val home_enable_tmdb: StringResource get() = StringResource(
            "home_enable_tmdb",
            "Enable TMDB (Popular Movies & Series, Recommendations)",
        )
        val home_enable_anilist: StringResource get() = StringResource(
            "home_enable_anilist",
            "Enable AniList (Popular Anime & Manga, Recommendations)",
        )
        val additional_filters_title: StringResource get() = StringResource(
            "additional_filters_title",
            "Additional Filters",
        )
        val visible_sections_title: StringResource get() = StringResource("visible_sections_title", "Visible Sections")
        val pref_navigation_style: StringResource get() = StringResource("pref_navigation_style", "Navigation style")
        val label_download_queue: StringResource get() = StringResource("label_download_queue", "Download queue")
        val label_library: StringResource get() = StringResource("label_library", "Library")
        val label_recent_updates: StringResource get() = StringResource("label_recent_updates", "Updates")
        val label_upcoming: StringResource get() = StringResource("label_upcoming", "Upcoming")
        val label_recent_manga: StringResource get() = StringResource("label_recent_manga", "History")
        val label_sources: StringResource get() = StringResource("label_sources", "Sources")
        val label_backup: StringResource get() = StringResource("label_backup", "Backup and restore")
        val label_data_storage: StringResource get() = StringResource("label_data_storage", "Data and storage")
        val label_stats: StringResource get() = StringResource("label_stats", "Statistics")
        val label_migration: StringResource get() = StringResource("label_migration", "Migrate")
        val label_extensions: StringResource get() = StringResource("label_extensions", "Extensions")
        val label_extension_info: StringResource get() = StringResource("label_extension_info", "Extension info")
        val label_help: StringResource get() = StringResource("label_help", "Help")
        val label_support_us: StringResource get() = StringResource("label_support_us", "Support Us")
        val label_default: StringResource get() = StringResource("label_default", "Default")
        val label_warning: StringResource get() = StringResource("label_warning", "Warning")
        val label_auto: StringResource get() = StringResource("label_auto", "Auto")
        val label_started: StringResource get() = StringResource("label_started", "Started")
        val label_local: StringResource get() = StringResource("label_local", "Local")
        val label_downloaded: StringResource get() = StringResource("label_downloaded", "Downloaded")
        val unlock_app_title: StringResource get() = StringResource("unlock_app_title", "Unlock %s")
        val confirm_lock_change: StringResource get() = StringResource(
            "confirm_lock_change",
            "Authenticate to confirm change",
        )
        val action_settings: StringResource get() = StringResource("action_settings", "Settings")
        val action_menu: StringResource get() = StringResource("action_menu", "Menu")
        val action_filter: StringResource get() = StringResource("action_filter", "Filter")
        val action_filter_bookmarked: StringResource get() = StringResource("action_filter_bookmarked", "Bookmarked")
        val action_filter_tracked: StringResource get() = StringResource("action_filter_tracked", "Tracked")
        val action_filter_unread: StringResource get() = StringResource("action_filter_unread", "Unread")
        val action_filter_interval_custom: StringResource get() = StringResource(
            "action_filter_interval_custom",
            "Customized update frequency",
        )
        val action_sort_alpha: StringResource get() = StringResource("action_sort_alpha", "Alphabetically")
        val action_sort_count: StringResource get() = StringResource("action_sort_count", "Total entries")
        val action_sort_total: StringResource get() = StringResource("action_sort_total", "Total chapters")
        val action_sort_last_read: StringResource get() = StringResource("action_sort_last_read", "Last read")
        val action_sort_last_manga_update: StringResource get() = StringResource(
            "action_sort_last_manga_update",
            "Last update check",
        )
        val action_sort_unread_count: StringResource get() = StringResource("action_sort_unread_count", "Unread count")
        val action_sort_latest_chapter: StringResource get() = StringResource(
            "action_sort_latest_chapter",
            "Latest chapter",
        )
        val action_sort_chapter_fetch_date: StringResource get() = StringResource(
            "action_sort_chapter_fetch_date",
            "Chapter fetch date",
        )
        val action_sort_date_added: StringResource get() = StringResource("action_sort_date_added", "Date added")
        val action_sort_tracker_score: StringResource get() = StringResource(
            "action_sort_tracker_score",
            "Tracker score",
        )
        val action_sort_random: StringResource get() = StringResource("action_sort_random", "Random")
        val action_search: StringResource get() = StringResource("action_search", "Search")
        val action_search_hint: StringResource get() = StringResource("action_search_hint", "Search…")
        val action_search_settings: StringResource get() = StringResource("action_search_settings", "Search settings")
        val action_global_search: StringResource get() = StringResource("action_global_search", "Global search")
        val action_select_all: StringResource get() = StringResource("action_select_all", "Select all")
        val action_select_inverse: StringResource get() = StringResource("action_select_inverse", "Select inverse")
        val action_mark_as_read: StringResource get() = StringResource("action_mark_as_read", "Mark as read")
        val action_mark_as_unread: StringResource get() = StringResource("action_mark_as_unread", "Mark as unread")
        val action_mark_previous_as_read: StringResource get() = StringResource(
            "action_mark_previous_as_read",
            "Mark previous as read",
        )
        val action_download: StringResource get() = StringResource("action_download", "Download")
        val action_bookmark: StringResource get() = StringResource("action_bookmark", "Bookmark chapter")
        val action_remove_bookmark: StringResource get() = StringResource(
            "action_remove_bookmark",
            "Unbookmark chapter",
        )
        val action_delete: StringResource get() = StringResource("action_delete", "Delete")
        val action_update_library: StringResource get() = StringResource("action_update_library", "Update library")
        val action_enable_all: StringResource get() = StringResource("action_enable_all", "Enable all")
        val action_disable_all: StringResource get() = StringResource("action_disable_all", "Disable all")
        val action_edit: StringResource get() = StringResource("action_edit", "Edit")
        val action_add: StringResource get() = StringResource("action_add", "Add")
        val action_update_category: StringResource get() = StringResource("action_update_category", "Update category")
        val action_open_random_manga: StringResource get() = StringResource(
            "action_open_random_manga",
            "Open random entry",
        )
        val action_add_category: StringResource get() = StringResource("action_add_category", "Add category")
        val action_edit_categories: StringResource get() = StringResource("action_edit_categories", "Edit categories")
        val action_rename_category: StringResource get() = StringResource("action_rename_category", "Rename category")
        val action_move_category: StringResource get() = StringResource("action_move_category", "Set categories")
        val delete_category_confirmation: StringResource get() = StringResource(
            "delete_category_confirmation",
            "Do you wish to delete the category \\\"%s\\\"?",
        )
        val delete_category: StringResource get() = StringResource("delete_category", "Delete category")
        val action_edit_cover: StringResource get() = StringResource("action_edit_cover", "Edit cover")
        val action_view_chapters: StringResource get() = StringResource("action_view_chapters", "View chapters")
        val action_pause: StringResource get() = StringResource("action_pause", "Pause")
        val action_previous_chapter: StringResource get() = StringResource(
            "action_previous_chapter",
            "Previous chapter",
        )
        val action_next_chapter: StringResource get() = StringResource("action_next_chapter", "Next chapter")
        val action_retry: StringResource get() = StringResource("action_retry", "Retry")
        val action_remove: StringResource get() = StringResource("action_remove", "Remove")
        val action_remove_everything: StringResource get() = StringResource(
            "action_remove_everything",
            "Remove everything",
        )
        val action_start: StringResource get() = StringResource("action_start", "Start")
        val action_resume: StringResource get() = StringResource("action_resume", "Resume")
        val action_open_in_browser: StringResource get() = StringResource("action_open_in_browser", "Open in browser")
        val action_show_manga: StringResource get() = StringResource("action_show_manga", "Show entry")
        val action_copy_to_clipboard: StringResource get() = StringResource(
            "action_copy_to_clipboard",
            "Copy to clipboard",
        )
        val action_copy_link: StringResource get() = StringResource("action_copy_link", "Copy link")
        val action_open_in_web_view: StringResource get() = StringResource("action_open_in_web_view", "Open in WebView")
        val action_web_view: StringResource get() = StringResource("action_web_view", "WebView")
        val action_migrate: StringResource get() = StringResource("action_migrate", "Migrate")
        val action_display_mode: StringResource get() = StringResource("action_display_mode", "Display mode")
        val action_display: StringResource get() = StringResource("action_display", "Display")
        val action_display_grid: StringResource get() = StringResource("action_display_grid", "Compact grid")
        val action_display_comfortable_grid: StringResource get() = StringResource(
            "action_display_comfortable_grid",
            "Comfortable grid",
        )
        val action_display_list: StringResource get() = StringResource("action_display_list", "List")
        val action_display_cover_only_grid: StringResource get() = StringResource(
            "action_display_cover_only_grid",
            "Cover-only grid",
        )
        val action_display_download_badge: StringResource get() = StringResource(
            "action_display_download_badge",
            "Downloaded chapters",
        )
        val action_display_unread_badge: StringResource get() = StringResource(
            "action_display_unread_badge",
            "Unread chapters",
        )
        val action_display_local_badge: StringResource get() = StringResource(
            "action_display_local_badge",
            "Local source",
        )
        val action_display_language_badge: StringResource get() = StringResource(
            "action_display_language_badge",
            "Language",
        )
        val action_display_show_tabs: StringResource get() = StringResource(
            "action_display_show_tabs",
            "Show category tabs",
        )
        val action_display_show_number_of_items: StringResource get() = StringResource(
            "action_display_show_number_of_items",
            "Show number of items",
        )
        val action_display_show_continue_reading_button: StringResource get() = StringResource(
            "action_display_show_continue_reading_button",
            "Continue reading button",
        )
        val action_disable: StringResource get() = StringResource("action_disable", "Disable")
        val action_pin: StringResource get() = StringResource("action_pin", "Pin")
        val action_unpin: StringResource get() = StringResource("action_unpin", "Unpin")
        val action_apply: StringResource get() = StringResource("action_apply", "Apply")
        val action_cancel: StringResource get() = StringResource("action_cancel", "Cancel")
        val action_ok: StringResource get() = StringResource("action_ok", "OK")
        val action_cancel_all: StringResource get() = StringResource("action_cancel_all", "Cancel all")
        val cancel_all_for_series: StringResource get() = StringResource(
            "cancel_all_for_series",
            "Cancel all for this series",
        )
        val action_sort: StringResource get() = StringResource("action_sort", "Sort")
        val action_order_by_upload_date: StringResource get() = StringResource(
            "action_order_by_upload_date",
            "By upload date",
        )
        val action_order_by_chapter_number: StringResource get() = StringResource(
            "action_order_by_chapter_number",
            "By chapter number",
        )
        val action_newest: StringResource get() = StringResource("action_newest", "Newest")
        val action_oldest: StringResource get() = StringResource("action_oldest", "Oldest")
        val action_asc: StringResource get() = StringResource("action_asc", "Ascending")
        val action_desc: StringResource get() = StringResource("action_desc", "Descending")
        val action_move_to_top: StringResource get() = StringResource("action_move_to_top", "Move to top")
        val action_move_to_top_all_for_series: StringResource get() = StringResource(
            "action_move_to_top_all_for_series",
            "Move series to top",
        )
        val action_move_to_bottom: StringResource get() = StringResource("action_move_to_bottom", "Move to bottom")
        val action_move_to_bottom_all_for_series: StringResource get() = StringResource(
            "action_move_to_bottom_all_for_series",
            "Move series to bottom",
        )
        val action_notes: StringResource get() = StringResource("action_notes", "Notes")
        val action_edit_notes: StringResource get() = StringResource("action_edit_notes", "Edit notes")
        val action_install: StringResource get() = StringResource("action_install", "Install")
        val action_share: StringResource get() = StringResource("action_share", "Share")
        val action_save: StringResource get() = StringResource("action_save", "Save")
        val action_reset: StringResource get() = StringResource("action_reset", "Reset")
        val action_revert_to_default: StringResource get() = StringResource(
            "action_revert_to_default",
            "Revert to default",
        )
        val action_close: StringResource get() = StringResource("action_close", "Close")
        val action_show_errors: StringResource get() = StringResource("action_show_errors", "Tap to see details")
        val action_restore: StringResource get() = StringResource("action_restore", "Restore")
        val action_webview_back: StringResource get() = StringResource("action_webview_back", "Back")
        val action_webview_forward: StringResource get() = StringResource("action_webview_forward", "Forward")
        val action_webview_refresh: StringResource get() = StringResource("action_webview_refresh", "Refresh")
        val action_webview_close_tab: StringResource get() = StringResource("action_webview_close_tab", "Close tab")
        val action_start_downloading_now: StringResource get() = StringResource(
            "action_start_downloading_now",
            "Start downloading now",
        )
        val action_not_now: StringResource get() = StringResource("action_not_now", "Not now")
        val action_add_anyway: StringResource get() = StringResource("action_add_anyway", "Add anyway")
        val action_migrate_duplicate: StringResource get() = StringResource(
            "action_migrate_duplicate",
            "Migrate existing entry",
        )
        val loading: StringResource get() = StringResource("loading", "Loading…")
        val internal_error: StringResource get() = StringResource(
            "internal_error",
            "InternalError: Check crash logs for further information",
        )
        val app_not_available: StringResource get() = StringResource("app_not_available", "App not available")
        val pref_onboarding_guide: StringResource get() = StringResource("pref_onboarding_guide", "Onboarding guide")
        val onboarding_heading: StringResource get() = StringResource("onboarding_heading", "Welcome!")
        val onboarding_description: StringResource get() = StringResource(
            "onboarding_description",
            "Let\\'s set some things up first. You can always change these in the settings later too.",
        )
        val onboarding_action_next: StringResource get() = StringResource("onboarding_action_next", "Next")
        val onboarding_action_finish: StringResource get() = StringResource("onboarding_action_finish", "Get started")
        val onboarding_storage_info: StringResource get() = StringResource(
            "onboarding_storage_info",
            "Select a folder where %1\$s will store chapter downloads, backups, and more.\\n\\nA dedicated folder is recommended.\\n\\nSelected folder: %2\$s",
        )
        val onboarding_storage_action_select: StringResource get() = StringResource(
            "onboarding_storage_action_select",
            "Select a folder",
        )
        val onboarding_storage_help_info: StringResource get() = StringResource(
            "onboarding_storage_help_info",
            "Updating from an older version and not sure what to select? Refer to the storage guide for more information.",
        )
        val onboarding_storage_help_action: StringResource get() = StringResource(
            "onboarding_storage_help_action",
            "Storage guide",
        )
        val app_migrating_title: StringResource get() = StringResource("app_migrating_title", "Finishing the update")
        val app_migrating_summary: StringResource get() = StringResource(
            "app_migrating_summary",
            "Getting things ready after the update. This can take a few minutes, so keep the app open.",
        )
        val onboarding_permission_install_apps: StringResource get() = StringResource(
            "onboarding_permission_install_apps",
            "Install apps permission",
        )
        val onboarding_permission_install_apps_description: StringResource get() = StringResource(
            "onboarding_permission_install_apps_description",
            "To install source extensions.",
        )
        val onboarding_permission_notifications: StringResource get() = StringResource(
            "onboarding_permission_notifications",
            "Notification permission",
        )
        val onboarding_permission_notifications_description: StringResource get() = StringResource(
            "onboarding_permission_notifications_description",
            "Get notified for library updates and more.",
        )
        val onboarding_permission_ignore_battery_opts: StringResource get() = StringResource(
            "onboarding_permission_ignore_battery_opts",
            "Background battery usage",
        )
        val onboarding_permission_ignore_battery_opts_description: StringResource get() = StringResource(
            "onboarding_permission_ignore_battery_opts_description",
            "Avoid interruptions to long-running library updates, downloads, and backup restores.",
        )
        val onboarding_permission_crashlytics: StringResource get() = StringResource(
            "onboarding_permission_crashlytics",
            "Send crash logs",
        )
        val onboarding_permission_crashlytics_description: StringResource get() = StringResource(
            "onboarding_permission_crashlytics_description",
            "Send anonymized crash logs to the developers.",
        )
        val onboarding_permission_analytics: StringResource get() = StringResource(
            "onboarding_permission_analytics",
            "Allow analytics",
        )
        val onboarding_permission_analytics_description: StringResource get() = StringResource(
            "onboarding_permission_analytics_description",
            "Send anonymized usage data to improve app features.",
        )
        val onboarding_permission_action_grant: StringResource get() = StringResource(
            "onboarding_permission_action_grant",
            "Grant",
        )
        val onboarding_guides_new_user: StringResource get() = StringResource(
            "onboarding_guides_new_user",
            "New to %s? We recommend checking out the getting started guide.",
        )
        val onboarding_guides_returning_user: StringResource get() = StringResource(
            "onboarding_guides_returning_user",
            "Reinstalling %s?",
        )
        val pref_category_general: StringResource get() = StringResource("pref_category_general", "General")
        val pref_category_appearance: StringResource get() = StringResource("pref_category_appearance", "Appearance")
        val pref_category_library: StringResource get() = StringResource("pref_category_library", "Library")
        val pref_category_reader: StringResource get() = StringResource("pref_category_reader", "Reader")
        val pref_category_downloads: StringResource get() = StringResource("pref_category_downloads", "Downloads")
        val pref_category_tracking: StringResource get() = StringResource("pref_category_tracking", "Tracking")
        val pref_category_advanced: StringResource get() = StringResource("pref_category_advanced", "Advanced")
        val pref_category_about: StringResource get() = StringResource("pref_category_about", "About")
        val pref_appearance_summary: StringResource get() = StringResource(
            "pref_appearance_summary",
            "Theme, date & time format",
        )
        val pref_library_summary: StringResource get() = StringResource(
            "pref_library_summary",
            "Categories, global update, chapter swipe",
        )
        val pref_reader_summary: StringResource get() = StringResource(
            "pref_reader_summary",
            "Reading mode, display, navigation",
        )
        val pref_downloads_summary: StringResource get() = StringResource(
            "pref_downloads_summary",
            "Automatic download, download ahead",
        )
        val pref_tracking_summary: StringResource get() = StringResource(
            "pref_tracking_summary",
            "One-way progress sync, enhanced sync",
        )
        val pref_browse_summary: StringResource get() = StringResource(
            "pref_browse_summary",
            "Sources, extensions, global search",
        )
        val pref_backup_summary: StringResource get() = StringResource(
            "pref_backup_summary",
            "Manual & automatic backups, storage space",
        )
        val pref_security_summary: StringResource get() = StringResource(
            "pref_security_summary",
            "App lock, secure screen",
        )
        val pref_advanced_summary: StringResource get() = StringResource(
            "pref_advanced_summary",
            "Dump crash logs, battery optimizations",
        )
        val pref_category_theme: StringResource get() = StringResource("pref_category_theme", "Theme")
        val pref_app_theme: StringResource get() = StringResource("pref_app_theme", "App theme")
        val theme_system: StringResource get() = StringResource("theme_system", "System")
        val theme_light: StringResource get() = StringResource("theme_light", "Light")
        val theme_dark: StringResource get() = StringResource("theme_dark", "Dark")
        val theme_monet: StringResource get() = StringResource("theme_monet", "Dynamic")
        val theme_catppuccin: StringResource get() = StringResource("theme_catppuccin", "Catppuccin")
        val theme_tokyonight: StringResource get() = StringResource("theme_tokyonight", "Tokyo Night")
        val theme_greenapple: StringResource get() = StringResource("theme_greenapple", "Green Apple")
        val theme_lavender: StringResource get() = StringResource("theme_lavender", "Lavender")
        val theme_midnightdusk: StringResource get() = StringResource("theme_midnightdusk", "Midnight Dusk")
        val theme_monochrome: StringResource get() = StringResource("theme_monochrome", "Monochrome")
        val theme_nord: StringResource get() = StringResource("theme_nord", "Nord")
        val theme_strawberrydaiquiri: StringResource get() = StringResource(
            "theme_strawberrydaiquiri",
            "Strawberry Daiquiri",
        )
        val theme_tako: StringResource get() = StringResource("theme_tako", "Tako")
        val theme_tealturquoise: StringResource get() = StringResource("theme_tealturquoise", "Teal & Turquoise")
        val theme_yinyang: StringResource get() = StringResource("theme_yinyang", "Yin & Yang")
        val theme_yotsuba: StringResource get() = StringResource("theme_yotsuba", "Yotsuba")
        val theme_tidalwave: StringResource get() = StringResource("theme_tidalwave", "Tidal Wave")
        val pref_dark_theme_pure_black: StringResource get() = StringResource(
            "pref_dark_theme_pure_black",
            "Pure black dark mode",
        )
        val pref_relative_format: StringResource get() = StringResource("pref_relative_format", "Relative timestamps")
        val pref_relative_format_summary: StringResource get() = StringResource(
            "pref_relative_format_summary",
            "\\\"%1\$s\\\" instead of \\\"%2\$s\\\"",
        )
        val pref_date_format: StringResource get() = StringResource("pref_date_format", "Date format")
        val pref_time_format: StringResource get() = StringResource("pref_time_format", "Time format")
        val follow_system: StringResource get() = StringResource("follow_system", "Follow system")
        val follow_language: StringResource get() = StringResource("follow_language", "Follow language")
        val time_24_hours: StringResource get() = StringResource("time_24_hours", "24-hour")
        val time_12_hours: StringResource get() = StringResource("time_12_hours", "12-hour")
        val pref_display_images_description: StringResource get() = StringResource(
            "pref_display_images_description",
            "Render images in manga descriptions",
        )
        val pref_manage_notifications: StringResource get() = StringResource(
            "pref_manage_notifications",
            "Manage notifications",
        )
        val pref_app_language: StringResource get() = StringResource("pref_app_language", "App language")
        val pref_category_security: StringResource get() = StringResource(
            "pref_category_security",
            "Security and privacy",
        )
        val pref_security: StringResource get() = StringResource("pref_security", "Security")
        val pref_firebase: StringResource get() = StringResource("pref_firebase", "Analytics and Crash logs")
        val lock_with_biometrics: StringResource get() = StringResource("lock_with_biometrics", "Require unlock")
        val lock_when_idle: StringResource get() = StringResource("lock_when_idle", "Lock when idle")
        val lock_always: StringResource get() = StringResource("lock_always", "Always")
        val lock_never: StringResource get() = StringResource("lock_never", "Never")
        val hide_notification_content: StringResource get() = StringResource(
            "hide_notification_content",
            "Hide notification content",
        )
        val secure_screen: StringResource get() = StringResource("secure_screen", "Secure screen")
        val secure_screen_summary: StringResource get() = StringResource(
            "secure_screen_summary",
            "Secure screen hides app contents when switching apps and block screenshots",
        )
        val firebase_summary: StringResource get() = StringResource(
            "firebase_summary",
            "Sending crash logs and analytics will allow us to identify and fix issues, improve performance, and make future updates more relevant to your needs",
        )
        val pref_category_extensions: StringResource get() = StringResource("pref_category_extensions", "Extensions")
        val pref_allowed_content_warnings: StringResource get() = StringResource(
            "pref_allowed_content_warnings",
            "Allowed content warnings",
        )
        val pref_apply_content_warnings_to_installed: StringResource get() = StringResource(
            "pref_apply_content_warnings_to_installed",
            "Also apply to installed extensions",
        )
        val pref_apply_content_warnings_to_installed_summary: StringResource get() = StringResource(
            "pref_apply_content_warnings_to_installed_summary",
            "When off, extensions you already installed keep loading and updating regardless of their warning",
        )
        val content_warnings_info: StringResource get() = StringResource(
            "content_warnings_info",
            "Installed extensions that aren\\'t loaded stay listed without their sources; ones you haven\\'t installed are hidden. This does not prevent unofficial or potentially incorrectly flagged extensions from surfacing 18+ content within the app.",
        )
        val relative_time_today: StringResource get() = StringResource("relative_time_today", "Today")
        val pref_category_display: StringResource get() = StringResource("pref_category_display", "Display")
        val pref_library_columns: StringResource get() = StringResource("pref_library_columns", "Items per row")
        val landscape: StringResource get() = StringResource("landscape", "Landscape")
        val pref_category_library_update: StringResource get() = StringResource(
            "pref_category_library_update",
            "Global update",
        )
        val pref_library_update_interval: StringResource get() = StringResource(
            "pref_library_update_interval",
            "Automatic updates",
        )
        val update_never: StringResource get() = StringResource("update_never", "Off")
        val update_6hour: StringResource get() = StringResource("update_6hour", "Every 6 hours")
        val update_12hour: StringResource get() = StringResource("update_12hour", "Every 12 hours")
        val update_24hour: StringResource get() = StringResource("update_24hour", "Daily")
        val update_48hour: StringResource get() = StringResource("update_48hour", "Every 2 days")
        val update_72hour: StringResource get() = StringResource("update_72hour", "Every 3 days")
        val update_weekly: StringResource get() = StringResource("update_weekly", "Weekly")
        val pref_library_update_restriction: StringResource get() = StringResource(
            "pref_library_update_restriction",
            "Automatic updates device restrictions",
        )
        val connected_to_wifi: StringResource get() = StringResource("connected_to_wifi", "Only on Wi-Fi")
        val network_not_metered: StringResource get() = StringResource(
            "network_not_metered",
            "Only on unmetered network",
        )
        val charging: StringResource get() = StringResource("charging", "When charging")
        val restrictions: StringResource get() = StringResource("restrictions", "Restrictions: %s")
        val pref_library_update_smart_update: StringResource get() = StringResource(
            "pref_library_update_smart_update",
            "Smart update",
        )
        val pref_update_only_completely_read: StringResource get() = StringResource(
            "pref_update_only_completely_read",
            "Skip entries with unread chapter(s)",
        )
        val pref_update_only_non_completed: StringResource get() = StringResource(
            "pref_update_only_non_completed",
            "Skip entries with \\\"Completed\\\" status",
        )
        val pref_update_only_started: StringResource get() = StringResource(
            "pref_update_only_started",
            "Skip unstarted entries",
        )
        val pref_update_only_in_release_period: StringResource get() = StringResource(
            "pref_update_only_in_release_period",
            "Predict next release time",
        )
        val pref_library_update_show_tab_badge: StringResource get() = StringResource(
            "pref_library_update_show_tab_badge",
            "Show unread count on Updates icon",
        )
        val pref_library_update_refresh_metadata: StringResource get() = StringResource(
            "pref_library_update_refresh_metadata",
            "Automatically refresh metadata",
        )
        val pref_library_update_refresh_metadata_summary: StringResource get() = StringResource(
            "pref_library_update_refresh_metadata_summary",
            "Check for new cover and details when updating library",
        )
        val default_category: StringResource get() = StringResource("default_category", "Default category")
        val default_category_summary: StringResource get() = StringResource("default_category_summary", "Always ask")
        val categorized_display_settings: StringResource get() = StringResource(
            "categorized_display_settings",
            "Per-category settings for sort",
        )
        val pref_library_update_categories_details: StringResource get() = StringResource(
            "pref_library_update_categories_details",
            "Entries in excluded categories will not be updated even if they are also in included categories.",
        )
        val all: StringResource get() = StringResource("all", "All")
        val none: StringResource get() = StringResource("none", "None")
        val include: StringResource get() = StringResource("include", "Include: %s")
        val exclude: StringResource get() = StringResource("exclude", "Exclude: %s")
        val pref_behavior: StringResource get() = StringResource("pref_behavior", "Behavior")
        val pref_chapter_swipe_end: StringResource get() = StringResource(
            "pref_chapter_swipe_end",
            "Chapter on swipe to right",
        )
        val pref_chapter_swipe_start: StringResource get() = StringResource(
            "pref_chapter_swipe_start",
            "Chapter on swipe to left",
        )
        val pref_mark_duplicate_read_chapter_read: StringResource get() = StringResource(
            "pref_mark_duplicate_read_chapter_read",
            "Mark duplicate read chapter as read",
        )
        val pref_mark_duplicate_read_chapter_read_existing: StringResource get() = StringResource(
            "pref_mark_duplicate_read_chapter_read_existing",
            "After reading a chapter",
        )
        val pref_mark_duplicate_read_chapter_read_new: StringResource get() = StringResource(
            "pref_mark_duplicate_read_chapter_read_new",
            "After fetching new chapter",
        )
        val pref_hide_missing_chapter_indicators: StringResource get() = StringResource(
            "pref_hide_missing_chapter_indicators",
            "Hide missing chapter indicators",
        )
        val pref_disallow_non_ascii_filenames: StringResource get() = StringResource(
            "pref_disallow_non_ascii_filenames",
            "Disallow non-ASCII filenames",
        )
        val pref_disallow_non_ascii_filenames_details: StringResource get() = StringResource(
            "pref_disallow_non_ascii_filenames_details",
            "Ensures compatibility with certain storage media that don't support Unicode. When this is enabled, you'll need to manually rename source and manga folders by replacing non-ASCII characters with their lowercase UTF-8 hexadecimal representations. Chapter files don't need to be renamed.",
        )
        val pref_enable_chapter_name_hash: StringResource get() = StringResource(
            "pref_enable_chapter_name_hash",
            "Enable chapter name hash suffix",
        )
        val pref_enable_chapter_name_hash_details: StringResource get() = StringResource(
            "pref_enable_chapter_name_hash_details",
            "Ensures a unique hash suffix is added to chapter names to prevent naming conflicts. If disabled, chapters with identical names cannot be downloaded.",
        )
        val multi_lang: StringResource get() = StringResource("multi_lang", "Multi")
        val ext_updates_pending: StringResource get() = StringResource("ext_updates_pending", "Updates pending")
        val ext_update: StringResource get() = StringResource("ext_update", "Update")
        val ext_update_all: StringResource get() = StringResource("ext_update_all", "Update all")
        val ext_obsolete: StringResource get() = StringResource("ext_obsolete", "Orphaned")
        val ext_install: StringResource get() = StringResource("ext_install", "Install")
        val ext_pending: StringResource get() = StringResource("ext_pending", "Pending")
        val ext_downloading: StringResource get() = StringResource("ext_downloading", "Downloading")
        val ext_installing: StringResource get() = StringResource("ext_installing", "Installing")
        val ext_installed: StringResource get() = StringResource("ext_installed", "Installed")
        val ext_trust: StringResource get() = StringResource("ext_trust", "Trust")
        val ext_untrusted: StringResource get() = StringResource("ext_untrusted", "Untrusted")
        val ext_filtered: StringResource get() = StringResource("ext_filtered", "Filtered")
        val ext_not_loaded: StringResource get() = StringResource("ext_not_loaded", "Not loaded")
        val ext_not_loaded_dialog: StringResource get() = StringResource("ext_not_loaded_dialog", "Couldn\\'t load")
        val ext_install_error: StringResource get() = StringResource("ext_install_error", "Couldn\\'t install")
        val ext_install_error_details: StringResource get() = StringResource(
            "ext_install_error_details",
            "Why it failed",
        )
        val ext_not_loaded_details: StringResource get() = StringResource(
            "ext_not_loaded_details",
            "Why it isn\\'t loaded",
        )
        val ext_copy_stacktrace: StringResource get() = StringResource("ext_copy_stacktrace", "Copy stack trace")
        val ext_filtered_message: StringResource get() = StringResource(
            "ext_filtered_message",
            "This extension\\'s content warning isn\\'t one you chose to load, so its sources aren\\'t available.",
        )
        val ext_unsigned_message: StringResource get() = StringResource(
            "ext_unsigned_message",
            "This extension isn\\'t signed, so there\\'s no signature to check it against.",
        )
        val ext_unsupported_message: StringResource get() = StringResource(
            "ext_unsupported_message",
            "This extension was built for a version of the extension library this app version can\\'t load. Updating the app or the extension may help.",
        )
        val ext_malformed_message: StringResource get() = StringResource(
            "ext_malformed_message",
            "This extension is missing information the app needs to load it.",
        )
        val ext_load_failed_message: StringResource get() = StringResource(
            "ext_load_failed_message",
            "This extension threw an error while loading, so none of its sources are available.",
        )
        val ext_uninstall: StringResource get() = StringResource("ext_uninstall", "Uninstall")
        val ext_confirm_uninstall: StringResource get() = StringResource(
            "ext_confirm_uninstall",
            "Uninstall this extension?",
        )
        val ext_app_info: StringResource get() = StringResource("ext_app_info", "App info")
        val untrusted_extension: StringResource get() = StringResource("untrusted_extension", "Untrusted extension")
        val untrusted_extension_message: StringResource get() = StringResource(
            "untrusted_extension_message",
            "Malicious extensions can read any stored login credentials or execute arbitrary code.\\n\\nBy trusting this extension, you accept these risks.",
        )
        val obsolete_extension_message: StringResource get() = StringResource(
            "obsolete_extension_message",
            "This extension is not associated with any store. It will not receive updates, may not function properly, and can cause issues with the app. Uninstalling it is recommended.",
        )
        val extension_api_error: StringResource get() = StringResource(
            "extension_api_error",
            "Failed to fetch available extensions",
        )
        val ext_info_version: StringResource get() = StringResource("ext_info_version", "Version")
        val ext_info_language: StringResource get() = StringResource("ext_info_language", "Language")
        val ext_info_warning: StringResource get() = StringResource("ext_info_warning", "Warning")
        val ext_content_warning_safe: StringResource get() = StringResource("ext_content_warning_safe", "Safe")
        val ext_content_warning_mixed: StringResource get() = StringResource("ext_content_warning_mixed", "Mixed")
        val ext_content_warning_nsfw: StringResource get() = StringResource("ext_content_warning_nsfw", "18+")
        val ext_content_warning_mixed_description: StringResource get() = StringResource(
            "ext_content_warning_mixed_description",
            "Sources from this extension might contain both safe and 18+ content.",
        )
        val ext_content_warning_nsfw_description: StringResource get() = StringResource(
            "ext_content_warning_nsfw_description",
            "Sources from this extension are primarily focused on 18+ content.",
        )
        val ext_permission_install_apps_warning: StringResource get() = StringResource(
            "ext_permission_install_apps_warning",
            "Permissions are needed to install extensions. Tap here to grant.",
        )
        val ext_install_service_notif: StringResource get() = StringResource(
            "ext_install_service_notif",
            "Installing extension…",
        )
        val ext_installer_pref: StringResource get() = StringResource("ext_installer_pref", "Installer")
        val ext_installer_legacy: StringResource get() = StringResource("ext_installer_legacy", "Legacy")
        val ext_installer_packageinstaller: StringResource get() = StringResource(
            "ext_installer_packageinstaller",
            "PackageInstaller",
        )
        val ext_installer_shizuku: StringResource get() = StringResource("ext_installer_shizuku", "Shizuku")
        val ext_installer_private: StringResource get() = StringResource("ext_installer_private", "Private")
        val ext_installer_shizuku_stopped: StringResource get() = StringResource(
            "ext_installer_shizuku_stopped",
            "Shizuku is not running",
        )
        val ext_installer_shizuku_unavailable_dialog: StringResource get() = StringResource(
            "ext_installer_shizuku_unavailable_dialog",
            "Install and start Shizuku to use Shizuku as extension installer.",
        )
        val ext_revoke_trust: StringResource get() = StringResource(
            "ext_revoke_trust",
            "Revoke trusted unknown extensions",
        )
        val downloading_with_progress: StringResource get() = StringResource(
            "downloading_with_progress",
            "Downloading… (%d%%)",
        )
        val extensionStores: StringResource get() = StringResource("extensionStores", "Extension stores")
        val action_addExtensionStore: StringResource get() = StringResource(
            "action.addExtensionStore",
            "Add extension store",
        )
        val extensionStoresScreen_emptyLabel: StringResource get() = StringResource(
            "extensionStoresScreen.emptyLabel",
            "You haven\\'t added an extension store yet",
        )
        val extensionStoresScreen_addStore_title: StringResource get() = StringResource(
            "extensionStoresScreen.addStore.title",
            "Add extension store",
        )
        val extensionStoresScreen_addStore_alreadyExists: StringResource get() = StringResource(
            "extensionStoresScreen.addStore.alreadyExists",
            "This extension store already exists",
        )
        val extensionStoresScreen_addStore_processing: StringResource get() = StringResource(
            "extensionStoresScreen.addStore.processing",
            "Processing…",
        )
        val extensionStoresScreen_addStoreInput_inputLabel: StringResource get() = StringResource(
            "extensionStoresScreen.addStoreInput.inputLabel",
            "Store index URL",
        )
        val extensionStoresScreen_addStoreDeeplink_bodyText: StringResource get() = StringResource(
            "extensionStoresScreen.addStoreDeeplink.bodyText",
            "Do you wish to add the extension store below?",
        )
        val extensionStoresScreen_deleteStore_title: StringResource get() = StringResource(
            "extensionStoresScreen.deleteStore.title",
            "Remove extension store",
        )
        val extensionStoresScreen_deleteStore_body: StringResource get() = StringResource(
            "extensionStoresScreen.deleteStore.body",
            "Do you wish to remove the extension store \\\"%1\$s\\\" (%2\$s)?",
        )
        val pref_fullscreen: StringResource get() = StringResource("pref_fullscreen", "Fullscreen")
        val pref_show_navigation_mode: StringResource get() = StringResource(
            "pref_show_navigation_mode",
            "Show tap zones overlay",
        )
        val pref_show_navigation_mode_summary: StringResource get() = StringResource(
            "pref_show_navigation_mode_summary",
            "Briefly show when reader is opened",
        )
        val pref_dual_page_split: StringResource get() = StringResource("pref_dual_page_split", "Split wide pages")
        val pref_dual_page_invert: StringResource get() = StringResource(
            "pref_dual_page_invert",
            "Invert split page placement",
        )
        val pref_dual_page_invert_summary: StringResource get() = StringResource(
            "pref_dual_page_invert_summary",
            "If the placement of the split wide pages don\\'t match reading direction",
        )
        val pref_page_rotate: StringResource get() = StringResource("pref_page_rotate", "Rotate wide pages to fit")
        val pref_page_rotate_invert: StringResource get() = StringResource(
            "pref_page_rotate_invert",
            "Flip orientation of rotated wide pages",
        )
        val pref_double_tap_zoom: StringResource get() = StringResource("pref_double_tap_zoom", "Double tap to zoom")
        val pref_cutout_short: StringResource get() = StringResource("pref_cutout_short", "Show content in cutout area")
        val pref_page_transitions: StringResource get() = StringResource(
            "pref_page_transitions",
            "Animate page transitions",
        )
        val pref_load_ahead_only_over_wifi: StringResource get() = StringResource(
            "pref_load_ahead_only_over_wifi",
            "Load ahead only on Wi-Fi",
        )
        val pref_load_ahead_only_over_wifi_summary: StringResource get() = StringResource(
            "pref_load_ahead_only_over_wifi_summary",
            "Saves mobile data by loading only the pages near the one you\\'re reading",
        )
        val pref_flash_page: StringResource get() = StringResource("pref_flash_page", "Flash on page change")
        val pref_flash_page_summ: StringResource get() = StringResource(
            "pref_flash_page_summ",
            "Reduces ghosting on e-ink displays",
        )
        val pref_flash_duration: StringResource get() = StringResource("pref_flash_duration", "Flash duration")
        val pref_flash_duration_summary: StringResource get() = StringResource(
            "pref_flash_duration_summary",
            "%1\$s ms",
        )
        val pref_flash_page_interval: StringResource get() = StringResource("pref_flash_page_interval", "Flash every")
        val pref_flash_with: StringResource get() = StringResource("pref_flash_with", "Flash with")
        val pref_flash_style_black: StringResource get() = StringResource("pref_flash_style_black", "Black")
        val pref_flash_style_white: StringResource get() = StringResource("pref_flash_style_white", "White")
        val pref_flash_style_white_black: StringResource get() = StringResource(
            "pref_flash_style_white_black",
            "White and Black",
        )
        val pref_double_tap_anim_speed: StringResource get() = StringResource(
            "pref_double_tap_anim_speed",
            "Double tap animation speed",
        )
        val pref_show_page_number: StringResource get() = StringResource("pref_show_page_number", "Show page number")
        val pref_vertical_navigator: StringResource get() = StringResource(
            "pref_vertical_navigator",
            "Use vertical chapter navigator in",
        )
        val pref_vertical_navigator_height: StringResource get() = StringResource(
            "pref_vertical_navigator_height",
            "Vertical navigator height",
        )
        val pref_webtoon_vertical_navigator_on_left: StringResource get() = StringResource(
            "pref_webtoon_vertical_navigator_on_left",
            "Place vertical navigator on the left side",
        )
        val pref_show_reading_mode: StringResource get() = StringResource("pref_show_reading_mode", "Show reading mode")
        val pref_show_reading_mode_summary: StringResource get() = StringResource(
            "pref_show_reading_mode_summary",
            "Briefly show current mode when reader is opened",
        )
        val pref_high_quality_renderer: StringResource get() = StringResource(
            "pref_high_quality_renderer",
            "Use high quality renderer",
        )
        val pref_crop_borders: StringResource get() = StringResource("pref_crop_borders", "Crop borders")
        val pref_crop_instead_of_zoom: StringResource get() = StringResource(
            "pref_crop_instead_of_zoom",
            "Crop instead of zoom",
        )
        val pref_fast_rendering_only: StringResource get() = StringResource("pref_fast_rendering_only", "Disable tiles")
        val pref_hold_until_final: StringResource get() = StringResource(
            "pref_hold_until_final",
            "Show all tiles together",
        )
        val pref_custom_brightness: StringResource get() = StringResource("pref_custom_brightness", "Custom brightness")
        val pref_grayscale: StringResource get() = StringResource("pref_grayscale", "Grayscale")
        val pref_inverted_colors: StringResource get() = StringResource("pref_inverted_colors", "Inverted")
        val pref_custom_color_filter: StringResource get() = StringResource(
            "pref_custom_color_filter",
            "Custom color filter",
        )
        val pref_color_filter_mode: StringResource get() = StringResource(
            "pref_color_filter_mode",
            "Color filter blend mode",
        )
        val filter_mode_overlay: StringResource get() = StringResource("filter_mode_overlay", "Overlay")
        val filter_mode_multiply: StringResource get() = StringResource("filter_mode_multiply", "Multiply")
        val filter_mode_screen: StringResource get() = StringResource("filter_mode_screen", "Screen")
        val filter_mode_lighten: StringResource get() = StringResource("filter_mode_lighten", "Dodge / Lighten")
        val filter_mode_darken: StringResource get() = StringResource("filter_mode_darken", "Burn / Darken")
        val pref_keep_screen_on: StringResource get() = StringResource("pref_keep_screen_on", "Keep screen on")
        val pref_skip_read_chapters: StringResource get() = StringResource(
            "pref_skip_read_chapters",
            "Skip chapters marked read",
        )
        val pref_skip_filtered_chapters: StringResource get() = StringResource(
            "pref_skip_filtered_chapters",
            "Skip filtered chapters",
        )
        val pref_skip_dupe_chapters: StringResource get() = StringResource(
            "pref_skip_dupe_chapters",
            "Skip duplicate chapters",
        )
        val pref_reader_navigation: StringResource get() = StringResource("pref_reader_navigation", "Navigation")
        val pref_read_with_volume_keys: StringResource get() = StringResource(
            "pref_read_with_volume_keys",
            "Volume keys",
        )
        val pref_read_with_volume_keys_inverted: StringResource get() = StringResource(
            "pref_read_with_volume_keys_inverted",
            "Invert volume keys",
        )
        val pref_read_with_tapping_inverted: StringResource get() = StringResource(
            "pref_read_with_tapping_inverted",
            "Invert tap zones",
        )
        val tapping_inverted_none: StringResource get() = StringResource("tapping_inverted_none", "None")
        val tapping_inverted_horizontal: StringResource get() = StringResource(
            "tapping_inverted_horizontal",
            "Horizontal",
        )
        val tapping_inverted_vertical: StringResource get() = StringResource("tapping_inverted_vertical", "Vertical")
        val tapping_inverted_both: StringResource get() = StringResource("tapping_inverted_both", "Both")
        val pref_reader_actions: StringResource get() = StringResource("pref_reader_actions", "Actions")
        val pref_read_with_long_tap: StringResource get() = StringResource(
            "pref_read_with_long_tap",
            "Show actions on long tap",
        )
        val pref_create_folder_per_manga: StringResource get() = StringResource(
            "pref_create_folder_per_manga",
            "Save pages into separate folders",
        )
        val pref_create_folder_per_manga_summary: StringResource get() = StringResource(
            "pref_create_folder_per_manga_summary",
            "Creates folders according to entries\\' title",
        )
        val pref_reader_theme: StringResource get() = StringResource("pref_reader_theme", "Background color")
        val white_background: StringResource get() = StringResource("white_background", "White")
        val gray_background: StringResource get() = StringResource("gray_background", "Gray")
        val black_background: StringResource get() = StringResource("black_background", "Black")
        val automatic_background: StringResource get() = StringResource("automatic_background", "Auto")
        val pref_viewer_type: StringResource get() = StringResource("pref_viewer_type", "Default reading mode")
        val l_nav: StringResource get() = StringResource("l_nav", "L shaped")
        val kindlish_nav: StringResource get() = StringResource("kindlish_nav", "Kindle-ish")
        val edge_nav: StringResource get() = StringResource("edge_nav", "Edge")
        val right_and_left_nav: StringResource get() = StringResource("right_and_left_nav", "Right and Left")
        val disabled_nav: StringResource get() = StringResource("disabled_nav", "Disabled")
        val nav_zone_prev: StringResource get() = StringResource("nav_zone_prev", "Prev")
        val nav_zone_next: StringResource get() = StringResource("nav_zone_next", "Next")
        val nav_zone_left: StringResource get() = StringResource("nav_zone_left", "Left")
        val nav_zone_right: StringResource get() = StringResource("nav_zone_right", "Right")
        val left_to_right_viewer: StringResource get() = StringResource("left_to_right_viewer", "Paged (left to right)")
        val right_to_left_viewer: StringResource get() = StringResource("right_to_left_viewer", "Paged (right to left)")
        val vertical_viewer: StringResource get() = StringResource("vertical_viewer", "Paged (vertical)")
        val webtoon_viewer: StringResource get() = StringResource("webtoon_viewer", "Long strip")
        val vertical_plus_viewer: StringResource get() = StringResource("vertical_plus_viewer", "Long strip with gaps")
        val pager_viewer: StringResource get() = StringResource("pager_viewer", "Paged")
        val pref_viewer_nav: StringResource get() = StringResource("pref_viewer_nav", "Tap zones")
        val pref_image_scale_type: StringResource get() = StringResource("pref_image_scale_type", "Scale type")
        val scale_type_fit_screen: StringResource get() = StringResource("scale_type_fit_screen", "Fit screen")
        val scale_type_stretch: StringResource get() = StringResource("scale_type_stretch", "Stretch")
        val scale_type_fit_width: StringResource get() = StringResource("scale_type_fit_width", "Fit width")
        val scale_type_fit_height: StringResource get() = StringResource("scale_type_fit_height", "Fit height")
        val scale_type_original_size: StringResource get() = StringResource("scale_type_original_size", "Original size")
        val scale_type_smart_fit: StringResource get() = StringResource("scale_type_smart_fit", "Smart fit")
        val pref_navigate_pan: StringResource get() = StringResource("pref_navigate_pan", "Pan wide images")
        val pref_landscape_zoom: StringResource get() = StringResource(
            "pref_landscape_zoom",
            "Automatically zoom into wide images",
        )
        val pref_zoom_start: StringResource get() = StringResource("pref_zoom_start", "Zoom start position")
        val zoom_start_automatic: StringResource get() = StringResource("zoom_start_automatic", "Automatic")
        val zoom_start_left: StringResource get() = StringResource("zoom_start_left", "Left")
        val zoom_start_right: StringResource get() = StringResource("zoom_start_right", "Right")
        val zoom_start_center: StringResource get() = StringResource("zoom_start_center", "Center")
        val double_tap_anim_speed_0: StringResource get() = StringResource("double_tap_anim_speed_0", "No animation")
        val double_tap_anim_speed_normal: StringResource get() = StringResource(
            "double_tap_anim_speed_normal",
            "Normal",
        )
        val double_tap_anim_speed_fast: StringResource get() = StringResource("double_tap_anim_speed_fast", "Fast")
        val pref_rotation_type: StringResource get() = StringResource("pref_rotation_type", "Default rotation")
        val rotation_type: StringResource get() = StringResource("rotation_type", "Rotation")
        val rotation_free: StringResource get() = StringResource("rotation_free", "Free")
        val rotation_portrait: StringResource get() = StringResource("rotation_portrait", "Portrait")
        val rotation_reverse_portrait: StringResource get() = StringResource(
            "rotation_reverse_portrait",
            "Reverse portrait",
        )
        val rotation_landscape: StringResource get() = StringResource("rotation_landscape", "Landscape")
        val rotation_force_portrait: StringResource get() = StringResource("rotation_force_portrait", "Locked portrait")
        val rotation_force_landscape: StringResource get() = StringResource(
            "rotation_force_landscape",
            "Locked landscape",
        )
        val color_filter_r_value: StringResource get() = StringResource("color_filter_r_value", "Red")
        val color_filter_g_value: StringResource get() = StringResource("color_filter_g_value", "Green")
        val color_filter_b_value: StringResource get() = StringResource("color_filter_b_value", "Blue")
        val color_filter_a_value: StringResource get() = StringResource("color_filter_a_value", "Alpha")
        val pref_always_show_chapter_transition: StringResource get() = StringResource(
            "pref_always_show_chapter_transition",
            "Always show chapter transition",
        )
        val pref_category_reading_mode: StringResource get() = StringResource(
            "pref_category_reading_mode",
            "Reading mode",
        )
        val pref_category_reading: StringResource get() = StringResource("pref_category_reading", "Reading")
        val pref_webtoon_side_padding: StringResource get() = StringResource(
            "pref_webtoon_side_padding",
            "Side padding",
        )
        val pref_hide_threshold: StringResource get() = StringResource(
            "pref_hide_threshold",
            "Sensitivity for hiding menu on scroll",
        )
        val pref_highest: StringResource get() = StringResource("pref_highest", "Highest")
        val pref_high: StringResource get() = StringResource("pref_high", "High")
        val pref_low: StringResource get() = StringResource("pref_low", "Low")
        val pref_lowest: StringResource get() = StringResource("pref_lowest", "Lowest")
        val pref_webtoon_disable_zoom_out: StringResource get() = StringResource(
            "pref_webtoon_disable_zoom_out",
            "Disable zoom out",
        )
        val webgpu_viewer: StringResource get() = StringResource("webgpu_viewer", "WebGPU")
        val pref_transition_animation: StringResource get() = StringResource(
            "pref_transition_animation",
            "Transition animation",
        )
        val pref_transition_animation_dual: StringResource get() = StringResource(
            "pref_transition_animation_dual",
            "Transition animation (dual)",
        )
        val transition_animation_basic: StringResource get() = StringResource("transition_animation_basic", "Basic")
        val transition_animation_flip_left: StringResource get() = StringResource(
            "transition_animation_flip_left",
            "Page flip (left)",
        )
        val transition_animation_flip_right: StringResource get() = StringResource(
            "transition_animation_flip_right",
            "Page flip (right)",
        )
        val transition_animation_stack_left: StringResource get() = StringResource(
            "transition_animation_stack_left",
            "Stack (left)",
        )
        val transition_animation_stack_right: StringResource get() = StringResource(
            "transition_animation_stack_right",
            "Stack (right)",
        )
        val transition_animation_stack_up: StringResource get() = StringResource(
            "transition_animation_stack_up",
            "Stack (up)",
        )
        val transition_animation_stack_down: StringResource get() = StringResource(
            "transition_animation_stack_down",
            "Stack (down)",
        )
        val transition_animation_sphere: StringResource get() = StringResource("transition_animation_sphere", "Sphere")
        val transition_animation_cube_inside: StringResource get() = StringResource(
            "transition_animation_cube_inside",
            "Cube (Inside)",
        )
        val transition_animation_cube_outside: StringResource get() = StringResource(
            "transition_animation_cube_outside",
            "Cube (Outside)",
        )
        val transition_animation_fade: StringResource get() = StringResource("transition_animation_fade", "Fade")
        val transition_animation_fade_white: StringResource get() = StringResource(
            "transition_animation_fade_white",
            "Fade to white",
        )
        val transition_animation_none: StringResource get() = StringResource("transition_animation_none", "None")
        val transition_animation_flip: StringResource get() = StringResource("transition_animation_flip", "Page flip")
        val pref_cutout_mode: StringResource get() = StringResource("pref_cutout_mode", "Display cutout mode")
        val pref_cutout_mode_dual: StringResource get() = StringResource(
            "pref_cutout_mode_dual",
            "Display cutout mode (dual)",
        )
        val cutout_mode_ignore: StringResource get() = StringResource("cutout_mode_ignore", "Ignore")
        val cutout_mode_avoid: StringResource get() = StringResource("cutout_mode_avoid", "Avoid")
        val cutout_mode_shift: StringResource get() = StringResource("cutout_mode_shift", "Shift")
        val pref_dual_page_view: StringResource get() = StringResource("pref_dual_page_view", "Dual page view")
        val dual_page_view_never: StringResource get() = StringResource("dual_page_view_never", "Never")
        val dual_page_view_always: StringResource get() = StringResource("dual_page_view_always", "Always")
        val dual_page_view_wide: StringResource get() = StringResource("dual_page_view_wide", "When wide")
        val pref_continuous_minwidth: StringResource get() = StringResource("pref_continuous_minwidth", "Min width")
        val pref_continuous_gap: StringResource get() = StringResource("pref_continuous_gap", "Gap")
        val pref_image_filters: StringResource get() = StringResource("pref_image_filters", "Image filters")
        val pref_tile_filters: StringResource get() = StringResource("pref_tile_filters", "Tile filters")
        val pref_upscaler: StringResource get() = StringResource("pref_upscaler", "Upscaler")
        val pref_downscaler: StringResource get() = StringResource("pref_downscaler", "Downscaler")
        val action_choose_shader: StringResource get() = StringResource("action_choose_shader", "Choose shader")
        val pref_disable_double_tap_gestures: StringResource get() = StringResource(
            "pref_disable_double_tap_gestures",
            "Disable double tap gestures",
        )
        val action_add_shader: StringResource get() = StringResource("action_add_shader", "Add shader")
        val image_filter_invalid: StringResource get() = StringResource("image_filter_invalid", "Couldn\\'t add shader")
        val shader_parameters: StringResource get() = StringResource("shader_parameters", "Parameters")
        val shader_param_range: StringResource get() = StringResource(
            "shader_param_range",
            "%1\$s to %2\$s, default %3\$s",
        )
        val shader_param_default: StringResource get() = StringResource("shader_param_default", "Default %1\$s")
        val pref_category_delete_chapters: StringResource get() = StringResource(
            "pref_category_delete_chapters",
            "Delete chapters",
        )
        val pref_remove_after_marked_as_read: StringResource get() = StringResource(
            "pref_remove_after_marked_as_read",
            "After manually marked as read",
        )
        val pref_remove_after_read: StringResource get() = StringResource(
            "pref_remove_after_read",
            "After reading automatically delete",
        )
        val pref_remove_bookmarked_chapters: StringResource get() = StringResource(
            "pref_remove_bookmarked_chapters",
            "Allow deleting bookmarked chapters",
        )
        val pref_remove_exclude_categories: StringResource get() = StringResource(
            "pref_remove_exclude_categories",
            "Excluded categories",
        )
        val no_location_set: StringResource get() = StringResource("no_location_set", "No storage location set")
        val invalid_location: StringResource get() = StringResource("invalid_location", "Invalid location: %s")
        val storage_failed_to_create_download_directory: StringResource get() = StringResource(
            "storage_failed_to_create_download_directory",
            "Failed to create download directory",
        )
        val storage_failed_to_create_directory: StringResource get() = StringResource(
            "storage_failed_to_create_directory",
            "Failed to create directory: %s",
        )
        val disabled: StringResource get() = StringResource("disabled", "Disabled")
        val last_read_chapter: StringResource get() = StringResource("last_read_chapter", "Last read chapter")
        val second_to_last: StringResource get() = StringResource("second_to_last", "Second to last read chapter")
        val third_to_last: StringResource get() = StringResource("third_to_last", "Third to last read chapter")
        val fourth_to_last: StringResource get() = StringResource("fourth_to_last", "Fourth to last read chapter")
        val fifth_to_last: StringResource get() = StringResource("fifth_to_last", "Fifth to last read chapter")
        val pref_category_auto_download: StringResource get() = StringResource(
            "pref_category_auto_download",
            "Auto-download",
        )
        val pref_download_new: StringResource get() = StringResource("pref_download_new", "Download new chapters")
        val pref_download_new_unread_chapters_only: StringResource get() = StringResource(
            "pref_download_new_unread_chapters_only",
            "Skip downloading duplicate read chapters",
        )
        val pref_download_new_categories_details: StringResource get() = StringResource(
            "pref_download_new_categories_details",
            "Entries in excluded categories will not be downloaded even if they are also in included categories.",
        )
        val download_ahead: StringResource get() = StringResource("download_ahead", "Download ahead")
        val auto_download_while_reading: StringResource get() = StringResource(
            "auto_download_while_reading",
            "Auto download while reading",
        )
        val download_ahead_info: StringResource get() = StringResource(
            "download_ahead_info",
            "Only works if the current chapter + the next one are already downloaded.",
        )
        val save_chapter_as_cbz: StringResource get() = StringResource("save_chapter_as_cbz", "Save as CBZ archive")
        val pref_download_concurrent_sources: StringResource get() = StringResource(
            "pref_download_concurrent_sources",
            "Concurrent source downloads",
        )
        val pref_download_concurrent_pages: StringResource get() = StringResource(
            "pref_download_concurrent_pages",
            "Concurrent page downloads",
        )
        val pref_download_concurrent_pages_summary: StringResource get() = StringResource(
            "pref_download_concurrent_pages_summary",
            "Pages downloaded simultaneously per source",
        )
        val pref_include_download_filename_hash: StringResource get() = StringResource(
            "pref_include_download_filename_hash",
            "Include hash in filenames",
        )
        val pref_include_download_filename_hash_summary: StringResource get() = StringResource(
            "pref_include_download_filename_hash_summary",
            "Appends a partial URL hash to downloaded folder/file names to resolve conflicts between duplicate names",
        )
        val tracking_guide: StringResource get() = StringResource("tracking_guide", "Tracking guide")
        val pref_auto_update_manga_sync: StringResource get() = StringResource(
            "pref_auto_update_manga_sync",
            "Update progress after reading",
        )
        val pref_auto_update_manga_on_mark_read: StringResource get() = StringResource(
            "pref_auto_update_manga_on_mark_read",
            "Update progress when marked as read",
        )
        val services: StringResource get() = StringResource("services", "Trackers")
        val tracking_info: StringResource get() = StringResource(
            "tracking_info",
            "One-way sync to update the chapter progress in external tracker services. Set up tracking for individual entries from their tracking button.",
        )
        val enhanced_services: StringResource get() = StringResource("enhanced_services", "Enhanced trackers")
        val enhanced_services_not_installed: StringResource get() = StringResource(
            "enhanced_services_not_installed",
            "Available but source not installed: %s",
        )
        val enhanced_tracking_info: StringResource get() = StringResource(
            "enhanced_tracking_info",
            "Provides enhanced features for specific sources. Entries are automatically tracked when added to your library.",
        )
        val track_activity_name: StringResource get() = StringResource("track_activity_name", "Tracker login")
        val refresh_tracker_profile: StringResource get() = StringResource(
            "refresh_tracker_profile",
            "Refresh tracker profile",
        )
        val refresh_tracker_success: StringResource get() = StringResource(
            "refresh_tracker_success",
            "%s profile refreshed",
        )
        val refresh_tracker_error: StringResource get() = StringResource(
            "refresh_tracker_error",
            "%1\$s refresh error: %2\$s",
        )
        val pref_hide_in_library_items: StringResource get() = StringResource(
            "pref_hide_in_library_items",
            "Hide entries already in library",
        )
        val pref_storage_location: StringResource get() = StringResource("pref_storage_location", "Storage location")
        val pref_storage_location_info: StringResource get() = StringResource(
            "pref_storage_location_info",
            "Used for automatic backups, chapter downloads, and local source.",
        )
        val pref_create_backup: StringResource get() = StringResource("pref_create_backup", "Create backup")
        val pref_restore_backup: StringResource get() = StringResource("pref_restore_backup", "Restore backup")
        val pref_backup_interval: StringResource get() = StringResource(
            "pref_backup_interval",
            "Automatic backup frequency",
        )
        val action_create: StringResource get() = StringResource("action_create", "Create")
        val backup_created: StringResource get() = StringResource("backup_created", "Backup created")
        val invalid_backup_file: StringResource get() = StringResource("invalid_backup_file", "Invalid backup file:")
        val invalid_backup_file_error: StringResource get() = StringResource("invalid_backup_file_error", "Full error:")
        val invalid_backup_file_json: StringResource get() = StringResource(
            "invalid_backup_file_json",
            "JSON backup not supported",
        )
        val invalid_backup_file_unknown: StringResource get() = StringResource(
            "invalid_backup_file_unknown",
            "Backup file is corrupted",
        )
        val backup_restore_missing_sources: StringResource get() = StringResource(
            "backup_restore_missing_sources",
            "Missing sources:",
        )
        val backup_restore_missing_trackers: StringResource get() = StringResource(
            "backup_restore_missing_trackers",
            "Trackers not logged into:",
        )
        val backup_restore_content_full: StringResource get() = StringResource(
            "backup_restore_content_full",
            "You may need to install any missing extensions and log in to tracking services afterwards to use them.",
        )
        val restore_completed: StringResource get() = StringResource("restore_completed", "Restore completed")
        val restore_duration: StringResource get() = StringResource("restore_duration", "%1\$02d min, %2\$02d sec")
        val backup_in_progress: StringResource get() = StringResource(
            "backup_in_progress",
            "Backup is already in progress",
        )
        val app_settings: StringResource get() = StringResource("app_settings", "App settings")
        val source_settings: StringResource get() = StringResource("source_settings", "Source settings")
        val private_settings: StringResource get() = StringResource(
            "private_settings",
            "Include sensitive settings (e.g., tracker login tokens)",
        )
        val non_library_settings: StringResource get() = StringResource("non_library_settings", "All read entries")
        val creating_backup: StringResource get() = StringResource("creating_backup", "Creating backup")
        val creating_backup_error: StringResource get() = StringResource("creating_backup_error", "Backup failed")
        val empty_backup_error: StringResource get() = StringResource(
            "empty_backup_error",
            "No library entries to back up",
        )
        val create_backup_file_error: StringResource get() = StringResource(
            "create_backup_file_error",
            "Couldn\\'t create a backup file",
        )
        val restore_miui_warning: StringResource get() = StringResource(
            "restore_miui_warning",
            "Backup/restore may not function properly if MIUI Optimization is disabled.",
        )
        val restore_in_progress: StringResource get() = StringResource(
            "restore_in_progress",
            "Restore is already in progress",
        )
        val restoring_backup: StringResource get() = StringResource("restoring_backup", "Restoring backup")
        val restoring_backup_error: StringResource get() = StringResource(
            "restoring_backup_error",
            "Restoring backup failed",
        )
        val restoring_backup_canceled: StringResource get() = StringResource(
            "restoring_backup_canceled",
            "Canceled restore",
        )
        val backup_info: StringResource get() = StringResource(
            "backup_info",
            "You should keep copies of backups in other places as well. Backups may contain sensitive data including any stored passwords; be careful if sharing.",
        )
        val last_auto_backup_info: StringResource get() = StringResource(
            "last_auto_backup_info",
            "Last automatically backed up: %s",
        )
        val label_data: StringResource get() = StringResource("label_data", "Data")
        val pref_storage_usage: StringResource get() = StringResource("pref_storage_usage", "Storage usage")
        val available_disk_space_info: StringResource get() = StringResource(
            "available_disk_space_info",
            "Available: %1\$s / Total: %2\$s",
        )
        val pref_clear_chapter_cache: StringResource get() = StringResource(
            "pref_clear_chapter_cache",
            "Clear chapter cache",
        )
        val used_cache: StringResource get() = StringResource("used_cache", "Used: %1\$s")
        val cache_deleted: StringResource get() = StringResource("cache_deleted", "Cache cleared, %1\$d files deleted")
        val cache_delete_error: StringResource get() = StringResource(
            "cache_delete_error",
            "Error occurred while clearing",
        )
        val pref_auto_clear_chapter_cache: StringResource get() = StringResource(
            "pref_auto_clear_chapter_cache",
            "Clear chapter cache on app launch",
        )
        val export: StringResource get() = StringResource("export", "Export")
        val library_list: StringResource get() = StringResource("library_list", "Library List")
        val library_exported: StringResource get() = StringResource("library_exported", "Library Exported")
        val syncing_library: StringResource get() = StringResource("syncing_library", "Syncing library")
        val library_sync_complete: StringResource get() = StringResource(
            "library_sync_complete",
            "Library sync complete",
        )
        val label_network: StringResource get() = StringResource("label_network", "Networking")
        val pref_clear_cookies: StringResource get() = StringResource("pref_clear_cookies", "Clear cookies")
        val pref_dns_over_https: StringResource get() = StringResource("pref_dns_over_https", "DNS over HTTPS (DoH)")
        val pref_user_agent_string: StringResource get() = StringResource(
            "pref_user_agent_string",
            "Default user agent string",
        )
        val error_user_agent_string_invalid: StringResource get() = StringResource(
            "error_user_agent_string_invalid",
            "Invalid user agent string",
        )
        val pref_reset_user_agent_string: StringResource get() = StringResource(
            "pref_reset_user_agent_string",
            "Reset default user agent string",
        )
        val requires_app_restart: StringResource get() = StringResource(
            "requires_app_restart",
            "Requires app restart to take effect",
        )
        val cookies_cleared: StringResource get() = StringResource("cookies_cleared", "Cookies cleared")
        val pref_invalidate_download_cache: StringResource get() = StringResource(
            "pref_invalidate_download_cache",
            "Reindex downloads",
        )
        val pref_invalidate_download_cache_summary: StringResource get() = StringResource(
            "pref_invalidate_download_cache_summary",
            "Force app to recheck downloaded chapters",
        )
        val download_cache_invalidated: StringResource get() = StringResource(
            "download_cache_invalidated",
            "Recreating download index",
        )
        val pref_clear_database: StringResource get() = StringResource("pref_clear_database", "Clear database")
        val pref_clear_database_summary: StringResource get() = StringResource(
            "pref_clear_database_summary",
            "Delete history for entries that are not saved in your library",
        )
        val clear_database_source_item_count: StringResource get() = StringResource(
            "clear_database_source_item_count",
            "%1\$d non-library entries in database",
        )
        val clear_database_text: StringResource get() = StringResource(
            "clear_database_text",
            "You’re about to remove entries from the database",
        )
        val clear_database_history_warning: StringResource get() = StringResource(
            "clear_database_history_warning",
            "Read chapters and progress of non-library entries will be lost",
        )
        val clear_db_exclude_read: StringResource get() = StringResource(
            "clear_db_exclude_read",
            "Keep entries with read chapters",
        )
        val clear_database_completed: StringResource get() = StringResource(
            "clear_database_completed",
            "Entries deleted",
        )
        val database_clean: StringResource get() = StringResource("database_clean", "Nothing to clear")
        val pref_clear_webview_data: StringResource get() = StringResource(
            "pref_clear_webview_data",
            "Clear WebView data",
        )
        val webview_data_deleted: StringResource get() = StringResource("webview_data_deleted", "WebView data cleared")
        val pref_refresh_library_covers: StringResource get() = StringResource(
            "pref_refresh_library_covers",
            "Refresh library covers",
        )
        val pref_reset_viewer_flags: StringResource get() = StringResource(
            "pref_reset_viewer_flags",
            "Reset per-series reader settings",
        )
        val pref_reset_viewer_flags_summary: StringResource get() = StringResource(
            "pref_reset_viewer_flags_summary",
            "Resets reading mode and orientation of all series",
        )
        val pref_reset_viewer_flags_success: StringResource get() = StringResource(
            "pref_reset_viewer_flags_success",
            "All reader settings reset",
        )
        val pref_reset_viewer_flags_error: StringResource get() = StringResource(
            "pref_reset_viewer_flags_error",
            "Couldn\\'t reset reader settings",
        )
        val pref_dump_crash_logs: StringResource get() = StringResource("pref_dump_crash_logs", "Share crash logs")
        val pref_dump_crash_logs_summary: StringResource get() = StringResource(
            "pref_dump_crash_logs_summary",
            "Saves error logs to a file for sharing with the developers",
        )
        val label_background_activity: StringResource get() = StringResource(
            "label_background_activity",
            "Background activity",
        )
        val pref_disable_battery_optimization: StringResource get() = StringResource(
            "pref_disable_battery_optimization",
            "Disable battery optimization",
        )
        val pref_disable_battery_optimization_summary: StringResource get() = StringResource(
            "pref_disable_battery_optimization_summary",
            "Helps with background library updates and backups",
        )
        val battery_optimization_disabled: StringResource get() = StringResource(
            "battery_optimization_disabled",
            "Battery optimization is already disabled",
        )
        val battery_optimization_setting_activity_not_found: StringResource get() = StringResource(
            "battery_optimization_setting_activity_not_found",
            "Couldn\\'t open device settings",
        )
        val about_dont_kill_my_app: StringResource get() = StringResource(
            "about_dont_kill_my_app",
            "Some manufacturers have additional app restrictions that kill background services. This website has more info on how to fix it.",
        )
        val pref_tablet_ui_mode: StringResource get() = StringResource("pref_tablet_ui_mode", "Tablet UI")
        val pref_verbose_logging: StringResource get() = StringResource("pref_verbose_logging", "Verbose logging")
        val pref_verbose_logging_summary: StringResource get() = StringResource(
            "pref_verbose_logging_summary",
            "Print verbose logs to system log (reduces app performance)",
        )
        val pref_redact_sensitive_headers: StringResource get() = StringResource(
            "pref_redact_sensitive_headers",
            "Redact sensitive headers",
        )
        val pref_redact_sensitive_headers_summary: StringResource get() = StringResource(
            "pref_redact_sensitive_headers_summary",
            "Redacts certain sensitive values in the logs. Keep enabled for your security when sharing logs with other people.",
        )
        val pref_debug_info: StringResource get() = StringResource("pref_debug_info", "Debug info")
        val pref_update_library_manga_titles: StringResource get() = StringResource(
            "pref_update_library_manga_titles",
            "Update library manga titles to match source",
        )
        val pref_update_library_manga_titles_summary: StringResource get() = StringResource(
            "pref_update_library_manga_titles_summary",
            "Warning: if a manga is renamed, it will be removed from the download queue (if present).",
        )
        val website: StringResource get() = StringResource("website", "Website")
        val version: StringResource get() = StringResource("version", "Version")
        val updated_version: StringResource get() = StringResource("updated_version", "Updated to v%1\$s")
        val whats_new: StringResource get() = StringResource("whats_new", "What\\'s new")
        val help_translate: StringResource get() = StringResource("help_translate", "Help translate")
        val licenses: StringResource get() = StringResource("licenses", "Open source licenses")
        val privacy_policy: StringResource get() = StringResource("privacy_policy", "Privacy policy")
        val check_for_updates: StringResource get() = StringResource("check_for_updates", "Check for updates")
        val label_downloaded_only: StringResource get() = StringResource("label_downloaded_only", "Downloaded only")
        val pref_incognito_mode: StringResource get() = StringResource("pref_incognito_mode", "Incognito mode")
        val pref_incognito_mode_summary: StringResource get() = StringResource(
            "pref_incognito_mode_summary",
            "Pauses reading history",
        )
        val pref_incognito_mode_extension_summary: StringResource get() = StringResource(
            "pref_incognito_mode_extension_summary",
            "Pause reading history for extension",
        )
        val notification_incognito_text: StringResource get() = StringResource(
            "notification_incognito_text",
            "Disable incognito mode",
        )
        val downloaded_only_summary: StringResource get() = StringResource(
            "downloaded_only_summary",
            "Filters all entries in your library",
        )
        val login_title: StringResource get() = StringResource("login_title", "Log in to %1\$s")
        val username: StringResource get() = StringResource("username", "Username")
        val email: StringResource get() = StringResource("email", "Email address")
        val password: StringResource get() = StringResource("password", "Password")
        val login: StringResource get() = StringResource("login", "Login")
        val logging_in: StringResource get() = StringResource("logging_in", "Logging in…")
        val login_success: StringResource get() = StringResource("login_success", "Logged in")
        val logout_title: StringResource get() = StringResource("logout_title", "Log out from %1\$s?")
        val logout: StringResource get() = StringResource("logout", "Log out")
        val logout_success: StringResource get() = StringResource("logout_success", "You are now logged out")
        val unknown_error: StringResource get() = StringResource("unknown_error", "Unknown error")
        val updating_category: StringResource get() = StringResource("updating_category", "Updating category")
        val manga_from_library: StringResource get() = StringResource("manga_from_library", "From library")
        val downloaded_chapters: StringResource get() = StringResource("downloaded_chapters", "Downloaded chapters")
        val overlay_header: StringResource get() = StringResource("overlay_header", "Overlay")
        val tabs_header: StringResource get() = StringResource("tabs_header", "Tabs")
        val no_results_found: StringResource get() = StringResource("no_results_found", "No results found")
        val local_source: StringResource get() = StringResource("local_source", "Local source")
        val other_source: StringResource get() = StringResource("other_source", "Other")
        val last_used_source: StringResource get() = StringResource("last_used_source", "Last used")
        val pinned_sources: StringResource get() = StringResource("pinned_sources", "Pinned")
        val action_global_search_hint: StringResource get() = StringResource(
            "action_global_search_hint",
            "Global search…",
        )
        val action_global_search_query: StringResource get() = StringResource(
            "action_global_search_query",
            "Search for \\\"%1\$s\\\" globally",
        )
        val latest: StringResource get() = StringResource("latest", "Latest")
        val popular: StringResource get() = StringResource("popular", "Popular")
        val browse: StringResource get() = StringResource("browse", "Browse")
        val has_results: StringResource get() = StringResource("has_results", "Has results")
        val local_source_help_guide: StringResource get() = StringResource(
            "local_source_help_guide",
            "Local source guide",
        )
        val chapter_not_found: StringResource get() = StringResource("chapter_not_found", "Chapter not found")
        val local_invalid_format: StringResource get() = StringResource(
            "local_invalid_format",
            "Invalid chapter format",
        )
        val local_filter_order_by: StringResource get() = StringResource("local_filter_order_by", "Order by")
        val date: StringResource get() = StringResource("date", "Date")
        val ongoing: StringResource get() = StringResource("ongoing", "Ongoing")
        val unknown: StringResource get() = StringResource("unknown", "Unknown")
        val unknown_author: StringResource get() = StringResource("unknown_author", "Unknown author")
        val author: StringResource get() = StringResource("author", "Author")
        val artist: StringResource get() = StringResource("artist", "Artist")
        val licensed: StringResource get() = StringResource("licensed", "Licensed")
        val publishing_finished: StringResource get() = StringResource("publishing_finished", "Publishing finished")
        val cancelled: StringResource get() = StringResource("cancelled", "Cancelled")
        val on_hiatus: StringResource get() = StringResource("on_hiatus", "On hiatus")
        val add_to_library: StringResource get() = StringResource("add_to_library", "Add to library")
        val in_library: StringResource get() = StringResource("in_library", "In library")
        val unknown_title: StringResource get() = StringResource("unknown_title", "Unknown title")
        val possible_duplicates_title: StringResource get() = StringResource(
            "possible_duplicates_title",
            "Possible duplicates",
        )
        val possible_duplicates_summary: StringResource get() = StringResource(
            "possible_duplicates_summary",
            "You have entries in your library with a similar name.\\n\\nSelect an entry to migrate or add anyway.",
        )
        val manga_info_expand: StringResource get() = StringResource("manga_info_expand", "More")
        val manga_info_collapse: StringResource get() = StringResource("manga_info_collapse", "Less")
        val delete_downloads_for_manga: StringResource get() = StringResource(
            "delete_downloads_for_manga",
            "Delete downloaded chapters?",
        )
        val copied_to_clipboard: StringResource get() = StringResource(
            "copied_to_clipboard",
            "Copied to clipboard:\\n%1\$s",
        )
        val clipboard_copy_error: StringResource get() = StringResource(
            "clipboard_copy_error",
            "Failed to copy to clipboard",
        )
        val source_not_installed: StringResource get() = StringResource(
            "source_not_installed",
            "Source not installed: %1\$s",
        )
        val snack_add_to_library: StringResource get() = StringResource("snack_add_to_library", "Add to library?")
        val description_placeholder: StringResource get() = StringResource("description_placeholder", "No description")
        val display_mode_chapter: StringResource get() = StringResource("display_mode_chapter", "Chapter %1\$s")
        val manga_interval_expected_update: StringResource get() = StringResource(
            "manga_interval_expected_update",
            "New chapters predicted to be released in around %1\$s, checking around every %2\$s.",
        )
        val manga_interval_expected_update_null: StringResource get() = StringResource(
            "manga_interval_expected_update_null",
            "This manga is either completed, or there is no predicted release date.",
        )
        val manga_interval_expected_update_soon: StringResource get() = StringResource(
            "manga_interval_expected_update_soon",
            "Soon",
        )
        val manga_interval_custom_amount: StringResource get() = StringResource(
            "manga_interval_custom_amount",
            "Custom update frequency:",
        )
        val chapter_downloading_progress: StringResource get() = StringResource(
            "chapter_downloading_progress",
            "Downloading (%1\$d/%2\$d)",
        )
        val chapter_error: StringResource get() = StringResource("chapter_error", "Error")
        val chapter_paused: StringResource get() = StringResource("chapter_paused", "Paused")
        val show_title: StringResource get() = StringResource("show_title", "Source title")
        val show_chapter_number: StringResource get() = StringResource("show_chapter_number", "Chapter number")
        val sort_by_source: StringResource get() = StringResource("sort_by_source", "By source")
        val sort_by_number: StringResource get() = StringResource("sort_by_number", "By chapter number")
        val sort_by_upload_date: StringResource get() = StringResource("sort_by_upload_date", "By upload date")
        val manga_download: StringResource get() = StringResource("manga_download", "Download")
        val download_unread: StringResource get() = StringResource("download_unread", "Unread")
        val download_bookmarked: StringResource get() = StringResource("download_bookmarked", "Bookmarked")
        val custom_cover: StringResource get() = StringResource("custom_cover", "Custom cover")
        val manga_cover: StringResource get() = StringResource("manga_cover", "Cover")
        val cover_saved: StringResource get() = StringResource("cover_saved", "Cover saved")
        val error_saving_cover: StringResource get() = StringResource("error_saving_cover", "Error saving cover")
        val error_sharing_cover: StringResource get() = StringResource("error_sharing_cover", "Error sharing cover")
        val confirm_delete_chapters: StringResource get() = StringResource(
            "confirm_delete_chapters",
            "Are you sure you want to delete the selected chapters?",
        )
        val chapter_settings: StringResource get() = StringResource("chapter_settings", "Chapter settings")
        val confirm_set_chapter_settings: StringResource get() = StringResource(
            "confirm_set_chapter_settings",
            "Are you sure you want to save these settings as default?",
        )
        val also_set_chapter_settings_for_library: StringResource get() = StringResource(
            "also_set_chapter_settings_for_library",
            "Also apply to all entries in my library",
        )
        val set_chapter_settings_as_default: StringResource get() = StringResource(
            "set_chapter_settings_as_default",
            "Set as default",
        )
        val no_chapters_error: StringResource get() = StringResource("no_chapters_error", "No chapters found")
        val are_you_sure: StringResource get() = StringResource("are_you_sure", "Are you sure?")
        val confirm_add_duplicate_manga: StringResource get() = StringResource(
            "confirm_add_duplicate_manga",
            "You have an entry in your library with the same name.\\n\\nDo you still wish to continue?",
        )
        val exclude_scanlators: StringResource get() = StringResource("exclude_scanlators", "Exclude scanlators")
        val no_scanlators_found: StringResource get() = StringResource("no_scanlators_found", "No scanlators found")
        val confirm_tracker_update: StringResource get() = StringResource(
            "confirm_tracker_update",
            "Update trackers to chapter %d?",
        )
        val trackers_updated_summary: StringResource get() = StringResource(
            "trackers_updated_summary",
            "Trackers updated to chapter %d",
        )
        val manga_tracking_tab: StringResource get() = StringResource("manga_tracking_tab", "Tracking")
        val add_tracking: StringResource get() = StringResource("add_tracking", "Add tracking")
        val action_track: StringResource get() = StringResource("action_track", "Track")
        val unread: StringResource get() = StringResource("unread", "Unread")
        val reading: StringResource get() = StringResource("reading", "Reading")
        val completed: StringResource get() = StringResource("completed", "Completed")
        val dropped: StringResource get() = StringResource("dropped", "Dropped")
        val on_hold: StringResource get() = StringResource("on_hold", "On hold")
        val paused: StringResource get() = StringResource("paused", "Paused")
        val plan_to_read: StringResource get() = StringResource("plan_to_read", "Plan to read")
        val considering: StringResource get() = StringResource("considering", "Considering")
        val repeating: StringResource get() = StringResource("repeating", "Rereading")
        val reading_list: StringResource get() = StringResource("reading_list", "Reading List")
        val wish_list: StringResource get() = StringResource("wish_list", "Wish List")
        val complete_list: StringResource get() = StringResource("complete_list", "Complete List")
        val on_hold_list: StringResource get() = StringResource("on_hold_list", "On Hold List")
        val unfinished_list: StringResource get() = StringResource("unfinished_list", "Unfinished List")
        val score: StringResource get() = StringResource("score", "Score")
        val title: StringResource get() = StringResource("title", "Title")
        val status: StringResource get() = StringResource("status", "Status")
        val track_status: StringResource get() = StringResource("track_status", "Status")
        val track_started_reading_date: StringResource get() = StringResource(
            "track_started_reading_date",
            "Start date",
        )
        val track_finished_reading_date: StringResource get() = StringResource(
            "track_finished_reading_date",
            "Finish date",
        )
        val tracked_privately: StringResource get() = StringResource("tracked_privately", "Tracked privately")
        val action_toggle_private_on: StringResource get() = StringResource(
            "action_toggle_private_on",
            "Track privately",
        )
        val action_toggle_private_off: StringResource get() = StringResource(
            "action_toggle_private_off",
            "Track publicly",
        )
        val track_type: StringResource get() = StringResource("track_type", "Type")
        val error_no_match: StringResource get() = StringResource("error_no_match", "No match found")
        val track_error: StringResource get() = StringResource("track_error", "%1\$s error: %2\$s")
        val track_remove_date_conf_title: StringResource get() = StringResource(
            "track_remove_date_conf_title",
            "Remove date?",
        )
        val track_remove_start_date_conf_text: StringResource get() = StringResource(
            "track_remove_start_date_conf_text",
            "This will remove your previously selected start date from %s",
        )
        val track_remove_finish_date_conf_text: StringResource get() = StringResource(
            "track_remove_finish_date_conf_text",
            "This will remove your previously selected finish date from %s",
        )
        val track_delete_title: StringResource get() = StringResource("track_delete_title", "Remove %s tracking?")
        val track_delete_text: StringResource get() = StringResource(
            "track_delete_text",
            "This will remove the tracking locally.",
        )
        val track_delete_remote_text: StringResource get() = StringResource(
            "track_delete_remote_text",
            "Also remove from %s",
        )
        val error_category_exists: StringResource get() = StringResource(
            "error_category_exists",
            "A category with this name already exists!",
        )
        val dialog_with_checkbox_remove_description: StringResource get() = StringResource(
            "dialog_with_checkbox_remove_description",
            "This will remove the read date of this chapter. Are you sure?",
        )
        val dialog_with_checkbox_reset: StringResource get() = StringResource(
            "dialog_with_checkbox_reset",
            "Reset all chapters for this entry",
        )
        val picture_saved: StringResource get() = StringResource("picture_saved", "Picture saved")
        val error_saving_picture: StringResource get() = StringResource("error_saving_picture", "Error saving picture")
        val custom_filter: StringResource get() = StringResource("custom_filter", "Custom filter")
        val set_as_cover: StringResource get() = StringResource("set_as_cover", "Set as cover")
        val cover_updated: StringResource get() = StringResource("cover_updated", "Cover updated")
        val share_page_info: StringResource get() = StringResource("share_page_info", "%1\$s: %2\$s, page %3\$d")
        val chapter_progress: StringResource get() = StringResource("chapter_progress", "Page: %1\$d")
        val no_next_chapter: StringResource get() = StringResource("no_next_chapter", "Next chapter not found")
        val decode_image_error: StringResource get() = StringResource(
            "decode_image_error",
            "The image couldn\\'t be loaded",
        )
        val confirm_set_image_as_cover: StringResource get() = StringResource(
            "confirm_set_image_as_cover",
            "Use this image as cover art?",
        )
        val pref_category_for_this_series: StringResource get() = StringResource(
            "pref_category_for_this_series",
            "For this series",
        )
        val viewer: StringResource get() = StringResource("viewer", "Reading mode")
        val transition_finished: StringResource get() = StringResource("transition_finished", "Finished:")
        val transition_current: StringResource get() = StringResource("transition_current", "Current:")
        val transition_next: StringResource get() = StringResource("transition_next", "Next:")
        val transition_previous: StringResource get() = StringResource("transition_previous", "Previous:")
        val transition_no_next: StringResource get() = StringResource("transition_no_next", "There\\'s no next chapter")
        val transition_no_previous: StringResource get() = StringResource(
            "transition_no_previous",
            "There\\'s no previous chapter",
        )
        val transition_pages_loading: StringResource get() = StringResource(
            "transition_pages_loading",
            "Loading pages…",
        )
        val transition_pages_error: StringResource get() = StringResource(
            "transition_pages_error",
            "Failed to load pages: %1\$s",
        )
        val page_list_empty_error: StringResource get() = StringResource("page_list_empty_error", "No pages found")
        val loader_not_implemented_error: StringResource get() = StringResource(
            "loader_not_implemented_error",
            "Source not found",
        )
        val updating_library: StringResource get() = StringResource("updating_library", "Updating library")
        val update_already_running: StringResource get() = StringResource(
            "update_already_running",
            "An update is already running",
        )
        val updates_last_update_info: StringResource get() = StringResource(
            "updates_last_update_info",
            "Library last updated: %s",
        )
        val updates_last_update_info_just_now: StringResource get() = StringResource(
            "updates_last_update_info_just_now",
            "Just now",
        )
        val relative_time_span_never: StringResource get() = StringResource("relative_time_span_never", "Never")
        val action_view_upcoming: StringResource get() = StringResource("action_view_upcoming", "View Upcoming Updates")
        val action_filter_excluded_scanlators: StringResource get() = StringResource(
            "action_filter_excluded_scanlators",
            "Filter excluded scanlators",
        )
        val pref_filter_update_categories_details: StringResource get() = StringResource(
            "pref_filter_update_categories_details",
            "Updates in excluded categories will not be shown even if they are also in any included categories.",
        )
        val upcoming_guide: StringResource get() = StringResource("upcoming_guide", "Upcoming Guide")
        val upcoming_calendar_next: StringResource get() = StringResource("upcoming_calendar_next", "Next Month")
        val upcoming_calendar_prev: StringResource get() = StringResource("upcoming_calendar_prev", "Previous Month")
        val pref_filter_upcoming_categories_details: StringResource get() = StringResource(
            "pref_filter_upcoming_categories_details",
            "Titles in excluded categories are not shown, even if they are also in any of the included categories.",
        )
        val recent_manga_time: StringResource get() = StringResource("recent_manga_time", "Ch. %1\$s - %2\$s")
        val pref_clear_history: StringResource get() = StringResource("pref_clear_history", "Clear history")
        val clear_history_completed: StringResource get() = StringResource("clear_history_completed", "History deleted")
        val clear_history_confirmation: StringResource get() = StringResource(
            "clear_history_confirmation",
            "Are you sure? All history will be lost.",
        )
        val source_empty_screen: StringResource get() = StringResource("source_empty_screen", "No source found")
        val source_filter_empty_screen: StringResource get() = StringResource(
            "source_filter_empty_screen",
            "No installed source found",
        )
        val migration_help_guide: StringResource get() = StringResource(
            "migration_help_guide",
            "Source migration guide",
        )
        val migration_dialog_what_to_include: StringResource get() = StringResource(
            "migration_dialog_what_to_include",
            "Select data to include",
        )
        val migration_selection_prompt: StringResource get() = StringResource(
            "migration_selection_prompt",
            "Select a source to migrate from",
        )
        val migrate: StringResource get() = StringResource("migrate", "Migrate")
        val copy: StringResource get() = StringResource("copy", "Copy")
        val empty_screen: StringResource get() = StringResource("empty_screen", "Well, this is awkward")
        val not_installed: StringResource get() = StringResource("not_installed", "Not installed")
        val crash_screen_title: StringResource get() = StringResource("crash_screen_title", "Whoops!")
        val crash_screen_description: StringResource get() = StringResource(
            "crash_screen_description",
            "%s ran into an unexpected error. We suggest you share the crash logs in our support channel on Discord.",
        )
        val crash_screen_restart_application: StringResource get() = StringResource(
            "crash_screen_restart_application",
            "Restart the application",
        )
        val label_overview_section: StringResource get() = StringResource("label_overview_section", "Overview")
        val label_completed_titles: StringResource get() = StringResource("label_completed_titles", "Completed entries")
        val label_read_duration: StringResource get() = StringResource("label_read_duration", "Read duration")
        val label_titles_section: StringResource get() = StringResource("label_titles_section", "Entries")
        val label_titles_in_global_update: StringResource get() = StringResource(
            "label_titles_in_global_update",
            "In global update",
        )
        val label_total_chapters: StringResource get() = StringResource("label_total_chapters", "Total")
        val label_read_chapters: StringResource get() = StringResource("label_read_chapters", "Read")
        val label_tracker_section: StringResource get() = StringResource("label_tracker_section", "Trackers")
        val label_tracked_titles: StringResource get() = StringResource("label_tracked_titles", "Tracked entries")
        val label_mean_score: StringResource get() = StringResource("label_mean_score", "Mean score")
        val label_used: StringResource get() = StringResource("label_used", "Used")
        val not_applicable: StringResource get() = StringResource("not_applicable", "N/A")
        val day_short: StringResource get() = StringResource("day_short", "%dd")
        val hour_short: StringResource get() = StringResource("hour_short", "%dh")
        val minute_short: StringResource get() = StringResource("minute_short", "%dm")
        val seconds_short: StringResource get() = StringResource("seconds_short", "%ds")
        val download_insufficient_space: StringResource get() = StringResource(
            "download_insufficient_space",
            "Couldn\\'t download chapters due to low storage space",
        )
        val download_queue_size_warning: StringResource get() = StringResource(
            "download_queue_size_warning",
            "Warning: large bulk downloads may lead to sources becoming slower and/or blocking %s. Tap to learn more.",
        )
        val notification_updating_progress: StringResource get() = StringResource(
            "notification_updating_progress",
            "Updating library… (%s)",
        )
        val notification_size_warning: StringResource get() = StringResource(
            "notification_size_warning",
            "Large updates harm sources and may lead to slower updates and also increased battery usage. Tap to learn more.",
        )
        val notification_new_chapters: StringResource get() = StringResource(
            "notification_new_chapters",
            "New chapters found",
        )
        val notification_chapters_single: StringResource get() = StringResource(
            "notification_chapters_single",
            "Chapter %1\$s",
        )
        val notification_chapters_single_and_more: StringResource get() = StringResource(
            "notification_chapters_single_and_more",
            "Chapter %1\$s and %2\$d more",
        )
        val notification_chapters_multiple: StringResource get() = StringResource(
            "notification_chapters_multiple",
            "Chapters %1\$s",
        )
        val notification_cover_update_failed: StringResource get() = StringResource(
            "notification_cover_update_failed",
            "Failed to update cover",
        )
        val notification_first_add_to_library: StringResource get() = StringResource(
            "notification_first_add_to_library",
            "Please add the entry to your library before doing this",
        )
        val notification_update_error: StringResource get() = StringResource(
            "notification_update_error",
            "%1\$d update(s) failed",
        )
        val library_errors_help: StringResource get() = StringResource(
            "library_errors_help",
            "For help on how to fix library update errors, see %1\$s",
        )
        val skipped_reason_completed: StringResource get() = StringResource(
            "skipped_reason_completed",
            "Skipped because series is complete",
        )
        val skipped_reason_not_caught_up: StringResource get() = StringResource(
            "skipped_reason_not_caught_up",
            "Skipped because there are unread chapters",
        )
        val skipped_reason_not_started: StringResource get() = StringResource(
            "skipped_reason_not_started",
            "Skipped because no chapters are read",
        )
        val skipped_reason_not_always_update: StringResource get() = StringResource(
            "skipped_reason_not_always_update",
            "Skipped because series does not require updates",
        )
        val skipped_reason_not_in_release_period: StringResource get() = StringResource(
            "skipped_reason_not_in_release_period",
            "Skipped because no release was expected today",
        )
        val file_picker_error: StringResource get() = StringResource("file_picker_error", "No file picker app found")
        val file_picker_uri_permission_unsupported: StringResource get() = StringResource(
            "file_picker_uri_permission_unsupported",
            "Failed to acquire persistent folder access. The app may behave unexpectedly.",
        )
        val file_null_uri_error: StringResource get() = StringResource("file_null_uri_error", "No file selected")
        val update_check_confirm: StringResource get() = StringResource("update_check_confirm", "Download")
        val update_check_open: StringResource get() = StringResource("update_check_open", "Open on GitHub")
        val update_check_eol: StringResource get() = StringResource(
            "update_check_eol",
            "This Android version is no longer supported",
        )
        val update_check_no_new_updates: StringResource get() = StringResource(
            "update_check_no_new_updates",
            "No new updates available",
        )
        val update_check_notification_update_available: StringResource get() = StringResource(
            "update_check_notification_update_available",
            "New version available!",
        )
        val information_no_downloads: StringResource get() = StringResource("information_no_downloads", "No downloads")
        val information_no_recent: StringResource get() = StringResource("information_no_recent", "No recent updates")
        val information_no_recent_manga: StringResource get() = StringResource(
            "information_no_recent_manga",
            "Nothing read recently",
        )
        val information_empty_library: StringResource get() = StringResource(
            "information_empty_library",
            "Your library is empty",
        )
        val information_no_manga_category: StringResource get() = StringResource(
            "information_no_manga_category",
            "Category is empty",
        )
        val information_no_entries_found: StringResource get() = StringResource(
            "information_no_entries_found",
            "No entries found in this category",
        )
        val getting_started_guide: StringResource get() = StringResource(
            "getting_started_guide",
            "Getting started guide",
        )
        val information_empty_category: StringResource get() = StringResource(
            "information_empty_category",
            "You have no categories. Tap the plus button to create one for organizing your library.",
        )
        val information_empty_category_dialog: StringResource get() = StringResource(
            "information_empty_category_dialog",
            "You don\\'t have any categories yet.",
        )
        val information_cloudflare_bypass_failure: StringResource get() = StringResource(
            "information_cloudflare_bypass_failure",
            "Failed to bypass Cloudflare",
        )
        val information_cloudflare_help: StringResource get() = StringResource(
            "information_cloudflare_help",
            "Tap here for help with Cloudflare",
        )
        val information_required_plain: StringResource get() = StringResource("information_required_plain", "*required")
        val information_webview_required: StringResource get() = StringResource(
            "information_webview_required",
            "WebView is required for the app to function",
        )
        val information_webview_outdated: StringResource get() = StringResource(
            "information_webview_outdated",
            "Please update the WebView app for better compatibility",
        )
        val information_webview_crashed: StringResource get() = StringResource(
            "information_webview_crashed",
            "WebView stopped working and the page was closed",
        )
        val chapter_settings_updated: StringResource get() = StringResource(
            "chapter_settings_updated",
            "Updated default chapter settings",
        )
        val download_notifier_downloader_title: StringResource get() = StringResource(
            "download_notifier_downloader_title",
            "Downloader",
        )
        val download_notifier_title_error: StringResource get() = StringResource(
            "download_notifier_title_error",
            "Error",
        )
        val download_notifier_unknown_error: StringResource get() = StringResource(
            "download_notifier_unknown_error",
            "Could not download chapter due to unexpected error",
        )
        val download_notifier_text_only_wifi: StringResource get() = StringResource(
            "download_notifier_text_only_wifi",
            "No Wi-Fi connection available",
        )
        val download_notifier_no_network: StringResource get() = StringResource(
            "download_notifier_no_network",
            "No network connection available",
        )
        val download_notifier_download_paused: StringResource get() = StringResource(
            "download_notifier_download_paused",
            "Downloads paused",
        )
        val download_notifier_cache_renewal: StringResource get() = StringResource(
            "download_notifier_cache_renewal",
            "Checking downloads",
        )
        val channel_common: StringResource get() = StringResource("channel_common", "Common")
        val channel_progress: StringResource get() = StringResource("channel_progress", "Progress")
        val channel_complete: StringResource get() = StringResource("channel_complete", "Complete")
        val channel_errors: StringResource get() = StringResource("channel_errors", "Errors")
        val channel_new_chapters: StringResource get() = StringResource("channel_new_chapters", "Chapter updates")
        val channel_ext_updates: StringResource get() = StringResource("channel_ext_updates", "Extension updates")
        val spen_previous_page: StringResource get() = StringResource("spen_previous_page", "Previous page")
        val spen_next_page: StringResource get() = StringResource("spen_next_page", "Next page")
        val appwidget_updates_description: StringResource get() = StringResource(
            "appwidget_updates_description",
            "See your recently updated library entries",
        )
        val appwidget_unavailable_locked: StringResource get() = StringResource(
            "appwidget_unavailable_locked",
            "Widget not available when app lock is enabled",
        )
        val remove_manga: StringResource get() = StringResource(
            "remove_manga",
            "You are about to remove \\\"%s\\\" from your library",
        )
        val exception_http: StringResource get() = StringResource("exception_http", "HTTP %d, check website in WebView")
        val exception_offline: StringResource get() = StringResource("exception_offline", "No Internet connection")
        val exception_unknown_host: StringResource get() = StringResource(
            "exception_unknown_host",
            "Couldn\\'t reach %s",
        )
        val notes_placeholder: StringResource get() = StringResource("notes_placeholder", "Enjoyed the part where…")
        val supportUsScreen_perks: StringResource get() = StringResource(
            "supportUsScreen.perks",
            "Patrons get access to exclusive channels, with more perks to come.",
        )
        val supportUsScreen_donationPlatform_patreon: StringResource get() = StringResource(
            "supportUsScreen.donationPlatform.patreon",
            "Patreon (preferred)",
        )
        val supportUsScreen_donationPlatform_opencollective: StringResource get() = StringResource(
            "supportUsScreen.donationPlatform.opencollective",
            "OpenCollective",
        )
        val supportUsScreen_currentlySupportedBy: StringResource get() = StringResource(
            "supportUsScreen.currentlySupportedBy",
            "Animetail is currently backed by %d+ patrons. We want to thank each and everyone of you. Let's make Animetail even better together.",
        )
        val supportUsScreen_contactForDetailsMessage: StringResource get() = StringResource(
            "supportUsScreen.contactForDetailsMessage",
            "For alternative options or any related questions, join our Discord server.",
        )
        val supportUsScreen_contactPlatform: StringResource get() = StringResource(
            "supportUsScreen.contactPlatform",
            "Discord",
        )
        val donationCampaign_title: StringResource get() = StringResource("donationCampaign.title", "Enjoying the app?")
        val donationCampaign_paragraph1: StringResource get() = StringResource(
            "donationCampaign.paragraph1",
            "Hi! I’m the main developer behind Animetail, and I’d like to ask you to consider supporting its development financially. With enough support, I’ll be able to work on Animetail full-time and focus on long-standing issues as well as highly requested features.",
        )
        val donationCampaign_paragraph2: StringResource get() = StringResource(
            "donationCampaign.paragraph2",
            "You can donate through either Patreon (preferred) or OpenCollective. If you have questions or would like to support using alternative methods, feel free to reach out to me through Animetail's Discord server.",
        )
        val donationCampaign_paragraph3: StringResource get() = StringResource(
            "donationCampaign.paragraph3",
            "Regardless, Animetail will continue to be maintained by me and the volunteers, and it will stay open source.",
        )
        val donationCampaign_contactPlatform: StringResource get() = StringResource(
            "donationCampaign.contactPlatform",
            "Discord",
        )
        val donationCampaign_dismiss: StringResource get() = StringResource("donationCampaign.dismiss", "Dismiss")
        val migrationConfigScreen_selectedHeader: StringResource get() = StringResource(
            "migrationConfigScreen.selectedHeader",
            "Selected",
        )
        val migrationConfigScreen_availableHeader: StringResource get() = StringResource(
            "migrationConfigScreen.availableHeader",
            "Available",
        )
        val migrationConfigScreen_selectAllLabel: StringResource get() = StringResource(
            "migrationConfigScreen.selectAllLabel",
            "Select all",
        )
        val migrationConfigScreen_selectNoneLabel: StringResource get() = StringResource(
            "migrationConfigScreen.selectNoneLabel",
            "Select none",
        )
        val migrationConfigScreen_selectEnabledLabel: StringResource get() = StringResource(
            "migrationConfigScreen.selectEnabledLabel",
            "Select enabled sources",
        )
        val migrationConfigScreen_selectPinnedLabel: StringResource get() = StringResource(
            "migrationConfigScreen.selectPinnedLabel",
            "Select pinned sources",
        )
        val migrationConfigScreen_continueButtonText: StringResource get() = StringResource(
            "migrationConfigScreen.continueButtonText",
            "Continue",
        )
        val migrationConfigScreen_dataToMigrateHeader: StringResource get() = StringResource(
            "migrationConfigScreen.dataToMigrateHeader",
            "Data to migrate",
        )
        val migrationConfigScreen_removeDownloadsTitle: StringResource get() = StringResource(
            "migrationConfigScreen.removeDownloadsTitle",
            "Delete downloads of current entry after migration",
        )
        val migrationConfigScreen_additionalSearchQueryLabel: StringResource get() = StringResource(
            "migrationConfigScreen.additionalSearchQueryLabel",
            "Additional keywords (optional)",
        )
        val migrationConfigScreen_additionalSearchQuerySupportingText: StringResource get() = StringResource(
            "migrationConfigScreen.additionalSearchQuerySupportingText",
            "Helps narrow down search results by adding additional keywords",
        )
        val migrationConfigScreen_hideUnmatchedTitle: StringResource get() = StringResource(
            "migrationConfigScreen.hideUnmatchedTitle",
            "Hide entries without a match",
        )
        val migrationConfigScreen_hideWithoutUpdatesTitle: StringResource get() = StringResource(
            "migrationConfigScreen.hideWithoutUpdatesTitle",
            "Hide entries without newer updates",
        )
        val migrationConfigScreen_hideWithoutUpdatesSubtitle: StringResource get() = StringResource(
            "migrationConfigScreen.hideWithoutUpdatesSubtitle",
            "Only show entry if the match has additional updates",
        )
        val migrationConfigScreen_enhancedOptionsWarning: StringResource get() = StringResource(
            "migrationConfigScreen.enhancedOptionsWarning",
            "These options are slow and dangerous and may lead to restrictions from sources",
        )
        val migrationConfigScreen_deepSearchModeTitle: StringResource get() = StringResource(
            "migrationConfigScreen.deepSearchModeTitle",
            "Advanced search mode",
        )
        val migrationConfigScreen_deepSearchModeSubtitle: StringResource get() = StringResource(
            "migrationConfigScreen.deepSearchModeSubtitle",
            "Breaks down the title into keywords for a wider search",
        )
        val migrationConfigScreen_prioritizeByChaptersTitle: StringResource get() = StringResource(
            "migrationConfigScreen.prioritizeByChaptersTitle",
            "Match based on update count",
        )
        val migrationConfigScreen_prioritizeByChaptersSubtitle: StringResource get() = StringResource(
            "migrationConfigScreen.prioritizeByChaptersSubtitle",
            "If enabled, chooses the match furthest ahead. Otherwise, picks the first match by source priority.",
        )
        val migrationListScreenTitle: StringResource get() = StringResource("migrationListScreenTitle", "Migration")
        val migrationListScreenTitleWithProgress: StringResource get() = StringResource(
            "migrationListScreenTitleWithProgress",
            "Migration (%1\$d/%2\$d)",
        )
        val migrationListScreen_copyActionLabel: StringResource get() = StringResource(
            "migrationListScreen.copyActionLabel",
            "Copy",
        )
        val migrationListScreen_migrateActionLabel: StringResource get() = StringResource(
            "migrationListScreen.migrateActionLabel",
            "Migrate",
        )
        val migrationListScreen_noMatchFoundText: StringResource get() = StringResource(
            "migrationListScreen.noMatchFoundText",
            "No alternatives found",
        )
        val migrationListScreen_latestChapterLabel: StringResource get() = StringResource(
            "migrationListScreen.latestChapterLabel",
            "Latest: %1\$s",
        )
        val migrationListScreen_unknownLatestChapter: StringResource get() = StringResource(
            "migrationListScreen.unknownLatestChapter",
            "Unknown",
        )
        val migrationListScreen_searchManuallyActionLabel: StringResource get() = StringResource(
            "migrationListScreen.searchManuallyActionLabel",
            "Search manually",
        )
        val migrationListScreen_skipActionLabel: StringResource get() = StringResource(
            "migrationListScreen.skipActionLabel",
            "Don\\'t migrate",
        )
        val migrationListScreen_migrateNowActionLabel: StringResource get() = StringResource(
            "migrationListScreen.migrateNowActionLabel",
            "Migrate now",
        )
        val migrationListScreen_copyNowActionLabel: StringResource get() = StringResource(
            "migrationListScreen.copyNowActionLabel",
            "Copy now",
        )
        val migrationListScreen_exitDialogTitle: StringResource get() = StringResource(
            "migrationListScreen.exitDialogTitle",
            "Stop migrating?",
        )
        val migrationListScreen_exitDialog_stopLabel: StringResource get() = StringResource(
            "migrationListScreen.exitDialog.stopLabel",
            "Stop",
        )
        val migrationListScreen_exitDialog_cancelLabel: StringResource get() = StringResource(
            "migrationListScreen.exitDialog.cancelLabel",
            "Cancel",
        )
        val migrationListScreen_migrateDialog_copyLabel: StringResource get() = StringResource(
            "migrationListScreen.migrateDialog.copyLabel",
            "Copy",
        )
        val migrationListScreen_migrateDialog_migrateLabel: StringResource get() = StringResource(
            "migrationListScreen.migrateDialog.migrateLabel",
            "Migrate",
        )
        val migrationListScreen_migrateDialog_cancelLabel: StringResource get() = StringResource(
            "migrationListScreen.migrateDialog.cancelLabel",
            "Cancel",
        )
        val migrationListScreen_progressDialog_cancelLabel: StringResource get() = StringResource(
            "migrationListScreen.progressDialog.cancelLabel",
            "Cancel",
        )
        val migrationListScreen_matchWithoutChapterToast: StringResource get() = StringResource(
            "migrationListScreen.matchWithoutChapterToast",
            "No updates found, this entry cannot be used for migration",
        )
    }

    object plurals : ResourceContainer<PluralsResource> {
        val lock_after_mins: PluralsResource get() = PluralsResource("lock_after_mins")
        val relative_time: PluralsResource get() = PluralsResource("relative_time")
        val upcoming_relative_time: PluralsResource get() = PluralsResource("upcoming_relative_time")
        val num_categories: PluralsResource get() = PluralsResource("num_categories")
        val next_unread_chapters: PluralsResource get() = PluralsResource("next_unread_chapters")
        val restore_completed_message: PluralsResource get() = PluralsResource("restore_completed_message")
        val download_queue_summary: PluralsResource get() = PluralsResource("download_queue_summary")
        val day: PluralsResource get() = PluralsResource("day")
        val pref_pages: PluralsResource get() = PluralsResource("pref_pages")
        val missing_chapters: PluralsResource get() = PluralsResource("missing_chapters")
        val manga_num_chapters: PluralsResource get() = PluralsResource("manga_num_chapters")
        val download_amount: PluralsResource get() = PluralsResource("download_amount")
        val num_trackers: PluralsResource get() = PluralsResource("num_trackers")
        val missing_chapters_warning: PluralsResource get() = PluralsResource("missing_chapters_warning")
        val notification_new_chapters_summary: PluralsResource get() = PluralsResource(
            "notification_new_chapters_summary",
        )
        val notification_chapters_generic: PluralsResource get() = PluralsResource("notification_chapters_generic")
        val notification_chapters_multiple_and_more: PluralsResource get() = PluralsResource(
            "notification_chapters_multiple_and_more",
        )
        val update_check_notification_ext_updates: PluralsResource get() = PluralsResource(
            "update_check_notification_ext_updates",
        )
        val num_repos: PluralsResource get() = PluralsResource("num_repos")
        val migrationListScreen_migrateDialog_migrateTitle: PluralsResource get() = PluralsResource(
            "migrationListScreen.migrateDialog.migrateTitle",
        )
        val migrationListScreen_migrateDialog_copyTitle: PluralsResource get() = PluralsResource(
            "migrationListScreen.migrateDialog.copyTitle",
        )
        val migrationListScreen_migrateDialog_skipText: PluralsResource get() = PluralsResource(
            "migrationListScreen.migrateDialog.skipText",
        )
        val notification_update_error: PluralsResource get() = PluralsResource("notification_update_error")
    }
}
