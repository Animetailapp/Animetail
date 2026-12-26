package eu.kanade.tachiyomi.util.system

import android.content.Context
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow

data class NetworkState(
    val isConnected: Boolean,
    val isValidated: Boolean,
    val isWifi: Boolean,
    val isUnmetered: Boolean,
) {
    val isOnline: Boolean = isConnected && isValidated
}

fun Context?.activeNetworkState(): NetworkState {
    val online = isOnline()
    return NetworkState(
        isConnected = online,
        isValidated = online,
        isWifi = online,
        isUnmetered = online,
    )
}

fun Context?.networkStateFlow(): Flow<NetworkState> = flow {
    while (true) {
        emit(activeNetworkState())
        delay(5_000L)
    }
}.distinctUntilChanged()
