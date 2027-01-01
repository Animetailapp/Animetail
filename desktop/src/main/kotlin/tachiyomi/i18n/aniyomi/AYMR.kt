package tachiyomi.i18n.aniyomi

import dev.icerock.moko.resources.PluralsResource
import dev.icerock.moko.resources.ResourceContainer
import dev.icerock.moko.resources.StringResource

@Suppress("ktlint:standard:class-naming")
object AYMR {
    object strings : ResourceContainer<StringResource> {
        val confirm_exit: StringResource get() = StringResource("confirm_exit", "Enable Horizontal Seek")
        val action_filter_started: StringResource get() = StringResource("action_filter_started", "Started")
        val action_sort_airing_time: StringResource get() = StringResource("action_sort_airing_time", "Airing time")
        val action_display_unseen_badge: StringResource get() = StringResource(
            "action_display_unseen_badge",
            "Unseen episodes",
        )
        val action_reorganize_by: StringResource get() = StringResource("action_reorganize_by", "Reorder")
        val relative_time_now: StringResource get() = StringResource("relative_time_now", "Now")
        val action_stop: StringResource get() = StringResource("action_stop", "Stop")
        val action_continue: StringResource get() = StringResource("action_continue", "Continue")
        val manga: StringResource get() = StringResource("manga", "Manga")
        val pref_library_summary: StringResource get() = StringResource(
            "pref_library_summary",
            "Categories, global update, chapter/episode swipe",
        )
        val pref_behavior: StringResource get() = StringResource("pref_behavior", "Chapter behavior")
        val action_add_repo_message: StringResource get() = StringResource(
            "action_add_repo_message",
            "Add additional repos to %s. This should be a URL that ends with \\\"index.min.json\\\".",
        )
        val download_ahead_info: StringResource get() = StringResource(
            "download_ahead_info",
            "Only works if the current chapter/episode + the next one are already downloaded.",
        )
        val non_library_settings: StringResource get() = StringResource(
            "non_library_settings",
            "All read/watched entries",
        )
        val action_sort_last_manga_update: StringResource get() = StringResource(
            "action_sort_last_manga_update",
            "Last manga update",
        )
        val action_show_manga: StringResource get() = StringResource("action_show_manga", "Show manga")
        val action_display_show_continue_reading_button: StringResource get() = StringResource(
            "action_display_show_continue_reading_button",
            "Continue watching/reading button",
        )
        val pref_update_only_completely_read: StringResource get() = StringResource(
            "pref_update_only_completely_read",
            "Skip entries with unseen episode(s)/unread chapter(s)",
        )
        val pref_library_update_show_tab_badge: StringResource get() = StringResource(
            "pref_library_update_show_tab_badge",
            "Show unseen/unread count on Updates icon",
        )
        val pref_category_delete_chapters: StringResource get() = StringResource(
            "pref_category_delete_chapters",
            "Delete chapters/episodes",
        )
        val pref_remove_after_marked_as_read: StringResource get() = StringResource(
            "pref_remove_after_marked_as_read",
            "After manually marked as read/watched",
        )
        val pref_remove_after_read: StringResource get() = StringResource(
            "pref_remove_after_read",
            "After reading/watching automatically delete",
        )
        val pref_remove_bookmarked_chapters: StringResource get() = StringResource(
            "pref_remove_bookmarked_chapters",
            "Allow deleting bookmarked chapters/episodes",
        )
        val pref_auto_update_manga_sync: StringResource get() = StringResource(
            "pref_auto_update_manga_sync",
            "Update progress after reading/watching",
        )
        val pref_auto_update_manga_on_mark_read: StringResource get() = StringResource(
            "pref_auto_update_manga_on_mark_read",
            "Update progress when marked as read/watched",
        )
        val pref_clear_chapter_cache: StringResource get() = StringResource(
            "pref_clear_chapter_cache",
            "Clear chapter and episode cache",
        )
        val pref_auto_clear_chapter_cache: StringResource get() = StringResource(
            "pref_auto_clear_chapter_cache",
            "Clear episode/chapter cache on app launch",
        )
        val clear_database_confirmation: StringResource get() = StringResource(
            "clear_database_confirmation",
            "Are you sure? Completed episodes and chapters and progress of non-library entries will be lost",
        )
        val pref_incognito_mode_summary: StringResource get() = StringResource(
            "pref_incognito_mode_summary",
            "Pauses your history",
        )
        val manga_from_library: StringResource get() = StringResource("manga_from_library", "Manga from library")
        val also_set_chapter_settings_for_library: StringResource get() = StringResource(
            "also_set_chapter_settings_for_library",
            "Also apply to all manga in my library",
        )
        val dialog_with_checkbox_reset: StringResource get() = StringResource(
            "dialog_with_checkbox_reset",
            "Reset all chapters for this manga",
        )
        val download_insufficient_space: StringResource get() = StringResource(
            "download_insufficient_space",
            "Couldn\\'t download due to low storage space",
        )
        val download_queue_size_warning: StringResource get() = StringResource(
            "download_queue_size_warning",
            "Warning: large bulk downloads may lead to sources becoming slower and/or blocking Aniyomi. Tap to learn more.",
        )
        val pref_invalidate_download_cache_summary: StringResource get() = StringResource(
            "pref_invalidate_download_cache_summary",
            "Force app to recheck downloaded chapters and episodes",
        )
        val label_player_settings: StringResource get() = StringResource("label_player_settings", "Player settings")
        val label_player: StringResource get() = StringResource("label_player", "Player")
        val action_search_player_settings: StringResource get() = StringResource(
            "action_search_player_settings",
            "Search player settings",
        )
        val pref_player_settings_summary: StringResource get() = StringResource(
            "pref_player_settings_summary",
            "Internal player, gestures, decoders, subtitles",
        )
        val pref_player_internal: StringResource get() = StringResource("pref_player_internal", "Internal player")
        val pref_player_internal_summary: StringResource get() = StringResource(
            "pref_player_internal_summary",
            "Progress, controls, orientation",
        )
        val pref_progress_mark_as_seen: StringResource get() = StringResource(
            "pref_progress_mark_as_seen",
            "At what point to mark the episode as seen",
        )
        val pref_progress_70: StringResource get() = StringResource("pref_progress_70", "70%")
        val pref_progress_75: StringResource get() = StringResource("pref_progress_75", "75%")
        val pref_progress_80: StringResource get() = StringResource("pref_progress_80", "80%")
        val pref_progress_85: StringResource get() = StringResource("pref_progress_85", "85%")
        val pref_progress_90: StringResource get() = StringResource("pref_progress_90", "90%")
        val pref_progress_95: StringResource get() = StringResource("pref_progress_95", "95%")
        val pref_progress_100: StringResource get() = StringResource("pref_progress_100", "100%")
        val pref_preserve_watching_position: StringResource get() = StringResource(
            "pref_preserve_watching_position",
            "Preserve watch position on seen episodes",
        )
        val pref_category_player_orientation: StringResource get() = StringResource(
            "pref_category_player_orientation",
            "Orientation",
        )
        val rotation_video: StringResource get() = StringResource("rotation_video", "Video")
        val rotation_reverse_landscape: StringResource get() = StringResource(
            "rotation_reverse_landscape",
            "Reverse landscape",
        )
        val rotation_sensor_portrait: StringResource get() = StringResource(
            "rotation_sensor_portrait",
            "Sensor portrait",
        )
        val rotation_sensor_landscape: StringResource get() = StringResource(
            "rotation_sensor_landscape",
            "Sensor landscape",
        )
        val pref_category_controls: StringResource get() = StringResource("pref_category_controls", "Controls")
        val pref_controls_allow_gestures_in_panels: StringResource get() = StringResource(
            "pref_controls_allow_gestures_in_panels",
            "Allow gesture in panels",
        )
        val pref_controls_show_loading: StringResource get() = StringResource(
            "pref_controls_show_loading",
            "Show loading circle",
        )
        val pref_controls_show_chapter_indicator: StringResource get() = StringResource(
            "pref_controls_show_chapter_indicator",
            "Show current chapter indicator",
        )
        val pref_controls_show_chapter_indicator_info: StringResource get() = StringResource(
            "pref_controls_show_chapter_indicator_info",
            "Only appears if the video has chapters",
        )
        val pref_controls_display_volume_percentage: StringResource get() = StringResource(
            "pref_controls_display_volume_percentage",
            "Display volume as percentage",
        )
        val pref_remember_brightness: StringResource get() = StringResource(
            "pref_remember_brightness",
            "Remember and switch to the last used brightness",
        )
        val pref_remember_volume: StringResource get() = StringResource(
            "pref_remember_volume",
            "Remember and switch to the last used volume",
        )
        val pref_hosters: StringResource get() = StringResource("pref_hosters", "Hosters")
        val pref_hosters_show_failure: StringResource get() = StringResource(
            "pref_hosters_show_failure",
            "Display failed hosters",
        )
        val pref_hosters_show_empty: StringResource get() = StringResource(
            "pref_hosters_show_empty",
            "Display empty hosters",
        )
        val pref_hosters_switch_on_error: StringResource get() = StringResource(
            "pref_hosters_switch_on_error",
            "Switch hoster on playback error",
        )
        val pref_hosters_switch_on_error_summary: StringResource get() = StringResource(
            "pref_hosters_switch_on_error_summary",
            "Automatically try the next available video when the current one fails to play",
        )
        val pref_hosters_priority: StringResource get() = StringResource("pref_hosters_priority", "Hoster priority")
        val pref_hosters_priority_summary: StringResource get() = StringResource(
            "pref_hosters_priority_summary",
            "%1\$s · %2\$d disabled",
        )
        val pref_hosters_priority_empty: StringResource get() = StringResource(
            "pref_hosters_priority_empty",
            "Set it from the qualities sheet in the player",
        )
        val pref_hosters_priority_reset: StringResource get() = StringResource(
            "pref_hosters_priority_reset",
            "Reset hoster priority",
        )
        val pref_hoster_cache: StringResource get() = StringResource("pref_hoster_cache", "Link cache")
        val pref_hoster_cache_duration: StringResource get() = StringResource(
            "pref_hoster_cache_duration",
            "Video links cache duration",
        )
        val pref_hoster_cache_duration_summary: StringResource get() = StringResource(
            "pref_hoster_cache_duration_summary",
            "Final stream links of each hoster. They expire after a few hours. Current: %s",
        )
        val pref_hoster_list_cache_duration: StringResource get() = StringResource(
            "pref_hoster_list_cache_duration",
            "Hoster list cache duration",
        )
        val pref_hoster_list_cache_duration_summary: StringResource get() = StringResource(
            "pref_hoster_list_cache_duration_summary",
            "Hosters available for each episode. They rarely change. Current: %s",
        )
        val pref_hoster_cache_clear: StringResource get() = StringResource(
            "pref_hoster_cache_clear",
            "Clear link cache",
        )
        val pref_hoster_cache_clear_source_summary: StringResource get() = StringResource(
            "pref_hoster_cache_clear_source_summary",
            "Removes the cached links of this source",
        )
        val pref_hoster_cache_duration_all_sources_summary: StringResource get() = StringResource(
            "pref_hoster_cache_duration_all_sources_summary",
            "%s. Applies to all sources",
        )
        val pref_hoster_cache_cleared: StringResource get() = StringResource(
            "pref_hoster_cache_cleared",
            "Link cache cleared",
        )
        val pref_player_fullscreen: StringResource get() = StringResource(
            "pref_player_fullscreen",
            "Show content in display cutout",
        )
        val pref_player_hide_controls: StringResource get() = StringResource(
            "pref_player_hide_controls",
            "Hide player controls when opening the player",
        )
        val pref_show_system_bar: StringResource get() = StringResource(
            "pref_show_system_bar",
            "Show system status bar with controls",
        )
        val pref_reduce_motion: StringResource get() = StringResource("pref_reduce_motion", "Reduce player animation")
        val pref_player_time_to_disappear: StringResource get() = StringResource(
            "pref_player_time_to_disappear",
            "Hide player controls time",
        )
        val pref_player_time_to_disappear_summary: StringResource get() = StringResource(
            "pref_player_time_to_disappear_summary",
            "%1\$s ms",
        )
        val pref_panel_opacity: StringResource get() = StringResource("pref_panel_opacity", "Panel opacity")
        val pref_category_intro_skip: StringResource get() = StringResource("pref_category_intro_skip", "Intro skip")
        val pref_enable_intro_skip: StringResource get() = StringResource("pref_enable_intro_skip", "Enable intro skip")
        val pref_enable_auto_skip_ani_skip: StringResource get() = StringResource(
            "pref_enable_auto_skip_ani_skip",
            "Enable auto skip",
        )
        val pref_enable_netflix_style_aniskip: StringResource get() = StringResource(
            "pref_enable_netflix_style_aniskip",
            "Enable Netflix style",
        )
        val pref_waiting_time_aniskip: StringResource get() = StringResource(
            "pref_waiting_time_aniskip",
            "Button timeout",
        )
        val pref_waiting_time_aniskip_5: StringResource get() = StringResource(
            "pref_waiting_time_aniskip_5",
            "5 seconds",
        )
        val pref_waiting_time_aniskip_6: StringResource get() = StringResource(
            "pref_waiting_time_aniskip_6",
            "6 seconds",
        )
        val pref_waiting_time_aniskip_7: StringResource get() = StringResource(
            "pref_waiting_time_aniskip_7",
            "7 seconds",
        )
        val pref_waiting_time_aniskip_8: StringResource get() = StringResource(
            "pref_waiting_time_aniskip_8",
            "8 seconds",
        )
        val pref_waiting_time_aniskip_9: StringResource get() = StringResource(
            "pref_waiting_time_aniskip_9",
            "9 seconds",
        )
        val pref_waiting_time_aniskip_10: StringResource get() = StringResource(
            "pref_waiting_time_aniskip_10",
            "10 seconds",
        )
        val pref_category_player_aniskip_info: StringResource get() = StringResource(
            "pref_category_player_aniskip_info",
            "AniSkip requires the anime to be tracked with MAL or Anilist to work",
        )
        val pref_enable_aniskip: StringResource get() = StringResource("pref_enable_aniskip", "Enable AniSkip")
        val pref_disable_aniskip_chapter: StringResource get() = StringResource(
            "pref_disable_aniskip_chapter",
            "Disable AniSkip if video already contains chapters",
        )
        val pref_category_pip: StringResource get() = StringResource("pref_category_pip", "Picture-in-Picture (PiP)")
        val pref_enable_pip: StringResource get() = StringResource("pref_enable_pip", "Enable the use of PiP mode")
        val pref_pip_episode_toasts: StringResource get() = StringResource(
            "pref_pip_episode_toasts",
            "Show episode toasts when switching episodes in PiP mode",
        )
        val pref_pip_on_exit: StringResource get() = StringResource(
            "pref_pip_on_exit",
            "Automatically switch to PiP mode on exiting the player",
        )
        val pref_pip_replace_with_previous: StringResource get() = StringResource(
            "pref_pip_replace_with_previous",
            "Replaces the \"Skip 10 seconds\" option with \"Previous episode\"",
        )
        val pref_category_external_player: StringResource get() = StringResource(
            "pref_category_external_player",
            "External player",
        )
        val pref_always_use_external_player: StringResource get() = StringResource(
            "pref_always_use_external_player",
            "Always use external player",
        )
        val pref_external_player_preference: StringResource get() = StringResource(
            "pref_external_player_preference",
            "External player preference",
        )
        val pref_player_gestures: StringResource get() = StringResource("pref_player_gestures", "Gestures")
        val pref_player_gestures_summary: StringResource get() = StringResource(
            "pref_player_gestures_summary",
            "Seeking, double tap, media controls",
        )
        val pref_category_player_sliders: StringResource get() = StringResource(
            "pref_category_player_sliders",
            "Sliders",
        )
        val enable_volume_brightness_gestures: StringResource get() = StringResource(
            "enable_volume_brightness_gestures",
            "Enable Volume and Brightness Gestures",
        )
        val pref_controls_swap_vol_brightness: StringResource get() = StringResource(
            "pref_controls_swap_vol_brightness",
            "Swap volume and brightness slider",
        )
        val pref_category_player_seeking: StringResource get() = StringResource(
            "pref_category_player_seeking",
            "Seeking",
        )
        val enable_horizontal_seek_gesture: StringResource get() = StringResource(
            "enable_horizontal_seek_gesture",
            "Enable Horizontal Seek Gesture",
        )
        val enable_horizontal_seek_gesture_summary: StringResource get() = StringResource(
            "enable_horizontal_seek_gesture_summary",
            "Swipe left or right to rewind or fast-forward",
        )
        val pref_show_seekbar: StringResource get() = StringResource("pref_show_seekbar", "Show seekbar when seeking")
        val pref_default_intro_length: StringResource get() = StringResource(
            "pref_default_intro_length",
            "Default skip intro length",
        )
        val pref_intro_length: StringResource get() = StringResource("pref_intro_length", "Skip intro length")
        val pref_skip_length: StringResource get() = StringResource("pref_skip_length", "Double tap to skip length")
        val pref_skip_30: StringResource get() = StringResource("pref_skip_30", "30s")
        val pref_skip_20: StringResource get() = StringResource("pref_skip_20", "20s")
        val pref_skip_10: StringResource get() = StringResource("pref_skip_10", "10s")
        val pref_skip_5: StringResource get() = StringResource("pref_skip_5", "5s")
        val pref_skip_3: StringResource get() = StringResource("pref_skip_3", "3s")
        val pref_skip_disable: StringResource get() = StringResource("pref_skip_disable", "Disable")
        val pref_player_smooth_seek: StringResource get() = StringResource(
            "pref_player_smooth_seek",
            "Enable precise seeking",
        )
        val pref_player_smooth_seek_summary: StringResource get() = StringResource(
            "pref_player_smooth_seek_summary",
            "When enabled, seeking will not focus on keyframes, leading to slower but precise seeking",
        )
        val pref_category_double_tap: StringResource get() = StringResource("pref_category_double_tap", "Double tap")
        val pref_left_double_tap: StringResource get() = StringResource("pref_left_double_tap", "Double tap (left)")
        val pref_center_double_tap: StringResource get() = StringResource(
            "pref_center_double_tap",
            "Double tap (center)",
        )
        val pref_right_double_tap: StringResource get() = StringResource("pref_right_double_tap", "Double tap (right)")
        val pref_double_tap_info: StringResource get() = StringResource(
            "pref_double_tap_info",
            "When a tap gesture is set to \"Custom\", it can be bound through input.conf. The key codes are 0x10001 for left, 0x10002 for center, and 0x10003 for right.",
        )
        val single_action_none: StringResource get() = StringResource("single_action_none", "None")
        val single_action_seek: StringResource get() = StringResource("single_action_seek", "Seek")
        val single_action_playpause: StringResource get() = StringResource("single_action_playpause", "Play/Pause")
        val single_action_switch: StringResource get() = StringResource("single_action_switch", "Change episode")
        val single_action_custom: StringResource get() = StringResource("single_action_custom", "Custom")
        val pref_category_media_controls: StringResource get() = StringResource(
            "pref_category_media_controls",
            "Media controls",
        )
        val pref_media_previous: StringResource get() = StringResource("pref_media_previous", "Previous")
        val pref_media_playpause: StringResource get() = StringResource("pref_media_playpause", "Play/Pause")
        val pref_media_next: StringResource get() = StringResource("pref_media_next", "Next")
        val pref_media_info: StringResource get() = StringResource(
            "pref_media_info",
            "When a media control is set to \"Custom\", it can be bound through input.conf. The key codes are 0x10004 for previous, 0x10005 for play/pause, and 0x10006 for next.",
        )
        val pref_player_decoder: StringResource get() = StringResource("pref_player_decoder", "Decoder")
        val pref_player_decoder_summary: StringResource get() = StringResource(
            "pref_player_decoder_summary",
            "Hardware decoding, pixel format, debanding",
        )
        val pref_try_hw: StringResource get() = StringResource("pref_try_hw", "Try hardware decoding")
        val pref_gpu_next_title: StringResource get() = StringResource("pref_gpu_next_title", "Enable gpu-next")
        val pref_gpu_next_subtitle: StringResource get() = StringResource(
            "pref_gpu_next_subtitle",
            "A new video rendering backend",
        )
        val pref_debanding_title: StringResource get() = StringResource("pref_debanding_title", "Debanding")
        val pref_debanding_none: StringResource get() = StringResource("pref_debanding_none", "None")
        val pref_debanding_cpu: StringResource get() = StringResource("pref_debanding_cpu", "CPU")
        val pref_debanding_gpu: StringResource get() = StringResource("pref_debanding_gpu", "GPU")
        val pref_debanding_yuv420p: StringResource get() = StringResource("pref_debanding_yuv420p", "YUV420P")
        val pref_use_yuv420p_title: StringResource get() = StringResource(
            "pref_use_yuv420p_title",
            "Use YUV420P pixel format",
        )
        val pref_use_yuv420p_subtitle: StringResource get() = StringResource(
            "pref_use_yuv420p_subtitle",
            "May fix black screens on some video codecs, can also improve performance at the cost of quality",
        )
        val pref_player_subtitle: StringResource get() = StringResource("pref_player_subtitle", "Subtitles")
        val pref_player_subtitle_summary: StringResource get() = StringResource(
            "pref_player_subtitle_summary",
            "Preferred languages, whitelist, blacklist",
        )
        val pref_player_subtitle_lang: StringResource get() = StringResource(
            "pref_player_subtitle_lang",
            "Preferred languages",
        )
        val pref_player_subtitle_lang_info: StringResource get() = StringResource(
            "pref_player_subtitle_lang_info",
            "Subtitle language(s) to be selected by default on a video with multiple subtitles, Two- or three-letter languages codes work. Multiple values can be delimited by a comma.",
        )
        val pref_player_subtitle_invalid_lang: StringResource get() = StringResource(
            "pref_player_subtitle_invalid_lang",
            "Invalid code: \\\"%s\\\"",
        )
        val pref_player_subtitle_whitelist: StringResource get() = StringResource(
            "pref_player_subtitle_whitelist",
            "Whitelist",
        )
        val pref_player_subtitle_whitelist_info: StringResource get() = StringResource(
            "pref_player_subtitle_whitelist_info",
            "Whitelist for subtitles. If a whitelist is defined, the first subtitle that contains a whitelisted word will be used. Multiple values can be delimited by a comma.",
        )
        val pref_player_subtitle_blacklist: StringResource get() = StringResource(
            "pref_player_subtitle_blacklist",
            "Blacklist",
        )
        val pref_player_subtitle_blacklist_info: StringResource get() = StringResource(
            "pref_player_subtitle_blacklist_info",
            "Blacklist for subtitles. If a blacklist is defined, all subtitles that contains a blacklisted word will be filtered out. Multiple values can be delimited by a comma.",
        )
        val pref_player_subtitle_black_bars: StringResource get() = StringResource(
            "pref_player_subtitle_black_bars",
            "Render on black bars",
        )
        val pref_player_subtitle_black_bars_summary: StringResource get() = StringResource(
            "pref_player_subtitle_black_bars_summary",
            "Display subtitles on black bars when available",
        )
        val pref_player_audio: StringResource get() = StringResource("pref_player_audio", "Audio")
        val pref_player_audio_summary: StringResource get() = StringResource(
            "pref_player_audio_summary",
            "Preferred languages, pitch correction, audio channels",
        )
        val pref_player_audio_lang: StringResource get() = StringResource(
            "pref_player_audio_lang",
            "Preferred languages",
        )
        val pref_player_audio_lang_info: StringResource get() = StringResource(
            "pref_player_audio_lang_info",
            "Audio language(s) to be selected by default on a video with multiple audio streams, Two- or three-letter languages codes work. Multiple values can be delimited by a comma.",
        )
        val pref_player_audio_pitch_correction: StringResource get() = StringResource(
            "pref_player_audio_pitch_correction",
            "Enable audio pitch correction",
        )
        val pref_player_audio_pitch_correction_summary: StringResource get() = StringResource(
            "pref_player_audio_pitch_correction_summary",
            "Prevents the audio from becoming high-pitched at faster speeds and low-pitched at slower speeds",
        )
        val pref_player_audio_channels: StringResource get() = StringResource(
            "pref_player_audio_channels",
            "Audio channels",
        )
        val pref_player_audio_channels_auto_safe: StringResource get() = StringResource(
            "pref_player_audio_channels_auto_safe",
            "Auto-safe",
        )
        val pref_player_audio_channels_auto: StringResource get() = StringResource(
            "pref_player_audio_channels_auto",
            "Auto",
        )
        val pref_player_audio_channels_mono: StringResource get() = StringResource(
            "pref_player_audio_channels_mono",
            "Mono",
        )
        val pref_player_audio_channels_stereo: StringResource get() = StringResource(
            "pref_player_audio_channels_stereo",
            "Stereo",
        )
        val pref_player_audio_channels_reverse_stereo: StringResource get() = StringResource(
            "pref_player_audio_channels_reverse_stereo",
            "Reverse stereo",
        )
        val pref_player_audio_boost_cap: StringResource get() = StringResource(
            "pref_player_audio_boost_cap",
            "Volume boost cap",
        )
        val pref_player_custom_button: StringResource get() = StringResource(
            "pref_player_custom_button",
            "Custom buttons",
        )
        val pref_player_custom_button_summary: StringResource get() = StringResource(
            "pref_player_custom_button_summary",
            "Execute lua code with custom buttons",
        )
        val pref_player_custom_button_header: StringResource get() = StringResource(
            "pref_player_custom_button_header",
            "Edit custom buttons",
        )
        val pref_player_custom_button_guide: StringResource get() = StringResource(
            "pref_player_custom_button_guide",
            "Custom buttons guide",
        )
        val pref_player_custom_button_empty: StringResource get() = StringResource(
            "pref_player_custom_button_empty",
            "You have no custom buttons. Tap the plus button to create a custom button.",
        )
        val pref_player_custom_button_add: StringResource get() = StringResource(
            "pref_player_custom_button_add",
            "Add button",
        )
        val pref_player_custom_button_edit: StringResource get() = StringResource(
            "pref_player_custom_button_edit",
            "Edit button",
        )
        val pref_player_custom_button_title: StringResource get() = StringResource(
            "pref_player_custom_button_title",
            "Title",
        )
        val pref_player_custom_button_error_exists: StringResource get() = StringResource(
            "pref_player_custom_button_error_exists",
            "Button already exists!",
        )
        val pref_player_custom_button_content: StringResource get() = StringResource(
            "pref_player_custom_button_content",
            "Lua code",
        )
        val pref_player_custom_button_content_long: StringResource get() = StringResource(
            "pref_player_custom_button_content_long",
            "Lua code (on long press)",
        )
        val pref_player_custom_button_optional: StringResource get() = StringResource(
            "pref_player_custom_button_optional",
            "(optional)",
        )
        val pref_player_custom_button_delete: StringResource get() = StringResource(
            "pref_player_custom_button_delete",
            "Delete button",
        )
        val pref_player_custom_button_delete_confirm: StringResource get() = StringResource(
            "pref_player_custom_button_delete_confirm",
            "Do you wish to delete the button \"%s\"?",
        )
        val pref_player_custom_button_startup: StringResource get() = StringResource(
            "pref_player_custom_button_startup",
            "On startup",
        )
        val pref_player_custom_button_id: StringResource get() = StringResource(
            "pref_player_custom_button_id",
            "(ID: %d)",
        )
        val pref_player_editor: StringResource get() = StringResource("pref_player_editor", "Script editor")
        val pref_player_editor_summary: StringResource get() = StringResource(
            "pref_player_editor_summary",
            "Edit and create new scripts and script options",
        )
        val pref_player_editor_script: StringResource get() = StringResource("pref_player_editor_script", "Scripts")
        val pref_player_editor_script_opts: StringResource get() = StringResource(
            "pref_player_editor_script_opts",
            "Script options",
        )
        val pref_player_no_items: StringResource get() = StringResource(
            "pref_player_no_items",
            "Directory contains no items. Tap the plus button to add a new file.",
        )
        val editor_unsaved_progress: StringResource get() = StringResource(
            "editor_unsaved_progress",
            "You have unsaved changes. Do you still wish to go back?",
        )
        val editor_save_error: StringResource get() = StringResource("editor_save_error", "Unable to save file")
        val editor_save_success: StringResource get() = StringResource("editor_save_success", "File saved")
        val editor_action_rename: StringResource get() = StringResource("editor_action_rename", "Rename file")
        val editor_action_delete: StringResource get() = StringResource("editor_action_delete", "Delete file")
        val editor_file_already_exists: StringResource get() = StringResource(
            "editor_file_already_exists",
            "File already exists",
        )
        val editor_invalid_filename: StringResource get() = StringResource(
            "editor_invalid_filename",
            "Invalid filename",
        )
        val editor_create_file: StringResource get() = StringResource("editor_create_file", "Create file")
        val editor_edit_file: StringResource get() = StringResource("editor_edit_file", "Edit filename")
        val editor_filename: StringResource get() = StringResource("editor_filename", "Filename")
        val editor_create_error: StringResource get() = StringResource("editor_create_error", "Unable to create file")
        val editor_rename_error: StringResource get() = StringResource("editor_rename_error", "Unable to rename file")
        val editor_delete_error: StringResource get() = StringResource("editor_delete_error", "Unable to delete file")
        val editor_delete_file: StringResource get() = StringResource("editor_delete_file", "Delete file")
        val editor_delete_file_confirmation: StringResource get() = StringResource(
            "editor_delete_file_confirmation",
            "Do you wish to delete the file \\\"%s\\\"?",
        )
        val pref_player_torrents: StringResource get() = StringResource("pref_player_torrents", "Torrent")
        val pref_player_torrents_summary: StringResource get() = StringResource(
            "pref_player_torrents_summary",
            "TorrServer options",
        )
        val pref_player_torrents_enable: StringResource get() = StringResource(
            "pref_player_torrents_enable",
            "Enable TorrServer",
        )
        val pref_player_torrents_notice: StringResource get() = StringResource(
            "pref_player_torrents_notice",
            "Legal Notice",
        )
        val pref_player_torrents_notice_text: StringResource get() = StringResource(
            "pref_player_torrents_notice_text",
            "TorrServer relies on peer to peer file sharing to access content. By doing so, you also upload files to others. Any content you share is your sole responsibility.",
        )
        val pref_player_torrents_notice_footer: StringResource get() = StringResource(
            "pref_player_torrents_notice_footer",
            "No further notices will be issued.",
        )
        val pref_player_torrents_port: StringResource get() = StringResource(
            "pref_player_torrents_port",
            "TorrServer port",
        )
        val pref_player_torrents_port_summary: StringResource get() = StringResource(
            "pref_player_torrents_port_summary",
            "Enter 0 to let system choose a port",
        )
        val pref_player_torrents_port_error: StringResource get() = StringResource(
            "pref_player_torrents_port_error",
            "Port must be a number between 0 and 65535",
        )
        val pref_player_torrents_trackers: StringResource get() = StringResource(
            "pref_player_torrents_trackers",
            "Torrent trackers",
        )
        val pref_player_torrents_trackers_reset: StringResource get() = StringResource(
            "pref_player_torrents_trackers_reset",
            "Reset default torrent trackers string",
        )
        val pref_player_torrents_proxy_mode: StringResource get() = StringResource(
            "pref_player_torrents_proxy_mode",
            "Proxy mode",
        )
        val pref_player_torrents_proxy_mode_none: StringResource get() = StringResource(
            "pref_player_torrents_proxy_mode_none",
            "None",
        )
        val pref_player_torrents_proxy_mode_tracker: StringResource get() = StringResource(
            "pref_player_torrents_proxy_mode_tracker",
            "Tracker",
        )
        val pref_player_torrents_proxy_mode_peers: StringResource get() = StringResource(
            "pref_player_torrents_proxy_mode_peers",
            "Peers",
        )
        val pref_player_torrents_proxy_mode_full: StringResource get() = StringResource(
            "pref_player_torrents_proxy_mode_full",
            "Full",
        )
        val pref_player_torrents_proxy_url: StringResource get() = StringResource(
            "pref_player_torrents_proxy_url",
            "Proxy url",
        )
        val pref_player_torrents_proxy_url_dialog: StringResource get() = StringResource(
            "pref_player_torrents_proxy_url_dialog",
            "Supports http, https, socks4, socks4a, socks5, socks5h",
        )
        val pref_player_torrents_proxy_url_invalid_uri: StringResource get() = StringResource(
            "pref_player_torrents_proxy_url_invalid_uri",
            "Invalid uri",
        )
        val pref_player_torrents_proxy_url_invalid_protocol: StringResource get() = StringResource(
            "pref_player_torrents_proxy_url_invalid_protocol",
            "Unsupported protocol: \\\"%s\\\"",
        )
        val pref_player_advanced: StringResource get() = StringResource("pref_player_advanced", "Advanced")
        val pref_player_advanced_summary: StringResource get() = StringResource(
            "pref_player_advanced_summary",
            "User files, mpv.conf, input.conf",
        )
        val pref_mpv_user_files: StringResource get() = StringResource("pref_mpv_user_files", "Use user MPV files")
        val pref_mpv_user_files_summary: StringResource get() = StringResource(
            "pref_mpv_user_files_summary",
            "Use files in mpv-config directory",
        )
        val pref_mpv_conf: StringResource get() = StringResource(
            "pref_mpv_conf",
            "Edit MPV configuration file for further player settings",
        )
        val pref_reset_mpv_conf: StringResource get() = StringResource(
            "pref_reset_mpv_conf",
            "Reset MPV configuration file",
        )
        val pref_mpv_input: StringResource get() = StringResource(
            "pref_mpv_input",
            "Edit MPV input file for keyboard mapping configuration",
        )
        val player_skip_action: StringResource get() = StringResource("player_skip_action", "Skip %1\$s")
        val player_intro_skipped: StringResource get() = StringResource("player_intro_skipped", "%1\$s skipped")
        val player_chapter_type_opening: StringResource get() = StringResource("player_chapter_type_opening", "Opening")
        val player_chapter_type_ending: StringResource get() = StringResource("player_chapter_type_ending", "Ending")
        val player_chapter_type_recap: StringResource get() = StringResource("player_chapter_type_recap", "Recap")
        val player_chapter_type_mixedop: StringResource get() = StringResource(
            "player_chapter_type_mixedop",
            "Mixed opening",
        )
        val player_speed: StringResource get() = StringResource("player_speed", "%.2fx")
        val video_fit_screen: StringResource get() = StringResource("video_fit_screen", "Fit to screen")
        val video_crop_screen: StringResource get() = StringResource("video_crop_screen", "Cropped to screen")
        val video_stretch_screen: StringResource get() = StringResource("video_stretch_screen", "Stretched to screen")
        val mpv_media_title: StringResource get() = StringResource("mpv_media_title", "%1\$s - E%2\$s - %3\$s")
        val toast_sleep_timer_ended: StringResource get() = StringResource(
            "toast_sleep_timer_ended",
            "Sleep timer ended",
        )
        val player_generic_unit_ms: StringResource get() = StringResource("player_generic_unit_ms", "ms")
        val numeric_chooser_value_too_big: StringResource get() = StringResource(
            "numeric_chooser_value_too_big",
            "Value too big",
        )
        val numeric_chooser_value_too_small: StringResource get() = StringResource(
            "numeric_chooser_value_too_small",
            "Value too small",
        )
        val enable_auto_play: StringResource get() = StringResource("enable_auto_play", "Auto-play is on")
        val disable_auto_play: StringResource get() = StringResource("disable_auto_play", "Auto-play is off")
        val player_aniskip_dontskip: StringResource get() = StringResource("player_aniskip_dontskip", "Don\\'t skip")
        val player_aniskip_dontskip_toast: StringResource get() = StringResource(
            "player_aniskip_dontskip_toast",
            "Skipping %1\$s in %2\$d seconds",
        )
        val player_aniskip_skip: StringResource get() = StringResource("player_aniskip_skip", "%s skipped")
        val no_next_episode: StringResource get() = StringResource("no_next_episode", "Next Episode not found!")
        val no_prev_episode: StringResource get() = StringResource("no_prev_episode", "Previous Episode not found!")
        val no_available_videos: StringResource get() = StringResource("no_available_videos", "No available videos")
        val no_hosters: StringResource get() = StringResource("no_hosters", "Hoster list is empty")
        val no_episode_loaded: StringResource get() = StringResource("no_episode_loaded", "No episode loaded")
        val select_hoster_from_empty_list: StringResource get() = StringResource(
            "select_hoster_from_empty_list",
            "Hoster selected from empty list",
        )
        val player_sheets_delay_set_as_default: StringResource get() = StringResource(
            "player_sheets_delay_set_as_default",
            "Set as default",
        )
        val player_sheets_track_title_w_lang: StringResource get() = StringResource(
            "player_sheets_track_title_w_lang",
            "#%1\$d: %2\$s (%3\$s)",
        )
        val player_sheets_track_title_wo_lang: StringResource get() = StringResource(
            "player_sheets_track_title_wo_lang",
            "#%1\$d: %2\$s",
        )
        val player_sheets_track_lang_wo_title: StringResource get() = StringResource(
            "player_sheets_track_lang_wo_title",
            "#%1\$d: %2\$s",
        )
        val player_sheets_track_delay: StringResource get() = StringResource("player_sheets_track_delay", "Delay")
        val player_sheets_track_palette: StringResource get() = StringResource("player_sheets_track_palette", "Palette")
        val player_sheets_audio_delay_title: StringResource get() = StringResource(
            "player_sheets_audio_delay_title",
            "Audio delay",
        )
        val player_sheets_audio_delay_audio_sound_heard: StringResource get() = StringResource(
            "player_sheets_audio_delay_audio_sound_heard",
            "Sound heard",
        )
        val player_sheets_audio_delay_sound_sound_spotted: StringResource get() = StringResource(
            "player_sheets_audio_delay_sound_sound_spotted",
            "Sound spotted",
        )
        val player_sheets_sub_delay_title: StringResource get() = StringResource(
            "player_sheets_sub_delay_title",
            "Subtitle delay",
        )
        val player_sheets_sub_delay_speed: StringResource get() = StringResource(
            "player_sheets_sub_delay_speed",
            "Speed",
        )
        val player_sheets_sub_delay_delay: StringResource get() = StringResource(
            "player_sheets_sub_delay_delay",
            "Delay",
        )
        val player_sheets_sub_delay_subtitle_type_primary: StringResource get() = StringResource(
            "player_sheets_sub_delay_subtitle_type_primary",
            "Primary",
        )
        val player_sheets_sub_delay_subtitle_type_secondary: StringResource get() = StringResource(
            "player_sheets_sub_delay_subtitle_type_secondary",
            "Secondary",
        )
        val player_sheets_sub_delay_subtitle_type_primary_and_secondary: StringResource get() = StringResource(
            "player_sheets_sub_delay_subtitle_type_primary_and_secondary",
            "Both",
        )
        val player_sheets_sub_delay_subtitle_voice_heard: StringResource get() = StringResource(
            "player_sheets_sub_delay_subtitle_voice_heard",
            "Voice heard",
        )
        val player_sheets_sub_delay_subtitle_text_seen: StringResource get() = StringResource(
            "player_sheets_sub_delay_subtitle_text_seen",
            "Text seen",
        )
        val player_sheets_sub_delay_audio_sound_heard: StringResource get() = StringResource(
            "player_sheets_sub_delay_audio_sound_heard",
            "Sound heard",
        )
        val player_sheets_sub_delay_sound_sound_spotted: StringResource get() = StringResource(
            "player_sheets_sub_delay_sound_sound_spotted",
            "Sound spotted",
        )
        val player_sheets_sub_colors_title: StringResource get() = StringResource(
            "player_sheets_sub_colors_title",
            "Colors",
        )
        val player_sheets_subtitles_color_text: StringResource get() = StringResource(
            "player_sheets_subtitles_color_text",
            "Text",
        )
        val player_sheets_subtitles_color_border: StringResource get() = StringResource(
            "player_sheets_subtitles_color_border",
            "Border",
        )
        val player_sheets_subtitles_color_background: StringResource get() = StringResource(
            "player_sheets_subtitles_color_background",
            "Background",
        )
        val player_sheets_sub_color_red: StringResource get() = StringResource("player_sheets_sub_color_red", "Red")
        val player_sheets_sub_color_green: StringResource get() = StringResource(
            "player_sheets_sub_color_green",
            "Green",
        )
        val player_sheets_sub_color_blue: StringResource get() = StringResource("player_sheets_sub_color_blue", "Blue")
        val player_sheets_sub_color_alpha: StringResource get() = StringResource(
            "player_sheets_sub_color_alpha",
            "Alpha",
        )
        val player_sheets_subtitles_settings_title: StringResource get() = StringResource(
            "player_sheets_subtitles_settings_title",
            "Subtitles settings",
        )
        val player_sheets_sub_typography_title: StringResource get() = StringResource(
            "player_sheets_sub_typography_title",
            "Typography",
        )
        val player_sheets_sub_typography_font: StringResource get() = StringResource(
            "player_sheets_sub_typography_font",
            "Font",
        )
        val player_sheets_sub_typography_font_size: StringResource get() = StringResource(
            "player_sheets_sub_typography_font_size",
            "Font size",
        )
        val player_sheets_sub_typography_border_style: StringResource get() = StringResource(
            "player_sheets_sub_typography_border_style",
            "Border style",
        )
        val player_sheets_sub_typography_border_size: StringResource get() = StringResource(
            "player_sheets_sub_typography_border_size",
            "Border size",
        )
        val player_sheets_subtitles_shadow_offset: StringResource get() = StringResource(
            "player_sheets_subtitles_shadow_offset",
            "Shadow offset",
        )
        val player_sheets_sub_misc_title: StringResource get() = StringResource(
            "player_sheets_sub_misc_title",
            "Miscellaneous",
        )
        val player_sheets_sub_override_ass: StringResource get() = StringResource(
            "player_sheets_sub_override_ass",
            "Override ASS/SSA subtitles",
        )
        val player_sheets_sub_scale: StringResource get() = StringResource("player_sheets_sub_scale", "Scale")
        val player_sheets_sub_position: StringResource get() = StringResource("player_sheets_sub_position", "Position")
        val player_sheets_subtitles_border_style_outline_and_shadow: StringResource get() = StringResource(
            "player_sheets_subtitles_border_style_outline_and_shadow",
            "Outline and shadow",
        )
        val player_sheets_subtitles_border_style_opaque_box: StringResource get() = StringResource(
            "player_sheets_subtitles_border_style_opaque_box",
            "Opaque box",
        )
        val player_sheets_subtitles_border_style_background_box: StringResource get() = StringResource(
            "player_sheets_subtitles_border_style_background_box",
            "Background box",
        )
        val player_sheets_filters_title: StringResource get() = StringResource("player_sheets_filters_title", "Filters")
        val player_sheets_filters_brightness: StringResource get() = StringResource(
            "player_sheets_filters_brightness",
            "Brightness",
        )
        val player_sheets_filters_contrast: StringResource get() = StringResource(
            "player_sheets_filters_contrast",
            "Contrast",
        )
        val player_sheets_filters_gamma: StringResource get() = StringResource("player_sheets_filters_gamma", "Gamma")
        val player_sheets_filters_Saturation: StringResource get() = StringResource(
            "player_sheets_filters_Saturation",
            "Saturation",
        )
        val player_sheets_filters_hue: StringResource get() = StringResource("player_sheets_filters_hue", "Hue")
        val player_sheets_filters_warning: StringResource get() = StringResource(
            "player_sheets_filters_warning",
            "Some filters may not work on your current video driver",
        )
        val player_sheets_add_ext_audio: StringResource get() = StringResource(
            "player_sheets_add_ext_audio",
            "Add external audio tracks",
        )
        val player_hoster_tap_to_load: StringResource get() = StringResource(
            "player_hoster_tap_to_load",
            "Tap to load videos",
        )
        val player_hoster_failed: StringResource get() = StringResource("player_hoster_failed", "Failed to load videos")
        val player_sheets_qualities_title: StringResource get() = StringResource(
            "player_sheets_qualities_title",
            "Qualities",
        )
        val player_hoster_reload: StringResource get() = StringResource("player_hoster_reload", "Reload without cache")
        val player_hoster_priority_info: StringResource get() = StringResource(
            "player_hoster_priority_info",
            "Hosters at the top are tried first. Unchecked hosters are only loaded when tapped in the qualities sheet.",
        )
        val player_hoster_switching: StringResource get() = StringResource(
            "player_hoster_switching",
            "Playback failed, trying %s",
        )
        val player_download_progress: StringResource get() = StringResource("player_download_progress", "Downloading")
        val player_download_waiting: StringResource get() = StringResource(
            "player_download_waiting",
            "Waiting to download",
        )
        val player_download_failed: StringResource get() = StringResource(
            "player_download_failed",
            "Download failed, pick another video to retry",
        )
        val player_download_in_progress: StringResource get() = StringResource(
            "player_download_in_progress",
            "This episode is already being downloaded",
        )
        val player_download_already_done: StringResource get() = StringResource(
            "player_download_already_done",
            "This episode is already downloaded",
        )
        val player_sheets_decoder_formatted: StringResource get() = StringResource(
            "player_sheets_decoder_formatted",
            "%1\$s (%2\$s)",
        )
        val player_sheets_more_title: StringResource get() = StringResource("player_sheets_more_title", "More")
        val player_hwdec_mode: StringResource get() = StringResource("player_hwdec_mode", "Hardware decoding mode")
        val pref_audio_channels: StringResource get() = StringResource("pref_audio_channels", "Audio channels")
        val player_sheets_stats_page_title: StringResource get() = StringResource(
            "player_sheets_stats_page_title",
            "Default statistics page",
        )
        val player_sheets_tracks_off: StringResource get() = StringResource("player_sheets_tracks_off", "Off")
        val player_sheets_stats_page_chip: StringResource get() = StringResource(
            "player_sheets_stats_page_chip",
            "Page %d",
        )
        val player_sheets_custom_buttons_title: StringResource get() = StringResource(
            "player_sheets_custom_buttons_title",
            "Custom buttons",
        )
        val player_seek_n_seconds: StringResource get() = StringResource("player_seek_n_seconds", "%d seconds")
        val player_gesture_seek_indicator: StringResource get() = StringResource(
            "player_gesture_seek_indicator",
            "%1\$c%2\$s\\n[%3\$s]",
        )
        val timer_title: StringResource get() = StringResource("timer_title", "Sleep Timer")
        val timer_remaining: StringResource get() = StringResource("timer_remaining", "%s remaining")
        val timer_picker_enter_timer: StringResource get() = StringResource(
            "timer_picker_enter_timer",
            "Enter duration",
        )
        val timer_picker_pick_time: StringResource get() = StringResource("timer_picker_pick_time", "Pick duration")
        val timer_cancel_timer: StringResource get() = StringResource("timer_cancel_timer", "Cancel current timer")
        val player_sheets_speed_slider_label: StringResource get() = StringResource(
            "player_sheets_speed_slider_label",
            "Speed",
        )
        val player_sheets_speed_make_default: StringResource get() = StringResource(
            "player_sheets_speed_make_default",
            "Make default speed",
        )
        val pref_audio_pitch_correction_title: StringResource get() = StringResource(
            "pref_audio_pitch_correction_title",
            "Enable audio pitch correction",
        )
        val pref_audio_pitch_correction_summary: StringResource get() = StringResource(
            "pref_audio_pitch_correction_summary",
            "Prevents the audio from becoming high-pitched at faster speeds and low-pitched at slower speeds",
        )
        val player_sheets_add_ext_sub: StringResource get() = StringResource(
            "player_sheets_add_ext_sub",
            "Add external subtitles",
        )
        val player_sheets_subtitles_footer_secondary_sid_no_styles: StringResource get() = StringResource(
            "player_sheets_subtitles_footer_secondary_sid_no_styles",
            "Secondary subtitles will have no ASS/SSA Styling.",
        )
        val screenshot_show_subs: StringResource get() = StringResource("screenshot_show_subs", "Include Subtitles")
        val player_sheets_chapters_title: StringResource get() = StringResource(
            "player_sheets_chapters_title",
            "Chapters",
        )
        val pref_general_summary: StringResource get() = StringResource(
            "pref_general_summary",
            "App language, notifications",
        )
        val theme_cloudflare: StringResource get() = StringResource("theme_cloudflare", "Cloudflare")
        val theme_sapphire: StringResource get() = StringResource("theme_sapphire", "Sapphire")
        val theme_doom: StringResource get() = StringResource("theme_doom", "Doom")
        val theme_matrix: StringResource get() = StringResource("theme_matrix", "Matrix")
        val pref_library_rows: StringResource get() = StringResource("pref_library_rows", "List size")
        val pref_preserve_reading_position: StringResource get() = StringResource(
            "pref_preserve_reading_position",
            "Preserve reading position on read chapters",
        )
        val pref_download_slots: StringResource get() = StringResource("pref_download_slots", "Maximum downloads")
        val custom_button_settings: StringResource get() = StringResource("custom_button_settings", "Custom buttons")
        val local_source_badge: StringResource get() = StringResource("local_source_badge", "Local")
        val type: StringResource get() = StringResource("type", "Type")
        val anime_interval_expected_update: StringResource get() = StringResource(
            "anime_interval_expected_update",
            "New episodes predicted to be released in around %1\$s, checking around every %2\$s.",
        )
        val anime_interval_expected_update_null: StringResource get() = StringResource(
            "anime_interval_expected_update_null",
            "This anime is either completed, or there is no predicted release date.",
        )
        val confirm_tracker_update_anime: StringResource get() = StringResource(
            "confirm_tracker_update_anime",
            "Update trackers to episode %d?",
        )
        val trackers_updated_summary_manga: StringResource get() = StringResource(
            "trackers_updated_summary_manga",
            "Trackers updated to chapter %d",
        )
        val trackers_updated_summary_anime: StringResource get() = StringResource(
            "trackers_updated_summary_anime",
            "Trackers updated to episode %d",
        )
        val label_cant_migrate_episode: StringResource get() = StringResource(
            "label_cant_migrate_episode",
            "Unable to migrate episode to season, select season to continue",
        )
        val label_cant_migrate_season: StringResource get() = StringResource(
            "label_cant_migrate_season",
            "Unable to migrate season to episode",
        )
        val label_show_seasons: StringResource get() = StringResource("label_show_seasons", "Show seasons")
        val torrserver_disabled: StringResource get() = StringResource(
            "torrserver_disabled",
            "TorrServer is not running",
        )
        val torrentserver_is_running: StringResource get() = StringResource(
            "torrentserver_is_running",
            "Torrent Server is running",
        )
        val pref_category_torrentserver: StringResource get() = StringResource(
            "pref_category_torrentserver",
            "Torrent Server Preferences",
        )
        val pref_http_server_name: StringResource get() = StringResource("pref_http_server_name", "Http server")
        val http_server_is_running: StringResource get() = StringResource(
            "http_server_is_running",
            "Http server is running",
        )
        val http_server_start_failure: StringResource get() = StringResource(
            "http_server_start_failure",
            "Failed to start http server",
        )
        val upcoming: StringResource get() = StringResource("upcoming", "Upcoming")
        val download_notifier_download_finish: StringResource get() = StringResource(
            "download_notifier_download_finish",
            "Download completed",
        )
        val action_hide: StringResource get() = StringResource("action_hide", "Hide")
        val label_all: StringResource get() = StringResource("label_all", "All")
        val label_category: StringResource get() = StringResource("label_category", "Category")
        val manga_categories: StringResource get() = StringResource("manga_categories", "Manga Categories")
        val general_categories: StringResource get() = StringResource("general_categories", "Categories")
        val anime_categories: StringResource get() = StringResource("anime_categories", "Anime Categories")
        val entries: StringResource get() = StringResource("entries", "Library entries")
        val chapters_episodes: StringResource get() = StringResource("chapters_episodes", "Chapters and episodes")
        val episodes: StringResource get() = StringResource("episodes", "Episodes")
        val backup_settings_warning: StringResource get() = StringResource(
            "backup_settings_warning",
            "Warning: Backing up settings will store your track passwords as well, do not share this backup file!",
        )
        val label_manga_library: StringResource get() = StringResource("label_manga_library", "Manga")
        val label_anime_library: StringResource get() = StringResource("label_anime_library", "Anime")
        val label_anime: StringResource get() = StringResource("label_anime", "Anime")
        val label_manga: StringResource get() = StringResource("label_manga", "Manga")
        val label_recent_anime_updates: StringResource get() = StringResource(
            "label_recent_anime_updates",
            "Anime Updates",
        )
        val label_manga_sources: StringResource get() = StringResource("label_manga_sources", "Manga Sources")
        val label_anime_sources: StringResource get() = StringResource("label_anime_sources", "Anime Sources")
        val label_watched_duration: StringResource get() = StringResource("label_watched_duration", "Watched duration")
        val label_watched_episodes: StringResource get() = StringResource("label_watched_episodes", "Watched")
        val pref_start_screen: StringResource get() = StringResource("pref_start_screen", "Start Screen")
        val pref_library_manga_columns: StringResource get() = StringResource(
            "pref_library_manga_columns",
            "Manga items per row",
        )
        val pref_library_anime_columns: StringResource get() = StringResource(
            "pref_library_anime_columns",
            "Anime items per row",
        )
        val pref_bottom_nav_no_history: StringResource get() = StringResource(
            "pref_bottom_nav_no_history",
            "Move History to the More tab",
        )
        val pref_bottom_nav_no_updates: StringResource get() = StringResource(
            "pref_bottom_nav_no_updates",
            "Move Updates to the More tab",
        )
        val pref_bottom_nav_no_manga: StringResource get() = StringResource(
            "pref_bottom_nav_no_manga",
            "Move Manga to the More tab",
        )
        val pref_bottom_nav_no_browse: StringResource get() = StringResource(
            "pref_bottom_nav_no_browse",
            "Move Browse to the More tab",
        )
        val action_filter_unseen: StringResource get() = StringResource("action_filter_unseen", "Unseen")
        val action_global_manga_search: StringResource get() = StringResource(
            "action_global_manga_search",
            "Global Manga Search",
        )
        val action_global_anime_search: StringResource get() = StringResource(
            "action_global_anime_search",
            "Global Anime Search",
        )
        val action_sort_total_episodes: StringResource get() = StringResource(
            "action_sort_total_episodes",
            "Total episodes",
        )
        val action_sort_last_seen: StringResource get() = StringResource("action_sort_last_seen", "Last seen")
        val action_sort_last_checked: StringResource get() = StringResource("action_sort_last_checked", "Last checked")
        val action_sort_latest_episode: StringResource get() = StringResource(
            "action_sort_latest_episode",
            "Latest episode",
        )
        val action_sort_last_anime_update: StringResource get() = StringResource(
            "action_sort_last_anime_update",
            "Last anime update",
        )
        val action_sort_unseen_count: StringResource get() = StringResource("action_sort_unseen_count", "Unseen count")
        val action_sort_episode_fetch_date: StringResource get() = StringResource(
            "action_sort_episode_fetch_date",
            "Episode fetch date",
        )
        val action_mark_as_seen: StringResource get() = StringResource("action_mark_as_seen", "Mark as watched")
        val action_mark_as_unseen: StringResource get() = StringResource("action_mark_as_unseen", "Mark as unwatched")
        val action_mark_previous_as_seen: StringResource get() = StringResource(
            "action_mark_previous_as_seen",
            "Mark previous as seen",
        )
        val action_play_internally: StringResource get() = StringResource("action_play_internally", "Play internally")
        val action_play_externally: StringResource get() = StringResource("action_play_externally", "Play externally")
        val action_download_unread: StringResource get() = StringResource(
            "action_download_unread",
            "Download unread chapters",
        )
        val action_download_unseen: StringResource get() = StringResource(
            "action_download_unseen",
            "Download unseen episodes",
        )
        val action_bookmark_episode: StringResource get() = StringResource(
            "action_bookmark_episode",
            "Bookmark episode",
        )
        val action_remove_bookmark_episode: StringResource get() = StringResource(
            "action_remove_bookmark_episode",
            "Unbookmark episode",
        )
        val action_edit_anime_categories: StringResource get() = StringResource(
            "action_edit_anime_categories",
            "Edit anime categories",
        )
        val action_edit_manga_categories: StringResource get() = StringResource(
            "action_edit_manga_categories",
            "Edit manga categories",
        )
        val action_view_episodes: StringResource get() = StringResource("action_view_episodes", "View episodes")
        val action_previous_episode: StringResource get() = StringResource(
            "action_previous_episode",
            "Previous episode",
        )
        val action_play: StringResource get() = StringResource("action_play", "Play")
        val action_next_episode: StringResource get() = StringResource("action_next_episode", "Next episode")
        val action_screen_fit: StringResource get() = StringResource("action_screen_fit", "Screen fit mode")
        val action_show_anime: StringResource get() = StringResource("action_show_anime", "Show anime")
        val action_display_download_badge_anime: StringResource get() = StringResource(
            "action_display_download_badge_anime",
            "Downloaded episodes",
        )
        val action_display_show_continue_watching_button: StringResource get() = StringResource(
            "action_display_show_continue_watching_button",
            "Continue watching button",
        )
        val action_display_grid_mode: StringResource get() = StringResource(
            "action_display_grid_mode",
            "Grid display mode",
        )
        val action_display_local_badge_manga: StringResource get() = StringResource(
            "action_display_local_badge_manga",
            "Local manga",
        )
        val action_display_local_badge_anime: StringResource get() = StringResource(
            "action_display_local_badge_anime",
            "Local anime",
        )
        val pref_search_pinned_manga_sources_only: StringResource get() = StringResource(
            "pref_search_pinned_manga_sources_only",
            "Only search pinned manga sources in global search",
        )
        val pref_search_pinned_anime_sources_only: StringResource get() = StringResource(
            "pref_search_pinned_anime_sources_only",
            "Only search pinned anime sources in global search",
        )
        val pref_hide_in_manga_library_items: StringResource get() = StringResource(
            "pref_hide_in_manga_library_items",
            "Hide manga entries already in library",
        )
        val pref_hide_in_anime_library_items: StringResource get() = StringResource(
            "pref_hide_in_anime_library_items",
            "Hide anime entries already in library",
        )
        val action_order_by_episode_number: StringResource get() = StringResource(
            "action_order_by_episode_number",
            "By episode number",
        )
        val action_start_download_externally: StringResource get() = StringResource(
            "action_start_download_externally",
            "Use external downloader",
        )
        val action_start_download_internally: StringResource get() = StringResource(
            "action_start_download_internally",
            "Use internal downloader",
        )
        val pref_bottom_nav_style: StringResource get() = StringResource(
            "pref_bottom_nav_style",
            "Bottom navigation style",
        )
        val pref_default_home_tab_library: StringResource get() = StringResource(
            "pref_default_home_tab_library",
            "Set start screen to Manga Tab",
        )
        val default_manga_category: StringResource get() = StringResource(
            "default_manga_category",
            "Default manga category",
        )
        val default_anime_category: StringResource get() = StringResource(
            "default_anime_category",
            "Default anime category",
        )
        val pref_manga_library_update_categories_details: StringResource get() = StringResource(
            "pref_manga_library_update_categories_details",
            "Manga in excluded categories will not be updated even if they are also in included categories.",
        )
        val pref_anime_library_update_categories_details: StringResource get() = StringResource(
            "pref_anime_library_update_categories_details",
            "Anime in excluded categories will not be updated even if they are also in included categories.",
        )
        val unofficial_extension_message_aniyomi: StringResource get() = StringResource(
            "unofficial_extension_message_aniyomi",
            "This extension is not from the official list.",
        )
        val unofficial_anime_extension_message: StringResource get() = StringResource(
            "unofficial_anime_extension_message",
            "This extension is not from the official list.",
        )
        val episode_download_progress: StringResource get() = StringResource("episode_download_progress", "%1\$d%%")
        val downloading: StringResource get() = StringResource("downloading", "Downloading…")
        val pref_remove_exclude_categories_manga: StringResource get() = StringResource(
            "pref_remove_exclude_categories_manga",
            "Excluded manga categories",
        )
        val pref_remove_exclude_categories_anime: StringResource get() = StringResource(
            "pref_remove_exclude_categories_anime",
            "Excluded anime categories",
        )
        val pref_category_external_downloader: StringResource get() = StringResource(
            "pref_category_external_downloader",
            "External downloader",
        )
        val pref_use_external_downloader: StringResource get() = StringResource(
            "pref_use_external_downloader",
            "Always use external downloader for anime",
        )
        val pref_external_downloader_selection: StringResource get() = StringResource(
            "pref_external_downloader_selection",
            "Downloader app preference",
        )
        val pref_download_new_episodes: StringResource get() = StringResource(
            "pref_download_new_episodes",
            "Download new episodes",
        )
        val pref_download_new_unseen_episodes_only: StringResource get() = StringResource(
            "pref_download_new_unseen_episodes_only",
            "Skip downloading duplicate seen episodes",
        )
        val auto_download_while_watching: StringResource get() = StringResource(
            "auto_download_while_watching",
            "Auto download while watching",
        )
        val download_ahead_info_anime: StringResource get() = StringResource(
            "download_ahead_info_anime",
            "Only works on entries in library and if the current episode plus the next one are already downloaded",
        )
        val pref_track_on_add_library: StringResource get() = StringResource(
            "pref_track_on_add_library",
            "Open track menu on adding to library",
        )
        val pref_show_next_episode_airing_time: StringResource get() = StringResource(
            "pref_show_next_episode_airing_time",
            "Show next episode\\'s airing time",
        )
        val pref_backup_flags_summary: StringResource get() = StringResource(
            "pref_backup_flags_summary",
            "What information to include in the backup file",
        )
        val pref_anime_storage_usage: StringResource get() = StringResource(
            "pref_anime_storage_usage",
            "Anime Storage usage",
        )
        val pref_manga_storage_usage: StringResource get() = StringResource(
            "pref_manga_storage_usage",
            "Manga Storage usage",
        )
        val used_cache_both: StringResource get() = StringResource(
            "used_cache_both",
            "Used by anime: %1\$s, used by manga: %2\$s",
        )
        val pref_clear_manga_database: StringResource get() = StringResource(
            "pref_clear_manga_database",
            "Clear Manga database",
        )
        val pref_clear_anime_database: StringResource get() = StringResource(
            "pref_clear_anime_database",
            "Clear Anime database",
        )
        val pref_clear_manga_database_summary: StringResource get() = StringResource(
            "pref_clear_manga_database_summary",
            "Delete history for manga that are not saved in your library",
        )
        val pref_clear_anime_database_summary: StringResource get() = StringResource(
            "pref_clear_anime_database_summary",
            "Delete history for anime that are not saved in your library",
        )
        val anime_from_library: StringResource get() = StringResource("anime_from_library", "Anime from library")
        val downloaded_episodes: StringResource get() = StringResource("downloaded_episodes", "Downloaded episodes")
        val local_manga_source: StringResource get() = StringResource("local_manga_source", "Local manga source")
        val local_anime_source: StringResource get() = StringResource("local_anime_source", "Local anime source")
        val episode_not_found: StringResource get() = StringResource("episode_not_found", "Episode not found")
        val local_invalid_episode_format: StringResource get() = StringResource(
            "local_invalid_episode_format",
            "Invalid episode format",
        )
        val unknown_studio: StringResource get() = StringResource("unknown_studio", "Unknown studio")
        val delete_confirmation: StringResource get() = StringResource(
            "delete_confirmation",
            "Are you sure you wish to delete \\\"%s\\\"?",
        )
        val delete_downloads_for_anime: StringResource get() = StringResource(
            "delete_downloads_for_anime",
            "Delete downloaded episodes?",
        )
        val snack_add_to_manga_library: StringResource get() = StringResource(
            "snack_add_to_manga_library",
            "Add manga to library?",
        )
        val snack_add_to_anime_library: StringResource get() = StringResource(
            "snack_add_to_anime_library",
            "Add anime to library?",
        )
        val display_mode_episode: StringResource get() = StringResource("display_mode_episode", "Episode %1\$s")
        val display_mode_season: StringResource get() = StringResource("display_mode_season", "Season %1\$s")
        val episode_downloading_progress: StringResource get() = StringResource(
            "episode_downloading_progress",
            "Downloading (%d%%)",
        )
        val download_error: StringResource get() = StringResource("download_error", "Error")
        val download_paused: StringResource get() = StringResource("download_paused", "Paused")
        val show_episode_number: StringResource get() = StringResource("show_episode_number", "Episode number")
        val show_season_number: StringResource get() = StringResource("show_season_number", "Season number")
        val sort_by_episode_number: StringResource get() = StringResource("sort_by_episode_number", "By episode number")
        val sort_by_season_number: StringResource get() = StringResource("sort_by_season_number", "By season number")
        val download_unseen: StringResource get() = StringResource("download_unseen", "Unseen")
        val confirm_delete_episodes: StringResource get() = StringResource(
            "confirm_delete_episodes",
            "Are you sure you want to delete the selected episodes?",
        )
        val also_set_episode_settings_for_library: StringResource get() = StringResource(
            "also_set_episode_settings_for_library",
            "Also apply to all anime in my library",
        )
        val no_episodes_error: StringResource get() = StringResource("no_episodes_error", "No episodes found")
        val no_seasons_error: StringResource get() = StringResource("no_seasons_error", "No seasons found")
        val watching: StringResource get() = StringResource("watching", "Watching")
        val currently_reading: StringResource get() = StringResource("currently_reading", "Currently reading")
        val currently_watching: StringResource get() = StringResource("currently_watching", "Currently watching")
        val plan_to_watch: StringResource get() = StringResource("plan_to_watch", "Plan to watch")
        val not_interesting: StringResource get() = StringResource("not_interesting", "Not interesting")
        val want_to_read: StringResource get() = StringResource("want_to_read", "Want to read")
        val want_to_watch: StringResource get() = StringResource("want_to_watch", "Want to watch")
        val repeating_anime: StringResource get() = StringResource("repeating_anime", "Rewatching")
        val dialog_with_checkbox_remove_description_anime: StringResource get() = StringResource(
            "dialog_with_checkbox_remove_description_anime",
            "This will remove the watch date of this episode. Are you sure?",
        )
        val dialog_with_checkbox_reset_anime: StringResource get() = StringResource(
            "dialog_with_checkbox_reset_anime",
            "Reset all episodes for this anime",
        )
        val share_screenshot_info: StringResource get() = StringResource("share_screenshot_info", "%1\$s: %2\$s, %3\$s")
        val episode_progress: StringResource get() = StringResource("episode_progress", "%1\$s/%2\$s")
        val episode_progress_no_total: StringResource get() = StringResource("episode_progress_no_total", "%1\$s")
        val recent_anime_time: StringResource get() = StringResource("recent_anime_time", "Ep. %1\$s - %2\$s")
        val video_list_empty_error: StringResource get() = StringResource("video_list_empty_error", "No video found")
        val notification_new_episodes: StringResource get() = StringResource(
            "notification_new_episodes",
            "New episodes found",
        )
        val information_no_recent_anime: StringResource get() = StringResource(
            "information_no_recent_anime",
            "Nothing watched recently",
        )
        val episode_settings_updated: StringResource get() = StringResource(
            "episode_settings_updated",
            "Updated default episode settings",
        )
        val season_settings_updated: StringResource get() = StringResource(
            "season_settings_updated",
            "Updated default season settings",
        )
        val download_notifier_download_paused_chapters: StringResource get() = StringResource(
            "download_notifier_download_paused_chapters",
            "Chapter download paused",
        )
        val download_notifier_download_paused_episodes: StringResource get() = StringResource(
            "download_notifier_download_paused_episodes",
            "Episode download paused",
        )
        val channel_new_chapters_episodes: StringResource get() = StringResource(
            "channel_new_chapters_episodes",
            "Chapter/Episode updates",
        )
        val label_storage: StringResource get() = StringResource("label_storage", "Storage")
        val label_history: StringResource get() = StringResource("label_history", "Manga")
        val label_anime_history: StringResource get() = StringResource("label_anime_history", "Anime")
        val label_updates: StringResource get() = StringResource("label_updates", "Manga")
        val label_anime_updates: StringResource get() = StringResource("label_anime_updates", "Anime")
        val action_change_intro_length: StringResource get() = StringResource(
            "action_change_intro_length",
            "Change intro length",
        )
        val notification_episodes_single: StringResource get() = StringResource(
            "notification_episodes_single",
            "Episode %1\$s",
        )
        val notification_episodes_single_and_more: StringResource get() = StringResource(
            "notification_episodes_single_and_more",
            "Episode %1\$s and %2\$d more",
        )
        val notification_episodes_multiple: StringResource get() = StringResource(
            "notification_episodes_multiple",
            "Episodes %1\$s",
        )
        val episode_settings: StringResource get() = StringResource("episode_settings", "Episode settings")
        val season_settings: StringResource get() = StringResource("season_settings", "Season settings")
        val pref_backup_flags: StringResource get() = StringResource("pref_backup_flags", "Backup options")
        val label_manga_extensions: StringResource get() = StringResource("label_manga_extensions", "Manga Extensions")
        val label_anime_extensions: StringResource get() = StringResource("label_anime_extensions", "Anime Extensions")
        val label_migration_manga: StringResource get() = StringResource("label_migration_manga", "Migrate Manga")
        val label_migration_anime: StringResource get() = StringResource("label_migration_anime", "Migrate Anime")
        val settings: StringResource get() = StringResource("settings", "Settings")
        val copied_video_link_to_clipboard: StringResource get() = StringResource(
            "copied_video_link_to_clipboard",
            "Copied video quality link to clipboard",
        )
        val choose_video_quality: StringResource get() = StringResource("choose_video_quality", "Choose video quality:")
        val extension_settings: StringResource get() = StringResource("extension_settings", "Extension settings")
        val theme_cottoncandy: StringResource get() = StringResource("theme_cottoncandy", "Cotton Candy")
        val theme_mocha: StringResource get() = StringResource("theme_mocha", "Mocha")
        val pref_behavior_episode: StringResource get() = StringResource("pref_behavior_episode", "Episode behavior")
        val pref_episode_swipe_end: StringResource get() = StringResource(
            "pref_episode_swipe_end",
            "Episode on swipe to right",
        )
        val pref_episode_swipe_start: StringResource get() = StringResource(
            "pref_episode_swipe_start",
            "Episode on swipe to left",
        )
        val pref_mark_duplicate_seen_episode_seen: StringResource get() = StringResource(
            "pref_mark_duplicate_seen_episode_seen",
            "Mark duplicate seen episode as seen",
        )
        val pref_mark_duplicate_seen_episode_seen_existing: StringResource get() = StringResource(
            "pref_mark_duplicate_seen_episode_seen_existing",
            "After watching an episode",
        )
        val pref_mark_duplicate_seen_episode_seen_new: StringResource get() = StringResource(
            "pref_mark_duplicate_seen_episode_seen_new",
            "After fetching new episode",
        )
        val pref_library_season: StringResource get() = StringResource("pref_library_season", "Season")
        val pref_update_seasons_refresh: StringResource get() = StringResource(
            "pref_update_seasons_refresh",
            "Update seasons with episodes on refresh",
        )
        val pref_update_seasons_update: StringResource get() = StringResource(
            "pref_update_seasons_update",
            "Update seasons with episodes on library update",
        )
        val pref_category_hide_hidden: StringResource get() = StringResource(
            "pref_category_hide_hidden",
            "Hide hidden categories from categories and storage screen",
        )
        val pref_update_anime_release_grace_period: StringResource get() = StringResource(
            "pref_update_anime_release_grace_period",
            "Expected anime release grace period",
        )
        val data_saver_exclude: StringResource get() = StringResource("data_saver_exclude", "Exclude from data saver")
        val data_saver_stop_exclude: StringResource get() = StringResource(
            "data_saver_stop_exclude",
            "Stop excluding from data saver",
        )
        val data_saver: StringResource get() = StringResource("data_saver", "Data Saver")
        val data_saver_summary: StringResource get() = StringResource(
            "data_saver_summary",
            "Compress images before downloading or loading in reader",
        )
        val data_saver_downloader: StringResource get() = StringResource(
            "data_saver_downloader",
            "Use data saver in the downloader",
        )
        val data_saver_ignore_jpeg: StringResource get() = StringResource(
            "data_saver_ignore_jpeg",
            "Ignore Jpeg Images",
        )
        val data_saver_ignore_gif: StringResource get() = StringResource(
            "data_saver_ignore_gif",
            "Ignore Gif Animations",
        )
        val data_saver_image_quality: StringResource get() = StringResource("data_saver_image_quality", "Image Quality")
        val data_saver_image_quality_summary: StringResource get() = StringResource(
            "data_saver_image_quality_summary",
            "Higher values mean that a higher percentage of the image quality is saved, but it also means the file size is larger, 80 percent is a good median between file size and image quality",
        )
        val data_saver_image_format: StringResource get() = StringResource(
            "data_saver_image_format",
            "Compress to Jpeg",
        )
        val data_saver_image_format_summary_on: StringResource get() = StringResource(
            "data_saver_image_format_summary_on",
            "The Jpeg file size is considerably smaller then Webp is(meaning more data is saved), but it makes the images lose more quality as well.\\nCurrently compresses to Jpeg",
        )
        val data_saver_image_format_summary_off: StringResource get() = StringResource(
            "data_saver_image_format_summary_off",
            "The Jpeg file size is considerably smaller then Webp is(meaning more data is saved), but it makes the images lose more quality as well.\\nCurrently compresses to Webp",
        )
        val data_saver_color_bw: StringResource get() = StringResource(
            "data_saver_color_bw",
            "Convert to Black And White",
        )
        val bandwidth_hero: StringResource get() = StringResource(
            "bandwidth_hero",
            "Bandwidth Hero (requires a Bandwidth Hero Proxy server)",
        )
        val wsrv: StringResource get() = StringResource("wsrv", "wsrv.nl")
        val resmush: StringResource get() = StringResource("resmush", "resmush.it")
        val bandwidth_data_saver_server: StringResource get() = StringResource(
            "bandwidth_data_saver_server",
            "Bandwidth Hero Proxy Server",
        )
        val data_saver_server_summary: StringResource get() = StringResource(
            "data_saver_server_summary",
            "Put Bandwidth Hero Proxy server url here",
        )
        val download_slots_info: StringResource get() = StringResource(
            "download_slots_info",
            "Will only download concurrently from self-hosted or unmetered sources",
        )
        val unseen: StringResource get() = StringResource("unseen", "Unseen")
        val label_manga_extension_repos: StringResource get() = StringResource(
            "label_manga_extension_repos",
            "Manga extension repos",
        )
        val label_anime_extension_repos: StringResource get() = StringResource(
            "label_anime_extension_repos",
            "Anime extension repos",
        )
        val onboarding_storage_action_create_folder: StringResource get() = StringResource(
            "onboarding_storage_action_create_folder",
            "Create default Aniyomi folder",
        )
        val download_speed_limit: StringResource get() = StringResource(
            "download_speed_limit",
            "Chapter download speed limit",
        )
        val download_speed_limit_hint: StringResource get() = StringResource(
            "download_speed_limit_hint",
            "Set to 0 to disable the speed limit.",
        )
        val filler: StringResource get() = StringResource("filler", "Filler")
        val action_filter_fillermarked: StringResource get() = StringResource(
            "action_filter_fillermarked",
            "Fillermarked",
        )
        val action_edit_background: StringResource get() = StringResource("action_edit_background", "Edit background")
        val custom_background: StringResource get() = StringResource("custom_background", "Custom background")
        val background_saved: StringResource get() = StringResource("background_saved", "Background saved")
        val error_saving_background: StringResource get() = StringResource(
            "error_saving_background",
            "Error saving background",
        )
        val error_sharing_background: StringResource get() = StringResource(
            "error_sharing_background",
            "Error sharing background",
        )
        val set_as_background: StringResource get() = StringResource("set_as_background", "Set as background")
        val set_as_thumbnail: StringResource get() = StringResource("set_as_thumbnail", "Set as thumbnail")
        val background_updated: StringResource get() = StringResource("background_updated", "Background updated")
        val thumbnail_updated: StringResource get() = StringResource("thumbnail_updated", "Thumbnail updated")
        val notification_background_update_failed: StringResource get() = StringResource(
            "notification_background_update_failed",
            "Failed to update background",
        )
        val action_fillermark_episode: StringResource get() = StringResource(
            "action_fillermark_episode",
            "Fillermark episode",
        )
        val action_remove_fillermark_episode: StringResource get() = StringResource(
            "action_remove_fillermark_episode",
            "Unfillermark episode",
        )
        val pref_download_fillermarked_items: StringResource get() = StringResource(
            "pref_download_fillermarked_items",
            "Allow downloading of fillermarked episodes",
        )
        val show_episode_previews: StringResource get() = StringResource("show_episode_previews", "Episode thumbnails")
        val show_episode_summaries: StringResource get() = StringResource("show_episode_summaries", "Episode summaries")
        val trakt_select_season: StringResource get() = StringResource("trakt_select_season", "Select Trakt season")
        val trakt_season_episodes: StringResource get() = StringResource(
            "trakt_season_episodes",
            "%1\$s (%2\$d episodes)",
        )
        val trakt_all_seasons: StringResource get() = StringResource("trakt_all_seasons", "All Seasons")
    }

    object plurals : ResourceContainer<PluralsResource> {
        val hoster_cache_minutes: PluralsResource get() = PluralsResource("hoster_cache_minutes")
        val hoster_cache_days: PluralsResource get() = PluralsResource("hoster_cache_days")
        val hoster_cache_hours: PluralsResource get() = PluralsResource("hoster_cache_hours")
        val relative_time_hours: PluralsResource get() = PluralsResource("relative_time_hours")
        val relative_time_minutes: PluralsResource get() = PluralsResource("relative_time_minutes")
        val upcoming_relative_time_hours: PluralsResource get() = PluralsResource("upcoming_relative_time_hours")
        val upcoming_relative_time_minutes: PluralsResource get() = PluralsResource("upcoming_relative_time_minutes")
        val missing_items: PluralsResource get() = PluralsResource("missing_items")
        val next_unseen_episodes: PluralsResource get() = PluralsResource("next_unseen_episodes")
        val anime_num_episodes: PluralsResource get() = PluralsResource("anime_num_episodes")
        val anime_num_seasons: PluralsResource get() = PluralsResource("anime_num_seasons")
        val anime_num_entries: PluralsResource get() = PluralsResource("anime_num_entries")
        val download_amount_anime: PluralsResource get() = PluralsResource("download_amount_anime")
        val notification_new_episodes_summary: PluralsResource get() = PluralsResource(
            "notification_new_episodes_summary",
        )
        val notification_episodes_generic: PluralsResource get() = PluralsResource("notification_episodes_generic")
        val seconds: PluralsResource get() = PluralsResource("seconds")
        val notification_episodes_multiple_and_more: PluralsResource get() = PluralsResource(
            "notification_episodes_multiple_and_more",
        )
        val hoster_video_count: PluralsResource get() = PluralsResource("hoster_video_count")
    }
}
