package eu.kanade.tachiyomi.ui.player.settings

import tachiyomi.core.common.preference.PreferenceStore

/**
 * Pure JVM cast subtitle preferences backed by [PreferenceStore], matching Android's `CastSubtitlePreferences`.
 */
class CastSubtitlePreferences(private val preferenceStore: PreferenceStore) {
    fun castSubtitlesEnabled() = preferenceStore.getBoolean("pref_cast_subtitles_enabled", true)
    fun castSubtitleFontSize() = preferenceStore.getInt("pref_cast_subtitle_font_size", 100)
    fun castSubtitleColorHex() = preferenceStore.getString("pref_cast_subtitle_color", "#FFFFFFFF")
    fun castSubtitleBackgroundHex() = preferenceStore.getString("pref_cast_subtitle_bg", "#80000000")
}
