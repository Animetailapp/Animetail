package eu.kanade.tachiyomi.ui.player.settings

import tachiyomi.core.common.preference.PreferenceStore

/**
 * Pure JVM gesture preferences backed by [PreferenceStore], matching Android's `GesturePreferences`.
 */
class GesturePreferences(private val preferenceStore: PreferenceStore) {
    fun gestureVolumeBrightness() = preferenceStore.getBoolean("pref_gesture_volume_brightness", true)
    fun gestureHorizontalSeek() = preferenceStore.getBoolean("pref_gesture_horizontal_seek", true)
    fun doubleTapSeekSeconds() = preferenceStore.getInt("pref_double_tap_seek_seconds", 10)
    fun horizontalSwipeMode() = preferenceStore.getString("pref_horizontal_swipe_mode", "seek")
    fun doubleTapToPause() = preferenceStore.getBoolean("pref_double_tap_to_pause", true)
}
