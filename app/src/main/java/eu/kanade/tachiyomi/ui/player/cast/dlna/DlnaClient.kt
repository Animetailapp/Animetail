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

internal data class DlnaRenderer(
    val name: String,
    val endpoint: HttpUrl,
    val service: String,
    val model: String,
    val manufacturer: String,
)

internal object DlnaClient {
    private const val RENDERER = "urn:schemas-upnp-org:device:MediaRenderer:1"
    private const val AV_TRANSPORT = "urn:schemas-upnp-org:service:AVTransport:"
    private const val SSDP_HOST = "239.255.255.250"
    private const val SSDP_PORT = 1900
    private const val MAX_DESCRIPTION_BYTES = 256L * 1024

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
                        val type = headers["st"].orEmpty()
                        if (type != "upnp:rootdevice" && !type.contains(":device:MediaRenderer:", ignoreCase = true) &&
                            !type.startsWith(AV_TRANSPORT, ignoreCase = true)
                        ) {
                            continue
                        }
                        val location = headers["location"]?.toHttpUrlOrNull() ?: continue
                        // Keep description and control requests on the responding device.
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
        locations.map { location ->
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
                        if (service.startsWith(AV_TRANSPORT) &&
                            service.removePrefix(AV_TRANSPORT).toIntOrNull() != null
                        ) {
                            val endpoint = control.takeIf(String::isNotBlank)?.let(baseUrl::resolve)
                            if (endpoint?.host == location.host && endpoint.isDeviceUrl()) {
                                return DlnaRenderer(name, endpoint, service, model, manufacturer)
                            }
                        }
                    }
                }
            }
            return null
        }
    }

    suspend fun load(renderer: DlnaRenderer, url: String, mimeType: String) {
        val metadata = """
            <DIDL-Lite xmlns="urn:schemas-upnp-org:metadata-1-0/DIDL-Lite/"
                xmlns:dc="http://purl.org/dc/elements/1.1/" xmlns:upnp="urn:schemas-upnp-org:metadata-1-0/upnp/">
              <item id="0" parentID="-1" restricted="1">
                <dc:title>Animetail</dc:title>
                <upnp:class>object.item.videoItem</upnp:class>
                <res protocolInfo="http-get:*:${xml(mimeType)}:*">${xml(url)}</res>
              </item>
            </DIDL-Lite>
        """.trimIndent()
        command(
            renderer,
            "SetAVTransportURI",
            "<CurrentURI>${xml(url)}</CurrentURI><CurrentURIMetaData>${xml(metadata)}</CurrentURIMetaData>",
        )
    }

    suspend fun play(renderer: DlnaRenderer) = command(renderer, "Play", "<Speed>1</Speed>")
    suspend fun pause(renderer: DlnaRenderer) = command(renderer, "Pause")
    suspend fun stop(renderer: DlnaRenderer) = command(renderer, "Stop")

    suspend fun contentType(url: String): String {
        val request = Request.Builder().url(url).head().build()
        val response = client.newCall(request).awaitSuccess()
        return response.use {
            it.header("Content-Type")?.substringBefore(';')?.trim()
                ?.takeUnless { mime -> mime.isBlank() || mime.equals("application/octet-stream", ignoreCase = true) }
                ?: "video/mp4"
        }
    }

    private suspend fun command(renderer: DlnaRenderer, action: String, arguments: String = "") {
        val body = """
            <?xml version="1.0" encoding="utf-8"?>
            <s:Envelope xmlns:s="http://schemas.xmlsoap.org/soap/envelope/"
                s:encodingStyle="http://schemas.xmlsoap.org/soap/encoding/">
              <s:Body>
                <u:$action xmlns:u="${renderer.service}"><InstanceID>0</InstanceID>$arguments</u:$action>
              </s:Body>
            </s:Envelope>
        """.trimIndent()
        val request = Request.Builder().url(renderer.endpoint)
            .header("SOAPACTION", "\"${renderer.service}#$action\"")
            .post(body.toRequestBody("text/xml; charset=utf-8".toMediaType()))
            .build()
        client.newCall(request).awaitSuccess().close()
    }

    private fun HttpUrl.isDeviceUrl() = !isHttps && username.isEmpty() && password.isEmpty()

    private fun xml(value: String) = value.replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")
}
