package eu.kanade.tachiyomi.data.preference

import tachiyomi.core.common.preference.PreferenceStore

/**
 * Simple desktop key-value preference store adapter delegating directly to [PreferenceStore].
 */
class SharedPreferencesDataStore(
    private val preferenceStore: PreferenceStore,
) {
    fun getString(key: String, defValue: String? = null): String? =
        preferenceStore.getString(key, defValue.orEmpty()).get().takeIf { it.isNotEmpty() || defValue != null }

    fun putString(key: String, value: String?) {
        val pref = preferenceStore.getString(key, "")
        if (value == null) pref.delete() else pref.set(value)
    }

    fun getBoolean(key: String, defValue: Boolean = false): Boolean =
        preferenceStore.getBoolean(key, defValue).get()

    fun putBoolean(key: String, value: Boolean) {
        preferenceStore.getBoolean(key, value).set(value)
    }

    fun getInt(key: String, defValue: Int = 0): Int =
        preferenceStore.getInt(key, defValue).get()

    fun putInt(key: String, value: Int) {
        preferenceStore.getInt(key, value).set(value)
    }

    fun getLong(key: String, defValue: Long = 0L): Long =
        preferenceStore.getLong(key, defValue).get()

    fun putLong(key: String, value: Long) {
        preferenceStore.getLong(key, value).set(value)
    }

    fun getFloat(key: String, defValue: Float = 0f): Float =
        preferenceStore.getFloat(key, defValue).get()

    fun putFloat(key: String, value: Float) {
        preferenceStore.getFloat(key, value).set(value)
    }

    fun getStringSet(key: String, defValues: Set<String> = emptySet()): Set<String> =
        preferenceStore.getStringSet(key, defValues).get()

    fun putStringSet(key: String, values: Set<String>?) {
        val pref = preferenceStore.getStringSet(key, emptySet())
        if (values == null) pref.delete() else pref.set(values)
    }
}
