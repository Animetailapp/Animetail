package eu.kanade.tachiyomi.ui.player.cast

import android.content.Context
import com.google.android.gms.cast.framework.media.RemoteMediaClient
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.longOrNull
import mihon.app.di.appGraph
import org.json.JSONObject

/**
 * Identifies the library episode in the media sent to a cast device, and starts following the
 * receiver's progress with [CastPlaybackTracker], whichever screen sent the episode and even after
 * the player is closed. Episodes are recognized by the id put in the media with [episodeData].
 */
object CastProgressSync {

    private const val EPISODE_ID = "episodeId"
    private const val SOURCE_ID = "sourceId"

    /** Custom data that identifies [episodeId] of [sourceId] in the media sent to the device. */
    fun episodeData(episodeId: Long?, sourceId: Long?): JSONObject? = episodeId?.let {
        JSONObject().put(EPISODE_ID, it).apply { sourceId?.let { put(SOURCE_ID, it) } }
    }

    fun episodeId(client: RemoteMediaClient): Long? =
        client.mediaInfo?.customData?.optLong(EPISODE_ID, -1L)?.takeIf { it > 0 }

    /** [episodeId] from the custom data a direct cast receiver reports. */
    fun episodeId(customData: JsonObject?): Long? =
        (customData?.get(EPISODE_ID) as? JsonPrimitive)?.longOrNull?.takeIf { it > 0 }

    /** Starts following cast sessions of both backends; later calls do nothing. */
    fun start(context: Context) {
        context.appGraph.castPlaybackTracker.start()
    }
}
