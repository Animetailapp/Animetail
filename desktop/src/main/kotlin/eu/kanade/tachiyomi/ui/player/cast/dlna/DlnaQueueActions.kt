package eu.kanade.tachiyomi.ui.player.cast.dlna

/**
 * Pure JVM queue mutations helper matching Android's `DlnaQueueActions`.
 */
class DlnaQueueActions(
    private val getQueue: () -> DlnaQueue,
    private val setQueue: (DlnaQueue) -> Unit,
) {
    fun append(item: DlnaQueueItem) = setQueue(getQueue().append(item))
    fun playNow(item: DlnaQueueItem) = setQueue(getQueue().playNow(item))
    fun advance() = setQueue(getQueue().advance())
    fun previous() = setQueue(getQueue().previous())
    fun jumpTo(id: Int) = setQueue(getQueue().jumpTo(id))
    fun remove(id: Int) = setQueue(getQueue().remove(id))
    fun move(id: Int, targetIndex: Int) = setQueue(getQueue().move(id, targetIndex))
    fun markFailed(id: Int) = setQueue(getQueue().markFailed(id))
    fun restore(id: Int) = setQueue(getQueue().restore(id))
    fun requeue(id: Int) = setQueue(getQueue().requeue(id))
    fun forget(id: Int) = setQueue(getQueue().forget(id))
}
