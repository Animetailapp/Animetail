package androidx.preference

import android.content.Context
import android.content.SharedPreferences

/**
 * Pure-JVM equivalent of AndroidX `PreferenceManager` backed by desktop `Context.getSharedPreferences`.
 */
object PreferenceManager {
    @JvmStatic
    fun getDefaultSharedPreferences(context: Context): SharedPreferences =
        context.getSharedPreferences("${context.getPackageName()}_preferences", Context.MODE_PRIVATE)
}
