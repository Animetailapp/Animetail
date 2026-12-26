package eu.kanade.tachiyomi.ui.player.cast.direct

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.net.DatagramPacket
import java.net.InetAddress
import java.net.MulticastSocket
import java.net.SocketTimeoutException
import java.util.Locale

data class DiscoveredCastDevice(
    val id: String,
    val name: String,
    val host: String,
    val port: Int = CastV2Channel.DEFAULT_PORT,
    val model: String = "",
)

/**
 * Pure JVM mDNS discovery for Google Cast devices (`_googlecast._tcp.local.` on `224.0.0.251:5353`).
 */
object CastDeviceDiscovery {
    private const val MDNS_HOST = "224.0.0.251"
    private const val MDNS_PORT = 5353
    private const val SERVICE_NAME = "_googlecast._tcp.local"
    private const val TYPE_PTR = 12
    private const val TYPE_TXT = 16
    private const val TYPE_SRV = 33
    private const val TYPE_A = 1

    suspend fun discover(timeoutMs: Long = 2800L): List<DiscoveredCastDevice> = withContext(Dispatchers.IO) {
        val group = InetAddress.getByName(MDNS_HOST)
        val devices = linkedMapOf<String, DiscoveredCastDevice>()
        val txtByName = mutableMapOf<String, Map<String, String>>()
        val srvByName = mutableMapOf<String, Pair<String, Int>>()
        val ipByHost = mutableMapOf<String, String>()

        runCatching {
            MulticastSocket(MDNS_PORT).use { socket ->
                socket.soTimeout = 250
                socket.reuseAddress = true
                runCatching { socket.joinGroup(group) }
                val query = buildPtrQuery(SERVICE_NAME)
                socket.send(DatagramPacket(query, query.size, group, MDNS_PORT))

                val buf = ByteArray(4096)
                val packet = DatagramPacket(buf, buf.size)
                val deadline = System.currentTimeMillis() + timeoutMs.coerceIn(500L, 10_000L)
                while (System.currentTimeMillis() < deadline) {
                    try {
                        packet.length = buf.size
                        socket.receive(packet)
                    } catch (_: SocketTimeoutException) {
                        continue
                    }
                    parseDnsPacket(
                        data = packet.data,
                        length = packet.length,
                        senderHost = packet.address.hostAddress.orEmpty(),
                        txtByName = txtByName,
                        srvByName = srvByName,
                        ipByHost = ipByHost,
                    )
                }
                runCatching { socket.leaveGroup(group) }
            }
        }

        srvByName.forEach { (instanceName, targetAndPort) ->
            val (targetHost, port) = targetAndPort
            val ip = ipByHost[targetHost.lowercase(Locale.ROOT)] ?: return@forEach
            val txt = txtByName[instanceName].orEmpty()
            val friendly = txt["fn"]?.takeIf { it.isNotBlank() } ?: instanceName.substringBefore('.')
            val id = txt["id"]?.takeIf { it.isNotBlank() } ?: "$ip:$port"
            devices[id] = DiscoveredCastDevice(
                id = id,
                name = friendly,
                host = ip,
                port = if (port in 1..65535) port else CastV2Channel.DEFAULT_PORT,
                model = txt["md"].orEmpty(),
            )
        }
        devices.values.sortedBy { it.name.lowercase(Locale.ROOT) }
    }

    internal fun buildPtrQuery(service: String): ByteArray {
        val out = ByteArrayOutputStream()
        // DNS header: ID=0, Flags=0, QDCOUNT=1, ANCOUNT=0, NSCOUNT=0, ARCOUNT=0
        out.write(byteArrayOf(0, 0, 0, 0, 0, 1, 0, 0, 0, 0, 0, 0))
        service.split('.').filter { it.isNotEmpty() }.forEach { label ->
            val bytes = label.toByteArray(Charsets.UTF_8)
            out.write(bytes.size)
            out.write(bytes)
        }
        out.write(0)
        // QTYPE = PTR (12), QCLASS = IN (1)
        out.write(byteArrayOf(0, TYPE_PTR.toByte(), 0, 1))
        return out.toByteArray()
    }

    private fun parseDnsPacket(
        data: ByteArray,
        length: Int,
        senderHost: String,
        txtByName: MutableMap<String, Map<String, String>>,
        srvByName: MutableMap<String, Pair<String, Int>>,
        ipByHost: MutableMap<String, String>,
    ) {
        if (length < 12) return
        val qdCount = u16(data, 4)
        val anCount = u16(data, 6)
        val nsCount = u16(data, 8)
        val arCount = u16(data, 10)
        var offset = 12

        repeat(qdCount) {
            val (_, next) = readName(data, length, offset) ?: return
            offset = next + 4
            if (offset > length) return
        }

        val totalRecords = anCount + nsCount + arCount
        repeat(totalRecords) {
            val (name, afterName) = readName(data, length, offset) ?: return
            if (afterName + 10 > length) return
            val type = u16(data, afterName)
            val rdLength = u16(data, afterName + 8)
            val rdataStart = afterName + 10
            val rdataEnd = rdataStart + rdLength
            if (rdataEnd > length) return

            when (type) {
                TYPE_TXT -> {
                    val map = mutableMapOf<String, String>()
                    var p = rdataStart
                    while (p < rdataEnd) {
                        val len = data[p].toInt() and 0xFF
                        p++
                        if (p + len > rdataEnd) break
                        val kv = String(data, p, len, Charsets.UTF_8)
                        val eq = kv.indexOf('=')
                        if (eq > 0) map[kv.substring(0, eq)] = kv.substring(eq + 1)
                        p += len
                    }
                    txtByName[name] = map
                }

                TYPE_SRV -> if (rdLength >= 6) {
                    val port = u16(data, rdataStart + 4)
                    val target = readName(data, length, rdataStart + 6)?.first
                    if (target != null) {
                        srvByName[name] = target to port
                        if (senderHost.isNotBlank() && !ipByHost.containsKey(target.lowercase(Locale.ROOT))) {
                            ipByHost[target.lowercase(Locale.ROOT)] = senderHost
                        }
                    }
                }

                TYPE_A -> if (rdLength == 4) {
                    val ip = "${data[rdataStart].toInt() and 0xFF}." +
                        "${data[rdataStart + 1].toInt() and 0xFF}." +
                        "${data[rdataStart + 2].toInt() and 0xFF}." +
                        "${data[rdataStart + 3].toInt() and 0xFF}"
                    ipByHost[name.lowercase(Locale.ROOT)] = ip
                }
            }
            offset = rdataEnd
        }
    }

    private fun u16(data: ByteArray, idx: Int): Int =
        ((data[idx].toInt() and 0xFF) shl 8) or (data[idx + 1].toInt() and 0xFF)

    private fun readName(data: ByteArray, length: Int, start: Int): Pair<String, Int>? {
        val labels = mutableListOf<String>()
        var idx = start
        var jumped = false
        var returnOffset = start
        var safety = 0
        while (idx < length && safety++ < 64) {
            val len = data[idx].toInt() and 0xFF
            if (len == 0) {
                if (!jumped) returnOffset = idx + 1
                return labels.joinToString(".") to returnOffset
            }
            if ((len and 0xC0) == 0xC0) {
                if (idx + 1 >= length) return null
                if (!jumped) returnOffset = idx + 2
                idx = ((len and 0x3F) shl 8) or (data[idx + 1].toInt() and 0xFF)
                jumped = true
                continue
            }
            idx++
            if (idx + len > length) return null
            labels.add(String(data, idx, len, Charsets.UTF_8))
            idx += len
        }
        return null
    }
}
