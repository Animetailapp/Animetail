package eu.kanade.tachiyomi.ui.player.settings

import tachiyomi.core.common.preference.PreferenceStore

/**
 * Pure JVM audio preferences backed by [PreferenceStore], matching Android's `AudioPreferences`.
 */
class AudioPreferences(private val preferenceStore: PreferenceStore) {
    fun preferredAudioLanguages() = preferenceStore.getString("pref_audio_languages", "")
    fun enablePitchCorrection() = preferenceStore.getBoolean("pref_enable_pitch_correction", true)
    fun volumeBoostCap() = preferenceStore.getInt("pref_volume_boost_cap", 150)
    fun audioChannels() = preferenceStore.getString("pref_audio_channels", "auto-safe")
    fun audioDelayMs() = preferenceStore.getInt("pref_audio_delay_ms", 0)
    fun rememberAudioTrack() = preferenceStore.getBoolean("pref_remember_audio_track", true)
}
