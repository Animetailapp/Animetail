package eu.kanade.tachiyomi.ui.player.cast.components.google

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.google.android.gms.cast.framework.CastContext
import eu.kanade.tachiyomi.ui.player.cast.components.volume.CastVolumeSheet
import kotlinx.coroutines.delay

/** The Google Cast device's volume, read again while the sheet is open since its remote can change it. */
@Composable
internal fun GoogleCastVolumeSheet(castContext: CastContext, onDismiss: () -> Unit) {
    val session = castContext.sessionManager.currentCastSession
    var volume by remember { mutableFloatStateOf(session?.volume?.toFloat() ?: 1f) }
    var muted by remember { mutableStateOf(session?.isMute == true) }
    LaunchedEffect(session) {
        while (session != null) {
            volume = session.volume.toFloat()
            muted = session.isMute
            delay(DEVICE_REFRESH_MS)
        }
    }
    CastVolumeSheet(
        deviceName = session?.castDevice?.friendlyName.orEmpty(),
        volume = volume,
        muted = muted,
        onVolumeChange = {
            volume = it
            session?.volume = it.toDouble()
        },
        onMuteChange = {
            muted = it
            session?.isMute = it
        },
        onDismiss = onDismiss,
    )
}

private const val DEVICE_REFRESH_MS = 2_000L
