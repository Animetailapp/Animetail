package eu.kanade.tachiyomi.ui.player.cast

import com.google.android.gms.cast.framework.media.RemoteMediaClient
import com.google.android.gms.common.api.PendingResult
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

internal suspend fun PendingResult<RemoteMediaClient.MediaChannelResult>.awaitResult() =
    suspendCancellableCoroutine { continuation -> setResultCallback { continuation.resume(it) } }
