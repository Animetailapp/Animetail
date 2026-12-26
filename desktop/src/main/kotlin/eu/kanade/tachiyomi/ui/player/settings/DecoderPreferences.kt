package eu.kanade.tachiyomi.ui.player.settings

import tachiyomi.core.common.preference.PreferenceStore

/**
 * Pure JVM decoder & video filter preferences backed by [PreferenceStore], matching Android's `DecoderPreferences`.
 */
class DecoderPreferences(private val preferenceStore: PreferenceStore) {
    fun hwDec() = preferenceStore.getString("pref_hwdec", "auto-safe")
    fun debanding() = preferenceStore.getString("pref_debanding", "none")
    fun deinterlace() = preferenceStore.getBoolean("pref_deinterlace", false)
    fun interpolation() = preferenceStore.getBoolean("pref_interpolation", false)
    fun brightnessFilter() = preferenceStore.getInt("pref_filter_brightness", 0)
    fun contrastFilter() = preferenceStore.getInt("pref_filter_contrast", 0)
    fun saturationFilter() = preferenceStore.getInt("pref_filter_saturation", 0)
    fun gammaFilter() = preferenceStore.getInt("pref_filter_gamma", 0)
    fun hueFilter() = preferenceStore.getInt("pref_filter_hue", 0)
}
