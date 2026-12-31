package eu.kanade.tachiyomi.data.watchparty.connection

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat
import java.io.Closeable
import kotlin.coroutines.resume

/** Announces rooms in the local network and finds those of others, without any server. */
class LanRooms(context: Context) {
    private val nsdManager = context.getSystemService(Context.NSD_SERVICE) as NsdManager
    private val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager

    /** Lets the devices of the network find the room until it's closed. */
    fun announce(invitation: RoomInvitation, lanPort: Int): Closeable {
        val service = NsdServiceInfo().apply {
            serviceName = "Animetail-${invitation.roomId.take(8)}"
            serviceType = SERVICE_TYPE
            port = lanPort
            setAttribute(ROOM_ID, invitation.roomId)
            setAttribute(NAME, invitation.name)
            setAttribute(NEEDS_PASSWORD, if (invitation.needsPassword) "1" else "0")
        }
        val listener = object : NsdManager.RegistrationListener {
            override fun onServiceRegistered(serviceInfo: NsdServiceInfo) = Unit
            override fun onServiceUnregistered(serviceInfo: NsdServiceInfo) = Unit
            override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) = Unit
            override fun onRegistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                logcat(LogPriority.WARN) { "The watch party can't be announced ($errorCode)" }
            }
        }
        nsdManager.registerService(service, NsdManager.PROTOCOL_DNS_SD, listener)
        return Closeable { runCatching { nsdManager.unregisterService(listener) } }
    }

    /** Where the host of [roomId] is now, null when it isn't announced in this network. */
    suspend fun addressOf(roomId: String): LanAddress? = withTimeoutOrNull(SEARCH_TIMEOUT_MILLIS) {
        find().mapNotNull { rooms -> rooms.find { it.roomId == roomId }?.lan }.first()
    }

    /** The rooms of the network, for as long as it's collected. */
    fun find(): Flow<List<RoomInvitation>> = callbackFlow {
        val multicastLock = wifiManager?.createMulticastLock("animetail_watch_party")?.apply {
            setReferenceCounted(false)
            runCatching { acquire() }
        }
        val rooms = mutableMapOf<String, RoomInvitation>()
        val announced = mutableSetOf<String>()
        val resolving = Mutex()
        trySend(emptyList())
        val listener = object : NsdManager.DiscoveryListener {
            override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                synchronized(rooms) { announced += serviceInfo.serviceName }
                launch {
                    val room = resolving.withLock { resolve(serviceInfo) } ?: return@launch
                    synchronized(rooms) {
                        // It may have closed meanwhile.
                        if (serviceInfo.serviceName !in announced) return@launch
                        rooms[serviceInfo.serviceName] = room
                        trySend(rooms.values.distinctBy(RoomInvitation::roomId))
                    }
                }
            }

            override fun onServiceLost(serviceInfo: NsdServiceInfo) {
                synchronized(rooms) {
                    announced -= serviceInfo.serviceName
                    rooms -= serviceInfo.serviceName
                    trySend(rooms.values.distinctBy(RoomInvitation::roomId))
                }
            }

            override fun onDiscoveryStarted(serviceType: String) = Unit
            override fun onDiscoveryStopped(serviceType: String) = Unit
            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                logcat(LogPriority.WARN) { "Watch parties can't be searched for ($errorCode)" }
            }
        }
        nsdManager.discoverServices(SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener)
        awaitClose {
            runCatching { nsdManager.stopServiceDiscovery(listener) }
            multicastLock?.takeIf { it.isHeld }?.release()
        }
    }

    // Older versions of Android resolve a single service at a time.
    @Suppress("DEPRECATION")
    private suspend fun resolve(found: NsdServiceInfo): RoomInvitation? {
        val service = withTimeoutOrNull(RESOLVE_TIMEOUT_MILLIS) {
            suspendCancellableCoroutine { continuation: CancellableContinuation<NsdServiceInfo?> ->
                val listener = object : NsdManager.ResolveListener {
                    override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                        if (continuation.isActive) continuation.resume(null)
                    }

                    override fun onServiceResolved(serviceInfo: NsdServiceInfo) {
                        if (continuation.isActive) continuation.resume(serviceInfo)
                    }
                }
                nsdManager.resolveService(found, listener)
            }
        } ?: return null
        fun attribute(key: String) = service.attributes[key]?.decodeToString()
        return RoomInvitation(
            roomId = attribute(ROOM_ID) ?: return null,
            name = attribute(NAME)?.let(RoomInvitation::cleanedName) ?: return null,
            lan = LanAddress(service.host?.hostAddress ?: return null, service.port),
            needsPassword = attribute(NEEDS_PASSWORD) == "1",
        )
    }

    private companion object {
        const val SERVICE_TYPE = "_animetail-party._tcp"
        const val ROOM_ID = "id"
        const val NAME = "name"
        const val NEEDS_PASSWORD = "pw"
        const val SEARCH_TIMEOUT_MILLIS = 5_000L
        const val RESOLVE_TIMEOUT_MILLIS = 5_000L
    }
}
