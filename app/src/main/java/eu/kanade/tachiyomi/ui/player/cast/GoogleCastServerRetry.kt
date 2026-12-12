package eu.kanade.tachiyomi.ui.player.cast

import android.content.Context
import com.google.android.gms.cast.MediaError
import com.google.android.gms.cast.MediaInfo
import com.google.android.gms.cast.MediaLoadRequestData
import com.google.android.gms.cast.MediaQueueItem
import com.google.android.gms.cast.MediaStatus
import com.google.android.gms.cast.framework.media.RemoteMediaClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import logcat.LogPriority
import mihon.app.di.appGraph
import tachiyomi.core.common.util.lang.withUIContext
import tachiyomi.core.common.util.system.logcat

/**
 * Sends an episode the Google Cast device couldn't play again, with a fresh link and then from
 * other servers, in its place in the queue. Queued links from hosters like MEGA often expire before the device gets to them.
 */
internal class GoogleCastServerRetry(
    context: Context,
    private val client: RemoteMediaClient,
    private val scope: CoroutineScope,
) : RemoteMediaClient.Callback() {

    private val preferences = context.appGraph.playerPreferences
    private val sender by lazy { EpisodeCastSender(context.applicationContext) }
    private val handledItemIds = mutableSetOf<Int>()

    // MediaError doesn't name the item, so the one that failed is told by which never played.
    private var trackedItemId: Int? = null
    private var trackedItemPlayed = false
    private var skippedUnplayedItemId: Int? = null

    override fun onStatusUpdated() {
        val status = client.mediaStatus ?: return
        val currentItemId = status.currentItemId
        if (currentItemId != trackedItemId) {
            skippedUnplayedItemId = trackedItemId.takeUnless { trackedItemPlayed }
            trackedItemId = currentItemId
            trackedItemPlayed = false
        }
        if (status.playerState == MediaStatus.PLAYER_STATE_PLAYING) trackedItemPlayed = true
        // A video loaded on its own ends in an IDLE/ERROR status.
        if (status.playerState == MediaStatus.PLAYER_STATE_IDLE &&
            status.idleReason == MediaStatus.IDLE_REASON_ERROR
        ) {
            onItemFailed(currentItemId)
        }
    }

    // In a queue the receiver skips a failed video on its own, so only this error reports it.
    override fun onMediaError(error: MediaError) {
        if (error.type != MediaError.ERROR_TYPE_LOAD_FAILED && error.type != MediaError.ERROR_TYPE_ERROR) return
        val failedItemId = skippedUnplayedItemId ?: trackedItemId.takeUnless { trackedItemPlayed } ?: return
        skippedUnplayedItemId = null
        onItemFailed(failedItemId)
    }

    private fun onItemFailed(itemId: Int) {
        if (!handledItemIds.add(itemId)) return
        val episodeId = CastProgressSync.episodeId(mediaOf(itemId)?.customData)
        if (episodeId == null || !preferences.castRetryOtherServer().get()) {
            GoogleCastQueueHistory.markFailed(itemId)
            return
        }
        scope.launch { retry(episodeId, itemId) }
    }

    private fun mediaOf(itemId: Int): MediaInfo? =
        client.mediaStatus?.getQueueItemById(itemId)?.media
            ?: client.mediaQueue.let { queue -> queue.getItemAtIndex(queue.indexOfItemWithId(itemId), false)?.media }
            ?: client.mediaInfo.takeIf { client.mediaStatus?.currentItemId == itemId }

    private suspend fun retry(episodeId: Long, failedItemId: Int) {
        val request = try {
            sender.retryRequest(episodeId)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            logcat(LogPriority.WARN, e) { "Google Cast: couldn't send episode $episodeId again" }
            null
        }
        withUIContext {
            if (request == null) {
                GoogleCastQueueHistory.markFailed(failedItemId)
            } else {
                replaceInQueue(failedItemId, request)
            }
        }
    }

    private fun replaceInQueue(failedItemId: Int, request: MediaLoadRequestData) {
        val queue = client.mediaQueue
        val itemIds = queue.itemIds
        val failedIndex = itemIds.indexOf(failedItemId)
        if (failedIndex < 0 || itemIds.size == 1) {
            client.load(request)
            return
        }
        val nextItemId = itemIds.getOrNull(failedIndex + 1) ?: MediaQueueItem.INVALID_ITEM_ID
        val item = MediaQueueItem.Builder(request.mediaInfo ?: return)
            .setStartTime(request.currentTime / 1000.0)
            .setAutoplay(true)
            .build()
        client.queueInsertAndPlayItem(item, nextItemId, null)
        client.queueRemoveItem(failedItemId, null)
    }
}
