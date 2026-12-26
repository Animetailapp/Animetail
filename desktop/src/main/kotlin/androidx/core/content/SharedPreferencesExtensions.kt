package androidx.core.content

import android.content.SharedPreferences

/**
 * Pure-JVM equivalent of AndroidX core-ktx `SharedPreferences.edit`.
 */
inline fun SharedPreferences.edit(
    commit: Boolean = false,
    action: SharedPreferences.Editor.() -> Unit,
) {
    val editor = edit()
    action(editor)
    if (commit) {
        editor.commit()
    } else {
        editor.apply()
    }
}
