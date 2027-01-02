package eu.kanade.tachiyomi.data.watchparty.connection

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import androidx.core.content.getSystemService
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.withTimeoutOrNull
import java.io.Closeable

/**
 * Tells when this device moves to another network, as the connections of the previous one may take long to notice.
 *
 * @param onMoved is called from a thread of the system.
 */
internal class NetworkChanges(context: Context, private val onMoved: () -> Unit) : Closeable {
    private val connectivityManager = context.getSystemService<ConnectivityManager>()
    private val arrivals = Channel<Unit>(Channel.CONFLATED)

    private val callback = object : ConnectivityManager.NetworkCallback() {
        private var current: Network? = null
        private var hasStarted = false

        override fun onAvailable(network: Network) {
            val isAnother = hasStarted && network != current
            current = network
            hasStarted = true
            if (!isAnother) return
            arrivals.trySend(Unit)
            onMoved()
        }

        override fun onLost(network: Network) {
            if (network == current) current = null
        }
    }

    init {
        connectivityManager?.registerDefaultNetworkCallback(callback)
    }

    /** Waits for [millis], or less if a network arrives meanwhile. */
    suspend fun waitUpTo(millis: Long) {
        withTimeoutOrNull(millis) { arrivals.receive() }
    }

    override fun close() {
        connectivityManager?.unregisterNetworkCallback(callback)
    }
}
