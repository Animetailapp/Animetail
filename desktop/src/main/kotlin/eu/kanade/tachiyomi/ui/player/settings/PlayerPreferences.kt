package eu.kanade.tachiyomi.ui.player.settings

import tachiyomi.core.common.preference.PreferenceStore

/**
 * Pure JVM player preferences backed by [PreferenceStore], matching Android's `PlayerPreferences`.
 */
class PlayerPreferences(private val preferenceStore: PreferenceStore) {
    fun progressPreference() = preferenceStore.getFloat("pref_progress_preference", 0.85f)
    fun autoplayEnabled() = preferenceStore.getBoolean("pref_autoplay_enabled", true)
    fun rememberPlayerBrightness() = preferenceStore.getBoolean("pref_remember_brightness", false)
    fun rememberPlayerVolume() = preferenceStore.getBoolean("pref_remember_volume", true)
    fun playerVolumeValue() = preferenceStore.getInt("pref_player_volume_value", 100)
    fun playerBrightnessValue() = preferenceStore.getInt("pref_player_brightness_value", 100)
    fun playerSpeed() = preferenceStore.getFloat("pref_player_speed", 1.0f)
    fun defaultPlayerOrientationType() = preferenceStore.getString("pref_player_orientation", "FREE")
    fun aspectState() = preferenceStore.getString("pref_aspect_state", "FIT")
    fun skipIntroLength() = preferenceStore.getInt("pref_skip_intro_length", 85)
    fun castPlaybackSpeed() = preferenceStore.getFloat("pref_cast_playback_speed", 1.0f)
    fun castRememberSpeed() = preferenceStore.getBoolean("pref_cast_remember_speed", false)
    fun castRetryOtherServer() = preferenceStore.getBoolean("pref_cast_retry_other_server", true)
}
