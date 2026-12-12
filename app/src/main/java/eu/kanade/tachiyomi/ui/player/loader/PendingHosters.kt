package eu.kanade.tachiyomi.ui.player.loader

import eu.kanade.tachiyomi.animesource.model.Hoster

/**
 * Indices of the hosters of one episode that still have to be extracted.
 *
 * The indices belong to a specific hoster list. A claim made for any other list is refused, so an
 * extraction launched for an episode can't take an index of the episode that replaced it.
 */
class PendingHosters {

    private var owner: List<Hoster>? = null
    private val indices = sortedSetOf<Int>()

    @Synchronized
    fun reset(hosters: List<Hoster>, pending: Collection<Int>) {
        owner = hosters
        indices.clear()
        indices.addAll(pending)
    }

    @Synchronized
    fun clear() {
        owner = null
        indices.clear()
    }

    @Synchronized
    fun indicesFor(hosters: List<Hoster>): List<Int> = if (owner === hosters) indices.toList() else emptyList()

    @Synchronized
    fun firstFor(hosters: List<Hoster>): Int? = if (owner === hosters) indices.firstOrNull() else null

    /** @return true if the index was still pending for [hosters], which makes the caller its only extractor. */
    @Synchronized
    fun claim(hosters: List<Hoster>, index: Int): Boolean = owner === hosters && indices.remove(index)

    @Synchronized
    fun remove(index: Int) {
        indices.remove(index)
    }
}
