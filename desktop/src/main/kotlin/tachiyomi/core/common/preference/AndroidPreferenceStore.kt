package tachiyomi.core.common.preference

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Disk/JSON-backed pure-JVM implementation of [PreferenceStore].
 */
class AndroidPreferenceStore(
    private val file: File,
) : PreferenceStore {

    constructor(context: Context, fileName: String = "animetail_prefs") : this(
        File(context.getFilesDir(), if (fileName.endsWith(".json")) fileName else "$fileName.json"),
    )

    private val lock = Any()
    private val data: JSONObject = loadFromDisk()
    private val version = MutableStateFlow(0L)

    internal fun versionFlow(): StateFlow<Long> = version.asStateFlow()

    internal fun contains(key: String): Boolean = synchronized(lock) { data.has(key) }

    internal fun remove(key: String) {
        synchronized(lock) {
            if (data.has(key)) {
                data.remove(key)
                persistLocked()
                version.value = version.value + 1L
            }
        }
    }

    override fun getString(key: String, defaultValue: String): Preference<String> =
        AndroidPreference(
            store = this,
            key = key,
            defaultValue = defaultValue,
            reader = { k, d -> synchronized(lock) { if (data.has(k)) data.optString(k, d) else d } },
            writer = { k, v -> putValue(k, v) },
        )

    override fun getLong(key: String, defaultValue: Long): Preference<Long> =
        AndroidPreference(
            store = this,
            key = key,
            defaultValue = defaultValue,
            reader = { k, d -> synchronized(lock) { if (data.has(k)) data.optLong(k, d) else d } },
            writer = { k, v -> putValue(k, v) },
        )

    override fun getInt(key: String, defaultValue: Int): Preference<Int> =
        AndroidPreference(
            store = this,
            key = key,
            defaultValue = defaultValue,
            reader = { k, d -> synchronized(lock) { if (data.has(k)) data.optInt(k, d) else d } },
            writer = { k, v -> putValue(k, v) },
        )

    override fun getFloat(key: String, defaultValue: Float): Preference<Float> =
        AndroidPreference(
            store = this,
            key = key,
            defaultValue = defaultValue,
            reader = { k, d ->
                synchronized(lock) { if (data.has(k)) data.optDouble(k, d.toDouble()).toFloat() else d }
            },
            writer = { k, v -> putValue(k, v.toDouble()) },
        )

    override fun getBoolean(key: String, defaultValue: Boolean): Preference<Boolean> =
        AndroidPreference(
            store = this,
            key = key,
            defaultValue = defaultValue,
            reader = { k, d -> synchronized(lock) { if (data.has(k)) data.optBoolean(k, d) else d } },
            writer = { k, v -> putValue(k, v) },
        )

    override fun getStringSet(key: String, defaultValue: Set<String>): Preference<Set<String>> =
        AndroidPreference(
            store = this,
            key = key,
            defaultValue = defaultValue,
            reader = { k, d ->
                synchronized(lock) {
                    if (!data.has(k)) return@synchronized d
                    val arr = data.optJSONArray(k) ?: return@synchronized d
                    buildSet {
                        for (i in 0 until arr.length()) {
                            add(arr.optString(i))
                        }
                    }
                }
            },
            writer = { k, v -> putValue(k, JSONArray(v.toList())) },
        )

    override fun <T> getObject(
        key: String,
        defaultValue: T,
        serializer: (T) -> String,
        deserializer: (String) -> T,
    ): Preference<T> = AndroidPreference(
        store = this,
        key = key,
        defaultValue = defaultValue,
        reader = { k, d ->
            synchronized(lock) {
                if (!data.has(k)) return@synchronized d
                runCatching { deserializer(data.getString(k)) }.getOrDefault(d)
            }
        },
        writer = { k, v -> putValue(k, serializer(v)) },
    )

    override fun <T> getObjectFromInt(
        key: String,
        defaultValue: T,
        serializer: (T) -> Int,
        deserializer: (Int) -> T,
    ): Preference<T> = AndroidPreference(
        store = this,
        key = key,
        defaultValue = defaultValue,
        reader = { k, d ->
            synchronized(lock) {
                if (!data.has(k)) return@synchronized d
                runCatching { deserializer(data.getInt(k)) }.getOrDefault(d)
            }
        },
        writer = { k, v -> putValue(k, serializer(v)) },
    )

    override fun <T> getObjectSetFromStringSet(
        key: String,
        defaultValue: Set<T>,
        serializer: (T) -> String,
        deserializer: (String) -> T?,
    ): Preference<Set<T>> = AndroidPreference(
        store = this,
        key = key,
        defaultValue = defaultValue,
        reader = { k, d ->
            synchronized(lock) {
                if (!data.has(k)) return@synchronized d
                val arr = data.optJSONArray(k) ?: return@synchronized d
                buildSet {
                    for (i in 0 until arr.length()) {
                        deserializer(arr.optString(i))?.let(::add)
                    }
                }
            }
        },
        writer = { k, v -> putValue(k, JSONArray(v.map(serializer))) },
    )

    override fun getAll(): Map<String, *> = synchronized(lock) {
        buildMap {
            val keys = data.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                put(k, data.opt(k))
            }
        }
    }

    private fun putValue(key: String, value: Any) {
        synchronized(lock) {
            data.put(key, value)
            persistLocked()
            version.value = version.value + 1L
        }
    }

    private fun loadFromDisk(): JSONObject {
        if (!file.isFile) return JSONObject()
        return runCatching { JSONObject(file.readText(Charsets.UTF_8)) }.getOrElse { JSONObject() }
    }

    private fun persistLocked() {
        runCatching {
            file.parentFile?.mkdirs()
            val tmp = File(file.parentFile, "${file.name}.tmp")
            tmp.writeText(data.toString(2), Charsets.UTF_8)
            if (!tmp.renameTo(file)) {
                file.writeText(data.toString(2), Charsets.UTF_8)
                tmp.delete()
            }
        }
    }
}
