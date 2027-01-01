package eu.kanade.tachiyomi.ui.player.cast.direct

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.longOrNull

data class DirectCastItem(
    val id: Int,
    val loadRequest: String,
    val title: String?,
    val subtitle: String?,
    val imageUrl: String?,
    val episodeId: Long?,
    val servedLocally: Boolean = false,
    val contentId: String? = null,
) {
    companion object {
        fun fromLoadRequest(id: Int, loadRequest: String): DirectCastItem {
            val media = runCatching { CastV2Protocol.json.parseToJsonElement(loadRequest).jsonObject["media"] }
                .getOrNull() as? JsonObject
            val metadata = media?.get("metadata") as? JsonObject
            val image = (metadata?.get("images") as? List<*>)?.firstOrNull() as? JsonObject
            val customData = media?.get("customData") as? JsonObject
            val contentId = media.string("contentId")
            return DirectCastItem(
                id = id,
                loadRequest = loadRequest,
                title = metadata.string("title"),
                subtitle = metadata.string("subtitle"),
                imageUrl = image.string("url"),
                episodeId = (customData?.get("episodeId") as? JsonPrimitive)?.longOrNull,
                servedLocally = contentId?.contains("/stream/") == true,
                contentId = contentId,
            )
        }

        private fun JsonObject?.string(key: String): String? =
            (this?.get(key) as? JsonPrimitive)?.takeIf { it.isString }?.content
    }
}

/**
 * 1:1 desktop port of Android's `DirectCastQueue`.
 */
data class DirectCastQueue(
    val items: List<DirectCastItem> = emptyList(),
    val currentId: Int? = null,
    val removed: List<DirectCastItem> = emptyList(),
    val failedIds: Set<Int> = emptySet(),
) {
    val currentIndex: Int get() = items.indexOfFirst { it.id == currentId }
    val current: DirectCastItem? get() = items.getOrNull(currentIndex)
    val next: DirectCastItem? get() = currentIndex.takeIf { it >= 0 }?.let { items.getOrNull(it + 1) }
    val previous: DirectCastItem? get() = currentIndex.takeIf { it > 0 }?.let { items.getOrNull(it - 1) }
    val upcoming: List<DirectCastItem> get() = if (currentIndex < 0) items else items.drop(currentIndex + 1)

    fun playNow(item: DirectCastItem): DirectCastQueue {
        val withoutItem = items.filterNot { it.id == item.id }
        val insertAt = withoutItem.indexOfFirst { it.id == currentId } + 1
        return copy(items = withoutItem.toMutableList().apply { add(insertAt, item) }, currentId = item.id)
    }

    fun enqueue(item: DirectCastItem): DirectCastQueue = copy(items = items + item)

    fun isCurrentEpisode(item: DirectCastItem): Boolean {
        val current = current ?: return false
        return current.id == item.id || (item.episodeId != null && current.episodeId == item.episodeId)
    }

    fun jumpTo(id: Int): DirectCastQueue = if (items.any { it.id == id }) copy(currentId = id) else this

    fun remove(id: Int): DirectCastQueue {
        val item = items.firstOrNull { it.id == id }?.takeIf { id != currentId } ?: return this
        return copy(items = items - item, removed = (listOf(item) + removed).take(REMOVED_LIMIT))
    }

    fun markFailed(id: Int): DirectCastQueue = copy(failedIds = failedIds + id)

    fun replace(item: DirectCastItem): DirectCastQueue = copy(items = items.map { if (it.id == item.id) item else it })

    fun forget(id: Int): DirectCastQueue =
        if (id ==
            currentId
        ) {
            this
        } else {
            copy(items = items.filterNot { it.id == id }, removed = removed.filterNot { it.id == id })
        }

    fun restore(id: Int): DirectCastQueue {
        val item = removed.firstOrNull { it.id == id } ?: return this
        return copy(items = items + item, removed = removed - item)
    }

    fun takeRemoved(id: Int): Pair<DirectCastQueue, DirectCastItem?> {
        val item = removed.firstOrNull { it.id == id } ?: return this to null
        return copy(removed = removed - item) to item
    }

    fun dropCurrent(): DirectCastQueue {
        val item = current ?: return this
        return copy(items = items - item, currentId = null, removed = (listOf(item) + removed).take(REMOVED_LIMIT))
    }

    fun move(id: Int, index: Int): DirectCastQueue {
        val item = items.firstOrNull { it.id == id } ?: return this
        val rest = items - item
        return copy(items = rest.toMutableList().apply { add(index.coerceIn(0, rest.size), item) })
    }

    private companion object {
        const val REMOVED_LIMIT = 20
    }
}
