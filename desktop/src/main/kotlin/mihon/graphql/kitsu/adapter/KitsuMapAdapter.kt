package mihon.graphql.kitsu.adapter

import org.json.JSONArray
import org.json.JSONObject

/**
 * Pure-JVM JSON map adapter replacing Apollo's `KitsuMapAdapter` on desktop without requiring
 * the Apollo GraphQL runtime artifact.
 */
object KitsuMapAdapter {
    fun fromJson(rawJson: String): Map<String, Any?> {
        val obj = runCatching { JSONObject(rawJson) }.getOrNull() ?: return emptyMap()
        return obj.toMap()
    }

    fun toJson(value: Map<String, Any?>): String = JSONObject(value).toString()

    private fun JSONObject.toMap(): Map<String, Any?> = buildMap {
        keys().forEach { key ->
            put(key, opt(key).toPlainValue())
        }
    }

    private fun JSONArray.toList(): List<Any?> = buildList {
        for (i in 0 until length()) {
            add(opt(i).toPlainValue())
        }
    }

    private fun Any?.toPlainValue(): Any? = when (this) {
        null, JSONObject.NULL -> null
        is JSONObject -> toMap()
        is JSONArray -> toList()
        else -> this
    }
}
