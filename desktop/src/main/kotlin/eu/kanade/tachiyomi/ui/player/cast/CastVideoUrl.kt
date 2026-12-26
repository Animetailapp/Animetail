package eu.kanade.tachiyomi.ui.player.cast

import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface

/**
 * Pure JVM LAN IPv4 discovery helper matching Android's `CastVideoUrl`.
 */
object CastVideoUrl {
    /**
     * Returns the host's first usable non-loopback IPv4 address reachable by cast receivers on the LAN.
     */
    fun localIpAddress(): String? = runCatching {
        NetworkInterface.getNetworkInterfaces()
            ?.asSequence()
            ?.filter { it.isUp && !it.isLoopback && !it.isVirtual }
            ?.flatMap { it.inetAddresses.asSequence() }
            ?.firstOrNull(::isUsableAddress)
            ?.hostAddress
    }.getOrNull()

    private fun isUsableAddress(address: InetAddress): Boolean =
        address is Inet4Address && !address.isLoopbackAddress && !address.isLinkLocalAddress
}
