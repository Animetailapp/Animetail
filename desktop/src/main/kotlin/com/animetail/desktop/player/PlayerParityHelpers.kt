package com.animetail.desktop.player

import eu.kanade.tachiyomi.animesource.model.ChapterType
import eu.kanade.tachiyomi.animesource.model.TimeStamp
import eu.kanade.tachiyomi.animesource.model.Video
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * 1:1 desktop port of Android's `PlaybackEarlyEndDetector`.
 * Distinguishes a video that genuinely ended from a truncated/broken stream where mpv jumps to
 * the final frame on EOF (preventing bogus progress saves, seen marks, or auto-advance).
 */
class PlaybackEarlyEndDetector(
    private val maxJumpSeconds: Float = 30f,
    private val endMarginSeconds: Float = 60f,
) {
    private var lastPosition: Float? = null
    private var seekRequested = false
    private var jumpedToEnd = false

    @Synchronized
    fun start() {
        lastPosition = null
        seekRequested = false
        jumpedToEnd = false
    }

    @Synchronized
    fun onStartPosition(position: Float) {
        lastPosition = position
    }

    @Synchronized
    fun onSeekRequested() {
        seekRequested = true
        jumpedToEnd = false
    }

    @Synchronized
    fun onPlaybackRestart(position: Float, duration: Float) {
        if (!isUnaskedJumpToEnd(position, duration)) {
            seekRequested = false
            lastPosition = position
        }
    }

    /** Returns false if [position] looks like an unrequested jump to the end of the file. */
    @Synchronized
    fun onPosition(position: Float, duration: Float): Boolean {
        if (isUnaskedJumpToEnd(position, duration)) return false
        if (lastPosition != null) lastPosition = position
        return true
    }

    private fun isUnaskedJumpToEnd(position: Float, duration: Float): Boolean {
        if (jumpedToEnd) return true
        val last = lastPosition ?: return false
        if (seekRequested || position - last <= maxJumpSeconds) return false
        jumpedToEnd = duration > 0f && position >= duration - 1f
        return jumpedToEnd
    }

    @Synchronized
    fun endedEarly(duration: Float): Boolean {
        if (jumpedToEnd) return true
        val last = lastPosition ?: return false
        return duration > 0f && duration - last > endMarginSeconds
    }
}

/**
 * 1:1 desktop port of Android's `Av1Detection`.
 * Recognizes AV1 video in HLS playlists and fMP4 initialization segments so cast devices
 * that can't decode AV1 can skip those streams when `castSkipAv1Videos` is enabled.
 */
object Av1Detection {
    private val CODECS = Regex("""CODECS="([^"]*)"""")
    private val MAP_URI = Regex("""#EXT-X-MAP:.*URI="([^"]+)"""")
    private val AV1_SAMPLE_ENTRY = "av01".toByteArray(Charsets.US_ASCII)

    fun declaredInPlaylist(playlist: String): Boolean {
        val codecs = CODECS.findAll(playlist).map { it.groupValues[1] }.toList()
        return codecs.isNotEmpty() && codecs.all { list -> list.split(',').any { it.trim().startsWith("av01") } }
    }

    fun initSegmentUrl(playlist: String, baseUrl: HttpUrl): HttpUrl? =
        MAP_URI.find(playlist)?.groupValues?.get(1)?.let(baseUrl::resolve)

    fun isAv1InitSegment(bytes: ByteArray): Boolean {
        val last = bytes.size - AV1_SAMPLE_ENTRY.size
        return (0..last).any { start -> AV1_SAMPLE_ENTRY.indices.all { bytes[start + it] == AV1_SAMPLE_ENTRY[it] } }
    }

    fun isLikelyAv1Video(video: Video): Boolean {
        val label = video.videoTitle.lowercase(Locale.ROOT)
        val url = video.videoUrl.lowercase(Locale.ROOT)
        return Regex("""\bav1\b|\bav01\b""").containsMatchIn(label) ||
            Regex("""[._-]av1[._-]|[._-]av01[._-]""").containsMatchIn(url)
    }

    /**
     * Probes an HLS stream live for AV1 codecs: checks master playlist `CODECS=` declarations
     * and, if present, fetches the first 4 KB of the `#EXT-X-MAP` fMP4 initialization segment.
     * Falls back safely to [isLikelyAv1Video] if probing fails or the URL is not HLS.
     */
    fun probeIsAv1(
        video: Video,
        client: OkHttpClient = defaultProbeClient,
    ): Boolean {
        if (isLikelyAv1Video(video)) return true
        val url = video.videoUrl
        val isHls = url.substringBefore('?').endsWith(".m3u8", ignoreCase = true)
        if (!isHls || (!url.startsWith("http://", true) && !url.startsWith("https://", true))) {
            return false
        }
        val baseUrl = url.toHttpUrlOrNull() ?: return false
        return runCatching {
            val reqBuilder = Request.Builder().url(baseUrl).get()
            video.headers?.let { h ->
                for (i in 0 until h.size) reqBuilder.header(h.name(i), h.value(i))
            }
            val playlist = client.newCall(reqBuilder.build()).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching false
                resp.body.string().take(128 * 1024)
            }
            if (declaredInPlaylist(playlist)) return@runCatching true
            val initUrl = initSegmentUrl(playlist, baseUrl) ?: return@runCatching false
            val initReq = Request.Builder().url(initUrl).header("Range", "bytes=0-4095").get()
            video.headers?.let { h ->
                for (i in 0 until h.size) initReq.header(h.name(i), h.value(i))
            }
            val bytes = client.newCall(initReq.build()).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching false
                resp.body.bytes().let { if (it.size > 4096) it.copyOf(4096) else it }
            }
            isAv1InitSegment(bytes)
        }.getOrDefault(false)
    }

    private val defaultProbeClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(4, TimeUnit.SECONDS)
            .readTimeout(4, TimeUnit.SECONDS)
            .callTimeout(5, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }
}

/**
 * 1:1 desktop port of Android's `DlnaAutoAdvance`.
 */
object DlnaAutoAdvance {
    const val PREPARE_SECONDS = 30.0
    const val ENDED_TOLERANCE_SECONDS = 10.0

    private val ENDED_STATES = setOf("STOPPED", "NO_MEDIA_PRESENT")

    fun isNearEnd(positionSeconds: Double, durationSeconds: Double): Boolean =
        durationSeconds > 0.0 && durationSeconds - positionSeconds <= PREPARE_SECONDS

    fun isAtTheEnd(positionSeconds: Double, durationSeconds: Double): Boolean =
        durationSeconds > 0.0 && durationSeconds - positionSeconds <= ENDED_TOLERANCE_SECONDS

    fun endedAtTheEnd(transportState: String, lastPositionSeconds: Double, durationSeconds: Double): Boolean =
        transportState.uppercase(Locale.ROOT) in ENDED_STATES && isAtTheEnd(lastPositionSeconds, durationSeconds)

    fun movedToPrepared(reportedUri: String?, preparedUrl: String?): Boolean =
        reportedUri != null && preparedUrl != null &&
            DlnaCastService.xmlUnescape(reportedUri) == DlnaCastService.xmlUnescape(preparedUrl)
}

/**
 * Subtitle whitelist/blacklist filtering matching Android's `playerSubWhitelist` / `playerSubBlacklist`.
 */
object SubtitleTrackFilter {
    private fun parseTokens(raw: String): Set<String> = raw
        .split(',', ';', '\n')
        .map { it.trim().lowercase(Locale.ROOT) }
        .filter { it.isNotEmpty() }
        .toSet()

    fun isAllowed(track: MpvTrack, whitelistRaw: String, blacklistRaw: String): Boolean {
        val blacklist = parseTokens(blacklistRaw)
        val whitelist = parseTokens(whitelistRaw)
        val haystack = "${track.lang} ${track.title}".lowercase(Locale.ROOT)
        if (blacklist.any { token -> track.lang.equals(token, ignoreCase = true) || haystack.contains(token) }) {
            return false
        }
        if (whitelist.isEmpty()) return true
        return whitelist.any { token -> track.lang.equals(token, ignoreCase = true) || haystack.contains(token) }
    }

    fun pickPreferredTrack(
        tracks: List<MpvTrack>,
        preferredLangsRaw: String,
        whitelistRaw: String,
        blacklistRaw: String,
    ): MpvTrack? {
        val allowed = tracks.filter { isAllowed(it, whitelistRaw, blacklistRaw) }
        if (allowed.isEmpty()) return null
        val preferred = parseTokens(preferredLangsRaw)
        for (lang in preferred) {
            allowed.firstOrNull {
                it.lang.equals(lang, ignoreCase = true) ||
                    it.title.lowercase(Locale.ROOT).contains(lang)
            }?.let { return it }
        }
        return allowed.firstOrNull()
    }
}

/**
 * Remembers the last selected video server/hoster title per anime entry for `rememberLastVideo`.
 * Persisted as JSON (`last_played_videos.json`) under [AppPaths.rootDir] once [init] is called.
 */
object LastVideoMemory {
    private const val FILE_NAME = "last_played_videos.json"
    private val lastTitleByEntry = ConcurrentHashMap<Long, String>()

    @Volatile
    private var backingFile: File? = null

    @Synchronized
    fun init(rootDir: File) {
        val file = File(rootDir, FILE_NAME)
        if (backingFile == file) return
        backingFile = file
        lastTitleByEntry.clear()
        if (!file.exists()) return
        runCatching {
            val obj = JSONObject(file.readText(Charsets.UTF_8))
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val id = k.toLongOrNull() ?: continue
                val title = obj.optString(k, "").trim()
                if (title.isNotEmpty()) lastTitleByEntry[id] = title
            }
        }
    }

    fun record(entryId: Long, videoTitle: String) {
        if (entryId <= 0L || videoTitle.isBlank()) return
        lastTitleByEntry[entryId] = videoTitle.trim()
        persist()
    }

    fun findIndex(entryId: Long, videos: List<Video>): Int {
        val target = lastTitleByEntry[entryId] ?: return -1
        return videos.indexOfFirst { it.videoTitle.equals(target, ignoreCase = true) }
    }

    fun clear() {
        lastTitleByEntry.clear()
        backingFile?.let { runCatching { it.delete() } }
    }

    private fun persist() {
        val file = backingFile ?: return
        runCatching {
            file.parentFile?.mkdirs()
            val obj = JSONObject()
            lastTitleByEntry.forEach { (id, title) -> obj.put(id.toString(), title) }
            val tmp = File(file.parentFile, "${file.name}.tmp")
            tmp.writeText(obj.toString(), Charsets.UTF_8)
            if (!tmp.renameTo(file)) {
                file.writeText(obj.toString(), Charsets.UTF_8)
                tmp.delete()
            }
        }
    }
}

/**
 * Persists player session volume & brightness across player closes and app restarts when
 * `rememberPlayerVolume` / `rememberPlayerBrightness` is enabled.
 */
object PlayerSessionMemory {
    private const val FILE_NAME = "player_session_state.json"

    @Volatile
    private var backingFile: File? = null

    @Volatile
    var lastVolume: Int = 100
        private set

    @Volatile
    var lastBrightness: Int = 0
        private set

    @Synchronized
    fun init(rootDir: File) {
        val file = File(rootDir, FILE_NAME)
        if (backingFile == file) return
        backingFile = file
        if (!file.exists()) return
        runCatching {
            val obj = JSONObject(file.readText(Charsets.UTF_8))
            lastVolume = obj.optInt("volume", 100).coerceIn(0, 300)
            lastBrightness = obj.optInt("brightness", 0).coerceIn(-100, 100)
        }
    }

    fun saveVolume(volume: Int) {
        lastVolume = volume.coerceIn(0, 300)
        persist()
    }

    fun saveBrightness(brightness: Int) {
        lastBrightness = brightness.coerceIn(-100, 100)
        persist()
    }

    fun resetForTest() {
        backingFile = null
        lastVolume = 100
        lastBrightness = 0
    }

    private fun persist() {
        val file = backingFile ?: return
        runCatching {
            file.parentFile?.mkdirs()
            val obj = JSONObject()
                .put("volume", lastVolume)
                .put("brightness", lastBrightness)
            file.writeText(obj.toString(), Charsets.UTF_8)
        }
    }
}

/**
 * Manages Desktop's local video cache directory for `clearVideoCacheWhenDone` & `videoCacheSizeMb`.
 */
object VideoCacheManager {
    fun cacheDir(rootDir: File): File = File(rootDir, "cache/video")

    fun clearCache(rootDir: File): Long {
        val dir = cacheDir(rootDir)
        if (!dir.exists()) return 0L
        var freed = 0L
        dir.walkBottomUp().forEach { f ->
            if (f != dir) {
                if (f.isFile) freed += f.length()
                runCatching { f.delete() }
            }
        }
        return freed
    }

    fun trimCache(rootDir: File, maxSizeMb: Int) {
        val limitBytes = maxSizeMb.coerceAtLeast(0).toLong() * 1024L * 1024L
        if (limitBytes <= 0L) return
        val dir = cacheDir(rootDir)
        if (!dir.exists()) return
        val files = dir.walkTopDown().filter { it.isFile }.sortedBy { it.lastModified() }.toList()
        var total = files.sumOf { it.length() }
        for (file in files) {
            if (total <= limitBytes) break
            val len = file.length()
            if (runCatching { file.delete() }.getOrDefault(false)) {
                total -= len
            }
        }
    }
}
