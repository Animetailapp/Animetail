package eu.kanade.tachiyomi.ui.player.cast.dlna

import android.content.Context
import android.net.wifi.WifiManager
import android.os.SystemClock
import android.util.Xml
import eu.kanade.tachiyomi.network.await
import eu.kanade.tachiyomi.network.awaitSuccess
import eu.kanade.tachiyomi.ui.player.cast.CastVideoUrl
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserException
import java.io.IOException
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.SocketTimeoutException
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

internal data class DlnaRenderer(
    val name: String,
    val endpoint: HttpUrl,
    val service: String,
    val model: String,
    val manufacturer: String,
    /** The renderer's RenderingControl service, absent when it can't change its volume. */
    val volumeControl: DlnaService? = null,
)

/** A UPnP service of a renderer: where its SOAP actions go and the type they are addressed to. */
internal data class DlnaService(val endpoint: HttpUrl, val type: String)

internal object DlnaClient {
    private const val RENDERER = "urn:schemas-upnp-org:device:MediaRenderer:1"
    private const val AV_TRANSPORT = "urn:schemas-upnp-org:service:AVTransport:"
    private const val RENDERING_CONTROL = "urn:schemas-upnp-org:service:RenderingControl:"
    private const val SSDP_HOST = "239.255.255.250"
    private const val SSDP_PORT = 1900
    private const val MAX_DESCRIPTION_BYTES = 256L * 1024
    private const val MAX_MISSED_SCANS = 2
    private const val VOLUME_STEPS = 100f

    @Volatile
    private var lastKnownDevices: List<DlnaRenderer> = emptyList()

    @Volatile
    private var missedScans = 0

    private val client = OkHttpClient.Builder()
        .proxy(Proxy.NO_PROXY)
        .followRedirects(false)
        .callTimeout(5, TimeUnit.SECONDS)
        .build()

    suspend fun discover(context: Context): List<DlnaRenderer> = coroutineScope {
        val locations = withContext(Dispatchers.IO) {
            val address = CastVideoUrl.localIpAddress(context) ?: return@withContext emptyList()
            val lock = context.applicationContext.getSystemService(WifiManager::class.java)
                ?.createMulticastLock("animetail_dlna")
            lock?.acquire()
            try {
                DatagramSocket(InetSocketAddress(address, 0)).use { socket ->
                    socket.soTimeout = 200
                    val target = InetAddress.getByName(SSDP_HOST)
                    // Some renderers answer their service type or the general search only.
                    for (searchType in listOf(RENDERER, "${AV_TRANSPORT}1", "ssdp:all")) {
                        val request = listOf(
                            "M-SEARCH * HTTP/1.1",
                            "HOST: $SSDP_HOST:$SSDP_PORT",
                            "MAN: \"ssdp:discover\"",
                            "MX: 2",
                            "ST: $searchType",
                            "",
                            "",
                        ).joinToString("\r\n").toByteArray(Charsets.US_ASCII)
                        socket.send(DatagramPacket(request, request.size, target, SSDP_PORT))
                    }
                    val locations = linkedSetOf<HttpUrl>()
                    val packet = DatagramPacket(ByteArray(8192), 8192)
                    val deadline = SystemClock.elapsedRealtime() + 3200
                    while (SystemClock.elapsedRealtime() < deadline && locations.size < 24) {
                        ensureActive()
                        try {
                            packet.length = packet.data.size
                            socket.receive(packet)
                        } catch (_: SocketTimeoutException) {
                            continue
                        }
                        val reply = String(packet.data, packet.offset, packet.length, Charsets.US_ASCII)
                        val headers = reply.lineSequence().drop(1).mapNotNull { line ->
                            val separator = line.indexOf(':')
                            if (separator <
                                0
                            ) {
                                null
                            } else {
                                line.substring(0, separator).lowercase() to
                                    line.substring(separator + 1).trim()
                            }
                        }.toMap()
                        val location = headers["location"]?.toHttpUrlOrNull() ?: continue
                        // Renderers differ in which ST values they return, so identify them from
                        // the device description while keeping requests on the responding device.
                        if (location.host == packet.address.hostAddress && location.isDeviceUrl()) {
                            locations.add(location)
                        }
                    }
                    locations.toList()
                }
            } finally {
                lock?.release()
            }
        }
        val discovered = locations.map { location ->
            async(Dispatchers.IO) {
                try {
                    describe(location)
                } catch (_: IOException) {
                    null
                } catch (_: XmlPullParserException) {
                    null
                }
            }
        }.awaitAll().filterNotNull().distinctBy { it.endpoint }.sortedBy { it.name.lowercase() }

        synchronized(this) {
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

    private suspend fun describe(location: HttpUrl): DlnaRenderer? {
        client.newCall(Request.Builder().url(location).build()).await().use { response ->
            if (!response.isSuccessful) return null
            val source = response.body.source()
            if (source.request(MAX_DESCRIPTION_BYTES + 1)) return null
            val parser = Xml.newPullParser()
            parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, true)
            parser.setInput(source.inputStream(), null)
            var name = location.host
            var model = ""
            var manufacturer = ""
            var baseUrl = location
            var service = ""
            var control = ""
            var serviceDepth = 0
            var renderer: DlnaRenderer? = null
            var volumeControl: DlnaService? = null
            while (parser.next() != XmlPullParser.END_DOCUMENT) {
                when (parser.eventType) {
                    XmlPullParser.START_TAG -> when (parser.name) {
                        "friendlyName" -> name = parser.nextText().trim().ifBlank { name }

                        "modelName" -> model = parser.nextText().trim().ifBlank { model }

                        "modelNumber" -> {
                            val number = parser.nextText().trim()
                            if (model.isBlank() || number.startsWith("AFT", ignoreCase = true)) model = number
                        }

                        "URLBase" -> {
                            val advertised = parser.nextText().trim().toHttpUrlOrNull()
                            if (advertised?.host == location.host && advertised.isDeviceUrl()) baseUrl = advertised
                        }

                        "manufacturer" -> manufacturer = parser.nextText().trim()

                        "service" -> {
                            serviceDepth = parser.depth
                            service = ""
                            control = ""
                        }

                        "serviceType" -> if (serviceDepth != 0) service = parser.nextText().trim()

                        "controlURL" -> if (serviceDepth != 0) control = parser.nextText().trim()
                    }

                    XmlPullParser.END_TAG -> if (parser.name == "service" && parser.depth == serviceDepth) {
                        serviceDepth = 0
                        val endpoint = control.takeIf(String::isNotBlank)?.let(baseUrl::resolve)
                            ?.takeIf { it.host == location.host && it.isDeviceUrl() }
                        if (endpoint != null && renderer == null && service.isAvTransport()) {
                            renderer = DlnaRenderer(name, endpoint, service, model, manufacturer)
                        }
                        if (endpoint != null && volumeControl == null && service.startsWith(RENDERING_CONTROL)) {
                            volumeControl = DlnaService(endpoint, service)
                        }
                    }
                }
            }
            return renderer?.copy(volumeControl = volumeControl)
        }
    }

    private fun String.isAvTransport() =
        startsWith(AV_TRANSPORT) && removePrefix(AV_TRANSPORT).toIntOrNull() != null

    suspend fun load(renderer: DlnaRenderer, url: String, mimeType: String, title: String) {
        soap(
            renderer,
            "SetAVTransportURI",
            "<CurrentURI>${xml(
                url,
            )}</CurrentURI><CurrentURIMetaData>${xml(metadata(url, mimeType, title))}</CurrentURIMetaData>",
        )
    }

    /** Tells the renderer which video to play when the current one ends, for a gapless switch. */
    suspend fun setNext(renderer: DlnaRenderer, url: String, mimeType: String, title: String) {
        soap(
            renderer,
            "SetNextAVTransportURI",
            "<NextURI>${xml(url)}</NextURI><NextURIMetaData>${xml(metadata(url, mimeType, title))}</NextURIMetaData>",
        )
    }

    /** Takes back the video announced with [setNext]. */
    suspend fun clearNext(renderer: DlnaRenderer) =
        soap(renderer, "SetNextAVTransportURI", "<NextURI></NextURI><NextURIMetaData></NextURIMetaData>")

    // Renderers only play at normal speed: a Play with another one is TV trick-play, not a speed change.
    suspend fun play(renderer: DlnaRenderer) = soap(renderer, "Play", "<Speed>1</Speed>")

    suspend fun pause(renderer: DlnaRenderer) = soap(renderer, "Pause")
    suspend fun stop(renderer: DlnaRenderer) = soap(renderer, "Stop")

    suspend fun seek(renderer: DlnaRenderer, seconds: Double) {
        val total = seconds.toLong().coerceAtLeast(0)
        val target = "%d:%02d:%02d".format(total / 3600, total / 60 % 60, total % 60)
        soap(renderer, "Seek", "<Unit>REL_TIME</Unit><Target>$target</Target>")
    }

    data class Position(
        val state: String,
        val positionSeconds: Double?,
        val durationSeconds: Double?,
        /** The address of the video that plays, which changes when the renderer moves on to the next one. */
        val trackUri: String?,
    )

    suspend fun position(renderer: DlnaRenderer): Position {
        val transport = soap(renderer, "GetTransportInfo")
        val position = soap(renderer, "GetPositionInfo")
        return Position(
            transport.tagValue("CurrentTransportState") ?: "UNKNOWN",
            position.tagValue("RelTime")?.clockSeconds(),
            position.tagValue("TrackDuration")?.clockSeconds(),
            position.tagValue("TrackURI")?.let(::unescapeXml),
        )
    }

    /** The renderer's transport state, such as PLAYING or TRANSITIONING. */
    suspend fun transportState(renderer: DlnaRenderer): String =
        soap(renderer, "GetTransportInfo").tagValue("CurrentTransportState") ?: "UNKNOWN"

    /** The renderer's volume from 0 to 1, or null when it has no volume control or doesn't answer. */
    suspend fun volume(renderer: DlnaRenderer): Float? {
        val answer = rendering(renderer, "GetVolume") ?: return null
        return answer.tagValue("CurrentVolume")?.toIntOrNull()?.let { it / VOLUME_STEPS }
    }

    suspend fun setVolume(renderer: DlnaRenderer, volume: Float) {
        val percent = (volume * VOLUME_STEPS).roundToInt().coerceIn(0, VOLUME_STEPS.toInt())
        rendering(renderer, "SetVolume", "<DesiredVolume>$percent</DesiredVolume>")
    }

    suspend fun isMuted(renderer: DlnaRenderer): Boolean? {
        val answer = rendering(renderer, "GetMute") ?: return null
        return answer.tagValue("CurrentMute")?.let { it == "1" || it.equals("true", ignoreCase = true) }
    }

    suspend fun setMuted(renderer: DlnaRenderer, muted: Boolean) {
        rendering(renderer, "SetMute", "<DesiredMute>${if (muted) 1 else 0}</DesiredMute>")
    }

    /** Whether two renderer-reported addresses are the same, whichever way they escape XML. */
    fun sameUri(first: String?, second: String?): Boolean =
        first != null && second != null && unescapeXml(first) == unescapeXml(second)

    private suspend fun rendering(renderer: DlnaRenderer, action: String, arguments: String = ""): String? {
        val service = renderer.volumeControl ?: return null
        return soap(service.endpoint, service.type, action, "<Channel>Master</Channel>$arguments")
    }

    suspend fun contentType(url: String): String {
        val request = Request.Builder().url(url).head().build()
        return client.newCall(request).awaitSuccess().use {
            it.header("Content-Type")?.substringBefore(';')?.trim()
                ?.takeUnless { mime -> mime.isBlank() || mime.equals("application/octet-stream", ignoreCase = true) }
                ?: "video/mp4"
        }
    }

    private suspend fun soap(renderer: DlnaRenderer, action: String, arguments: String = ""): String =
        soap(renderer.endpoint, renderer.service, action, arguments)

    private suspend fun soap(endpoint: HttpUrl, service: String, action: String, arguments: String): String {
        val body = """
            <?xml version="1.0" encoding="utf-8"?>
            <s:Envelope xmlns:s="http://schemas.xmlsoap.org/soap/envelope/"
                s:encodingStyle="http://schemas.xmlsoap.org/soap/encoding/">
              <s:Body>
                <u:$action xmlns:u="$service"><InstanceID>0</InstanceID>$arguments</u:$action>
              </s:Body>
            </s:Envelope>
        """.trimIndent()
        val request = Request.Builder().url(endpoint)
            .header("SOAPACTION", "\"$service#$action\"")
            .post(body.toRequestBody("text/xml; charset=utf-8".toMediaType()))
            .build()
        return client.newCall(request).await().use { response ->
            val answer = response.body.string()
            if (!response.isSuccessful) {
                throw DlnaSoapException(action, response.code, DlnaSoapException.errorCodeOf(answer))
            }
            answer
        }
    }

    private fun String.tagValue(tag: String) =
        Regex(
            "<(?:\\w+:)?$tag>(.*?)</(?:\\w+:)?$tag>",
            RegexOption.DOT_MATCHES_ALL,
        ).find(this)?.groupValues?.get(1)?.trim()

    /** Renderers report times as H+:MM:SS, with optional fractions; "NOT_IMPLEMENTED" otherwise. */
    private fun String.clockSeconds(): Double? {
        val parts = split(':').takeIf { it.size == 3 } ?: return null
        val (hours, minutes, seconds) = parts.map { it.toDoubleOrNull() ?: return null }
        return hours * 3600 + minutes * 60 + seconds
    }

    private fun metadata(url: String, mimeType: String, title: String): String {
        val protocolInfo = xml(DlnaContentFeatures.protocolInfo(mimeType))
        return """
        <DIDL-Lite xmlns="urn:schemas-upnp-org:metadata-1-0/DIDL-Lite/"
            xmlns:dc="http://purl.org/dc/elements/1.1/" xmlns:upnp="urn:schemas-upnp-org:metadata-1-0/upnp/">
          <item id="0" parentID="-1" restricted="1">
            <dc:title>${xml(title)}</dc:title>
            <upnp:class>object.item.videoItem</upnp:class>
            <res protocolInfo="$protocolInfo">${xml(url)}</res>
          </item>
        </DIDL-Lite>
        """.trimIndent()
    }

    private fun unescapeXml(value: String) = value.replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&apos;", "'")
        .replace("&amp;", "&")

    private fun HttpUrl.isDeviceUrl() = !isHttps && username.isEmpty() && password.isEmpty()

    private fun xml(value: String) = value.replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")
}
