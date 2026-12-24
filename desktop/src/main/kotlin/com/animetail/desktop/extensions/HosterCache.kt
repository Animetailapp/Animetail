package com.animetail.desktop.extensions

import eu.kanade.tachiyomi.animesource.model.ChapterType
import eu.kanade.tachiyomi.animesource.model.TimeStamp
import eu.kanade.tachiyomi.animesource.model.Track
import eu.kanade.tachiyomi.animesource.model.Video
import okhttp3.Headers
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Disk-backed JSON link cache under `<rootDir>/cache/hosters/source_<id>.json`.
 * Mirrors Android's hoster video link caching with per-source TTL eviction.
 */
class HosterCache(private val cacheDir: File) {

    private val lock = Any()

    fun get(
        sourceId: Long,
        episodeUrl: String,
        ttlHours: Int,
        nowMs: Long = System.currentTimeMillis(),
    ): List<Video>? {
        if (ttlHours <= 0 || episodeUrl.isBlank()) return null
        val ttlMs = ttlHours.toLong() * 3_600_000L
        synchronized(lock) {
            val file = sourceFile(sourceId)
            if (!file.exists() || !file.isFile) return null
            val root = readJsonObject(file) ?: return null
            val entriesObj = root.optJSONObject("entries") ?: return null

            // Evict expired entries lazily
            val expiredKeys = mutableListOf<String>()
            val keys = entriesObj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val item = entriesObj.optJSONObject(key) ?: continue
                val cachedAt = item.optLong("cachedAt", 0L)
                if (cachedAt <= 0L || nowMs - cachedAt > ttlMs) {
                    expiredKeys.add(key)
                }
            }
            if (expiredKeys.isNotEmpty()) {
                expiredKeys.forEach { entriesObj.remove(it) }
                if (entriesObj.length() == 0) {
                    file.delete()
                } else {
                    writeJsonObject(file, root)
                }
            }

            val entryObj = entriesObj.optJSONObject(episodeUrl) ?: return null
            val cachedAt = entryObj.optLong("cachedAt", 0L)
            if (cachedAt <= 0L || nowMs - cachedAt > ttlMs) return null
            val arr = entryObj.optJSONArray("videos") ?: return null
            val videos = (0 until arr.length()).mapNotNull { idx ->
                arr.optJSONObject(idx)?.let(::deserializeVideo)
            }
            return videos.takeIf { it.isNotEmpty() }
        }
    }

    fun put(
        sourceId: Long,
        episodeUrl: String,
        videos: List<Video>,
        nowMs: Long = System.currentTimeMillis(),
    ) {
        if (episodeUrl.isBlank() || videos.isEmpty()) return
        synchronized(lock) {
            cacheDir.mkdirs()
            val file = sourceFile(sourceId)
            val root = if (file.exists()) readJsonObject(file) ?: JSONObject() else JSONObject()
            val entriesObj = root.optJSONObject("entries") ?: JSONObject().also { root.put("entries", it) }

            val videosArr = JSONArray()
            videos.forEach { videosArr.put(serializeVideo(it)) }

            val entryObj = JSONObject()
                .put("cachedAt", nowMs)
                .put("videos", videosArr)
            entriesObj.put(episodeUrl, entryObj)
            writeJsonObject(file, root)
        }
    }

    fun sizeBytes(sourceId: Long): Long = synchronized(lock) {
        val file = sourceFile(sourceId)
        if (file.exists() && file.isFile) file.length() else 0L
    }

    fun totalSizeBytes(): Long = synchronized(lock) {
        if (!cacheDir.exists() || !cacheDir.isDirectory) return@synchronized 0L
        cacheDir.listFiles { f -> f.isFile && f.name.startsWith("source_") && f.name.endsWith(".json") }
            ?.sumOf { it.length() }
            ?: 0L
    }

    fun clearSource(sourceId: Long) {
        synchronized(lock) {
            sourceFile(sourceId).delete()
        }
    }

    fun clearAll() {
        synchronized(lock) {
            if (!cacheDir.exists() || !cacheDir.isDirectory) return@synchronized
            cacheDir.listFiles { f -> f.isFile && f.name.startsWith("source_") && f.name.endsWith(".json") }
                ?.forEach { it.delete() }
        }
    }

    private fun sourceFile(sourceId: Long): File = File(cacheDir, "source_$sourceId.json")

    private fun readJsonObject(file: File): JSONObject? = runCatching {
        JSONObject(file.readText(Charsets.UTF_8))
    }.getOrNull()

    private fun writeJsonObject(file: File, obj: JSONObject) {
        runCatching {
            file.parentFile?.mkdirs()
            file.writeText(obj.toString(), Charsets.UTF_8)
        }
    }

    private fun serializeVideo(video: Video): JSONObject {
        val obj = JSONObject()
            .put("videoUrl", video.videoUrl)
            .put("videoTitle", video.videoTitle)
            .put("preferred", video.preferred)
            .put("internalData", video.internalData)
            .put("initialized", video.initialized)
        video.resolution?.let { obj.put("resolution", it) }
        video.bitrate?.let { obj.put("bitrate", it) }

        video.headers?.let { headers ->
            val headersArr = JSONArray()
            for (i in 0 until headers.size) {
                headersArr.put(JSONObject().put("k", headers.name(i)).put("v", headers.value(i)))
            }
            obj.put("headers", headersArr)
        }

        if (video.subtitleTracks.isNotEmpty()) {
            val arr = JSONArray()
            video.subtitleTracks.forEach { t ->
                arr.put(JSONObject().put("url", t.url).put("lang", t.lang))
            }
            obj.put("subtitleTracks", arr)
        }
        if (video.audioTracks.isNotEmpty()) {
            val arr = JSONArray()
            video.audioTracks.forEach { t ->
                arr.put(JSONObject().put("url", t.url).put("lang", t.lang))
            }
            obj.put("audioTracks", arr)
        }
        if (video.timestamps.isNotEmpty()) {
            val arr = JSONArray()
            video.timestamps.forEach { ts ->
                arr.put(
                    JSONObject()
                        .put("start", ts.start)
                        .put("end", ts.end)
                        .put("name", ts.name)
                        .put("type", ts.type.name),
                )
            }
            obj.put("timestamps", arr)
        }
        if (video.mpvArgs.isNotEmpty()) {
            val arr = JSONArray()
            video.mpvArgs.forEach { (k, v) ->
                arr.put(JSONObject().put("k", k).put("v", v))
            }
            obj.put("mpvArgs", arr)
        }
        return obj
    }

    private fun deserializeVideo(obj: JSONObject): Video? {
        val videoUrl = obj.optString("videoUrl", "")
        if (videoUrl.isBlank()) return null

        val headers = obj.optJSONArray("headers")?.let { arr ->
            val builder = Headers.Builder()
            for (i in 0 until arr.length()) {
                val h = arr.optJSONObject(i) ?: continue
                val k = h.optString("k", "")
                val v = h.optString("v", "")
                if (k.isNotBlank()) runCatching { builder.add(k, v) }
            }
            builder.build()
        }

        val subs = obj.optJSONArray("subtitleTracks")?.let { arr ->
            (0 until arr.length()).mapNotNull { i ->
                val t = arr.optJSONObject(i) ?: return@mapNotNull null
                val url = t.optString("url", "")
                if (url.isBlank()) null else Track(url = url, lang = t.optString("lang", ""))
            }
        }.orEmpty()

        val audios = obj.optJSONArray("audioTracks")?.let { arr ->
            (0 until arr.length()).mapNotNull { i ->
                val t = arr.optJSONObject(i) ?: return@mapNotNull null
                val url = t.optString("url", "")
                if (url.isBlank()) null else Track(url = url, lang = t.optString("lang", ""))
            }
        }.orEmpty()

        val timestamps = obj.optJSONArray("timestamps")?.let { arr ->
            (0 until arr.length()).mapNotNull { i ->
                val ts = arr.optJSONObject(i) ?: return@mapNotNull null
                val typeName = ts.optString("type", ChapterType.Other.name)
                val type = ChapterType.entries.firstOrNull { it.name == typeName } ?: ChapterType.Other
                TimeStamp(
                    start = ts.optDouble("start", 0.0),
                    end = ts.optDouble("end", 0.0),
                    name = ts.optString("name", ""),
                    type = type,
                )
            }
        }.orEmpty()

        val mpvArgs = obj.optJSONArray("mpvArgs")?.let { arr ->
            (0 until arr.length()).mapNotNull { i ->
                val p = arr.optJSONObject(i) ?: return@mapNotNull null
                val k = p.optString("k", "")
                if (k.isBlank()) null else k to p.optString("v", "")
            }
        }.orEmpty()

        return Video(
            videoUrl = videoUrl,
            videoTitle = obj.optString("videoTitle", ""),
            resolution = if (obj.has("resolution") && !obj.isNull("resolution")) obj.optInt("resolution") else null,
            bitrate = if (obj.has("bitrate") && !obj.isNull("bitrate")) obj.optInt("bitrate") else null,
            headers = headers,
            preferred = obj.optBoolean("preferred", false),
            subtitleTracks = subs,
            audioTracks = audios,
            timestamps = timestamps,
            mpvArgs = mpvArgs,
            internalData = obj.optString("internalData", ""),
            initialized = obj.optBoolean("initialized", false),
        )
    }
}
