package eu.kanade.tachiyomi.ui.player.cast

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import eu.kanade.tachiyomi.animesource.model.HttpServer
import eu.kanade.tachiyomi.animesource.model.Video
import eu.kanade.tachiyomi.animesource.online.AnimeHttpSource
import eu.kanade.tachiyomi.ui.player.cache.VideoCacheProxy
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat
import java.io.IOException
import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface

/**
 * A cast receiver fetches the video itself, without the headers the host expects and without
 * access to the phone's loopback, so videos are sent through a proxy on the local network.
 */
object CastVideoUrl {

    private var sourceServer: HttpServer? = null

    /**
     * URL of [video] through the cast proxy, which adds [video]'s headers or the ones of [source],
     * or null when it isn't a web URL or the phone isn't on a local network the device can reach.
     */
    fun proxied(context: Context, video: Video, source: AnimeHttpSource?): String? {
        val playable = withSourceServer(video, source) ?: return null
        if (!playable.videoUrl.startsWith("http")) return null
        val lanAddress = localIpAddress(context) ?: return null
        return VideoCacheProxy.castProxy(context, lanAddress)
            .proxyUrl(playable.videoUrl, requiredHeaders = playable.headers ?: source?.headers)
    }

    /** Stops the servers started for casting, once the session ends. */
    @Synchronized
    fun stop() {
        sourceServer?.stop()
        sourceServer = null
        VideoCacheProxy.stopCastProxy()
    }

    // Some sources serve their videos from a server of their own on the phone. The player starts it
    // for what it plays; a video cast from elsewhere needs it started here.
    @Synchronized
    private fun withSourceServer(video: Video, source: AnimeHttpSource?): Video? {
        if (!video.usesHttpServer()) return video
        val server = source?.createHttpServer() ?: return null
        sourceServer?.takeIf { it !== server }?.stop()
        return try {
            if (!server.isAlive) server.start()
            sourceServer = server
            video.copyHttpServer(server.listeningPort)
        } catch (e: IOException) {
            logcat(LogPriority.ERROR, e) { "Couldn't start the source's server for casting" }
            null
        }
    }

    /**
     * The phone's address on the local network a cast device can reach. A VPN or mobile data can
     * also hold an IPv4 address, which the cast device can't reach.
     */
    fun localIpAddress(context: Context): String? {
        val connectivity = context.getSystemService(ConnectivityManager::class.java)
        val localNetworkAddress = connectivity?.allNetworks.orEmpty()
            .filter { network ->
                val capabilities = connectivity?.getNetworkCapabilities(network) ?: return@filter false
                capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                    capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
            }
            .flatMap { connectivity?.getLinkProperties(it)?.linkAddresses.orEmpty() }
            .map { it.address }
            .firstOrNull(::isUsableAddress)
        return (localNetworkAddress ?: interfaceAddress())?.hostAddress
    }

    private fun interfaceAddress(): InetAddress? = try {
        NetworkInterface.getNetworkInterfaces().asSequence()
            .filter { it.isUp && !it.isLoopback && !it.isVirtual }
            .flatMap { it.inetAddresses.asSequence() }
            .firstOrNull(::isUsableAddress)
    } catch (e: Exception) {
        logcat(LogPriority.DEBUG, e) { "Couldn't get the local IP address" }
        null
    }

    private fun isUsableAddress(address: InetAddress) = address is Inet4Address && !address.isLoopbackAddress
}
