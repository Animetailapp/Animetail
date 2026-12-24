package android.content

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.concurrent.CopyOnWriteArraySet

interface SharedPreferences {
    fun getAll(): Map<String, *>
    fun getString(key: String, defValue: String?): String?
    fun getStringSet(key: String, defValues: Set<String>?): Set<String>?
    fun getInt(key: String, defValue: Int): Int
    fun getLong(key: String, defValue: Long): Long
    fun getFloat(key: String, defValue: Float): Float
    fun getBoolean(key: String, defValue: Boolean): Boolean
    fun contains(key: String): Boolean
    fun edit(): Editor
    fun registerOnSharedPreferenceChangeListener(listener: OnSharedPreferenceChangeListener)
    fun unregisterOnSharedPreferenceChangeListener(listener: OnSharedPreferenceChangeListener)

    interface Editor {
        fun putString(key: String, value: String?): Editor
        fun putStringSet(key: String, values: Set<String>?): Editor
        fun putInt(key: String, value: Int): Editor
        fun putLong(key: String, value: Long): Editor
        fun putFloat(key: String, value: Float): Editor
        fun putBoolean(key: String, value: Boolean): Editor
        fun remove(key: String): Editor
        fun clear(): Editor
        fun commit(): Boolean
        fun apply()
    }

    fun interface OnSharedPreferenceChangeListener {
        fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences, key: String?)
    }
}

@Serializable
private data class PrefEntry(
    val type: String,
    val value: String? = null,
    val setValues: List<String>? = null,
)

class JsonSharedPreferences(private val file: File) : SharedPreferences {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }
    private val lock = Any()
    private val listeners = CopyOnWriteArraySet<SharedPreferences.OnSharedPreferenceChangeListener>()
    private val data: MutableMap<String, Any?> = linkedMapOf()

    init {
        load()
    }

    private fun load() {
        if (!file.exists()) return
        runCatching {
            val map = json.decodeFromString<Map<String, PrefEntry>>(file.readText(Charsets.UTF_8))
            map.forEach { (k, entry) ->
                data[k] = when (entry.type) {
                    "string" -> entry.value
                    "stringSet" -> entry.setValues?.toSet()
                    "int" -> entry.value?.toIntOrNull() ?: 0
                    "long" -> entry.value?.toLongOrNull() ?: 0L
                    "float" -> entry.value?.toFloatOrNull() ?: 0f
                    "boolean" -> entry.value?.toBooleanStrictOrNull() ?: false
                    else -> entry.value
                }
            }
        }
    }

    private fun save() {
        file.parentFile?.mkdirs()
        val serialized = data.mapValues { (_, v) ->
            when (v) {
                is Set<*> -> PrefEntry("stringSet", setValues = v.filterIsInstance<String>())
                is Int -> PrefEntry("int", value = v.toString())
                is Long -> PrefEntry("long", value = v.toString())
                is Float -> PrefEntry("float", value = v.toString())
                is Boolean -> PrefEntry("boolean", value = v.toString())
                is String -> PrefEntry("string", value = v)
                else -> PrefEntry("string", value = v?.toString())
            }
        }
        val tmp = File(file.parentFile, "${file.name}.tmp")
        tmp.writeText(json.encodeToString(serialized), Charsets.UTF_8)
        if (!tmp.renameTo(file)) {
            file.writeText(json.encodeToString(serialized), Charsets.UTF_8)
            tmp.delete()
        }
    }

    override fun getAll(): Map<String, *> = synchronized(lock) { HashMap(data) }

    override fun getString(key: String, defValue: String?): String? = synchronized(lock) {
        if (data.containsKey(key)) data[key] as? String ?: defValue else defValue
    }

    @Suppress("UNCHECKED_CAST")
    override fun getStringSet(key: String, defValues: Set<String>?): Set<String>? = synchronized(lock) {
        if (data.containsKey(key)) (data[key] as? Set<String>)?.toSet() ?: defValues else defValues
    }

    override fun getInt(key: String, defValue: Int): Int = synchronized(lock) {
        (data[key] as? Number)?.toInt() ?: defValue
    }

    override fun getLong(key: String, defValue: Long): Long = synchronized(lock) {
        (data[key] as? Number)?.toLong() ?: defValue
    }

    override fun getFloat(key: String, defValue: Float): Float = synchronized(lock) {
        (data[key] as? Number)?.toFloat() ?: defValue
    }

    override fun getBoolean(key: String, defValue: Boolean): Boolean = synchronized(lock) {
        (data[key] as? Boolean) ?: defValue
    }

    override fun contains(key: String): Boolean = synchronized(lock) { data.containsKey(key) }

    override fun edit(): SharedPreferences.Editor = EditorImpl()

    override fun registerOnSharedPreferenceChangeListener(
        listener: SharedPreferences.OnSharedPreferenceChangeListener,
    ) {
        listeners.add(listener)
    }

    override fun unregisterOnSharedPreferenceChangeListener(
        listener: SharedPreferences.OnSharedPreferenceChangeListener,
    ) {
        listeners.remove(listener)
    }

    private inner class EditorImpl : SharedPreferences.Editor {
        private val pending = linkedMapOf<String, Any?>()
        private var clearAll = false

        override fun putString(key: String, value: String?): SharedPreferences.Editor = apply { pending[key] = value }
        override fun putStringSet(key: String, values: Set<String>?): SharedPreferences.Editor = apply {
            pending[key] = values?.toSet()
        }
        override fun putInt(key: String, value: Int): SharedPreferences.Editor = apply { pending[key] = value }
        override fun putLong(key: String, value: Long): SharedPreferences.Editor = apply { pending[key] = value }
        override fun putFloat(key: String, value: Float): SharedPreferences.Editor = apply { pending[key] = value }
        override fun putBoolean(key: String, value: Boolean): SharedPreferences.Editor = apply { pending[key] = value }
        override fun remove(key: String): SharedPreferences.Editor = apply { pending[key] = null }
        override fun clear(): SharedPreferences.Editor = apply {
            clearAll = true
            pending.clear()
        }

        override fun commit(): Boolean {
            val changedKeys = mutableListOf<String>()
            synchronized(lock) {
                if (clearAll) {
                    changedKeys.addAll(data.keys)
                    data.clear()
                }
                pending.forEach { (k, v) ->
                    if (v == null) {
                        if (data.remove(k) != null) changedKeys.add(k)
                    } else {
                        data[k] = v
                        changedKeys.add(k)
                    }
                }
                save()
            }
            changedKeys.forEach { key ->
                listeners.forEach { it.onSharedPreferenceChanged(this@JsonSharedPreferences, key) }
            }
            return true
        }

        override fun apply() {
            commit()
        }
    }
}
