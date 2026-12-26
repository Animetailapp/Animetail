package eu.kanade.tachiyomi.ui.player.cast

/**
 * Pure JVM server retry coordinator matching Android's `GoogleCastServerRetry`.
 */
class GoogleCastServerRetry(
    private val retryEnabled: () -> Boolean = { true },
) {
    private val handledItemIds = mutableSetOf<String>()

    @Synchronized
    fun shouldRetry(itemId: String): Boolean {
        if (!retryEnabled()) {
            GoogleCastQueueHistory.markFailed(itemId)
            return false
        }
        return handledItemIds.add(itemId)
    }

    @Synchronized
    fun reset() {
        handledItemIds.clear()
    }
}
