package eu.kanade.tachiyomi.ui.player.cast

/** Where the cast device is in a library episode, as it last reported it. */
internal data class CastPosition(
    val episodeId: Long,
    val sourceId: Long?,
    val progressMs: Long,
    val durationMs: Long,
) {
    val nearEnd: Boolean get() = progressMs >= durationMs - END_MARGIN_MS

    /**
     * Whether this position should be written after [lastSaved]. A playing device is saved on every
     * tick; a paused one once, where it stopped, since the ticks only ran while it played and lost
     * up to [SAVE_INTERVAL_MS] of what was watched before the pause.
     */
    fun worthSavingAfter(lastSaved: CastPosition?, playing: Boolean): Boolean =
        playing || lastSaved?.episodeId != episodeId || lastSaved.progressMs != progressMs

    companion object {
        const val SAVE_INTERVAL_MS = 10_000L

        // Progress is saved every SAVE_INTERVAL_MS, so media that changes this close to its end finished.
        private const val END_MARGIN_MS = 2 * SAVE_INTERVAL_MS
    }
}
