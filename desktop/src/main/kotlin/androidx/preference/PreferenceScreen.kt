package androidx.preference

import android.content.Context
import android.content.SharedPreferences

open class Preference(open val context: Context) {
    var key: String = ""
    var title: CharSequence? = null
    var summary: CharSequence? = null
    var isEnabled: Boolean = true
    var isVisible: Boolean = true
    var dialogTitle: CharSequence? = null
    var dialogMessage: CharSequence? = null
    var order: Int = 0
    private var defaultValue: Any? = null
    var onPreferenceChangeListener: OnPreferenceChangeListener? = null
    var onPreferenceClickListener: OnPreferenceClickListener? = null
    var sharedPreferences: SharedPreferences? = null

    fun setDefaultValue(defaultValue: Any?) {
        this.defaultValue = defaultValue
        val k = key
        val prefs = sharedPreferences ?: return
        if (k.isEmpty() || prefs.contains(k)) return
        val editor = prefs.edit()
        when (defaultValue) {
            is String -> editor.putString(k, defaultValue)
            is Boolean -> editor.putBoolean(k, defaultValue)
            is Int -> editor.putInt(k, defaultValue)
            is Long -> editor.putLong(k, defaultValue)
            is Float -> editor.putFloat(k, defaultValue)
            is Set<*> -> editor.putStringSet(k, defaultValue.filterIsInstance<String>().toSet())
        }
        editor.apply()
    }

    fun getDefaultValue(): Any? = defaultValue

    fun interface OnPreferenceChangeListener {
        fun onPreferenceChange(preference: Preference, newValue: Any?): Boolean
    }

    fun interface OnPreferenceClickListener {
        fun onPreferenceClick(preference: Preference): Boolean
    }
}

open class DialogPreference(context: Context) : Preference(context)

open class EditTextPreference(context: Context) : DialogPreference(context) {
    var text: String? = null
    fun setOnBindEditTextListener(listener: Any?) = Unit
}

open class ListPreference(context: Context) : DialogPreference(context) {
    var entries: Array<out CharSequence> = emptyArray()
    var entryValues: Array<out CharSequence> = emptyArray()
    var value: String? = null

    fun findIndexOfValue(value: String?): Int {
        if (value == null) return -1
        return entryValues.indexOfFirst { it.toString() == value }
    }

    fun getEntry(): CharSequence? {
        val index = findIndexOfValue(value)
        return if (index >= 0 && index < entries.size) entries[index] else null
    }

    fun setValueIndex(index: Int) {
        if (index >= 0 && index < entryValues.size) {
            value = entryValues[index].toString()
        }
    }
}

open class MultiSelectListPreference(context: Context) : DialogPreference(context) {
    var entries: Array<out CharSequence> = emptyArray()
    var entryValues: Array<out CharSequence> = emptyArray()
    var values: Set<String> = emptySet()
}

open class TwoStatePreference(context: Context) : Preference(context) {
    var isChecked: Boolean = false
    var summaryOn: CharSequence? = null
    var summaryOff: CharSequence? = null
}

open class SwitchPreferenceCompat(context: Context) : TwoStatePreference(context)

open class CheckBoxPreference(context: Context) : TwoStatePreference(context)

open class PreferenceGroup(override val context: Context) : Preference(context) {
    val preferences: MutableList<Preference> = mutableListOf()

    val preferenceCount: Int
        get() = preferences.size

    fun getPreference(index: Int): Preference = preferences[index]

    open fun addPreference(preference: Preference): Boolean {
        preference.sharedPreferences = sharedPreferences
        return preferences.add(preference)
    }

    open fun removePreference(preference: Preference): Boolean = preferences.remove(preference)

    fun findPreference(key: CharSequence): Preference? {
        val target = key.toString()
        for (pref in preferences) {
            if (pref.key == target) return pref
            if (pref is PreferenceGroup) {
                val nested = pref.findPreference(target)
                if (nested != null) return nested
            }
        }
        return null
    }
}

open class PreferenceCategory(context: Context) : PreferenceGroup(context)

open class PreferenceScreen(context: Context) : PreferenceGroup(context)
