package eu.kanade.tachiyomi.ui.player.cast.direct

import eu.kanade.tachiyomi.util.LocalHttpServer
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.longOrNull

/**
 * One video of the direct cast queue.
 *
 * @property loadRequest the media channel request it is loaded with (see [CastV2Protocol.load]).
 */
data class DirectCastItem(
    val id: Int,
    val loadRequest: String,
    val title: String?,
    val subtitle: String?,
    val imageUrl: String?,
    val episodeId: Long?,
    /** Whether the video comes from the phone's local server: a downloaded episode. */
    val servedLocally: Boolean = false,
    /** The video's URL, as the receiver reports it back. */
    val contentId: String? = null,
    /** Where [loadRequest] starts the video. */
    val startSeconds: Double = 0.0,
    /** Whether the link has to be checked before it plays: it waited in the queue or its session was lost. */
    val linkUnchecked: Boolean = false,
) {
    companion object {
        /** Reads what the queue shows from the metadata and custom data inside [loadRequest]. */
        fun fromLoadRequest(id: Int, loadRequest: String): DirectCastItem {
            val request = runCatching { CastV2Protocol.json.parseToJsonElement(loadRequest).jsonObject }.getOrNull()
            val media = request?.get("media") as? JsonObject
            val metadata = media?.get("metadata") as? JsonObject
            val image = (metadata?.get("images") as? List<*>)?.firstOrNull() as? JsonObject
            val customData = media?.get("customData") as? JsonObject
            return DirectCastItem(
                id = id,
                loadRequest = loadRequest,
                title = metadata.string("title"),
                subtitle = metadata.string("subtitle"),
                imageUrl = image.string("url"),
                episodeId = (customData?.get("episodeId") as? JsonPrimitive)?.longOrNull,
                servedLocally = media.string("contentId")?.let(LocalHttpServer::isFileUrl) == true,
                contentId = media.string("contentId"),
                startSeconds = (request?.get("currentTime") as? JsonPrimitive)?.doubleOrNull ?: 0.0,
            )
        }

        private fun JsonObject?.string(key: String): String? =
            (this?.get(key) as? JsonPrimitive)?.takeIf { it.isString }?.content
    }
}

/**
 * The videos sent to a direct cast receiver and which one plays. The Default Media Receiver's
 * own queue needs the Google Cast SDK's queue messages, which other receivers lack, so the phone
 * keeps the queue and loads each video when the previous one ends. Played videos stay before the
 * current one, so going back works like Google Cast's queue.
 */
data class DirectCastQueue(
    val items: List<DirectCastItem> = emptyList(),
    val currentId: Int? = null,
    /** Videos taken out of the queue, newest first, kept so a removal can be undone. */
    val removed: List<DirectCastItem> = emptyList(),
    /** Videos the receiver couldn't play, until one of them loads again. */
    val failedIds: Set<Int> = emptySet(),
) {
    val currentIndex: Int get() = items.indexOfFirst { it.id == currentId }

    val current: DirectCastItem? get() = items.getOrNull(currentIndex)

    val next: DirectCastItem? get() = currentIndex.takeIf { it >= 0 }?.let { items.getOrNull(it + 1) }

    val previous: DirectCastItem? get() = currentIndex.takeIf { it > 0 }?.let { items.getOrNull(it - 1) }

    /** The videos still to play after the current one. */
    val upcoming: List<DirectCastItem> get() = if (currentIndex < 0) items else items.drop(currentIndex + 1)

    /** Plays [item] now; it goes right after the current video, so what was queued still follows it. */
    fun playNow(item: DirectCastItem): DirectCastQueue {
        val withoutItem = items.filterNot { it.id == item.id }
        val insertAt = withoutItem.indexOfFirst { it.id == currentId } + 1
        return copy(items = withoutItem.toMutableList().apply { add(insertAt, item) }, currentId = item.id)
    }

    fun enqueue(item: DirectCastItem): DirectCastQueue = copy(items = items + item)

    /** Whether [item] is what plays now, or the same episode from another link or server. */
    fun isCurrentEpisode(item: DirectCastItem): Boolean {
        val current = current ?: return false
        return current.id == item.id || (item.episodeId != null && current.episodeId == item.episodeId)
    }

    fun jumpTo(id: Int): DirectCastQueue = if (items.any { it.id == id }) copy(currentId = id) else this

    /** Removes a video waiting or already played; the current one stays until something replaces it. */
    fun remove(id: Int): DirectCastQueue {
        val item = items.firstOrNull { it.id == id }?.takeIf { id != currentId } ?: return this
        return copy(items = items - item, removed = (listOf(item) + removed).take(REMOVED_LIMIT))
    }

    /** Makes [item] the current video, adding it when it wasn't queued. */
    fun playing(item: DirectCastItem): DirectCastQueue {
        val queue = copy(failedIds = failedIds - item.id)
        return if (items.any { it.id == item.id }) queue.jumpTo(item.id) else queue.playNow(item)
    }

    fun markFailed(id: Int): DirectCastQueue = copy(failedIds = failedIds + id)

    /** Swaps in [item] for the one with its id, as when its link was resolved again. */
    fun replace(item: DirectCastItem): DirectCastQueue = copy(items = items.map { if (it.id == item.id) item else it })

    /** Deletes a played or removed video for good; the current one stays. */
    fun forget(id: Int): DirectCastQueue =
        if (id ==
            currentId
        ) {
            this
        } else {
            copy(items = items.filterNot { it.id == id }, removed = removed.filterNot { it.id == id })
        }

    /** Puts a removed video back at the end of the queue. */
    fun restore(id: Int): DirectCastQueue {
        val item = removed.firstOrNull { it.id == id } ?: return this
        return copy(items = items + item, removed = removed - item)
    }

    /** Takes [id] out of the removed videos, to play it now. */
    fun takeRemoved(id: Int): Pair<DirectCastQueue, DirectCastItem?> {
        val item = removed.firstOrNull { it.id == id } ?: return this to null
        return copy(removed = removed - item) to item
    }

    /** Every link has to be checked before its video plays, see [DirectCastItem.linkUnchecked]. */
    fun withLinksUnchecked(): DirectCastQueue = copy(
        items = items.map { it.copy(linkUnchecked = true) },
        removed = removed.map { it.copy(linkUnchecked = true) },
    )

    /** Moves [id] to [index] of the whole list, clamped to its bounds. */
    fun move(id: Int, index: Int): DirectCastQueue {
        val item = items.firstOrNull { it.id == id } ?: return this
        val rest = items - item
        return copy(items = rest.toMutableList().apply { add(index.coerceIn(0, rest.size), item) })
    }

    private companion object {
        const val REMOVED_LIMIT = 20
    }
}
