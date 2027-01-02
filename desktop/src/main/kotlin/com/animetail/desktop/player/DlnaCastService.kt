package com.animetail.desktop.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.CastConnected
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.core.CastSendMode
import com.animetail.desktop.core.CrashLogger
import com.animetail.desktop.i18n.LocaleManager
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.ui.components.formatDuration
import eu.kanade.tachiyomi.animesource.model.Video
import eu.kanade.tachiyomi.ui.player.cast.CastTriedServers
import eu.kanade.tachiyomi.ui.player.cast.components.queue.CastQueueEntry
import eu.kanade.tachiyomi.ui.player.cast.components.queue.toSummary
import eu.kanade.tachiyomi.ui.player.cast.direct.CastDeviceDiscovery
import eu.kanade.tachiyomi.ui.player.cast.direct.DirectCastController
import eu.kanade.tachiyomi.ui.player.cast.direct.DirectCastItem
import eu.kanade.tachiyomi.ui.player.cast.direct.DiscoveredCastDevice
import eu.kanade.tachiyomi.ui.player.cast.direct.ui.CastSeekBar
import eu.kanade.tachiyomi.ui.player.cast.direct.ui.DirectCastScreen
import eu.kanade.tachiyomi.ui.player.cast.direct.ui.DirectCastUiState
import eu.kanade.tachiyomi.ui.player.cast.direct.ui.StopVideoButton
import eu.kanade.tachiyomi.ui.player.cast.dlna.DlnaAutoAdvance
import eu.kanade.tachiyomi.ui.player.cast.dlna.DlnaContentFeatures
import eu.kanade.tachiyomi.ui.player.cast.dlna.DlnaPicker
import eu.kanade.tachiyomi.ui.player.cast.dlna.DlnaSoapException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import logcat.LogPriority
import logcat.LogcatBridge
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.w3c.dom.Element
import java.io.ByteArrayInputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.SocketTimeoutException
import java.util.Locale
import java.util.concurrent.TimeUnit
import javax.xml.XMLConstants
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.math.abs
import kotlin.math.roundToInt
import eu.kanade.tachiyomi.ui.player.cast.components.queue.CastQueueSnapshot as UiCastQueueSnapshot

data class DlnaServiceEndpoint(
    val endpoint: String,
    val type: String,
)

data class DlnaRenderer(
    val name: String,
    val endpoint: String,
    val service: String,
    val model: String = "",
    val manufacturer: String = "",
    val volumeControl: DlnaServiceEndpoint? = null,
)

data class DlnaPosition(
    val state: String,
    val positionSeconds: Double?,
    val durationSeconds: Double?,
    val trackUri: String?,
)

/**
 * Guard matching Android commit #675: ignores `RECEIVER_STATUS` replies sent before joining
 * the Direct Cast receiver app so a stale status listing no app won't kill the new session.
 */
class CastStatusJoinGuard {
    @Volatile
    private var lastRequestBeforeJoin: Int = 0

    fun markJoined(lastSentRequestId: Int) {
        lastRequestBeforeJoin = lastSentRequestId.coerceAtLeast(0)
    }

    fun reset() {
        lastRequestBeforeJoin = 0
    }

    fun shouldIgnoreReceiverStatus(requestId: Int?): Boolean {
        val id = requestId ?: 0
        return id in 1..lastRequestBeforeJoin
    }
}

/**
 * Playback speed controller matching Android commit #676:
 * Every new cast episode starts at [defaultSpeed] (1.0x unless configured), keeps a user-chosen
 * speed only for the current episode (unless [rememberSpeed] is enabled), and re-applies when
 * the receiver starts an item without honoring the chosen speed.
 */
class CastPlaybackSpeedController(
    defaultSpeed: Float = 1.0f,
    @Volatile var rememberSpeed: Boolean = false,
) {
    @Volatile
    var defaultSpeed: Float = defaultSpeed.coerceIn(0.5f, 2.0f)

    @Volatile
    var currentSpeed: Float = this.defaultSpeed
        private set

    private var playingEpisodeKey: Any? = null
    private var pendingOnReceiver: Boolean = false

    fun choose(speed: Float): Float {
        currentSpeed = speed.coerceIn(0.5f, 2.0f)
        return currentSpeed
    }

    fun startOver() {
        if (!rememberSpeed) {
            currentSpeed = defaultSpeed
        }
    }

    /** Returns the speed to load [episodeKey] at, resetting when switching episodes. */
    fun forLoad(currentEpisodeKey: Any?, nextEpisodeKey: Any?): Float {
        if (currentEpisodeKey != nextEpisodeKey) {
            startOver()
            playingEpisodeKey = nextEpisodeKey
        }
        return currentSpeed
    }

    /**
     * Updates state when the receiver reports playback status.
     * Returns a non-null speed to send to the receiver if it needs to be corrected.
     */
    fun onReceiverStatus(episodeKey: Any?, isIdle: Boolean, isPlaying: Boolean, receiverRate: Float): Float? {
        if (isIdle) return null
        if (episodeKey != playingEpisodeKey) {
            playingEpisodeKey = episodeKey
            pendingOnReceiver = true
            startOver()
        }
        if (!pendingOnReceiver || !isPlaying) return null
        pendingOnReceiver = false
        return if (abs(receiverRate - currentSpeed) > 0.01f) currentSpeed else null
    }

    companion object {
        val SPEEDS = listOf(0.5f, 0.75f, 0.9f, 1.0f, 1.1f, 1.25f, 1.5f, 1.75f, 2.0f)
    }
}

data class CastQueueItem(
    val id: String,
    val title: String,
    val subtitle: String = "",
    val streamUrl: String = "",
    val mimeType: String = "video/mp4",
    val episodeId: Long = 0L,
    val entryId: Long = 0L,
    val durationSeconds: Double = 0.0,
    val coverUrl: String? = null,
    val video: Video? = null,
    val alternateVideos: List<Video> = emptyList(),
)

data class CastQueueSnapshot(
    val items: List<CastQueueItem>,
    val currentIndex: Int,
    val positionSeconds: Double,
)

enum class CastPlaybackStatus {
    DISCONNECTED,
    CONNECTING,
    NOTHING_LOADED,
    LOADING,
    PLAYING,
    PAUSED,
    BUFFERING,
    FINISHED,
    FAILED,
}

data class CastSessionState(
    val scanning: Boolean = false,
    val devices: List<DlnaRenderer> = emptyList(),
    val directCastDevices: List<DiscoveredCastDevice> = emptyList(),
    val connectedDevice: DlnaRenderer? = null,
    val status: CastPlaybackStatus = CastPlaybackStatus.DISCONNECTED,
    val queue: List<CastQueueItem> = emptyList(),
    val currentIndex: Int = -1,
    val positionSeconds: Double = 0.0,
    val durationSeconds: Double = 0.0,
    val volume: Float = 1.0f,
    val muted: Boolean = false,
    val speed: Float = 1.0f,
    val keepQueueOnDrop: Boolean = true,
    val keptQueue: CastQueueSnapshot? = null,
    val relayUrl: String? = null,
    val skipAv1Videos: Boolean = true,
    val retryOtherServer: Boolean = true,
    val queueAutoplay: Boolean = true,
    val dlnaAutoplayNext: Boolean = true,
    val sendMode: CastSendMode = CastSendMode.ASK,
    val serverPort: Int = 0,
    val serverAutoStop: Boolean = true,
    val rememberSpeed: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
) {
    val currentItem: CastQueueItem?
        get() = queue.getOrNull(currentIndex)
}

/**
 * SSDP UPnP/DLNA device discovery & SOAP transport client for Windows/Linux/macOS desktop.
 */
class DlnaCastService(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .proxy(Proxy.NO_PROXY)
        .followRedirects(false)
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .callTimeout(6, TimeUnit.SECONDS)
        .build(),
) {
    @Volatile
    private var lastKnownDevices: List<DlnaRenderer> = emptyList()

    @Volatile
    private var missedScans: Int = 0

    suspend fun discoverDevices(timeoutMs: Long = 2800L): List<DlnaRenderer> = coroutineScope {
        val locations = withContext(Dispatchers.IO) {
            val localIp = LanStreamRelay.resolveLanIp()
            val bindAddress = runCatching { InetAddress.getByName(localIp) }.getOrNull()
            val found = linkedSetOf<HttpUrl>()
            runCatching {
                val socket = if (bindAddress != null && !bindAddress.isLoopbackAddress) {
                    DatagramSocket(InetSocketAddress(bindAddress, 0))
                } else {
                    DatagramSocket()
                }
                socket.use { sock ->
                    sock.soTimeout = 250
                    val target = InetAddress.getByName(SSDP_HOST)
                    for (st in listOf(RENDERER_TYPE, "${AV_TRANSPORT_PREFIX}1", "ssdp:all")) {
                        val req = buildString {
                            append("M-SEARCH * HTTP/1.1\r\n")
                            append("HOST: $SSDP_HOST:$SSDP_PORT\r\n")
                            append("MAN: \"ssdp:discover\"\r\n")
                            append("MX: 2\r\n")
                            append("ST: $st\r\n\r\n")
                        }.toByteArray(Charsets.US_ASCII)
                        runCatching { sock.send(DatagramPacket(req, req.size, target, SSDP_PORT)) }
                    }
                    val buffer = ByteArray(8192)
                    val packet = DatagramPacket(buffer, buffer.size)
                    val deadline = System.currentTimeMillis() + timeoutMs.coerceIn(500L, 10_000L)
                    while (System.currentTimeMillis() < deadline && found.size < 24) {
                        ensureActive()
                        try {
                            packet.length = buffer.size
                            sock.receive(packet)
                        } catch (_: SocketTimeoutException) {
                            continue
                        }
                        val reply = String(packet.data, packet.offset, packet.length, Charsets.US_ASCII)
                        val location = extractSsdpLocation(reply) ?: continue
                        val url = location.toHttpUrlOrNull() ?: continue
                        if (url.isSafeDeviceUrl() && url.host == packet.address.hostAddress) {
                            found.add(url)
                        }
                    }
                }
            }
            found.toList()
        }

        val discovered = locations.map { location ->
            async(Dispatchers.IO) {
                runCatching { describeDevice(location) }.getOrNull()
            }
        }.awaitAll().filterNotNull().distinctBy { it.endpoint }.sortedBy { it.name.lowercase(Locale.ROOT) }

        synchronized(this@DlnaCastService) {
            if (discovered.isNotEmpty()) {
                lastKnownDevices = discovered
                missedScans = 0
                discovered
            } else {
                missedScans++
                if (missedScans >= MAX_MISSED_SCANS) lastKnownDevices = emptyList()
                lastKnownDevices
            }
        }
    }

    private fun describeDevice(location: HttpUrl): DlnaRenderer? {
        val req = Request.Builder().url(location).get().build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val bytes = resp.body.bytes()
            if (bytes.size > MAX_DESCRIPTION_BYTES) return null
            return parseDeviceDescription(location.toString(), bytes)
        }
    }

    suspend fun load(renderer: DlnaRenderer, url: String, mimeType: String, title: String) {
        val meta = buildDidlMetadata(url, mimeType, title)
        soap(
            renderer.endpoint,
            renderer.service,
            "SetAVTransportURI",
            "<CurrentURI>${xmlEscape(url)}</CurrentURI><CurrentURIMetaData>${xmlEscape(meta)}</CurrentURIMetaData>",
        )
    }

    suspend fun setNext(renderer: DlnaRenderer, url: String, mimeType: String, title: String) {
        val meta = buildDidlMetadata(url, mimeType, title)
        soap(
            renderer.endpoint,
            renderer.service,
            "SetNextAVTransportURI",
            "<NextURI>${xmlEscape(url)}</NextURI><NextURIMetaData>${xmlEscape(meta)}</NextURIMetaData>",
        )
    }

    suspend fun clearNext(renderer: DlnaRenderer) {
        soap(
            renderer.endpoint,
            renderer.service,
            "SetNextAVTransportURI",
            "<NextURI></NextURI><NextURIMetaData></NextURIMetaData>",
        )
    }

    suspend fun play(renderer: DlnaRenderer) = soap(renderer.endpoint, renderer.service, "Play", "<Speed>1</Speed>")

    suspend fun pause(renderer: DlnaRenderer) = soap(renderer.endpoint, renderer.service, "Pause")

    suspend fun stop(renderer: DlnaRenderer) = soap(renderer.endpoint, renderer.service, "Stop")

    suspend fun seek(renderer: DlnaRenderer, seconds: Double) {
        val total = seconds.toLong().coerceAtLeast(0L)
        val target = String.format(Locale.US, "%d:%02d:%02d", total / 3600, (total / 60) % 60, total % 60)
        soap(renderer.endpoint, renderer.service, "Seek", "<Unit>REL_TIME</Unit><Target>$target</Target>")
    }

    suspend fun getPosition(renderer: DlnaRenderer): DlnaPosition {
        val transport = soap(renderer.endpoint, renderer.service, "GetTransportInfo")
        val pos = soap(renderer.endpoint, renderer.service, "GetPositionInfo")
        return DlnaPosition(
            state = tagValue(transport, "CurrentTransportState") ?: "UNKNOWN",
            positionSeconds = parseClockSeconds(tagValue(pos, "RelTime")),
            durationSeconds = parseClockSeconds(tagValue(pos, "TrackDuration")),
            trackUri = tagValue(pos, "TrackURI")?.let(::xmlUnescape),
        )
    }

    suspend fun getVolume(renderer: DlnaRenderer): Float? {
        val vc = renderer.volumeControl ?: return null
        val resp = soap(vc.endpoint, vc.type, "GetVolume", "<Channel>Master</Channel>")
        return tagValue(resp, "CurrentVolume")?.toIntOrNull()?.let { (it / 100f).coerceIn(0f, 1f) }
    }

    suspend fun setVolume(renderer: DlnaRenderer, volume: Float) {
        val vc = renderer.volumeControl ?: return
        val pct = (volume.coerceIn(0f, 1f) * 100f).roundToInt()
        soap(vc.endpoint, vc.type, "SetVolume", "<Channel>Master</Channel><DesiredVolume>$pct</DesiredVolume>")
    }

    suspend fun setMuted(renderer: DlnaRenderer, muted: Boolean) {
        val vc = renderer.volumeControl ?: return
        soap(
            vc.endpoint,
            vc.type,
            "SetMute",
            "<Channel>Master</Channel><DesiredMute>${if (muted) 1 else 0}</DesiredMute>",
        )
    }

    private suspend fun soap(
        endpoint: String,
        serviceType: String,
        action: String,
        arguments: String = "",
    ): String = withContext(Dispatchers.IO) {
        val body = """
            <?xml version="1.0" encoding="utf-8"?>
            <s:Envelope xmlns:s="http://schemas.xmlsoap.org/soap/envelope/"
                s:encodingStyle="http://schemas.xmlsoap.org/soap/encoding/">
              <s:Body>
                <u:$action xmlns:u="$serviceType"><InstanceID>0</InstanceID>$arguments</u:$action>
              </s:Body>
            </s:Envelope>
        """.trimIndent()
        val req = Request.Builder()
            .url(endpoint)
            .header("SOAPACTION", "\"$serviceType#$action\"")
            .post(body.toRequestBody("text/xml; charset=utf-8".toMediaType()))
            .build()
        fun executeOnce(): String = client.newCall(req).execute().use { resp ->
            val text = resp.body.string()
            if (!resp.isSuccessful) {
                throw DlnaSoapException(action, resp.code, DlnaSoapException.errorCodeOf(text))
            }
            text
        }
        try {
            executeOnce()
        } catch (e: DlnaSoapException) {
            if (e.isTransportLocked) {
                delay(400)
                executeOnce()
            } else {
                throw e
            }
        }
    }

    companion object {
        private const val SSDP_HOST = "239.255.255.250"
        private const val SSDP_PORT = 1900
        private const val RENDERER_TYPE = "urn:schemas-upnp-org:device:MediaRenderer:1"
        private const val AV_TRANSPORT_PREFIX = "urn:schemas-upnp-org:service:AVTransport:"
        private const val RENDERING_CONTROL_PREFIX = "urn:schemas-upnp-org:service:RenderingControl:"
        private const val MAX_DESCRIPTION_BYTES = 256 * 1024
        private const val MAX_MISSED_SCANS = 2

        internal fun extractSsdpLocation(rawReply: String): String? {
            return rawReply.lineSequence()
                .drop(1)
                .mapNotNull { line ->
                    val sep = line.indexOf(':')
                    if (sep <= 0) {
                        null
                    } else {
                        line.substring(0, sep).trim().lowercase(Locale.ROOT) to line.substring(sep + 1).trim()
                    }
                }
                .firstOrNull { it.first == "location" }
                ?.second
                ?.takeIf { it.isNotBlank() }
        }

        internal fun parseDeviceDescription(locationUrl: String, xmlBytes: ByteArray): DlnaRenderer? {
            val location = locationUrl.toHttpUrlOrNull() ?: return null
            val factory = DocumentBuilderFactory.newInstance().apply {
                isNamespaceAware = true
                runCatching { setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true) }
                runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
                runCatching { setFeature("http://xml.org/sax/features/external-general-entities", false) }
                runCatching { setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
            }
            val doc = runCatching {
                factory.newDocumentBuilder().parse(ByteArrayInputStream(xmlBytes))
            }.getOrNull() ?: return null

            fun firstText(tag: String): String? {
                val nodes = doc.getElementsByTagNameNS("*", tag)
                if (nodes.length == 0) return null
                return nodes.item(0)?.textContent?.trim()?.takeIf { it.isNotEmpty() }
            }

            val name = firstText("friendlyName") ?: location.host
            val model = firstText("modelName") ?: firstText("modelNumber").orEmpty()
            val manufacturer = firstText("manufacturer").orEmpty()
            val urlBaseRaw = firstText("URLBase")?.toHttpUrlOrNull()
            val baseUrl = if (urlBaseRaw != null && urlBaseRaw.host == location.host && urlBaseRaw.isSafeDeviceUrl()) {
                urlBaseRaw
            } else {
                location
            }

            var avTransport: DlnaServiceEndpoint? = null
            var volumeControl: DlnaServiceEndpoint? = null
            val serviceNodes = doc.getElementsByTagNameNS("*", "service")
            for (i in 0 until serviceNodes.length) {
                val el = serviceNodes.item(i) as? Element ?: continue
                val serviceType = el.childText("serviceType") ?: continue
                val controlUrl = el.childText("controlURL") ?: continue
                val resolved = baseUrl.resolve(controlUrl)
                    ?.takeIf { it.host == location.host && it.isSafeDeviceUrl() }
                    ?: continue
                if (avTransport == null && serviceType.startsWith(AV_TRANSPORT_PREFIX)) {
                    val version = serviceType.removePrefix(AV_TRANSPORT_PREFIX)
                    if (version.toIntOrNull() != null) {
                        avTransport = DlnaServiceEndpoint(resolved.toString(), serviceType)
                    }
                }
                if (volumeControl == null && serviceType.startsWith(RENDERING_CONTROL_PREFIX)) {
                    volumeControl = DlnaServiceEndpoint(resolved.toString(), serviceType)
                }
            }

            val transport = avTransport ?: return null
            return DlnaRenderer(
                name = name,
                endpoint = transport.endpoint,
                service = transport.type,
                model = model,
                manufacturer = manufacturer,
                volumeControl = volumeControl,
            )
        }

        private fun Element.childText(localName: String): String? {
            val nodes = getElementsByTagNameNS("*", localName)
            if (nodes.length == 0) return null
            return nodes.item(0)?.textContent?.trim()?.takeIf { it.isNotEmpty() }
        }

        internal fun buildDidlMetadata(url: String, mimeType: String, title: String): String {
            val protocolInfo = xmlEscape(DlnaContentFeatures.protocolInfo(mimeType))
            return """
                <DIDL-Lite xmlns="urn:schemas-upnp-org:metadata-1-0/DIDL-Lite/"
                    xmlns:dc="http://purl.org/dc/elements/1.1/" xmlns:upnp="urn:schemas-upnp-org:metadata-1-0/upnp/">
                  <item id="0" parentID="-1" restricted="1">
                    <dc:title>${xmlEscape(title)}</dc:title>
                    <upnp:class>object.item.videoItem</upnp:class>
                    <res protocolInfo="$protocolInfo">${xmlEscape(url)}</res>
                  </item>
                </DIDL-Lite>
            """.trimIndent()
        }

        internal fun parseClockSeconds(raw: String?): Double? {
            if (raw.isNullOrBlank()) return null
            val parts = raw.trim().split(':')
            if (parts.size != 3) return null
            val h = parts[0].toDoubleOrNull() ?: return null
            val m = parts[1].toDoubleOrNull() ?: return null
            val s = parts[2].toDoubleOrNull() ?: return null
            return h * 3600.0 + m * 60.0 + s
        }

        internal fun tagValue(xml: String, tag: String): String? =
            Regex("<(?:\\w+:)?$tag>(.*?)</(?:\\w+:)?$tag>", RegexOption.DOT_MATCHES_ALL)
                .find(xml)
                ?.groupValues
                ?.get(1)
                ?.trim()

        internal fun xmlEscape(value: String): String = value
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")

        internal fun xmlUnescape(value: String): String = value
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&apos;", "'")
            .replace("&amp;", "&")

        private fun HttpUrl.isSafeDeviceUrl(): Boolean = !isHttps && username.isEmpty() && password.isEmpty()
    }
}

/**
 * Shared singleton managing Cast/DLNA device discovery, active session, queue persistence across
 * unexpected drops (Android commit #672), playback speed policy (commit #676), and stale receiver
 * status filtering (commit #675). Accessible from Player, Updates, and Media Detail screens.
 */
object CastSessionManager {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val dlna = DlnaCastService()
    private val relay = LanStreamRelay()
    val directCastController = DirectCastController(scope, rememberSpeed = { _state.value.rememberSpeed })
    val joinGuard = CastStatusJoinGuard()
    val speedController = CastPlaybackSpeedController()

    private val _state = MutableStateFlow(CastSessionState())
    val state: StateFlow<CastSessionState> = _state.asStateFlow()

    private var pollJob: Job? = null
    private var directTickerJob: Job? = null
    private var preparedNextUrl: String? = null
    private var preparedNextIndex: Int = -1

    init {
        scope.launch {
            directCastController.sessionState.collect { st ->
                if (directCastController.connectedDevice.value == null) {
                    directTickerJob?.cancel()
                    directTickerJob = null
                    return@collect
                }
                if (st == null) return@collect
                val media = st.media
                val mappedStatus = when {
                    st.phase == eu.kanade.tachiyomi.ui.player.cast.direct.DirectCastState.Phase.ENDED ->
                        CastPlaybackStatus.DISCONNECTED

                    st.isPlaying -> CastPlaybackStatus.PLAYING

                    media?.playerState ==
                        eu.kanade.tachiyomi.ui.player.cast.direct.CastV2Protocol.PlayerState.BUFFERING ->
                        CastPlaybackStatus.LOADING

                    media != null &&
                        media.playerState ==
                        eu.kanade.tachiyomi.ui.player.cast.direct.CastV2Protocol.PlayerState.PAUSED ->
                        CastPlaybackStatus.PAUSED

                    else -> CastPlaybackStatus.NOTHING_LOADED
                }
                val pos = st.estimatedPositionSeconds(System.currentTimeMillis())
                val dur = media?.durationSeconds ?: 0.0
                _state.update { s ->
                    s.copy(
                        status = mappedStatus,
                        positionSeconds = pos,
                        durationSeconds = if (dur > 0.0) dur else s.durationSeconds,
                        volume = st.volumeLevel?.toFloat() ?: s.volume,
                        muted = st.muted,
                    )
                }
                if (st.isPlaying && directTickerJob?.isActive != true) {
                    directTickerJob = scope.launch {
                        while (isActive && directCastController.connectedDevice.value != null) {
                            delay(1000)
                            val cur = directCastController.sessionState.value ?: break
                            if (!cur.isPlaying) break
                            val tickPos = cur.estimatedPositionSeconds(System.currentTimeMillis())
                            val tickDur = cur.media?.durationSeconds ?: 0.0
                            _state.update { s ->
                                s.copy(
                                    positionSeconds = tickPos,
                                    durationSeconds = if (tickDur > 0.0) tickDur else s.durationSeconds,
                                )
                            }
                        }
                    }
                } else if (!st.isPlaying) {
                    directTickerJob?.cancel()
                    directTickerJob = null
                }
            }
        }
    }

    init {
        scope.launch {
            directCastController.sessionState.collect { st ->
                if (directCastController.connectedDevice.value == null) {
                    directTickerJob?.cancel()
                    directTickerJob = null
                    return@collect
                }
                if (st == null) return@collect
                val media = st.media
                val mappedStatus = when {
                    st.phase == eu.kanade.tachiyomi.ui.player.cast.direct.DirectCastState.Phase.ENDED ->
                        CastPlaybackStatus.DISCONNECTED
                    st.isPlaying -> CastPlaybackStatus.PLAYING
                    media?.playerState ==
                        eu.kanade.tachiyomi.ui.player.cast.direct.CastV2Protocol.PlayerState.BUFFERING ->
                        CastPlaybackStatus.LOADING
                    media != null &&
                        media.playerState ==
                        eu.kanade.tachiyomi.ui.player.cast.direct.CastV2Protocol.PlayerState.PAUSED ->
                        CastPlaybackStatus.PAUSED
                    else -> CastPlaybackStatus.NOTHING_LOADED
                }
                val pos = st.estimatedPositionSeconds(System.currentTimeMillis())
                val dur = media?.durationSeconds ?: 0.0
                _state.update { s ->
                    s.copy(
                        status = mappedStatus,
                        positionSeconds = pos,
                        durationSeconds = if (dur > 0.0) dur else s.durationSeconds,
                        volume = st.volumeLevel?.toFloat() ?: s.volume,
                        muted = st.muted,
                    )
                }
                if (st.isPlaying && directTickerJob?.isActive != true) {
                    directTickerJob = scope.launch {
                        while (isActive && directCastController.connectedDevice.value != null) {
                            delay(1000)
                            val cur = directCastController.sessionState.value ?: break
                            if (!cur.isPlaying) break
                            val tickPos = cur.estimatedPositionSeconds(System.currentTimeMillis())
                            val tickDur = cur.media?.durationSeconds ?: 0.0
                            _state.update { s ->
                                s.copy(
                                    positionSeconds = tickPos,
                                    durationSeconds = if (tickDur > 0.0) tickDur else s.durationSeconds,
                                )
                            }
                        }
                    }
                } else if (!st.isPlaying) {
                    directTickerJob?.cancel()
                    directTickerJob = null
                }
            }
        }
    }

    fun applySettings(settings: AppSettings) {
        speedController.defaultSpeed = settings.castDefaultSpeed.coerceIn(0.5f, 2.0f)
        speedController.rememberSpeed = settings.castRememberSpeed
        _state.update {
            it.copy(
                keepQueueOnDrop = settings.castKeepQueueOnDrop,
                skipAv1Videos = settings.castSkipAv1Videos,
                retryOtherServer = settings.castRetryOtherServer,
                queueAutoplay = settings.castQueueAutoplay,
                dlnaAutoplayNext = settings.dlnaAutoplayNext,
                sendMode = settings.castSendMode,
                serverPort = settings.castServerPort,
                serverAutoStop = settings.castServerAutoStop,
                rememberSpeed = settings.castRememberSpeed,
            )
        }
    }

    fun selectPlayableVideo(item: CastQueueItem, probeLiveHls: Boolean = false): Video? {
        val candidates = buildList {
            item.video?.let { add(it) }
            addAll(item.alternateVideos)
        }.distinctBy { it.videoUrl }
        if (candidates.isEmpty()) return null
        if (!_state.value.skipAv1Videos) return candidates.first()
        return candidates.firstOrNull { candidate ->
            if (probeLiveHls) {
                !Av1Detection.probeIsAv1(candidate)
            } else {
                !Av1Detection.isLikelyAv1Video(candidate)
            }
        } ?: candidates.first()
    }

    fun setKeepQueueOnDrop(keep: Boolean) {
        _state.update { it.copy(keepQueueOnDrop = keep) }
    }

    fun setDefaultSpeed(speed: Float) {
        speedController.defaultSpeed = speed.coerceIn(0.5f, 2.0f)
    }

    fun addDirectCastDevice(name: String, host: String, port: Int) {
        val cleanHost = host.trim()
        if (cleanHost.isEmpty()) return
        val safePort = port.coerceIn(1, 65535)
        val dev = DiscoveredCastDevice(
            id = "manual:$cleanHost:$safePort",
            name = name.trim().ifBlank { cleanHost },
            host = cleanHost,
            port = safePort,
            model = "Manual Cast V2",
        )
        _state.update { s ->
            if (s.directCastDevices.any { it.id == dev.id }) {
                s
            } else {
                s.copy(directCastDevices = s.directCastDevices + dev)
            }
        }
    }

    fun scanDevices() {
        if (_state.value.scanning) return
        scope.launch {
            _state.update { it.copy(scanning = true, errorMessage = null) }
            val dlnaDeferred = async { runCatching { dlna.discoverDevices() }.getOrDefault(emptyList()) }
            val castV2Deferred = async { runCatching { CastDeviceDiscovery.discover() }.getOrDefault(emptyList()) }
            val dlnaList = dlnaDeferred.await()
            val castV2List = castV2Deferred.await()
            _state.update {
                it.copy(
                    scanning = false,
                    devices = dlnaList,
                    directCastDevices = castV2List,
                )
            }
        }
    }

    fun enqueue(items: List<CastQueueItem>, replace: Boolean = false, autoPlay: Boolean = false) {
        if (items.isEmpty()) return
        val nextQueue: List<CastQueueItem>
        val nextIdx: Int
        if (replace || _state.value.queue.isEmpty()) {
            nextQueue = items
            nextIdx = 0
        } else {
            val existingIds = _state.value.queue.map { it.id }.toSet()
            nextQueue = _state.value.queue + items.filter { it.id !in existingIds }
            nextIdx = _state.value.currentIndex.coerceAtLeast(0)
        }
        _state.update {
            it.copy(
                queue = nextQueue,
                currentIndex = nextIdx,
                keptQueue = null,
            )
        }
        if (autoPlay && (
                _state.value.connectedDevice != null ||
                    directCastController.connectedDevice.value != null
                )
        ) {
            playQueueIndex(nextIdx)
        }
    }

    fun removeFromQueue(index: Int) {
        _state.update { s ->
            if (index !in s.queue.indices) return@update s
            val updated = s.queue.toMutableList().apply { removeAt(index) }
            val nextIdx = when {
                updated.isEmpty() -> -1
                index < s.currentIndex -> s.currentIndex - 1
                index == s.currentIndex -> s.currentIndex.coerceAtMost(updated.lastIndex)
                else -> s.currentIndex
            }
            s.copy(queue = updated, currentIndex = nextIdx)
        }
    }

    fun moveQueueItem(from: Int, to: Int) {
        _state.update { s ->
            if (from !in s.queue.indices || to !in s.queue.indices || from == to) return@update s
            val updated = s.queue.toMutableList()
            val item = updated.removeAt(from)
            updated.add(to, item)
            val newIdx = when (s.currentIndex) {
                from -> to
                in (to until from) -> s.currentIndex + 1
                in (from + 1..to) -> s.currentIndex - 1
                else -> s.currentIndex
            }
            s.copy(queue = updated, currentIndex = newIdx)
        }
    }

    fun clearQueue() {
        _state.update { it.copy(queue = emptyList(), currentIndex = -1, keptQueue = null) }
    }

    fun connect(device: DlnaRenderer) {
        val current = _state.value
        val previousItem = current.currentItem
        speedController.forLoad(previousItem?.episodeId, previousItem?.episodeId)
        _state.update {
            it.copy(
                connectedDevice = device,
                status = CastPlaybackStatus.CONNECTING,
                errorMessage = null,
                speed = speedController.currentSpeed,
            )
        }
        joinGuard.markJoined(0)
        scope.launch {
            val vol = runCatching { dlna.getVolume(device) }.getOrNull() ?: 1.0f
            _state.update {
                it.copy(
                    status = CastPlaybackStatus.NOTHING_LOADED,
                    volume = vol,
                )
            }
            startPolling(device)
            if (itQueueToResume() != null) {
                resumeKeptQueue()
            } else if (_state.value.currentItem != null) {
                playQueueIndex(_state.value.currentIndex.coerceAtLeast(0))
            }
        }
    }

    private fun itQueueToResume(): CastQueueSnapshot? = _state.value.keptQueue

    fun connectDirect(device: DiscoveredCastDevice) {
        _state.update {
            it.copy(
                status = CastPlaybackStatus.CONNECTING,
                errorMessage = null,
            )
        }
        directCastController.connect(device) { res ->
            res.onSuccess {
                LogcatBridge.emit(
                    LogPriority.INFO,
                    "Cast",
                    "Connected to Direct Cast ${device.name} (${device.host}:${device.port})",
                )
                _state.update {
                    it.copy(
                        status = CastPlaybackStatus.NOTHING_LOADED,
                        errorMessage = null,
                    )
                }
                if (_state.value.currentItem != null) {
                    playQueueIndex(_state.value.currentIndex.coerceAtLeast(0))
                }
            }.onFailure { err ->
                LogcatBridge.emit(
                    LogPriority.ERROR,
                    "Cast",
                    "Failed to connect to Direct Cast ${device.name} (${device.host}:${device.port}): ${err.message}",
                )
                CrashLogger.logIfConfigured("Cast", err)
                _state.update {
                    it.copy(
                        status = CastPlaybackStatus.DISCONNECTED,
                        errorMessage = err.message ?: "Failed to connect to Cast device",
                    )
                }
            }
        }
    }

    private fun buildDirectCastLoadRequest(
        streamUrl: String,
        mimeType: String,
        item: CastQueueItem,
        isFmp4Hls: Boolean = false,
    ): String = buildJsonObject {
        put("autoplay", true)
        putJsonObject("media") {
            put("contentId", streamUrl)
            put("streamType", "BUFFERED")
            put("contentType", mimeType)
            if (mimeType.contains("mpegurl", ignoreCase = true)) {
                put("hlsSegmentFormat", if (isFmp4Hls) "fmp4" else "ts")
                put("hlsVideoSegmentFormat", if (isFmp4Hls) "fmp4" else "mpeg2_ts")
            }
            putJsonObject("metadata") {
                put("metadataType", 0)
                put("title", item.title)
                if (item.subtitle.isNotBlank()) {
                    put("subtitle", item.subtitle)
                }
                val cover = item.coverUrl
                if (!cover.isNullOrBlank() &&
                    (cover.startsWith("http://", ignoreCase = true) || cover.startsWith("https://", ignoreCase = true))
                ) {
                    putJsonArray("images") {
                        add(
                            buildJsonObject {
                                put("url", cover)
                            },
                        )
                    }
                }
            }
            if (item.episodeId > 0L) {
                putJsonObject("customData") {
                    put("episodeId", item.episodeId)
                }
            }
        }
    }.toString()

    /**
     * Explicit user disconnect: clears queue and stops relay (matches Android commit #672).
     */
    fun disconnect() {
        pollJob?.cancel()
        pollJob = null
        val dev = _state.value.connectedDevice
        joinGuard.reset()
        if (directCastController.connectedDevice.value != null) {
            directCastController.disconnect()
        }
        scope.launch {
            if (dev != null) runCatching { dlna.stop(dev) }
            runCatching { relay.stop() }
        }
        _state.update {
            it.copy(
                connectedDevice = null,
                status = CastPlaybackStatus.DISCONNECTED,
                queue = emptyList(),
                currentIndex = -1,
                keptQueue = null,
                relayUrl = null,
                positionSeconds = 0.0,
                durationSeconds = 0.0,
                errorMessage = null,
            )
        }
    }

    /**
     * Handles an unexpected session drop/error: keeps the queue snapshot when
     * `keepQueueOnDrop` is enabled so Play can resume it after reconnecting (commit #672).
     */
    fun onSessionDropped(reason: String? = null) {
        pollJob?.cancel()
        pollJob = null
        val snap = _state.value
        val kept = if (snap.keepQueueOnDrop && snap.queue.isNotEmpty()) {
            CastQueueSnapshot(
                items = snap.queue,
                currentIndex = snap.currentIndex.coerceAtLeast(0),
                positionSeconds = snap.positionSeconds,
            )
        } else {
            null
        }
        _state.update {
            it.copy(
                connectedDevice = null,
                status = CastPlaybackStatus.DISCONNECTED,
                keptQueue = kept,
                queue = if (kept != null) kept.items else emptyList(),
                currentIndex = if (kept != null) kept.currentIndex else -1,
                errorMessage = reason,
            )
        }
    }

    fun resumeKeptQueue() {
        val snap = _state.value.keptQueue ?: return
        _state.update {
            it.copy(
                queue = snap.items,
                currentIndex = snap.currentIndex.coerceIn(0, snap.items.lastIndex),
                keptQueue = null,
            )
        }
        if (_state.value.connectedDevice != null) {
            playQueueIndex(snap.currentIndex.coerceIn(0, snap.items.lastIndex), seekTo = snap.positionSeconds)
        }
    }

    fun playQueueIndex(index: Int, seekTo: Double = 0.0) {
        val s = _state.value
        val item = s.queue.getOrNull(index) ?: return
        val dlnaDevice = s.connectedDevice
        val directDevice = directCastController.connectedDevice.value
        if (dlnaDevice == null && directDevice == null) return
        val prevKey = s.currentItem?.episodeId ?: s.currentItem?.id
        val nextKey = item.episodeId.takeIf { it > 0L } ?: item.id
        val nextSpeed = speedController.forLoad(prevKey, nextKey)
        _state.update {
            it.copy(
                currentIndex = index,
                status = CastPlaybackStatus.LOADING,
                speed = nextSpeed,
                errorMessage = null,
            )
        }
        scope.launch {
            val sNow = _state.value
            val candidates = buildList {
                selectPlayableVideo(item, probeLiveHls = true)?.let { add(it) }
                if (sNow.retryOtherServer) {
                    val extras = (listOfNotNull(item.video) + item.alternateVideos)
                        .distinctBy { it.videoUrl }
                        .filter { !sNow.skipAv1Videos || !Av1Detection.probeIsAv1(it) }
                    addAll(extras)
                }
            }.distinctBy { it.videoUrl }

            var lastErr: Throwable? = null
            var started = false

            val targetHost = directDevice?.host ?: dlnaDevice?.endpoint?.toHttpUrlOrNull()?.host
            val deviceLabel = directDevice?.name ?: dlnaDevice?.name ?: "Cast"

            if (candidates.isNotEmpty()) {
                for (candidate in candidates) {
                    val attempt = runCatching {
                        val streamUrl = relay.start(
                            candidate,
                            preferredPort = sNow.serverPort,
                            targetHost = targetHost,
                        ).getOrThrow()
                        val mime = relay.activeMimeType
                        _state.update { it.copy(relayUrl = relay.activeUrl) }
                        preparedNextUrl = null
                        preparedNextIndex = -1
                        LogcatBridge.emit(
                            LogPriority.INFO,
                            "Cast",
                            "Sending '${item.title}' [server=${candidate.videoTitle}] to $deviceLabel via $streamUrl " +
                                "(mime=$mime, fmp4=${relay.activeHlsFmp4}) src=${candidate.videoUrl.take(120)}",
                        )
                        if (dlnaDevice != null) {
                            dlna.load(dlnaDevice, streamUrl, mime, item.title)
                            dlna.play(dlnaDevice)
                            if (seekTo > 3.0) {
                                delay(800)
                                dlna.seek(dlnaDevice, seekTo)
                            }
                        } else {
                            val req = buildDirectCastLoadRequest(
                                streamUrl,
                                mime,
                                item,
                                isFmp4Hls = relay.activeHlsFmp4,
                            )
                            val directItem = DirectCastItem.fromLoadRequest(
                                id = if (item.episodeId > 0L) item.episodeId.toInt() else index + 1,
                                loadRequest = req,
                            )
                            directCastController.loadNow(
                                directItem,
                                startSeconds = seekTo.takeIf { it > 3.0 },
                            ).getOrThrow()
                        }
                        LogcatBridge.emit(LogPriority.INFO, "Cast", "Loaded '${item.title}' on $deviceLabel")
                        _state.update { it.copy(status = CastPlaybackStatus.PLAYING) }
                    }
                    if (attempt.isSuccess) {
                        if (item.episodeId > 0L) CastTriedServers.forget(item.episodeId)
                        started = true
                        break
                    } else {
                        if (item.episodeId > 0L) {
                            CastTriedServers.add(item.episodeId, CastTriedServers.serverOf(candidate))
                        }
                        lastErr = attempt.exceptionOrNull()
                    }
                }
            } else if (item.streamUrl.isNotBlank()) {
                val attempt = runCatching {
                    preparedNextUrl = null
                    preparedNextIndex = -1
                    if (dlnaDevice != null) {
                        dlna.load(dlnaDevice, item.streamUrl, item.mimeType, item.title)
                        dlna.play(dlnaDevice)
                        if (seekTo > 3.0) {
                            delay(800)
                            dlna.seek(dlnaDevice, seekTo)
                        }
                    } else {
                        val req = buildDirectCastLoadRequest(item.streamUrl, item.mimeType, item)
                        val directItem = DirectCastItem.fromLoadRequest(
                            id = if (item.episodeId > 0L) item.episodeId.toInt() else index + 1,
                            loadRequest = req,
                        )
                        directCastController.loadNow(
                            directItem,
                            startSeconds = seekTo.takeIf { it > 3.0 },
                        ).getOrThrow()
                    }
                    _state.update { it.copy(status = CastPlaybackStatus.PLAYING) }
                }
                started = attempt.isSuccess
                lastErr = attempt.exceptionOrNull()
            } else {
                lastErr = IllegalStateException("No stream URL")
            }

            if (!started) {
                lastErr?.let { err ->
                    LogcatBridge.emit(
                        LogPriority.ERROR,
                        "Cast",
                        "Failed to send '${item.title}' to cast: ${err.message}",
                    )
                    CrashLogger.logIfConfigured("Cast", err)
                }
                if (dlnaDevice != null) {
                    onSessionDropped(lastErr?.message)
                } else {
                    _state.update {
                        it.copy(
                            status = CastPlaybackStatus.NOTHING_LOADED,
                            errorMessage = lastErr?.message ?: "Failed to send video to Cast device",
                        )
                    }
                }
            }
        }
    }

    fun togglePlayPause() {
        val s = _state.value
        val dev = s.connectedDevice
        if (dev == null) {
            if (directCastController.connectedDevice.value != null) {
                val isPlaying = directCastController.sessionState.value?.isPlaying == true ||
                    s.status == CastPlaybackStatus.PLAYING
                if (isPlaying) {
                    directCastController.pause()
                    _state.update { it.copy(status = CastPlaybackStatus.PAUSED) }
                } else {
                    directCastController.play()
                    _state.update { it.copy(status = CastPlaybackStatus.PLAYING) }
                }
            }
            return
        }
        scope.launch {
            runCatching {
                if (s.status == CastPlaybackStatus.PLAYING) {
                    dlna.pause(dev)
                    _state.update { it.copy(status = CastPlaybackStatus.PAUSED) }
                } else if (s.keptQueue != null) {
                    resumeKeptQueue()
                } else {
                    dlna.play(dev)
                    _state.update { it.copy(status = CastPlaybackStatus.PLAYING) }
                }
            }.onFailure { err -> _state.update { it.copy(errorMessage = err.message) } }
        }
    }

    fun stopPlayback() {
        val dev = _state.value.connectedDevice
        if (dev == null) {
            if (directCastController.connectedDevice.value != null) {
                directCastController.stopMedia()
                _state.update { it.copy(status = CastPlaybackStatus.NOTHING_LOADED, positionSeconds = 0.0) }
            }
            return
        }
        scope.launch {
            runCatching { dlna.stop(dev) }
            _state.update { it.copy(status = CastPlaybackStatus.NOTHING_LOADED, positionSeconds = 0.0) }
        }
    }

    fun seekTo(seconds: Double) {
        val clamped = seconds.coerceAtLeast(0.0)
        val dev = _state.value.connectedDevice
        if (dev == null) {
            if (directCastController.connectedDevice.value != null) {
                _state.update { it.copy(positionSeconds = clamped) }
                directCastController.seek(clamped)
            }
            return
        }
        _state.update { it.copy(positionSeconds = clamped) }
        scope.launch { runCatching { dlna.seek(dev, clamped) } }
    }

    fun next() {
        val s = _state.value
        if (s.currentIndex + 1 in s.queue.indices) playQueueIndex(s.currentIndex + 1)
    }

    fun previous() {
        val s = _state.value
        if (s.currentIndex - 1 in s.queue.indices) playQueueIndex(s.currentIndex - 1)
    }

    fun setVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        val dev = _state.value.connectedDevice
        if (dev == null) {
            if (directCastController.connectedDevice.value != null) {
                _state.update { it.copy(volume = clamped) }
                directCastController.setVolume(clamped.toDouble())
            }
            return
        }
        _state.update { it.copy(volume = clamped) }
        scope.launch { runCatching { dlna.setVolume(dev, clamped) } }
    }

    fun toggleMute() {
        val next = !_state.value.muted
        val dev = _state.value.connectedDevice
        if (dev == null) {
            if (directCastController.connectedDevice.value != null) {
                _state.update { it.copy(muted = next) }
                directCastController.setMuted(next)
            }
            return
        }
        _state.update { it.copy(muted = next) }
        scope.launch { runCatching { dlna.setMuted(dev, next) } }
    }

    fun chooseSpeed(speed: Float) {
        val chosen = speedController.choose(speed)
        _state.update { it.copy(speed = chosen) }
        if (directCastController.connectedDevice.value != null) {
            directCastController.choosePlaybackSpeed(chosen)
        }
    }

    fun startRelayOnly(video: Video): Result<String> {
        val res = relay.start(video, preferredPort = _state.value.serverPort)
        res.onSuccess { url -> _state.update { it.copy(relayUrl = url) } }
        return res
    }

    fun stopRelayOnly() {
        relay.stop()
        _state.update { it.copy(relayUrl = null) }
    }

    private fun startPolling(device: DlnaRenderer) {
        pollJob?.cancel()
        pollJob = scope.launch {
            while (isActive && _state.value.connectedDevice?.endpoint == device.endpoint) {
                delay(2000)
                runCatching { dlna.getPosition(device) }
                    .onSuccess { pos ->
                        val mapped = when (pos.state.uppercase(Locale.ROOT)) {
                            "PLAYING" -> CastPlaybackStatus.PLAYING
                            "PAUSED_PLAYBACK" -> CastPlaybackStatus.PAUSED
                            "TRANSITIONING" -> CastPlaybackStatus.BUFFERING
                            "STOPPED" -> CastPlaybackStatus.NOTHING_LOADED
                            else -> _state.value.status
                        }
                        val s = _state.value
                        val epKey = s.currentItem?.episodeId?.takeIf { it > 0L } ?: s.currentItem?.id
                        speedController.onReceiverStatus(
                            episodeKey = epKey,
                            isIdle = mapped == CastPlaybackStatus.NOTHING_LOADED,
                            isPlaying = mapped == CastPlaybackStatus.PLAYING,
                            receiverRate = s.speed,
                        )
                        val posSec = pos.positionSeconds ?: s.positionSeconds
                        val durSec = pos.durationSeconds ?: s.durationSeconds

                        // Auto-stop idle LAN relay when configured (`castServerAutoStop`)
                        if (s.serverAutoStop && mapped == CastPlaybackStatus.NOTHING_LOADED &&
                            relay.isIdleLongerThan(60_000L)
                        ) {
                            relay.stop()
                            _state.update { it.copy(relayUrl = null) }
                        }

                        // DLNA gapless next-item announcement & auto-advance (`dlnaAutoplayNext` / `castQueueAutoplay`)
                        if ((s.dlnaAutoplayNext || s.queueAutoplay) &&
                            s.currentIndex in 0 until s.queue.lastIndex
                        ) {
                            val nextIdx = s.currentIndex + 1
                            val nextItem = s.queue[nextIdx]
                            if (DlnaAutoAdvance.movedToPrepared(pos.trackUri, preparedNextUrl) &&
                                preparedNextIndex == nextIdx
                            ) {
                                preparedNextUrl = null
                                preparedNextIndex = -1
                                _state.update { it.copy(currentIndex = nextIdx) }
                            } else if (s.dlnaAutoplayNext &&
                                preparedNextIndex != nextIdx &&
                                DlnaAutoAdvance.isNearEnd(posSec, durSec) &&
                                (nextItem.video != null || nextItem.streamUrl.isNotBlank())
                            ) {
                                runCatching {
                                    val nextUrl: String
                                    val nextMime: String
                                    if (nextItem.video != null) {
                                        val (_, url) = relay.register(nextItem.video, preferredPort = s.serverPort)
                                            .getOrThrow()
                                        nextUrl = url
                                        nextMime = LanStreamRelay.guessMimeType(
                                            java.io.File(nextItem.video.videoUrl).takeIf { it.exists() }?.extension
                                                ?: nextItem.video.videoUrl.substringBefore(
                                                    '?',
                                                ).substringAfterLast('.', ""),
                                        )
                                    } else {
                                        nextUrl = nextItem.streamUrl
                                        nextMime = nextItem.mimeType
                                    }
                                    dlna.setNext(device, nextUrl, nextMime, nextItem.title)
                                    preparedNextUrl = nextUrl
                                    preparedNextIndex = nextIdx
                                }
                            } else if (DlnaAutoAdvance.endedAtTheEnd(
                                    pos.state.uppercase(Locale.ROOT),
                                    posSec,
                                    durSec,
                                )
                            ) {
                                playQueueIndex(nextIdx)
                                return@onSuccess
                            }
                        }

                        _state.update {
                            it.copy(
                                status = mapped,
                                speed = speedController.currentSpeed,
                                positionSeconds = posSec,
                                durationSeconds = durSec,
                            )
                        }
                    }
            }
        }
    }
}

/**
 * Polished Material 3 Cast / DLNA device picker, direct LAN relay, and queue control dialog.
 * Reusable from EmbeddedPlayerScreen, PlayerOverlayDialog, UpdatesScreen, and MediaDetailScreen.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CastPickerAndQueueDialog(
    onDismiss: () -> Unit,
    onStartRelayForCurrent: (suspend () -> Result<String>)? = null,
    initialQueue: List<CastQueueItem> = emptyList(),
    onCopyText: ((String) -> Unit)? = null,
) {
    val castState by CastSessionManager.state.collectAsState()
    val connectedDirect by CastSessionManager.directCastController.connectedDevice.collectAsState()
    val directState by CastSessionManager.directCastController.sessionState.collectAsState()
    var activeTab by remember {
        mutableIntStateOf(if (castState.connectedDevice != null || connectedDirect != null) 2 else 0)
    }
    val scope = rememberCoroutineScope()
    var localRelayError by remember { mutableStateOf<String?>(null) }
    var showAddCastDialog by remember { mutableStateOf(false) }
    var showDisconnectDialog by remember { mutableStateOf(false) }
    var showDirectDeviceSheet by remember { mutableStateOf(false) }
    var showGoogleDeviceSheet by remember { mutableStateOf(false) }
    var showGoogleQueueSheet by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (initialQueue.isNotEmpty() && castState.queue.isEmpty()) {
            CastSessionManager.enqueue(initialQueue, replace = true)
        }
        if (castState.devices.isEmpty() && !castState.scanning) {
            CastSessionManager.scanDevices()
        }
    }

    if (!showDirectDeviceSheet && !showGoogleDeviceSheet && !showGoogleQueueSheet) {
        val isAnyConnected = castState.connectedDevice != null || connectedDirect != null
        val connectedName = castState.connectedDevice?.name ?: connectedDirect?.name
        AlertDialog(
            onDismissRequest = onDismiss,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        if (isAnyConnected) Icons.Default.CastConnected else Icons.Default.Cast,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = if (isAnyConnected && connectedName != null) {
                            LocaleManager.trOrDefault(
                                "desktop_cast_connected_to",
                                "Connected to %1\$s",
                                connectedName,
                            )
                        } else {
                            stringRes("desktop_cast_lan_url", "Cast / DLNA")
                        },
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier.width(520.dp).heightIn(max = 500.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    PrimaryTabRow(selectedTabIndex = activeTab) {
                        Tab(
                            selected = activeTab == 0,
                            onClick = { activeTab = 0 },
                            text = { Text(stringRes("desktop_cast_devices", "Devices")) },
                        )
                        Tab(
                            selected = activeTab == 1,
                            onClick = { activeTab = 1 },
                            text = { Text("${stringRes("desktop_cast_queue", "Queue")} (${castState.queue.size})") },
                        )
                        Tab(
                            selected = activeTab == 2,
                            onClick = { activeTab = 2 },
                            text = { Text(stringRes("action_cast", "Controls")) },
                        )
                    }

                    if (castState.keptQueue != null && castState.connectedDevice == null) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    stringRes(
                                        "desktop_cast_resume_queue",
                                        "Saved queue ready to resume after reconnecting",
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(onClick = { CastSessionManager.clearQueue() }) {
                                    Text(stringRes("action_reset", "Clear"))
                                }
                            }
                        }
                    }

                    if (activeTab == 0) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                if (castState.scanning) {
                                    stringRes("desktop_cast_scanning", "Scanning network…")
                                } else {
                                    "${castState.devices.size} DLNA · ${castState.directCastDevices.size} Cast"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            OutlinedButton(
                                onClick = { CastSessionManager.scanDevices() },
                                enabled = !castState.scanning,
                            ) {
                                if (castState.scanning) {
                                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(
                                        Icons.Default.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                                Spacer(Modifier.width(6.dp))
                                Text(stringRes("desktop_cast_scan", "Scan"))
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            OutlinedButton(onClick = { showAddCastDialog = true }) {
                                Text(stringRes("action_add", "Add IP"))
                            }
                            OutlinedButton(onClick = { showDirectDeviceSheet = true }) {
                                Text("Cast V2 Sheet")
                            }
                            OutlinedButton(onClick = { showGoogleDeviceSheet = true }) {
                                Text("Google Cast Sheet")
                            }
                            OutlinedButton(onClick = { showGoogleQueueSheet = true }) {
                                Text("Queue Sheet")
                            }
                        }

                        if (castState.devices.isEmpty() && castState.directCastDevices.isEmpty() &&
                            !castState.scanning
                        ) {
                            Text(
                                stringRes("desktop_cast_no_devices", "No DLNA devices found on your local network."),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            if (castState.directCastDevices.isEmpty() && castState.devices.isNotEmpty()) {
                                DlnaPicker(
                                    devices = castState.devices,
                                    connectedEndpoint = castState.connectedDevice?.endpoint,
                                    onSelect = { device ->
                                        if (castState.connectedDevice?.endpoint == device.endpoint) {
                                            CastSessionManager.disconnect()
                                        } else {
                                            CastSessionManager.connect(device)
                                            activeTab = 1
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().heightIn(max = 200.dp),
                                )
                            } else {
                                LazyColumn(
                                    modifier = Modifier.fillMaxWidth().heightIn(max = 200.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    itemsIndexed(
                                        castState.directCastDevices,
                                        key = { _, d -> "cast_${d.id}" },
                                    ) { _, castDev ->
                                        val isConnected = connectedDirect?.id == castDev.id
                                        Surface(
                                            color = if (isConnected) {
                                                MaterialTheme.colorScheme.primaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.surfaceContainerHigh
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    if (isConnected) {
                                                        CastSessionManager.directCastController.disconnect()
                                                    } else {
                                                        CastSessionManager.connectDirect(castDev)
                                                        activeTab = 2
                                                    }
                                                },
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            ) {
                                                Icon(Icons.Default.Cast, contentDescription = null)
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(castDev.name, fontWeight = FontWeight.SemiBold)
                                                    val meta = listOf("Cast V2", castDev.model)
                                                        .filter { it.isNotBlank() }
                                                        .joinToString(" · ")
                                                    Text(
                                                        meta,
                                                        fontSize = 11.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                                if (isConnected) {
                                                    TextButton(onClick = {
                                                        CastSessionManager.directCastController.disconnect()
                                                    }) {
                                                        Text(stringRes("desktop_cast_disconnect", "Disconnect"))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    itemsIndexed(castState.devices, key = { _, d -> d.endpoint }) { _, device ->
                                        val isConnected = castState.connectedDevice?.endpoint == device.endpoint
                                        Surface(
                                            color = if (isConnected) {
                                                MaterialTheme.colorScheme.primaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.surfaceContainerHigh
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    if (isConnected) {
                                                        CastSessionManager.disconnect()
                                                    } else {
                                                        CastSessionManager.connect(device)
                                                        activeTab = 1
                                                    }
                                                },
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            ) {
                                                Icon(Icons.Default.Tv, contentDescription = null)
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(device.name, fontWeight = FontWeight.SemiBold)
                                                    val meta = listOf(device.manufacturer, device.model)
                                                        .filter { it.isNotBlank() }
                                                        .joinToString(" · ")
                                                    if (meta.isNotBlank()) {
                                                        Text(
                                                            meta,
                                                            fontSize = 11.sp,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        )
                                                    }
                                                }
                                                if (isConnected) {
                                                    TextButton(onClick = { CastSessionManager.disconnect() }) {
                                                        Text(stringRes("desktop_cast_disconnect", "Disconnect"))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider()

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                stringRes("desktop_cast_keep_queue", "Keep queue when session drops"),
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f),
                            )
                            Switch(
                                checked = castState.keepQueueOnDrop,
                                onCheckedChange = { CastSessionManager.setKeepQueueOnDrop(it) },
                            )
                        }

                        if (onStartRelayForCurrent != null || castState.relayUrl != null) {
                            Text(
                                stringRes("desktop_cast_lan_url", "Direct LAN URL"),
                                style = MaterialTheme.typography.labelLarge,
                            )
                            val url = castState.relayUrl
                            if (url == null) {
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            localRelayError = null
                                            onStartRelayForCurrent?.invoke()?.onFailure {
                                                localRelayError = it.message
                                            }
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Icon(Icons.Default.Cast, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringRes("desktop_cast_lan_url", "Start LAN Relay"))
                                }
                            } else {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        url,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp,
                                        modifier = Modifier.padding(10.dp),
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { onCopyText?.invoke(url) },
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Icon(
                                            Icons.Default.ContentCopy,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp),
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(stringRes("copy", "Copy"))
                                    }
                                    OutlinedButton(
                                        onClick = { CastSessionManager.stopRelayOnly() },
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Icon(
                                            Icons.Default.Stop,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp),
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(stringRes("action_stop", "Stop"))
                                    }
                                }
                            }
                            localRelayError?.let {
                                Text(it, color = MaterialTheme.colorScheme.error, fontSize = 11.sp)
                            }
                        }
                    } else if (activeTab == 2) {
                        if (connectedDirect != null && castState.connectedDevice == null) {
                            val media = directState?.media
                            val dcStatus = when {
                                directState?.isPlaying == true -> CastPlaybackStatus.PLAYING
                                media != null -> CastPlaybackStatus.PAUSED
                                else -> CastPlaybackStatus.NOTHING_LOADED
                            }
                            val uiQueue = UiCastQueueSnapshot(
                                upcoming = castState.queue.mapIndexed { idx, q ->
                                    CastQueueEntry(
                                        id = if (q.episodeId > 0L) q.episodeId.toInt() else idx + 1,
                                        queueIndex = idx,
                                        episode = q.title,
                                        series = q.subtitle.takeIf { it.isNotBlank() },
                                        imageUrl = q.coverUrl,
                                    )
                                },
                            )
                            Box(modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
                                DirectCastScreen(
                                    state = DirectCastUiState(
                                        deviceName = connectedDirect!!.name,
                                        mediaTitle = media?.title ?: castState.currentItem?.title.orEmpty(),
                                        mediaSubtitle = media?.subtitle ?: castState.currentItem?.subtitle,
                                        imageUrl = media?.imageUrl ?: castState.currentItem?.coverUrl,
                                        status = dcStatus,
                                        positionSeconds = castState.positionSeconds,
                                        durationSeconds = castState.durationSeconds.takeIf { it > 0.0 }
                                            ?: (media?.durationSeconds ?: 0.0),
                                        volume = (directState?.volumeLevel ?: 1.0).toFloat(),
                                        muted = directState?.muted == true,
                                        speed = CastSessionManager.directCastController.playbackSpeed.current,
                                        queue = uiQueue,
                                    ),
                                    onSeek = { pos -> CastSessionManager.directCastController.seek(pos) },
                                    onPrevious = { CastSessionManager.previous() },
                                    onPlayPause = {
                                        if (directState?.isPlaying == true) {
                                            CastSessionManager.directCastController.pause()
                                        } else {
                                            CastSessionManager.directCastController.play()
                                        }
                                    },
                                    onNext = { CastSessionManager.next() },
                                    onVolumeClick = { CastSessionManager.toggleMute() },
                                    onSelectSpeed = { sp ->
                                        CastSessionManager.directCastController.choosePlaybackSpeed(sp)
                                    },
                                    onDisconnect = { CastSessionManager.directCastController.disconnect() },
                                    onShowQueue = { activeTab = 1 },
                                    onMinimize = onDismiss,
                                    onStopVideo = { CastSessionManager.stopPlayback() },
                                )
                            }
                        } else {
                            Box(modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp)) {
                                eu.kanade.tachiyomi.ui.player.cast.CastControlsScreen(
                                    onSeek = { pos -> CastSessionManager.seekTo(pos) },
                                )
                            }
                        }
                        if (castState.connectedDevice != null && castState.directCastDevices.isEmpty()) {
                            eu.kanade.tachiyomi.ui.player.cast.dlna.DlnaCastScreen(
                                state = eu.kanade.tachiyomi.ui.player.cast.dlna.DlnaPlayback.State(
                                    renderer = castState.connectedDevice,
                                    transportState = if (castState.status ==
                                        CastPlaybackStatus.PLAYING
                                    ) {
                                        "PLAYING"
                                    } else {
                                        "PAUSED_PLAYBACK"
                                    },
                                    positionSeconds = castState.positionSeconds,
                                    durationSeconds = castState.durationSeconds,
                                ),
                                onSeek = { pos -> CastSessionManager.seekTo(pos) },
                                onPrevious = { CastSessionManager.previous() },
                                onPlayPause = { CastSessionManager.togglePlayPause() },
                                onNext = { CastSessionManager.next() },
                                onDisconnect = { showDisconnectDialog = true },
                                onShowQueue = { activeTab = 1 },
                                onMinimize = onDismiss,
                                onStopVideo = { CastSessionManager.stopPlayback() },
                            )
                        }
                    } else {
                        // Queue & transport controls tab
                        val current = castState.currentItem
                        if (current != null && (castState.connectedDevice != null || connectedDirect != null)) {
                            val dur = castState.durationSeconds.coerceAtLeast(0.0)
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        current.title,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (current.subtitle.isNotBlank()) {
                                        Text(
                                            current.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    CastSeekBar(
                                        positionSeconds = castState.positionSeconds,
                                        durationSeconds = dur,
                                        enabled = dur > 0.0,
                                        onSeek = { CastSessionManager.seekTo(it) },
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        IconButton(
                                            onClick = { CastSessionManager.previous() },
                                            enabled = castState.currentIndex > 0,
                                        ) { Icon(Icons.Default.SkipPrevious, contentDescription = null) }
                                        IconButton(onClick = { CastSessionManager.togglePlayPause() }) {
                                            Icon(
                                                if (castState.status == CastPlaybackStatus.PLAYING) {
                                                    Icons.Default.Pause
                                                } else {
                                                    Icons.Default.PlayArrow
                                                },
                                                contentDescription = null,
                                            )
                                        }
                                        StopVideoButton(
                                            enabled = castState.status != CastPlaybackStatus.DISCONNECTED,
                                            onClick = { CastSessionManager.stopPlayback() },
                                        )
                                        IconButton(
                                            onClick = { CastSessionManager.next() },
                                            enabled = castState.currentIndex in 0 until castState.queue.lastIndex,
                                        ) { Icon(Icons.Default.SkipNext, contentDescription = null) }
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        IconButton(onClick = { CastSessionManager.toggleMute() }) {
                                            Icon(
                                                if (castState.muted) {
                                                    Icons.AutoMirrored.Filled.VolumeOff
                                                } else {
                                                    Icons.AutoMirrored.Filled.VolumeUp
                                                },
                                                contentDescription = null,
                                            )
                                        }
                                        Slider(
                                            value = castState.volume,
                                            onValueChange = { CastSessionManager.setVolume(it) },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { sp ->
                                            FilterChip(
                                                selected = abs(castState.speed - sp) < 0.01f,
                                                onClick = { CastSessionManager.chooseSpeed(sp) },
                                                label = { Text("${sp}x", fontSize = 11.sp) },
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (castState.queue.isNotEmpty()) {
                            LazyColumn(
                                modifier = Modifier.fillMaxWidth().heightIn(max = 180.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                itemsIndexed(castState.queue, key = { _, item -> item.id }) { idx, item ->
                                    val active = idx == castState.currentIndex
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                if (active) {
                                                    MaterialTheme.colorScheme.primaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.surfaceContainer
                                                },
                                            )
                                            .clickable { CastSessionManager.playQueueIndex(idx) }
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            "${idx + 1}. ${item.title}",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                            modifier = Modifier.weight(1f),
                                        )
                                        IconButton(
                                            onClick = { CastSessionManager.moveQueueItem(idx, idx - 1) },
                                            enabled = idx > 0,
                                            modifier = Modifier.size(28.dp),
                                        ) {
                                            Icon(
                                                Icons.Default.ArrowUpward,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                        IconButton(
                                            onClick = { CastSessionManager.moveQueueItem(idx, idx + 1) },
                                            enabled = idx < castState.queue.lastIndex,
                                            modifier = Modifier.size(28.dp),
                                        ) {
                                            Icon(
                                                Icons.Default.ArrowDownward,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                        IconButton(
                                            onClick = { CastSessionManager.removeFromQueue(idx) },
                                            modifier = Modifier.size(28.dp),
                                        ) {
                                            Icon(
                                                Icons.Default.Delete,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                stringRes("desktop_cast_queue", "Queue is empty"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    castState.errorMessage?.let { err ->
                        Text(err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                if (castState.connectedDevice != null || connectedDirect != null) {
                    OutlinedButton(onClick = { showDisconnectDialog = true }) {
                        Text(stringRes("desktop_cast_disconnect", "Disconnect"))
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) {
                    Text(stringRes("action_close", "Close"))
                }
            },
        )
    }

    if (showAddCastDialog) {
        eu.kanade.tachiyomi.ui.player.cast.components.sheet.AddCastDeviceDialog(
            onAdd = { name, host, port -> CastSessionManager.addDirectCastDevice(name, host, port) },
            onDismiss = { showAddCastDialog = false },
        )
    }

    if (showDisconnectDialog) {
        eu.kanade.tachiyomi.ui.player.cast.components.CastDisconnectDialog(
            deviceName = castState.connectedDevice?.name ?: "Cast",
            onDisconnect = {
                CastSessionManager.disconnect()
                showDisconnectDialog = false
            },
            onDismiss = { showDisconnectDialog = false },
        )
    }

    if (showDirectDeviceSheet) {
        eu.kanade.tachiyomi.ui.player.cast.components.sheet.DirectCastDeviceSheet(
            devices = castState.directCastDevices,
            searching = castState.scanning,
            connectedDeviceId = connectedDirect?.id,
            onSearchAgain = { CastSessionManager.scanDevices() },
            onAddByIp = {
                showDirectDeviceSheet = false
                showAddCastDialog = true
            },
            onOpenControls = {
                showDirectDeviceSheet = false
                activeTab = 2
            },
            onSendVideo = if (castState.queue.isNotEmpty()) {
                { CastSessionManager.playQueueIndex(castState.currentIndex.coerceAtLeast(0)) }
            } else {
                null
            },
            onStopCasting = {
                CastSessionManager.directCastController.disconnect()
                showDirectDeviceSheet = false
            },
            onSelectDevice = { dev ->
                CastSessionManager.connectDirect(dev)
                showDirectDeviceSheet = false
                activeTab = 2
            },
            onDismiss = { showDirectDeviceSheet = false },
        )
    }

    if (showGoogleDeviceSheet) {
        eu.kanade.tachiyomi.ui.player.cast.components.google.GoogleCastSheet(
            onSelectDevice = { dev ->
                CastSessionManager.connectDirect(dev)
                showGoogleDeviceSheet = false
                activeTab = 2
            },
            onOpenControls = {
                showGoogleDeviceSheet = false
                activeTab = 2
            },
            onSendVideo = if (castState.queue.isNotEmpty()) {
                { CastSessionManager.playQueueIndex(castState.currentIndex.coerceAtLeast(0)) }
            } else {
                null
            },
            onDismiss = { showGoogleDeviceSheet = false },
        )
    }

    if (showGoogleQueueSheet) {
        val entries = castState.queue.mapIndexed { idx, item ->
            eu.kanade.tachiyomi.ui.player.cast.components.queue.CastQueueEntry(
                id = if (item.episodeId > 0L) item.episodeId.toInt() else idx + 1,
                queueIndex = idx,
                episode = item.title,
                series = item.subtitle.takeIf { it.isNotBlank() },
                imageUrl = item.coverUrl,
                failed = false,
            )
        }
        val cur = entries.getOrNull(castState.currentIndex)
        val snap = eu.kanade.tachiyomi.ui.player.cast.components.queue.CastQueueSnapshot(
            played = if (castState.currentIndex > 0) entries.take(castState.currentIndex) else emptyList(),
            current = cur,
            upcoming = if (cur != null && castState.currentIndex + 1 < entries.size) {
                entries.drop(castState.currentIndex + 1)
            } else if (cur == null) {
                entries
            } else {
                emptyList()
            },
        )
        eu.kanade.tachiyomi.ui.player.cast.components.google.GoogleCastQueueSheet(
            snapshot = snap,
            onPlay = { idx -> CastSessionManager.playQueueIndex(idx) },
            onRemove = { idx -> CastSessionManager.removeFromQueue(idx) },
            onDismiss = { showGoogleQueueSheet = false },
        )
    }
}
