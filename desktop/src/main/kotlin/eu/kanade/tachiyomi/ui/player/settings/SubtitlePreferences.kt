package eu.kanade.tachiyomi.ui.player.settings

import tachiyomi.core.common.preference.PreferenceStore

/**
 * Pure JVM subtitle preferences backed by [PreferenceStore], matching Android's `SubtitlePreferences`.
 */
class SubtitlePreferences(private val preferenceStore: PreferenceStore) {
    fun preferredSubLanguages() = preferenceStore.getString("pref_sub_languages", "")
    fun subtitleWhitelist() = preferenceStore.getString("pref_sub_whitelist", "")
    fun subtitleBlacklist() = preferenceStore.getString("pref_sub_blacklist", "")
    fun subtitleFont() = preferenceStore.getString("pref_sub_font", "")
    fun subtitleFontSize() = preferenceStore.getInt("pref_sub_font_size", 55)
    fun subtitleFontScale() = preferenceStore.getFloat("pref_sub_scale", 1.0f)
    fun boldSubtitles() = preferenceStore.getBoolean("pref_sub_bold", false)
    fun italicSubtitles() = preferenceStore.getBoolean("pref_sub_italic", false)
    fun subtitleBorderSize() = preferenceStore.getInt("pref_sub_border_size", 3)
    fun shadowOffsetSubtitles() = preferenceStore.getInt("pref_sub_shadow_offset", 0)
    fun subtitlePos() = preferenceStore.getInt("pref_sub_pos", 100)
    fun textColorSubtitles() = preferenceStore.getInt("pref_sub_text_color", 0xFFFFFFFF.toInt())
    fun borderColorSubtitles() = preferenceStore.getInt("pref_sub_border_color", 0xFF000000.toInt())
    fun backgroundColorSubtitles() = preferenceStore.getInt("pref_sub_bg_color", 0x00000000)
    fun overrideSubsASS() = preferenceStore.getString("pref_sub_ass_override", "no")
    fun rememberSubTrack() = preferenceStore.getBoolean("pref_remember_sub_track", true)
}
