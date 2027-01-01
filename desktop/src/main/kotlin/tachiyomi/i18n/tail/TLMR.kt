package tachiyomi.i18n.tail

import dev.icerock.moko.resources.PluralsResource
import dev.icerock.moko.resources.ResourceContainer
import dev.icerock.moko.resources.StringResource

@Suppress("ktlint:standard:class-naming")
object TLMR {
    object strings : ResourceContainer<StringResource> {
        val app_cast_id: StringResource get() = StringResource("app_cast_id", "CC1AD845")
        val media_route_menu_title: StringResource get() = StringResource("media_route_menu_title", "EXTEND")
        val tracking_status: StringResource get() = StringResource("tracking_status", "Tracking status")
        val tag: StringResource get() = StringResource("tag", "Tags")
        val ungrouped: StringResource get() = StringResource("ungrouped", "Ungrouped")
        val not_tracked: StringResource get() = StringResource("not_tracked", "Not tracked")
        val group: StringResource get() = StringResource("group", "Group")
        val anime_library_group_updates: StringResource get() = StringResource(
            "anime_library_group_updates",
            "Anime Library dynamic category updates",
        )
        val manga_library_group_updates: StringResource get() = StringResource(
            "manga_library_group_updates",
            "Manga Library dynamic category updates",
        )
        val library_group_updates_global: StringResource get() = StringResource(
            "library_group_updates_global",
            "Always launch global updates",
        )
        val library_group_updates_all_but_ungrouped: StringResource get() = StringResource(
            "library_group_updates_all_but_ungrouped",
            "Launch global updates only for ungrouped, category updates for others",
        )
        val library_group_updates_all: StringResource get() = StringResource(
            "library_group_updates_all",
            "Launch category updates all the time",
        )
        val reset_tags: StringResource get() = StringResource("reset_tags", "Reset Tags")
        val add_tag: StringResource get() = StringResource("add_tag", "Add Tag")
        val title_hint: StringResource get() = StringResource("title_hint", "Title: %1\$s")
        val description_hint: StringResource get() = StringResource("description_hint", "Description: %1\$s")
        val author_hint: StringResource get() = StringResource("author_hint", "Author: %1\$s")
        val artist_hint: StringResource get() = StringResource("artist_hint", "Artist: %1\$s")
        val custom_entry_info: StringResource get() = StringResource("custom_entry_info", "Custom entry info")
        val reset_info: StringResource get() = StringResource("reset_info", "Reset Info")
        val pref_show_downloaded_episode_file_size: StringResource get() = StringResource(
            "pref_show_downloaded_episode_file_size",
            "Show downloaded episode file size",
        )
        val pref_category_fork: StringResource get() = StringResource("pref_category_fork", "Fork Settings")
        val action_edit_info: StringResource get() = StringResource("action_edit_info", "Edit info")
        val action_display_comfortable_grid_panorama: StringResource get() = StringResource(
            "action_display_comfortable_grid_panorama",
            "Panorama comfortable grid",
        )
        val action_bulk_select: StringResource get() = StringResource("action_bulk_select", "Bulk selection mode")
        val special_services: StringResource get() = StringResource("special_services", "Special Services")
        val pref_category_connections: StringResource get() = StringResource("pref_category_connections", "Connections")
        val pref_connections_summary: StringResource get() = StringResource(
            "pref_connections_summary",
            "Discord, more to come..",
        )
        val connections_info: StringResource get() = StringResource(
            "connections_info",
            "Special Services that are unique to Animetail and enhance the way you use the app",
        )
        val connections_discord: StringResource get() = StringResource("connections_discord", "Discord")
        val connections_discord_info: StringResource get() = StringResource(
            "connections_discord_info",
            "This Discord Service works through token logging. Use at your own risk. Your token is stored locally and Animetail does not share it anywhere else",
        )
        val pref_discord_rpc: StringResource get() = StringResource("pref_discord_rpc", "Discord Rich Presence")
        val show_chapters_titles_title: StringResource get() = StringResource(
            "show_chapters_titles_title",
            "Show Episodes/Chapters Titles",
        )
        val show_chapters_titles_subtitle: StringResource get() = StringResource(
            "show_chapters_titles_subtitle",
            "Show the title of the episode/chapter you are reading",
        )
        val pref_enable_discord_rpc: StringResource get() = StringResource(
            "pref_enable_discord_rpc",
            "Enable Discord Rich Presence",
        )
        val pref_discord_status: StringResource get() = StringResource("pref_discord_status", "Discord Status")
        val pref_discord_dnd: StringResource get() = StringResource("pref_discord_dnd", "⛔ Do Not Disturb")
        val pref_discord_idle: StringResource get() = StringResource("pref_discord_idle", "🌙 Idle")
        val pref_discord_online: StringResource get() = StringResource("pref_discord_online", "🟢 Online")
        val pref_category_discord_incognito: StringResource get() = StringResource(
            "pref_category_discord_incognito",
            "RPC Incognito",
        )
        val pref_discord_incognito: StringResource get() = StringResource(
            "pref_discord_incognito",
            "Discord Incognito mode",
        )
        val pref_discord_incognito_summary: StringResource get() = StringResource(
            "pref_discord_incognito_summary",
            "Overridden when Incognito Mode is enabled",
        )
        val pref_discord_incognito_categories_details: StringResource get() = StringResource(
            "pref_discord_incognito_categories_details",
            "Entries in included categories will not be displayed in Discord",
        )
        val discord_accounts: StringResource get() = StringResource("discord_accounts", "Discord Accounts")
        val active_account: StringResource get() = StringResource("active_account", "Active Account")
        val no_accounts_found: StringResource get() = StringResource("no_accounts_found", "No accounts found")
        val browsing: StringResource get() = StringResource("browsing", "Browsing")
        val scrolling: StringResource get() = StringResource("scrolling", "Scrolling through")
        val messing: StringResource get() = StringResource("messing", "Messing around with")
        val video: StringResource get() = StringResource("video", "Video")
        val comic: StringResource get() = StringResource("comic", "Comic")
        val install_amnis: StringResource get() = StringResource("install_amnis", "Amnis Player needs to be installed")
        val pref_category_torrentserver: StringResource get() = StringResource(
            "pref_category_torrentserver",
            "TorrentServer Preferences",
        )
        val pref_torrentserver_port: StringResource get() = StringResource(
            "pref_torrentserver_port",
            "TorrentServer Port",
        )
        val torrentserver_is_running: StringResource get() = StringResource(
            "torrentserver_is_running",
            "Torrent Server is running",
        )
        val pref_torrent_trackers: StringResource get() = StringResource("pref_torrent_trackers", "Torrent Trackers")
        val pref_reset_torrent_trackers_string: StringResource get() = StringResource(
            "pref_reset_torrent_trackers_string",
            "Reset default torrent trackers string",
        )
        val pref_page_preload_amount: StringResource get() = StringResource(
            "pref_page_preload_amount",
            "Page preload amount",
        )
        val preserve_reading_position: StringResource get() = StringResource(
            "preserve_reading_position",
            "Preserve reading position on read entries",
        )
        val reader_bottom_buttons: StringResource get() = StringResource(
            "reader_bottom_buttons",
            "Reader Bottom Buttons",
        )
        val reader_bottom_buttons_summary: StringResource get() = StringResource(
            "reader_bottom_buttons_summary",
            "Customize what buttons appear at the bottom of the reader",
        )
        val action_set_first_page_cover: StringResource get() = StringResource(
            "action_set_first_page_cover",
            "Set first page as cover",
        )
        val action_set_second_page_cover: StringResource get() = StringResource(
            "action_set_second_page_cover",
            "Set second page as cover",
        )
        val action_save_first_page: StringResource get() = StringResource("action_save_first_page", "Save first page")
        val action_save_second_page: StringResource get() = StringResource(
            "action_save_second_page",
            "Save second page",
        )
        val action_share_first_page: StringResource get() = StringResource(
            "action_share_first_page",
            "Share first page",
        )
        val action_share_second_page: StringResource get() = StringResource(
            "action_share_second_page",
            "Share second page",
        )
        val action_save_combined_page: StringResource get() = StringResource(
            "action_save_combined_page",
            "Save combined page",
        )
        val action_share_combined_page: StringResource get() = StringResource(
            "action_share_combined_page",
            "Share combined page",
        )
        val share_pages_info: StringResource get() = StringResource("share_pages_info", "%1\$s: %2\$s, pages %3\$s")
        val page_layout: StringResource get() = StringResource("page_layout", "Page layout")
        val shift_double_pages: StringResource get() = StringResource("shift_double_pages", "Shift one page over")
        val double_pages: StringResource get() = StringResource("double_pages", "Double pages")
        val single_page: StringResource get() = StringResource("single_page", "Single page")
        val automatic_orientation: StringResource get() = StringResource(
            "automatic_orientation",
            "Automatic (based on orientation)",
        )
        val automatic_can_still_switch: StringResource get() = StringResource(
            "automatic_can_still_switch",
            "While using automatic page layout, you can still switch between layouts while reading without overriding this setting",
        )
        val invert_double_pages: StringResource get() = StringResource("invert_double_pages", "Invert double pages")
        val center_margin: StringResource get() = StringResource("center_margin", "Center Margin")
        val center_margin_none: StringResource get() = StringResource("center_margin_none", "None")
        val center_margin_double_page: StringResource get() = StringResource(
            "center_margin_double_page",
            "Add to double Page",
        )
        val center_margin_wide_page: StringResource get() = StringResource(
            "center_margin_wide_page",
            "Add to wide Page",
        )
        val center_margin_double_and_wide_page: StringResource get() = StringResource(
            "center_margin_double_and_wide_page",
            "Add to both",
        )
        val pref_center_margin: StringResource get() = StringResource("pref_center_margin", "Center margin type")
        val pref_center_margin_summary: StringResource get() = StringResource(
            "pref_center_margin_summary",
            "Insert spacer to accommodate deadspace on foldable devices.",
        )
        val pref_custom_color: StringResource get() = StringResource("pref_custom_color", "Custom Color Picker")
        val custom_color_description: StringResource get() = StringResource(
            "custom_color_description",
            "Pick a color for the custom Theme",
        )
        val theme_custom: StringResource get() = StringResource("theme_custom", "Custom Theme")
        val label_sync: StringResource get() = StringResource("label_sync", "Sync")
        val label_triggers: StringResource get() = StringResource("label_triggers", "Triggers")
        val pref_backup_and_sync_summary: StringResource get() = StringResource(
            "pref_backup_and_sync_summary",
            "Manual & automatic backups and sync",
        )
        val update_30min: StringResource get() = StringResource("update_30min", "Every 30 minutes")
        val update_1hour: StringResource get() = StringResource("update_1hour", "Every hour")
        val update_3hour: StringResource get() = StringResource("update_3hour", "Every 3 hours")
        val sync_error: StringResource get() = StringResource("sync_error", "Syncing library failed")
        val sync_complete: StringResource get() = StringResource("sync_complete", "Syncing library complete")
        val sync_in_progress: StringResource get() = StringResource("sync_in_progress", "Sync is already in progress")
        val pref_sync_host: StringResource get() = StringResource("pref_sync_host", "Host")
        val pref_sync_host_summ: StringResource get() = StringResource(
            "pref_sync_host_summ",
            "Enter the host address for synchronizing your library",
        )
        val pref_sync_api_key: StringResource get() = StringResource("pref_sync_api_key", "API key")
        val pref_sync_api_key_summ: StringResource get() = StringResource(
            "pref_sync_api_key_summ",
            "Enter the API key to synchronize your library",
        )
        val pref_sync_now_group_title: StringResource get() = StringResource(
            "pref_sync_now_group_title",
            "Sync Actions",
        )
        val pref_sync_now: StringResource get() = StringResource("pref_sync_now", "Sync now")
        val pref_sync_confirmation_title: StringResource get() = StringResource(
            "pref_sync_confirmation_title",
            "Sync confirmation",
        )
        val pref_sync_now_subtitle: StringResource get() = StringResource(
            "pref_sync_now_subtitle",
            "Initiate immediate synchronization of your data",
        )
        val pref_sync_confirmation_message: StringResource get() = StringResource(
            "pref_sync_confirmation_message",
            "Syncing will overwrite your local library with the remote library. Are you sure you want to continue?",
        )
        val pref_sync_service: StringResource get() = StringResource("pref_sync_service", "Service")
        val pref_sync_service_summ: StringResource get() = StringResource(
            "pref_sync_service_summ",
            "Select the service to sync your library with",
        )
        val pref_sync_service_category: StringResource get() = StringResource("pref_sync_service_category", "Sync")
        val pref_sync_automatic_category: StringResource get() = StringResource(
            "pref_sync_automatic_category",
            "Automatic Synchronization",
        )
        val pref_sync_interval: StringResource get() = StringResource("pref_sync_interval", "Synchronization frequency")
        val pref_choose_what_to_sync: StringResource get() = StringResource(
            "pref_choose_what_to_sync",
            "Choose what to sync",
        )
        val success_reset_sync_timestamp: StringResource get() = StringResource(
            "success_reset_sync_timestamp",
            "Last sync timestamp reset",
        )
        val syncyomi: StringResource get() = StringResource("syncyomi", "SyncYomi")
        val sync_completed_message: StringResource get() = StringResource("sync_completed_message", "Done in %1\$s")
        val last_synchronization: StringResource get() = StringResource(
            "last_synchronization",
            "Last Synchronization: %1\$s",
        )
        val google_drive: StringResource get() = StringResource("google_drive", "Google Drive")
        val pref_google_drive_sign_in: StringResource get() = StringResource("pref_google_drive_sign_in", "Sign in")
        val google_drive_sign_in_success: StringResource get() = StringResource(
            "google_drive_sign_in_success",
            "Signed in successfully",
        )
        val google_drive_sign_in_failed: StringResource get() = StringResource(
            "google_drive_sign_in_failed",
            "Sign in failed",
        )
        val authentication: StringResource get() = StringResource("authentication", "Authentication")
        val pref_google_drive_purge_sync_data: StringResource get() = StringResource(
            "pref_google_drive_purge_sync_data",
            "Clear Sync Data from Google Drive",
        )
        val google_drive_sync_data_purged: StringResource get() = StringResource(
            "google_drive_sync_data_purged",
            "Sync data purged from Google Drive",
        )
        val google_drive_sync_data_not_found: StringResource get() = StringResource(
            "google_drive_sync_data_not_found",
            "No sync data found in Google Drive",
        )
        val google_drive_sync_data_purge_error: StringResource get() = StringResource(
            "google_drive_sync_data_purge_error",
            "Error purging sync data from Google Drive, Try to sign in again.",
        )
        val google_drive_login_success: StringResource get() = StringResource(
            "google_drive_login_success",
            "Logged in to Google Drive",
        )
        val google_drive_login_failed: StringResource get() = StringResource(
            "google_drive_login_failed",
            "Failed to log in to Google Drive: %s",
        )
        val google_drive_not_signed_in: StringResource get() = StringResource(
            "google_drive_not_signed_in",
            "Not signed in to Google Drive",
        )
        val error_uploading_sync_data: StringResource get() = StringResource(
            "error_uploading_sync_data",
            "Error uploading sync data to Google Drive",
        )
        val error_deleting_google_drive_lock_file: StringResource get() = StringResource(
            "error_deleting_google_drive_lock_file",
            "Error Deleting Google Drive Lock File",
        )
        val error_before_sync_gdrive: StringResource get() = StringResource(
            "error_before_sync_gdrive",
            "Error before sync: %s",
        )
        val pref_purge_confirmation_title: StringResource get() = StringResource(
            "pref_purge_confirmation_title",
            "Purge confirmation",
        )
        val pref_purge_confirmation_message: StringResource get() = StringResource(
            "pref_purge_confirmation_message",
            "Purging sync data will delete all your sync data from Google Drive. Are you sure you want to continue?",
        )
        val pref_sync_options: StringResource get() = StringResource("pref_sync_options", "Create sync triggers")
        val pref_sync_options_summ: StringResource get() = StringResource(
            "pref_sync_options_summ",
            "Can be used to set sync triggers",
        )
        val sync_on_chapter_read: StringResource get() = StringResource("sync_on_chapter_read", "Sync on Chapter Read")
        val sync_on_chapter_open: StringResource get() = StringResource("sync_on_chapter_open", "Sync on Chapter Open")
        val sync_on_episode_seen: StringResource get() = StringResource("sync_on_episode_seen", "Sync on Episode Seen")
        val sync_on_episode_open: StringResource get() = StringResource("sync_on_episode_open", "Sync on Episode Open")
        val sync_on_app_start: StringResource get() = StringResource("sync_on_app_start", "Sync on App Start")
        val sync_on_app_resume: StringResource get() = StringResource("sync_on_app_resume", "Sync on App Resume")
        val sync_on_library_update: StringResource get() = StringResource(
            "sync_on_library_update",
            "Sync before library update",
        )
        val sync_after_library_update: StringResource get() = StringResource(
            "sync_after_library_update",
            "Sync after library update",
        )
        val sync_library: StringResource get() = StringResource("sync_library", "Sync library")
        val extensions_page_need_refresh: StringResource get() = StringResource(
            "extensions_page_need_refresh",
            "Refresh extension page to update list.",
        )
        val pref_category_navbar: StringResource get() = StringResource("pref_category_navbar", "Navbar")
        val pref_hide_updates_button: StringResource get() = StringResource(
            "pref_hide_updates_button",
            "Show updates in the nav",
        )
        val pref_hide_history_button: StringResource get() = StringResource(
            "pref_hide_history_button",
            "Show history in the nav",
        )
        val pref_show_bottom_bar_labels: StringResource get() = StringResource(
            "pref_show_bottom_bar_labels",
            "Always show nav labels",
        )
        val select_tracker: StringResource get() = StringResource("select_tracker", "Select a tracker")
        val kitsu_rating_awful: StringResource get() = StringResource("kitsu_rating_awful", "Awful")
        val kitsu_rating_meh: StringResource get() = StringResource("kitsu_rating_meh", "Meh")
        val kitsu_rating_good: StringResource get() = StringResource("kitsu_rating_good", "Good")
        val kitsu_rating_great: StringResource get() = StringResource("kitsu_rating_great", "Great")
        val entry_not_tracked: StringResource get() = StringResource("entry_not_tracked", "Entry is not tracked.")
        val fill_from_tracker: StringResource get() = StringResource("fill_from_tracker", "Fill from tracker")
        val flare_solver_user_agent_update_success: StringResource get() = StringResource(
            "flare_solver_user_agent_update_success",
            "FlareSolverr is working. User agent updated. Please restart the app",
        )
        val flare_solver_update_user_agent_failed: StringResource get() = StringResource(
            "flare_solver_update_user_agent_failed",
            "FlareSolverr is not working. User agent not updated. Please check your settings",
        )
        val flare_solver_error: StringResource get() = StringResource(
            "flare_solver_error",
            "Error contacting FlareSolverr",
        )
        val flare_solver_error_webview: StringResource get() = StringResource(
            "flare_solver_error_webview",
            "Error resolving with WebView",
        )
        val pref_enable_flare_solverr: StringResource get() = StringResource(
            "pref_enable_flare_solverr",
            "Enable FlareSolverr",
        )
        val pref_enable_flare_solverr_summary: StringResource get() = StringResource(
            "pref_enable_flare_solverr_summary",
            "Use FlareSolverr to bypass Cloudflare\\'s anti-bot protection",
        )
        val pref_flare_solverr_url: StringResource get() = StringResource("pref_flare_solverr_url", "FlareSolverr URL")
        val pref_flare_solverr_url_summary: StringResource get() = StringResource(
            "pref_flare_solverr_url_summary",
            "URL of the FlareSolverr instance to use for example http://192.168.1.202:8191/v1",
        )
        val pref_flare_solverr_timeout: StringResource get() = StringResource(
            "pref_flare_solverr_timeout",
            "FlareSolverr Timeout",
        )
        val pref_flare_solverr_timeout_summary: StringResource get() = StringResource(
            "pref_flare_solverr_timeout_summary",
            "Maximum time to wait for a solution",
        )
        val pref_test_flare_solverr_and_update_user_agent: StringResource get() = StringResource(
            "pref_test_flare_solverr_and_update_user_agent",
            "Test FlareSolverr and update user agent",
        )
        val pref_test_flare_solverr_and_update_user_agent_summary: StringResource get() = StringResource(
            "pref_test_flare_solverr_and_update_user_agent_summary",
            "Test FlareSolverr to update the user agent. Only required once; then toggle as needed.",
        )
        val pref_category_cast: StringResource get() = StringResource("pref_category_cast", "Cast Settings")
        val pref_enable_cast: StringResource get() = StringResource("pref_enable_cast", "Enable or disable Cast")
        val action_cast: StringResource get() = StringResource("action_cast", "Send to Cast")
        val title_cast_quality: StringResource get() = StringResource("title_cast_quality", "Select Quality")
        val cast_not_connected: StringResource get() = StringResource("cast_not_connected", "Cast not connected")
        val cast_video_added_to_queue: StringResource get() = StringResource(
            "cast_video_added_to_queue",
            "Video added to queue",
        )
        val cast_error_loading: StringResource get() = StringResource("cast_error_loading", "Error loading video")
        val server_local_notification_serving: StringResource get() = StringResource(
            "server_local_notification_serving",
            "Serving downloaded episodes to the cast device",
        )
        val server_local_notification_channel_description: StringResource get() = StringResource(
            "server_local_notification_channel_description",
            "Local server notification channel",
        )
        val pref_category_castserver: StringResource get() = StringResource("pref_category_castserver", "Cast Server")
        val pref_cast_server_port: StringResource get() = StringResource("pref_cast_server_port", "Cast Server Port")
        val pref_cast_server_status: StringResource get() = StringResource("pref_cast_server_status", "Local server")
        val pref_cast_server_running: StringResource get() = StringResource(
            "pref_cast_server_running",
            "Running on port %1\$s. Tap to stop it",
        )
        val pref_cast_server_stopped: StringResource get() = StringResource(
            "pref_cast_server_stopped",
            "Stopped. It starts when a downloaded episode is cast, or tap to start it",
        )
        val pref_cast_server_auto_stop: StringResource get() = StringResource(
            "pref_cast_server_auto_stop",
            "Stop the local server when unused",
        )
        val pref_cast_server_auto_stop_summary: StringResource get() = StringResource(
            "pref_cast_server_auto_stop_summary",
            "Saves battery: it stops after 5 minutes without streaming and with no cast device connected",
        )
        val eh_autoscroll: StringResource get() = StringResource("eh_autoscroll", "Autoscroll")
        val eh_retry_all: StringResource get() = StringResource("eh_retry_all", "Retry all")
        val eh_boost_page: StringResource get() = StringResource("eh_boost_page", "Boost page")
        val eh_autoscroll_help: StringResource get() = StringResource("eh_autoscroll_help", "Autoscroll help")
        val eh_autoscroll_help_message: StringResource get() = StringResource(
            "eh_autoscroll_help_message",
            "Automatically scroll to the next page in the specified interval. Interval is specified in seconds.",
        )
        val eh_autoscroll_freq_invalid: StringResource get() = StringResource(
            "eh_autoscroll_freq_invalid",
            "Invalid frequency",
        )
        val eh_retry_all_help: StringResource get() = StringResource("eh_retry_all_help", "Retry all help")
        val eh_retry_all_help_message: StringResource get() = StringResource(
            "eh_retry_all_help_message",
            "Re-add all failed pages to the download queue.",
        )
        val eh_boost_page_help: StringResource get() = StringResource("eh_boost_page_help", "Boost page help")
        val eh_boost_page_help_message: StringResource get() = StringResource(
            "eh_boost_page_help_message",
            "Normally the downloader can only download a specific amount of pages at the same time. This means you can be waiting for a page to download but the downloader will not start downloading the page until it has a free download slot. Pressing \\'Boost page\\' will force the downloader to begin downloading the current page, regardless of whether or not there is an available slot.",
        )
        val eh_boost_page_invalid: StringResource get() = StringResource(
            "eh_boost_page_invalid",
            "This page cannot be boosted (invalid page)!",
        )
        val eh_boost_page_errored: StringResource get() = StringResource(
            "eh_boost_page_errored",
            "Page failed to load, press the retry button instead!",
        )
        val eh_boost_page_downloading: StringResource get() = StringResource(
            "eh_boost_page_downloading",
            "This page is already downloading!",
        )
        val eh_boost_page_downloaded: StringResource get() = StringResource(
            "eh_boost_page_downloaded",
            "This page has already been downloaded!",
        )
        val eh_boost_boosted: StringResource get() = StringResource("eh_boost_boosted", "Boosted current page!")
        val eh_boost_invalid_loader: StringResource get() = StringResource(
            "eh_boost_invalid_loader",
            "This page cannot be boosted (invalid page loader)!",
        )
        val pref_category_discord_customization: StringResource get() = StringResource(
            "pref_category_discord_customization",
            "Discord Customization",
        )
        val pref_discord_custom_message: StringResource get() = StringResource(
            "pref_discord_custom_message",
            "Custom Message",
        )
        val pref_discord_custom_message_summary: StringResource get() = StringResource(
            "pref_discord_custom_message_summary",
            "Custom message that will be displayed on Discord",
        )
        val pref_discord_show_progress: StringResource get() = StringResource(
            "pref_discord_show_progress",
            "Show Progress",
        )
        val pref_discord_show_progress_summary: StringResource get() = StringResource(
            "pref_discord_show_progress_summary",
            "Display the current episode/chapter progress",
        )
        val pref_discord_show_timestamp: StringResource get() = StringResource(
            "pref_discord_show_timestamp",
            "Show Time",
        )
        val pref_discord_show_timestamp_summary: StringResource get() = StringResource(
            "pref_discord_show_timestamp_summary",
            "Display elapsed/remaining time",
        )
        val pref_discord_show_buttons: StringResource get() = StringResource(
            "pref_discord_show_buttons",
            "Show Buttons",
        )
        val pref_discord_show_buttons_summary: StringResource get() = StringResource(
            "pref_discord_show_buttons_summary",
            "Display buttons to download the app or join the Discord server",
        )
        val pref_discord_show_download_button: StringResource get() = StringResource(
            "pref_discord_show_download_button",
            "Show Download Button",
        )
        val pref_discord_show_download_button_summary: StringResource get() = StringResource(
            "pref_discord_show_download_button_summary",
            "Displays a button to download the app",
        )
        val pref_discord_show_discord_button: StringResource get() = StringResource(
            "pref_discord_show_discord_button",
            "Show Discord Button",
        )
        val pref_discord_show_discord_button_summary: StringResource get() = StringResource(
            "pref_discord_show_discord_button_summary",
            "Displays a button to join the Discord server",
        )
        val cast_queue_title: StringResource get() = StringResource("cast_queue_title", "Playback Queue")
        val action_clear_queue: StringResource get() = StringResource("action_clear_queue", "Clear Queue")
        val queue: StringResource get() = StringResource("queue", "Queue")
        val cast_remove_from_queue: StringResource get() = StringResource("cast_remove_from_queue", "Remove from queue")
        val empty_queue: StringResource get() = StringResource("empty_queue", "Queue is empty")
        val move_to_top: StringResource get() = StringResource("move_to_top", "Move to Top")
        val move_to_bottom: StringResource get() = StringResource("move_to_bottom", "Move to Bottom")
        val move_to_position: StringResource get() = StringResource("move_to_position", "Move to Position")
        val position: StringResource get() = StringResource("position", "Position")
        val select_position: StringResource get() = StringResource("select_position", "Select Position")
        val remove_from_queue_confirmation: StringResource get() = StringResource(
            "remove_from_queue_confirmation",
            "Remove from Queue?",
        )
        val clear_queue_confirmation: StringResource get() = StringResource("clear_queue_confirmation", "Clear Queue")
        val clear_queue_confirmation_message: StringResource get() = StringResource(
            "clear_queue_confirmation_message",
            "Are you sure you want to clear the entire queue?",
        )
        val action_end_session: StringResource get() = StringResource("action_end_session", "End Cast Session")
        val cast_end_session_message: StringResource get() = StringResource(
            "cast_end_session_message",
            "Are you sure you want to end the current cast session?",
        )
        val cast_end_session_confirm: StringResource get() = StringResource("cast_end_session_confirm", "End Session")
        val cast_end_session_cancel: StringResource get() = StringResource("cast_end_session_cancel", "Cancel")
        val cast_available_devices: StringResource get() = StringResource("cast_available_devices", "Available devices")
        val cast_media_info: StringResource get() = StringResource("cast_media_info", "Media Info")
        val cast_previous_video: StringResource get() = StringResource("cast_previous_video", "Previous Video")
        val cast_next_video: StringResource get() = StringResource("cast_next_video", "Next Video")
        val cast_play: StringResource get() = StringResource("cast_play", "Play")
        val cast_pause: StringResource get() = StringResource("cast_pause", "Pause")
        val cast_rewind_30s: StringResource get() = StringResource("cast_rewind_30s", "Rewind 30s")
        val cast_forward_30s: StringResource get() = StringResource("cast_forward_30s", "Forward 30s")
        val playback_speed: StringResource get() = StringResource("playback_speed", "Playback Speed")
        val cast_volume: StringResource get() = StringResource("cast_volume", "Volume")
        val cast_end_session: StringResource get() = StringResource("cast_end_session", "End Cast Session")
        val cast_subtitle_settings: StringResource get() = StringResource("cast_subtitle_settings", "Subtitle Settings")
        val cast_subtitle_font_size: StringResource get() = StringResource("cast_subtitle_font_size", "Font Size")
        val cast_subtitle_text_color: StringResource get() = StringResource("cast_subtitle_text_color", "Text Color")
        val cast_subtitle_background: StringResource get() = StringResource("cast_subtitle_background", "Background")
        val cast_subtitle_shadow: StringResource get() = StringResource("cast_subtitle_shadow", "Shadow")
        val cast_subtitle_apply: StringResource get() = StringResource("cast_subtitle_apply", "Apply")
        val cast_subtitle_reset: StringResource get() = StringResource("cast_subtitle_reset", "Reset to Default")
        val cast_subtitle_shadow_None: StringResource get() = StringResource("cast_subtitle_shadow_None", "None")
        val cast_subtitle_shadow_Light: StringResource get() = StringResource("cast_subtitle_shadow_Light", "Light")
        val cast_subtitle_shadow_Medium: StringResource get() = StringResource("cast_subtitle_shadow_Medium", "Medium")
        val cast_subtitle_shadow_Strong: StringResource get() = StringResource("cast_subtitle_shadow_Strong", "Strong")
        val cast_subtitle_preview: StringResource get() = StringResource("cast_subtitle_preview", "Preview Text あ漢")
        val cast_tracks: StringResource get() = StringResource("cast_tracks", "Select Subtitle/Audio Track")
        val cast_volume_down: StringResource get() = StringResource("cast_volume_down", "Volume Down")
        val cast_volume_up: StringResource get() = StringResource("cast_volume_up", "Volume Up")
        val cast_subtitles: StringResource get() = StringResource("cast_subtitles", "Subtitles")
        val cast_audio_tracks: StringResource get() = StringResource("cast_audio_tracks", "Audio Tracks")
        val cast_no_subtitles: StringResource get() = StringResource("cast_no_subtitles", "No Subtitles")
        val cast_send_again: StringResource get() = StringResource("cast_send_again", "Send the video again")
        val pref_show_cast_bubble: StringResource get() = StringResource(
            "pref_show_cast_bubble",
            "Floating cast button",
        )
        val pref_show_cast_bubble_summary: StringResource get() = StringResource(
            "pref_show_cast_bubble_summary",
            "Shows a button to open the cast controls anywhere in the app while a device is connected",
        )
        val cast_close: StringResource get() = StringResource("cast_close", "Close")
        val cast_subtitle_font_family: StringResource get() = StringResource("cast_subtitle_font_family", "Font Family")
        val cast_subtitle_border_style: StringResource get() = StringResource(
            "cast_subtitle_border_style",
            "Border Style",
        )
        val cast_subtitle_border_none: StringResource get() = StringResource("cast_subtitle_border_none", "None")
        val cast_subtitle_border_outline: StringResource get() = StringResource(
            "cast_subtitle_border_outline",
            "Outline",
        )
        val cast_subtitle_border_drop_shadow: StringResource get() = StringResource(
            "cast_subtitle_border_drop_shadow",
            "Drop Shadow",
        )
        val cast_subtitle_border_drop_shadow_soft: StringResource get() = StringResource(
            "cast_subtitle_border_drop_shadow_soft",
            "Soft Drop Shadow",
        )
        val cast_subtitle_border_raised: StringResource get() = StringResource("cast_subtitle_border_raised", "Raised")
        val cast_subtitle_border_depressed: StringResource get() = StringResource(
            "cast_subtitle_border_depressed",
            "Depressed",
        )
        val cast_connection_error: StringResource get() = StringResource("cast_connection_error", "Connection Error")
        val pref_cast_backend: StringResource get() = StringResource("pref_cast_backend", "Casting backend")
        val pref_cast_backend_summary: StringResource get() = StringResource(
            "pref_cast_backend_summary",
            "Direct casting talks to Chromecasts without Google Play services, for devices where Google Cast does not work",
        )
        val cast_backend_auto: StringResource get() = StringResource("cast_backend_auto", "Automatic")
        val cast_backend_google: StringResource get() = StringResource(
            "cast_backend_google",
            "Google Cast (Play services)",
        )
        val cast_backend_direct: StringResource get() = StringResource(
            "cast_backend_direct",
            "Direct (no Play services)",
        )
        val cast_searching_devices: StringResource get() = StringResource(
            "cast_searching_devices",
            "Searching for cast devices…",
        )
        val cast_no_devices_found: StringResource get() = StringResource(
            "cast_no_devices_found",
            "No cast devices found",
        )
        val cast_add_device_by_ip: StringResource get() = StringResource("cast_add_device_by_ip", "Add device by IP")
        val cast_device_ip_hint: StringResource get() = StringResource(
            "cast_device_ip_hint",
            "IP address, e.g. 192.168.1.20",
        )
        val cast_device_not_found: StringResource get() = StringResource(
            "cast_device_not_found",
            "No cast device answered at %1\$s",
        )
        val cast_google_failed_try_direct: StringResource get() = StringResource(
            "cast_google_failed_try_direct",
            "Google Cast could not connect. Try Settings > Player > Casting backend > Direct.",
        )
        val cast_receiver_error: StringResource get() = StringResource(
            "cast_receiver_error",
            "The TV could not play this video: %1\$s",
        )
        val login_failed: StringResource get() = StringResource("login_failed", "Failed to login")
        val action_move_up: StringResource get() = StringResource("action_move_up", "Move Up")
        val action_move_down: StringResource get() = StringResource("action_move_down", "Move Down")
        val too_many_in_feed: StringResource get() = StringResource(
            "too_many_in_feed",
            "Too many sources in your feed, cannot add more than 20",
        )
        val action_sort_feed: StringResource get() = StringResource("action_sort_feed", "Sort feeds")
        val sort_feed_confirmation: StringResource get() = StringResource(
            "sort_feed_confirmation",
            "Would you like to sort the feeds alphabetically?",
        )
        val saved_searches_feeds: StringResource get() = StringResource(
            "saved_searches_feeds",
            "Saved Searches & Feeds",
        )
        val saved_searches_add_feed: StringResource get() = StringResource(
            "saved_searches_add_feed",
            "Saved Searches (Hold to add to Feed)",
        )
        val pref_hide_feed: StringResource get() = StringResource("pref_hide_feed", "Hide Feed tab")
        val pref_feed_position: StringResource get() = StringResource("pref_feed_position", "Feed tab position")
        val pref_feed_position_summery: StringResource get() = StringResource(
            "pref_feed_position_summery",
            "Do you want the feed tab to be the first tab in browse? This will make it the default tab when opening browse, not recommended if you\\'re on data or a metered network",
        )
        val feed: StringResource get() = StringResource("feed", "Feed")
        val feed_delete: StringResource get() = StringResource("feed_delete", "Delete feed item?")
        val feed_tab_empty: StringResource get() = StringResource(
            "feed_tab_empty",
            "You don\\'t have any sources in your feed, navigate to the top right to add one",
        )
        val feed_add: StringResource get() = StringResource("feed_add", "Add %1\$s to feed?")
        val saved_searches: StringResource get() = StringResource("saved_searches", "Saved Searches")
        val save_search: StringResource get() = StringResource("save_search", "Save current search query?")
        val save_search_hint: StringResource get() = StringResource("save_search_hint", "My search name")
        val save_search_failed_to_load: StringResource get() = StringResource(
            "save_search_failed_to_load",
            "Failed to load saved searches!",
        )
        val save_search_failed_to_load_message: StringResource get() = StringResource(
            "save_search_failed_to_load_message",
            "An error occurred while loading your saved searches.",
        )
        val save_search_delete: StringResource get() = StringResource(
            "save_search_delete",
            "Delete saved search query?",
        )
        val save_search_delete_message: StringResource get() = StringResource(
            "save_search_delete_message",
            "Are you sure you wish to delete your saved search query: \\'%1\$s\\'?",
        )
        val save_search_invalid: StringResource get() = StringResource(
            "save_search_invalid",
            "Saved search invalid, filters have changed",
        )
        val save_search_invalid_name: StringResource get() = StringResource(
            "save_search_invalid_name",
            "Invalid saved search name",
        )
        val no_source_categories: StringResource get() = StringResource(
            "no_source_categories",
            "No source categories available",
        )
        val invalid_category_name: StringResource get() = StringResource(
            "invalid_category_name",
            "Invalid category name",
        )
        val pref_source_related_mangas: StringResource get() = StringResource(
            "pref_source_related_mangas",
            "Suggestions",
        )
        val pref_source_related_mangas_summary: StringResource get() = StringResource(
            "pref_source_related_mangas_summary",
            "Show source-website's Suggestions while viewing entry",
        )
        val related_mangas_website_suggestions: StringResource get() = StringResource(
            "related_mangas_website_suggestions",
            "Website Suggestions",
        )
        val related_mangas_more: StringResource get() = StringResource("related_mangas_more", "More like these...")
        val saved_searches_delete: StringResource get() = StringResource(
            "saved_searches_delete",
            "Saved Searches (Hold to delete)",
        )
        val pref_expand_related_animes: StringResource get() = StringResource(
            "pref_expand_related_animes",
            "Expand Suggestions",
        )
        val pref_expand_related_animes_summary: StringResource get() = StringResource(
            "pref_expand_related_animes_summary",
            "If turned off, Suggestions won\\'t automatically load & show expanded",
        )
        val put_related_animes_in_overflow: StringResource get() = StringResource(
            "put_related_animes_in_overflow",
            "Suggestions in overflow",
        )
        val put_related_animes_in_overflow_summary: StringResource get() = StringResource(
            "put_related_animes_in_overflow_summary",
            "Put the Suggestions button in the overflow menu instead of on the entry page",
        )
        val pref_show_home_on_related_animes: StringResource get() = StringResource(
            "pref_show_home_on_related_animes",
            "Home from Suggestions",
        )
        val pref_show_home_on_related_animes_summary: StringResource get() = StringResource(
            "pref_show_home_on_related_animes_summary",
            "Show an icon while browsing Suggestions to navigate directly back to Home",
        )
        val pref_show_cast: StringResource get() = StringResource("pref_show_cast", "Show Cast")
        val pref_show_cast_summary: StringResource get() = StringResource(
            "pref_show_cast_summary",
            "Show cast information on anime details page",
        )
        val pref_source_related_animes: StringResource get() = StringResource(
            "pref_source_related_animes",
            "Suggestions",
        )
        val pref_source_related_animes_summary: StringResource get() = StringResource(
            "pref_source_related_animes_summary",
            "Show source-website's Suggestions while viewing entry",
        )
        val pref_source_relations: StringResource get() = StringResource("pref_source_relations", "Relations")
        val pref_source_relations_summary: StringResource get() = StringResource(
            "pref_source_relations_summary",
            "Show the source\\'s related entries, such as sequels, at the end of the expanded description",
        )
        val pref_source_recommendations: StringResource get() = StringResource(
            "pref_source_recommendations",
            "Recommendations",
        )
        val pref_source_recommendations_summary: StringResource get() = StringResource(
            "pref_source_recommendations_summary",
            "Show the entries the source recommends at the end of the expanded description",
        )
        val pref_source_navigation: StringResource get() = StringResource(
            "pref_source_navigation",
            "Replace latest button",
        )
        val pref_source_navigation_summery: StringResource get() = StringResource(
            "pref_source_navigation_summery",
            "Replace latest button with a custom browse view that includes both latest and browse",
        )
        val login_error: StringResource get() = StringResource("login_error", "Login error")
        val save: StringResource get() = StringResource("save", "Save")
        val pref_log_viewer: StringResource get() = StringResource("pref_log_viewer", "Log viewer")
        val pref_log_viewer_summary: StringResource get() = StringResource(
            "pref_log_viewer_summary",
            "Read the app log without leaving the app",
        )
        val log_viewer_filter_errors: StringResource get() = StringResource("log_viewer_filter_errors", "Errors")
        val log_viewer_filter_downloads: StringResource get() = StringResource(
            "log_viewer_filter_downloads",
            "Downloads",
        )
        val log_viewer_filter_cast: StringResource get() = StringResource("log_viewer_filter_cast", "Cast")
        val log_viewer_filter_player: StringResource get() = StringResource("log_viewer_filter_player", "Player")
        val log_viewer_filter_network: StringResource get() = StringResource("log_viewer_filter_network", "Network")
        val log_viewer_empty: StringResource get() = StringResource("log_viewer_empty", "No log entries")
        val log_viewer_action_clear: StringResource get() = StringResource("log_viewer_action_clear", "Clear log")
        val log_viewer_clear_confirm: StringResource get() = StringResource(
            "log_viewer_clear_confirm",
            "Delete all entries from the app log?",
        )
        val log_viewer_scroll_to_bottom: StringResource get() = StringResource(
            "log_viewer_scroll_to_bottom",
            "Scroll to newest",
        )
        val pref_doh_custom_url: StringResource get() = StringResource("pref_doh_custom_url", "Custom DoH URL")
        val pref_doh_custom_url_summary: StringResource get() = StringResource(
            "pref_doh_custom_url_summary",
            "Example: https://dns.example/dns-query",
        )
        val error_doh_custom_invalid: StringResource get() = StringResource(
            "error_doh_custom_invalid",
            "Invalid DoH URL",
        )
        val error_doh_custom_must_use_https: StringResource get() = StringResource(
            "error_doh_custom_must_use_https",
            "Custom DoH must use https",
        )
        val pref_doh_custom_bootstrap: StringResource get() = StringResource(
            "pref_doh_custom_bootstrap",
            "Custom DoH bootstrap hosts",
        )
        val pref_doh_custom_bootstrap_summary: StringResource get() = StringResource(
            "pref_doh_custom_bootstrap_summary",
            "Comma separated IPs (optional). Example: 1.1.1.1,8.8.8.8",
        )
        val error_doh_custom_bootstrap_invalid: StringResource get() = StringResource(
            "error_doh_custom_bootstrap_invalid",
            "Invalid bootstrap host: %1\$s",
        )
        val pref_show_episode_timestamp: StringResource get() = StringResource(
            "pref_show_episode_timestamp",
            "Show episode timestamps",
        )
        val pref_show_episode_timestamp_summary: StringResource get() = StringResource(
            "pref_show_episode_timestamp_summary",
            "Show the release date/time on the episode list. Disable this when an extension reports unreliable data",
        )
        val pref_show_chapter_timestamp: StringResource get() = StringResource(
            "pref_show_chapter_timestamp",
            "Show chapter timestamps",
        )
        val pref_show_chapter_timestamp_summary: StringResource get() = StringResource(
            "pref_show_chapter_timestamp_summary",
            "Show the release date/time on the chapter list. Disable this when an extension reports unreliable data",
        )
        val network_stream: StringResource get() = StringResource("network_stream", "Network stream")
        val network_stream_summary: StringResource get() = StringResource(
            "network_stream_summary",
            "Play a direct link inside the built-in player",
        )
        val network_stream_url_label: StringResource get() = StringResource("network_stream_url_label", "Stream URL")
        val network_stream_url_placeholder: StringResource get() = StringResource(
            "network_stream_url_placeholder",
            "https://example.com/video.m3u8",
        )
        val network_stream_invalid_url: StringResource get() = StringResource(
            "network_stream_invalid_url",
            "Enter a valid URL",
        )
        val network_stream_title_label: StringResource get() = StringResource(
            "network_stream_title_label",
            "Title (optional)",
        )
        val network_stream_subtitle_label: StringResource get() = StringResource(
            "network_stream_subtitle_label",
            "Subtitle URL (optional)",
        )
        val network_stream_invalid_subtitle: StringResource get() = StringResource(
            "network_stream_invalid_subtitle",
            "Enter a valid subtitle URL",
        )
        val network_stream_subtitle_language_label: StringResource get() = StringResource(
            "network_stream_subtitle_language_label",
            "Subtitle label (optional)",
        )
        val network_stream_referer_label: StringResource get() = StringResource(
            "network_stream_referer_label",
            "Referer header",
        )
        val network_stream_user_agent_label: StringResource get() = StringResource(
            "network_stream_user_agent_label",
            "User-Agent header",
        )
        val network_stream_headers_label: StringResource get() = StringResource(
            "network_stream_headers_label",
            "Additional headers",
        )
        val network_stream_headers_hint: StringResource get() = StringResource(
            "network_stream_headers_hint",
            "Header-Name: Header value",
        )
        val network_stream_header_error: StringResource get() = StringResource(
            "network_stream_header_error",
            "Header on line %1\$d must use the format \"Name: Value\"",
        )
        val network_stream_play: StringResource get() = StringResource("network_stream_play", "Play stream")
        val network_stream_reset: StringResource get() = StringResource("network_stream_reset", "Clear fields")
        val show_splash_ovals_on_double_tap_to_seek: StringResource get() = StringResource(
            "show_splash_ovals_on_double_tap_to_seek",
            "Show ripple when double tap seeking",
        )
        val show_seek_icon: StringResource get() = StringResource("show_seek_icon", "Show seek icon")
        val show_seek_time: StringResource get() = StringResource("show_seek_time", "Show seek time")
        val player_sheets_subtitles_ass_no: StringResource get() = StringResource(
            "player_sheets_subtitles_ass_no",
            "No",
        )
        val player_sheets_subtitles_ass_yes: StringResource get() = StringResource(
            "player_sheets_subtitles_ass_yes",
            "Yes",
        )
        val player_sheets_subtitles_ass_scale: StringResource get() = StringResource(
            "player_sheets_subtitles_ass_scale",
            "Scale",
        )
        val player_sheets_subtitles_ass_force: StringResource get() = StringResource(
            "player_sheets_subtitles_ass_force",
            "Force",
        )
        val player_sheets_subtitles_ass_strip: StringResource get() = StringResource(
            "player_sheets_subtitles_ass_strip",
            "Strip",
        )
        val action_set_date: StringResource get() = StringResource("action_set_date", "Set date")
        val action_set_date_title: StringResource get() = StringResource("action_set_date_title", "Set upload date")
        val pref_tracking_sync_enhanced: StringResource get() = StringResource(
            "pref_tracking_sync_enhanced",
            "Sync progress from enhanced trackers",
        )
        val pref_smart_sync_tracker: StringResource get() = StringResource(
            "pref_smart_sync_tracker",
            "Smart sync seasons",
        )
        val pref_smart_sync_tracker_summary: StringResource get() = StringResource(
            "pref_smart_sync_tracker_summary",
            "Skip completed items and stop at entry in progress",
        )
        val pref_anime_info: StringResource get() = StringResource("pref_anime_info", "Entry Info Theme")
        val pref_theme_cover_based: StringResource get() = StringResource("pref_theme_cover_based", "Cover-based theme")
        val pref_theme_cover_based_style: StringResource get() = StringResource(
            "pref_theme_cover_based_style",
            "Cover-based theme style",
        )
        val pref_custom_theme_style: StringResource get() = StringResource(
            "pref_custom_theme_style",
            "Custom theme style",
        )
        val pref_theme_cover_based_style_tonalspot: StringResource get() = StringResource(
            "pref_theme_cover_based_style_tonalspot",
            "Tonal Spot",
        )
        val pref_theme_cover_based_style_neutral: StringResource get() = StringResource(
            "pref_theme_cover_based_style_neutral",
            "Neutral",
        )
        val pref_theme_cover_based_style_vibrant: StringResource get() = StringResource(
            "pref_theme_cover_based_style_vibrant",
            "Vibrant",
        )
        val pref_theme_cover_based_style_expressive: StringResource get() = StringResource(
            "pref_theme_cover_based_style_expressive",
            "Expressive",
        )
        val pref_theme_cover_based_style_rainbow: StringResource get() = StringResource(
            "pref_theme_cover_based_style_rainbow",
            "Rainbow",
        )
        val pref_theme_cover_based_style_fruitsalad: StringResource get() = StringResource(
            "pref_theme_cover_based_style_fruitsalad",
            "Fruit Salad",
        )
        val pref_theme_cover_based_style_monochrome: StringResource get() = StringResource(
            "pref_theme_cover_based_style_monochrome",
            "Monochrome",
        )
        val pref_theme_cover_based_style_fidelity: StringResource get() = StringResource(
            "pref_theme_cover_based_style_fidelity",
            "Fidelity",
        )
        val pref_theme_cover_based_style_content: StringResource get() = StringResource(
            "pref_theme_cover_based_style_content",
            "Content",
        )
        val pref_panorama_cover: StringResource get() = StringResource("pref_panorama_cover", "Panoramic cover")
        val pref_panorama_cover_summary: StringResource get() = StringResource(
            "pref_panorama_cover_summary",
            "Show wide covers in full without cropping",
        )
        val pref_top_align_cover: StringResource get() = StringResource("pref_top_align_cover", "Align cover to top")
        val pref_top_align_cover_summary: StringResource get() = StringResource(
            "pref_top_align_cover_summary",
            "Align the cover image to the top instead of center",
        )
        val pref_player_audio_default_language: StringResource get() = StringResource(
            "pref_player_audio_default_language",
            "Default audio language",
        )
        val pref_player_audio_default_language_original: StringResource get() = StringResource(
            "pref_player_audio_default_language_original",
            "Original language",
        )
        val pref_player_audio_default_language_preferred: StringResource get() = StringResource(
            "pref_player_audio_default_language_preferred",
            "Preferred languages list",
        )
        val pref_player_audio_default_language_summary: StringResource get() = StringResource(
            "pref_player_audio_default_language_summary",
            "Original language uses the language the show was made in, from the extension, tracker or title. The preferred languages list below is the fallback when it is unknown or not available.",
        )
        val action_audio_language: StringResource get() = StringResource("action_audio_language", "Audio language")
        val audio_language_default: StringResource get() = StringResource("audio_language_default", "Default (%s)")
        val audio_language_original: StringResource get() = StringResource(
            "audio_language_original",
            "Original language",
        )
        val audio_language_original_detected: StringResource get() = StringResource(
            "audio_language_original_detected",
            "Original language (%s)",
        )
        val audio_language_dialog_message: StringResource get() = StringResource(
            "audio_language_dialog_message",
            "Used for this show when picking the audio track. Picking an audio track in the player also changes it.",
        )
        val pref_hosters_priority_source_summary: StringResource get() = StringResource(
            "pref_hosters_priority_source_summary",
            "Shared by every extension, only the servers seen in this one are listed",
        )
        val pref_remember_last_video: StringResource get() = StringResource(
            "pref_remember_last_video",
            "Remember the last server of each episode",
        )
        val pref_remember_last_video_summary: StringResource get() = StringResource(
            "pref_remember_last_video_summary",
            "Reopening an episode starts on the server and quality you were watching, so its cached video is reused",
        )
        val pref_remember_track_choices: StringResource get() = StringResource(
            "pref_remember_track_choices",
            "Remember subtitles and audio",
        )
        val pref_remember_track_choices_summary: StringResource get() = StringResource(
            "pref_remember_track_choices_summary",
            "Starts other episodes and anime of the same extension with the subtitles and audio you last picked, when they offer them. Otherwise full subtitles are picked over signs and songs only",
        )
        val pref_video_cache: StringResource get() = StringResource("pref_video_cache", "Video loading and cache")
        val pref_video_cache_size: StringResource get() = StringResource("pref_video_cache_size", "Video cache size")
        val pref_video_cache_size_summary: StringResource get() = StringResource(
            "pref_video_cache_size_summary",
            "Keeps what you watched on the device so it starts instantly next time. If it fails, the video is played without it. Current: %s",
        )
        val pref_video_cache_off: StringResource get() = StringResource("pref_video_cache_off", "Off")
        val pref_video_cache_clear: StringResource get() = StringResource("pref_video_cache_clear", "Clear video cache")
        val pref_video_cache_clear_summary: StringResource get() = StringResource(
            "pref_video_cache_clear_summary",
            "In use: %s",
        )
        val pref_video_cache_cleared: StringResource get() = StringResource(
            "pref_video_cache_cleared",
            "Video cache cleared",
        )
        val pref_video_cache_clear_source_summary: StringResource get() = StringResource(
            "pref_video_cache_clear_source_summary",
            "Removes the video buffer saved for the episodes of this extension",
        )
        val pref_video_cache_clear_anime_summary: StringResource get() = StringResource(
            "pref_video_cache_clear_anime_summary",
            "Removes the video buffer saved for the episodes of this anime",
        )
        val pref_clear_video_cache_when_done: StringResource get() = StringResource(
            "pref_clear_video_cache_when_done",
            "Clear an episode\\'s video cache when it\\'s done",
        )
        val pref_clear_video_cache_when_done_summary: StringResource get() = StringResource(
            "pref_clear_video_cache_when_done_summary",
            "When it\\'s marked as seen or downloaded, the buffer saved for it is no longer needed",
        )
        val pref_preload_next_episode: StringResource get() = StringResource(
            "pref_preload_next_episode",
            "Preload next episode",
        )
        val pref_preload_next_episode_summary: StringResource get() = StringResource(
            "pref_preload_next_episode_summary",
            "Near the end of an episode, gets the links of the next one and downloads its first seconds so it opens right away",
        )
        val pref_player_buffer: StringResource get() = StringResource("pref_player_buffer", "Memory buffer")
        val pref_player_buffer_summary: StringResource get() = StringResource(
            "pref_player_buffer_summary",
            "How much video the player keeps in memory ahead of and behind the current position. More helps on unstable connections but uses more RAM. Applies the next time the player opens. Current: %s",
        )
        val pref_player_buffer_auto: StringResource get() = StringResource("pref_player_buffer_auto", "Automatic")
        val pref_prefetch_video_segments: StringResource get() = StringResource(
            "pref_prefetch_video_segments",
            "Download ahead",
        )
        val pref_prefetch_video_segments_summary: StringResource get() = StringResource(
            "pref_prefetch_video_segments_summary",
            "While watching HLS videos, downloads the next 40 seconds or so in parallel to avoid pauses on slow servers. Uses more data if you stop watching early",
        )
        val pref_fast_video_start: StringResource get() = StringResource("pref_fast_video_start", "Fast video start")
        val pref_fast_video_start_summary: StringResource get() = StringResource(
            "pref_fast_video_start_summary",
            "Analyzes less of the video before playing it so it starts sooner. If a video plays without audio, without picture or with the wrong size, turn this option off. Applies the next time the player opens",
        )
        val pref_retry_failed_video_parts: StringResource get() = StringResource(
            "pref_retry_failed_video_parts",
            "Retry parts of the video that fail",
        )
        val pref_retry_failed_video_parts_summary: StringResource get() = StringResource(
            "pref_retry_failed_video_parts_summary",
            "When the connection or the server fails, waits and downloads that part again instead of skipping it, so playback doesn\\'t jump ahead or show a broken picture. Applies the next time the player opens",
        )
        val opening_external_player: StringResource get() = StringResource(
            "opening_external_player",
            "Opening in external player…",
        )
        val pref_opening_skip_mode: StringResource get() = StringResource(
            "pref_opening_skip_mode",
            "Openings and recaps",
        )
        val pref_ending_skip_mode: StringResource get() = StringResource("pref_ending_skip_mode", "Endings")
        val pref_chapter_skip_off: StringResource get() = StringResource("pref_chapter_skip_off", "Off")
        val pref_chapter_skip_button: StringResource get() = StringResource(
            "pref_chapter_skip_button",
            "Show skip button",
        )
        val pref_chapter_skip_countdown: StringResource get() = StringResource(
            "pref_chapter_skip_countdown",
            "Skip after a countdown",
        )
        val pref_chapter_skip_auto: StringResource get() = StringResource(
            "pref_chapter_skip_auto",
            "Skip automatically",
        )
        val pref_chapter_skip_play_next: StringResource get() = StringResource(
            "pref_chapter_skip_play_next",
            "Play next episode",
        )
        val pref_chapter_skip_countdown_time: StringResource get() = StringResource(
            "pref_chapter_skip_countdown_time",
            "Countdown length",
        )
        val player_ending_play_next_toast: StringResource get() = StringResource(
            "player_ending_play_next_toast",
            "%1\$s - playing next episode in %2\$d seconds",
        )
        val pref_detect_webtoons: StringResource get() = StringResource(
            "pref_detect_webtoons",
            "Detect webtoons automatically",
        )
        val pref_show_auto_scroll_bar: StringResource get() = StringResource(
            "pref_show_auto_scroll_bar",
            "Show auto-scroll bar",
        )
        val pref_show_auto_scroll_bar_summary: StringResource get() = StringResource(
            "pref_show_auto_scroll_bar_summary",
            "Auto-scroll and retry all, below the chapter title in the reader menu",
        )
        val pref_detect_webtoons_summary: StringResource get() = StringResource(
            "pref_detect_webtoons_summary",
            "Open series tagged as webtoon, manhwa or manhua, or with very tall pages, in long strip without gaps. A reading mode set on a series always wins.",
        )
        val player_video_stalled: StringResource get() = StringResource(
            "player_video_stalled",
            "No playback progress for %d seconds",
        )
        val player_custom_button_runtime_error: StringResource get() = StringResource(
            "player_custom_button_runtime_error",
            "Custom button error: %s",
        )
        val download_state_queued: StringResource get() = StringResource("download_state_queued", "Queued")
        val download_state_starting: StringResource get() = StringResource(
            "download_state_starting",
            "Finding a working server…",
        )
        val download_state_preparing: StringResource get() = StringResource(
            "download_state_preparing",
            "Starting download…",
        )
        val download_state_unfinished: StringResource get() = StringResource(
            "download_state_unfinished",
            "Didn\\'t finish, starts again with the queue",
        )
        val download_state_stalled: StringResource get() = StringResource(
            "download_state_stalled",
            "Stalled, waiting for data",
        )
        val download_state_finished: StringResource get() = StringResource("download_state_finished", "Finished")
        val download_progress_size: StringResource get() = StringResource("download_progress_size", "%1\$s of %2\$s")
        val download_progress_size_estimated: StringResource get() = StringResource(
            "download_progress_size_estimated",
            "%1\$s of ~%2\$s",
        )
        val download_time_left: StringResource get() = StringResource("download_time_left", "%s left")
        val download_summary_active: StringResource get() = StringResource(
            "download_summary_active",
            "Downloading %1\$d of %2\$d",
        )
        val download_summary_queued: StringResource get() = StringResource("download_summary_queued", "%d queued")
        val download_summary_paused: StringResource get() = StringResource(
            "download_summary_paused",
            "Paused, %d in queue",
        )
        val download_summary_unfinished: StringResource get() = StringResource(
            "download_summary_unfinished",
            "%d didn\\'t finish",
        )
        val download_summary_time_left: StringResource get() = StringResource(
            "download_summary_time_left",
            "%s left for the current downloads",
        )
        val action_make_category_secret: StringResource get() = StringResource(
            "action_make_category_secret",
            "Make secret",
        )
        val action_make_category_not_secret: StringResource get() = StringResource(
            "action_make_category_not_secret",
            "Stop keeping secret",
        )
        val pref_secret_categories_require_auth: StringResource get() = StringResource(
            "pref_secret_categories_require_auth",
            "Unlock secret categories with screen lock",
        )
        val pref_secret_categories_require_auth_summary: StringResource get() = StringResource(
            "pref_secret_categories_require_auth_summary",
            "Ask for your fingerprint, face or device PIN after the unlock gesture",
        )
        val secret_categories_info: StringResource get() = StringResource(
            "secret_categories_info",
            "Mark a category as secret with the lock button in Edit categories. Its entries stay out of the library, updates and history. Tap the library title 5 times quickly to show them, until you leave the library or the app.",
        )
        val secret_categories_unlock_title: StringResource get() = StringResource(
            "secret_categories_unlock_title",
            "Show secret categories",
        )
        val pref_auto_download_restrictions: StringResource get() = StringResource(
            "pref_auto_download_restrictions",
            "New episode downloads device restrictions",
        )
        val pref_auto_download_restrictions_info: StringResource get() = StringResource(
            "pref_auto_download_restrictions_info",
            "New episodes the library update queues wait in the download queue until the device meets these restrictions, besides Only on Wi-Fi. Episodes you download yourself don\\'t wait.",
        )
        val download_held_metered: StringResource get() = StringResource(
            "download_held_metered",
            "New episodes will download on an unmetered network",
        )
        val download_held_not_charging: StringResource get() = StringResource(
            "download_held_not_charging",
            "New episodes will download when the device is charging",
        )
        val download_low_storage_title: StringResource get() = StringResource(
            "download_low_storage_title",
            "Downloads paused: storage almost full",
        )
        val download_low_storage: StringResource get() = StringResource(
            "download_low_storage",
            "Only %1\$s left on the download storage. Free up space, then resume the downloads.",
        )
        val pref_keep_orientation_near_square: StringResource get() = StringResource(
            "pref_keep_orientation_near_square",
            "Don\\'t rotate on near-square screens",
        )
        val pref_keep_orientation_near_square_summary: StringResource get() = StringResource(
            "pref_keep_orientation_near_square_summary",
            "On an unfolded foldable or other almost square screen, keep the screen as you hold it instead of forcing the orientation above",
        )
        val pref_auto_portrait_vertical_videos: StringResource get() = StringResource(
            "pref_auto_portrait_vertical_videos",
            "Auto-portrait for vertical videos",
        )
        val pref_auto_portrait_vertical_videos_summary: StringResource get() = StringResource(
            "pref_auto_portrait_vertical_videos_summary",
            "Rotate to portrait when the video is taller than it is wide, like short dramas",
        )
        val download_failed_videos: StringResource get() = StringResource("download_failed_videos", "Failed: %s")
        val download_no_video_file: StringResource get() = StringResource(
            "download_no_video_file",
            "The download didn\\'t produce a video file",
        )
        val download_video_unreadable: StringResource get() = StringResource(
            "download_video_unreadable",
            "Couldn\\'t open the video",
        )
        val download_video_unresolved: StringResource get() = StringResource(
            "download_video_unresolved",
            "Couldn\\'t get the video link",
        )
        val action_retry_with_other_video: StringResource get() = StringResource(
            "action_retry_with_other_video",
            "Retry with another video",
        )
        val download_no_other_videos: StringResource get() = StringResource(
            "download_no_other_videos",
            "No other videos are left for this episode",
        )
        val label_recent_download_issues: StringResource get() = StringResource(
            "label_recent_download_issues",
            "Recent download issues",
        )
        val download_issues_empty: StringResource get() = StringResource("download_issues_empty", "No download issues")
        val action_clear_download_issues: StringResource get() = StringResource("action_clear_download_issues", "Clear")
        val download_issue_next_video: StringResource get() = StringResource(
            "download_issue_next_video",
            "Moved on to the next video",
        )
        val download_issue_retried: StringResource get() = StringResource(
            "download_issue_retried",
            "Retried the last video left",
        )
        val download_issue_failed: StringResource get() = StringResource("download_issue_failed", "Download failed")
        val pref_detect_op_ed: StringResource get() = StringResource(
            "pref_detect_op_ed",
            "Detect openings/endings in downloads (experimental)",
        )
        val pref_detect_op_ed_summary: StringResource get() = StringResource(
            "pref_detect_op_ed_summary",
            "Finds the opening and ending of downloaded episodes from the audio they share with the other downloaded episodes of the show, so they can be skipped. Needs at least 2 downloaded episodes, and is only used when the source and AniSkip have no opening or ending for the episode.",
        )
        val action_detect_op_ed: StringResource get() = StringResource("action_detect_op_ed", "Detect openings/endings")
        val op_ed_detection_started: StringResource get() = StringResource(
            "op_ed_detection_started",
            "Detecting openings and endings in the downloaded episodes",
        )
        val op_ed_detection_not_enough: StringResource get() = StringResource(
            "op_ed_detection_not_enough",
            "Needs at least 2 downloaded episodes",
        )
        val op_ed_detection_result: StringResource get() = StringResource(
            "op_ed_detection_result",
            "Found openings in %1\$d and endings in %2\$d of %3\$d downloaded episodes",
        )
        val op_ed_detection_result_some_unreadable: StringResource get() = StringResource(
            "op_ed_detection_result_some_unreadable",
            "Found openings in %1\$d and endings in %2\$d of %3\$d downloaded episodes; couldn\\'t read %4\$d of them",
        )
        val op_ed_detection_unreadable: StringResource get() = StringResource(
            "op_ed_detection_unreadable",
            "Couldn\\'t read %1\$d of %2\$d downloaded episodes, needs at least 2 readable ones",
        )
        val action_auto_download_new_episodes: StringResource get() = StringResource(
            "action_auto_download_new_episodes",
            "Auto-download new episodes",
        )
        val auto_download_dialog_message: StringResource get() = StringResource(
            "auto_download_dialog_message",
            "Whether the library update downloads this show\\'s new episodes. Default follows Settings > Downloads > Download new episodes and its categories.",
        )
        val auto_download_dialog_message_season: StringResource get() = StringResource(
            "auto_download_dialog_message_season",
            "Whether the library update downloads this season\\'s new episodes. Default follows the show, then Settings > Downloads > Download new episodes and its categories.",
        )
        val auto_download_default: StringResource get() = StringResource("auto_download_default", "Default")
        val auto_download_always: StringResource get() = StringResource("auto_download_always", "Always")
        val auto_download_never: StringResource get() = StringResource("auto_download_never", "Never")
        val pref_horizontal_swipe_gesture: StringResource get() = StringResource(
            "pref_horizontal_swipe_gesture",
            "Horizontal swipe",
        )
        val horizontal_swipe_speed: StringResource get() = StringResource("horizontal_swipe_speed", "Speed")
        val horizontal_swipe_off: StringResource get() = StringResource("horizontal_swipe_off", "Off")
        val player_video_option_priority: StringResource get() = StringResource(
            "player_video_option_priority",
            "Audio and quality",
        )
        val pref_parallel_downloads_any_source: StringResource get() = StringResource(
            "pref_parallel_downloads_any_source",
            "Download in parallel from any source",
        )
        val pref_download_retry_fresh_link: StringResource get() = StringResource(
            "pref_download_retry_fresh_link",
            "Retry failed downloads with a fresh link",
        )
        val pref_download_retry_fresh_link_summary: StringResource get() = StringResource(
            "pref_download_retry_fresh_link_summary",
            "When a server\\'s link fails, for example because it expired, it gets a new one from the same server once before trying another server",
        )
        val pref_download_read_ahead: StringResource get() = StringResource(
            "pref_download_read_ahead",
            "Download ahead over several connections",
        )
        val pref_download_read_ahead_summary: StringResource get() = StringResource(
            "pref_download_read_ahead_summary",
            "Fetches the next parts of an episode at the same time, which speeds up servers that are slow per connection, such as MP4Upload. Turn it off if a server refuses several connections",
        )
        val pref_parallel_downloads_any_source_summary: StringResource get() = StringResource(
            "pref_parallel_downloads_any_source_summary",
            "Fills the maximum downloads with any queued episodes, whatever their source or anime. Some servers allow only one download at a time and make the rest wait",
        )
        val pref_play_finished_download: StringResource get() = StringResource(
            "pref_play_finished_download",
            "Play downloads once finished",
        )
        val pref_play_finished_download_summary: StringResource get() = StringResource(
            "pref_play_finished_download_summary",
            "A video downloaded from the quality sheet keeps playing from the downloaded file, at the same position",
        )
        val cast_episode_no_video: StringResource get() = StringResource(
            "cast_episode_no_video",
            "No video found to cast this episode",
        )
        val cast_library_nothing_to_watch: StringResource get() = StringResource(
            "cast_library_nothing_to_watch",
            "The selected anime have no episodes left to watch",
        )
        val cast_loading_video: StringResource get() = StringResource(
            "cast_loading_video",
            "Loading the video to cast…",
        )
        val cast_sending_episodes: StringResource get() = StringResource(
            "cast_sending_episodes",
            "Loading the links of %1\$d episodes and adding them to the queue…",
        )
        val cast_episodes_sent: StringResource get() = StringResource(
            "cast_episodes_sent",
            "%1\$d of %2\$d episodes sent to the device",
        )
        val cast_send_title: StringResource get() = StringResource("cast_send_title", "Send to the cast device")
        val cast_send_remember: StringResource get() = StringResource("cast_send_remember", "Remember my choice")
        val cast_send_play_now: StringResource get() = StringResource("cast_send_play_now", "Play now")
        val cast_send_add_to_queue: StringResource get() = StringResource("cast_send_add_to_queue", "Add to queue")
        val cast_send_play_now_summary: StringResource get() = StringResource(
            "cast_send_play_now_summary",
            "Replaces what the device is playing",
        )
        val cast_send_add_to_queue_summary: StringResource get() = StringResource(
            "cast_send_add_to_queue_summary",
            "Plays after what is on the device now",
        )
        val pref_always_play_on_cast: StringResource get() = StringResource(
            "pref_always_play_on_cast",
            "Always play on Google Cast/Direct Cast",
        )
        val pref_always_play_on_cast_summary: StringResource get() = StringResource(
            "pref_always_play_on_cast_summary",
            "Tapping an episode sends it to the cast device, connecting to one first if none is",
        )
        val cast_send_remember_summary: StringResource get() = StringResource(
            "cast_send_remember_summary",
            "Change it in Settings > Player > Cast Settings",
        )
        val pref_cast_skip_av1_videos: StringResource get() = StringResource(
            "pref_cast_skip_av1_videos",
            "Avoid AV1 videos",
        )
        val pref_cast_skip_av1_videos_summary: StringResource get() = StringResource(
            "pref_cast_skip_av1_videos_summary",
            "Most cast devices can't play AV1, so episodes are sent from another server when one has a different format",
        )
        val cast_av1_warning: StringResource get() = StringResource(
            "cast_av1_warning",
            "This video is AV1, which most cast devices can't play. If it doesn't start, pick another server",
        )
        val cast_send_mode_ask: StringResource get() = StringResource("cast_send_mode_ask", "Ask every time")
        val pref_cast_send_mode: StringResource get() = StringResource("pref_cast_send_mode", "Sending an episode")
        val pref_cast_tapped_episodes: StringResource get() = StringResource(
            "pref_cast_tapped_episodes",
            "Cast tapped episodes",
        )
        val pref_cast_tapped_episodes_summary: StringResource get() = StringResource(
            "pref_cast_tapped_episodes_summary",
            "While a device is connected, tapping an episode sends it there instead of opening the player",
        )
        val pref_cast_controls: StringResource get() = StringResource("pref_cast_controls", "Cast controls")
        val cast_controls_bubble: StringResource get() = StringResource("cast_controls_bubble", "Floating button")
        val cast_controls_mini_player: StringResource get() = StringResource("cast_controls_mini_player", "Mini player")
        val pref_treat_early_end_as_error: StringResource get() = StringResource(
            "pref_treat_early_end_as_error",
            "Treat an early end as an error",
        )
        val pref_treat_early_end_as_error_summary: StringResource get() = StringResource(
            "pref_treat_early_end_as_error_summary",
            "A video that stops long before its end, or jumps to it by itself, isn\\'t marked as watched and doesn\\'t start the next episode",
        )
        val player_video_ended_early: StringResource get() = StringResource(
            "player_video_ended_early",
            "The video ended before its end",
        )
        val pref_cast_retry_other_server: StringResource get() = StringResource(
            "pref_cast_retry_other_server",
            "Retry episodes that fail",
        )
        val pref_cast_retry_other_server_summary: StringResource get() = StringResource(
            "pref_cast_retry_other_server_summary",
            "When the TV can\\'t play an online episode, it gets a fresh link from the same server, then up to 2 other servers, before moving on",
        )
        val pref_cast_keep_queue_on_drop: StringResource get() = StringResource(
            "pref_cast_keep_queue_on_drop",
            "Keep the queue when the connection drops",
        )
        val pref_cast_keep_queue_on_drop_summary: StringResource get() = StringResource(
            "pref_cast_keep_queue_on_drop_summary",
            "If the Google Cast session ends on its own, the queue is kept so you can resume it after reconnecting",
        )
        val pref_cast_queue_autoplay: StringResource get() = StringResource(
            "pref_cast_queue_autoplay",
            "Play the cast queue automatically",
        )
        val pref_cast_remember_speed: StringResource get() = StringResource(
            "pref_cast_remember_speed",
            "Remember the cast speed",
        )
        val pref_cast_remember_speed_summary: StringResource get() = StringResource(
            "pref_cast_remember_speed_summary",
            "When off, every new episode starts at 1x",
        )
        val pref_cast_queue_autoplay_summary: StringResource get() = StringResource(
            "pref_cast_queue_autoplay_summary",
            "With direct casting, the next queued episode starts when one ends",
        )
        val cast_command_failed: StringResource get() = StringResource(
            "cast_command_failed",
            "The TV didn\\'t respond, try again",
        )
        val cast_status_connecting: StringResource get() = StringResource("cast_status_connecting", "Connecting…")
        val cast_status_nothing_loaded: StringResource get() = StringResource(
            "cast_status_nothing_loaded",
            "Nothing is playing",
        )
        val cast_status_loading: StringResource get() = StringResource("cast_status_loading", "Loading the video…")
        val cast_status_buffering: StringResource get() = StringResource("cast_status_buffering", "Buffering…")
        val cast_status_playing: StringResource get() = StringResource("cast_status_playing", "Playing")
        val cast_status_paused: StringResource get() = StringResource("cast_status_paused", "Paused")
        val cast_status_finished: StringResource get() = StringResource("cast_status_finished", "Finished")
        val cast_status_failed: StringResource get() = StringResource(
            "cast_status_failed",
            "The TV couldn\\'t play this video",
        )
        val cast_playing_on: StringResource get() = StringResource("cast_playing_on", "On %1\$s")
        val cast_up_next: StringResource get() = StringResource("cast_up_next", "Up next")
        val cast_next_starts_in: StringResource get() = StringResource("cast_next_starts_in", "Next episode in %1\$d s")
        val cast_queue_empty: StringResource get() = StringResource(
            "cast_queue_empty",
            "Episodes you add to the queue play here one after another",
        )
        val cast_move_up: StringResource get() = StringResource("cast_move_up", "Move up")
        val cast_speed: StringResource get() = StringResource("cast_speed", "Speed")
        val cast_rewind_10s: StringResource get() = StringResource("cast_rewind_10s", "Rewind 10s")
        val google_cast_sheet_title: StringResource get() = StringResource(
            "google_cast_sheet_title",
            "Cast with Google Cast",
        )
        val google_cast_sheet_subtitle: StringResource get() = StringResource(
            "google_cast_sheet_subtitle",
            "Pick a TV or Chromecast on your Wi-Fi",
        )
        val cast_nothing_playing: StringResource get() = StringResource(
            "cast_nothing_playing",
            "Nothing is playing yet",
        )
        val pref_google_cast_custom_picker: StringResource get() = StringResource(
            "pref_google_cast_custom_picker",
            "Animetail device picker for Google Cast",
        )
        val pref_google_cast_custom_picker_summary: StringResource get() = StringResource(
            "pref_google_cast_custom_picker_summary",
            "When off, Google’s own cast dialog is used",
        )
        val cast_tv_volume: StringResource get() = StringResource("cast_tv_volume", "TV volume")
        val cast_mute: StringResource get() = StringResource("cast_mute", "Mute")
        val cast_unmute: StringResource get() = StringResource("cast_unmute", "Unmute")
        val cast_muted: StringResource get() = StringResource("cast_muted", "Muted")
        val cast_status_stopped: StringResource get() = StringResource("cast_status_stopped", "Stopped")
        val cast_queue_now_playing: StringResource get() = StringResource("cast_queue_now_playing", "Now playing")
        val cast_queue_played_label: StringResource get() = StringResource("cast_queue_played_label", "Played")
        val cast_queue_next: StringResource get() = StringResource("cast_queue_next", "Next")
        val cast_queue_waiting: StringResource get() = StringResource("cast_queue_waiting", "In queue")
        val cast_move_down: StringResource get() = StringResource("cast_move_down", "Move down")
        val cast_play_again: StringResource get() = StringResource("cast_play_again", "Play again")
        val cast_queue_history: StringResource get() = StringResource("cast_queue_history", "History")
        val cast_queue_removed_label: StringResource get() = StringResource(
            "cast_queue_removed_label",
            "Removed from the queue",
        )
        val cast_queue_add_again: StringResource get() = StringResource(
            "cast_queue_add_again",
            "Add to the queue again",
        )
        val cast_queue_nothing_next: StringResource get() = StringResource(
            "cast_queue_nothing_next",
            "Nothing else in the queue",
        )
        val cast_volume_hold_hint: StringResource get() = StringResource(
            "cast_volume_hold_hint",
            "Hold a button to change it faster",
        )
        val cast_queue_play_now: StringResource get() = StringResource("cast_queue_play_now", "Play now")
        val cast_queue_options: StringResource get() = StringResource("cast_queue_options", "Episode options")
        val cast_muted_level: StringResource get() = StringResource("cast_muted_level", "The volume stays at %1\$d%%")
        val cast_queue_forget: StringResource get() = StringResource("cast_queue_forget", "Delete from history")
        val cast_queue_failed_label: StringResource get() = StringResource("cast_queue_failed_label", "Couldn't play")
        val cast_stop_video: StringResource get() = StringResource("cast_stop_video", "Stop video")
        val cast_stop_casting: StringResource get() = StringResource("cast_stop_casting", "Stop casting")
        val cast_minimize: StringResource get() = StringResource("cast_minimize", "Minimize")
        val cast_sheet_title: StringResource get() = StringResource("cast_sheet_title", "Cast to a device")
        val cast_sheet_subtitle: StringResource get() = StringResource(
            "cast_sheet_subtitle",
            "The phone and the TV must be on the same Wi-Fi network",
        )
        val cast_direct_mode: StringResource get() = StringResource(
            "cast_direct_mode",
            "Direct casting, no Google Play services needed",
        )
        val cast_device_tap_to_connect: StringResource get() = StringResource(
            "cast_device_tap_to_connect",
            "Tap to connect",
        )
        val cast_device_connect: StringResource get() = StringResource("cast_device_connect", "Connect")
        val cast_device_connected: StringResource get() = StringResource("cast_device_connected", "Connected")
        val cast_open_controls: StringResource get() = StringResource("cast_open_controls", "Open controls")
        val cast_disconnect: StringResource get() = StringResource("cast_disconnect", "Disconnect")
        val cast_disconnect_title: StringResource get() = StringResource(
            "cast_disconnect_title",
            "Disconnect from %1\$s?",
        )
        val cast_disconnect_message: StringResource get() = StringResource(
            "cast_disconnect_message",
            "The TV stops playing and the episodes waiting in the playback queue are removed.",
        )
        val cast_search_again: StringResource get() = StringResource("cast_search_again", "Search again")
        val cast_no_devices_tips: StringResource get() = StringResource(
            "cast_no_devices_tips",
            "Make sure the TV is on and connected to the same Wi-Fi. Guest networks and VPNs often block casting.",
        )
        val cast_now_casting: StringResource get() = StringResource("cast_now_casting", "Casting now")
        val cast_send_current_video: StringResource get() = StringResource("cast_send_current_video", "Send this video")
        val cast_quality: StringResource get() = StringResource("cast_quality", "Quality")
        val cast_forward_10s: StringResource get() = StringResource("cast_forward_10s", "Forward 10s")
        val pref_library_progress_banner: StringResource get() = StringResource(
            "pref_library_progress_banner",
            "Show progress banner",
        )
        val pref_library_progress_banner_summary: StringResource get() = StringResource(
            "pref_library_progress_banner_summary",
            "Shows library updates and syncs at the top of the app",
        )
        val pref_library_progress_banner_style: StringResource get() = StringResource(
            "pref_library_progress_banner_style",
            "Progress banner style",
        )
        val progress_banner_simple: StringResource get() = StringResource("progress_banner_simple", "Simple")
        val progress_banner_detailed: StringResource get() = StringResource("progress_banner_detailed", "Detailed")
        val progress_banner_show_details: StringResource get() = StringResource(
            "progress_banner_show_details",
            "Show details",
        )
        val progress_banner_hide_details: StringResource get() = StringResource(
            "progress_banner_hide_details",
            "Hide details",
        )
        val progress_banner_counts: StringResource get() = StringResource("progress_banner_counts", "%1\$d of %2\$d")
        val progress_banner_checking_label: StringResource get() = StringResource(
            "progress_banner_checking_label",
            "Checking",
        )
        val progress_banner_tile_checked: StringResource get() = StringResource(
            "progress_banner_tile_checked",
            "Checked",
        )
        val progress_banner_tile_updates: StringResource get() = StringResource(
            "progress_banner_tile_updates",
            "With updates",
        )
        val progress_banner_tile_failed: StringResource get() = StringResource("progress_banner_tile_failed", "Failed")
        val progress_banner_tile_left: StringResource get() = StringResource("progress_banner_tile_left", "Left")
        val progress_banner_seconds: StringResource get() = StringResource("progress_banner_seconds", "~%d s")
        val progress_banner_minutes: StringResource get() = StringResource("progress_banner_minutes", "~%d min")
        val progress_banner_calculating: StringResource get() = StringResource(
            "progress_banner_calculating",
            "Calculating…",
        )
        val label_library_update_errors: StringResource get() = StringResource(
            "label_library_update_errors",
            "Library update errors",
        )
        val label_library_update_errors_count: StringResource get() = StringResource(
            "label_library_update_errors_count",
            "Library update errors (%d)",
        )
        val library_update_errors_empty: StringResource get() = StringResource(
            "library_update_errors_empty",
            "No library update errors",
        )
        val action_clear_library_update_errors: StringResource get() = StringResource(
            "action_clear_library_update_errors",
            "Clear errors",
        )
        val pref_manual_update_ignores_release_period: StringResource get() = StringResource(
            "pref_manual_update_ignores_release_period",
            "Check every entry when updating manually",
        )
        val pref_manual_update_ignores_release_period_summary: StringResource get() = StringResource(
            "pref_manual_update_ignores_release_period_summary",
            "Updates you start yourself don\\'t skip entries outside their predicted release time. Scheduled updates still do.",
        )
        val library_menu_update_library_summary: StringResource get() = StringResource(
            "library_menu_update_library_summary",
            "Look for new episodes or chapters in every category",
        )
        val library_menu_update_category: StringResource get() = StringResource(
            "library_menu_update_category",
            "Update “%1\$s”",
        )
        val library_menu_update_category_summary: StringResource get() = StringResource(
            "library_menu_update_category_summary",
            "Only the entries in this tab",
        )
        val library_menu_check_every_entry: StringResource get() = StringResource(
            "library_menu_check_every_entry",
            "Check everything now",
        )
        val library_update_nothing_due: StringResource get() = StringResource(
            "library_update_nothing_due",
            "Nothing due today: no entry expects something new.",
        )
        val library_menu_check_every_entry_summary: StringResource get() = StringResource(
            "library_menu_check_every_entry_summary",
            "Updates the library without skipping entries not expected to release today",
        )
        val library_menu_sync_summary: StringResource get() = StringResource(
            "library_menu_sync_summary",
            "Sends and receives your library and progress through your sync service",
        )
        val library_menu_random_summary: StringResource get() = StringResource(
            "library_menu_random_summary",
            "Opens a random entry from this tab",
        )
        val pref_notify_skipped_updates: StringResource get() = StringResource(
            "pref_notify_skipped_updates",
            "Notify skipped entries",
        )
        val pref_notify_skipped_updates_summary: StringResource get() = StringResource(
            "pref_notify_skipped_updates_summary",
            "After an update you start yourself, show how many entries it skipped and why",
        )
        val pref_use_tracker_airing_time: StringResource get() = StringResource(
            "pref_use_tracker_airing_time",
            "Use the next episode\\'s airing time",
        )
        val pref_use_tracker_airing_time_summary: StringResource get() = StringResource(
            "pref_use_tracker_airing_time_summary",
            "When a tracker knows when the next episode airs, smart updates check for it then",
        )
        val downloads_library_title: StringResource get() = StringResource("downloads_library_title", "Downloads")
        val downloads_library_refresh: StringResource get() = StringResource(
            "downloads_library_refresh",
            "Rescan downloads",
        )
        val downloads_cast_connect: StringResource get() = StringResource(
            "downloads_cast_connect",
            "Connect a Cast device",
        )
        val downloads_library_empty: StringResource get() = StringResource(
            "downloads_library_empty",
            "No completed downloads yet",
        )
        val downloads_all_titles: StringResource get() = StringResource("downloads_all_titles", "All titles")
        val downloads_in_library: StringResource get() = StringResource("downloads_in_library", "In library")
        val downloads_outside_library: StringResource get() = StringResource(
            "downloads_outside_library",
            "Outside library",
        )
        val downloads_all_sources: StringResource get() = StringResource("downloads_all_sources", "All sources")
        val downloads_sort_count: StringResource get() = StringResource("downloads_sort_count", "Most downloads")
        val downloads_open_title: StringResource get() = StringResource("downloads_open_title", "Open title")
        val downloads_more_actions: StringResource get() = StringResource("downloads_more_actions", "More actions")
        val downloads_delete_finished: StringResource get() = StringResource(
            "downloads_delete_finished",
            "Delete finished downloads",
        )
        val downloads_no_playable_items: StringResource get() = StringResource(
            "downloads_no_playable_items",
            "No downloaded episodes or chapters are available to open.",
        )
        val downloads_watched: StringResource get() = StringResource("downloads_watched", "Watched")
        val downloads_read: StringResource get() = StringResource("downloads_read", "Read")
        val downloads_in_progress: StringResource get() = StringResource("downloads_in_progress", "Started")
        val downloads_delete_message: StringResource get() = StringResource(
            "downloads_delete_message",
            "This removes the downloaded files. Downloads protected by your settings are kept.",
        )
        val downloads_file_missing: StringResource get() = StringResource(
            "downloads_file_missing",
            "This download is no longer available on disk.",
        )
        val downloads_load_error: StringResource get() = StringResource(
            "downloads_load_error",
            "Could not load downloads.",
        )
        val downloads_open_error: StringResource get() = StringResource(
            "downloads_open_error",
            "Could not open this download.",
        )
        val downloads_queue_count: StringResource get() = StringResource("downloads_queue_count", "%1\$s (%2\$d)")
        val downloads_showing_titles: StringResource get() = StringResource(
            "downloads_showing_titles",
            "%1\$d of %2\$d titles",
        )
        val downloads_your_library: StringResource get() = StringResource("downloads_your_library", "Downloaded titles")
        val downloads_sort_size: StringResource get() = StringResource("downloads_sort_size", "Largest first")
        val downloads_clear_filters: StringResource get() = StringResource("downloads_clear_filters", "Clear filters")
        val downloads_measuring_size: StringResource get() = StringResource("downloads_measuring_size", "Calculating…")
        val downloads_size_unavailable: StringResource get() = StringResource(
            "downloads_size_unavailable",
            "Unavailable",
        )
        val downloads_storage_details: StringResource get() = StringResource(
            "downloads_storage_details",
            "Storage details",
        )
        val downloads_volume_free: StringResource get() = StringResource("downloads_volume_free", "Free space")
        val downloads_volume_used: StringResource get() = StringResource("downloads_volume_used", "Volume used")
        val downloads_volume_total: StringResource get() = StringResource("downloads_volume_total", "Volume capacity")
        val downloads_location: StringResource get() = StringResource("downloads_location", "Downloads folder")
        val downloads_watched_count: StringResource get() = StringResource(
            "downloads_watched_count",
            "%1\$d/%2\$d watched",
        )
        val downloads_read_count: StringResource get() = StringResource("downloads_read_count", "%1\$d/%2\$d read")
        val downloads_watch_position: StringResource get() = StringResource(
            "downloads_watch_position",
            "Resume at %1\$s",
        )
        val downloads_read_position: StringResource get() = StringResource(
            "downloads_read_position",
            "Resume at page %1\$d",
        )
        val downloads_file_size: StringResource get() = StringResource("downloads_file_size", "File size")
        val downloads_file_name: StringResource get() = StringResource("downloads_file_name", "File name")
        val downloads_file_path: StringResource get() = StringResource("downloads_file_path", "File path")
        val downloads_file_format: StringResource get() = StringResource("downloads_file_format", "Format")
        val downloads_item_duration: StringResource get() = StringResource("downloads_item_duration", "Duration")
        val downloads_file_modified: StringResource get() = StringResource("downloads_file_modified", "File modified")
        val downloads_item_release: StringResource get() = StringResource("downloads_item_release", "Release")
        val downloads_file_section: StringResource get() = StringResource("downloads_file_section", "File")
        val downloads_video_section: StringResource get() = StringResource("downloads_video_section", "Media details")
        val downloads_video_resolution: StringResource get() = StringResource(
            "downloads_video_resolution",
            "Resolution",
        )
        val downloads_video_resolution_value: StringResource get() = StringResource(
            "downloads_video_resolution_value",
            "%1\$d × %2\$d · %3\$s",
        )
        val downloads_video_codec: StringResource get() = StringResource("downloads_video_codec", "Video codec")
        val downloads_video_bitrate: StringResource get() = StringResource("downloads_video_bitrate", "Video bitrate")
        val downloads_video_frame_rate: StringResource get() = StringResource(
            "downloads_video_frame_rate",
            "Frame rate",
        )
        val downloads_audio_codec: StringResource get() = StringResource("downloads_audio_codec", "Audio codec")
        val downloads_audio_bitrate: StringResource get() = StringResource("downloads_audio_bitrate", "Audio bitrate")
        val downloads_audio_sample_rate: StringResource get() = StringResource(
            "downloads_audio_sample_rate",
            "Sample rate",
        )
        val downloads_audio_channels: StringResource get() = StringResource(
            "downloads_audio_channels",
            "Audio channels",
        )
        val downloads_audio_channels_value: StringResource get() = StringResource(
            "downloads_audio_channels_value",
            "%1\$d · %2\$s",
        )
        val downloads_audio_mono: StringResource get() = StringResource("downloads_audio_mono", "Mono")
        val downloads_audio_stereo: StringResource get() = StringResource("downloads_audio_stereo", "Stereo")
        val downloads_audio_surround: StringResource get() = StringResource("downloads_audio_surround", "Surround")
        val downloads_video_tracks: StringResource get() = StringResource("downloads_video_tracks", "Video tracks")
        val downloads_audio_tracks: StringResource get() = StringResource("downloads_audio_tracks", "Audio tracks")
        val downloads_subtitle_tracks: StringResource get() = StringResource(
            "downloads_subtitle_tracks",
            "Subtitle tracks",
        )
        val downloads_page_count: StringResource get() = StringResource("downloads_page_count", "Pages")
        val downloads_page_count_value: StringResource get() = StringResource(
            "downloads_page_count_value",
            "%1\$d pages",
        )
        val downloads_storage_heading: StringResource get() = StringResource("downloads_storage_heading", "Storage")
        val downloads_view_storage: StringResource get() = StringResource("downloads_view_storage", "View details")
        val downloads_storage_anime: StringResource get() = StringResource("downloads_storage_anime", "Anime downloads")
        val downloads_storage_manga: StringResource get() = StringResource("downloads_storage_manga", "Manga downloads")
        val downloads_other_used: StringResource get() = StringResource("downloads_other_used", "Other space used")
        val downloads_largest_titles: StringResource get() = StringResource(
            "downloads_largest_titles",
            "Largest downloads",
        )
        val downloads_carousel_position: StringResource get() = StringResource(
            "downloads_carousel_position",
            "Cover %1\$d of %2\$d",
        )
        val downloads_cast_all: StringResource get() = StringResource(
            "downloads_cast_all",
            "Add all downloaded episodes to the Cast queue",
        )
        val downloads_genres: StringResource get() = StringResource("downloads_genres", "Genres")
        val downloads_episode_view: StringResource get() = StringResource("downloads_episode_view", "View")
        val downloads_chapter_view: StringResource get() = StringResource("downloads_chapter_view", "View")
        val downloads_episode_card_overlay: StringResource get() = StringResource(
            "downloads_episode_card_overlay",
            "Text and menu over artwork",
        )
        val downloads_episodes_per_row: StringResource get() = StringResource(
            "downloads_episodes_per_row",
            "Grid · %1\$d per row",
        )
        val downloads_chapters_per_row: StringResource get() = StringResource(
            "downloads_chapters_per_row",
            "Grid · %1\$d per row",
        )
        val downloads_item_status: StringResource get() = StringResource("downloads_item_status", "Status")
        val downloads_showing_items: StringResource get() = StringResource("downloads_showing_items", "%1\$d of %2\$s")
        val downloads_show_all_items: StringResource get() = StringResource("downloads_show_all_items", "Show all")
        val downloads_order_original: StringResource get() = StringResource(
            "downloads_order_original",
            "Original order",
        )
        val downloads_order_modified: StringResource get() = StringResource(
            "downloads_order_modified",
            "Recently modified",
        )
        val downloads_order_number_ascending: StringResource get() = StringResource(
            "downloads_order_number_ascending",
            "Number: lowest first",
        )
        val downloads_order_number_descending: StringResource get() = StringResource(
            "downloads_order_number_descending",
            "Number: highest first",
        )
        val downloads_more_summary: StringResource get() = StringResource(
            "downloads_more_summary",
            "Anime and manga saved on this device",
        )
        val downloads_delete_all: StringResource get() = StringResource("downloads_delete_all", "Delete all downloads")
        val downloads_delete_selected: StringResource get() = StringResource(
            "downloads_delete_selected",
            "Delete selected downloads",
        )
        val downloads_select: StringResource get() = StringResource("downloads_select", "Select")
        val downloads_filter_in_progress: StringResource get() = StringResource(
            "downloads_filter_in_progress",
            "In progress",
        )
        val downloads_delete_titles_summary: StringResource get() = StringResource(
            "downloads_delete_titles_summary",
            "%1\$d titles · %2\$s",
        )
        val downloads_item_details: StringResource get() = StringResource("downloads_item_details", "Download details")
        val downloads_synopsis: StringResource get() = StringResource("downloads_synopsis", "Synopsis")
        val downloads_sort_recent: StringResource get() = StringResource("downloads_sort_recent", "Most recent")
        val downloads_quality_4k: StringResource get() = StringResource("downloads_quality_4k", "4K")
        val downloads_quality_progressive: StringResource get() = StringResource(
            "downloads_quality_progressive",
            "%1\$sp",
        )
        val downloads_bitrate_mbps: StringResource get() = StringResource("downloads_bitrate_mbps", "%1\$s Mb/s")
        val downloads_bitrate_kbps: StringResource get() = StringResource("downloads_bitrate_kbps", "%1\$s kb/s")
        val downloads_frame_rate: StringResource get() = StringResource("downloads_frame_rate", "%1\$s fps")
        val downloads_sample_rate_khz: StringResource get() = StringResource("downloads_sample_rate_khz", "%1\$s kHz")
        val pref_enable_dlna_cast: StringResource get() = StringResource("pref_enable_dlna_cast", "Enable DLNA casting")
        val pref_enable_dlna_cast_summary: StringResource get() = StringResource(
            "pref_enable_dlna_cast_summary",
            "Find compatible TVs from the player’s cast menu. Downloaded episodes are recommended: online links often fail or stop on DLNA TVs",
        )
        val pref_dlna_autoplay_next: StringResource get() = StringResource(
            "pref_dlna_autoplay_next",
            "Play the next queued episode on DLNA",
        )
        val pref_dlna_autoplay_next_summary: StringResource get() = StringResource(
            "pref_dlna_autoplay_next_summary",
            "When an episode ends, the next one in the queue starts on the TV by itself",
        )
        val cast_dlna_speed_unsupported: StringResource get() = StringResource(
            "cast_dlna_speed_unsupported",
            "DLNA TVs play at normal speed only",
        )
        val cast_dlna_error: StringResource get() = StringResource(
            "cast_dlna_error",
            "Could not complete the DLNA request. Check the TV and try again.",
        )
        val cast_dlna_video_unavailable: StringResource get() = StringResource(
            "cast_dlna_video_unavailable",
            "This video is unavailable for DLNA. Open an online video or a downloaded episode and try again.",
        )
        val cast_device_type_google_cast: StringResource get() = StringResource(
            "cast_device_type_google_cast",
            "Google Cast",
        )
        val cast_device_type_dlna: StringResource get() = StringResource("cast_device_type_dlna", "DLNA")
        val cast_device_type_fire_tv: StringResource get() = StringResource(
            "cast_device_type_fire_tv",
            "Fire TV · %1\$s",
        )
        val cast_device_type_samsung: StringResource get() = StringResource(
            "cast_device_type_samsung",
            "Samsung · %1\$s",
        )
    }

    object plurals : ResourceContainer<PluralsResource> {
        val eh_retry_toast: PluralsResource get() = PluralsResource("eh_retry_toast")
        val notification_new_episodes_downloaded: PluralsResource get() = PluralsResource(
            "notification_new_episodes_downloaded",
        )
        val pref_download_slots_any_source_summary: PluralsResource get() = PluralsResource(
            "pref_download_slots_any_source_summary",
        )
        val pref_download_slots_per_source_summary: PluralsResource get() = PluralsResource(
            "pref_download_slots_per_source_summary",
        )
        val cast_queue_upcoming_count: PluralsResource get() = PluralsResource("cast_queue_upcoming_count")
        val cast_queue_history_count: PluralsResource get() = PluralsResource("cast_queue_history_count")
        val library_update_skipped: PluralsResource get() = PluralsResource("library_update_skipped")
        val downloads_episode_count: PluralsResource get() = PluralsResource("downloads_episode_count")
        val downloads_chapter_count: PluralsResource get() = PluralsResource("downloads_chapter_count")
        val downloads_title_count: PluralsResource get() = PluralsResource("downloads_title_count")
        val cast_devices_available: PluralsResource get() = PluralsResource("cast_devices_available")
    }
}
